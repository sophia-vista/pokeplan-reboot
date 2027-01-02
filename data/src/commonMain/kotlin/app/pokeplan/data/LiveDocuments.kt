package app.pokeplan.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.io.encoding.Base64

sealed interface Activation {
    data object AlreadyActive : Activation

    data class Imported(val documents: List<String>) : Activation
}

private const val BLOBS = "blobs"

class LiveDocuments(private val store: DataStore) {
    private val q get() = store.db.dataQueries

    @Volatile var normalizer: ((String, Long) -> String)? = null

    @Volatile var phoneLayout: PhoneLayout? = null

    fun isActive(): Boolean = q.meta(META_LIVE).executeAsOneOrNull() == LIVE_DATABASE

    private fun inTables(name: String): Boolean = (name == CARE && store.careTables.isActive()) || (name == HEAL && store.healTables.isActive()) || (name == MINT && store.mintTables.isActive()) || (name == BASE && store.baseTables.isActive()) || (name == LINK && store.linkTables.isActive())

    private fun planSplit(name: String): Boolean = name == SAVE && store.planTables.isActive()

    private fun pokemonSplit(name: String): Boolean = planSplit(name) && store.pokemonTables.isActive()

    fun read(name: String): String? = when {
        name == CARE && inTables(name) -> store.careTables.readOrNull()
        name == HEAL && inTables(name) -> store.healTables.readOrNull()
        name == MINT && inTables(name) -> store.mintTables.readOrNull()
        name == BASE && inTables(name) -> store.baseTables.read()
        name == LINK && inTables(name) -> store.linkTables.readOrNull()
        planSplit(name) -> store.transaction { assembleSave() }
        name in NOTES_SEALED -> q.liveRead(name).executeAsOneOrNull()?.let { if (RowCipher.isSealed(it)) store.notesCipher?.open(it) ?: throw NotesLockedException() else it }
        else -> q.liveRead(name).executeAsOneOrNull()
    }

    fun readOrRefuse(name: String): String? = when {
        name == CARE && inTables(name) -> store.careTables.read()
        name == HEAL && inTables(name) -> store.healTables.read()
        name == MINT && inTables(name) -> store.mintTables.apply { if (store.mintCipher == null) throw MintLockedException() }.read()
        name == LINK && inTables(name) -> store.linkTables.read()
        else -> read(name)
    }

    fun canOpen(name: String): Boolean = when {
        name == CARE && inTables(name) -> store.careTables.opens()
        name == HEAL && inTables(name) -> store.healTables.opens()
        name == MINT && inTables(name) -> !store.mintTables.locked()
        name == LINK && inTables(name) -> store.linkTables.opens()
        name in NOTES_SEALED -> try { read(name); true } catch (e: SealedRowsException) { false }
        else -> true
    }

    fun holdsSealed(name: String): Boolean {
        val rows = when (name) {
            CARE -> store.careTables.holdsSealedRows()
            HEAL -> store.healTables.holdsSealedRows()
            MINT -> store.mintTables.holdsSealedRows()
            LINK -> store.linkTables.holdsSealedRows()
            else -> false
        }
        return rows || q.liveSealedCopies(name, "$ASIDE$name:%", "$ASIDE$name:locked:%").executeAsOne() > 0L
    }

    private fun lockedNow(name: String): Boolean = when (name) {
        CARE -> store.careTables.locked()
        HEAL -> store.healTables.locked()
        MINT -> inTables(name) && store.mintTables.locked()
        LINK -> store.linkTables.locked()
        in NOTES_SEALED -> !canOpen(name)
        else -> false
    }

    fun startOver(name: String): Boolean {
        val keyless = (name in KEYED) && cipherFor(name) == null
        if (keyless) giveCipher(name, store.newKey?.invoke(name) ?: return false)
        if (!lockedNow(name)) return keyless
        when (name) {
            CARE -> store.careTables.setLockedAside()
            HEAL -> store.healTables.setLockedAside()
            MINT -> store.mintTables.setLockedAside()
            LINK -> store.linkTables.setLockedAside()
            else -> store.transaction {
                val row = q.liveRead(name).executeAsOne()
                q.liveWrite("$ASIDE$name:locked:" + Sha256.hex(row).take(16), row, 0L)
                q.liveDelete(name)
            }
        }
        return true
    }

    fun isSealed(name: String): Boolean = when (name) {
        CARE -> store.careTables.isSealed()
        HEAL -> store.healTables.isSealed()
        LINK -> store.linkTables.isSealed()
        else -> error("$name is not sealed in place")
    }

    fun seal(name: String, nowMillis: Long): Boolean {
        if (isSealed(name)) return true
        if (cipherFor(name) == null) giveCipher(name, store.newKey?.invoke(name) ?: return false)
        return when (name) {
            CARE -> { moveCareToTables(nowMillis); store.careTables.seal(nowMillis) }
            HEAL -> { moveHealToTables(nowMillis); store.healTables.seal(nowMillis) }
            else -> { moveLinkToTables(nowMillis); moveLinkPhotosToFiles(nowMillis); store.linkTables.seal(nowMillis) }
        }
    }

    private fun giveCipher(name: String, cipher: RowCipher) = when (name) {
        MINT -> store.mintCipher = cipher
        HEAL -> store.healCipher = cipher
        CARE -> store.careCipher = cipher
        LINK -> store.linkCipher = cipher
        else -> store.notesCipher = cipher
    }

    fun lockedNames(): List<String> = KEYED.filterNot(::canOpen)

    fun eraseUnopenable(locked: List<String> = emptyList()) {
        for (name in (lockedNames() + locked).distinct()) when (name) {
            CARE -> store.careTables.clear()
            HEAL -> store.healTables.clear()
            MINT -> store.mintTables.clear()
            LINK -> store.linkTables.clear()
            in NOTES_SEALED -> q.liveDelete(name)
        }
    }

    private fun assembleSave(): String? {
        val rest = q.liveRead(SAVE).executeAsOneOrNull()?.let { JSON.parseToJsonElement(it) as? JsonObject }
        val plan = store.planTables.read()
        val player = if (store.pokemonTables.isActive()) store.pokemonTables.read() else JsonObject(emptyMap())
        if (rest == null && plan.isEmpty() && player.isEmpty()) return null
        return JSON.encodeToString(JsonObject.serializer(), JsonObject((rest ?: JsonObject(emptyMap())) + plan + player))
    }

    fun write(name: String, json: String, nowMillis: Long) {
        when {
            name == CARE && inTables(name) -> store.careTables.write(json)
            name == HEAL && inTables(name) -> store.healTables.write(json)
            name == MINT && inTables(name) -> store.mintTables.write(json)
            name == BASE && inTables(name) -> store.baseTables.write(json)
            name == LINK && inTables(name) -> store.linkTables.write(json)
            pokemonSplit(name) -> store.transaction {
                val (plan, rest0) = store.planTables.split(json)
                val (part, rest) = store.pokemonTables.split(rest0)
                store.planTables.write(plan)
                store.pokemonTables.write(part, rest, nowMillis)
                writeRest(rest, nowMillis)
            }
            planSplit(name) -> store.transaction {
                val (plan, rest) = store.planTables.split(json)
                store.planTables.write(plan)
                q.liveWrite(name, JSON.encodeToString(JsonObject.serializer(), rest), nowMillis)
            }
            name in NOTES_SEALED -> store.transaction { read(name); q.liveWrite(name, (store.notesCipher ?: throw NotesLockedException()).seal(json), nowMillis) }
            else -> store.transaction { q.liveWrite(name, json, nowMillis) }
        }
    }

    fun movePlanToTables(nowMillis: Long) {
        if (store.planTables.isActive()) return
        store.transaction {
            val doc = q.liveRead(SAVE).executeAsOneOrNull()
            val rest = store.planTables.activate(doc, nowMillis)
            if (doc != null && rest != null) {
                q.liveWrite("${ASIDE}$SAVE:plan:$nowMillis", doc, nowMillis)
                q.liveWrite(SAVE, JSON.encodeToString(JsonObject.serializer(), rest), nowMillis)
            }
        }
    }

    private fun writeRest(rest: JsonObject, nowMillis: Long) {
        val text = JSON.encodeToString(JsonObject.serializer(), rest)
        if (q.liveRead(SAVE).executeAsOneOrNull() != text) q.liveWrite(SAVE, text, nowMillis)
    }

    fun movePokemonToTables(nowMillis: Long) {
        if (store.pokemonTables.isActive() || !store.planTables.isActive()) return
        store.transaction {
            val doc = assembleSave()
            if (doc == null) {
                store.pokemonTables.beginEmpty(nowMillis)
                return@transaction
            }
            val normalized = normalizer?.invoke(doc, nowMillis) ?: doc
            q.liveWrite("${ASIDE}$SAVE:pokemon:$nowMillis", doc, nowMillis)
            val (plan, rest0) = store.planTables.split(normalized)
            val (part, rest) = store.pokemonTables.split(rest0)
            store.planTables.write(plan)
            store.pokemonTables.begin(part, rest, nowMillis)
            writeRest(rest, nowMillis)
            val back = JSON.parseToJsonElement(assembleSave()!!) as JsonObject
            check(canonical(back) == canonical(JSON.parseToJsonElement(normalized) as JsonObject)) { "the Pokémon, Bag and Poké tables did not read back equal" }
            val problems = store.economy.reconcile()
            check(problems.isEmpty()) { problems.joinToString("; ") }
        }
    }

    fun moveCareToTables(nowMillis: Long) {
        if (store.careTables.isActive()) return
        store.transaction {
            val doc = q.liveRead(CARE).executeAsOneOrNull()
            store.careTables.activate(doc, nowMillis)
            if (doc != null) {
                q.liveWrite("${ASIDE}$CARE:tables:$nowMillis", doc, nowMillis)
                q.liveDelete(CARE)
            }
        }
    }

    fun moveHealToTables(nowMillis: Long) {
        if (store.healTables.isActive()) return
        store.transaction {
            val doc = q.liveRead(HEAL).executeAsOneOrNull()
            store.healTables.activate(doc, nowMillis)
            if (doc != null) {
                q.liveWrite("${ASIDE}$HEAL:tables:$nowMillis", doc, nowMillis)
                q.liveDelete(HEAL)
            }
        }
    }

    fun moveMintToTables(nowMillis: Long) {
        if (store.mintTables.isActive()) return
        store.transaction {
            val doc = q.liveRead(MINT).executeAsOneOrNull()
            store.mintTables.activate(doc, nowMillis)
            if (doc != null) {
                q.liveWrite("${ASIDE}$MINT:tables:$nowMillis", store.mintCipher!!.seal(doc), nowMillis)
                q.liveDelete(MINT)
            }
        }
    }

    fun moveLinkToTables(nowMillis: Long) {
        if (store.linkTables.isActive()) return
        store.transaction {
            val doc = q.liveRead(LINK).executeAsOneOrNull()
            store.linkTables.activate(doc, nowMillis)
            if (doc != null) {
                q.liveWrite("${ASIDE}$LINK:tables:$nowMillis", doc, nowMillis)
                q.liveDelete(LINK)
            }
        }
    }

    fun moveBaseToTables(nowMillis: Long) {
        if (store.baseTables.isActive()) return
        store.transaction {
            val doc = q.liveRead(BASE).executeAsOneOrNull()
            store.baseTables.activate(doc, nowMillis)
            if (doc != null) {
                q.liveWrite("${ASIDE}$BASE:tables:$nowMillis", doc, nowMillis)
                q.liveDelete(BASE)
            }
        }
    }

    fun keepAside(name: String, json: String, nowMillis: Long): Unit = store.transaction {
        val key = "$ASIDE$name:$nowMillis"
        if (name == LINK && store.linkTables.isActive()) {
            for ((index, id) in store.linkTables.fileIds(json).withIndex()) {
                val bytes = linkPhoto(id) ?: continue
                q.liveWrite("$key:photo:$index", asideText(LINK, Base64.encode(bytes)), nowMillis)
            }
        }
        q.liveWrite(key, asideText(name, json), nowMillis)
    }

    internal fun linkFileIds(json: String) = store.linkTables.fileIds(json)

    /** A LINK photo's bytes from its file, or null. */
    fun linkPhoto(id: String): ByteArray? = store.linkTables.photoBytes(id)

    /** Removes LINK photo files not in [keep] that are at least [graceMillis] old. */
    fun sweepLinkPhotos(keep: Set<String>, nowMillis: Long, graceMillis: Long) = store.linkTables.sweepPhotoFiles(keep, nowMillis, graceMillis)

    /** Once, at open: LINK photos stored inline in the tables move to files (`MODULES/LINK.md` 3.3A); the old text is kept aside first. */
    fun moveLinkPhotosToFiles(nowMillis: Long): Boolean =
        store.linkTables.movePhotosToFiles { text -> q.liveWrite("${ASIDE}$LINK:photos:$nowMillis", text, nowMillis) }

    private fun asideText(name: String, json: String): String = when {
        name == MINT -> store.mintCipher!!.seal(json)
        name == LINK && store.linkTables.isSealed() -> (store.linkCipher ?: throw LinkLockedException()).seal(json)
        name in NOTES_SEALED -> (store.notesCipher ?: throw NotesLockedException()).seal(json)
        name == CARE && store.careTables.isSealed() -> (store.careCipher ?: throw CareLockedException()).seal(json)
        name == HEAL && store.healTables.isSealed() -> (store.healCipher ?: throw HealLockedException()).seal(json)
        else -> json
    }

    private fun cipherFor(name: String): RowCipher? = when (name) {
        MINT -> store.mintCipher
        HEAL -> store.healCipher
        CARE -> store.careCipher
        NOTES, PLACES -> store.notesCipher
        LINK -> store.linkCipher
        else -> null
    }

    fun eraseKeptCopiesAndHolds() = store.transaction {
        q.liveDeleteAside()
        q.holdDeleteAll()
    }

    fun names(): List<String> = (q.liveNames().executeAsList() + listOfNotNull(CARE.takeIf { store.careTables.isActive() && store.careTables.readOrNull() != null }, HEAL.takeIf { store.healTables.isActive() && store.healTables.readOrNull() != null }, MINT.takeIf { store.mintTables.isActive() && store.mintTables.readOrNull() != null }, BASE.takeIf { store.baseTables.isActive() && store.baseTables.read() != null }, LINK.takeIf { store.linkTables.isActive() && store.linkTables.readOrNull() != null })).distinct().sorted()

    fun snapshot(linkClear: Boolean = false, photosApart: Boolean = false): Map<String, String> = store.transaction {
        val docs = q.liveNames().executeAsList().filter { !it.startsWith(ASIDE) }.associateWith { q.liveRead(it).executeAsOne() }.toMutableMap()
        if (store.careTables.isActive()) store.careTables.snapshot()?.let { docs[CARE] = it }
        if (store.healTables.isActive()) store.healTables.snapshot()?.let { docs[HEAL] = it }
        if (store.baseTables.isActive()) store.baseTables.read()?.let { docs[BASE] = it }
        if (store.linkTables.isActive() && canOpen(LINK)) {
            (if (photosApart) store.linkTables.read() else store.linkTables.snapshot())?.let { docs[LINK] = if (linkClear || !store.linkTables.isSealed()) it else store.linkCipher!!.seal(it) }
        }
        if (store.mintTables.isActive()) store.mintTables.sealedSnapshot()?.let { docs[MINT] = it }
        if (store.planTables.isActive()) assembleSave()?.let { docs[SAVE] = it }
        if (docs.isNotEmpty()) phoneLayout?.read()?.let { docs[BackupBundle.LAUNCHER] = it }
        docs
    }

    fun unopenable(): List<String> = listOf(
        CARE to { store.careTables.isActive() && runCatching { store.careTables.read() }.isFailure },
        HEAL to { store.healTables.isActive() && runCatching { store.healTables.read() }.isFailure },
        MINT to { store.mintTables.isActive() && runCatching { store.mintTables.read() }.isFailure },
        LINK to { store.linkTables.isActive() && (store.linkTables.isSealed() && store.linkCipher == null || runCatching { store.linkTables.read() }.isFailure) },
    ).filter { it.second() }.map { it.first }

    fun leftOutOf(docs: Map<String, String>): List<String> = (unopenable() + listOf(CARE, HEAL, MINT, LINK).filter { it !in docs && inTables(it) && read(it) != null }).distinct()

    fun restore(docs: Map<String, String>, photos: List<String>, photo: (String) -> ByteArray?, nowMillis: Long): List<String> {
        val created = mutableListOf<String>()
        val left = try {
            replaceDocuments(docs, nowMillis) { text ->
                store.linkTables.restorePhotos(text, photos.toSet(), photo, created)
            }
        } catch (failure: Throwable) {
            store.linkTables.discardCachedRows()
            created.forEach { id -> runCatching { store.photoFiles?.delete(id) } }
            throw failure
        }
        docs[BackupBundle.LAUNCHER]?.let { phoneLayout?.write(it) }
        return left
    }

    class WithFiles(val documents: Map<String, String>, val missing: Map<String, Int>)

    fun withFiles(docs: Map<String, String>): WithFiles {
        val missing = mutableMapOf<String, Int>()
        val out = docs.toMutableMap()
        for ((name, attach) in listOf(NOTES to ::attached, BASE to ::attachedPhotos)) {
            val (text, gone) = attach(docs[name] ?: continue)
            out[name] = text
            if (gone > 0) missing[name] = gone
        }
        return WithFiles(out, missing)
    }

    fun missingFiles(): Map<String, Int> {
        fun gone(files: PhotoFiles?, ids: List<String>) = ids.count { files?.size(it) == null }
        return mapOf(
            LINK to { if (store.linkTables.isActive()) store.linkTables.missingPhotos() else 0 },
            NOTES to { read(NOTES)?.let { gone(store.noteFiles, noteFileIds(it)) } ?: 0 },
            BASE to { read(BASE)?.let { text -> gone(store.recipeFiles, (JSON.parseToJsonElement(text) as? JsonObject)?.let(::recipePhotoIds).orEmpty()) } ?: 0 },
        ).mapValues { (_, count) -> runCatching(count).getOrDefault(0) }.filterValues { it > 0 }
    }

    private fun recipePhotoIds(base: JsonObject): List<String> =
        (base["recipes"] as? JsonArray).orEmpty().mapNotNull { ((it as? JsonObject)?.get("photo") as? JsonPrimitive)?.content?.takeIf(String::isNotEmpty) }.distinct()

    private fun noteFileIds(notes: String): List<String> = NOTE_FILE.findAll(notes).map { it.groupValues[1] }.distinct().toList()

    private fun attachedPhotos(stored: String): Pair<String, Int> {
        val doc = JSON.parseToJsonElement(stored) as? JsonObject ?: return stored to 0
        val ids = recipePhotoIds(doc)
        val found = ids.mapNotNull { id -> store.recipeFiles?.get(id)?.let { id to JsonPrimitive(Base64.encode(it)) } }.toMap()
        val text = if (found.isEmpty()) stored else JSON.encodeToString(JsonObject.serializer(), JsonObject(doc + (BLOBS to JsonObject(found))))
        return text to ids.size - found.size
    }

    private fun takePhotos(json: String): String {
        val doc = JSON.parseToJsonElement(json) as? JsonObject ?: return json
        val kept = doc[BLOBS] as? JsonObject ?: return json
        store.recipeFiles?.let { files ->
            for ((id, data) in kept) {
                if (id.isEmpty() || !id.all { it.isLetterOrDigit() }) continue
                files.put(id, Base64.decode((data as JsonPrimitive).content))
            }
        }
        return JSON.encodeToString(JsonObject.serializer(), JsonObject(doc - BLOBS))
    }

    private fun attached(stored: String): Pair<String, Int> {
        val rows = store.notesCipher ?: return stored to 0
        val text = (if (RowCipher.isSealed(stored)) rows.open(stored) else stored) ?: return stored to 0
        val ids = noteFileIds(text)
        val doc = JSON.parseToJsonElement(text) as? JsonObject ?: return stored to ids.size
        val found = ids.mapNotNull { id -> store.noteFiles?.get(id)?.let { (rows as? BlobCipher)?.openBytes(it) }?.let { id to JsonPrimitive(Base64.encode(it)) } }.toMap()
        val whole = if (found.isEmpty()) stored else rows.seal(JSON.encodeToString(JsonObject.serializer(), JsonObject(doc + (BLOBS to JsonObject(found)))))
        return whole to ids.size - found.size
    }

    private fun takeNoteFiles(json: String): String {
        val doc = JSON.parseToJsonElement(json) as? JsonObject ?: return json
        val kept = doc[BLOBS] as? JsonObject ?: return json
        val files = store.noteFiles
        val blobs = store.notesCipher as? BlobCipher
        if (files != null && blobs != null) for ((id, data) in kept) {
            if (id.isEmpty() || !id.all { it.isLetterOrDigit() }) continue
            files.put(id, blobs.sealBytes(Base64.decode((data as JsonPrimitive).content)))
        }
        return JSON.encodeToString(JsonObject.serializer(), JsonObject(doc - BLOBS))
    }

    fun replaceAll(docs: Map<String, String>, nowMillis: Long): List<String> =
        restore(docs, emptyList(), { null }, nowMillis)

    private fun replaceDocuments(docs: Map<String, String>, nowMillis: Long, restoreLink: (String) -> String): List<String> {
        val left = listOf(SAVE, CARE, HEAL, MINT, BASE, LINK, NOTES, PLACES).filter { it !in docs && (if (it in NOTES_SEALED) q.liveRead(it).executeAsOneOrNull() != null else read(it) != null || !canOpen(it)) }.toMutableList()
        store.transaction {
            for ((name, json0) in docs - BackupBundle.LAUNCHER) {
                if (name in SEALED_IN_PLACE && !seal(name, nowMillis)) { left += name; continue }
                // Notes are kept aside as they are stored, so a copy this phone cannot open is kept too.
                if (name in NOTES_SEALED) q.liveRead(name).executeAsOneOrNull()?.let { q.liveWrite("$ASIDE$name:$nowMillis", it, nowMillis) }
                else read(name)?.let { keepAside(name, it, nowMillis) }
                val json = if ((name == MINT || name == HEAL || name == CARE || name in NOTES_SEALED || name == LINK) && RowCipher.isSealed(json0)) {
                    cipherFor(name)?.open(json0) ?: run { q.liveWrite("$ASIDE$name:locked:$nowMillis", json0, nowMillis); left += name; continue }
                } else json0
                if (!startOver(name) && !canOpen(name)) { left += name; continue }
                val ready = when (name) { NOTES -> takeNoteFiles(json); BASE -> takePhotos(json); LINK -> restoreLink(json); else -> json }
                write(name, if (pokemonSplit(name)) normalizer?.invoke(ready, nowMillis) ?: ready else ready, nowMillis)
            }
        }
        return left
    }

    fun markInUse() = q.setMeta(META_IN_USE, IN_USE)

    fun isInUse(): Boolean = q.meta(META_IN_USE).executeAsOneOrNull() == IN_USE

    fun activate(save: String?, care: String?, nowMillis: Long): Activation {
        if (isActive()) return Activation.AlreadyActive
        val docs = listOfNotNull(save?.let { SAVE to it }, care?.let { CARE to it })
        store.transaction {
            for ((name, json) in docs) {
                q.liveWrite(name, json, nowMillis)
                check(q.liveRead(name).executeAsOne() == json) { "the copy of '$name' did not read back equal" }
            }
            q.setMeta(META_LIVE, LIVE_DATABASE)
            q.setMeta(META_LIVE_AT, nowMillis.toString())
        }
        return Activation.Imported(docs.map { it.first })
    }

    companion object {
        private val JSON = Json { encodeDefaults = true }
        internal fun canonical(save: JsonObject): JsonObject = PokemonTables.canonical(PlanTables.canonical(save))

        private const val META_IN_USE = "opened"
        private const val IN_USE = "yes"
        const val ASIDE = "aside:"
        val SEALED_IN_PLACE = setOf("care", "heal", "link")
        const val SAVE = "save"
        const val CARE = "care"
        const val HEAL = "heal"
        const val MINT = "mint"
        const val BASE = "home"
        const val LINK = "link"
        const val INTEGRATIONS = "integrations"
        const val NOTES = "notes"
        const val PLACES = "places"
        private val NOTES_SEALED = setOf(NOTES, PLACES)
        private val KEYED = listOf(CARE, HEAL, MINT, LINK, NOTES, PLACES)
        private val NOTE_FILE = Regex("note-file:([A-Za-z0-9]+)")
        const val META_LIVE = "live_store"
        const val META_LIVE_AT = "live_store_since"
        const val LIVE_DATABASE = "database"
    }
}
