# PokéLife Product Bible

## Purpose

PokéLife is an Android app for one person: the owner, on the owner's phone. It runs everyday life through separate modules and ties them together with a living Pokémon world.

**The promise:** make everyday life easier to manage, and make managing it more meaningful through Pokémon.

It is not a product for sale, a social app or a cloud service, and it is never published.

## Rules

### Principles

1. **Useful first.** Every life module works fully with its Pokémon rewards turned off. No game rule may block, charge for or delay a real-life action.
2. **Pokémon everywhere, in the way nowhere.** Art, sound and dialogue never obstruct the task at hand.
3. **More is less.** Show the main action, drop repeated labels and cards, reveal detail when it is asked for.
4. **Easy and forgiving.** Fast capture, sensible defaults, easy to pick up again. No punishment for absence, illness, interruption or missed days. The one exception is Deep Focus, which is strict because the player chose it.
5. **Every action is rewarded, on trust.** A record the player enters is believed. No rule asks for proof, limits how often an action pays, or checks attendance. What stays is what protects the record: one record pays once, a reward is never taken back, and a record must be real (a task has a title, a focus session has a length).
6. **Permanent and generous.** Nothing expires, decays or is available for a limited time. No breeding, no required trading, no paid Pokémon, no grinding.
7. **True to Pokémon.** Official species, forms, evolutions, types, moves and lore are kept where practical. An adaptation is written down.
8. **One owner for everything.** Each record, service and reward has one module that owns it. A link shows another module's record; it never copies it.
9. **Honest.** Say what an import or connection really does. A guess is shown as a guess, and anything with consequences asks first.
10. **Reliable before new.** Saving, recovery, offline use and clear empty and error states are part of a feature, not extras.

### Limits

- **Android only.** The desktop build exists for tests and pictures, and no choice bends to it.
- **Local first.** The phone holds the data. No PokéLife account or server, no sync between devices, no telemetry, ads or subscription. The one thing that leaves by itself is a safety copy to the player's own cloud, if they set it up: everything, encrypted with their passphrase. Rewards are decided on the phone. A connection to an outside provider is optional and never needed.
- **Private.** CARE, HEAL, MINT, BASE and LINK content never reaches WORLD, rewards or another module, beyond the minimal events their owners allow. HEAL and MINT are sealed.
- **No money moves and no message is sent** by the app on its own.
- **Location: named places only.** With the player's consent the app may notice arriving at and leaving places they saved, also in the background. No route, timeline or history of anywhere else. Uses: tracked days, place reminders, Pokémon from places, and a place on a memory, event or expense. Saved places and tracked days are built (REP-169 holds the rest).
- **Reading other apps.** Reading the screen or notifications is opt-in, off by default and limited to named apps (`ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md`).
- **English only. One person only:** no household or shared lists.
- **Real game art and sound only** (`FEATURES/ASSETS_AND_AUDIO.md`). Licence duties apply although the app is private.

### Modules

There are eight modules today. The set is open: a new one may be added when the owner wants it. All six life modules follow the same rules; none is the special case.

| Module | Kind | Owns |
|---|---|---|
| PLAN | Life | Tasks, lists, focus sessions, its own events, notes and quizzes, countdowns |
| CARE | Life | Self-care routines, calm tools, journal, diary card, visiting dreamers |
| HEAL | Life | Activity, workouts, water, sleep, body measures, health records and their goals |
| MINT | Life | Accounts, transactions, budgets, savings targets, bills, statements |
| BASE | Life | Chores, upkeep, supplies, shopping, belongings, warranties, recipes, and the house that chores build |
| LINK | Life | People, memories and eras, important dates, follow-ups |
| WORLD | Game | Expeditions, jobs, story, town, finds |
| GEAR | Tools | Calculators, timers, sensors and other phone tools |

- **Structure.** A module is made of domains. It opens on its today screen, its menu lists its domains, and one Settings covers all of them. `FEATURES/DESIGN_SYSTEM.md`, "Moving around", has the detail.
- **Depth.** The six life modules get equal depth, and none goes ahead of another. MINT, HEAL, BASE and GEAR aim for the level of a specialist app. LINK is a private archive that never nags.
- **Modules I use.** The player can hide any module, PLAN included, but at least one stays on. Hiding removes it from Home, Modules and search. Its records, reminders and widgets stay.
- **The launcher** is an optional Android home screen. It owns its layout and nothing else.

**When two modules meet**

| Case | Owner |
|---|---|
| A PLAN task linked to a BASE chore | BASE owns the completion. It pays once, in BASE |
| A PLAN task linked to a MINT bill | MINT owns the payment. A finished task does not prove a bill was paid |
| A LINK follow-up | LINK, until the player turns it into a PLAN task. It pays once |
| A routine for looking after oneself | CARE, never a PLAN repeating task made on its behalf |
| Something GEAR shows or works out | The module whose record it is |
| A calendar event read from the phone | The phone's calendar, unless the player makes a PLAN event |

### Pokémon

`FEATURES/POKEMON_ECOSYSTEM.md` owns the detail. Across the whole app:

- A Pokémon is one individual in **one place at a time**: buddy, a module party (one lead and five members), a Guardian slot, a WORLD team, a person's team in LINK, a GEAR helper, or the PC.
- There is one Bag and one currency, Poké. Held items are never used up.
- The player is a **trainer** in life modules. WORLD has its own rank with its own name, and one screen never shows both as "Rank".
- Trainer rank opens game extras only, never a useful feature.
- WORLD has no humans (but for the guests of Kanto's Safari Zone, the shoppers of Unova's Join Avenue and the challengers of Kalos's Battle Maison, `MODULES/REGION_GAMES.md`), and its regions open one by one as the player faces their Guardians, two of them from the first day (owner, 28 December 2026).

### When something is done

A feature is done when it has one owner for its data, works offline, handles empty, error, refused-permission and interrupted states, survives the app being killed or updated, can be backed up, restored and erased, has tests for the rules that matter, has been looked at in light, dark and large text, and its documents are updated.

Automated tests stand in for device checks. The owner is never handed a manual checklist; they report what they notice in daily use.

### When sources disagree

1. The owner's newest decision.
2. This file, for rules that cover the whole app.
3. The file that owns the topic.
4. The code and older documents, as evidence of what exists only.

A real conflict is shown to the owner. It is never settled quietly by changing the app.

## Ideas

- **Limits protect, they do not close the subject.** A new module, a new domain or a new kind of game can be proposed at any time. Say which rule above it would bend and what it gives back.
- Which limits an idea most often meets: one person, local first, named places only.
- **Open question:** a watch is wanted if one can be supported. The owner's watch is not Wear OS, so today's baseline is the phone's notifications on it.
