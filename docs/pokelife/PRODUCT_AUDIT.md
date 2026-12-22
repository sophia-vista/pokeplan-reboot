# Product audit: as is, on paper, to be (22 December 2026)

**Status:** closed. The owner accepted all 15 recommendations on 22 December 2026, then asked to review the product again from general to specific (`REVIEW.md`), so an answer here is a starting point there, not a settled rule. Built in 0.388.0: `FEATURES/POKEMON_ECOSYSTEM.md` 10.1A. Written at version 0.385.0. **Backlog:** REP-159. It changes no rule: an accepted answer moves into the owning specification, then the code follows. Section 3 is built from the owner's interview (`evidence/INTERVIEW-2026-11-15.md`), the Product Bible and the dated owner decisions; no newer notes were supplied.

**How it was checked.** "Tested" means a throwaway test ran it on 22 December 2026. "Read" means the code was read. Nothing was run on a phone. Looks, tap counts and clutter are left to the separate UX audit (REP-158, in progress).

**In short**

1. The product is not missing features. It has eight modules and about 250,000 words of documents. What is missing is a join between them: **progress is still a PLAN game that other modules decorate.**
2. The largest scope risk is on paper: 18 new Pokémon methods are specified and unbuilt, each with its own scene.
3. Seven logic gaps need fixing before any new method (section 1.3).

## 1. Current state (code only)

### 1.1 Inventory

| Area | Places in the app | What it holds | How it gives Pokémon today |
|---|---|---|---|
| Home | Buddy header, Today and agenda, module cards, Quick actions, Quick fill, On this day, Mini-quests, Recent | Nothing of its own | Mini-quests pay berries and candy |
| PLAN | Tasks (with Focus), Events, Notes, Settings; Goals exists but is hidden | Tasks, steps, lists, repeats, templates, events, focus sessions, notes | Focus Egg per session of 5 minutes or more; Task Egg per 5 points |
| CARE | Today, Routines, Calm, Dream | Routines, journal, Diary Card, calm breaks, skills, visitors | Egg per 3 points; befriended visitors |
| HEAL | Today, Activity, Body, Records, Goals, Connections | Activity, sleep, water, measures, readings, medication, health goals | Egg per 4 points |
| MINT | Overview, Accounts, Activity, Plans, Review, Import | Accounts, transactions, budgets, bills, savings, reviews | Egg per 4 points; outbreak (pick 1 of 3) |
| BASE | Room, Chores, Upkeep, Things, Projects, Notes, Recipes | Chores, supplies, belongings, maintenance, recipes, berry plots | Egg per 5 points; decorations |
| LINK | People, Memories, Reminders | People, dates, follow-ups, memories, photos | Egg per 3 points; Friend Safari |
| GEAR | Seven shelves of tools | Tool settings and helpers | None, by design |
| WORLD | Explore, Expeditions, Town, Journal, Skills, Finds, Game Corner | Teams, trips, jobs, story, finds | Finds, legends |
| Pokémon | Party, PC, Pokédex, Bag, Mart, Quests | One shared collection, Bag and Poké | Transfers, 96 legendary and mythical quests |
| Android | Launcher with a living town, seven widgets, quick tiles, reminders | Layout only | Small town finds |

Data: SQLDelight schema 16. Plan, Care, Heal, Mint, Base, Link and the player have their own tables; World, Gear and the launcher share one save row. Heal and Mint are sealed.

### 1.2 The loop as it runs

1. Open Home: buddy, today's agenda, module cards.
2. Tick a task. A 10-second undo window runs, and **nothing is paid until the app is open after it closes**.
3. Payment for rank C: 10 to 26 Exp. Candy, 30 Poké, 6 trainer points, 3 of the 5 egg points, a 14% item chance.
4. Every fifth point hatches an egg into Plan's party, or the PC when it is full.
5. The player opens a Pokémon, feeds candy and evolves it.
6. Stronger Pokémon make better WORLD teams, which bring back finds.

A record in another module pays less and at once: usually 1 to 5 candy, 5 or 10 Poké and 1 trainer point. Steps 5 and 6 are never pointed out after step 3, so the reward's use is left for the player to find.

### 1.3 Logic gaps

| # | Gap | Evidence |
|---|---|---|
| F1 | **Only PLAN counts as being active.** Eight straight days of CARE routines gave 1 active day, and the app then offered the "7 days away" gift to someone who came every day. Active days are written only by a paid task, a focus session or a goal milestone | Tested; `GameStore.kt:248,1133,1325` |
| F2 | **The Task Egg meter falls behind.** One task can add up to 8 points but only one egg of 5 is ever taken. Ten rank A tasks set to Egg earned 80 points, worth 16 eggs: 10 hatched and 30 points sat unused | Tested; `RewardEngine.achievement` |
| F3 | **Uxie's quest cannot be finished by a new player.** It needs 3 goal milestones, and Goals left the menu in 0.384.0 | Tested and read; `Quests.kt:47` |
| F4 | **Quests ignore six modules.** 95 of 96 quests need active days, and the rest of each one asks for tasks, focus or milestones | Tested; `Quests.kt` |
| F5 | **Trainer rank is mostly a PLAN ladder.** Guardians and most legends open at 650 points: about 109 rank C tasks, or 650 actions elsewhere (befriending gives 3, a kept week 5) | Read; `TrainerRank.kt` |
| F6 | **Fire, Water and Poison leads do almost nothing for PLAN.** Their perk only delays an evening reminder that is off by default. The same goes for three abilities, Leftovers, and Mesprit and Celebi as Plan's Guardian | Read; `Perks.kt:79-86` |
| F7 | **The day credited can be wrong.** Payment uses the date when it settles. A task ticked from the widget and settled the next morning counts for the next day | Read; `GameStore.kt:999,1057` |

Smaller ones:

- **Two day boundaries.** Active days and mini-quests turn at 4:00; CARE, HEAL and Safari turn at midnight.
- **Deleting a finished task lowers quest progress**, because quests count live tasks.
- **Mini-quests ignore the modules.** "Drink a glass of water" records nothing in HEAL, and logging a drink does not tick it. They ignore hidden modules too.
- **A large statement import** pays every row with no cap: 300 rows is about 75 Pokémon at once.
- **The weekly recap** covers tasks and focus only.

### 1.4 Half-built, unwired or dead

| Item | State |
|---|---|
| PLAN goals | Hidden, not removed. Still reachable from linked records, the event form's goal picker and Stats' goal summary |
| Egg meters for Mint, Base, Link and Tasks; the decoration meter | Working, never shown. Only Care's and Heal's appear |
| Plan's weekly review (`Review.kt`, `AppData.reviews`) | No screen, no caller |
| Mint `closeAccount`, `interestToReview`, `confirmInterest`, `deleteCaptured` | Tests only |
| `grantDecoration`, `tutorialOffered`, `addRecurring` | No caller in the app |
| Reward outbox tables | No reader |
| Old habits, frequency targets, `PlayerState.guardians` | Kept only to read old saves |
| "Modules I use" | Changes Home and the Modules menu only. Launcher, mini-quests, quests and reminders ignore it |
| CARE's rewards switch | Missing. Heal, Mint, Base and Link have one, each under a different name |
| Locket Photo Dater | Works, marked temporary, holds an accessibility service |

## 2. Documented state (on paper)

### 2.1 What the documents promise

- A local, private, Android-only personal system for one person, useful with the game ignored.
- One owner per record, one Bag, one currency, one place per Pokémon.
- No streak rewards, decay, expiry or punishment. Every action pays, on trust, once per record.
- Life activity never moves a WORLD expedition or Exploration Rank.
- Since 22 December: two to three domains per module, goals removed, Notes added, and **one Pokémon method per feature** replacing the module egg meters.

### 2.2 Drift

| Document says | Reality | Action |
|---|---|---|
| Bible 3 and 4: goals are shown and owned by PLAN | Owner removed them on 22 December | **Corrected with this audit** |
| Bible 8: no SMS or notification reading | Opt-in bank and Huawei readers were approved and built | **Corrected with this audit** |
| `REWARDS_LONG_TERM_EFFORT.md`: goal premiums agreed | No goals to reward | **Marked with this audit** |
| `design.md`, `economy.md`, `code-map.md`, ecosystem 10.0 rule 2: goals, badges and Hall of Fame as live features | Hidden | Update when the goal code is removed |
| `design.md` 51: tasks need a minimum age | Removed 12 December, and line 54 says so | Delete the line |
| `design.md` 96 and 359 against 360: which places Plan has | 360 is right | Delete the older lines |
| Module files: menus "specified, not built" | Built in 0.384.0 and 0.385.0 | Update the notes |
| `LINK.md` 614 and 683: memories pay nothing | They pay (9.2A) | Delete the lines |
| `PLAN.md` 154, 190, 417: links to goals | Goals removed | Delete the wording |
| Ecosystem 10.0 "no daily limit" against 10.3 | Notes and quizzes pay once a day | Name the exception in 10.0 |
| Backlog rows that open with finished work | About half of many rows is history | Trim each row to what is open |

**Silent in every document:** when a day or week turns, what a hidden module does to its party, eggs and quests, and what counts as being active.

### 2.3 Which document to trust

The structure is sound and should stay: Bible, then module file, then the guide, then the backlog. The trouble is older "as built" text inside rule files. **Rule going forward:** a module file states rules only; what is built lives in `IMPLEMENTATION_GUIDE.md`; history lives in `CHANGELOG.md`.

## 3. Target state (to be)

### 3.1 Vision as requirements

> Mystery Dungeon came to life on my home screen, and looking after my own life is what makes that world grow.

| # | Requirement | Source |
|---|---|---|
| R1 | Any real action in any module counts equally as "I was here today" | Interview 10B |
| R2 | Each module is useful within one record and never asks for full setup first | Interview 10C |
| R3 | A reward shows its next use in the same moment | Interview: rewards feel weak for harder work |
| R4 | A Pokémon remembers which part of life it came from | Bible promise; 22 December methods |
| R5 | The party the player chose visibly changes a result | Ecosystem 10.0 rule 3 |
| R6 | Nothing is lost by missing a day, hiding a module or being ill | Bible 2.4 |
| R7 | The app fits beside Google Calendar and Huawei Health and does not replace them | Interview 10F |

### 3.2 Scope (MoSCoW)

**Must: make the core true**
- Fix F1 to F7 and settle the day rule.
- Finish removing goals: routes, rewards, Uxie's requirement, documents.
- Today first on Home and in the widget (REP-158, in progress).
- Close the known data-safety gap: sealing Care, Base and Link in the off-phone backup is still open in the backlog (REP-034).

**Should: join the modules**
- One new Pokémon method per module, on one shared engine (section 4.3). Daily modules first.
- Quests any module can advance; mini-quests that tick from real records.
- Reward receipt with a next use; a weekly recap across modules.
- Tracked days and countdowns (REP-151), which replace a use of Google Calendar the owner named.

**Could: depth after the join works**
- The second and third method of each module.
- Notes attachments and record sheets (REP-153, REP-154), HEAL nutrition, search across modules, WORLD's next chapters.
- Per-person Pokémon teams in LINK.

**Won't for now: cut or defer**
- Contests, camps, raids, Z-moves, Pokéathlon and Ranger regions.
- Goal premiums, seasonal challenges, shown streaks.
- More GEAR tools. Locket is removed once its photos are done.
- Stock advice, a watch app, new launcher town maps.

### 3.3 Tightening the loop

| # | Idea | Why it is not tacked on |
|---|---|---|
| L1 | **A day of living.** Any paid action in any module marks the day | One fix repairs the gift, the recap and 95 quests |
| L2 | **Receipt with a next step.** "14 Exp. Candy. Torchic can reach level 16." One key: Feed | Turns a silent balance into a choice about a Pokémon |
| L3 | **Legends for each way of living.** A legend asks for actions in modules that suit it | A person who mostly uses CARE or HEAL can earn one |
| L4 | **Mini-quests open the real thing.** "Drink a glass of water" opens HEAL's drink; the record ticks the quest | One action, logged once, seen twice |
| L5 | **The party says what it did.** "Machop added 2 candy" | Gives a reason to choose who leads |
| L6 | **Where we met.** "Joined after a walk, 12 December". Kind and date only, never a title, figure or name | The collection becomes a diary of the owner's life |
| L7 | **From life to WORLD.** After a level-up, say when a team became ready for a dungeon | Links the two loops without life activity moving a floor |

## 4. Specification for the target

Items marked **(proposed)** need the owner's agreement. All others restate rules that already hold.

### 4.1 Business rules

**The day (proposed).** One day for every game rule, turning at **4:00 local time**. Records keep their real calendar date: a drink at 1:00 is dated today in HEAL, and counts for yesterday's game day. A week starts on the day chosen in Settings. A day already credited never changes after travel or a clock change.

**Active day (proposed).** Trigger: any event that pays, from any life module. Date: when the player **did** the action, not when it settled.

| Counts | Does not count |
|---|---|
| Task, step, focus session, routine, calm break, activity, drink, chore, transaction, memory, follow-up, a note's daily reward | WORLD, shop, petting, feeding, transfers, opening the app, using a GEAR tool |
| A step count or workout read for that day | Backfilled or bulk-imported history |

**Welcome-back gift.** 7 or more days since the last active day, once per absence: 5 Exp. Candy and 2 berries. Correct once active days are.

**Task payment.** For rank tier `t` (E = 1 to A = 5):

- Poké = `10t`; trainer points = `2t`; item chance = `8 + 2t` %.
- Egg points = `t`, or `ceil(1.5t)` when the task is set to Egg.
- Candy is multiplied by 1.10 each for on time, focused on, and picked, then by the party's perk.
- **Eggs (proposed fix):** eggs = `floor((meter + points) / 5)`, remainder kept. At most 2 for one task. Points already stuck pay out at the next task.

**Focus.** 5 minutes or more. For `m` minutes: one egg, `2 × floor(m / 5)` candy, `5 × floor(m / 5)` Poké, `floor(m / 5)` points. A failed session pays nothing and takes nothing.

**Trainer points (proposed).** Keep PLAN as it is. Raise other modules by effort, not by count:

| Action | Now | Proposed |
|---|---|---|
| A quick record (drink, transaction, routine, note) | 1 | 2 |
| Something done (activity, chore, calm break, follow-up, memory) | 1 | 4 |
| Something rare (reconcile, weekly review, upkeep) | 1 | 6 |

These numbers must pass `simulateEconomy` before they are built.

**Levels and evolution.** One level costs `2 + floor(level² / 300)` candy, half (rounded up) when more than 5 levels behind the strongest party member. Level 1 to 16 is 30 candy, to 36 is 106, to 100 is 1,249. A level evolution costs 1 Super Candy; stones, Link Cord and trials keep their own costs. Evolution stays the player's choice and can always wait.

**Streaks.** Never shown and never paid. If F6 is accepted, the hidden streak only feeds the optional evening reminder.

**The perk that does nothing (proposed).** Replace Streak keeper for Fire, Water and Poison with **Egg warmth**: a chance equal to the perk (at most 25%) of 1 extra egg point on a paid task. It fits Flame Body, the games' own egg ability.

### 4.2 Edge cases

| Case | Rule |
|---|---|
| Missed days, illness | Nothing lost, no message about it. Overdue items stay, without a count of failures |
| Undo inside 10 seconds | Nothing was paid, nothing to take back |
| Reopen later, then finish again | Never pays twice, never takes back |
| Delete a finished task | **(Proposed)** Quest progress stays. Quests count paid events, not live tasks |
| App closed before settlement | **(Proposed)** Pays on next open, credited to the day it was done |
| A linked task and chore | BASE pays, PLAN does not |
| A mini-quest met by a record | **(Proposed)** The record pays its own reward and the quest its small bonus, once each |
| Party full | The newcomer goes to the PC and the receipt says so |
| Bag stack full | The excess becomes 1 Poké each |
| Bulk import | **(Proposed)** Each row pays candy and Poké once. The whole import adds at most 1 Pokémon and marks no active days |
| Phone clock set back | WORLD never pays an hour twice |
| More than 12 hours away from WORLD | 12 hours are credited and the trip continues. Owner's call, question 9 |
| Restore from backup | No replay of rewards |

**Hiding a module and turning off its rewards are two different switches (proposed).**

| | Hidden ("Modules I use") | Rewards off |
|---|---|---|
| Records and data | Kept | Kept, still usable |
| Home, menu, launcher tiles, mini-quests | Not shown | Shown, without reward lines |
| Reminders | Question 5 | Unchanged |
| Party, lead, Guardian | Stay and can be moved out | Stay; perks rest |
| Progress and waiting Pokémon | Kept, nothing expires | Kept, no new progress |
| Quests | Other modules can fill them | The same |
| Turned back on | Exactly as left | No back pay |

Every module except GEAR gets the same switch, named **Pokémon rewards**, including CARE.

### 4.3 Architecture

**The boundary, mostly in place.** A module owns its records and decides whether an action qualifies. It then sends one small event, and the engine alone decides what to pay.

```text
module store  ->  LifeEvent  ->  reward engine  ->  ledger + collection
                                                        |
           Home, quests, recap and widgets read from here
```

`LifeEvent` **(proposed, one shape for the current per-module event types)**:

| Field | Example |
|---|---|
| `id` | Stable and opaque. The same id never pays twice |
| `module`, `kind` | `care`, `routine_done` |
| `weight` | `quick`, `done` or `rare` |
| `doneAt`, `gameDay` | When it was done, and the day it counts for |
| `origin` | `typed`, `read` or `bulk` |

It never carries a title, name, amount, health value or note text. A module never reads another module's store, the Bag or the party, and it works with the engine absent.

**Pokémon methods (proposed).** The 18 specified methods need only three engine shapes. Build the shapes once; a method is then settings, words and a scene.

| Shape | How it works | Methods |
|---|---|---|
| **Fill** | N actions bring one Pokémon | Hot spring, Dream World, Safari walk, Sleep, fishing rod, Pokémon Center, Gimmighoul, chore visitor, rock digging, Delibird, Unown |
| **Wait** | An action sets something up; the Pokémon is there later and stays until met | Honey Tree, Mystery Gift, Pokéblocks, Rotom |
| **Pick** | An action opens a choice | Poké Radar, trade, Snap, today's outbreak |

Shared rules: rarity as today's module eggs (60 / 30 / 9 / 1), species not yet caught 6 times as likely, at most 5 waiting per module, none expire. When five wait, progress holds and is not lost.

**First method for each module (proposed).** The pace keeps today's rate, so nobody earns less on the day it changes.

| Order | Module | Method | Pace now | Proposed |
|---|---|---|---|---|
| 1 | CARE | Honey Tree (Wait) | 3 routines | 3 routines, arrives within the hour |
| 2 | HEAL | Poké Radar (Pick) | 2 activities | 2 activities, pick 1 of 3 |
| 3 | MINT | Gimmighoul (Fill) | 4 records | 4 records |
| 4 | BASE | Secret Base visitor (Fill) | 5 chores | 5 chores |
| 5 | LINK | Snap (Pick) | 3 points | 2 memories, pick 1 of 3 |
| 6 | PLAN | Mystery Gift (Wait) | None | 1 for each countdown reached |

**Risk to avoid.** Splitting one meter into five (HEAL) makes each fill slowly, and a normal day could find nothing. A module's old meter therefore stays for every feature that has no method yet, and retires with the last one.

**Order of work**

1. F1 to F7, the day rule and goal removal. Bumps `RewardRules.VERSION` and needs the simulation.
2. `LifeEvent` and the three shapes, with no visible change.
3. Loop ideas L1 to L5, then CARE's method.
4. The other modules, one at a time, stopping to judge after CARE and HEAL.

### 4.4 Open questions

Reply "all recommended", or for example "3B, 7A".

1. **What counts as an active day?** It decides quests and the welcome-back gift. A. Any paid action in any life module. B. PLAN only, as now. **Recommend A.**
2. **When does the game's day turn?** Today two rules disagree. A. 4:00 everywhere. B. Midnight everywhere. **Recommend A**, so a late night still counts.
3. **How should the 18 new methods be built?** Each needs a scene from real game art and balancing. A. One per module on a shared engine, then decide on the rest. B. All 18 as specified. C. Keep the egg meters and only add scenes. **Recommend A.**
4. **What should Uxie ask for now that goals are gone?** A. 15 focus sessions and notes written on 5 days, which suits knowledge. B. Focus sessions only. **Recommend A.**
5. **Should a hidden module still send reminders?** They do today, by the 12 December decision. A. Keep them, but say so when hiding and offer to turn them off. B. Always silence them. **Recommend A**, because silencing a medication reminder by surprise is worse.
6. **Should other modules raise trainer rank faster?** A. Yes, by effort (4.1), after a simulation. B. Leave it. **Recommend A.**
7. **What replaces the Streak keeper perk?** Fire, Water and Poison leads are close to useless in PLAN. A. Egg warmth. B. More Poké. C. Leave it. **Recommend A.**
8. **How much should a big statement import pay?** 300 rows is about 75 Pokémon today. A. Candy for each row, 1 Pokémon for the import. B. No limit, as now. **Recommend A.** It narrows your "no caps" decision, so it is your call.
9. **Should WORLD keep the 12-hour limit?** After a long day only 12 hours count, which nudges you to check in. A. Raise it to 24 hours after a simulation. B. Keep 12. C. No limit. **Recommend A.**
10. **Should medication doses bring Pokémon?** The Pokémon Center method covers "health records and medications". A. Adding a medicine or record counts, taking a dose never does. B. Doses count. **Recommend A**, so the app never gives a reason to log an extra dose.
11. **Do nights and steps read from Huawei Health count for their methods?** You rarely type them. A. Yes, once each, for the last 8 days, as reads pay now. B. Typed only. **Recommend A.**
12. **What happens when a finite method runs out?** There are 28 Unown and only a few Rotom forms. A. It then gives an ordinary Pokémon of the module's region. B. It stops. **Recommend A.**
13. **Does a paid bill's "trade" cost you a Pokémon?** The Bible rules out required trading. A. No, the trader offers and you accept or decline. B. Yes, you swap one. **Recommend A.**
14. **What happens to CARE's visitors?** The new methods replace the egg a visitor leaves. A. Visitors stay as company and friendship, and can still join. B. Remove them. **Recommend A**, since you named caring for Pokémon as motivating.
15. **What happens to saved goals?** A. Keep them hidden in backups, and offer one export to a note. B. Keep them hidden only. **Recommend A.**
