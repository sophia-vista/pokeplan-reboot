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
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.storage.Storage
import app.pokeplan.app.plan.registerLinkOwner
fun saveStorage(context: Context): Storage = LiveStore.storage(context, "save", "save.json")

fun careReadable(context: Context): Boolean {
    val s = LiveStore.get(context)
    return s == null || !s.careTables.isSealed() || s.careCipher != null
}

fun careStorage(context: Context): Storage =
    if (careReadable(context)) LiveStore.storage(context, "care", "care.json") else MemoryStorage()

fun careStore(context: Context, world: GameStore = widgetStore(context)): CareStore =
    CareStore(
        careStorage(context), Clock { System.currentTimeMillis() }, world,
        weekStart = { world.data.settings.weekStart },
    )

fun healStorage(context: Context): Storage {
    val s = LiveStore.get(context)
    return if (s != null && s.healTables.isSealed() && s.healCipher == null) MemoryStorage() else LiveStore.storage(context, "heal", "heal.json")
}

fun baseStorage(context: Context): Storage = LiveStore.storage(context, "home", "home.json")

fun linkStorage(context: Context): Storage {
    val s = LiveStore.get(context)
    return if (s != null && s.linkTables.isSealed() && s.linkCipher == null) MemoryStorage() else LiveStore.storage(context, "link", "link.json")
}

/** The PLAN and LINK integration's own document: people in events and what LINK shows in the calendar. */
/** Notes are only ever in the sealed database document; with no database or no key they are locked, never written to a plain file. */
fun notesStorage(context: Context): Storage? {
    val s = LiveStore.get(context)
    return if (s?.notesCipher != null) DatabaseStorage(s.live, "notes") else null
}

fun placesStorage(context: Context): Storage? {
    val s = LiveStore.get(context)
    return if (s?.notesCipher != null) DatabaseStorage(s.live, "places") else null
}

fun integrationsStorage(context: Context): Storage = LiveStore.storage(context, "integrations", "integrations.json")

fun mintStorage(context: Context): Storage {
    val s = LiveStore.get(context)
    return if (s != null && s.mintCipher != null && s.mintTables.isActive()) DatabaseStorage(s.live, "mint") else MemoryStorage()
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
 * The modules whose sealed rows cannot be opened on this run because the phone's key is not available: their screens
 * show a locked state instead of an empty module (DATA_AND_MIGRATIONS.md 10.4.1).
 */
fun lockedModules(context: Context): Set<app.pokeplan.ui.screens.Module> {
    val s = LiveStore.get(context) ?: return emptySet()
    return buildSet {
        if (s.healTables.isSealed() && s.healCipher == null) add(app.pokeplan.ui.screens.Module.HEAL)
        if (s.mintCipher == null && s.mintTables.isActive()) add(app.pokeplan.ui.screens.Module.MINT)
        if (s.linkTables.isSealed() && s.linkCipher == null) add(app.pokeplan.ui.screens.Module.LINK)
    }
}
