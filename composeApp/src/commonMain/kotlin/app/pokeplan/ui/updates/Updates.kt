package app.pokeplan.ui.updates

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

const val UPDATE_REPO = "sophia-vista/pokeplan-reboot"

const val UPDATE_TAG = "latest"

const val UPDATE_MANIFEST = "update.json"

const val UPDATE_APK = "pokeplan.apk"

const val UPDATE_MANIFEST_URL = "https://github.com/$UPDATE_REPO/releases/download/$UPDATE_TAG/$UPDATE_MANIFEST"

const val UPDATE_RELEASE_API = "https://api.github.com/repos/$UPDATE_REPO/releases/tags/$UPDATE_TAG"

fun versionTag(version: String): String = "v$version"

fun updateAssetUrl(tag: String, name: String): String = "https://github.com/$UPDATE_REPO/releases/download/$tag/$name"

fun updateReleasePage(tag: String): String = "https://github.com/$UPDATE_REPO/releases/tag/$tag"

private const val UPDATER_USER_AGENT = "PokeLife-Updater"

private val SEMVER = Regex("^(\\d{1,4})\\.(\\d{1,3})\\.(\\d{1,3})$")
private val SHA256 = Regex("^[0-9a-fA-F]{64}$")
private val APK_NAME = Regex("^[A-Za-z0-9][A-Za-z0-9._-]{0,80}\\.apk$")
private val PATCH_NAME = Regex("^[A-Za-z0-9][A-Za-z0-9._-]{0,80}\\.patch\\.gz$")

data class UpdatePatch(
    val fromVersion: String,
    val fromBuild: Long = 0,
    val asset: String,
    val sizeBytes: Long = 0,
    val sha256: String = "",
)

data class UpdateRelease(
    val version: String,
    val build: Long = 0,
    val sizeBytes: Long = 0,
    val sha256: String = "",
    val apkName: String = UPDATE_APK,
    val commit: String = "",
    val date: String = "",
    val tag: String = UPDATE_TAG,
    val patches: List<UpdatePatch> = emptyList(),
) {
    val apkUrl: String get() = updateAssetUrl(tag, apkName)

    fun patchUrl(patch: UpdatePatch): String = updateAssetUrl(tag, patch.asset)

    fun patchFor(installedVersion: String, installedBuild: Long): UpdatePatch? =
        patches.firstOrNull { it.fromVersion == installedVersion && it.fromBuild > 0 && it.fromBuild == installedBuild }
            ?: patches.firstOrNull { it.fromVersion == installedVersion && it.fromBuild == 0L }
}

fun versionParts(text: String): Triple<Int, Int, Int>? {
    val match = SEMVER.matchEntire(text.trim()) ?: return null
    val (major, minor, patch) = match.destructured
    return Triple(major.toInt(), minor.toInt(), patch.toInt())
}

fun compareVersions(a: String, b: String): Int? {
    val left = versionParts(a) ?: return null
    val right = versionParts(b) ?: return null
    return compareValuesBy(left, right, { it.first }, { it.second }, { it.third })
}

fun isNewerRelease(release: UpdateRelease, installedVersion: String, installedBuild: Long): Boolean {
    val cmp = compareVersions(release.version, installedVersion) ?: return false
    if (cmp != 0) return cmp > 0
    return release.build > 0 && release.build > installedBuild
}

fun parseUpdateManifest(text: String, tag: String = UPDATE_TAG): UpdateRelease? = try {
    val root = Json.parseToJsonElement(text).jsonObject
    manifestRelease(root, tag)
} catch (e: Exception) {
    null
}

private fun manifestRelease(root: JsonObject, tag: String): UpdateRelease? {
    val version = root["version"]?.jsonPrimitive?.contentOrNull?.trim() ?: return null
    versionParts(version) ?: return null
    val apkName = root["apk"]?.jsonPrimitive?.contentOrNull?.trim() ?: UPDATE_APK
    if (!APK_NAME.matches(apkName)) return null
    val build = root["build"]?.jsonPrimitive?.longOrNull ?: 0
    if (build < 0) return null
    val size = root["size"]?.jsonPrimitive?.longOrNull ?: 0
    if (size < 0) return null
    val sha = root["sha256"]?.jsonPrimitive?.contentOrNull?.trim()?.lowercase() ?: ""
    if (sha.isNotEmpty() && !SHA256.matches(sha)) return null
    return UpdateRelease(
        version = version,
        build = build,
        sizeBytes = size,
        sha256 = sha,
        apkName = apkName,
        commit = root["commit"]?.jsonPrimitive?.contentOrNull?.trim() ?: "",
        date = root["date"]?.jsonPrimitive?.contentOrNull?.trim() ?: "",
        tag = tag,
        patches = manifestPatches(root),
    )
}

private fun manifestPatches(root: JsonObject): List<UpdatePatch> {
    val array = try {
        root["patches"]?.jsonArray ?: return emptyList()
    } catch (e: Exception) {
        return emptyList()
    }
    return array.mapNotNull { element ->
        val patch = element as? JsonObject ?: return@mapNotNull null
        val from = patch["from"]?.jsonPrimitive?.contentOrNull?.trim() ?: return@mapNotNull null
        versionParts(from) ?: return@mapNotNull null
        val asset = patch["asset"]?.jsonPrimitive?.contentOrNull?.trim() ?: return@mapNotNull null
        if (!PATCH_NAME.matches(asset)) return@mapNotNull null
        val fromBuild = patch["fromBuild"]?.jsonPrimitive?.longOrNull ?: 0
        val size = patch["size"]?.jsonPrimitive?.longOrNull ?: 0
        val sha = patch["sha256"]?.jsonPrimitive?.contentOrNull?.trim()?.lowercase() ?: ""
        if (sha.isNotEmpty() && !SHA256.matches(sha)) return@mapNotNull null
        UpdatePatch(fromVersion = from, fromBuild = fromBuild.coerceAtLeast(0), asset = asset, sizeBytes = size.coerceAtLeast(0), sha256 = sha)
    }
}

fun parseReleaseApi(text: String, tag: String = UPDATE_TAG): UpdateRelease? = try {
    val root = Json.parseToJsonElement(text).jsonObject
    if (root["draft"]?.jsonPrimitive?.booleanOrNull == true) return null
    val title = root["name"]?.jsonPrimitive?.contentOrNull ?: root["tag_name"]?.jsonPrimitive?.contentOrNull ?: return null
    val version = Regex("v(\\d{1,4}\\.\\d{1,3}\\.\\d{1,3})").find(title)?.groupValues?.get(1) ?: return null
    val build = Regex("build[\\s#]*(\\d+)").find(title)?.groupValues?.get(1)?.toLongOrNull() ?: 0
    val apk = root["assets"]?.jsonArray?.mapNotNull { it as? JsonObject }?.firstOrNull {
        it["name"]?.jsonPrimitive?.contentOrNull == UPDATE_APK
    } ?: return null
    val size = apk["size"]?.jsonPrimitive?.longOrNull ?: 0
    UpdateRelease(version = version, build = build, sizeBytes = size.coerceAtLeast(0), tag = tag)
} catch (e: Exception) {
    null
}

fun updateSize(sizeBytes: Long): String = when {
    sizeBytes <= 0 -> ""
    sizeBytes >= 1024L * 1024 * 1024 -> "${sizeBytes / (1024L * 1024 * 1024)} GB"
    sizeBytes >= 1024L * 1024 -> "${(sizeBytes + 512 * 1024) / (1024L * 1024)} MB"
    else -> "${(sizeBytes + 512) / 1024} KB"
}

fun installRoomNeeded(apkBytes: Long): Long = apkBytes * 2 + 64L * 1024 * 1024

fun installRoomProblem(apkBytes: Long, freeBytes: Long): String? {
    val needed = installRoomNeeded(apkBytes)
    if (freeBytes >= needed) return null
    val free = updateSize(freeBytes.coerceAtLeast(0)).ifEmpty { "no room" }
    return "Not enough room to install: about ${updateSize(needed)} must be free and ${if (free == "no room") "none is" else "$free is"}. Free some space, then try again."
}

class UpdateClient(private val http: HttpClient = newHttpClient()) {
    var problem: String? = null
        private set

    suspend fun latest(): UpdateRelease? {
        problem = null
        val manifest = fetch(UPDATE_MANIFEST_URL)
        val rolling = manifest?.let { parseUpdateManifest(it, UPDATE_TAG) }
        val api = if (rolling == null) fetch(UPDATE_RELEASE_API, accept = "application/vnd.github+json") else null
        val release = rolling ?: api?.let { parseReleaseApi(it, UPDATE_TAG) }
        if (release == null) {
            problem = if (api == null && manifest == null) "GitHub could not be reached." else "The release could not be read."
            return null
        }
        val tag = versionTag(release.version)
        val versioned = fetch(updateAssetUrl(tag, UPDATE_MANIFEST))?.let { parseUpdateManifest(it, tag) }
        return versioned ?: release
    }

    private suspend fun fetch(url: String, accept: String = "application/json"): String? = try {
        val response = http.get(url) {
            header(HttpHeaders.UserAgent, UPDATER_USER_AGENT)
            header(HttpHeaders.Accept, accept)
        }
        if (response.status.isSuccess()) response.bodyAsText() else null
    } catch (e: Exception) {
        null
    }

    fun close() = http.close()

    companion object {
        fun newHttpClient(): HttpClient = HttpClient {
            install(HttpTimeout) { connectTimeoutMillis = 8_000; requestTimeoutMillis = 20_000; socketTimeoutMillis = 20_000 }
        }
    }
}

interface UpdateAccess {
    suspend fun check(): UpdateRelease?

    val problem: String?

    suspend fun download(release: UpdateRelease, onProgress: (Int) -> Unit): Boolean

    fun downloaded(release: UpdateRelease): Boolean

    suspend fun install(release: UpdateRelease): Boolean

    fun canInstall(): Boolean

    fun openInstallSettings()

    fun openReleasePage(release: UpdateRelease)

    fun notifyAvailable(release: UpdateRelease) {}
}
