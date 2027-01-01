# PokéLife documentation

This folder says what PokéLife is and what to build. Where another file or the code disagrees with it, this folder wins, except about what the code does today.

## Who owns what

A rule is written once, in the file that owns it. Other files link to it.

| Topic | Owner |
|---|---|
| What the app is, its modules, its principles and limits | [PRODUCT_BIBLE.md](PRODUCT_BIBLE.md) |
| Open work, what comes first, questions for the owner, what was dropped | [IMPLEMENTATION_BACKLOG.md](IMPLEMENTATION_BACKLOG.md) |
| The approved drawings, and how to build a screen | [DRAWINGS/README.md](DRAWINGS/README.md) |
| **Life modules** | [MODULES/PLAN.md](MODULES/PLAN.md), [CARE.md](MODULES/CARE.md), [HEAL.md](MODULES/HEAL.md), [MINT.md](MODULES/MINT.md), [BASE.md](MODULES/BASE.md), [LINK.md](MODULES/LINK.md) |
| **Tools** | [MODULES/GEAR.md](MODULES/GEAR.md) |
| **WORLD**: the map, teams, jobs, Town, Journal, Game Corner | [MODULES/WORLD.md](MODULES/WORLD.md) |
| WORLD's stories: how they read and how a scene is written | [FEATURES/STORIES.md](FEATURES/STORIES.md) |
| WORLD's region games: what they share, and Kanto, Sinnoh, Unova, Kalos, Alola, Galar, Paldea, Hisui | [MODULES/REGION_GAMES.md](MODULES/REGION_GAMES.md) |
| The four region games with a file of their own | [MODULES/RESCUE_BASE.md](MODULES/RESCUE_BASE.md), [DEEP_DIVE.md](MODULES/DEEP_DIVE.md) (Guild Expedition), [CONTESTS.md](MODULES/CONTESTS.md), [POKEATHLON.md](MODULES/POKEATHLON.md) |
| Pokémon rules: finding, owning, party, buddy, levels, Lures, special Pokémon, Pokédex, Bag, the full collection | [FEATURES/POKEMON_ECOSYSTEM.md](FEATURES/POKEMON_ECOSYSTEM.md) |
| Screens, shared parts, navigation, spacing, type, colour, motion, wording | [FEATURES/DESIGN_SYSTEM.md](FEATURES/DESIGN_SYSTEM.md) |
| Launcher, widgets, quick tiles | [FEATURES/LAUNCHER.md](FEATURES/LAUNCHER.md) |
| Art and sound policy | [FEATURES/ASSETS_AND_AUDIO.md](FEATURES/ASSETS_AND_AUDIO.md) |
| Saved places | [FEATURES/PLACES.md](FEATURES/PLACES.md) |
| Files from an AI app; note files | [FEATURES/AI_FORMAT.md](FEATURES/AI_FORMAT.md), [FEATURES/NOTES_FORMAT.md](FEATURES/NOTES_FORMAT.md) |
| Reminders engine, permissions, imports, connections, privacy | [ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md](ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md) |
| Storage, backups, migrations, sealing | [ARCHITECTURE/DATA_AND_MIGRATIONS.md](ARCHITECTURE/DATA_AND_MIGRATIONS.md) |
| How things are tested | [ARCHITECTURE/TEST_STRATEGY.md](ARCHITECTURE/TEST_STRATEGY.md) |

Everything outside this folder, describing the code today, the assets, decisions and history: [Documentation](../README.md).

## How a file is written

Five parts, in this order. Leave out a part that would be empty.

1. **Purpose.** What it is for, in a few lines, and what it is not.
2. **Rules.** What must hold. Only the owner changes a rule. When the owner has spoken twice on one thing, the newest wins and the older text goes.
3. **As built.** What the app does today, where that is not plain from the rules. Name the version it was checked at.
4. **Decided, not built.** What the owner has agreed to and the code lacks, with its backlog number.
5. **Ideas.** Open thinking. Anything may be proposed here, even if it bends a rule, as long as it names the rule. An idea is not work and not a promise. It becomes a rule only when the owner says so.

And:

- **Short and plain.** Aim for 2,500 words a file. Prefer a table or a list to a paragraph. Say what holds, not how it came to be.
- **No history.** No "was, then", old options, finished plans or version diaries. Git keeps them. A rule may carry the owner's name and the day it was given.
- **Link by file and heading, not by section number.**
- **Never fill a gap.** Something undecided goes in the file's Ideas as an open question. One that holds up work goes in the backlog, "Waiting on the owner".
- **Never call a thing built, tested or seen on a phone from a document alone.**
- **A plan is not a file here.** It lives in the pull request or the backlog row. What it decided goes into the owning file, and the plan goes.

## Status words

| Word | Means |
|---|---|
| Decided | The owner agreed; it is written in the owning file; no code |
| Built | The code exists |
| Tested | An automated test ran and passed |
| Seen on a phone | Someone used it on a real phone, and said so |

One never implies the next. What only a phone can prove is in `ARCHITECTURE/TEST_STRATEGY.md`, "On a phone".

## How a change is made

1. Read the owning file. If the change alters a rule, the owner agrees first and the file changes first.
2. Look at the code that exists. Do not build a second owner, scheduler, currency, Bag or store for something that has one.
3. Rules before screens, with a test for what pays, moves, saves, seals or migrates.
4. Look at the changed screens in light, dark and large text.
5. Update the owning file's As built part and the backlog, and add a fragment in `changes/`, in the same pull request. Shipping rules are in `.claude/skills/ship-pr/SKILL.md`.

- The local test run is the gate; GitHub Actions is used sparingly.
- The committed debug key signs every build. That is on purpose: the app is private and never published.
- Tests are lean: they guard rules that pay or move a Pokémon, privacy, saving and recovery, and Android behaviour. No test for a label, a constant or something removed.

## Old section numbers

Some comments, tests and decision records still cite sections such as `MINT.md 10.4`. Those numbers belong to the documents as they were at 0.389.0. To read one: `git fetch origin 67922999e && git show 67922999e:docs/pokelife/MODULES/MINT.md`. Do not add new ones.

## Older names

| Older name | Now |
|---|---|
| Health region, Finance region, Connect region | HEAL, MINT, LINK |
| Pokégear | GEAR |
| Explore region | Part of WORLD |
| Deep Dive | Guild Expedition. The file and the code keep the old name |
| HOME, the household module | BASE. Stored names keep `home_*` and `HOME`. WORLD's old "Base" is Town |
| PokéPlan, the whole app | PokéLife. PLAN is the planning module. Packages, the repository and the Android id keep `pokeplan` |
| Plan coins, World Poké | Poké, the one currency |
