# PokéLife documentation

This folder says what PokéLife is and what to build. Where another file or the code disagrees with it, this folder wins, except about what the code does today.

## Who owns what

A rule is written once, in the file that owns it. Other files link to it.

| Topic | Owner |
|---|---|
| What the app is, its modules, its principles | `PRODUCT_BIBLE.md` |
| Screens, navigation, spacing, type, colour, motion, wording | `FEATURES/DESIGN_SYSTEM.md` |
| Pokémon rules: finding, owning, party, buddy, levels, Pokédex, Bag, how life earns rewards | `FEATURES/POKEMON_ECOSYSTEM.md` |
| Plan for Lures, special Pokémon ways and the full collection | `FEATURES/SPECIAL_AND_COLLECTION.md` |
| Amounts: what each action pays, prices, caps | `docs/economy.md` |
| Game mechanics as the code runs them: eggs, levels, focus, perks, pacing | `docs/design.md` |
| Reminders engine, permissions, imports, connections, privacy | `ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md` |
| Storage, backups, migrations, sealing | `ARCHITECTURE/DATA_AND_MIGRATIONS.md` |
| How things are tested | `ARCHITECTURE/TEST_STRATEGY.md` |
| Art and sound policy (sources: `docs/assets.md`) | `FEATURES/ASSETS_AND_AUDIO.md` |
| One module | `MODULES/<name>.md`: PLAN, CARE, HEAL, MINT, BASE, LINK, WORLD, GEAR |
| Launcher, widgets, quick tiles | `FEATURES/LAUNCHER.md` |
| What is built, and how the code is laid out | `IMPLEMENTATION_GUIDE.md`, `docs/code-map.md` |
| Open work | `IMPLEMENTATION_BACKLOG.md` |
| The product review | `REVIEW.md` |
| The approved drawings, and how to build a screen | `DRAWINGS/README.md` |

`docs/decisions/` keeps the reasons behind pieces of code.

## How a file is written

Five parts, in this order. Leave out a part that would be empty.

1. **Purpose.** What it is for, in a few lines, and what it is not.
2. **Rules.** What must hold. Only the owner changes a rule. When the owner has spoken twice on one thing, the newest wins and the older text goes.
3. **As built.** What the app does today, where that is not plain from the rules. Name the version it was checked at.
4. **Decided, not built.** What the owner has agreed to and the code lacks, with its backlog number.
5. **Ideas.** Open thinking. Anything may be proposed here, even if it bends a rule, as long as it names the rule. An idea is not work and not a promise. It becomes a rule only when the owner says so.

And:

- **Short and plain.** Aim for 2,500 words a file. Prefer a table or a list to a paragraph. Say what holds, not how it came to be.
- **No history.** No dates, "was, then", old options or version diaries. Git keeps them.
- **Link by file and heading, not by section number.**
- **Never fill a gap.** Something undecided goes in the file's Ideas as an open question, or in `REVIEW.md`.
- **Never call a thing built, tested or seen on a phone from a document alone.**

Change the owning file first, then the backlog, in the same pull request.

## Old section numbers

Comments in the code cite sections such as `MINT.md 10.4`. Those numbers belong to the documents as they were at 0.389.0, before the rewrite. To read one: `git fetch origin 67922999e && git show 67922999e:docs/pokelife/MODULES/MINT.md`. The same goes for two files that no longer exist, `FEATURES/POKEMON_PLACES_IDEAS.md` and `REWARDS_LONG_TERM_EFFORT.md`: what is still open in them moved to `FEATURES/POKEMON_ECOSYSTEM.md`.

## Older names

| Older name | Now |
|---|---|
| Health region, Finance region, Connect region | HEAL, MINT, LINK |
| Pokégear | GEAR |
| Explore region | Part of WORLD |
| HOME, the household module | BASE. Stored names keep `home_*` and `HOME`. WORLD's old "Base" is Town |
| PokéPlan, the whole app | PokéLife. PLAN is the planning module. Packages, the repository and the Android id keep `pokeplan` |
| Plan coins, World Poké | Poké, the one currency |
