# PokéLife

A fun productivity, growth and self-improvement app for Pokémon lovers. Finish a focus timer and an Egg hatches; finish tasks, habits and goals and earn candies and items that level up and evolve your Pokémon. The app is a family of small modules, each its own "region", around one shared collection of Pokémon.

*PokéLife was called PokéPlan until 0.47.0. PokéPlan is now the name of its Plan module. The code packages (`app.pokeplan.*`), this repository and the Android application id keep the old name.*

**Status:** a private project in active development (version in [`VERSION`](VERSION), history in [`CHANGELOG.md`](CHANGELOG.md)). It is not published: the art is the owner's private-use collection and part of it is licensed for non-commercial use only (see [Assets and credits](#assets-and-credits)).

## What is in it

| Module | What it is |
|---|---|
| **Plan** (PokéPlan) | A planner with a focus timer at its centre: Focus (eggs, Deep Focus), tasks with reminders, lists, habits, goals, a day planner and a review. |
| **Heal** | Movement, water, sleep and medicine records, sealed on the phone; reads Health Connect where allowed. |
| **Mint** | Money in exact whole units: accounts, bills, budgets, goals and statement import, sealed on the phone. |
| **Base** | Household upkeep: areas, chores and schedules, supplies, assets and maintenance, warranties and notes. |
| **Link** | People and dates: follow-ups, birthdays and keeping in touch, with no figures in rewards. |
| **Care** | Gentle self-care: routines, calm breaks, a daily diary card, skills, a journal and trends. Private by design: what you write never earns anything. |
| **World** | A Pokémon Mystery Dungeon style adventure. Send expedition teams into dungeons; they climb floors on their own, offline too, and bring back items, treasure and Pokémon to recruit. Five regions (the Mystery Dungeon home world, Kanto, Johto, Hoenn, Sinnoh) with a story told as scenes. |
| **Pokégear** | Everyday tools with a helper Pokémon: calculator, currency and unit converters, timers, world clock, compass, level, sound meter, QR, flashlight and more, all useful without any game. |
| **Launcher** | An optional Android home screen: widget grid, other apps' widgets, a town where your Pokémon walk about, weather, folders and an app list. |
| **Shared** | Home (your buddy), the Pokédex and collection (the National Dex with Mystery Dungeon sprites), the Bag, Pokémon care (candies, friendship, evolution), and Me. |

Rules of the game are written down: [`docs/design.md`](docs/design.md) (the rules the code implements today), [`docs/economy.md`](docs/economy.md) (every reward, sink and cap), [`docs/pokelife/FEATURES/POKEMON_ECOSYSTEM.md`](docs/pokelife/FEATURES/POKEMON_ECOSYSTEM.md) (the modules and the roadmap), [`docs/pokelife/MODULES/WORLD.md`](docs/pokelife/MODULES/WORLD.md) and [`docs/world-story-engine.md`](docs/world-story-engine.md).

## How it is built

A Kotlin Multiplatform rewrite (Android, desktop and web), local-only. Compose Multiplatform draws one UI for all targets in a Game Boy Advance and Mystery Dungeon style; the art is real game art only (nothing is hand-drawn or generated).

| Folder | Role |
|---|---|
| `pokemon-core/` | The Pokémon side: the Dex, rewards, items, hatching, evolution. No UI. |
| `plan-core/`, `care-core/`, `heal-core/`, `mint-core/`, `base-core/`, `link-core/`, `world-core/` | Each module's own rules, no UI. |
| `app-core/` | The rules engine (`GameStore`) and the saved shape (`AppData`). |
| `data/` | The local SQLite database (SQLDelight) that holds the save in per-module tables; Heal and Mint rows are sealed. |
| `composeApp/` | The shared Compose UI. |
| `androidApp/` | The Android host: widgets, launcher, reminders, sensors, torch. |
| `assets/`, `tools/` | The game art and the scripts that fetch it. |
| `legacy-android/` | The original Java app, the reference for the old rules. No longer developed. |

The modules stay independent: one reward owner per real-world action, and Care and World never reach into Plan's internals. The save is local only (no accounts or servers): `GameStore` applies every action to one `AppData`, which the database splits into per-module tables on Android (JSON files on desktop and web). Older saves load unchanged (new fields always have defaults).

## Building

Needs a JDK 17 to 21; Gradle (9.8) downloads itself. Android also needs an Android SDK with `platforms;android-37.0` (`sdk.dir` in `local.properties` or `ANDROID_HOME`).

```sh
./gradlew jvmTest compileKotlinWasmJs        # tests and the web compile check
./gradlew :composeApp:run                    # desktop
./gradlew :composeApp:wasmJsBrowserDevelopmentRun   # web
./gradlew :androidApp:assembleDebug          # the installed build: APK in androidApp/build/outputs/apk/debug/ (the R8 release build is on hold: 0.373.0 did not open)
./gradlew :androidApp:assembleDebug          # a debuggable build for development
```

`./gradlew :composeApp:jvmTest` also renders screens to `composeApp/build/screenshots/*.png`, so a screen can be looked at without a device. Other tools: `:plan-core:simulateEconomy` and `:world-core:simulateWorldEconomy` (the economy reports in `docs/`), `:world-core:storyScript` (every chapter's story and script as Markdown in `docs/world-story-script.md`).

Every merge to `main` is published as the "Latest build" release with the release APK (minified, committed key) (`.github/workflows/release-apk.yml`), and the app updates itself from the version's own release: Me → Settings → About → Updates checks it, downloads a small patch (about 4 MB, rebuilt from the installed APK) or the whole APK, and opens the Android installer. Pull requests are tested by `.github/workflows/ci.yml`. The contributor guide for Claude Code sessions, with the branch and PR rules, is [`CLAUDE.md`](CLAUDE.md).

## Assets and credits

Pokémon sprites, portraits and animations are from the [PMD SpriteCollab](https://github.com/PMDCollab/SpriteCollab) (CC BY-NC 4.0: non-commercial, credit the artists; each artist is named under the Pokédex entry), with mainline sprites from PokeAPI as the fallback. Dungeon tiles, world art, item icons and sound effects are from the Pokémon Mystery Dungeon games, ripped and shared by the community; the font is from [hexparrot/pokemon-assets](https://github.com/hexparrot/pokemon-assets) (MIT); control glyphs are [Pixelarticons](https://github.com/halfmage/pixelarticons) (MIT). Every source, licence and fetch script is listed in [`docs/assets.md`](docs/assets.md). Pokémon and Pokémon Mystery Dungeon are trademarks of Nintendo, Game Freak, Creatures and Spike Chunsoft; this is an unofficial fan project and is not affiliated with them.

## Before any public release

- The APK is signed with the committed `androidApp/pokeplan-debug.keystore`. Move the signing key to protected CI secrets (and rotate it) first.
- Review each asset family's licence in `docs/assets.md`: much of the art is for private use only.

## The original app

PokéPlan began as a native Android (Java) app made by a pair for a mobile development course: a focus timer that hatches Eggs, a task planner whose finished tasks pay Rare and Super Candies, a Pokédex and a Pokémon party. It lives on in [`legacy-android/`](legacy-android/) as the reference for the old rules.
