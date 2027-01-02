# Drawings the owner approved, and how to build one

Each drawing shows the look the owner said yes to in December 2026. All names, amounts and events are examples. The art is from the games; credits are in the app.

## Building a screen

1. Read the backlog row, then the rules in the module's file, then `../FEATURES/DESIGN_SYSTEM.md` ("Moving around", "Frames and page layout", "Forms and typed values"). **Where a drawing and a rule differ, the rule wins.** Report the difference.
2. Take one row at a time. Stop and ask when a rule, number, stored field or reward is not written down. Rows marked "ask first" need the owner's yes.
3. Lose nothing: a function without a place in the drawing goes into Menu or More.
4. Shared pieces, not new ones: `ModuleMenuKey` (`screens/ModuleNav.kt`), `SettingLine`, `FormHeadline`, `PageFoot` (`screens/Form.kt`), `Spacing`. Skills to read: `compose-ui`, `spacing-system`.
5. App text: plain and short, no en or em dash, no streaks, no scolding.
6. Tests: one for each new behaviour, expected values from the rules. Keep Back, Undo, saved drafts and screen reader names working. Run a few test classes at a time, one Gradle command at a time.
7. Pictures: `ScreenshotTest.kt` with `-Pscreenshots`, filled with example data, in light, dark and font size 1.3. Look for cut text, uneven gaps and empty pages.
8. **Done means:** rules met, tests pass, and the owner said yes after seeing three pictures side by side for each changed screen: before, the approved design, and the design as built. Say where the build differs. Then delete the row, move its lines in the module file from "Decided, not built" to "As built", and add a fragment in `changes/`.

## Making a new drawing

New drawings come from OpenDesign (the `open-design` skill). Options stay outside Git. Only the one the owner says yes to is saved here as a PNG, with a row in the table below.

## Which drawing belongs to which row

Code is under `composeApp/src/commonMain/kotlin/app/pokeplan/ui/`.

| Drawing | Row | Code | What differs from the drawing |
|---|---|---|---|
| `pokeathlon` | Built | `world/WorldPokeathlon.kt` | Courts are the HeartGold ones; Snow Throw is tapped, not dragged; team pick shows the team and Start first, the roster behind Change team (UI audit) |
| `contests-choosing`, `contests-before`, `contests-show` | Built | `world/WorldContests.kt`, `WorldContestArt.kt`, `WorldGameKit.kt` | The four moves before a show keep the grey frame of a key that is only read. Sprites keep their real sizes, so they are smaller. |
| `region-moves` | Built | `world/WorldGameKit.kt`, `WorldAce.kt`, `WorldDeepDive.kt`, `WorldContests.kt`, `WorldMaison.kt` | - |
| `region-pickers`, `region-pickers-more` | Built | `world/WorldTeamPicker.kt` | An empty place in the Ace Tournament reads Rental |
| `region-battle` | Built | `world/WorldGameKit.kt`, `WorldAce.kt`, `WorldMaisonDuel.kt`, `WorldStadium.kt`, `DiveHud.kt` | - |
| `region-main-key`, `region-main-key-more` | Built | `world/WorldAvenue.kt`, `WorldMaison.kt`, `WorldRescueBase.kt`, `WorldStadium.kt` | An open Super line adds its own row to the Maison's More |
| `region-less-text` | Built | `world/WorldPelago.kt`, `WorldMaisonDuel.kt`, `World.kt` | - |
| `region-headers` | Built | `world/World.kt`, `WorldGameCorner.kt`, `WorldUnderground.kt` | No menu key on the Underground or any other region game (owner, after the drawing) |
| `safari-zone` | REP-402, built, waiting for the owner's yes | `world/WorldSafariContinuous.kt`, `WorldSafariHome.kt`, `WorldSafariMore.kt`, `WorldSafariMap.kt` | The home key that costs money has its own row above Move and Change, so its price is never cut. The happiness bar sits under its reason. News (a prize, an egg, a park event) adds lines above the goals. A courier's parcel turns More into Parcel! |
| `safari-residents` | REP-402, approved 2 January 2027, build waiting for the owner's yes | `world/SafariVoice.kt`, `WorldSafariCare.kt`, `WorldSafariHome.kt`, `WorldSafariMap.kt` | Meals cost 10 instead of 30, because 30 never earned itself back. Things and toys open as two pages, one from Home and one from Play. |
| `plan-tasks` | Built | `plan/AllTasks.kt`, `Tasks.kt`, `Planner.kt` | The Reward line in C is not built: there is one choice in Settings |
| `plan-events-notes` | Built | `plan/DayPlan.kt`, `EventPanels.kt`; `plan/notes/` | - |
| `plan-note-quiz` | Built | `plan/notes/` | - |
| `plan-types-days` | Built (A, B, C), with the type filter in the Menu | `plan/notes/`, `plan/MonthView.kt` | - |
| `plan-more` | Built | `plan/QuickAddBox.kt`, `FromBefore.kt`, `RepeatPage.kt`, `Focus.kt` | - |
| `care` | Built | `care/` | - |
| `care-heal-more` | Built | `heal/` | The break breathes in 4, out 6, with no holds |
| `heal`, then `heal-fuller` | Built | `heal/Heal.kt`, `HealOverview.kt`, `HealTrendChart.kt` | `heal-fuller` is the newer one; use `heal` D for medicines |
| `look-back` | REP-385, screens waiting for the owner's yes | `screens/LookBackPage.kt`, `mint/Mint.kt` | The last two pictures are Mint's card payment (REP-322); the current week reads This week |
| `heal-food` | Built (food), symptoms in `MODULES/HEAL.md` | `heal/` | Figures are examples. The food tables never go into this public repository |
| `small-picks` | Built, screens waiting for the owner's yes | `base/BaseRecipes.kt`, `gear/GearEveryday.kt`, `heal/Heal.kt` | - |
| `mint` | Built | `mint/` | Amounts are dots until tapped (built for widgets). Save stays at the foot of the add form |
| `mint-more` | REP-216 | `mint/` | - |
| `mint-charts`, `mint-charts-more` | Built | `mint/MintReports.kt`, `mint/Activity.kt`, `screens/Charts.kt` | The line about an added account leaves out "of it" |
| `mint-stats-line` | Built | `screens/Me.kt` | - |
| `base`, `base-more` | Built | `base/Base.kt`, `BaseRecipes.kt` | - |
| `base-house` | Built | `base/HouseView.kt` | The pictures of further houses are finished ones |
| `base-next` | Built | `base/BaseLists.kt`, `Base.kt`, `plan/AiChangesUi.kt` | Chore rows have no icon (owner) |
| `base-rest` | Built | `base/Base.kt`, `screens/Settings.kt` | No Module line under Erase data: only Base has kinds |
| `link`, `link-more` | Built | `link/` | No count or bar on the slambook (C in `link-more`) |
| `world`, `world-more` | Built | `world/` | Games: see also D in `skipped` |
| `world-extras` | Built | `world/` | - |
| `gear-launcher` | Built | `gear/`, `launcher/` | - |
| `camera` | Built | `gear/GearCamera.kt` | - |
| `backups` | Built | `screens/Settings.kt` | - |
| `side-panel` | Built | `launcher/SidePanel.kt`, `PanelEditors.kt` | - |
| `pokedex-first-run` | Built | `pokemon/Pokedex.kt`, `screens/Onboarding.kt` | The Pokémon tab keeps its menu list |
| `one-pokemon` | Built | `pokemon/PokemonDetail.kt` | - |
| `level-up-many` | Built | `pokemon/LevelUpMany.kt`, `Collection.kt` | - |
| `settings` | REP-221 | `screens/Me.kt`, `Settings.kt`, each module's settings | Not built: one line for each setting on the module pages that still use fields |
| `empty-locked-dark` | REP-177 | `screens/ModuleGate.kt`, `ModuleParts.kt` | - |
| `skipped` | Built except Voltorb Flip, REP-273 | `screens/QuickFill.kt`, `Cutscenes.kt`, `world/WorldGameCorner.kt`, `launcher/ForecastPage.kt` | B: the place fits the Pokémon's type; the owner sees the list first |
| `guild-walk-and-path`, `guild-upgrade-and-boss`, `guild-along-the-way` | Built | `world/WorldDeepDive.kt`, `DiveChoice.kt`, `DiveRouteMap.kt` | Allies share one line. The ring round your Pokémon and the dots on the maps are pixel squares (owner: no circles). Numbers are examples |
| `team-map` | Built | `world/TripMap.kt` | - |
| `module-scenes` | Built | `screens/ModuleStage.kt` | - |
| `home`, `frames` | Built (Home); REP-177 (fewer frames in BASE, CARE, LINK and WORLD) | `screens/Home.kt`, every module page | - |
| `ai-import` | Built | `screens/AiPromptPage.kt`, `ShareScreen.kt` | The prompt page is built; the third frame is Add to PokéLife instead |
| `calendar-widget` | REP-227, built | `launcher/LauncherWidgets.kt` | The box is the launcher's dialogue box in Plan's orange, not a plain near-black panel (owner, 1 January 2027) |
| `cooking-creator` | Built | `base/CookingCreatorUI.kt`, `CookingLibraryUI.kt` | My kitchen is a group at the top of Explore; servings scaling marks are chips; parts also keep a Summary field |
