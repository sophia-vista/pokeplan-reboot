# Rewards for long-term effort (design note)

**Note, 22 December 2026:** the owner removed PLAN goals (`MODULES/PLAN.md` 9), so every goal and milestone option below is void. Only the options that do not need a goal still stand.

**Status:** proposal for the owner, written 29 November 2026. **Backlog:** REP-063 (owner, 15 November 2026, interview answer 6B).
**This note changes no rule.** Nothing here edits `RewardRules`, `docs/economy.md` or `docs/design.md`, and `RewardRules.VERSION` stays as it is. A choice the owner accepts is written into the owning specification first (section 8), and only then does a build session change the code, bump `RewardRules.VERSION`, regenerate the golden vector and run `./gradlew :plan-core:simulateEconomy`. No simulation was run for this note, so it states shapes and bounds, never payout numbers; the numbers belong to the economy session.

## 1. The problem, in the owner's words

The interview (`evidence/INTERVIEW-2026-11-15.md`) found that rewards already motivate **easy** things, such as a five-minute focus session (an egg at once) and looking after Pokémon in CARE, and are "less motivating for more demanding activities at present". The owner still wants progression to stay meaningful when other modules are used actively, and to avoid "a grind or requiring unnecessary engagement".

Reading that against the code, the gap is less the size of a payout than the missing **moment**. An easy action pays in front of the player. A goal, a milestone or a week of effort pays late, once, and out of sight of the work that earned it. This note therefore looks first at what already exists, then at what could be added, and prefers options that make long effort **visible** before options that pay more.

## 2. What already rewards long effort

| Effort | What exists today | Source |
|---|---|---|
| A goal milestone | 1 Super Candy when ticked, only if the milestone is 24 hours old or more, no daily cap since 0.301.0; counts as an active day. The owner decided the payout stays (`MODULES/PLAN.md` 9) | `docs/economy.md` section 1, `SUPER_CANDIES_PER_MILESTONE`, `MILESTONE_MIN_AGE_MILLIS` |
| A finished goal | 1 Nature Mint, once per goal (`Goal.bonusGiven`) | `docs/economy.md` section 1 |
| A goal, shown | Badge case and Hall of Fame. **Display only, pays nothing** | `MODULES/PLAN.md` 9.1 |
| A subtask | 1 Rare Candy, once per subtask, every subtask pays (the 5 per task cap was removed at 0.301.0) | `SUBTASK_RARE_CANDIES` |
| A weekly frequency target | **None.** Frequency targets ("N a week") no longer exist; an old save's target is converted to an ordinary recurring task that pays nothing | `MODULES/PLAN.md` 5, `GameStore.convertTargets` |
| A rhythm in CARE | Care done on 4 days of a week: 3 berries, 30 Poké, 5 trainer points, once a week | `CareRules.RHYTHM_DAYS` |
| A weekly review in MINT | Once a week, plus an outbreak (a pick of 3 Pokémon, caught directly, fixed shiny rolls) | `MINT.md` 16.2A |
| Weeks of steady use | Legendary and mythical quests (a mythical asks for 45 active days, 120 paid tasks and 1,200 focus minutes, no deadline, progress derived from history, so nothing extra is tracked). Trainer rank opens features as total effort grows. A welcome-back gift after 7 days away | `docs/design.md` "Legendaries and mythicals", `TrainerRank` |
| A streak | A display of history. No reward reads it | `POKEMON_ECOSYSTEM.md` 10.0 rule 5 |

Three observations, none of them a proposal to change what is paid today:

1. **A milestone is self-attested.** The player ticks it. Only its age (24 hours) limits how fast it can pay; the daily cap (3) was removed at 0.301.0 (owner, 2 December 2026: no gate, incentivize using the app). The owner has decided the payout stays, so this note does not touch it.
2. **A weekly effort pays only through its single occurrences.** A task repeating on three weekdays pays three times, and doing all three earns nothing extra.
3. **CARE's rhythm counts days inside one week.** `docs/economy.md` also says "No row reads attendance". Whether a count inside one calendar week is attendance is a question for the owner (question 3 in section 9), because the answer decides what section 5 may do.

## 3. The tests every option must pass

**Owner's philosophy (3 December 2026; Bible principle 11).** All actions should be rewarded to encourage continuous use and integration into the owner's life, and the honor system is in effect because the modules are the owner's personal systems. Read the tests below with that: tests 1 and 3 (a reward follows a validated record; many cheap records cannot farm it) now mean "one record pays once and an undo never takes back", not "the player must prove effort"; a minimum age or proof of linked effort before a payout, and a weekly or lifetime ceiling meant to stop gaming, no longer have an owner reason behind them. The numbers still come from the economy session.

These come from `POKEMON_ECOSYSTEM.md` 10.0 and 10.3, `MODULES/PLAN.md` 12, `ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md` 15 and the owner's request for this note.

1. **Validated completion only.** A reward is decided from events the reward engine already accepted (a paid task occurrence, a finished focus session, a ticked milestone that passed its age rule), never from a bare button or from text. A newly added reward adds no new tap that pays by itself.
2. **Bounded.** Every new payment has a per-record limit (once per goal, once per task per week) and a per-week ceiling across all records, so the most it can add in a week is known before it is built. Lifetime thresholds are finite and spaced apart, never repeating without end.
3. **No grind.** It cannot be produced by making many cheap goals, milestones or tasks: it pays on effort the ledger already paid, not on the number of records created, and creating, editing, moving or generating records pays nothing (`PLAN.md` 12.1).
4. **No attendance.** It reads no streak, no consecutive-day or consecutive-week count, no time of day and no "first of the day" (`POKEMON_ECOSYSTEM.md` 10.0 rule 5). Missing it takes nothing already earned, and no run is lost when it resets. No expiring offer, decay, cooldown or login reward.
5. **Never sensitive.** It reads only opaque ids, counts and times from PLAN's own paid events. It never reads a goal's title, notes or subject, which can be about weight, money or a diagnosis (a goal carries no category, `PLAN.md` 3.5). It never reads a record linked from another module, and never anything from CARE content, HEAL values, MINT amounts, BASE inventory or LINK identity. HEAL goals, weights and adherence never pay (`HEAL.md` 12.3, `docs/economy.md` section 1), and a MINT goal or balance pays nothing, ever.
6. **Never inflated to prop up an unused feature.** A payout is justified by the effort it follows, compared with what the same effort already pays elsewhere, and never by "goals (or any feature) are not used enough". Low use of a feature is not evidence for a larger reward. The app keeps no telemetry, so usage is never measured anyway. A reward for effort must also not exceed what the same effort pays as ordinary tasks and focus would, over the same week, by more than the economy session accepts.
7. **One action, one reward owner** (`PLAN.md` 12.2), idempotent by a stable event id, and never taken back: undo, redo and reopening respect payment history, and a re-tick pays nothing a second time.

## 4. Goals and milestones

**Today:** section 2. The owner decided the milestone payout stays, and this note keeps it. What is open is the **finished goal**, where `POKEMON_ECOSYSTEM.md` 10.0 rule 2 already names "a finished goal" as a rare action that should open an **outbreak** (REP-069 lists it as open for the other modules).

| Option | What it is | Against the tests |
|---|---|---|
| **G-A** Leave as is | A milestone pays a Super Candy, a finished goal a Nature Mint. Badges and the Hall of Fame stay display only | Passes. Nothing marks a long goal as different from a short one |
| **G-B** Outbreak on a finished goal, with proof of effort | On top of the Nature Mint, a finished goal opens one outbreak of the Plan Region (a pick of 3 Pokémon of better rarities than an egg, caught directly, fixed shiny rolls, the same shape as MINT's). Only when the goal's life holds paid effort: its age passes a minimum, and PLAN's ledger shows a minimum number of paid linked task occurrences or focus minutes for it. Once per goal; goals finished again after adding a milestone pay nothing again | Passes 1 to 7 if the proof uses only counts of paid events. The proof is what stops a goal made, ticked after a day and cashed in |
| **G-C** The same without proof of effort | Any goal with every milestone ticked after a minimum age | Fails test 3 in spirit: one goal with one milestone can be made and ticked. The age gate slows it, but the premium is rare and large, so it should not rest on a tick alone |
| **G-D** Outbreak for each milestone | A milestone opens a smaller outbreak | Fails tests 2 and 3: milestones are cheap to make (the daily cap that once answered this was removed at 0.301.0; the 24-hour age stays) |

**Recommendation: G-B.** It is the owner's own rule 2 with the missing condition, and it rewards the one thing the ledger can see, effort. The minimum age and the minimum paid effort are set by the economy session, which also states what happens to a goal whose work was done outside the app (it still pays today's Nature Mint, as now; only the premium needs proof). If linked tasks are rare, that is not a reason to lower the proof (test 6).

**Display first, either way.** Section 7 (S-B) is where a finished milestone and a finished goal gain the "moment" the interview found missing, without paying.

## 5. Weekly frequency targets

**Today:** a target no longer exists and the old one pays nothing (`PLAN.md` 5). REP-057 lists a frequency target among the open recurrence presets, which needs a migration and its own spec, so this note does not assume the field returns.

The weekly shape that fits the tests is a **bonus for keeping a plan the player already wrote**: a task that repeats weekly on chosen days has a count built into its own rule (Monday, Wednesday, Friday is three).

| Option | What it is | Against the tests |
|---|---|---|
| **W-A** Nothing | Occurrences pay one by one, as now | Passes. A week of three kept promises feels the same as one |
| **W-B** "Kept the week", derived | For a task whose repeat is weekly on selected days, when every occurrence of a calendar week was completed and each was paid (so each passed its minimum age), pay one small bonus, once per task per week, at most a set number of bonuses across all tasks in a week. No new field: the count comes from the repeat rule. A daily repeat is not eligible (it already pays every day, and "every day" is attendance). A week with a skipped or moved occurrence pays no bonus and loses nothing. Evaluated when the undo window of the last occurrence closes; never taken back | Passes 1 to 7 if the owner answers question 3 "within one week is not attendance". Reads counts of paid occurrences in one week, never consecutive weeks. The bonus is bounded below one ordinary payout of that task (to be confirmed in simulation), so repeats cannot be cheaper to fake than to do |
| **W-C** Typed target "N a week" returns | The player writes N | Needs a migration and a spec (REP-057), and N is unvalidated: N = 1 on an ordinary task is a tap. Test 3 holds only through the weekly ceiling. More surface, same effect as W-B |
| **W-D** Care-style rhythm for PLAN | "Paid tasks on 4 days of a week" | Counts distinct days, the closest to attendance; avoid unless the owner decides the opposite in question 3, and it rewards doing little on many days |

**Recommendation: W-B.** It rewards keeping a plan, adds no field and no migration, and cannot be made by adding records. It stays quiet for anyone who does not repeat tasks weekly, so it props up nothing. If the owner prefers a typed target later, W-C is W-B with a field, nothing else changes.

## 6. Sustained use over months

Sustained use is already shaped by quests, trainer rank and the welcome-back gift (section 2). The risk in adding more is the streak: the owner removed attendance from the reward contract (rule 5), so nothing below reads a run of days or weeks.

| Option | What it is | Against the tests |
|---|---|---|
| **S-A** Nothing more | Quests, rank and the Hall of Fame stay | Passes. Nothing new to balance |
| **S-B** Long-term marks, display only | Lifetime marks on the Growth screen or the Trainer Card (`PLAN.md` 9.1 "Not built"; `docs/design.md` Retention "Badges for milestones ... as gym badges"): paid tasks, focus hours and active days, shown as badges at thresholds, each saying what it counts and over which days (`docs/design.md` Growth). Derived from history, stored nowhere, paying nothing | Passes by construction: no payout to inflate or farm, no attendance (a total, never a run), nothing sensitive (counts only). Gives the missing moment |
| **S-C** One-off item at lifetime thresholds | Each S-B mark also hands over one fixed item once (no repeats, never a loop), the thresholds far apart so the list is finite, counted from paid events only | Passes if the thresholds count paid, rank-weighted effort (the trainer points the engine already keeps), the item list is short and the total value is in a ceiling. It rewards volume, so it needs a simulation before it ships |
| **S-D** Seasonal or monthly "challenge" | A target per month | Fails test 4: an expiring offer, and a month missed is a lost chance |

**Recommendation: S-B now, S-C only after the owner has lived with S-B and seen the simulation.** The marks cost no balance and answer the interview's "no moment" gap directly.

## 7. How the pieces fit, and the ceiling

Taking G-B, W-B and S-B: one display piece (S-B), one weekly bonus (W-B) and one rare premium per finished goal (G-B). Ceilings so that none of them can run away:

- W-B: at most one bonus per task per week and a set number across all tasks in a week.
- G-B: at most one outbreak per goal and the outbreak queue's existing limit (at most 5 wait, `docs/economy.md` section 1).
- S-B and S-C: finite thresholds.
- A combined ceiling: the three together may add no more in an ordinary week than the owner accepts in question 5, measured by `simulateEconomy` for a light, a typical and a heavy week (`POKEMON_ECOSYSTEM.md` 10.3), with the same reporting as other rule changes.

None of these changes the "easy things still pay at once" loop. They only add a late, bounded, visible echo for effort that was demanding.

## 8. If the owner agrees: what changes where

Rule text first, in this order, then code, in a separate session with its own ask-first:

1. `MODULES/PLAN.md` 9 (goals), 5.4 and 12.1 (weekly bonus), and a new subsection for the display marks; `FEATURES/POKEMON_ECOSYSTEM.md` 10.0 rule 2 gains the proof-of-effort condition for a finished goal.
2. `docs/economy.md` (source row, cap row, "No row reads attendance" wording if question 3 is answered B) and `docs/design.md` (Growth, Retention) to describe what the code does after it is built.
3. Code: the new events and caps in `plan-core` and `pokemon-core`, `RewardRules.VERSION` bumped, `GoldenVectorTest` regenerated, `./gradlew :plan-core:simulateEconomy` run and its report in the PR, a stable event id per new payment (`weekly-<task id>-<ISO week>`, `goal-<goal id>`) and tests for double payment, undo and migration (no historical replay).
4. Backlog and `IMPLEMENTATION_GUIDE.md` in the same PR as each build; nothing is marked built from this note.

## 9. Questions for the owner

1. **A finished goal's premium (section 4).** Rule 2 already says a finished goal should open an outbreak (a pick of 3 Pokémon). Should it need proof that real effort went into the goal?
   - A. Yes: the goal must have a minimum age and some paid linked effort (numbers by the simulation).
   - B. No: any goal with all milestones ticked after a minimum age.
   - C. No outbreak for goals; keep the Nature Mint only.
   Recommendation: A. A tick alone can be made in a day, and this premium is the rare one.
2. **Weekly targets (section 5).** What should a week of kept effort pay?
   - A. Nothing more than each task pays now.
   - B. A small bonus, read from the task's own weekly repeat days (no new field).
   - C. Bring back a typed "N a week" target (needs a migration and a spec first).
   Recommendation: B.
3. **What counts as attendance (rule 5).** CARE's rhythm pays for care done on 4 days of a week, and option W-B counts occurrences inside a week. Is a count inside one calendar week allowed, with nothing carried to the next week?
   - A. Allowed. CARE's rhythm and W-B stand.
   - B. Not allowed. CARE's rhythm is reworked in its own decision, and W-B is dropped.
   Recommendation: A. Nothing is a run, nothing carries over, and a missed week loses nothing.
4. **Sustained use (section 6).**
   - A. Nothing more.
   - B. Lifetime marks on Growth or the Trainer Card, display only.
   - C. B plus one fixed item at each far-apart mark, later.
   Recommendation: B now, C only after a simulation.
5. **A ceiling.** How much may all new long-term rewards add in an ordinary week, compared with a day of ordinary tasks and focus?
   - A. Less than one ordinary day's reward.
   - B. About one to two days' reward.
   - C. No stated ceiling now; the simulation proposes one.
   Recommendation: C, then the owner picks from the simulated light, typical and heavy weeks.

**Owner's answers (3 December 2026), given with the honor-system philosophy of section 3:** 1 **B** (no proof of effort; any goal with every milestone ticked after the minimum age opens the outbreak), 2 **B** (a small weekly bonus read from the task's own repeat days; no typed target, which the owner also dropped from PLAN), 3 **A** (a count inside one calendar week is allowed, nothing carries over), 4 **C** (lifetime marks, display only, and later one fixed item at each far-apart mark), 5 **C** (no stated ceiling; the economy session's simulation proposes light, typical and heavy weeks and the owner picks). **Nothing is built and no `RewardRules` number changed**: the amounts, the minimum age and the marks are still the economy session's job (`game-rules` skill), with `RewardRules.VERSION` and the golden vector changing then.

Defaults applied if a question stays unanswered: nothing changes. The milestone and finished-goal payouts stay exactly as in section 2 and nothing new pays.
