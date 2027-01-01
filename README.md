# PokéLife

A fun productivity, growth and self-improvement app for Pokémon lovers. Finish a focus timer and an Egg hatches; finish tasks and routines and earn candies and items that level up and evolve your Pokémon. The app is a family of small modules, each its own "region", around one shared collection of Pokémon.

*PokéLife was called PokéPlan until 0.47.0. PokéPlan is now the name of its Plan module. The code packages (`app.pokeplan.*`), this repository and the Android application id keep the old name.*

**Status:** a private project in active development (versions are the release tags, history in [`CHANGELOG.md`](CHANGELOG.md) and `changes/`). It is not published: the art is the owner's private-use collection and part of it is licensed for non-commercial use only (see [Assets and credits](#assets-and-credits)).

## What is in it

| Module | What it is |
|---|---|
| **Plan** (PokéPlan) | A planner with a focus timer at its centre: Focus (eggs, Deep Focus), tasks with reminders and lists, events, and notes with quizzes. |
| **Heal** | Movement, food, water, sleep, medicine, symptom and visit records, sealed on the phone; reads Health Connect and Huawei Health where allowed. |
| **Mint** | Money in exact whole units: accounts, bills, budgets, savings targets, installments and card statements, sealed on the phone. |
| **Base** | Household upkeep: areas, chores and schedules, supplies, belongings and their upkeep, warranties and recipes. |
| **Link** | People and dates: follow-ups, birthdays and keeping in touch, with no figures in rewards. |
| **Care** | Gentle self-care: routines, calm breaks, a daily diary card, skills, a journal and trends. Private by design: what you write never earns anything. |
| **World** | A Pokémon Mystery Dungeon style adventure. Send expedition teams into dungeons; they climb floors on their own, offline too, and bring back items, treasure and Pokémon to recruit. Twelve regions, from the Mystery Dungeon home world and Kanto to Paldea and Hisui, each with a story told as scenes and a game of its own, and a Game Corner of small games. |
| **Gear** | Everyday tools with a helper Pokémon: calculator, currency and unit converters, timers, world clock, compass, level, sound meter, QR, flashlight and more, all useful without any game. |
| **Launcher** | An optional Android home screen: widget grid, other apps' widgets, a town where your Pokémon walk about, weather, a side panel and an app list. |
| **Shared** | Home (your buddy), the Pokédex and collection (the National Dex with Mystery Dungeon sprites), the Bag, Pokémon care (candies, friendship, evolution), and Me. |

Rules of the game are written down: [`docs/design.md`](docs/design.md) (the rules the code implements today), [`docs/economy.md`](docs/economy.md) (every reward, sink and cap), [`docs/pokelife/FEATURES/POKEMON_ECOSYSTEM.md`](docs/pokelife/FEATURES/POKEMON_ECOSYSTEM.md) (how Pokémon are found, raised and collected), [`docs/pokelife/MODULES/WORLD.md`](docs/pokelife/MODULES/WORLD.md) and [`docs/pokelife/FEATURES/STORIES.md`](docs/pokelife/FEATURES/STORIES.md). Every PokéLife rule and its owner: [`docs/pokelife/README.md`](docs/pokelife/README.md). All documentation, grouped: [`docs/README.md`](docs/README.md). Open work: [`docs/pokelife/IMPLEMENTATION_BACKLOG.md`](docs/pokelife/IMPLEMENTATION_BACKLOG.md).

## How it is built

A Kotlin Multiplatform rewrite (Android, with a desktop build for development), local-only. Compose Multiplatform draws one UI for both in a Game Boy Advance and Mystery Dungeon style; the art is real game art only (nothing is hand-drawn or generated).

| Folder | Role |
|---|---|
| `pokemon-core/` | The Pokémon side: the Dex, rewards, items, hatching, evolution. No UI. |
| `plan-core/`, `care-core/`, `heal-core/`, `mint-core/`, `base-core/`, `link-core/`, `world-core/` | Each module's own rules, no UI. |
| `app-core/` | The rules engine (`GameStore`) and the saved shape (`AppData`). |
| `data/` | The local SQLite database (SQLDelight) that holds the save in per-module tables; Heal and Mint rows are sealed. |
| `composeApp/` | The shared Compose UI. |
| `androidApp/` | The Android host: widgets, launcher, reminders, sensors, torch. |
| `assets/`, `tools/` | The game art and the scripts that fetch it. |

The modules stay independent: one reward owner per real-world action, and Care and World never reach into Plan's internals. The save is local only (no accounts or servers): `GameStore` applies every action to one `AppData`, which the database splits into per-module tables. Older saves load unchanged (new fields always have defaults).

## Building

Needs a JDK 17 to 21; Gradle (9.8) downloads itself. Android also needs an Android SDK with `platforms;android-37.0` (`sdk.dir` in `local.properties` or `ANDROID_HOME`).

```sh
./gradlew jvmTest                            # tests
./gradlew gate --continue                    # every check before a merge: affected tests, Android tests and the app
./gradlew :composeApp:run                    # desktop
./gradlew :androidApp:assembleDebug          # the installed build: APK in androidApp/build/outputs/apk/debug/ (the R8 release build is on hold: 0.373.0 did not open)
```

`./gradlew :composeApp:jvmTest -Pscreenshots` also renders screens to `composeApp/build/screenshots/*.png`, so a screen can be looked at without a device. Other tools: `:plan-core:simulateEconomy`, `:plan-core:simulateCollection` and `:world-core:simulateWorldEconomy` (reports written into `docs/`, not committed), `:world-core:storyScript` (every chapter's story and script as Markdown in `docs/world-story-script.md`).

Every merge to `main` is published as the "Latest build" release with a debug APK (committed key) (`.github/workflows/release-apk.yml`), and the app updates itself from the version's own release: Me → Settings → About → Updates checks it, downloads a small patch (about 4 MB, rebuilt from the installed APK) or the whole APK, and opens the Android installer. Tests run locally before a merge (`ship-pr`), and again on GitHub before the release: if one fails, nothing is published.

### Codex and Claude Code

Start with [AGENTS.md](AGENTS.md). Claude Code imports it from [CLAUDE.md](CLAUDE.md). Edit skills in `.claude/skills/` and link new skill directories under `.agents/skills/` for Codex.

For a fresh Linux cloud checkout with JDK 17–21, Python 3, pip, curl, unzip and flock, use `bash tools/setup-cloud.sh` from the repository root as the Codex setup command. Claude Code remote sessions start it automatically. The script installs missing Android tools, accepts SDK licenses, adds a missing `sdk.dir` to local.properties, configures a Maven mirror in the Gradle user home and installs Pillow if needed. Use a dedicated cloud user. Existing development machines can use the manual steps above.

The command waits for `:composeApp:compileKotlinJvm` and returns nonzero on failure. See `~/.pokeplan-setup.log` for Gradle output. Claude's asynchronous hook treats a failed warm-up as a warning.

## Assets and credits

Pokémon sprites, portraits and animations are from the [PMD SpriteCollab](https://github.com/PMDCollab/SpriteCollab) (CC BY-NC 4.0: non-commercial, credit the artists; each artist is named under the Pokédex entry), with mainline sprites from PokeAPI as the fallback. Dungeon tiles, world art, item icons and sound effects are from the Pokémon Mystery Dungeon games, ripped and shared by the community; the font is from [hexparrot/pokemon-assets](https://github.com/hexparrot/pokemon-assets) (MIT); ribbons are from [PokeSprite](https://github.com/msikma/pokesprite); control glyphs are [Pixelarticons](https://github.com/halfmage/pixelarticons) (MIT). Every source, licence and fetch script is listed in [`docs/assets.md`](docs/assets.md). Pokémon and Pokémon Mystery Dungeon are trademarks of Nintendo, Game Freak, Creatures and Spike Chunsoft; this is an unofficial fan project and is not affiliated with them.

## Before any public release

- The APK is signed with the committed `androidApp/pokeplan-debug.keystore`. Move the signing key to protected CI secrets (and rotate it) first.
- Review each asset family's licence in `docs/assets.md`: much of the art is for private use only.

## The original app

PokéPlan began as a native Android (Java) app made by a pair for a mobile development course: a focus timer that hatches Eggs, a task planner whose finished tasks pay Rare and Super Candies, a Pokédex and a Pokémon party. Its code is in the history: `git show 46f2208f9:legacy-android/`.
