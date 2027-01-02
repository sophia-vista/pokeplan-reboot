package app.pokeplan

import android.content.Context
import app.pokeplan.app.care.CareStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.GameStore
import app.pokeplan.app.heal.HealStore
import app.pokeplan.app.plan.BaseLinkOwner
import app.pokeplan.app.base.BaseStore
import app.pokeplan.app.link.LinkStore
import app.pokeplan.app.mint.MintStore
import app.pokeplan.app.storage.GuardedStorage
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.storage.Storage
import app.pokeplan.app.plan.registerLinkOwner
import app.pokeplan.ui.screens.Module

fun saveStorage(context: Context): Storage = LiveStore.storage(context, "save", "save.json")

private fun readable(context: Context, name: String): Boolean = LiveStore.get(context)?.live?.let { it.isSealed(name) && it.canOpen(name) } == true

private fun sealedStorage(context: Context, name: String): Storage {
    val live = LiveStore.get(context)?.live
    return GuardedStorage(if (live == null) MemoryStorage() else DatabaseStorage(live, name)) { readable(context, name) }
}

fun careReadable(context: Context): Boolean = readable(context, "care")

fun careStorage(context: Context): Storage = sealedStorage(context, "care")

fun careStore(context: Context, world: GameStore = widgetStore(context)): CareStore =
    CareStore(
        careStorage(context), Clock { System.currentTimeMillis() }, world,
        weekStart = { world.data.settings.weekStart },
    )

fun healStorage(context: Context): Storage = sealedStorage(context, "heal")

fun baseStorage(context: Context): Storage = LiveStore.storage(context, "home", "home.json")

fun linkStorage(context: Context): Storage = sealedStorage(context, "link")

/** The PLAN and LINK integration's own document: people in events and what LINK shows in the calendar. */
/** Notes are only ever in the sealed database document; with no database or no key they are locked, never written to a plain file. */
fun notesStorage(context: Context): Storage? = noted(context, "notes")

fun placesStorage(context: Context): Storage? = noted(context, "places")

private fun noted(context: Context, name: String): Storage? {
    val s = LiveStore.get(context)
    return if (s?.notesCipher != null && s.live.canOpen(name)) DatabaseStorage(s.live, name) else null
}

fun integrationsStorage(context: Context): Storage = LiveStore.storage(context, "integrations", "integrations.json")

fun mintStorage(context: Context): Storage {
    val s = LiveStore.get(context)
    return if (s != null && s.mintCipher != null && s.mintTables.isActive()) GuardedStorage(DatabaseStorage(s.live, "mint")) { s.live.canOpen("mint") } else GuardedStorage(MemoryStorage()) { false }
}

fun healStore(context: Context, world: GameStore = widgetStore(context)): HealStore =
    HealStore(
        healStorage(context), Clock { System.currentTimeMillis() }, world,
        weekStart = { world.data.settings.weekStart },
    )

fun baseStore(context: Context, world: GameStore = widgetStore(context)): BaseStore =
    BaseStore(baseStorage(context), Clock { System.currentTimeMillis() }, world)

fun linkStore(context: Context, world: GameStore = widgetStore(context)): LinkStore =
    LinkStore(linkStorage(context), Clock { System.currentTimeMillis() }, world)

fun mintStore(context: Context, world: GameStore = widgetStore(context)): MintStore =
    MintStore(mintStorage(context), Clock { System.currentTimeMillis() }, world, weekStart = { world.data.settings.weekStart })

fun widgetStore(context: Context): GameStore {
    val clock = Clock { System.currentTimeMillis() }
    val game = GameStore(saveStorage(context), clock)
    app.pokeplan.ui.AppFormats.apply(game.data.settings)
    if (game.data.tasks.any { it.ownedElsewhere }) game.registerLinkOwner(BaseLinkOwner(BaseStore(baseStorage(context), clock, game)))
    return game
}

/**
 * The modules whose sealed rows cannot be opened on this run: their screens show a locked state instead of an empty
 * module (DATA_AND_MIGRATIONS.md 10.4.1).
 */
fun lockedModules(context: Context): Set<Module> {
    if (LiveStore.get(context) == null) return emptySet()
    return buildSet {
        for ((name, module) in listOf("care" to Module.CARE, "heal" to Module.HEAL, "link" to Module.LINK)) if (!readable(context, name)) add(module)
        if (LiveStore.get(context)?.let { it.mintCipher == null || !it.mintTables.isActive() || !it.live.canOpen("mint") } != false) add(Module.MINT)
    }
}
