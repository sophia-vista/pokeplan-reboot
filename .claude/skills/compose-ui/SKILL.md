---
name: compose-ui
description: How the PokéLife Compose UI and Android app are organised and what the buddy, DayBackground and art rule require. Use before changing composeApp or androidApp screens, menus, the buddy, backgrounds, widgets or screenshots.
---

# Compose UI and Android app

Also read `docs/pokelife/FEATURES/DESIGN_SYSTEM.md` and load `spacing-system` before laying out a screen.

- `composeApp/`: the shared Compose UI (`app.pokeplan.ui`; `App()` is the entry; one package per module (`plan/`, `care/`, `heal/`, `mint/`, `base/`, `link/`, `world/`, `gear/`, `pokemon/`), shared screens in `screens/`, the theme and house components in `theme/`; `app-core` and `androidApp` are grouped the same way, see `docs/code-map.md`). The bottom tabs are Home / Modules / Pokémon / Me; places that hold records (the Planner's views, the Pokémon tab, World's Journal, Me) are rows with counts (`MenuList`), never tab pills. `ScreenshotTest` renders screens to `composeApp/build/screenshots/*.png`; `jvmTest` skips it unless tests are named (`./gradlew :composeApp:jvmTest --tests "*ScreenshotTest.collection*"`, render the screens you changed) or `-Pscreenshots` renders them all (CI passes it).
- `androidApp/`: the thin Android application (reminders through `reminders/SharedReminders.kt`, Glance widgets in `widgets/`, the database wiring in `LiveStore.kt`). Widgets and the app share one save; the app calls `GameStore.reload()` when it comes back to the front.
- The buddy never chats: no permanent speech bubble, needs or mood meter; its name and level sit small in a corner (no XP bar, owner 8 December 2026; the stage has no berry button either), and one reaction (like a game emote) happens only for a real event or a tap (`GameStore.buddyEvent()`, an egg hatched or a payout in the last few minutes, celebrated once): a Mystery Dungeon status icon for a tap (`ReactionIcon`: a sparkle, a flame for a Fire type, a heart...; no emoji), its SpriteCollab portrait for an event. It sleeps during focus and hops or eats with its own SpriteCollab animations (`SpriteAction`); `Portrait` and `SpeakerBox` show its face beside text.
- `DayBackground` (composeApp) is the default page behind every screen (`AppBackdrop` swaps in a real scene or dungeon town under a veil when Settings → Look → Background asks): an ordered-dither gradient with a light grain, drawn in code as UI chrome (not art) and tinted by the time of day; screens must not paint their own opaque background over it.
- **Module screens, menus and settings:** the rules are in `DESIGN_SYSTEM.md`, "Moving around" (today screen order, the side menu, where a setting lives). `ModuleMenuKey` in `screens/ModuleNav.kt` is the one menu key; `SettingLine`, `FormHeadline` and `PageFoot` in `screens/Form.kt` are the form style (REP-211). REP-162 and REP-163 are not built.
- Frames follow `docs/pokelife/FEATURES/DESIGN_SYSTEM.md`, "Frames and page layout" (one main box on a module page, open sections below, none on writing, lists, forms, Settings and charts); every control is pixel-drawn with stair corners (`PixelField`, `PixelToggle`, `PixelSlider`, `PixelBar`; no Material rounded parts); module colours follow the rainbow table (Pokégear on top, World at the bottom, red is not chrome); the buddy shows on Home and on the Me trainer card (owner, 29 November 2026); a row's contents share one centre line; and no caption restates what is on the screen (empty states are a title and one action, menu cards an icon and a title).
- Before calling a screen done, look at a real screenshot in both palettes: one per state a change adds (a toggle on and off, a filter, an empty state), with the longest label that state can show, and check no text is clipped (a fixed-height tile clipped the PC's place line in 0.180.0).

## Screenshots, fast
Pictures come from `ScreenshotTest` (`composeApp/src/jvmTest`), written under `composeApp/build/`. All of them take about 12 minutes, so draw only what changed.
- One group: `./gradlew :composeApp:jvmTest --rerun --tests '*ScreenshotTest.planForms' -Pscreenshots` (about 2 to 3 minutes). A wildcard works (`'*ScreenshotTest.task*'`). Add a small test method per area being redesigned, so it can be drawn alone.
- Compile first (`:composeApp:compileTestKotlinJvm`, about 1 to 2 minutes), so an error does not cost a test run.
- Gather every change asked for before redrawing: one run for all of them.
- While it draws, write docs or commit; wait for the finish notice instead of polling.
- Run the screen tests (`SemanticsTest`, `TextCentreTest`, `TokenBudgetTest`, `BackChainTest`, `NavigationTest`) as a second command, only once the pictures look right.
- To show the owner: one picture per screen group, three columns (before, approved design, as built). Take the "before" pictures before changing the code. Crop the drawing to the screen's own column, open the built PNG yourself first, and check its time is newer than your last change.
