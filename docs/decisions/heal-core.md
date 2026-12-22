# Decision records: heal-core

Moved here from code comments in the comment audit (21 November 2026). Each entry is a decision, rule or constraint that
the code alone does not show. Entries are grouped by source file; a line saying "Documented in" means the owning doc
already holds the rule and the entry only points to it.

## `heal-core/src/commonMain/kotlin/app/pokeplan/heal/HealData.kt`

### HealKinds names

Each kind of private HEAL record is kept in its own table family (`heal_activity`, `heal_hydration`, ...) so it can be read, exported or erased alone. `HealKinds.field` names are stable because they are persisted; renaming one needs a migration.

### Workout templates

A template id on an activity is only a hint about what it was filled from, never a link that changes the record. A saved template schedules nothing, pays nothing and is never counted as a kept record. Exercises are typed by the player, with no built in library.

### Medications

HEAL never decides, checks or suggests a dose. Adherence logging is optional and never pays.

### Dose supply on undo

Each dose log records whether it took one from the supply, so Undo gives one back only then (owner, 12 December 2026). Doses logged before 0.376.0 have no value, and for them a taken dose still gives one back.

### Today and reminder defaults

Weight is the one Today line that starts off. Insights and the reminder master switch default to on, so an older save keeps its reminders and opens with insights.

### Saved workouts storage

Saved workouts live with the sealed state fields, not as a record table, so no migration was needed.

### Huawei Health ranges

Huawei history pages give either a range or a length per day, so each end of a range is its own reading. Heart rate is kept as a range per day (owner, 21 November 2026). The single value HEART_RATE type stays for older saves and other providers.

### Cycle records

A cycle record is a start date and a length in days, with no flow, symptoms, prediction or judgement, and it never pays (owner, 30 November 2026).

## `heal-core/src/commonMain/kotlin/app/pokeplan/heal/HealImport.kt`

### Imported.Vital value units

An `Imported.Vital` value is in the type's own unit (`VitalType.unit`): bpm, percent, and skin temperature in degrees Celsius.

### Steps and vitals duplicate check

`HealImport.duplicateOf` returns null for steps and vitals: a count or reading is never something the player wrote, and one per day replaces itself, so it cannot repeat a record of another source.

### Day range merge

A later read that saw less of a day must not narrow the range already stored for it. The range only widens.

## `heal-core/src/commonMain/kotlin/app/pokeplan/heal/HealRules.kt`

### HealRules.STEPS_MAX

`HealRules.STEPS_MAX` (200,000) is a validity bound, not a target: a day's step count above it is not a step count and is refused. Nothing about steps is ever judged.

### HealRules.FUTURE_SLACK_MILLIS

`FUTURE_SLACK_MILLIS` (5 minutes) lets a session or drink that ends slightly in the future still pay today: a phone's clock can be a little ahead of what the user typed. Anything further ahead is refused for payment.

### HealRules.participationPays

`participationPays` does not check Field Research opt-in: the caller must, and only a player who has opted in is paid for a drink. It also pays only a drink logged now (not backfilled) and only the first one of the day.

### Period cycle length

A provider's own cycle length wins. Otherwise the length is the days to the next start, and only when that is an accepted length, so a month that was never marked gives none.

### Suggestions

A suggestion is only ever tied to a target the player set (water or active minutes). Never about weight, food, sleep or a reading, and nothing without a target or once it is reached.

### Repeat last weight

A weight already taken today is not offered again, so a second tap never doubles a reading.

### Today metrics

Today never shows a bare zero: each metric is a value, a stale value with its age, or not logged. Medications show only once one exists.

## `heal-core/src/commonTest/kotlin/app/pokeplan/heal/HealRulesTest.kt`

### HealRulesTest day

`HealRulesTest.day` (7 November 2026) is a Saturday, and the week tests assert dates derived from that weekday: the week starts on Monday 2 November (or Sunday 1 November when asked), so the day sits at the end of its week.

## `heal-core/src/commonMain/kotlin/app/pokeplan/heal/HealInsights.kt`

### Insight sentences

Insights state what the logged data shows and how much data stands behind it. They never advise, grade or name a cause, and are never stored or paid. A day with no record is not logged, never zero. Below the minimum a place says nothing, or one neutral note that nothing has been logged for a while (owner, 3 December 2026). The minimums are tuning values.

### Hidden metrics

When insights are off or a metric is hidden from Today there is no sentence and no trend chart. Weight stays quiet until the player chose to see it on Today.

### Goal line wording

The goal line reads "so far", never "behind" or "missed", and says nothing until something is logged.

## `heal-core/src/commonMain/kotlin/app/pokeplan/heal/HealTrends.kt`

### Missing days in charts

A day with nothing logged is left empty, never drawn as zero and never joined across. Charts are derived in memory and stored nowhere. Below the minimum of logged days there is no chart and no placeholder.

### Chart availability

Whether a chart exists is decided on the last 28 days, so switching range never makes it vanish.

### Trend wording

Trend lines and comparisons state facts with no verdict. The skin temperature average is the window's own, not a medical baseline and not Huawei's, and is never called core temperature.

### Cycle history

Only finished cycles are charted and nothing is predicted (owner, 8 December 2026).

### Sleep overlaps

Overlapping nights are counted once, because a manual entry and an imported one can describe the same sleep. A night crossing midnight is split across both days.

## `heal-core/src/commonMain/kotlin/app/pokeplan/heal/ReadingGroups.kt`

### Reading tiles

Readings are one tile per group and one line per day, with ranges for the day. Values are shown as read and never called good, bad, high or low (owner, 21 November 2026).

## `heal-core/src/commonMain/kotlin/app/pokeplan/heal/HealData.kt`

### Dose supply undo

Whether logging a dose took one off the supply is stored, so Undo gives one back only then (owner, 12 December 2026). Doses logged before 0.376.0 hold null and keep the old rule: a taken dose gives one back.

### Defaults on an older save

Reminders and insights are on by default so an older save keeps them. Weight is the one Today line that starts off. Saved workouts live with the sealed state fields, not a record table, so they need no migration.

### Heart rate and cycles

Heart rate is kept as a range per day, not one entry per reading (owner, 21 November 2026); the single reading type stays for older saves and other providers. A period start is a date and nothing more: no flow, symptoms, prediction or reward (owner, 30 November 2026).

## `heal-core/src/commonMain/kotlin/app/pokeplan/heal/Food.kt`

### Unknown is never zero

A missing nutrient stays missing. A total is the sum of the known figures and names which are incomplete. A recipe figure that any part does not know is unknown for the whole recipe, since a partial sum would read as the whole. Values are stored as typed, never rounded.

### A logged meal is a copy

An entry copies the food's name, serving and figures, so changing or deleting a saved food never rewrites a past day.

### One daily payment for drinks and meals

The day's first drink or meal logged pays, together, so neither is a reason to log more (`docs/pokelife/MODULES/HEAL.md`, "Pokémon"). Saved foods and meals pay nothing.
