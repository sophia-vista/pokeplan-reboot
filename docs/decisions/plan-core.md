# Decision records: plan-core

Moved here from code comments in the comment audit (21 November 2026). Each entry is a decision, rule or constraint that
the code alone does not show. Entries are grouped by source file; a line saying "Documented in" means the owning doc
already holds the rule and the entry only points to it.

## `plan-core/build.gradle.kts`

### simulateEconomy task

The `simulateEconomy` Gradle task in plan-core plays months of simulated players through the reward engine and writes `docs/economy-report.md`. The report is generated on demand and git-ignored, never committed.

## `plan-core/src/commonMain/kotlin/app/pokeplan/plan/FocusSession.kt`

### FocusSession lead and lure locked at start

A `FocusSession` locks `leadIdAtStart` (Plan's party lead at that moment) and `lure` when it starts, so perks use that lead even if the party changes later. The lead was saved as `buddyIdAtStart` by older builds, so the field keeps `@SerialName("buddyIdAtStart")` to read old saves. `apply` and `tick` are pure: `apply` takes an event and the time and returns the next session; `tick` only moves the clock (grace expiring, a long emergency pause ending, the timer finishing).

### Resume from a pause never subtracts

When a pause ends, the time added to `pausedMillis` is `now - pause start` clamped at 0, so a clock set back by the player cannot shorten the pause time already counted.

### FocusSession.toEffortEvent perks

The reward event of a completed session must be applied to a player state whose Plan lead is `leadIdAtStart`, so the perks used are the ones locked in when the session started.

## `plan-core/src/commonMain/kotlin/app/pokeplan/plan/Goal.kt`

### Goal.hallOfFameParty for old goals

A goal finished before 0.197.0 has an empty `hallOfFameParty`, because the Plan party was not recorded then; its Hall of Fame row shows no party.

### GoalRules.reopenMilestone keeps rewarded

Un-ticking a milestone keeps its `rewarded` mark, so ticking it again never pays the Super Candy twice.

## `plan-core/src/commonMain/kotlin/app/pokeplan/plan/Habit.kt`

### Habit.paidOn

`paidOn` holds the last day a habit completion paid, kept apart from `completions`, so undoing and ticking again on the same day never pays twice.

### Habit streak for per-week and per-month targets

A daily or weekday habit counts days (with the free miss per week). A per-week or per-month habit counts successful weeks or months, and a period that is one completion short still counts, so one slip never breaks the streak. The current period is ignored until it is over.

## `plan-core/src/commonMain/kotlin/app/pokeplan/plan/PlanCalendar.kt`

### PlanCalendar.update on a repeating event

Changing an occurrence of a repeating event changes the whole series. Moving the occurrence's day moves every occurrence, together with the series' end and skipped days, by the same number of days. A blank title keeps the old one, and moving an all-day event's first day moves its last day with it.

### Moved event keeps what it paid

When an event is moved, its `paid` dates are shifted by the same number of days, so dragging a paid event to a later day does not pay it again.

## `plan-core/src/commonMain/kotlin/app/pokeplan/plan/PlanEvents.kt`

### PlanEvent.OWN_CALENDAR

PokéPlan's own events carry the calendar id -1 on the timeline, because device calendar ids are never negative.

### EventRepeat anchoring

Each `EventRepeat` rule follows the event's first day: Weekly on its weekday, Monthly on its date (the last day in shorter months), Yearly on its day and month. An event never repeats more often than daily.

## `plan-core/src/commonMain/kotlin/app/pokeplan/plan/QuickAdd.kt`

### QuickAdd grammar

Quick add turns a line like `Call mum tomorrow 5pm #Social !B` into task fields. `!A` to `!E` is the difficulty rank and `#Groceries` a list name. Dates: today, tomorrow, tonight, weekdays (`friday`, `next mon`: the next one after today), `in 3 days`, `in 2 weeks`, `2026-11-01`, `oct 25`, `25 oct`. Times: `5pm`, `5:30pm`, `17:30`, optionally after `at`. Durations: `30m`, `45 min`, `2h`, `1h30`, `for 90 minutes`. `by` or `due` before a date or time makes it the deadline instead of the planned day. Everything else is the title.

### QuickAdd longest estimate

Quick add reads estimates up to one day (1440 minutes). A longer or zero amount stays in the title as typed.

## `plan-core/src/commonMain/kotlin/app/pokeplan/plan/Recurrence.kt`

### Repeat.Weekly with no days

A `Repeat.Weekly` with empty `days` means the weekday of the start date.

### MonthlyRule.DayOfMonth in short months

A `MonthlyRule.DayOfMonth` rule falls on the last day of the month in months that are shorter, and is never skipped.

### Recurrence dates are wall-clock

`Recurrence` dates are wall-clock, so the time of day stays the same across daylight saving. Skipped dates are not generated but still count towards `RepeatEnd.After`.

### Moved recurring instance keeps its id

A recurring instance the player moved to another day is still the instance of its original date: its id (`<series>-<date>`) says so, and no second task may take that id. `RecurringTasks.instancesToCreate` therefore checks existing ids as well as planned dates.

### RecurringTasks.momentOf in a DST gap

The moment of a wall-clock time inside a daylight-saving gap is the time after the clock jumps forward past it.

## `plan-core/src/commonMain/kotlin/app/pokeplan/plan/Streak.kt`

### Rest days capped per month

Rest days are capped at 14 per month (tune) so they stay a pause and not a way to hold a streak forever.

## `plan-core/src/commonMain/kotlin/app/pokeplan/plan/TaskViews.kt`

### TaskViews.outstanding grouping

`TaskViews.outstanding` puts tasks in no list, or in a list that is no longer in the given list order, into the Inbox group first, then the lists in order. The filter narrows by search, list and difficulty but its status is ignored (only open tasks); within a group the filter order applies (by day, undated last) and empty groups are left out.
