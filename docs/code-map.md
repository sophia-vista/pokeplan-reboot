# Code map

Where the code lives and where each module's data is saved. Search this file for the module or word you need; you rarely need to read it whole. Change it in the same pull request as the code it describes.

It holds no rules. Rules are in `docs/pokelife/`, reasons in `docs/decisions/` (one page per module, grouped by source file), and asset sources in `docs/assets.md`.

## How to read it

- Paths leave out the common part. In a rule module, `reward/RewardEngine.kt` means `<module>/src/commonMain/kotlin/app/pokeplan/<package>/reward/RewardEngine.kt`. The package is given in each section.
- In `composeApp` the base is `composeApp/src/commonMain/kotlin/app/pokeplan/ui/`. In `androidApp` it is `androidApp/src/main/kotlin/app/pokeplan/`.
- Tests sit in `commonTest` or `jvmTest` of the same module, usually named after the class.
- Packages, the repository, the application id and some saved names keep old names: `app.pokeplan`, and `home` for BASE in tables, documents and parties.

## How the modules fit

| Module | Depends on | Kind |
|---|---|---|
| `kit-core` | nothing here | Neutral helpers |
| `pokemon-core` | nothing here | Pokémon and reward rules |
| `plan-core`, `care-core`, `world-core` | `kit-core`, `pokemon-core` | Rules |
| `heal-core`, `mint-core`, `base-core`, `link-core` | `kit-core` | Rules that know no Pokémon |
| `integrations-core` | `kit-core`, `plan-core`, `heal-core`, `link-core` | Rules between modules, calendar sync, Huawei Health parsing |
| `app-core` | all of the above | Stores, saving, payment, reminders, platform ports |
| `data` | `app-core` | SQLite database, sealing, backups |
| `composeApp` | `app-core` | All screens |
| `androidApp` | `composeApp`, `data` | The Android app |

The `*-core` modules are Kotlin Multiplatform with only a JVM target and no UI. `data` and `composeApp` have Android and desktop JVM targets. The desktop build exists for tests and screenshots; its entry is `composeApp/src/jvmMain/kotlin/app/pokeplan/ui/Main.kt`.

**The path of one action:** a screen calls a store (`GameStore`, `CareStore`, `HealStore`, `MintStore`, `BaseStore`, `LinkStore`, `NotesStore`). The store uses the rule module and writes its document through `SavedDocument` and `Storage`. A paid action goes from the module's store through its port in `World.kt` to `GameStore`, which asks `RewardEngine` what to pay.

## Where data is saved

The database is `pokelife.db`. Its schema is `data/src/commonMain/sqldelight/app/pokeplan/data/Data.sq`. Stores still read and write one JSON document each; `LiveDocuments` splits it into tables and puts it back together.

| Data | Document name | Shape in code | Tables | Sealed |
|---|---|---|---|---|
| PLAN tasks, lists, events, series, focus history | part of `save` | `AppData` | `plan_*` through `PlanTables` | No |
| PLAN Notes | `notes` | `NotesData` | One row in `live_document` | Yes |
| Pokémon, their places, Dex history, Bag, Poké, reward ledger | part of `save` | `AppData.player` and others | `owned_pokemon`, `pokemon_place`, `dex_history`, `player_progress`, `pokemon_state`, `bag_stack`, `currency_balance`, `reward_event`, `reward_ledger_entry` through `PokemonTables` | No |
| WORLD | part of `save` | `AppData.world` (`WorldData`) | The `save` row in `live_document` | No |
| GEAR | part of `save` | `AppData.gear` (`GearData`), `gearHelpers`, `gearRates` | The `save` row | No |
| App settings, quests, reward log, counters | part of `save` | `AppData`, `Settings` | The `save` row | No |
| CARE | `care` | `CareData` | `care_*` through `CareTables` | Yes, every row |
| HEAL | `heal` | `HealData` | `heal_*` through `HealTables` | Yes, every row |
| MINT | `mint` | `MintData` | `mint_*` through `MintTables` | Yes, every row |
| BASE | `home` | `BaseData` | `home_*` through `BaseTables` | No |
| LINK | `link` | `LinkData` | `link_*` through `LinkTables`; memories, chapters, connections and settings are in `link_state` | Yes, every row |
| LINK photo files | none | `MemoryPhoto` | Files in `filesDir/link-photos/` through `PhotoFiles` | Yes, each file |
| Record links, calendar sync state, event extras | `integrations` | `IntegrationData` | One row in `live_document` | No |
| Snoozed and repeated reminders | none | `HeldReminder` | `reminder_hold` through `ReminderRepository` | No |

`plan_goal` and `plan_review` still hold rows from old saves; no screen edits them.

Outside the database, on the phone:

| What | Where |
|---|---|
| Launcher pages, widgets and side panel | Preferences file `launcher`, encoded by `LauncherPrefs` |
| Weather for the launcher | Preferences file `weather`, kept by `WeatherClient` |
| Camera choices from outside the app | Preferences file `camera_prefs`, `CameraPrefsFile` |
| Waiting bank alerts, and which banks to read | `mint-capture.sealed` and `mint-capture-aside-*.sealed` (`MintCaptureBox`), `mint-capture-scope.sealed` (`MintCaptureScopeBox`) |
| Daily backups on the phone | `filesDir/backups/`, `LiveBackup` |
| Backup folder and its passphrase | Preferences file `offphone`, `OffPhone` |
| Crash record, performance run | `CrashGuard` (`crash_guard`), `AndroidPerfRecorder` (`diagnostics`) |
| Downloaded app updates | `filesDir/updates/`, `AndroidUpdates` |

Every Keystore key is in `data/src/androidMain/kotlin/app/pokeplan/data/KeystoreMintKey.kt`.

## kit-core

Package `app.pokeplan.kit`. Helpers with no domain knowledge.

| Looking for | Where |
|---|---|
| Week and month ranges | `Periods.kt` |
| Month lengths, adding months, month names | `Calendars.kt` |
| Date and clock formats | `DatePattern.kt` (`DatePattern`, `ClockText`) |
| Text search over fields | `SearchQuery.kt` |
| New ids, plurals | `Ids.kt` (`newId`), `Plurals.kt` (`plural`) |
| Result of a rule check (`Ok` or `Refused`) | `Check.kt` |
| Trimming, capping and refusing repeated names | `Names.kt` |
| Quick fill cards and deck | `QuickFill.kt`; each module builds its own cards in `PlanFill`, `MintFill`, `BaseFill`, `LinkFill` |

## pokemon-core

Package `app.pokeplan.core`. Knows nothing about tasks, money or health. The Dex is generated JSON in `pokemon-core/src/commonMain/resources/dex/`.

| Looking for | Where |
|---|---|
| Species, forms, evolutions, regions, Pokédex text | `dex/Dex.kt`, `dex/DexModels.kt`, `dex/DexParser.kt` |
| Egg rarity, hatching time, rarity of a species | `dex/Egg.kt`, `dex/HatchRules.kt`, `dex/Rarity.kt` |
| An owned Pokémon; party ids | `pokemon/OwnedPokemon.kt` (`OwnedPokemon`, `PartyIds`) |
| Stats, natures, moves | `pokemon/StatCalculator.kt`, `pokemon/Nature.kt`, `pokemon/Moveset.kt` |
| Candy, friendship and shiny rules | `pokemon/Rules.kt` |
| Evolution, trials, form changes, cosmetic forms | `pokemon/EvolutionRules.kt`, `pokemon/EvolutionTrials.kt`, `pokemon/FormRoutes.kt`, `pokemon/CosmeticForms.kt` |
| Items, Bag, what an item is for, Mart stock | `pokemon/Items.kt`, `pokemon/ItemGuide.kt`, `pokemon/Shop.kt` |
| Perks: party, held item, ability, Guardian | `pokemon/Perks.kt` |
| Transfer to the Professor | `pokemon/Transfer.kt` |
| Lures; what is still missing from the collection; a person's team; Apricorn Balls | `pokemon/Lures.kt`, `pokemon/CollectionNeeds.kt`, `pokemon/PersonTeams.kt`, `pokemon/ApricornBalls.kt` |
| Special Pokémon: which species, their ways, the meetings | `dex/SpecialSpecies.kt`, `special/SpecialWays.kt`, `special/SpecialMeetings.kt` |
| How often each module finds a Pokémon; type strengths | `life/FindPace.kt`, `dex/TypeChart.kt` (`TypeStrength`: a row for each game) |
| Lifetime marks | `reward/LifetimeMarks.kt` |
| List of GEAR tools (saved by name) | `pokemon/Gear.kt` (`GearTool`) |
| What any event pays | `reward/RewardEngine.kt` (`RewardEngine` and its constants, `ModuleDrops`, `BuddyFind`), with one `reward/*Rewards.kt` per kind: `Effort` (session, achievement), `Befriend` (eggs, visitors), `Care`, `Heal`, `Mint` (and outbreaks), `Base`, `Link` (and Safari visits), `Fill` (small module pay) |
| Version of the reward rules | `reward/RewardRules.kt` (`VERSION`) |
| Candy tables, trainer rank | `reward/CandyReward.kt`, `reward/TrainerRank.kt` |
| Friend Safari, MINT outbreak, launcher town finds | `reward/Safari.kt`, `reward/Outbreak.kt`, `reward/TownFinds.kt` |
| Each module's way to meet Pokémon | `life/Methods.kt`, `life/LifeModule.kt` |
| Region curation report, writes `docs/region-candidates.md` | `./gradlew :pokemon-core:curationReport` |

## plan-core

Package `app.pokeplan.plan`. Rules for PLAN: tasks, lists, events, focus and notes.

| Looking for | Where |
|---|---|
| A task, completing it | `Task.kt`, `TaskRules.kt` |
| Task views, filters, bulk changes, manual order | `TaskViews.kt`, `TaskFilter.kt`, `TaskBulk.kt` |
| Lists, checklists and their reset | `TaskList.kt` |
| Repeats, saved repeats, old frequency targets | `Recurrence.kt`, `RepeatPreset.kt`, `Frequency.kt` (`TargetConversion`) |
| Task templates, typed quick add | `TaskTemplate.kt`, `QuickAdd.kt` |
| Leftover tasks, suggestions | `OutstandingReview.kt`, `PlanSuggestions.kt` |
| Events, repeating events, event reminders | `PlanEvents.kt`, `EventReminders.kt` |
| Pokémon that joins an event | `EventCompanions.kt` |
| Events shown from elsewhere | `CalendarEvents.kt` (`CalendarEvent`) |
| Day timeline and multi-day layout | `DayTimeline.kt`, `SpanLayout.kt`, `PlanCalendar.kt` |
| Focus sessions and the allowed-app grace | `FocusSession.kt` (`FocusRules`), `FocusDuration.kt` |
| Reminders, quiet hours, pick for me, mini-quests | `Reminders.kt`, `Nudges.kt` |
| Streak and rest days | `Streak.kt` |
| Countdowns, tracked days, weekly bonus | `Countdowns.kt`, `Trackers.kt`, `WeeklyBonus.kt` |
| Notes: model, Markdown blocks, note files, quizzes | `notes/Note.kt`, `notes/Markdown.kt`, `notes/NoteFormat.kt`, `notes/Quiz.kt` |
| Old goals, kept only so old saves can be read | `Goal.kt` (`GoalExport` copies them to a note) |
| Simulations, writing `docs/economy-report.md` and `docs/collection-report.md` | `./gradlew :plan-core:simulateEconomy`, `:plan-core:simulateCollection` (`EconomySimulator.kt`, `CollectionSimulator.kt` in `jvmMain`) |

**Store:** `GameStore`, with PLAN's actions as extension functions in `app-core` `plan/` (`TaskActions.kt`, `ListActions.kt`, `EventActions.kt`, `FocusActions.kt`, `TrackerActions.kt`, `MiniQuestActions.kt`, `PlanViews.kt`, `LookBack.kt`), and `NotesStore`.

## care-core

Package `app.pokeplan.care`. Rules for CARE: routines, calm, journal and dreamers.

| Looking for | Where |
|---|---|
| Routines, diary card, journal, calm breaks, settings | `Care.kt` (`CareData`, `CareRules`) |
| Skills and practice | `Skills.kt` |
| Journal prompts, trends | `Prompts.kt`, `CareTrends.kt` |
| Dream visitors and making friends | `Visitors.kt` |
| Care Play with your own Pokémon | `CarePlay.kt` |

**Store:** `CareStore`.

## heal-core

Package `app.pokeplan.heal`. Rules for HEAL.

| Looking for | Where |
|---|---|
| All record types, settings, `HealData` | `HealData.kt` |
| What is valid, what pays, units, the lines on Today | `HealRules.kt` |
| Importing: matching, duplicates, which source wins | `HealImport.kt` (`HealImportPlan`) |
| Insight sentences | `HealInsights.kt` |
| Trend charts, comparisons, sleep days, cycles | `HealTrends.kt` |
| Grouping of daily readings | `ReadingGroups.kt` |

**Store:** `HealStore`. Huawei Health page parsing is in `integrations-core`.

## mint-core

Package `app.pokeplan.mint`. Rules for MINT. Amounts are whole minor units (`Money.kt`).

| Looking for | Where |
|---|---|
| Accounts, categories, transactions, bills, settings, `MintData` | `MintData.kt` |
| The item art for categories and accounts, and the keys and share bar of MINT's pages (`ui/mint`) | `MintPages.kt` |
| Balances, budgets, savings, available money, interest earned, what pays | `MintRules.kt` |
| Overview totals and what they count | `Breakdown.kt`, `OverviewCounts.kt` |
| Pay later and installment plans | `Installments.kt` |
| Bills that group several installments | `MonthlyBills.kt` |
| Card statement cycles | `CardCycles.kt` |
| Paydays, Philippine holidays, days off | `Payday.kt` |
| The review list, money insights and forecast | `ReviewInbox.kt`, `MintInsights.kt` |
| Net position, money in and spent, and categories by week or month | `MintTrends.kt` |
| Reading bank notifications and SMS | `MintCapture.kt` (`CaptureSource`, `CaptureScope`) |

An IOU is an income transaction with `iou = true`, not a table of its own. **Store:** `MintStore`.

## base-core

Package `app.pokeplan.base`. Rules for BASE.

| Looking for | Where |
|---|---|
| Areas, chores, supplies, assets, upkeep, warranties, recipes, settings, `BaseData` | `BaseData.kt` |
| Chore schedules, quantities, due states, search, what pays | `BaseRules.kt` (`Schedules`, `Quantity`) |
| Recipes, scaling, shopping lines | `Recipes.kt` (`RecipeRules`) |
| Reading a recipe from a web page | `RecipeImport.kt` |
| The house chores build: stages, designs, points | `House.kt` |
| Berry plots | `Plots.kt` |

**Store:** `BaseStore`. The house's points and designs are shared state in `AppData`.

## link-core

Package `app.pokeplan.link`. Rules for LINK.

| Looking for | Where |
|---|---|
| People, dates, follow-ups, memories, chapters, photos, settings, `LinkData` | `LinkData.kt` |
| Next dates, follow-up state, groups, search, timeline filters, archive check, what pays | `LinkRules.kt` |
| Profile answers and question sets | `Profile.kt` (`ProfileKit`) |
| Contacts import | `ContactImport.kt` (`ContactImportPlan`) |
| How detailed a memory is, gallery order | `MemoryRichness.kt`, `GalleryOrder.kt` |
| Insights about people | `LinkInsights.kt` |
| Western birth chart, places of birth | `Sky.kt`, `Birthplaces.kt` |
| Chinese birth chart (tables are generated) | `BaZi.kt`, `BaZiTables.kt` |
| Texts for charts and personality types | `LoreWestern.kt`, `LoreChinese.kt`, `LorePersonality.kt` |
| When the Friend Safari is open | `SafariGate.kt` |

**Store:** `LinkStore`.

## world-core

Package `app.pokeplan.world`. Rules and story for WORLD.

| Looking for | Where |
|---|---|
| The saved state, teams, expeditions | `WorldData.kt` |
| The offline simulation; how long the player was away; which wall piece fits | `WorldSim.kt` (`settle`, `nextFloorAt`); `TimeAway.kt`; `WallPieces.kt` |
| Places and wild Pokémon | `Dungeons.kt`, and one file per region such as `KantoDungeons.kt` |
| Region layers, regional forms | `Layers.kt`, `RegionalForms.kt` |
| What happens on a floor, choices, results, modifiers | `FloorEvents.kt`, `Choices.kt`, `Outcomes.kt`, `DungeonModifiers.kt` |
| Team advice, battle roles | `TeamAdvice.kt`, `BattleIdentity.kt` |
| Gathering and battling | `Pursuits.kt` |
| Jobs, legendary quests, evolution trials | `Missions.kt`, `Legends.kt`, `EvolutionTrialSites.kt` |
| Town upgrades, research, cafe, dojo, swap shop | `Progression.kt` |
| Kecleon Shop | `KecleonShop.kt` |
| Explorer rank | `Rank.kt` |
| Which regions are open, their price and step, the restart | `WorldRegions.kt` |
| Next-step hint, journal, scene moments | `WorldGuide.kt`, `Notebook.kt`, `WorldMoments.kt` |
| Game Corner | `GameCorner.kt`, `GameCornerGames.kt` |
| Story text, one file per arc or region | `story/`, listed in `story/StoryCatalog.kt` |
| Story scene model and staging | `story/StoryModels.kt`, `story/SceneState.kt`, `story/ScriptDsl.kt` |
| Economy simulation, printed story script | `./gradlew :world-core:simulateWorldEconomy`, `./gradlew :world-core:storyScript` |
| Galar's Stadium League: seasons, training, battles, graduates | `world-core` `Stadium.kt`; `app-core` `world/StadiumActions.kt`; `composeApp` `ui/world/WorldStadium.kt` |
| Guild Expedition: turns, sections, run upgrades | `world-core` `DeepDive.kt`, `DiveRun.kt`, `DivePerks.kt`, `DivePilot.kt` (walks by itself), `DiveRoute.kt` (paths), `DivePlan.kt` (ways to fight, boss plan), `DiveEvents.kt` (choices), `DiveFloors.kt`, `DiveRangeTable.kt` (generated), `DiveGrid.kt` (fights on `grid/GridBattle.kt`), `DiveStats.kt` (levels, damage); `composeApp` `ui/world/WorldDeepDive.kt`, `DiveFight.kt`, `DiveRouteMap.kt`, `DiveChoice.kt`, `DiveHud.kt`, `DiveMinimap.kt` |
| A team's floor on a small map | `world-core` `TripFloors.kt`; `composeApp` `ui/world/TripMap.kt` |
| Rescue Base | `world-core` `RescueBase.kt`, `RescueFoes.kt`; `composeApp` `ui/world/WorldRescueBase.kt` |
| Kanto's Safari Zone | `world-core` `SafariContinuous.kt`, `SafariFamily.kt`, `Safari.kt`, `SafariIdle.kt`; `composeApp` `ui/world/WorldSafariContinuous.kt` (page), `WorldSafariHome.kt`, `WorldSafariMore.kt`, `WorldSafariMap.kt`, `WorldSafari.kt` (home picker), `WorldSafariIdle.kt` |
| Sinnoh's Underground | `world-core` `Underground.kt`, `UndergroundCamp.kt`; `composeApp` `ui/world/WorldUnderground.kt` and the other `WorldUnderground*` files |
| Unova's Join Avenue | `world-core` `Avenue.kt`, `AvenueIdle.kt`, `AvenueRegulars.kt`; `app-core` `world/AvenueRegularActions.kt`; `composeApp` `ui/world/WorldAvenue.kt`, `WorldAvenueMap.kt` |
| Kalos's Battle Maison | `world-core` `Maison.kt`, `MaisonBattle.kt`, `MaisonChallenge.kt`, `MaisonTeams.kt`; `composeApp` `ui/world/WorldMaison.kt`, `WorldMaisonDuel.kt` |
| Alola's Poké Pelago | `world-core` `Pelago.kt`; `app-core` `world/PelagoActions.kt`; `composeApp` `ui/world/WorldPelago.kt` |
| Hisui's Village Defence | `world-core` `Village.kt`; `app-core` `world/VillageActions.kt`; `composeApp` `ui/world/WorldVillage.kt` |

**Store:** `GameStore`, through the `world...` functions in `app-core` `world/WorldActions.kt`.

## integrations-core

Package `app.pokeplan.integrations`. Rules that join modules or read other apps. No Android code.

| Looking for | Where |
|---|---|
| List of integrations and their status | `Integrations.kt` |
| Two-way phone calendar sync | `CalendarSync.kt`, `CalendarEventMapping.kt`, `ProviderEdit.kt` |
| Extras kept beside an event | `EventEnrichment.kt` (also `RecordRef`, `EventKeys`) |
| Links between records of any module | `RecordLinks.kt` |
| Day agenda, On this day, person timeline | `DayAgenda.kt`, `OnThisDay.kt` |
| LINK dates in PLAN's calendar | `LinkInPlan.kt` |
| Huawei Health: walking the pages, parsing them, what is supported | `huawei/HuaweiWalk.kt`, `huawei/HuaweiRecords.kt`, `huawei/HuaweiSources.kt` |
| Huawei Health: screen capture model, buttons | `huawei/HuaweiProbe.kt`, `huawei/HuaweiControls.kt` |

**Store:** `IntegrationStore`, in `app-core` `integrations/PlanPeople.kt`. The sync runner is `integrations/PlanCalendarSync.kt` beside it.

## app-core

Package `app.pokeplan.app`. The app without a screen: stores, payment, saving, reminders and platform ports.

| Looking for | Where |
|---|---|
| Any Pokémon, Bag or party action | the `GameStore` extensions beside `GameStore.kt`: `PartyActions.kt`, `GrowthActions.kt` (candy, many at once by `LevelPlan` in `pokemon-core`, evolution, items), `PcActions.kt`, `MartActions.kt`, `TeamActions.kt` |
| What a life module's record pays and writes | `LifePayments.kt`, `ModuleActions.kt`, `TownActions.kt` (encounters, outbreaks, town finds, tutorial eggs) |
| Reward log, ledger note, granted Pokémon or item | `StoreLog.kt`, `StoreGrants.kt` |
| Mini-quests, trackers, countdowns | `plan/MiniQuestActions.kt`, `plan/TrackerActions.kt` |
| Any task, list, event or focus action | `plan/TaskActions.kt`, `plan/ListActions.kt`, `plan/EventActions.kt`, `plan/FocusActions.kt` |
| The shape of the main save, app settings | `AppData.kt` (`AppData`, `Settings`, `GearData`) |
| Save migrations | `AppDataMigrations.kt` |
| AI answer files: parse, preview, apply, export; what each module can take | `ai/AiAnswers.kt`, `ai/AiTarget.kt`, `ai/<Module>Targets.kt` (screen in composeApp `ShareScreen.kt`, results and settings in `plan/AiChangesUi.kt`) |
| Module stores | `care/CareStore.kt`, `heal/HealStore.kt`, `mint/MintStore.kt`, `base/BaseStore.kt`, `link/LinkStore.kt`, `notes/NotesStore.kt` |
| How a module pays | `World.kt` (`CareWorld`, `HealWorld`, `MintWorld`, `BaseWorld`, `LinkWorld`) |
| One shape for paid life actions, egg meters, Pokémon methods | `life/LifeLedger.kt` |
| Daily and weekly limits | `Counters.kt` |
| Reward log, tutorial eggs, Mini-quest rules | `RewardLog.kt`, `TutorialEggs.kt`, `plan/Nudges.kt` |
| Mini-quests from module records: picking, ticking, wording | `plan/MiniQuestRecords.kt` (composeApp opens the stores in `screens/MiniQuestLinks.kt`) |
| Where a Pokémon is: party, team, helper, PC | `Places.kt` |
| PC sorting, spare copies, the running count of transfers | `PcView.kt`, `PcSpares.kt`, `TransferTally.kt` |
| Pokédex "Where to find", form Dex | `DexLocations.kt`, `FormDex.kt` |
| Buddy reactions | `BuddyMood.kt` |
| Special Pokémon: progress, waiting meetings, joining | `special/SpecialFinds.kt`, `special/SpecialState.kt`, `special/SpecialActions.kt` |
| Lures in use, outbreaks, lifetime marks | `LureActions.kt`, `Outbreaks.kt`, `MarkActions.kt` |
| Saved places, arriving and leaving | `PlacesStore.kt`, `platform/PlaceServices.kt` |
| WORLD actions, alerts, digest | `world/WorldActions.kt`, `world/WorldAlerts.kt`, `world/WorldDigest.kt` |
| GEAR helpers, timers, stopwatch | `gear/GearActions.kt`, `gear/GearTimers.kt` |
| Tasks linked to chores | `plan/TaskLinks.kt` |
| Which reminder may fire and when | `reminders/ReminderPolicy.kt`, `reminders/ReminderAdapters.kt` |
| Each module's reminders | `CareReminders`, `HealReminders`, `MintReminders`, `BaseReminders`, `LinkReminders`, in the module's folder |
| Opening, updating and recovering a document | `storage/SavedDocument.kt` |
| The storage port, background writing, locks | `storage/Storage.kt`, `storage/StoreWrites.kt`, `storage/StoreLock.kt` |
| Typed times and durations | `ExactInput.kt` |
| Performance report, crash loop check | `diag/Diagnostics.kt`, `diag/PerfTally.kt`, `CrashLedger.kt` |
| Which modules are shown or hidden, or muted | `ModulesInUse.kt` (`ModulesInUse`, `uses`, `mutedReminderModules`) |

**Platform ports** (`platform/`) are interfaces that `androidApp` fills in: `BackupAccess`, `CalendarSource`, `ContactSource`, `DeviceGate`, `HealthSource`, `MessageCapture`, `NoteFiles`, `ImageWorkshop`, `MediaWorkshop`, `ExifWorkshop`, `LocketProbe`, `SensorFeed`, `GearServices`, `Torch`. File, picture and app choosers are in `platform/Integrations.kt`.

## data

Package `app.pokeplan.data`. SQLDelight on SQLite. Code shared by Android and desktop is in `commonMain` and `javaMain`.

| Looking for | Where |
|---|---|
| The schema | `Data.sq` |
| Numbered migrations; committed older schemas | `data/src/commonMain/sqldelight/migrations/`, `data/src/commonMain/sqldelight/databases/` |
| Opening the database, transactions | `DataStore.kt` |
| Documents to tables and back, one-time moves, backup snapshot | `LiveDocuments.kt` |
| One module's tables | `PlanTables.kt`, `PokemonTables.kt`, `CareTables.kt`, `HealTables.kt`, `MintTables.kt`, `BaseTables.kt`, `LinkTables.kt` |
| Sealing rows, locked-module errors | `RowCipher.kt`, `AesGcmCipher.kt` |
| Android Keystore keys | `KeystoreMintKey.kt` (all of them) |
| Backup file, sealed with a passphrase | `BackupArchive.kt` (zip), `BackupBundle.kt` (older JSON), `PassphraseSealer.kt`, `Pbkdf2Sealer.kt` |
| Daily and off-phone backup copies | `LiveBackup.kt`, `OffPhoneBackup.kt`, `BackupRetention.kt` |
| Typed rows for Pokémon and the reward ledger, used by `PokemonTables` | `PokemonRepository.kt`, `EconomyRepository.kt` |
| Check of every migration | `./gradlew :data:jvmTest` |

## composeApp

Package `app.pokeplan.ui`. All screens, for every module. `App()` in `App.kt` is the entry point.

### Shell and shared parts

| Looking for | Where |
|---|---|
| Tabs, places the app can be sent to, the app's UI state | `App.kt` (`Tab`, `Place`, `AppModel`, `AppLaunch`) |
| Loading a module's store when it is first needed | `ModuleHandle.kt`, `screens/ModuleGate.kt` (also the screen lock) |
| List of modules, Modules tab, PLAN's sections, "Modules I use" | `screens/Modules.kt` (`Module`, `PlanSection`, `uses`) |
| The **Menu** key, the side menu and the Jump to search | `screens/ModuleNav.kt` (`ModuleMenuKey`, `SideMenu`, `jumpTargets`); form pieces in `screens/Form.kt` (`SettingLine`, `FormHeadline`, `PageFoot`) |
| Each module's list of sections | The `...Section` enum in its main file, such as `MintSection` |
| Menus, section pages with Back, page transitions | `screens/Menu.kt` (`MenuGrid`, `SectionScaffold`, `ScreenSwitch`) |
| Lead Pokémon scene of a module | `screens/ModuleStage.kt` (`ModuleLeadStage`) |
| Home | `screens/Home.kt`, `HomeToday.kt`, `HomeAgenda.kt`, `HomeModules.kt` (module rows), `HomeActions.kt`, `HomeOpportunities.kt` |
| Me and its pages (one line for each group of settings), backups, privacy, help, the "In Me" foot of module Settings (`InMe`) | `screens/Me.kt`, `screens/LookBackPage.kt` (Look back in Stats), `screens/Settings.kt`, `screens/Help.kt`, `screens/BackupsPage.kt` |
| The launcher's temperature unit and settings page reached from Me | `launcher/LauncherAccess.kt` (composeApp), `launcher/AndroidLauncherAccess.kt` (androidApp) |
| AI prompt page; What's new | `screens/AiPromptPage.kt`; `WhatsNew.kt`, `screens/Changelog.kt` |
| Diagnostics page, credits | `screens/DiagnosticsSettings.kt`, `screens/Credits.kt` |
| Onboarding, tutorials | `screens/Onboarding.kt`, `screens/Tutorials.kt` |
| New Pokémon scenes, reward messages | `screens/Cutscenes.kt`, `screens/RewardToasts.kt`, `RewardText.kt` (`nextPokemonStep` for the next Pokémon) |
| Quick fill | `screens/QuickFill.kt` |
| Choice after a damaged database, and the frame of a question before the app opens (`StartupQuestion`) | `screens/RecoveryChoice.kt` |
| An update that is held: no room, no copy, not finished | `screens/UpdateHeld.kt` |
| Forms, date picker, typed times | `screens/Form.kt`, `screens/DatePicker.kt`, `screens/ExactFields.kt` |
| Confirm, record rows, archived list, empty state | `screens/ModuleParts.kt`, `screens/Components.kt` |
| The one page every module opens on, today boxes, what a form keeps when closed | `screens/ModuleHome.kt`, `screens/TodayStack.kt`, `screens/Drafts.kt` |
| Tabs, chips, dropdown, swipe row, pull-down search | `screens/Tabs.kt`, `screens/SwipeRow.kt`, `screens/PullReveal.kt` |
| Colours, spacing, sizes | `theme/PixelTheme.kt` (`Pixel`, `Spacing`, `Sizes`) |
| Module colours and scenes | `theme/RegionLook.kt` |
| Keys, dialogue frame, fields, switches | `theme/Controls.kt`, `theme/DialogueFrame.kt`, `theme/Fields.kt`, `theme/PixelInputs.kt` |
| Accordion, header, notices | `theme/ThemeWidgets.kt` |
| Dialogue font, and the Chinese pixel font fallback (`PmdWide`) | `theme/PmdFont.kt` |
| Drawing sprites, animations, portraits, item icons | `Sprite.kt`, `AnimatedSprite.kt`, `Portrait.kt` |
| Where a Pokémon's feet and shadow go, in the app and its widgets | `SpriteGround.kt` (`footing`), drawn by `SpriteEngine.kt` |
| Sound effects and cries | `Cries.kt` (`Sfx`), `CryVoice.kt`, `UiSound.kt` |
| Background and scenes behind pages | `DayBackground.kt`, `AppBackdrop.kt`, `Background.kt`, `Scene.kt` |
| Motion and Reduce motion | `Ease.kt`, `PixelMotion.kt`, `theme/Reveal.kt` |
| Undo and message bar | `Feedback.kt` |
| Photo viewer for every module (More: slideshow, thumbnails, save a copy, open elsewhere) | `media/PhotoViewerScreen.kt`, `media/MediaItem.kt` |
| App updates and small patches | `updates/Updates.kt`, `updates/Patch.kt` |
| Copying assets into the app | `prepareComposeAssets` in `composeApp/build.gradle.kts` |
| Pokémon type colours | `theme/TypeColors.kt` |

### Pages between modules (`integrations/`)

| Looking for | Where |
|---|---|
| Linked records, opening one and going Back | `integrations/LinkedRecords.kt` |
| "Start from" actions | `integrations/StartFrom.kt` |
| Items on the agenda | `integrations/AgendaGather.kt` |
| Calendar sync card | `integrations/CalendarSyncCard.kt` |
| People and memories on an event | `integrations/EventPeople.kt`, `integrations/EventMemories.kt` |

### Life modules, WORLD and the Pokémon tab

| Looking for | Where |
|---|---|
| PLAN Today and quick add | `plan/Planner.kt` (`PlanView`) |
| PLAN Tasks, lists, bulk select | `plan/Tasks.kt`, `plan/TaskPage.kt`, `plan/AllTasks.kt`, `plan/Lists.kt`, `plan/TaskSelection.kt` |
| PLAN Events: day, month, event forms | `plan/EventsScreen.kt`, `plan/EventList.kt`, `plan/EventForm.kt`, `plan/DayPlan.kt`, `plan/MonthView.kt`, `plan/EventPanels.kt`, `plan/DeviceEventPanel.kt` |
| PLAN countdowns, tracked days, places, repeats | `plan/CountdownsPage.kt`, `plan/TrackedDays.kt`, `plan/PlacesPage.kt`, `plan/RepeatPage.kt` |
| PLAN Focus; progress charts shown in Me | `plan/Focus.kt`, `plan/Growth.kt` |
| PLAN Notes: list, one note, quiz, quiz questions | `plan/notes/Notes.kt`, `plan/notes/NoteScreen.kt`, `plan/notes/QuizScreen.kt`, `plan/notes/QuizEdit.kt` |
| CARE | `care/Care.kt` (Today, routines, skills list), `care/CarePages.kt` (Dream's days, a day, Check in, Write), `care/CareRoutines.kt` (routine editor, step by step), `care/CareHistory.kt` (a routine's days done), `care/CareSettings.kt` (CARE's Settings), `care/CareCalm.kt` (breathing break), `care/CareSkill.kt` (a skill), `care/CareTrendsPage.kt` (Trends in Me), `care/CareDream.kt` (both scenes, visitors, Care Play), `care/CareSpring.kt` (scene art) |
| HEAL Activity, records, forms, settings | `heal/Heal.kt` |
| HEAL Today list and footed pages | `heal/HealToday.kt` |
| HEAL metric page top and period calendar | `heal/HealMetric.kt` |
| HEAL visits, symptoms and notes | `heal/HealRecords.kt` |
| HEAL food: the day by meal, adding, foods and recipes | `heal/HealFood.kt`, rules in `heal-core` `Food.kt`, barcodes and Open Food Facts in `heal-core` `FoodImport.kt` and `heal/FoodLookupClient.kt` |
| HEAL Body, charts, exercises | `heal/HealOverview.kt`, `heal/HealTrendChart.kt`, `heal/Exercises.kt` |
| HEAL goals, scenes | `heal/HealGoals.kt`, `heal/HealScenes.kt` |
| HEAL connections, Huawei reader | `heal/HealConnections.kt`, `heal/HealHuawei.kt` |
| MINT shell and Overview | `mint/Mint.kt`, `mint/Overview.kt` |
| MINT accounts, card look, Receive money QR | `mint/Accounts.kt`, `mint/AccountList.kt`, `mint/CardColor.kt` |
| MINT transactions, budgets, bills | `mint/Activity.kt`, `mint/Budgets.kt`, `mint/Bills.kt` |
| MINT credit, installments, paydays | `mint/Plans.kt`, `mint/CardDays.kt`, `mint/Paydays.kt` |
| MINT waiting records and interest; review | `mint/Interest.kt`, `mint/MintReview.kt` |
| MINT Reports and its charts; the shared chart parts | `mint/MintReports.kt`; `screens/Charts.kt` |
| Outbreak pick, MINT settings | `mint/OutbreakPanel.kt`, `mint/MintSettings.kt` |
| BASE | `base/Base.kt` (page shell, Today, record forms, Things), `base/BaseLists.kt` (Chores, Done before, Stock, Shopping), `base/RecordPages.kt` (a chore, a supply, an item), `base/BaseRecipes.kt`, `base/CookView.kt`, `base/HouseView.kt`, `base/BerryPlots.kt` |
| LINK Today, People, settings | `link/Link.kt`, `link/TodayPage.kt`, `link/LinkPages.kt` (scenes and shared rows) |
| LINK one person, Reminders | `link/PersonPage.kt`, `link/PersonCard.kt`, `link/LinkProfile.kt`, `link/Connections.kt`, `link/RemindersPage.kt` |
| LINK memories, gallery, one memory | `link/Memories.kt`, `link/MemoryDetail.kt` |
| LINK contacts, video frame | `link/ContactImportView.kt`, `link/VideoFramePicker.kt` |
| WORLD daily board and chains, honours | `world-core` `DailyBoard.kt`, `Honours.kt`; contests in `Contests.kt`, `ContestStage.kt` (one turn and the rivals) and `ContestMoves.kt` (move data), Pokéathlon festival in `Pokeathlon.kt`, its games in `AthlonGames.kt` and `AthlonGamesMore.kt` |
| Battle systems: grid turns, move effects | `world-core` `grid/GridBattle.kt` (move rules from `DiveMoves.kt`); `composeApp` `ui/battle/MoveEffects.kt`; `tools/sprites/extract_sky_moves.py` |
| Paldea's Ace Tournament: full Pokémon battles | `world-core` `AceTournament.kt`, `AceFoes.kt`; `app-core` `world/AceActions.kt`; `composeApp` `ui/world/WorldAce.kt`, `AceEngineHost.kt`; `tools/paldea/engine.js` |
| A team now ready for a whole place | `world-core` `WorldData.kt` (`nowReady`) |
| WORLD all teams, contests, Pokéathlon, honours screens | `world/WorldAllTeams.kt`, `world/WorldContests.kt`, `world/WorldBlender.kt`, `world/WorldFestival.kt`, `world/WorldContestArt.kt`, `world/WorldTeamPicker.kt` (every team picker), `world/WorldPokeathlon.kt`, `world/WorldShows.kt` (shared rows), `pokemon/HonoursBox.kt` |
| WORLD pages, expeditions, teams | `world/World.kt` (router), `WorldToday.kt`, `WorldMap.kt`, `WorldSend.kt`, `WorldShop.kt`, `WorldTownSquare.kt` |
| WORLD gather and battle, speed and reports | `world/WorldPursuits.kt`, `world/WorldSpeed.kt` |
| WORLD story player, voices, jobs text | `world/StoryPlayer.kt`, `world/StoryLog.kt`, `world/StoryCues.kt`, `world/SkyBarks.kt`, `world/SkyJobs.kt` |
| WORLD game kit: pause, save and leave, book lines, floor tiles, purse, day bar, picked frame | `world/WorldGameKit.kt` |
| WORLD art, Game Corner | `world/WorldArt.kt`, `world/WorldGameCorner.kt`, `world/WorldGames2.kt`, `world/WorldGateRun.kt` |
| WORLD region games' screens | See `world-core` above, one row for each game |
| Pokémon tab and PC | `pokemon/Collection.kt`; levelling many at once `pokemon/LevelUpMany.kt` |
| One Pokémon, Pokédex, Bag, Mart | `pokemon/PokemonDetail.kt`, `pokemon/Pokedex.kt`, `pokemon/Bag.kt`, `pokemon/Mart.kt` |
| Lures, a found Pokémon, Apricorn Ball choice, using an item | `pokemon/Lures.kt`, `pokemon/EncounterPopup.kt`, `pokemon/BallPick.kt`, `pokemon/ItemUse.kt` |
| Special Pokémon page, lifetime marks | `screens/Special.kt`, `screens/MarksBox.kt` |
| Parties, perks, Guardians, module methods | `pokemon/PartyPanel.kt`, `pokemon/PerksPanel.kt`, `pokemon/Guardians.kt`, `pokemon/MethodPanel.kt` |

### GEAR (`gear/`)

| Looking for | Where |
|---|---|
| GEAR's page, tool list and categories | `gear/Gear.kt`, `gear/ToolCatalog.kt` |
| Calculator, everyday sums, units | `gear/CalcEngine.kt`, `gear/Everyday.kt`, `gear/UnitCatalog.kt` |
| Currency, rates | `gear/GearCurrency.kt`, `gear/Currencies.kt`, `gear/Rates.kt` |
| Timers, stopwatch, world clock | `gear/GearTime.kt`, `gear/GearClock.kt` |
| Compass and level, flashlight | `gear/GearSensors.kt`, `gear/GearLight.kt` |
| Waypoints, sound meter, QR codes, network | `gear/GearField.kt` |
| Picker, coin | `gear/GearRandom.kt` |
| Images, GIFs, media, EXIF | `gear/GearImages.kt`, `gear/GifEncoder.kt`, `gear/MediaPlan.kt`, `gear/GearExif.kt` |
| Camera and its guides | `gear/GearCamera.kt`, `gear/CompositionGuides.kt`, `gear/CameraPlatform.kt` |
| Locket photo dater | `gear/GearLocket.kt` |

### Launcher (`launcher/`)

| Looking for | Where |
|---|---|
| Launcher screen and what it needs from Android | `launcher/LauncherScreen.kt` (`LauncherHost`) |
| Saved launcher settings | `launcher/LauncherModel.kt` (`LauncherPrefs`) |
| Pages, widget grid, own widgets, other apps' widgets | `launcher/GridPage.kt`, `launcher/WidgetGrid.kt`, `launcher/LauncherWidgets.kt`, `launcher/HostedWidgets.kt` |
| Side panel | `launcher/SidePanel.kt`, `launcher/PanelModel.kt`, `launcher/PanelTiles.kt`, `launcher/PanelEditors.kt` |
| Clock band and app band on the home page | `launcher/Bands.kt` |
| Pokémon walking in the town | `launcher/Town.kt`, `launcher/TownBehavior.kt`, `launcher/TownQuirks.kt` |
| Dungeon floors, traps, tiles | `world-core` `floor/FloorGenerator.kt`, `floor/FloorStyles.kt` (each dungeon's real settings; `floor/FloorTable.kt` is written by `tools/tiles/floor_styles.py`), `launcher/DungeonFloor.kt`, `launcher/TownFloor.kt` |
| Town maps from the games | `launcher/TownMapFloor.kt` |
| Weather and forecast | `launcher/Forecast.kt`, `launcher/ForecastPage.kt`, `launcher/WeatherLayer.kt` |
| Launcher boxes, menus and settings lines | `launcher/PmdUi.kt`, `launcher/LauncherControls.kt` |

## androidApp

Package `app.pokeplan`. It wires the ports, the database and the system to `App()`. Classes the manifest names keep their package.

| Looking for | Where |
|---|---|
| Start-up, shares, shortcuts, permissions | `MainActivity.kt` |
| A picture or video opened from the phone's files | `ViewMediaActivity.kt` |
| Opening the database, one-time moves, recovery | `LiveStore.kt` |
| Which storage each store uses; stores for widgets | `SaveFile.kt` (`widgetStore`) |
| Backups: restore, daily job, folder off the phone | `AndroidBackups.kt`, `BackupWorker.kt`, `OffPhone.kt`, `SafBackupFolder.kt` |
| Erase everything | `DeviceReset.kt` |
| Crash handling and launcher safe mode | `CrashGuard.kt`, `launcher/SafeMode.kt` |
| LINK photo files | `AndroidPhotoFiles.kt` |
| Launcher activity, weather requests | `launcher/LauncherActivity.kt`, `launcher/WeatherClient.kt` |
| Camera from outside the app, Quick Settings tiles | `CameraActivity.kt`, `QuickTiles.kt` |
| Home screen widgets | `widgets/GlanceWidgets.kt`, `widgets/TodayList.kt`, `widgets/WidgetArt.kt` |
| Alarms and notification channels | `reminders/Alarms.kt` |
| Every module's reminders | `reminders/SharedReminders.kt` |
| Timer, streak and expedition alerts | `reminders/AppAlerts.kt` |
| Focus notification | `reminders/FocusService.kt` |
| Bank notifications and SMS | `capture/MintNotificationService.kt`, `capture/MintSmsReceiver.kt`, `capture/AlertReader.kt` |
| Health Connect | `health/AndroidHealthConnect.kt` |
| Huawei Health reader | `huawei/AndroidHuaweiReader.kt`, `huawei/HuaweiScreenService.kt` |
| Locket reader | `locket/LocketService.kt`, `locket/LocketRunner.kt` |
| Phone calendar, contacts | `platform/AndroidCalendars.kt`, `platform/AndroidContacts.kt` |
| Sound, sensors, camera, updates and the other ports | `platform/`, one `Android...` class per port |
| Performance recorder | `diag/AndroidPerfRecorder.kt` |
| Permissions, services, share entries | `androidApp/src/main/AndroidManifest.xml` |

## tools and assets

`assets/` holds the game assets that ship. `rip/` holds raw Explorers of Sky files the tools cut from. The `game-assets` skill explains how to run the tools.

| Looking for | Where |
|---|---|
| Generating the Dex JSON | `tools/species/generate.py`, `tools/species/custom_forms.txt` |
| Which species each module's region holds | `tools/species/regions/` |
| Fetching sprites, cries, items, scenes, sounds | `tools/sprites/fetch.py` and the other `fetch_` scripts; their source commit in `tools/sprites/pins.py` |
| Mystery Dungeon sprites, head points and ground points | `tools/sprites/fetch_pmd.py`, `tools/sprites/refresh_pmd.py`, `tools/sprites/fetch_heads.py`, `tools/sprites/fetch_ground.py` |
| Status icons, emotes, trap effects and trap sounds | The `cut_` scripts and `tools/sprites/rescue_trap_sfx.py` |
| Emerald's sounds, from the game's own data | `tools/sprites/render_emerald_sfx.py` |
| Red Rescue Team's sounds and their own names, from the game's data | `tools/sprites/render_rescue_sfx.py` |
| Which sound a battle turn makes | `ui/battle/BattleSounds.kt` |
| Which sounds a turn of Guild Expedition makes | `ui/world/DiveSounds.kt` |
| Maps, audio and effects out of the games | The `extract_` scripts in `tools/sprites/` |
| Scene crops for pages | `tools/sprites/compose_hot_spring.py`, `tools/sprites/compose_link_scenes.py` |
| Dungeon floor tiles | `tools/tiles/` |
| Unpacking Explorers of Sky | `tools/rip/rip_sky.py` |
| Weather tiles and colours | `tools/weather/` |
| Dialogue font | `tools/fonts/` |
| Chinese calendar tables | `tools/link/generate_bazi.py` |
| Story placement sheets, trap GIFs | `tools/story/placement_sheets.py`, `tools/reel/trap_gifs.sh` |
| Update patches and manifests | `tools/update/make_patch.py`, `tools/update/write_release_manifest.py` |
| Accessibility check on a phone | `tools/ui-check/` |

## Tests

| Looking for | Where |
|---|---|
| Rule tests | `<module>/src/commonTest`, run with `./gradlew :<module>:jvmTest` |
| Store tests and the fake clock | `app-core/src/commonTest` (`FakeClock`) |
| Reading old saves | `app-core/src/commonTest/kotlin/app/pokeplan/app/SaveCompatibilityTest.kt`, `app-core/src/jvmTest/resources/fixtures/` |
| Fixed results of the reward engine | `GoldenVectorTest` in `pokemon-core` |
| Tables, migrations, sealing, backups | `data/src/jvmTest` |
| Pictures of screens | `ScreenshotTest` in `composeApp/src/jvmTest`, output in `composeApp/build/screenshots/`; skipped unless named or run with `-Pscreenshots` |
| Labels and touch sizes | `SemanticsTest` |
| Bundled assets exist | `PmdAssetsTest`, `ItemIconAssetsTest`, `SfxAssetsTest`, `FloorAssetsTest` |
| Android tests on the JVM (Robolectric) | `androidApp/src/test`, starting at `AndroidTestBase`; `./gradlew :androidApp:testDebugUnitTest` |
| CI and releases | `tools/update/version.py`, `.github/workflows/release-apk.yml` |

## Elsewhere

The original Java app is in the history: `git show 46f2208f9:legacy-android/`.
