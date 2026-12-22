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
8. **Done means:** rules met, tests pass, before and after pictures sent, and the owner said yes. Then delete the row, move its lines in the module file from "Decided, not built" to "As built", and add a `CHANGELOG.md` line.

## Which drawing belongs to which row

Code is under `composeApp/src/commonMain/kotlin/app/pokeplan/ui/`.

| Drawing | Row | Code | What differs from the drawing |
|---|---|---|---|
| `plan-tasks` | REP-181 | `plan/AllTasks.kt`, `Tasks.kt`, `Planner.kt` | The Reward line in C goes: one choice in Settings (REP-187) |
| `plan-events-notes` | REP-183 (A, B); C is built | `plan/DayPlan.kt`, `EventPanels.kt`; `plan/notes/` | - |
| `plan-note-quiz` | Built | `plan/notes/` | - |
| `plan-types-days` | REP-151 (B, C); A is built, with the type filter in the Menu | `plan/notes/`, `plan/MonthView.kt` | - |
| `plan-more` | REP-212, REP-183 (B) | `plan/Planner.kt`, `Focus.kt`, `OutstandingReviewBox.kt`, `EventPanels.kt` | - |
| `care` | REP-190 (A to C built) | `care/Care.kt`, `CarePages.kt`, `CareDream.kt`, `CareSpring.kt` | Dream's scene is Mist Rise Forest |
| `care-heal-more` | REP-213; E also REP-214 | `care/Care.kt`, `heal/` | - |
| `heal`, then `heal-fuller` | REP-192, REP-194 | `heal/Heal.kt`, `HealOverview.kt`, `HealTrendChart.kt` | `heal-fuller` is the newer one; use `heal` D for medicines |
| `heal-food` | REP-060 (food), symptoms in `MODULES/HEAL.md` | `heal/` | Figures are examples. The food tables never go into this public repository |
| `mint` | REP-196 | `mint/Overview.kt`, `Activity.kt`, `Accounts.kt`, `Plans.kt`, `Budgets.kt`, `Bills.kt` | Amounts are dots until tapped (built for widgets) |
| `mint-more` | REP-216 | `mint/` | - |
| `base`, `base-more` | REP-198, REP-219 | `base/Base.kt`, `BaseRecipes.kt` | - |
| `base-house` | REP-200 | `base/BaseRoom.kt` | The present decorations no longer fit |
| `link`, `link-more` | Built (`link`), REP-217 | `link/` | No count or bar on the slambook (C in `link-more`) |
| `world`, `world-more` | REP-203, REP-218 | `world/` | Games: see also D in `skipped` |
| `gear-launcher` | REP-205 (A to C), REP-206 (D, E) | `gear/`, `launcher/` | - |
| `camera` | REP-225 | `gear/GearCamera.kt` | - |
| `backups` | REP-226 | `screens/Settings.kt` | - |
| `side-panel` | REP-222 | `launcher/SidePanel.kt`, `PanelEditors.kt` | - |
| `pokedex-first-run` | REP-207, REP-208 | `pokemon/Pokedex.kt`, `screens/Onboarding.kt` | The Pokémon tab keeps its menu list |
| `one-pokemon` | REP-210 | `pokemon/PokemonDetail.kt` | - |
| `settings` | REP-221, REP-162, REP-208, REP-206 (D) | `screens/Me.kt`, `Settings.kt`, each module's settings | - |
| `empty-locked-dark` | REP-220 | `screens/ModuleGate.kt`, `ModuleParts.kt` | - |
| `skipped` | REP-224 | `screens/QuickFill.kt`, `Cutscenes.kt`, `world/WorldGameCorner.kt`, `launcher/ForecastPage.kt` | B: the place fits the Pokémon's type; the owner sees the list first |
| `module-scenes` | REP-191, REP-163 | `screens/ModuleStage.kt` | - |
| `home`, `frames` | REP-179, REP-163 | `screens/Home.kt`, every module page | - |
| `ai-import` | REP-195 | new | The format file must be written first |

**No drawing yet:** CARE's routine editor (REP-228, follows the form style) and the launcher's calendar page (REP-227, the owner did not pick the one shown).
