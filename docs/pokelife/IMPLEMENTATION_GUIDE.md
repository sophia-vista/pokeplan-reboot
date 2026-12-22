# PokéLife implementation guide

## Purpose

What is built, what is not proven, and how a change is made. Product rules live in the files named in `README.md`. How the code is laid out is in `docs/code-map.md`.

## Status words

| Word | Means |
|---|---|
| Decided | The owner agreed; it is written in the owning file; no code |
| Built | The code exists |
| Tested | An automated test ran and passed |
| Seen on a phone | Someone used it on a real phone, and said so |

One never implies the next.

## As built (0.389.0)

Everything here is built and covered by automated tests to some degree. **The only thing confirmed on the owner's phone is that moving to the database kept all data.** Detail is in the As built part of each file.

| Area | State | Biggest gaps |
|---|---|---|
| PLAN | Tasks, events, notes, focus, widgets | Record sheets and note attachments (REP-153, REP-154) |
| CARE | Routines, calm tools, journal and diary card, dreamers | Its own Settings (REP-162) |
| HEAL | Activity, body, medication log, Health Connect and Huawei Health reading | Symptoms, illnesses, nutrition, period |
| MINT | Accounts, transactions, budgets, bills, pay-later plans, statement and alert import | No live bank connection exists or is claimed |
| BASE | Chores, things, upkeep, notes, projects, the room | The room as the scene of its today screen (REP-163) |
| LINK | People, memories and eras, dates and follow-ups, contacts, OneDrive links | See `MODULES/LINK.md` |
| WORLD | Expeditions, jobs, town, two story arcs | More regions and systems |
| GEAR | 21 tools | Which tools to drop or merge (REP-028) |
| Launcher | Home screen, widget grid, search, living town | Module widgets, saved positions (REP-045) |
| Pokémon | One place each, parties, one Bag, one method per life module | The other 12 methods (REP-156) |
| Shared app shell | Four tabs, Settings, reminders, backups | Side menu, one home per setting, today screens (REP-161 to REP-163) |

**Not proven anywhere:** screens on a real phone, TalkBack, battery use, reminders under real power saving, imports against a live Huawei Health or bank app beyond what the owner has reported.

## How a change is made

1. Read the owning file. If the change alters a rule, the owner agrees first and the file changes first.
2. Look at the code that exists. Do not build a second owner, scheduler, currency, Bag or store for something that has one.
3. Rules before screens, with a test for what pays, moves, saves, seals or migrates.
4. Look at the changed screens in light, dark and large text.
5. Update the owning file's As built part, the backlog and the changelog in the same pull request. Shipping rules are in `.claude/skills/ship-pr/SKILL.md`.

## Rules for the build

- The local test run is the gate; GitHub Actions is used sparingly.
- The committed debug key signs every build. That is on purpose: the app is private and never published.
- Tests are lean: they guard rules that pay or move a Pokémon, privacy, saving and recovery, and Android behaviour. No test for a label, a constant or something removed.
