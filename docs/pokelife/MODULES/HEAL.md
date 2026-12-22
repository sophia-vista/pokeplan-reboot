# PokéLife — HEAL Module Specification

**Version:** 1.0  
**Status:** Owner-approved target specification  
**Decision status:** Field Research approved as HEAL's Pokémon acquisition identity  

> This document defines the intended HEAL experience and its module-specific contracts. The Product Bible is the product-wide authority; `../IMPLEMENTATION_BACKLOG.md` records delivery status. Shared visual rules: `../FEATURES/DESIGN_SYSTEM.md`; shared reminders: `../ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md#9-shared-reminder-and-notification-architecture`.

## 1. Purpose and product role

HEAL is PokéLife's practical physical-health and wellbeing region. It provides one useful place to record, review and understand activity, exercise, nutrition, sleep, recovery measurements, body measurements and selected personal health records.

HEAL must remain useful without a wearable, internet connection, game rewards or a health-platform account. It is a personal tracking and organization tool, not a clinical system, diagnostic service, treatment planner or replacement for professional care.

HEAL's core loop is: record or import health information; preserve its source and context; review a clear daily summary or history; optionally work toward a user-defined goal; and receive positive, privacy-preserving Field Research progression for eligible participation.

### 1.1 HEAL owns

- Activity and movement records.
- Fitness and workout sessions, exercise definitions and workout templates.
- Nutrition records, meal entries, food definitions and hydration logs.
- Sleep records and imported recovery measurements.
- Body measurements and their history.
- Personal health records supported by this specification: medication lists, symptom notes, appointments and health notes.
- Health-specific goals, summaries, history and trends.
- Provider connections, import configuration, source provenance and import reconciliation state.
- HEAL's Field Research progression and HEAL-originated reward eligibility events.

### 1.2 HEAL does not own

- Tasks, calendar commitments, focus sessions or general recurring responsibilities (PLAN).
- Emotional reflection, mood journals, Diary Cards, coping tools or self-care routines (CARE).
- Financial accounts, transactions, budgets or medical-expense management (MINT).
- General device utilities, clocks, timers or generic sensor tools (GEAR).
- Clinical diagnosis, treatment plans, prescribing, medication dose decisions or an authoritative medical record.
- The shared Pokémon collection, Pokédex, HEAL-specific party, Bag, Poké currency, Rare Candy, Super Candy or global reward ledger.
- External provider source records; HEAL stores permitted local snapshots and references, not ownership of the provider's original facts.

### 1.3 Boundary examples

| User action or record | Owner | Relationship |
|---|---|---|
| Completed workout and exercise sets | HEAL | Native record |
| Task to attend a workout | PLAN | May link to HEAL workout/template |
| Self-care routine involving stretching | CARE | CARE owns the routine; a completed workout is separately recorded in HEAL only when explicitly logged |
| Mood or emotional response to exercise | CARE | HEAL does not copy the reflection |
| Medication list and adherence note | HEAL | Private health record |
| Purchase of medication | MINT | Financial transaction; no automatic health-record access |
| Watch-originated heart-rate sample | Original provider | HEAL local snapshot with provenance |
| Pokémon recruited through Field Research | Shared Pokémon service | HEAL owns the acquisition event, not Pokémon storage |

No module may create a competing editable copy of a HEAL record. Cross-module surfaces use linked references or read-only projections.

## 2. Information architecture

HEAL uses one configurable landing screen and a small set of focused destinations. It must not become a dashboard containing every available metric.

### 2.1 Primary destinations

**Domains (owner, 22 December 2026; REP-156): activity, body, records.** Grouped places, not one per metric. Each place may hold two or three views behind one row of pills. **Specified, not built:** the app still calls Body "Wellness" and shows sleep under Activity.

1. **Today** — concise daily health summary, recent activity, quick logging and relevant reminders. **Import first:** where the phone has a provider, the first quick action reads it in ("Read Huawei Health" by screen reading; "Import from Health Connect" only where there is no screen reader), and logging by hand sits right behind it; a player with no provider sees the manual actions alone, and nothing needs connecting to use HEAL (10).
2. **Activity** — steps, distance, movement, active time, workouts and activity history.
3. **Body** (was Wellness) — `Water | Sleep | Measures`: hydration, sleep, body measurements and readings; nutrition and period join that row when they are built (5 and 8).
4. **Records** — the private health history: the medication and supplement log with its optional dose log and refill reminders (8.1, as built in 22C), and the consolidated, searchable timeline of personal health records with symptoms and illnesses (section 8 and 11) as further views when they are built.

The menu lists these places and **Settings**, nothing else (owner, 22 December 2026; REP-161). **A goal is shown and edited next to what it measures:** weekly active minutes and days in Activity, the drink total in Body under Water. **Connections and import history are in Settings.** As built (0.389.0), Goals and Connections are still places of their own.

### 2.2 Today dashboard

Today should answer: what information is available, what has been recorded, and what can I quickly record now?

- Show a compact selection of user-enabled metrics and recent records.
- Support quick actions for workout, activity, meal, hydration and measurement logging.
- Show the latest completed sleep record, not an incomplete or misleading current-night total.
- Show medication/appointment reminders only when enabled and permitted by the shared reminder system.
- Show data freshness and source where relevant.
- Let users hide, reorder and select dashboard sections and metrics.
- Do not require any metric to be configured or tracked.
- Do not show missing information as zero. Distinguish unavailable, not recorded, permission denied, stale and genuine zero values.
- Avoid a composite health score or a single pass/fail assessment of the day.

### 2.2A First use, quick add and what Today shows (backlog REP-056; owner's order CARE, HEAL, BASE, LINK)

- **Which metrics show.** Today can show Activity, Water, Sleep, Weight and Medications, each a switch in Settings under "Show on Today". Activity, Water and Sleep start on, Weight starts off (as before), Medications shows only once a medication exists. The choice is a setting inside the sealed Heal document (`HealSettings.todayHidden`, and `showMeasurementsOnToday` for Weight), so it needs no new table and no migration, and an older save opens with the old Today. Turning a line off hides it and its quick action; it never hides or deletes a record. A player who turns every line off sees one key, "Choose what shows".
- **Every shown metric has a state, and none reads as zero.** A recorded value reads as the value. A value older than its period is stale and says so ("68.4 kg, 3 days ago"; a night older than yesterday adds its age). Nothing logged reads "Not logged today" for a daily total (Activity, Water) and "Not logged" for the latest reading (Sleep, Weight), in the softer ink. Medications with none due read "None due today", and "0 of 2 taken" is a genuine zero and is shown as one. Steps, readings, permission-denied and unavailable states belong to the provider views (22A, 22B) and are not Today lines yet. An empty entry box shows an example (a weight of 68.4) or nothing, never a "0".
- **Home shortcut.** Home's Quick actions has **Log health**, which opens HEAL Today, where the keys below are (it used to open Readings, which has no add control; 17 December 2026). A drink from Home's "+250 ml" offers Undo. Today's Quick actions is the Log chooser (activity, drink, weight, sleep, medications, each with a repeat key); there is no separate chooser. Today also has **Log sleep** (opens Activity, Sleep) and **Medications** (opens Records) keys when those lines are shown, so every Today line has an add path (17 December 2026).
- **Quick add.** Today's Quick actions has one key per shown metric (Log activity, Add a drink, Log weight) that opens the place with its quick path ready: water amounts are one tap, an activity saves as a walk of 30 minutes with the keys already set, a weight needs one number.
- **Repeat last.** Once a record exists, the same block shows a quiet key under it ("Again: 250 ml", "Again: Walk 35 min", "Again: 68.4 kg") that logs another like the newest one, now, through the ordinary log call (same checks, same Field Research rules, same paid-id rule; no daily count cap since 0.301.0), and says what it added through the one feedback line. A record is deleted the usual way. A weight is not offered again on a day that already has one. Repeat copies the type, amount, unit and label and never a note, a source or an import mark.
- **First use.** With no activity, drink or measurement yet, one key leads (the drink, in the primary colour) and the others are quiet; the Today lines read "Not logged today". Nothing needs connecting or configuring.

### 2.3 History and trends

History is a consolidated, searchable timeline with filters for activity, workouts, nutrition, sleep, measurements and health records. Individual domains retain their focused histories. Trends use appropriate time ranges and clear units, with textual summaries and accessible data labels. Do not create a large analytics dashboard or imply causation from correlations.

### 2.4 Plain-language insights (backlog REP-064)

An insight is one factual sentence about the player's own logged data, shown beside the trend it describes, with its period and its source: "Weight is 0.4 kg lower than four weeks ago (7 readings)", "Hydration reached your target on 4 of the last 7 days". It states what the data shows and how much data there is; it never says what the player should do, never grades a day, never names a cause and never appears when the data is too thin to say anything. Unknown and missing days are stated, not counted as zero. HEAL gives insights only; a recommendation would need its own decision. Insights are off for a metric the player has hidden (2.2), are computed on the phone and are never sent anywhere (section 14).

*First slice built in 0.316.0 (REP-064): `HealInsights` in heal-core gives one sentence each for hydration, activity, sleep, steps and weight, at the top of Water, Exercise, Sleep, Body and Readings, plus the neutral "No drink logged for 10 days" note of owner answer 1B (a place shows it only after something was logged there once, and after 7 days, 14 for weight); Weight's line waits until the player shows weight on Today; Settings has the "Insights" switch (`HealSettings.showInsights`, default on, no migration). The charts and sleep by day are built in 0.362.0 and redesigned charts first in 0.363.0 (2.4D, not run on a device). **Goal sentence built (0.377.0):** an active goal of the view's kind reads "Active minutes a week: 95 of 150 so far this week" (or "Drinks a day (ml): 1,200 of 2,000 so far today"), after the view's own sentence in the fixed order, so it shows when that one has too little data; silent until something is logged; paused goals say nothing (`HealInsights.goal`). Not built: nutrition. 2.4A to 2.4C remain the rules (REP-064).*

### 2.4A Insight rules

- **Derived, in memory, never saved.** An insight is a derived projection (11.1) computed when its view opens, from rows HEAL has already read. It is stored nowhere: no table, no cache, no migration, no backup or export entry (the records are exported, 14), no log line (14). Deleting or editing a record changes the next sentence and nothing else.
- **Shape.** One sentence: the metric, the fact, the comparison period and **how much data stands behind it** ("Hydration reached your target on 4 of the last 7 days (3 days not logged)"). It names its source as the records' own source kind (11.1): "from your entries", "from Health Connect", or a count split by source when mixed ("7 readings, 5 from Health Connect").
- **Words.** Allowed: numbers, "is", "was", "reached", "lower than", "higher than", "the same as", "not logged". Never: good, bad, better, worse, improved, on track, behind, only, just, should, try, aim, healthy, a streak, a score, "goal missed" or "failed", and never a cause or a reason ("because", "due to", "after"). A direction is a fact and carries no colour: neutral ink, no red or green, no arrow glyph that reads as good or bad (`../FEATURES/DESIGN_SYSTEM.md` 5.1 and 12A).
- **Enough data, or silence.** An insight shows only when its minimum is met (2.4B). Below it, nothing appears: no "not enough data" caption and no placeholder (12A rule 1). The minimums are *(tune)* values.
- **Missing is stated, not zero.** A day with no record is "not logged" and is left out of an average, never counted as zero; a zero the player typed is a day with a record (2.2, 11.1). An average says over how many days it was taken ("the 5 days you logged").
- **Fixed periods only.** Last 7 days, the last 28 days *(tune)*, and this week against last week, counted in the phone's local calendar days, whatever time zone a record was made in.
- **Units.** A measurement kept in the unit entered is converted only through its stored conversion metadata (11.1) and the sentence uses the player's current unit.
- **One line per view.** Each place's view (2.1) shows at most one insight at a time *(tune)*, in the softer ink, beside the trend it describes, chosen by a fixed order in 2.4B, not at random and not by what might please. It is the text alternative of that trend (`../FEATURES/DESIGN_SYSTEM.md` 9) and is read whole by TalkBack. The sentence templates are data lines, not captions; the builder checks them against `CopyBudgetTest` (12A rule 11) and shortens them or lists them there.
- **Where insights never appear.** Not on Today (2.2 avoids a composite or a pass/fail reading of the day), and never in a notification, widget, launcher surface, lock screen, share image, WORLD or any other module (11.2, 14).
- **Off switches.** A metric hidden from Today (2.2A, `HealSettings.todayHidden`) has no insight; Settings has one "Show insights" switch, on by default (a field inside the sealed Heal settings, so no table and no migration, and an older save opens with insights on). Turning either off hides sentences and keeps every record.
- **No game effect.** Insights pay nothing, are not an eligible event (12.2, 12.3) and change no `RewardRules` or `docs/economy.md` number. A goal shown in a sentence follows section 9: a missed target erases nothing, and body weight is never compared with a target.

### 2.4B Catalogue and minimums (first set)

One sentence per row, in the order of its view; the first whose minimum is met is shown. Quantities are *(tune)*.

| Metric | Sentence (examples) | Shown when |
|---|---|---|
| Hydration | "Hydration reached your target on 4 of the last 7 days (3 days not logged)" (a target exists); otherwise "Drinks averaged 1.6 L over the 5 days you logged in the last 7" | At least 4 *(tune)* logged days in the last 7 |
| Activity | "Active time was 140 minutes this week and 95 minutes last week (5 and 3 days logged)" | At least 3 *(tune)* logged days in each week |
| Steps (provider, 22B) | "Steps averaged 6,200 a day over the last 7 days (2 days have no reading)" | At least 4 *(tune)* days with a reading |
| Sleep | "The last 5 finished nights averaged 7 h 10 min (2 nights not recorded)"; duration only, never stages or a score (22) | At least 4 *(tune)* finished nights in the last 7 |
| Weight | "Weight is 0.4 kg lower than four weeks ago (7 readings)" | At least 3 comparable readings (as 22) with one in each half of the 28 days *(tune)* |
| Goal (section 9, as built in 22) | "Weekly active minutes: 95 of 150 so far this week" | An active goal; reads "so far", never "failed" |
| Medications | None in the first set (question 2) | n/a |
| Readings (22B), nutrition (5) | None: a reading has no reference range here and HEAL does not infer health status (5.3, 20); nutrition waits for REP-060, then totals only, with a day that has an unknown part reading incomplete (5.2A) | n/a |

### 2.4C The owner's five asks (interview, 15 November 2026)

The owner wants a dashboard, trends, a place to record, goals and insights, working together. Where each stands in the spec, and what is open:

| Ask | Spec | State |
|---|---|---|
| A place to record | Section 3 to 8; quick add and repeat-last (2.2A) | Manual slice built (22); workouts, meals and the rest of section 8 not built |
| Dashboard | Today (2.2, 2.2A) | Built; reordering Today not built (22) |
| Trends | History and trends (2.3) | Only the weight sentence from three entries exists (22); a consolidated History and any trend view are not built, which leaves insights nothing to sit beside outside Weight (question 3) |
| Goals | Section 9 | Weekly active minutes, weekly active days and a daily drink total built; workout frequency, walking, strength and nutrition targets wait for their records |
| Insights | 2.4 to 2.4B | First slice built in 0.316.0 (text lines, switch); trend charts built in 0.362.0, redesigned charts first in 0.363.0 (2.4D); goal sentence built 0.377.0 |

The gap that matters is trends: until a metric has a trend view, its insight is the one line at the top of that metric's view, and the build of REP-064 must not wait for a chart.

**Owner's answers (3 December 2026): 1 B, 2 A, 3 C.** Insights are facts plus a neutral prompt about the data itself ("No weight logged for 14 days"), never what to do about health; no medication insight; a trend shows as text (weekly totals) and as a small pixel-drawn chart (first on the metric since 8 December 2026, the list behind a pull-down; see 2.4D), the insight being the chart's text alternative with a table behind it. Insights pay nothing and never appear on Today, in notifications or on widgets. Nothing is built yet. The questions below keep their wording for the record; the answers above win.

**Questions for the owner (REP-064), answered above.**

1. **Insights say what the data shows; should HEAL also recommend?** The owner asked for "recommendations or insights"; a recommendation about health is advice, so it needs its own safety decision (section 20 rules out coaching and clinical support).
   A. **Facts only, no recommendation (default; the default already applied in 2.4).** B. Facts plus a neutral prompt about the data itself ("No weight logged for 14 days"), still never saying what to do about health. C. General suggestions ("try a short walk"); this needs a written safety and wording rule first.
   *Recommendation: A, then B only if the owner finds the facts alone too quiet.*
2. **Should the first set include medications?** A sentence such as "Taken on 12 of 14 scheduled days" is a fact, yet it reads as a grade of the player's care and medication adherence is excluded from rewards (12.3, 20).
   A. **No medication insight (default).** B. Counts of logged doses against scheduled doses, stated plainly, with unlogged days named "not logged" and never "missed".
   *Recommendation: A for now; the log's own history already shows each dose.*
3. **How should a trend look?** Section 2.3 forbids a large analytics dashboard and requires text summaries; insights need a trend to sit beside.
   A. **Text only: a short list of weekly totals per metric with the insight above it (default).** B. A small pixel-drawn chart per metric, with the insight as its text alternative and a table behind it. C. Both, the chart behind a pull-down.
   *Recommendation: B for hydration, activity and weight, after A ships; charts add the most code and the most layout risk.*

### 2.4D Trend charts and sleep by day

Built in 0.362.0 and redesigned in 0.363.0 (REP-064, owner answer 3C of 3 December 2026; owner asks of 8 December 2026: "improve HEAL metrics. make into charts", "for sleep, i want day by day charts (so i can see what part of the day i am asleep)", then "charts default, list secondary. please make ui ux look actually good", which supersedes the "behind a pull-down" wording of answer 3C: the chart is the first thing on each metric and the list of entries is the pull-down). Not run on a device; checked in rendered screenshots (light, dark, 1.3x text), `heal-charts-*.png` from `ScreenshotTest.healCharts`. Section 16 asks for restrained line charts and compact bars, which this is.

- **Charts first.** Water, Exercise, Sleep, Body and each Readings list open on a dialogue box with the metric's title, a headline number (the newest logged day, or the day the player taps; "Today", "Yesterday" or the weekday, and the date), the chart, one fact under it (`Trend.caption`: "Averaged 1.3 L over the 6 days logged", "10 readings, from 68.0 kg to 68.6 kg", "Lowest 52 bpm, highest 122 bpm", or "Nothing logged in these 7 days") and a 7 days / 28 days switch. 7 days by default, Weight 28 (`TrendView.defaultDays`). Whether a chart exists is decided on the 28 days (3 logged days, `MIN_DAYS`, *(tune)*), so the 7-day switch never removes it; with fewer, nothing and no placeholder.
- **Metrics.** Water (litres, columns), Exercise (active minutes, columns), Sleep (hours, columns), Body (weight in the player's unit, a line), and on each Readings list: Steps (columns), Heart rate, Blood oxygen and Skin temperature (a bar from the day's lowest to highest), Stress (a line).
- **The chart.** Gridlines top, middle and bottom, a round top value (`Trend.axisHigh`); columns from zero for totals, a bar from lowest to highest for a range, a line for readings; weekday initials under a week, first date, middle date and "Today" under 28 days. The tapped day gets a soft band and the headline follows it. A day with nothing logged is a small tick, never a zero column. A line joins successive readings: solid for neighbouring days, dashed and softer across a gap, so a gap in the logging stays visible and nothing is invented for it (weight is not weighed daily). Neutral ink and the HEAL accent: no red or green, no target line, no arrow. Drawn in code as UI chrome (ASSETS_AND_AUDIO 5.5), nothing animated.
- **Text alternative.** `Trend.summary`; the entries are the table.
- **Lists are secondary.** Exercise, Sleep and Body keep their entries behind a "History" pull-down (Exercise opens it when a link opens an exact activity); a Readings list keeps them behind "All days"; Water's "Earlier this week" is behind a pull-down. Adding stays below the chart.
- **Readings landing.** Each reading tile shows its title and latest value with a 14-day thumbnail chart across the tile (same marks, no grid or labels); Sleep length and score has none.
- **Sleep by day.** The Sleep view's first card (`SleepChart`): a strip per calendar day, midnight to midnight, labels 0, 6, 12, 18, 24, row labels such as "Wed 9"; the headline is the picked day's total and clock times (the newest day with sleep by default); the 7/28 switch is shared with the "Hours asleep" card below it. Overlapping or touching spans on a day are joined, and the hours chart counts overlapping nights once (`unionMinutes`). A night crossing midnight is split across the two days (`HealTrends.sleepDays`); a day with no sleep is an empty strip; each strip reads its clock times aloud ("asleep 23:30 to 24:00").
- **Switches.** The charts follow the Insights switch and a metric hidden from Today (`HealInsights.hidden`).
- **Nothing else changes.** Derived in memory; nothing stored, no migration, no payout change.

### 2.4E The Wellness dashboard (owner, 8 December 2026; backlog REP-064)

Owner brief "HEAL: Health Data Visualization and Charts" (Huawei Health-style metric cards, expandable detail views, weekly and monthly comparisons, in the PMD pixel look). Owner answers: build everything daily data allows now (1A); the Period view is history only (2A); the Overview is a new first tab (3A). Derived in memory; no schema, no migration, no payout change. Every rule of 2.4A and 2.4D still holds (facts only, no good or bad, no zero for a missing day, no interpolation).

- **Overview tab.** Wellness reads `Overview | Water | Body | Readings`, opening on Overview. One compact card per metric, two to a row: Water, Weight, Steps, Heart rate, Blood oxygen, Skin temperature, Stress, Sleep, Exercise and Period (the readings and Period only once they have data). A card shows the title, the newest value (`valueLabel`, so a range reads "52-131 bpm"), the day it belongs to, and a 28-day miniature (`MiniTrend`). Tapping opens the metric's own page (Water, Body, a Readings list, Sleep, Exercise, the Period history). Below three logged days a card says "Not enough yet" and still opens. Nothing moves out of Water, Body or Readings. Heal's Today quick rows open Water (tab 1) and Body (tab 2).
- **Sync line.** A box above the cards: "Huawei Health last read <date time>" (`huaweiLastReadMillis`) with a key that opens Connections; Health Connect's last read is added when both have read. **Screen reading is the main route in and Health Connect the fallback** (owner, 8 December 2026: "deprio health connect. screen reading prio"): on Connections the Huawei box comes first and Health Connect is folded away until it is on; the Today quick action reads Huawei first.
- **Ranges.** 7, 28 and 90 days (`HealTrends.LONG`). The last range the player picked carries to the next chart (`AppModel.healChartRange`); the chart still exists when its own window is empty. Sleep by day stays 7 and 28 (a strip per day).
- **The period before.** Under the caption, `Trend.comparison`: "The 7 days before averaged 1.0 L over 3 days logged; now 1.0 L more" (a total or a line), or "The 28 days before: lowest 55 bpm, highest 120 bpm" (a range). It needs three logged days in the period before; otherwise nothing is shown. Two facts and a difference: no arrow, no colour, no verdict.
- **Several entries a day.** A drinks or exercise column is drawn as one block per drink or session, a pixel apart; tapping the day adds "3 drinks" or "2 sessions" to its caption. Sleep is not split (nights can overlap).
- **Weight.** A thin ink line, the average of the weigh-ins in the 7 days up to each day (`Trend.moving`; needs two weigh-ins), with the line "Thin line: the average of your weigh-ins over 7 days".
- **Skin temperature.** A dotted line at the window's own average (`Trend.baseline`) and, for the picked day, "0.3C above your average for these 28 days". It is the window's own average, never Huawei's baseline and never a medical one; the chart says "This is skin temperature, not core temperature". No word calls a deviation high, low, fever or normal.
- **Where it came from.** Under each chart one line from `TrendSources`: "From your entries", "From Huawei Health, read from its screens", or "3 from your entries, 9 imported (9 from Huawei Health)", plus ", last read <date time>" when any came from Huawei. The entries behind it keep their dates and values untouched (the History and All days pull-downs).
- **Period.** Wellness, Readings, Period opens the cycle chart (`CycleChart`: one column per finished cycle, from zero, newest picked; "4 finished cycles: 28 to 31 days, averaging 29"; the running cycle has no length and is said so) above "All starts" (the list of 8.3, open on its own when there is no chart). History only: **no estimated next start, no fertile window** (owner answer 2A). A chart needs two finished cycles.
- **Not built, and why.** Hourly steps, a sleep-stage timeline and score, a heart rate over the day, the stress distribution, and Huawei's own skin-temperature baseline: the reader takes the daily lists from Huawei Health's pages and none of them carries these (a new sealed record type, a migration and a reader probe would; owner answer 1A defers them). Stress bands (relaxed, normal, medium, high) are Huawei's judgement and are not shown. Stacked colours by activity type, goal lines and animated transitions are left out (no decorative colour; Reduce motion).

## 3. Activity tracking

Support activity and movement records including:

- Steps and distance.
- Active minutes and activity duration.
- Walking, running, cycling, swimming and other supported activity types.
- Calories burned only when supplied by a source; label estimates and provider-derived values clearly.
- Activity start/end, duration, optional route/distance, source and notes where available.

Sources may include manual entry, supported health-platform imports, supported wearable integrations and justified Android device capabilities. Manual logging must work independently of all integrations.

A manual activity entry should be quick: activity type, date/time and duration are sufficient; distance and notes are optional. Do not require users to enter every available metric.

Imported activity records must retain source identifiers, timestamps, units and provenance. Reconcile imported and manually entered sessions to avoid duplicates. Passive daily totals and continuously changing measurements are not workout sessions and must not be fabricated into session records.

## 4. Fitness and workout tracking

Fitness is a usable workout logger, not merely a list of completed exercises.

### 4.1 Workout types

Support strength training, cardio, walking/running, mobility/flexibility and other user-defined or provider-supported workout types. Do not assume every workout type has sets and repetitions.

### 4.2 Exercise library

- Searchable built-in exercise definitions with names, aliases, movement category and optional equipment/body-area metadata.
- User-created exercises.
- Clear distinction between an exercise definition and an exercise performed in a session.
- Avoid medical claims or prescriptive exercise guidance in exercise descriptions.

### 4.3 Workout sessions

A session may include:

- Start/end time and duration.
- Workout type and optional template reference.
- Ordered exercises.
- Sets, repetitions, load and unit, distance, duration or other type-appropriate measurements.
- Optional rest intervals and timer.
- Optional notes and perceived effort, if user-entered.
- Source/provenance for imported sessions.

Users can start a free-form session without first creating a program or template. Support pause/resume, interruption recovery, completion, editing and deletion. An interrupted session must not disappear after process death; recovery must make its state clear and avoid silently recording an incomplete session as completed.

### 4.3A As built: a finished workout, with exercises and templates (17 December 2026; decided by the review the owner asked for)

The smallest useful slice of 4.3 and 4.4, on the current data and with no migration. **A workout is an activity with exercises** (`ActivityRecord.exercises`, up to 20 `ExerciseLine`s: a name the player typed, sets, reps, load in kg or lb, minutes, distance; every part optional), logged after it is done; there is no live session, so 4.3's interruption recovery does not apply. There is **no built-in exercise library** (4.2): a name suggests names the player used before, and nothing describes how to exercise. The activity form's "Additional details" has the exercises; an opened activity shows them and can be edited. **Save as template** (`WorkoutTemplate`, up to 30, a unique name) keeps the type, length and exercises in `HealData.workoutTemplates` (sealed state, in export and erase under Activity); the form's **From a template** fills type, length and exercises. Repeat-last copies the exercises. **Rewards:** a workout is one activity and pays exactly what an activity pays (`activity_logged`, only when created now); adding exercises later pays nothing; a template pays nothing and never calls the "record kept" reward. No personal records or progress views yet (4.4 allows them only where comparable). Hydration reminders were already built (22).

### 4.4 Templates and history

Workout templates are reusable HEAL records with editable exercise order and default set/rep/load guidance. Templates do not schedule themselves. PLAN may hold a linked commitment to perform one. Workout history supports filtering and simple progress views, including personal records only where the comparison is meaningful and based on comparable exercise/unit data.

Do not build a complex coaching plan, competitive leaderboard, mandatory progression scheme or advanced strength analytics before the basic logger is reliable.

## 5. Nutrition and hydration

Nutrition supports practical food and fluid logging with clear data provenance. It must not create guilt, pressure or a mandatory calorie-restriction loop.

### 5.1 Meal logging

- Meal groupings: breakfast, lunch, dinner and snacks, with editable labels.
- Food entries with portion amount and unit.
- Custom food creation and saved/frequently used foods.
- Meal history, optional notes and editing/deletion.
- Fast repeat of a previously logged food or meal.

### 5.2 Nutrient data

Support calories, protein, carbohydrates, fat, fiber, sugar, sodium and other nutrients when a source provides them. Every value must retain its source and whether it is verified database information, provider information, an estimate or user-entered. Missing nutrients are unknown, not zero. Portion scaling must preserve the underlying per-serving basis and unit conversion rules.

Food lookup may use an offline saved-food list first. Online database search and barcode lookup are later optional enhancements; neither may be required for core logging. Food database integration must be evaluated for licensing, availability, regional coverage, attribution and long-term maintenance before adoption.

### 5.2A Fast and accurate nutrition entry (backlog REP-060)

The owner logs hydration, nutrition and weight only when they remember, wants nutrition **comprehensive** and entry both **easy and accurate**. Huawei Health's nutrition entry is "limited" in the owner's words (what is limited is not known yet: **open question**, ask on the phone). Nutrition priority follows the medication log (Tier 2 item 15).

Easy means few taps for the ordinary case; accurate means a value the player can trust and trace. Both are required, and where they pull apart the source label settles it (5.2).

- **Fewest taps.** The first screen of a new entry shows **recent and frequent foods and meals** (5.1), each logged in one tap at its last portion, then a search box, then "Add a food". A portion is a stepper with the unit's usual steps and a typed override; the meal group is pre-chosen from the time of day and changed in one tap. Repeating a previous meal is one action.
- **Accurate by default.** Every nutrient shows its source chip (verified database, provider, estimate, typed by you). A food from a database keeps the per-serving basis it came with; scaling never rounds the stored basis. Unknown nutrients read "unknown", never zero, and a meal with an unknown part says its total is incomplete.
- **Comprehensive.** Calories, protein, carbohydrate, fat, fibre, sugar and sodium first (5.2); further nutrients where a source supplies them; custom foods, saved meals and a recipe made of saved foods. Hydration shares the same quick surface (5.4).
- **Food data source: an owner decision (D12 in the backlog), not made here.** Offline saved foods always work (5.2). Accurate lookup for packaged and local foods needs a data source, which this spec does not name: licensing, regional coverage (the owner's region), attribution, upkeep and what leaves the phone must be checked first. A **barcode lookup sends only the barcode**; a **text search sends what the player is eating** and so needs the explicit, documented, user-authorised purpose rule of the privacy architecture (rule 3 of the privacy architecture's principles, `../ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md`), off until chosen. Neither may be required for core logging.
- **D12 research (17 December 2026, owner: "find data sources"; nothing built).** Three candidates, checked from their public pages; sizes marked "check" were not stated there.
  - **USDA FoodData Central (Foundation Foods + SR Legacy).** Public domain, CC0 1.0, so it can be bundled in the app with no attribution duty (a credit line is still polite). Downloads as CSV/JSON; SR Legacy is 7,793 generic foods with up to 150 nutrients, final release April 2018; Foundation Foods is smaller and still updated. Generic US foods and raw ingredients, not Philippine dishes or local packaged goods. A bundled subset (name, energy, protein, carbohydrate, fat, fibre, sugar, sodium per 100 g, plus common household portions) would be a few MB (size: check once trimmed). Works fully offline; no network, no privacy question.
  - **Open Food Facts.** Open database (ODbL) with share-alike and a required credit, "(c) Open Food Facts contributors"; product images are CC BY-SA. Strong for packaged goods and barcodes; the Philippines has a country site but its product count and file size were not stated (check before relying on it). Quality is crowdsourced, so a value can be missing or wrong. A barcode lookup sends only the barcode (the online rule above); a bundled country extract avoids that but must carry the licence notice and a refresh plan.
  - **PhilFCT (DOST-FNRI Philippine Food Composition Tables).** About 1,500 commonly eaten foods, the best fit for local dishes. **No reuse licence was found**: it cannot be bundled until FNRI confirms terms in writing (philfct@fnri.dost.gov.ph). Not usable as a data source today.
  - **Recommendation (a).** Ship offline first: the player's own saved foods (already the 5.2 rule) plus an optional bundled USDA subset as read-only "starter foods", CC0, no network. (b) Add Open Food Facts barcode lookup later as an off-by-default, one-tap, barcode-only request with the credit shown. (c) Ask FNRI for written permission; if granted, add a Philippine foods pack. A value from any source keeps its provenance label and an unknown part still reads incomplete (5.2A). The sealed `heal_meal` table and its migration need owner sign-off before any of this is built (REP-147).
- **Layout.** A dialogue box per group (Recent, Search, Today's meals), pixel-drawn controls only, the source chip and the "unknown" state shown on the entry itself and not in a caption, and one next action on the empty state (design rules: `../FEATURES/DESIGN_SYSTEM.md` 5.1 and 12A). Look at a real screenshot in both palettes at 1.3x text with the longest food name before calling it done.
- **No pressure.** The section 5 rules stand: no calorie-restriction default, no grades or red and green, no streak for logging, no mandatory prompts (reminders off by default, section 13).

### 5.3 Nutrition goals

Users may configure selected nutrient targets or ranges. Targets are optional and must not default to aggressive calorie restriction. Avoid moralized labels, food grades, red/green judgment, punitive streaks or recommendations that imply medical treatment. HEAL may summarize logged information but must not diagnose deficiencies, prescribe diets or infer health status from incomplete food logs.

### 5.4 Hydration

Support quick-add quantities, custom drinks/volumes, a user-defined optional target and historical totals. Do not assume all drinks have identical hydration properties or infer medical hydration needs. Hydration reminders are off by default and use the shared reminder feature when enabled.

## 6. Sleep and recovery

Support sleep start/end and duration, sleep stages and interruptions when the source provides them, plus supported recovery measurements such as resting heart rate, HRV and stress readings. Other measurements, including SpO2, may be stored only when a supported source provides them and the metric is clearly identified.

- Preserve source, timestamp, unit, sampling context and import freshness.
- Distinguish measured, provider-calculated and estimated values.
- Do not infer sleep stages or recovery scores from missing data.
- Present trends without diagnosing sleep disorders or making clinical conclusions.
- Do not shame users for short/long sleep or missed sleep logs.
- A single reading must not be treated as a definitive health assessment.

## 7. Body measurements

Support optional manual or imported records for weight, body-fat percentage, muscle mass and user-defined measurements such as waist or hip circumference. Add other measurements only when their meaning, units and source can be represented accurately.

Each record retains date/time, value, unit, source, method and any relevant estimate/measurement label. Manual corrections must not silently alter the original imported provider record. Display historical trends only when enough comparable observations exist. Users can hide individual metrics, delete records and choose whether measurements appear on Today. No body measurement is required for HEAL setup or Field Research progression.

## 8. Personal health records

HEAL provides a limited private reference area, not a clinical record system.

### 8.1 Medication records

Allow user-entered medication name, strength, user-provided instructions, schedule, start/end dates, active/paused/discontinued status and private notes. Do not calculate, recommend, alter or validate doses. Do not infer a medication schedule from a label or external source. Users remain responsible for entering and confirming instructions with their clinician/pharmacist.

The schedule is the player's own list of times of day (at most six), run daily between the start and end dates; a record with no times is "as needed" and schedules nothing. A record can also carry an optional count of doses left and the point at which the player wants a refill reminder; logging a taken dose takes one off the count, and a refill sets it to the count the player types. The app never suggests a count, a schedule or a dose.

Medication adherence logging is optional and private: one entry per scheduled time and day, "taken" or "skipped", with its own history and undo. It must never be a reward-bearing action and is not a target, a streak or a score. A reminder can notify the user of their own entered schedule, or when their own count is at or under their own refill point, but must not imply that PokéLife has clinically verified it; notifications name no medication on the lock screen. A paused or stopped record, or one outside its dates, never reminds.

### 8.2 Symptoms, appointments and notes

- Symptoms: user-authored description, date/time, optional severity and notes.
- Appointments: provider/name, date/time, location and private notes.
- Health notes: user-authored observations and reference information.

These records are private, searchable and editable. They do not enter CARE automatically; a user may explicitly create a separate CARE reflection if desired. They do not enter WORLD or progression.

### 8.3 Period starts (owner, 30 November 2026: "cycle calendar as well"; built in 0.295.0)

- **One date per cycle, nothing more.** A period start is the first day of a cycle (`PeriodRecord`: day, and the cycle's length in days once the next cycle has begun, 15 to 90). It has no flow, no symptoms, no ovulation or fertile-window day, no prediction and no judgement of a length ("regular", "late"). Anything beyond the start day waits for its own spec and the owner.
- **Where it comes from.** Today only the Huawei Health reader (`INTEGRATIONS_AND_PRIVACY.md` 5.2.2): the Cycle Calendar's **Period records** page lists "Current cycle: 8 days, Started on 11/23" and per finished cycle "Cycle: 31 days, 10/23-11/22"; each becomes a start with the id `period:<day>`. The period's own days are drawn as dots, not words, so they are not read. A later read adds the length to a start that had none; a stored length is never replaced by a different one.
- **Private, sealed, never paid.** The rows are sealed like every Heal row (`heal_period`, schema 17, migration `16.sqm`), are in the backup bundle, and erase by kind as "Period starts". A period start never pays: no reward, no import mark, whatever it says (`HealRules.importCounts`). It does not enter Today, the insights of 2.4, CARE, WORLD or progression. Removing a source removes its starts.
- **Shown** in Connections' preview ("Period starts: 4") and, once the Heal screen lists them, as a plain list of dates with a length, newest first, with delete per row.
- **Where the list is.** Wellness, Readings, "Period" (a tile and an Overview card): it stays hidden until a start exists; it opens the cycle chart (2.4E) above the list. The phone has not captured one yet (the Period records page was not reached or parsed), so capture it with Browse (`INTEGRATIONS_AND_PRIVACY.md` 5.2.2 3i: "Browse to Period records" from its row).

## 9. Goals and progress

HEAL owns health-specific goals such as weekly activity, workout frequency, strength practice, walking, nutrition targets and hydration targets. Goals support optional target, unit, period, start date, status, progress history and pause/archive/completion.

- Goals are optional and user-configurable.
- A missed target does not erase progress, reduce rewards or create a penalty.
- Do not make body weight, calorie burn or a single biomarker the definition of success.
- Do not turn a target into a medical recommendation.
- Goal progress is calculated from the appropriate HEAL-owned records and must show missing/incomplete data honestly.
- A goal can be paused or removed without deleting its underlying records.

## 10. Integrations and data import

Integration must be capability-based and evidence-led. Do not advertise a metric or provider as supported until the actual permission flow, data availability, history depth and failure behavior have been verified on the target device/firmware.

### 10.1 Huawei Watch Fit 4 Pro investigation

The primary feasibility target is the Huawei Watch Fit 4 Pro paired with the user's supported phone/firmware. Investigate, in this order:

1. Official Huawei Health interfaces, SDKs, APIs and developer access available to this product and region.
2. Whether Huawei Health on the actual phone/firmware exposes the required metrics to Android Health Connect.
3. Legitimate Huawei Health export formats and whether they contain historical records, timestamps, units and stable identifiers.
4. Maintained free/open-source bridges that operate through supported or user-authorized mechanisms and do not require unsafe workarounds.
5. Direct Bluetooth/local access only where documented and legitimate; it is not a dependency for HEAL.

Test metric coverage individually: steps/distance, workout sessions, heart rate, resting heart rate, HRV, sleep and stages, stress, calories, SpO2 and any other accessible metrics. For each metric record API/route, permission, history depth, source timestamp behavior, sync delay, units, region/firmware constraints, cost and maintenance risk. Do not assume that the watch exposes every metric or that a similarly named Huawei watch has equivalent access.

Constraints: prioritize free options; no recurring paid sync service as a prerequisite; no rooting; no forced account/region changes; no credential scraping; no fragile accessibility automation (except reading Huawei Health's own screens and notification on the phone, `INTEGRATIONS_AND_PRIVACY.md` 5.2.2); no security circumvention; no unsupported promise of direct watch access. If a route is unreliable or unsupported, mark it blocked and preserve manual/import alternatives.

### 10.2 Health Connect and other providers

**Priority (owner, 8 December 2026): screen reading of Huawei Health is the main route in; Health Connect is a fallback.** On Connections the Huawei box comes first and the Health Connect box is folded away (open only once it is on, or when there is no screen reader), and the Today quick action reads Huawei first. Health Connect is an optional adapter, not HEAL's data model or an assumption of Huawei compatibility. Request only the permissions required for selected metrics and explain their purpose. Handle denied, revoked, partial and unavailable permissions. Support other providers only through documented interfaces and explicit user consent.

### 10.3 Import workflow

- Explain source, metric categories, history range and permissions before import.
- Preview available categories/range when the provider permits it.
- Import into local HEAL storage with provenance and source identifiers.
- Show import date, last successful sync, failures and data freshness.
- Support partial imports and retry without duplicating records.
- Never silently replace manual records with imported values.
- Let users disconnect a provider and delete imported data from that provider without deleting manual records or other sources.
- Imported historical records never generate retroactive Pokémon rewards.

### 10.4 Deduplication and reconciliation

Use matching priority: (1) provider record ID; (2) stable provider-specific identifier; (3) deterministic fingerprint using source, metric/type, timestamp, unit and value. Use appropriate tolerance for provider timestamp precision and unit normalization. If a match is uncertain, preserve both records and flag a possible duplicate rather than deleting one. Re-importing the same source data must be idempotent. Keep original provider values recoverable when users correct a local representation.

### 10.5 Manual fallback

HEAL must remain complete enough for core use without any provider. Support manual activity/workout, nutrition, hydration, sleep, body measurement and personal health record entry. Existing imported records remain readable when disconnected. No cloud service or provider account is mandatory.

## 11. Data ownership and conceptual model

HEAL owns its domain schema and repositories. External providers remain authoritative for their original records; HEAL stores local snapshots permitted by the provider and platform terms.

Suggested conceptual entities (adapt to the approved data architecture; these names are not a requirement to create separate Gradle modules):

| Entity | Responsibility |
|---|---|
| `HealthRecordMetadata` | Stable record ID, category, source, timestamps and common provenance |
| `MetricSample` | Timestamped measurement, unit, context and value representation |
| `ActivityRecord` | Activity type, duration, distance and source |
| `WorkoutSession` | Completed/in-progress workout and session metadata |
| `WorkoutExercise` | Exercise performed within a session |
| `WorkoutSet` | Reps, load, duration or type-appropriate set values |
| `WorkoutTemplate` | Reusable workout definition |
| `FoodItem` | Food identity, serving basis and nutrient data provenance |
| `MealEntry` | Food/portion consumed, meal grouping and timestamp |
| `HydrationEntry` | Drink/volume and timestamp |
| `SleepRecord` | Sleep interval and source-provided stages/attributes |
| `BodyMeasurement` | Measurement value, unit, method and source |
| `MedicationRecord` | User-entered medication reference and schedule |
| `SymptomRecord` | User-authored symptom observation |
| `AppointmentRecord` | Appointment details and private notes |
| `HealthNote` | User-authored health reference note |
| `HealthGoal` | Optional health target and progress state |
| `ImportSource` | Provider identity, permissions and sync configuration |
| `ImportBatch` | Import range, status, timestamps and reconciliation results |
| `HealResearchState` | HEAL-specific research progression, not a currency |
| `HealRewardEvent` | Minimal idempotent eligibility event and payment reference |

Common record metadata should include stable ID, created/updated timestamps, event/measurement timestamp, source kind, source/provider record ID where available, import time, unit, provenance/estimate flag and deletion/correction state as appropriate. Keep raw provider payloads only when necessary, lawful, documented and protected; do not retain redundant raw payloads by default.

### 11.1 Source and value semantics

Distinguish at least:
- **Manual:** entered by the user.
- **Imported:** supplied by a named provider/source.
- **Derived:** calculated from other stored records, with derivation/version recorded.
- **Estimated:** approximate value supplied or inferred by a documented source method.

Never convert missing to zero. Preserve source units/values and store normalized values only with explicit conversion metadata. Derived daily totals and charts are projections, not replacements for original records.

### 11.2 Cross-module contracts

- **PLAN:** may create a task/commitment linked to a workout template or health goal only after explicit user action. A PLAN task completion does not create a workout. A workout completion does not complete an unrelated PLAN task. The link is a reference, not a duplicate record.
- **CARE:** owns emotional reflection, mood and self-care routines. HEAL may link to a CARE record only through explicit user action; it does not read or import CARE content.
- **MINT:** owns financial transactions. No automatic health-data or medication purchase linkage. Any future expense association must be user-initiated and must not expose health details to MINT.
- **GEAR:** may expose shared generic unit-conversion utilities; HEAL owns health-specific units, labels and presentation.
- **WORLD/shared economy:** receives only the minimal approved Field Research eligibility event. WORLD does not query HEAL repositories, records, measurements or goals.

## 12. Pokémon progression — Field Research

> **Pokémon methods (owner, 22 December 2026; REP-156; specified, not built).** Each feature gets its own way to Pokémon (`FEATURES/POKEMON_ECOSYSTEM.md` 10.1): steps walk a Safari Zone, workouts use the Poké Radar, sleep follows Pokémon Sleep, water casts a fishing rod, and records get an egg at the Pokémon Center. They replace the Field Egg meter. Until HEAL's methods are built, the mechanics described below are what runs.

Field Research is HEAL's approved Pokémon acquisition identity. The HEAL region is available from day one, with entry-level research immediately accessible and deeper discoveries tied to relevant progression. It frames eligible participation as exploration and discovery without making body measurements, medical status or health performance a competition.

### 12.1 Core loop

1. A qualifying user action is completed or confirmed in HEAL.
2. HEAL evaluates it under a versioned, module-owned eligibility rule.
3. HEAL records one idempotent, minimal progression event.
4. Accumulated Field Research progress unlocks a discovery/encounter opportunity.
5. Recruitment resolves through the shared Pokémon acquisition and collection services.

Field Research progress is HEAL-owned progression state, not a second currency. HEAL creates no separate Pokémon collection, Bag, egg system or Poké balance.

### 12.2 Eligible participation

Qualifying sources may include a user-completed workout session, a user-logged eligible activity session and a newly imported supported workout session when it is confidently identified as a new event. The same real-world session must be rewarded at most once, regardless of whether it is entered manually and later imported. New imported data may qualify only prospectively under the current eligibility policy; historical backfill never grants rewards.

Nutrition and hydration logging may contribute only a small, capped participation event if the user has opted into HEAL progression. The event must not contain food identity, portion, calories, nutrient values, drink type or volume. No reward is tied to consuming less/more, a nutrient target, a calorie target or a food quality judgment. Do not reward every individual meal/water entry; use a bounded daily participation rule to avoid encouraging compulsive logging.

### 12.3 Explicitly ineligible information

**Changed 12 December 2026 (owner, review question 4A):** a record typed here (sleep, a measurement, a dose, a goal) that earns nothing else now pays the flat record-kept reward once (`FEATURES/POKEMON_ECOSYSTEM.md` 13.2A). The value itself is still never read: the list below stays true for what a reward may depend on.

Never generate progression from:
- Weight, body-fat percentage, body measurements or changes in them.
- Calories burned, heart rate, resting heart rate, HRV, stress, SpO2, skin temperature or other biomarker values. (Steps are the one count that pays, by the amount of steps, because they are movement and not a reading of the body: section 22B. A step count is never a target, and a low day is never shown as a miss.)
- Sleep duration, sleep stages, sleep quality or recovery scores.
- Symptoms, diagnoses, medication records, adherence, appointments or health notes.
- Mood, journal, Diary Card or other CARE content.
- Passive sensor samples or repeated imports by themselves.
- Meeting a weight-loss, calorie-restriction or other potentially harmful body target.

The system recognizes participation, not the user's body, medical condition or health outcome.

### 12.4 Privacy boundary and event contract

The reward service receives only the minimum event fields needed to prevent duplicate payment and apply the HEAL policy, such as an opaque event ID, module ID, broad eligible activity category, occurrence time and eligibility-policy version. Do not send measurements, source record payloads, exercise details, food information, goal values, notes, medication information or provider identifiers to WORLD. Where possible, reward evaluation occurs inside the HEAL/reward boundary and WORLD receives only a generic reward result suitable for presentation.

Reward events are idempotent. Edits, deletions, imports and migrations must not replay paid events. A user can disable Field Research rewards without disabling health tracking. No missed-day penalty, decay, streak loss, expiring reward or mandatory daily quota.

### 12.5 Acquisition and balance

Use the shared Pokémon collection, Pokédex, Bag, reward ledger, Poké currency and existing Rare Candy/Super Candy systems. Field Research should provide frequent positive discoveries and a sustainable acquisition rate comparable to other module regions. Encounter thresholds, rarity weights, reward quantities and caps are calibrated in the shared Pokémon/economy specification and simulations, not hard-coded independently in HEAL. All content is permanent; no paid Pokémon, trading requirement, seasonal exclusive or excessive grind.

## 13. Reminders and notifications

Shared scheduling, quiet hours, focus deferral, notification delivery, permissions, recovery and action routing are specified in `../ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md#9-shared-reminder-and-notification-architecture`. HEAL owns its source records, reminder preferences and HEAL-specific action semantics only.

Potential HEAL reminder sources:

| Source | Default | Behavior |
|---|---|---|
| Medication schedule | Off until explicitly configured | User-entered schedule reminder; never verifies or changes dosage |
| Medication refill | Off until explicitly configured | One reminder a day once the player's own count reaches their own refill point; no count or dose is suggested |
| Appointment | Off until explicitly enabled | Reminder for a user-entered appointment |
| Hydration | Off | Optional, low-frequency prompt; user-defined target only |
| Workout commitment | Managed by PLAN when scheduled there | HEAL may link to the PLAN commitment; no duplicate reminder |
| Nutrition logging | Off | No default meal logging prompts |
| Measurement logging | Off | No default weighing/body-measurement prompts |
| Health-goal check-in | Off | Optional and user-configured |

All HEAL reminders are opt-in. No compulsory prompts, repeated nagging, shame-oriented language or reward loss for dismissal. Shared reminder storage must contain only opaque references and minimum scheduling metadata; sensitive medication/appointment details are resolved as late as practical and lock-screen content remains privacy-conscious. Medication reminders use only user-entered instructions and are not medical advice.

## 14. Privacy, security and data lifecycle

Health data is highly sensitive. HEAL uses a local-first, privacy-preserving model consistent with PokéLife's product-wide no-mandatory-account/no-cloud-sync direction.

- Store HEAL records locally in the approved data layer.
- No mandatory account, cloud profile, PokéLife cloud sync, advertising, profiling or telemetry containing health data.
- Do not transmit health records to third parties except the explicitly connected provider operation the user authorized; explain what is shared and why.
- Use the shared encryption and backup architecture for sensitive local data and exports.
- Restrict permissions to the minimum selected data categories and provide clear disconnect/revoke behavior.
- Do not log raw provider payloads, medication details, symptom notes, meal content or measurements.
- Do not expose health measurements, nutrition, sleep, body records, symptoms, medication, appointments or health notes to WORLD, launcher surfaces or unrelated modules.
- Do not expose sensitive detail in lock-screen notifications by default.

Provide export of all HEAL data and selected categories in documented, usable formats. Provide deletion of individual records, selected imported-source data, provider connection metadata and all HEAL data. Deleting HEAL data must not delete unrelated Pokémon, Poké currency, Bag contents, PLAN tasks, CARE entries or other modules' records. Disconnecting a provider does not delete imported history unless the user separately chooses to delete it.

No cloud sync or third-party transmission of HEAL content is introduced by this module specification. Any future change requires an explicit product-level privacy decision.

## 15. Offline behavior and lifecycle

Core HEAL workflows work offline:

| Capability | Offline behavior |
|---|---|
| Dashboard and local history | Available from local records |
| Manual activity/workout logging | Fully available |
| Workout templates and exercise library | Saved local content available |
| Meal and hydration logging | Fully available using saved foods/custom entries |
| Sleep and body measurements | Manual logging and history available |
| Health records and goals | Fully available |
| Charts and summaries | Calculated from available local data |
| Existing imported records | Readable and editable as permitted |
| Provider synchronization | Paused until provider access returns |
| Online food/barcode lookup | Unavailable; manual/saved-food fallback |

Recover interrupted workouts and meal entry drafts where appropriate. Partial imports must be resumable or safely retried. Reconnection must not duplicate records or reward events. Time-zone changes preserve original instants and display local dates correctly. Handle process death, device reboot, permission revocation, provider disconnection, app update and migration without corrupting local records.

## 16. Visual presentation

HEAL follows `../FEATURES/DESIGN_SYSTEM.md` and uses its **utility presentation** intensity: a polished PMD-inspired module, not a medical dashboard with Pokémon decorations. HEAL-specific adaptations:

- Shared dialogue-box components for the Today summary, concise prompts, workout completion feedback, Field Research discoveries, connection/import status and primary quick actions. Dense histories, nutrition tables, timelines, sets, forms and charts use efficient layouts with selective framing; do not box every metric or row.
- Restrained line charts for trends, compact bars for activity summaries, clear numbers, textual equivalents and accessible labels. No excessive progress rings, medical-style gauges, composite scores or red/green judgments of normal variation.
- The buddy may appear contextually and react to eligible completion/discovery events; it must not comment unsolicited on weight, food, sleep quality or medical measurements.
- No continuous decorative movement on utility screens.

HEAL may define content-specific chart layouts but cannot fork shared component anatomy or global tokens.

## 17. Reuse policy

HEAL is an independent domain with its own models, repositories, local persistence, domain rules, import coordinator, provider interfaces, Field Research state and tests. Android/provider APIs belong in platform adapters; common HEAL domain logic must not depend on Compose or Android framework classes. Logical groupings (`activity`, `fitness`, `nutrition`, `sleep`, `measurements`, `healthrecords`, `goals`, `history`, `imports`, `research`) are not a requirement for one Gradle module each.

### 17.1 Reuse

Shared Pokémon collection, Pokédex, Bag, currency, reward ledger and acquisition interfaces; the app shell, navigation, local data lifecycle, permission coordinator and export/backup/encryption foundations; shared design-system components; the shared reminder scheduler through the HEAL source adapter; GEAR's generic unit-conversion utilities (HEAL owns health-specific semantics and presentation).

### 17.3 Replace or avoid

- Do not add health fields to PLAN task models or CARE persistence, or put health data in a miscellaneous global save object.
- Do not let UI screens call Huawei/Health Connect APIs directly, or couple common domain models to Health Connect types.
- Do not create a second Pokémon collection, Bag, currency, egg system or reward ledger.
- Do not claim an integration works until tested on the actual device, firmware, region and app version.

## 18. Implementation phases and exit gates

Dependency-first order; do not start a later phase while the preceding foundation or privacy gate fails. Status is in `../IMPLEMENTATION_BACKLOG.md`.

- **Phase 0, domain foundation:** one authoritative owner per record type, no dependency on PLAN/CARE persistence, testable source and unit semantics.
- **Phase 1, manual activity and fitness:** Today shell, activity, exercise library, workout sessions, sets, templates, basic goals and body measurements. Gate: offline, interruption recovery, timestamps preserved, survives process death.
- **Phase 2, nutrition and sleep:** food/serving model, saved foods, meals with nutrient provenance, hydration, sleep and recovery records, history and charts. Gate: unknown values stay unknown; no mandatory online lookup.
- **Phase 3, wearable/provider feasibility and imports:** test the Huawei Watch Fit 4 Pro on the actual phone, region, app version and firmware; implement only verified adapters; permissions, freshness, preview, reconciliation, deduplication, disconnect/delete. Gate: each advertised metric has verified provenance and history behaviour, repeated imports are idempotent, manual data is never silently overwritten, unsupported paths are marked blocked.
- **Phase 4, personal health records and reminders:** medication, symptom, appointment and note records; reminder adapter for medication, appointments, hydration and goals; secure export and selected deletion. Gate: private records stay local and never reach progression; no clinical dosage logic.
- **Phase 5, Field Research integration:** regional identity, eligibility policy, opt-out control, deduplication, payment history, shared encounter integration, generosity and anti-farming simulations. Gate: no sensitive data exposed, events idempotent, historical imports never reward, acquisition comparable with other modules.
- **Phase 6, polish and acceptance:** configurable Today, trends, accessibility, dark mode, reduced motion, performance, large-history, import recovery, migration, and real-device verification. Gate: functional, privacy, offline, accessibility, performance and real-device acceptance pass; provider limits documented without overstated support.

## 19. Acceptance criteria

### Product utility
- HEAL is useful without a wearable, internet, account or Pokémon reward.
- Activity, workout, nutrition, hydration, sleep, measurements and health records have clear owners and independent workflows.
- Quick logging does not require unnecessary fields.
- A medication record can be created with a name alone, and its times, dates, status, instructions and notes can be edited, paused or stopped without losing its adherence history.
- One adherence entry per scheduled time and day, taken or skipped, is optional, undoable and never a score.
- Dashboard metrics are configurable and missing data is not displayed as zero.
- Goals can be paused; missed days do not cause loss or shame.

### Data quality and integrations
- Every imported record has source, timestamp, unit and provenance.
- Manual, imported, derived and estimated values are distinguishable.
- Repeated imports do not duplicate records or rewards.
- Uncertain duplicates are preserved for review.
- Manual records are not silently overwritten.
- A medication's adherence history survives a rename, a schedule edit, a pause and a migration; deleting the record deletes its log.
- Provider permissions can be denied/revoked without disabling manual HEAL use.
- Huawei/Health Connect capabilities are advertised only after actual device/firmware verification.

### Privacy and rewards
- Sensitive health records remain within HEAL and protected local storage.
- No actual measurement, meal, sleep, medication, symptom or appointment data reaches WORLD, launcher or shared reminder storage.
- Field Research uses minimal opaque eligibility events and is **on by default** (every Pokémon acquisition method starts on) and can be turned off.
- No rewards derive from weight, calories burned, biomarkers, sleep, symptoms or medication adherence.
- Historical backfill, duplicate import, edit, deletion and migration cannot replay rewards.
- Deleting HEAL data does not delete shared Pokémon, currency or unrelated module records.

### Insights (REP-064; spec only, nothing built)
- [ ] An insight is one factual sentence with its period, count and source; it never advises, grades, names a cause or counts a missing day as zero (2.4A).
- [ ] Below its minimum data, or for a hidden metric or with "Show insights" off, no sentence and no placeholder shows.
- [ ] Insights are computed in memory, stored nowhere, logged nowhere, and appear in no notification, widget, launcher surface, share image or other module.
- [ ] Insights pay nothing and change no reward rule.
- [ ] Every sentence is readable whole by TalkBack, in neutral ink, and passes the copy budget (2.4A).

### Reliability and accessibility
- Manual workflows function offline.
- Interrupted workouts and imports recover safely.
- Process death, reboot, time-zone changes, permission revocation and app update are tested.
- TalkBack, dynamic type, contrast, touch targets, reduced motion and chart text alternatives pass review.
- Large histories remain responsive; no background sensor polling or animation runs unnecessarily.
- Shared PMD dialogue-box language is consistent without excessive framing.

## 20. Explicit non-goals

Not in scope unless separately approved:
- Medical diagnosis, treatment, prescribing, dose calculation or clinical decision support.
- Mandatory wearable, account, subscription, cloud sync or paid integration.
- Unverified direct watch access, rooting, credential scraping or fragile automation.
- Compulsory calorie counting, weight loss, body measurement, daily check-ins or streaks.
- Competitive fitness, social leaderboards, public health profiles or sharing health data with friends.
- Automatic access to CARE mood/journal data or MINT financial records.
- Rewarding weight change, calorie burn, biomarkers, sleep quality, medication adherence or clinical outcomes.
- Complex coaching plans, advanced sports analytics or medical-grade reporting without a demonstrated need.
- Recommendations, grades, causes or pass/fail wording in insights (2.4A), unless the owner decides otherwise (2.4C question 1).
- A separate HEAL Pokémon collection, currency, Bag, egg system or reward engine.

## 21. Documentation alignment

Product-wide module map, ownership, privacy and shared Pokémon rules: `../PRODUCT_BIBLE.md`. Delivery status: `../IMPLEMENTATION_BACKLOG.md`. Explicit links only: `PLAN.md`, `CARE.md`. Shared reminders and sensitive-data architecture: `../ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md`. Visual language: `../FEATURES/DESIGN_SYSTEM.md`. Persistence, export, backup, restore, migration and recovery: `../ARCHITECTURE/DATA_AND_MIGRATIONS.md`. Collection, Bag, reward ledger and economy balance: the shared Pokémon/economy specification. This document is the single detailed requirements source for HEAL; do not duplicate those documents' implementation rules here.

## 22. As built: the manual slice

*Not run on a device.*

**What exists.** Section 2's Today card and menu; **activity**, **hydration** (with an optional target the player sets), **sleep** (a finished night, never a stage or a score), **body measurements** (kept in the unit entered; kept off Today unless asked; a trend sentence only from three comparable entries, with no word that judges), **optional goals** (weekly active minutes, weekly active days, a daily drink total; "so far", never "failed"), **Connections** (imports, 22A), **Readings** (22B), **Medications** (22C), the optional screen lock (Settings → Privacy and access) and a Settings page (Field Research, hydration target and reminders, weight unit, export and erase by kind). Not built, and not offered: the exercise library, workout sessions and templates (section 4), meals and nutrients (section 5), the rest of the personal health records (symptoms, appointments and notes, section 8.2), reordering Today (choosing which lines show, quick add and repeat-last are built, 2.2A), a consolidated History, and charts.

**Field Research (section 12).** Amounts, caps and meter sizes are *(tune)* values owned by `docs/economy.md` (the "Heal: ..." and "Field Research's Egg meter" rows).
- **On by default**, and off in Settings at any time. Turning it off keeps every record and loses nothing.
- Only a record **created now** pays (never edited or backfilled): an activity, the day's first drink, steps and reading a new family of records in (22B), and a workout read from Huawei Health (22A). Sleep, measurements, goals, notes, calories and everything else never pay. Health Connect records never pay.
- A Field Egg hatches into Heal's party from the **Heal Region** (`tools/species/regions/heal.txt`).
- The event the shared world receives is exactly `HealEvent`: a stable `id` (`heal:<kind>:<record id>`), `module` ("heal"), an opaque `ref`, the broad `kind` (`activity_logged`, `participation`, `steps_reached`, `records_imported`) and the time. The game remembers the paid ids (`AppData.healPaid`), so a replay (an edit, a delete, a restore of an older backup, a migration) never pays twice.
- Heal's party is a place like any other (`../FEATURES/POKEMON_ECOSYSTEM.md` 2.2); its perks change only what Field Research pays, never a record or a total. Heal works fully with an empty party. The first-run walk is `../FEATURES/POKEMON_ECOSYSTEM.md` 10.2.1 (`Tutorials.HEAL_WALK`).

**Data (section 14).** `heal_*` tables: `heal_activity`, `heal_hydration`, `heal_sleep`, `heal_measurement`, `heal_goal`, `heal_steps`, `heal_vital`, `heal_medication`, `heal_dose`, `heal_period` (one family per kind) and `heal_state` (the settings). `HealTables` can read, export or erase one family alone and `clear` all of HEAL, touching nothing outside `heal_*`. Heal is in the daily backup and the backup bundle. Every row is **sealed** (`../ARCHITECTURE/DATA_AND_MIGRATIONS.md`); a phone without the key opens a sealed Heal as empty and keeps the old rows aside, sealed. **Not done:** per-kind export of a *backup*.

**Reminders (section 13).** Hydration and medications (besides the optional reminder to read Huawei Health, 22A), all off until the player asks for them, through the shared scheduler (`HealReminderAdapter`): a request holds only an opaque slot, the words are the same for everyone, the notification is private on the lock screen, the only button is "In 30 min" (a reminder is not a record and pays nothing), and it stays silent once the player's own target for the day is met. A medication reminder names nothing and is dropped for a scheduled time the player already logged; the refill nudge is one a day at the last scheduled time while the player's own count is at or under their point. Appointment, goal check-in and the other sources of the table in section 13 are not built.

**Rules in force.** A night whose end is still to come is refused (only a finished night is a record, section 2.2); every history pages with "Show older"; every single delete offers Undo; a paid record is saved in one write; an edit never pays again.

## 22A. As built: Health Connect, read only

*Health Connect has not been tried on a real phone, and **nothing about the Huawei Watch Fit 4 Pro has been verified**.*

**Classification** (`INTEGRATIONS_AND_PRIVACY.md` section 2): Health Connect is an *Android platform API*; Huawei Health is *unsupported or unverified* and is shown so in Heal → Connections. Section 10.1's feasibility matrix is **not done**; until it is, Heal claims no Huawei metric. Whatever Huawei Health writes into Health Connect is read like any other app's, and every imported record shows the app that wrote it.

**What is read** (`HealthKind`, one Android read permission each, chosen by the player): exercise sessions, sleep sessions (start and end, no stages), weight, body fat, drinks. Not read from Health Connect, and listed as such on the page (`HealthKind.unsupported`): steps, heart rate, blood oxygen, temperature, stress and sleep score (only Huawei Health's own pages carry those into HEAL, 22B), heart rate variability, distance on its own and calories burned, sleep stages, nutrition, medication and symptoms. No write, no background and no history permission is requested, so Android limits a read to the 30 days before the first grant.

**Flow** (section 10.3): choose kinds → Android's own permission screen (rechecked on every visit and every read) → **Read now** (last 7 or 30 days, on the player's tap only) → a **preview** (per kind: to add; already here; left out; flagged) → **Add them**. Reading is paged and bounded; a read that was cut short imports what came and says so, and does not move the last-read time. Manual logging never depends on any of it.

**Records and deduplication** (sections 11.1 and 10.4; `Provenance`, `HealImport`): every imported record has `source = IMPORTED`, the provider, the writing app's package, the provider's record id and the import time; nothing raw is kept and no exception text is logged or shown. A record whose provider id is already here is skipped, so a retry adds nothing; otherwise a conservative match against any record already here (tolerances in `HealImport`) is **added beside the existing record and flagged**, and the player chooses Keep both or Delete the import. A record the player wrote is never changed, replaced or deleted by an import. Matching between two imported records of the same event from different apps is not done.

**Rewards** (section 10.3; amounts in `docs/economy.md`): Health Connect records never pay and never repay history (reading a new family of records in pays a small flat amount, 22B). The one exception: a session read from Huawei Health's own pages pays like a manual one if it is recent and not flagged as a repeat (`HealRules.paysLikeManual`). Sleep, measurements and drinks never pay from an import.

**Disconnect and delete** (distinct, as `INTEGRATIONS_AND_PRIVACY.md` section 10.3 asks): *Disconnect* clears the chosen kinds, revokes Android's permissions and keeps every imported record; *Delete what an app added* removes the imported records of one writing app (or all) and nothing the player wrote.

**Huawei Health on the phone** (`INTEGRATIONS_AND_PRIVACY.md` 5.2.2): on a tap, PokéLife opens Huawei Health, scrolls and captures each page through an accessibility service declared for `com.huawei.health` only, and shows what it saw (in memory only, copyable with every digit hidden). The workouts, weight and body fat and today's sleep it reads are saved into Heal's existing records after a preview; 22B adds steps and readings. English labels only.

**Desk research:** Huawei Health is reported not to write into Health Connect itself; Huawei's Health Kit needs a developer registration and a per-app approval that only the owner can start (until then no scopes, no adapter); a third-party bridge the player installs could feed Health Connect and so this import, but is unofficial and unverified, and HEAL never depends on it.

**Still to do:** real-device verification of every advertised metric on Android 13 and earlier (the Health Connect app) and 14 and later; the Huawei feasibility matrix (steps, workouts, heart rate, sleep and stages, weight and the rest, with history depth and sync delay); Huawei Health export import; HRV records; background and historical reads (not requested on purpose); duplicate matching across imported sources; distance from `DistanceRecord`.

## 22B. As built: steps and readings from Huawei Health

*Parsers written from the owner's probe capture (Huawei Health in English); the resting heart rate card is not in that capture and waits for one; nothing has run on a phone beyond it.*

HEAL keeps daily steps, heart rate and resting heart rate, SpO2, skin temperature, and Huawei's own stress number and sleep score as records, history only and never judged; steps pay per amount (owner decision).

**Records** (`heal_steps` and `heal_vital`; `StepsRecord`, `VitalReading`, `VitalType`). **Steps:** one record per day and provider, the largest count read that day (a smaller later count changes nothing). **Readings:** one per day for each type (heart rate: one per distinct bpm and day); a later read of the same day that shows another value updates it. The Health page gives no time for a reading, so each carries the time PokéLife read it, and the Sleep page's score is stamped on the night it shows. They are never edited (a wrong one is deleted), never called good, bad, high or low, with no target and no trend sentence. Huawei's word beside the stress number is not kept. They are in Heal → **Readings**, in export and in erase, one kind at a time.

**Where they come from.** The Health page's summary and cards (steps, stress, heart rate and `RHR`, skin temperature, SpO₂), the Health insights line "Your Sleep score is ## points", the Sleep page (`scoring_value` and its date), the step notification, and the Sleep All data day pages. **Weight and body fat** also come from the Weight page's **All data** (`HealthDataHistoryActivity`): a day header and, under it, that day's readings with their own time, so each becomes a record with its own date and time instead of only the latest value on the page. Values outside the bounds in `HealRules.checkSteps` and `checkVital` are rejected, never repaired. A page that shows "--" or 0 steps is missing, not zero.

**No duplicate data.** Every record has an id made from its own day (and bpm), so the same page read twice, the page and the notification, or the Sleep page and the insights line, are one record; the preview says how many are new, updated and already here. The reader also taps the Sleep page's **Week** tab so the week's page is captured for the next probe; it is a total, not one night, so it is never parsed (reported as Not supported), and a week range is never taken for a night.

**What a read can and cannot get (0.237.0; the owner's probe 14, 22 November 2026).** Every page or metric the walk meets has exactly one of four outcomes, and Heal → Connections → Huawei Health lists them per card, each with the records the preview would add: **Read** (the Health page's cards, Steps, Exercise records, Weight, Sleep, Skin temperature, SpO₂), **Can't open** (the Heart and Emotional wellbeing pages: on the owner's phone they open as blank windows with no words and no menu; today's heart rate and stress still come from the Health page cards), **No record model** (a reliable value HEAL keeps no record for: a night's stages, Cycle Calendar's period days, flow and symptoms, Health Clovers, Activity rings) and **Not supported** (the Sleep Week/Month totals and averages, Huawei's Health insights, and any card a Huawei update adds that HEAL does not know). The capability table is `HuaweiSources.SOURCES`; a page that is not Read is opened **once** and reported, never retried, so its menu, pills, All data and top-right taps are not tried for the whole budget. The same report is in the saved probe (the "Visits" section, digits hidden).

**Rewards** (`docs/economy.md`, "Heal: steps" and "Heal: records read in"): steps pay per amount of today's steps; reading a family of records in pays once a day per family, for Health Connect and Huawei alike (not for steps, nor for a workout from Huawei, which pays as a session). Neither adds Egg meter points, berries or item drops; each payment adds 1 trainer point (owner, 12 December 2026, review question 5A: every paid action in any module gives at least 1). **No reading, score or sleep value pays for what it says**; a family pays because it was read in, whatever the numbers were. What was paid is kept as marks in the sealed settings (`HealSettings.paidMarks`), so deleting a record and reading it again pays nothing twice. Field Research off pays nothing and records everything.

## 22C. As built: medications and supplements

*Not run on a device. The records follow section 8.1: the player types everything; the app computes no dose, schedule or advice.*

**Records.** A medication has a name (the only required field), strength, instructions, private notes, a start date and an optional end date, an active / paused / stopped state, up to six times of day, and optionally a count of doses left with the point where the player wants a refill reminder. No times means "as needed": the schedule is empty and nothing reminds. The name, strength, instructions, times, dates, status, supply, refill point and reminder switch can be edited at any time; an edit never touches the dose log.

**Dose log.** For a scheduled time the player marks it "taken" or "skipped" (or leaves it alone); an as-needed record has "Taken now" and "Skip now" at the current minute. One entry per medication, day and time; logging the same one twice is refused, and a delete offers Undo. A "taken" entry takes one off the player's own supply count (none when there is no count or it is already 0); undo puts one back only if that entry took one off, which the entry records (`MedicationDose.countedSupply`, owner, 12 December 2026, review question 7A; an entry from before 0.376.0 has no mark and undo gives one back for "taken" as before). Skipped entries change no count. Adherence is never a score, a target or a reward: no Field Research event, Egg point, candy or ledger entry is made (22, section 12.3).

**Reminders (section 13).** Per medication, "Remind me" is off until the player turns it on and needs at least one time; the reminder repeats for the upcoming days from the entered times and stops for a time already logged, for a paused or stopped record and outside its dates. A refill nudge comes once a day at the last scheduled time while the count is at or under the player's own point. The lock screen says only that a medication is due (or that a refill may be near): no name, strength or instruction leaves the app; no notification action records anything.

**Data.** `heal_medication` and `heal_dose` (schema 13, migration `12.sqm`), sealed with the rest of Heal, in the backup bundle and erase-by-kind as "Medications and doses".

## Shared Pokémon ecosystem contract

HEAL's acquisition identity is **Field Research**. HEAL owns eligibility for user-completed activities and approved participation events; the shared Pokémon ecosystem owns reward settlement, canonical Egg/owned-Pokémon records, Pokédex, inventory and progression. HEAL has an independent party referencing canonical owned Pokémon IDs. Only minimal, non-sensitive event metadata may be submitted; measurements, biometrics, health outcomes and medical records are excluded. See `../FEATURES/POKEMON_ECOSYSTEM.md`.

---

## Testing reference

HEAL health-data provenance, permission denial/revocation, import deduplication, offline history, privacy isolation and provider failure must follow [`../ARCHITECTURE/TEST_STRATEGY.md`](../ARCHITECTURE/TEST_STRATEGY.md). Use synthetic health fixtures only.
