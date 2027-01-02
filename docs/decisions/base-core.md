# Decision records: base-core

Moved here from code comments in the comment audit (21 November 2026). Each entry is a decision, rule or constraint that
the code alone does not show. Entries are grouped by source file; a line saying "Documented in" means the owning doc
already holds the rule and the entry only points to it.

## `base-core/src/commonMain/kotlin/app/pokeplan/base/BaseData.kt`

### Recurrence

`Recurrence` repeats a chore or maintenance schedule from its first date, every N units, with no cron-like forms. A month shorter than the first date's day uses its last day. `weekdays` are ISO numbers (1 Monday to 7 Sunday), only meaningful for WEEKLY; empty means the weekday of the first date.

### ChoreEntry

A `ChoreEntry` records what the user did about one occurrence (done, skipped or put off to `deferTo`). The occurrence is named by `dueDay` (for an unscheduled chore, the day it was done), so one occurrence has at most one entry and undo is removing it. `paid` is set once Habitat Discovery has paid.

### ChoreView

`occurrence` is the occurrence that matters now and the key an entry is saved under; `dueDay` is when it is due and differs from it only for an occurrence that was put off. `entry` is what was done about it, if anything.

### MaintenanceSchedule.firstDue

`firstDue` is the date a maintenance schedule started and the anchor a calendar schedule counts from, so a month-end date never drifts after a clamped month.

### BaseSettings.hidden

`hidden` holds the overview sections the user folded away, by key: "chores", "supplies" and "maintenance".

### BaseSettings.areasSeeded

`areasSeeded` records that the starting areas were offered once, so deleting them all does not bring them back.

### BaseKinds

Each kind of private BASE record has its own table family whose names start with `home_` (`home_area`, ...). The names are stable and keep the old module name after BASE was renamed from HOME, so existing saves and backups still read.

## `base-core/src/commonMain/kotlin/app/pokeplan/base/BaseRules.kt`

### BaseRules.trimEntries

Each chore keeps its newest entry however old it is. That entry is what says it was done, so dropping it would bring a finished chore back.

### BaseRules.view

The private `view` overload takes a chore's own entries already picked out, so listing many chores reads the history once instead of once per chore.

### BaseRules.wheneverView

A chore with no date has one occurrence for good, so its payment id ends in `whenever`, not in the day it was done. `basePaid` keeps those ids when it drops the oldest after 1,000, or undoing and redoing such a chore months later would pay again. There are only as many as chores without a date, so the list stays small. A skip holds for its own day only, because the key says "Skip today" and a one-time chore would otherwise be lost. A put off day that has passed counts for nothing: older saves hold such entries from when the keys did nothing, and they must not appear as overdue.

### BaseRules.chorePays

`chorePays` only asks whether Habitat Discovery is on. There is no daily count.

### BaseRules.ENTRY_KEEP_DAYS

Chore history entries older than 400 days (`ENTRY_KEEP_DAYS`) are dropped when a new one is added (BASE.md 4.2). The history screen shows only the newest 60.

## `base-core/src/commonMain/kotlin/app/pokeplan/base/Room.kt`

### Decorations.pick hash

The decoration an upkeep payment finds is chosen with an FNV-1a hash over the event id's characters, not a platform hash, so the same event names the same decoration on every platform and on replay.

### Room.tidy

`Room.tidy` drops placements the player no longer owns, cells off the floor, and a second use of the same cell or decoration (a damaged or hand-edited save); the earlier record of each wins.

## `base-core/src/commonTest/kotlin/app/pokeplan/base/BaseRulesTest.kt`

### Schedules property test

The schedule property test skips recurrences whose chosen weekdays leave out the anchor's own day, because the anchor is then not an occurrence; that case is covered by `anchorOutsideTheChosenWeekdaysIsNotAnOccurrence`.

## `base-core/src/commonMain/kotlin/app/pokeplan/base/Plots.kt`

### Plots are pure and tolerate clock changes

All plot numbers are starting values to tune, and clock and randomness are passed in. A start time in the future, from a clock set back, counts as now.

## `base-core/src/commonMain/kotlin/app/pokeplan/base/RecipeImport.kt`

### Only declared recipes are read

Only schema.org Recipe structured data is read, never guessed from the page, and the page is not kept. Reading is capped at the same size the fetcher stops at. Text is entity decoded twice because pages often double escape.

## Count from when done

A chore counted from when it is done has no calendar of its own, so its first date stops applying after the first time, and Put off is how it moves. It pays only when done on or after its due day: each finish makes a new occurrence, so early finishes would otherwise pay every day.

## The first weekday counts in chore rules

The owner chose that the first weekday in Me applies to counting as well as to calendars, so every-N-weeks chores and the weekly tally take it as a required argument, with no Monday default that a new caller could fall back on. Changing it can move which week is on. That can add at most what editing the repeat already could, and no payout number changes.

## `base-core/src/commonMain/kotlin/app/pokeplan/base/Recipes.kt`

### RecipeRules.inStock is strict on purpose

A line wrongly left unticked means something is not bought, and a line wrongly ticked costs one tap. So only the same food name matches, and words that change the food ("dried", "ground", "sesame") are never dropped.

## `base-core/src/commonMain/kotlin/app/pokeplan/base/CookingLibrary.kt`

### Framework recipes keep copied text and lookup ids

The builder copies ingredient and step text so a personal recipe is independent of later bundled content. It keeps stable framework, component and step lookup ids so explicit tips and guides still open, and adjusts only links to entries that remain. Duplicate ingredients are not combined across components because different contexts can need them separately.

## `base-core/src/commonMain/kotlin/app/pokeplan/base/BaseData.kt`

### Cooking personal fields stay outside table slices

Personal components, substitutions, notes and favourites are serialized with the rest of BASE so existing storage and backups carry them without a database migration. Unknown fields in older documents take their defaults, and built-in content updates never write to BaseData.
