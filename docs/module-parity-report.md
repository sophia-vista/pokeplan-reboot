# Module parity: Pokémon found on an ordinary active day (REP-068)

Measurement only. No rule or number was changed. Simulated 180 days, one fixed random seed (68), rewards on in every module, starting from a new save.

## Result

| Module | Finds per day | Egg meter | Focus egg | Own method | Outbreak | Days per find | Share of Plan |
|---|---|---|---|---|---|---|---|
| Plan | 3.79 | 1.80 | 1.00 | 0.99 | 0.00 | 0.26 | 100.00% |
| Care | 1.33 | 0.00 | 0.00 | 1.33 | 0.00 | 0.75 | 35.14% |
| Heal | 1.97 | 0.00 | 0.00 | 1.97 | 0.00 | 0.51 | 51.83% |
| Mint | 0.96 | 0.07 | 0.00 | 0.75 | 0.14 | 1.05 | 25.18% |
| Base | 0.57 | 0.00 | 0.00 | 0.57 | 0.00 | 1.76 | 14.93% |
| Link | 0.58 | 0.33 | 0.00 | 0.25 | 0.00 | 1.71 | 15.37% |

Lagging (below the median of 1.14 a day), slowest first: Base (0.57), Link (0.58), Mint (0.96).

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
| Care | Honey Tree | 120 |
| Care | Hot spring | 60 |
| Care | Dream World | 60 |
| Heal | Poké Radar | 90 |
| Heal | Safari walk | 72 |
| Heal | Pokémon Sleep | 60 |
| Heal | Fishing rod | 60 |
| Heal | Nurse's egg | 72 |
| Mint | Gimmighoul coins | 135 |
| Base | Secret Base visitor | 72 |
| Base | Pokéblocks | 30 |
| Link | Pokémon Snap | 45 |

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

**By hand (cross-check only, not used in the tables above):** thresholds divided into the assumed day. Differences come from rounding over 180 days and from random perks.

| Module | By hand, finds per day | Sum | Simulated |
|---|---|---|---|
| Plan | 3.80 | 3 tasks x meter 3 / 5 + 1 focus egg + 1 Mystery Gift | 3.79 |
| Care | 1.33 | 2/3 Honey Tree + 1/3 Hot spring + 1/3 Dream World | 1.33 |
| Heal | 1.97 | 1/2 Radar + 4/10 Safari + 1/3 Sleep + 1/3 Fishing + 2/5 Center | 1.97 |
| Mint | 0.96 | 3/4 coins + Ledger Egg 2/4 a week + 1 outbreak a week | 0.96 |
| Base | 0.57 | 2/5 visitor + 0.5/3 Pokéblocks | 0.57 |
| Link | 0.58 | 0.5/2 Snap + follow-up 1/3 Delibird mail | 0.58 |

## Not counted

The one-time Pokémon for a module's first record, world visitors and befriending, Friend Safari, weekly review, upkeep (Rotom), shopping put away (fossils), and Unown (needs note writing on 7 different days).

## Run again

`PARITY_REPORT=$PWD/docs/module-parity-report.md ./gradlew :app-core:jvmTest --tests app.pokeplan.app.ModuleParityTest --rerun`
