# Module parity: Pokémon found on an ordinary active day (REP-068)

**Historical snapshot:** measured after the pace of rules version 53, not the current rules. Simulated 180 days, one fixed random seed (68), rewards on in every module, starting from a new save. Regenerate before using these figures to assess current balance.

## Result

| Module | Finds per day | Egg meter | Focus egg | Own method | Outbreak | Days per find | Share of Care |
|---|---|---|---|---|---|---|---|
| Plan | 4.99 | 3.00 | 1.00 | 0.99 | 0.00 | 0.20 | 93.84% |
| Care | 5.32 | 0.00 | 0.00 | 5.32 | 0.00 | 0.19 | 100.00% |
| Heal | 4.91 | 0.00 | 0.00 | 4.91 | 0.00 | 0.20 | 92.28% |
| Mint | 5.06 | 0.42 | 0.00 | 4.50 | 0.14 | 0.20 | 94.99% |
| Base | 5.10 | 0.00 | 0.00 | 5.10 | 0.00 | 0.20 | 95.82% |
| Link | 5.25 | 3.00 | 0.00 | 2.25 | 0.00 | 0.19 | 98.64% |

Lagging (below the median of 5.08 a day), slowest first: Heal (4.91), Plan (4.99), Mint (5.06).

## The assumed ordinary day

| Module | Each day |
|---|---|
| Plan | 3 rank C tasks, one 50-minute focus session, 1 one-off event (saved the day before it arrives). No note writing. |
| Care | 2 routines, 1 calm break of 3 minutes, 1 journal entry. |
| Heal | 1 walk of 30 minutes, 8,000 steps, 1 night, 1 drink, 2 new records (a symptom and a health note). |
| Mint | 3 expenses typed and dated today, 1 balance check every 7th day. No weekly review. |
| Base | 2 daily chores, 1 recipe cooked every 2nd day. No upkeep, no shopping put away. |
| Link | 1 follow-up finished, 1 memory every 2nd day. No Friend Safari visit. |

The ranking depends on these assumptions. Anything a day leaves out brings no finds here.

## Own method, by way (180 days)

| Module | Way | Found |
|---|---|---|
| Plan | Mystery Gift | 179 |
| Care | Honey Tree | 480 |
| Care | Hot spring | 240 |
| Care | Dream World | 238 |
| Heal | Poké Radar | 225 |
| Heal | Safari walk | 180 |
| Heal | Pokémon Sleep | 150 |
| Heal | Fishing rod | 150 |
| Heal | Nurse's egg | 179 |
| Mint | Gimmighoul coins | 810 |
| Base | Secret Base visitor | 648 |
| Base | Pokéblocks | 270 |
| Link | Pokémon Snap | 405 |

## Check that the day was paid

Actions the ledger recorded over 180 days.

| Module | Recorded |
|---|---|
| Plan | focus 180, task 540 |
| Care | calm_break 180, kept 180, routine 360, weekly_rhythm 26 |
| Heal | activity 180, kept 180, participation 180, steps 720 |
| Mint | kept 1, logged 540, reconciled 25 |
| Base | chore 360, kept 2 |
| Link | follow_up 180, kept 181, memory 90 |

## Where the numbers come from

**Real code (the Result tables):** `GameStore` and the Care, Heal, Mint, Base and Link stores, with their reward engine, egg meters, method thresholds, ledger and outbreaks. A find is a new Pokémon hatched, a new method encounter or a new outbreak. Waiting finds are all claimed at the end of each day, so the limit of 5 waiting never stops a way from filling.

**Stand-ins:** the 8,000 steps are sent to `GameStore.heal` as 4 step payments (the count `HealRules.stepPayments` gives), not read through a health import. Cooking calls `BaseStore.cooked` without a saved recipe.

**By hand (illustration only, not a cross-check):** these calculations divide the unmultiplied actions by the thresholds and omit pace multipliers and other effects. They are not directly comparable to the simulated totals.

| Module | By hand, finds per day | Sum | Simulated |
|---|---|---|---|
| Plan | 3.80 | 3 tasks x meter 3 / 5 + 1 focus egg + 1 Mystery Gift | 4.99 |
| Care | 1.33 | 2/3 Honey Tree + 1/3 Hot spring + 1/3 Dream World | 5.32 |
| Heal | 1.97 | 1/2 Radar + 4/10 Safari + 1/3 Sleep + 1/3 Fishing + 2/5 Center | 4.91 |
| Mint | 0.96 | 3/4 coins + Ledger Egg 2/4 a week + 1 outbreak a week | 5.06 |
| Base | 0.57 | 2/5 visitor + 0.5/3 Pokéblocks | 5.10 |
| Link | 0.58 | 0.5/2 Snap + follow-up 1/3 Delibird mail | 5.25 |

## Not counted

The one-time Pokémon for a module's first record, world visitors and befriending, Friend Safari, weekly review, upkeep (Rotom), shopping put away (fossils), and Unown (needs note writing on 7 different days).

## Run again

`PARITY_REPORT=$PWD/docs/module-parity-report.md ./gradlew :app-core:jvmTest --tests app.pokeplan.app.ModuleParityTest --rerun`
