# Decision records: heal-core

Moved here from code comments in the comment audit (21 November 2026). Each entry is a decision, rule or constraint that
the code alone does not show. Entries are grouped by source file; a line saying "Documented in" means the owning doc
already holds the rule and the entry only points to it.

## `heal-core/src/commonMain/kotlin/app/pokeplan/heal/HealData.kt`

### HealKinds names

Each kind of private HEAL record is kept in its own table family (`heal_activity`, `heal_hydration`, ...) so it can be read, exported or erased alone. `HealKinds.field` names are stable because they are persisted; renaming one needs a migration.

## `heal-core/src/commonMain/kotlin/app/pokeplan/heal/HealImport.kt`

### Imported.Vital value units

An `Imported.Vital` value is in the type's own unit (`VitalType.unit`): bpm, percent, and skin temperature in degrees Celsius.

### Steps and vitals duplicate check

`HealImport.duplicateOf` returns null for steps and vitals: a count or reading is never something the player wrote, and one per day replaces itself, so it cannot repeat a record of another source.

## `heal-core/src/commonMain/kotlin/app/pokeplan/heal/HealRules.kt`

### HealRules.STEPS_MAX

`HealRules.STEPS_MAX` (200,000) is a validity bound, not a target: a day's step count above it is not a step count and is refused. Nothing about steps is ever judged.

### HealRules.FUTURE_SLACK_MILLIS

`FUTURE_SLACK_MILLIS` (5 minutes) lets a session or drink that ends slightly in the future still pay today: a phone's clock can be a little ahead of what the user typed. Anything further ahead is refused for payment.

### HealRules.participationPays

`participationPays` does not check Field Research opt-in: the caller must, and only a player who has opted in is paid for a drink. It also pays only a drink logged now (not backfilled) and only the first one of the day.

## `heal-core/src/commonTest/kotlin/app/pokeplan/heal/HealRulesTest.kt`

### HealRulesTest day

`HealRulesTest.day` (7 November 2026) is a Saturday, and the week tests assert dates derived from that weekday: the week starts on Monday 2 November (or Sunday 1 November when asked), so the day sits at the end of its week.
