# HEAL

## Purpose

HEAL keeps the player's physical health in one private place: activity, workouts, water, sleep, body measures and health records, with goals next to what they measure. The player records or reads something in, sees where it came from, and can look back at it as plain facts.

It is a personal log. It is not a clinical system, a coach, a diagnosis, a treatment plan or a replacement for professional care. It works fully with no watch, no internet, no account, no goal and no Pokémon rewards.

## Rules

### Every record

- **Missing is never zero.** Not recorded, unavailable, permission refused, out of date and a real zero are different states and read differently.
- **The source is always kept:** typed by the player, imported from a named app, worked out from other records, or estimated. An imported record keeps its source, the app that wrote it, its own id, time, unit and import time. Measured, provider-calculated and estimated values are told apart.
- The unit entered is stored; a conversion never overwrites it. A change of time zone keeps the original moment. Totals and charts are worked out from records and never replace them.
- **No judgement.** No diagnosis, no grade, no health score, no pass or fail for a day, no shame, no moral words about food, sleep or weight. One reading is never treated as an assessment.
- Quick logging asks only for what it needs. Every single delete offers Undo.
- A finished night is a record. A night whose end is still to come is refused.

### Boundaries

| Record | Owner |
|---|---|
| A finished workout | HEAL |
| The plan to attend one | PLAN. Finishing the task does not log a workout, and logging one finishes no task |
| Moods, reflections, self-care routines, also about exercise | CARE. HEAL never reads or imports them; a stretch in a CARE routine is an activity only if the player logs it |
| Buying medicine or a health expense | MINT. Nothing passes between them on its own |
| Clocks, timers, sensors, unit conversion | GEAR. HEAL owns health units and labels |
| The provider's original data | The provider. HEAL keeps local copies |

Links to other modules are made by the player, hold a reference only and copy nothing. A linked activity shows elsewhere as "Activity" and its day.

### Today

Today answers: what is recorded, and what can I record now. The order of the screen is in `../FEATURES/DESIGN_SYSTEM.md`, "Moving around". It is not a dashboard of every metric.

- **Lines:** Activity, Water, Sleep, Weight, Medications. The player chooses which show. Activity, Water and Sleep start on; Weight starts off; Medications appears once one exists. Turning a line off hides it and its quick action and deletes nothing. Nothing has to be set up or tracked.
- **Each line has a state:** the value; an old value with its age ("68.4 kg, 3 days ago"); "Not logged today" for a daily total; "Not logged" for a latest reading. "None due today" and "0 of 2 taken" are real answers.
- Sleep shows the latest finished night, never a running one.
- An empty entry box shows an example or nothing, never a 0.
- **One key on each line** logs it; there is no separate Quick actions box. Water adds a drink of the newest size (250 ml at first) and Medications takes the earliest dose still open (**Take 20:00**), both with Undo. Activity, Sleep and Weight open their add form.
- Where the phone has a provider, one key below the lines reads it in: **Read Huawei Health**, or **Import from Health Connect** only where there is no screen reader.
- **Again** logs another like a record: same type, amount, unit, label and exercises, never the note, source or import mark. It is on each activity the player typed, and on Measures for the last weight, which is not offered on a day that has one.

**How the pages look**

- **Body** is one list without tabs. Each line has the last value, its day and a small chart, and opens that metric's own page. What comes from the watch is a group of its own, and Period is a line.
- **Activity** opens on this week by day, with the goal beside it, then the activities, each with **Again**.
- **Records** opens on today's medicines by time of day (Morning before 12:00, Afternoon to 17:00, then Evening), each with a tick, then those taken as needed, then all medicines.
- Not built (REP-163): each page has its own scene, item icons on its rows, one large chart and keys that repeat an activity (`../FEATURES/DESIGN_SYSTEM.md`, "Moving around").
- **Records** also holds visits, symptoms and notes below the medicines, with one search over all of them.
- **A metric's own page** has its latest value in large figures, the chart, its ranges, the fact as one line under the chart, then the entries, and one key to add at the foot. A reading from the watch is never typed, so its foot reads the watch instead.

### Activity

Activity holds steps, activities, workouts and their history, with the goals for active minutes and active days a week.

- An activity needs a type, a time and a length. Distance and notes are optional. Types are walk, run, cycle, swim, strength, stretch, and other.
- **A workout is an activity with exercises.** Up to 20 exercises, each a name the player typed with any of sets, reps, load, minutes and distance. A name suggests names used before. Nothing describes how to exercise.
- **Templates:** up to 30, each with a unique name, filling in type, length and exercises. A template never schedules itself.
- Not every workout has sets and reps. A personal record is shown only between comparable exercises and units.
- Calories burned appear only if a source supplies them, labelled as that source's figure or estimate.
- Daily totals and passive samples are never turned into workout sessions.
- **Steps** are kept one record per day and provider: the largest count read. HEAL never sets a step target of its own, and a low day is never a miss.

### Body

Body holds Water, Sleep and Measures, with an overview of every metric in front. Nutrition and period join that row when they are built there.

**Water**
- One-tap amounts, any other amount, and one optional daily target the player sets, as an amount, on the Water page and in Settings. An older "Drinks a day" goal fills the target only if it is empty, and is then archived, not deleted. HEAL never suggests an amount or assumes that all drinks hydrate alike.

**Sleep**
- Start, end and length. Stages, interruptions and a score are shown only if a source gives them, and never inferred.
- No sleep disorder, quality judgement or conclusion is ever offered.

**Measures and readings**
- By hand: weight, body fat, waist, hip and the player's own measure. No measurement is needed to use HEAL.
- Read from Huawei Health: heart rate, resting heart rate, blood oxygen, skin temperature, stress and sleep score. They are history only: no target, no "high", "low", "normal" or "fever", no judgement. They cannot be edited, only deleted.
- Huawei's stress bands and its word beside the number are never shown or kept.
- Skin temperature says it is not core temperature. Its comparison is with the player's own average for the window shown, never a medical baseline.

**Period**
- Each cycle has its first day, the days the period lasts, and its length (15 to 90 days) once the next begins. The player sets the days with a stepper (1 to 14) under the calendar or on a start's row, and the calendar shades them. Unset stays unset: no usual length is assumed.
- **Its page is a calendar** of two months: a tap marks or unmarks a first day, with Undo, and **Started today** is at the foot. A day still to come cannot be marked.
- A length is the days to the next marked start, unless a source gives its own. A gap outside 15 to 90 days is no length.
- No flow, symptoms, ovulation, fertile window, predicted date, or word such as "regular" or "late". Anything more needs the owner first.
- Period starts never enter Today, facts in words, CARE, WORLD or rewards.

**Nutrition.** It lives in Body. Speed, calories and nutrients, and Filipino food all matter to the owner.
- Meals are breakfast, lunch, dinner and snacks, with labels the player can change. Foods have a portion and a unit. The player can save foods and meals and make a recipe of saved foods.
- Fast: recent and frequent foods first, one tap each at the last portion; then search; then add a food. The meal is guessed from the time of day. Repeating a meal is one action. Drinks are logged on the same screen.
- Accurate: every value shows its source (checked database, provider, estimate, typed by you). The per-serving basis is never rounded. An unknown nutrient reads "unknown", and a meal with one says its total is incomplete.
- Calories, protein, carbohydrate, fat, fibre, sugar and sodium come first.
- Logging never needs the internet. A barcode lookup sends only the barcode, to Open Food Facts, after saying so each time (owner, 23 December 2026). A scanned code already on a saved food opens that food with nothing sent. A found product shows its figures per serving, or per 100 g without one, with a credit and the ODbL licence, and is saved as a food when added. A text search sends what the player is eating, so it stays off until chosen under the purpose rule of `../ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md`.
- **Pages:** the day by meal with its totals on top; adding food, where one tap adds the last portion, with Recent, Meals and Scan; a food's portion and figures. **Repeat yesterday** is one key.
- **Food data:** foods the player adds, and the Philippine food tables (FNRI, about 1,600 foods), which the owner chose for personal use. This repository and its app downloads are public, so the tables never go into either. The player imports them as a CSV file from the phone (owner, 23 December 2026): a `name` column, then any of `serving`, `kcal`, `protein`, `carbs`, `fat`, `fibre`, `sugar` (grams) and `sodium` (milligrams). Importing only adds, and a table food joins the player's foods when it is first used. The whole table is one sealed row.
- **Food line:** the Food page says the week's average energy and protein over the days logged, counting a day only when every figure of it is known, and only from four such days (owner, 23 December 2026).
- A target is optional, off at first, and can be for any figure, calories included. The player sets the number and the app never suggests one. It never defaults to eating less. No grades, no red and green, no streaks, no deficiency or diet advice.

### Records

Records is a limited private reference, not a clinical file.

**Medications and supplements**
- Only the name is needed. Optional: strength, instructions, note, start and end dates, up to six times of day, doses left, and the point for a refill reminder. A record is active, paused or stopped. No times means "as needed".
- **The player types everything.** HEAL never calculates, suggests, changes or checks a dose, schedule or count, and never infers one from a label or another source.
- Dose log: one entry per medication, day and time, "taken" or "skipped", with Undo. It is optional and is never a target, a streak or a score. "Taken" lowers the player's own count by one; Undo returns one only if that entry took one. "Skipped" changes no count.
- Editing, renaming or pausing keeps the log. Deleting the record deletes its log.

**Symptoms, appointments and notes**
- A symptom is added on one page: what (names used before are keys), how strong if wanted (mild, medium, strong), when it started and ended, and a note.
- Written by the player: a symptom with time, optional severity and note; an appointment with name, time, place and note; a health note. They are private, searchable and editable. They never enter Today, CARE or WORLD, never pay and set no reminder.

### Goals

- **A goal is shown and edited next to what it measures:** active minutes and active days a week in Activity, the daily drink total in Body under Water. There is no Goals place in the menu: the figure beside "This week" opens a Goals page, which also shows today's food figures against the targets in Settings (owner, 23 December 2026).
- The goals are active minutes, active days, workouts and strength days a week, and steps a day. A workout is any logged activity of 10 minutes or more, and a strength day is a day with a strength one. Steps a day reads the largest count stored for today. A step goal is the player's own; HEAL never proposes one and never calls a day missed. Nutrition uses the targets already in Settings. Goals pay nothing.
- Goals are optional and can be paused, archived, completed or removed without touching a record. Progress reads "so far", never "failed". Missing data is said, not hidden.
- A missed target erases nothing and costs nothing.
- Body weight, calories burned or a single body reading is never a goal's definition of success. A target is never put as medical advice.

### Facts and charts

HEAL states facts about the player's own records.

- **Gentle ideas:** a small suggestion tied only to a target the player set, on today's page: "One more glass reaches your target." ("N more glasses reach" when more than 250 ml is left) and "N more active minutes reaches your target." for the week's minutes goal. Gone once reached. One switch in Settings turns them off. No target, no idea. Never medical, never about weight, food, sleep or a reading, and never a judgement.

- **A fact is one sentence:** the metric, the fact, the period and how much data stands behind it, with its source. "Hydration reached your target on 4 of the last 7 days (3 days not logged)."
- Never said: good, bad, better, worse, improved, on track, behind, only, just, should, try, aim, healthy, a streak, a score, "failed", or any cause. No red, green or arrow.
- A day with nothing logged is left out of averages and named as not logged. A typed zero counts as a record.
- At most one fact per view, picked by a fixed order. A goal's sentence shows when the view's own has too little to say. A neutral prompt about the data is allowed ("No drink logged for 10 days"), after 7 days, or 14 for weight, and only where something was logged before.
- Below the minimum, nothing is shown, not even a placeholder:

| Fact | Minimum (starting values) |
|---|---|
| Water | 4 logged days of the last 7 |
| Activity, this week against last | 3 logged days in each week |
| Steps | 4 days with a reading |
| Sleep, length only | 4 finished nights of the last 7 |
| Weight, over 28 days | 3 comparable readings, with one in each half |
| Medications, readings | No fact is ever given |

- **Charts first, list second.** Each metric opens on its chart, with the entries behind a pull-down. Ranges are 7, 28 and 90 days; sleep by day has 7 and 28. A chart needs 3 logged days; a cycle chart needs 2 finished cycles.
- A gap stays visible: a small tick for a missing day and a dashed line across it, never an invented value. Under a chart: its source, one fact, and the period before if that had 3 logged days, as two facts and a difference. No target line, no verdict.
- Sleep by day shows when in the day the player slept, midnight to midnight.
- Facts and charts are worked out on the phone when a page opens. They are never stored, logged, sent or paid for. They never appear on Today, in notifications, on widgets, the launcher or the lock screen, in shared pictures or in another module.
- One switch turns facts and charts off. A metric hidden from Today has none.

### Settings

- One Settings for HEAL: what shows on Today, the water target and drink sizes, and **Connections** with the import history. Which settings live in **Me** instead is decided in `../FEATURES/DESIGN_SYSTEM.md`, "Moving around".
- **Reading Huawei Health's screens is the main way in. Health Connect is the fallback** and is folded away until used.
- **No provider or metric is called supported until it has been checked** on the real phone, firmware and region. A route that fails is marked as not working, and logging by hand always remains.

**Any import**
1. Say the source, kinds and range, and ask only for the permissions chosen.
2. Read on the player's tap, never by itself.
3. Show a preview: to add, already here, left out, might be the same. Nothing is saved before **Add them**.
4. Show the last read time. A partial read says so and can be repeated.

- Reading the same thing again adds nothing. If a match with a record is uncertain, both are kept and flagged, and the player chooses.
- **An import never changes, replaces or deletes a record the player typed.**
- Disconnecting stops reading and keeps what was added. Deleting what an app added is a separate choice, one app at a time, and touches nothing the player typed.
- Only what is needed is kept. Raw provider data is not kept.

**What screen reading may do**
- Read Huawei Health only, on this phone, in English, after the player turns it on by hand in Android's settings.
- On a tap: open Huawei Health, tap and scroll through its pages, and capture what they show. Or capture only, while the player browses (**Browse**).
- Read Huawei Health's own step notification, if the player turns that on separately.

**What it may not do**
- Read, keep, count or log anything from another app. Other apps' notifications are dropped before a field is read.
- Stay on: the screen reader turns itself off when a read ends, and there is a key to turn it off. (The notification reader stays on until the player turns it off.) Neither is ever hidden from a banking app's checks.
- Type, log in, take credentials, send anything anywhere, or get around security. No root, no account or region change.
- Guess. A page without words or times gives no record.
- Save captures. They stay in memory; a debugging copy has every digit hidden.

Route details and the state of each page: `../ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md`, "Screen and message reading" and "Connections". No paid sync service, third-party bridge or direct Bluetooth is ever needed.

### Reminders

All HEAL reminders start off. The engine, quiet hours and permissions are in `../ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md`, "Reminders".

| Reminder | Rule |
|---|---|
| Medication | Per record, at the player's own times. Silent once logged, when paused or stopped, or outside its dates |
| Refill | Once a day while the player's count is at or under their own point |
| Water | Up to 3 times a day. Silent once the player's target is met |
| Read Huawei Health | Off, nightly or weekly, counted from the last read |
| Appointment, goal check-in | Not built. Off until asked for |
| Meals, weighing, measuring | No default prompt, ever |
| Workout commitment | PLAN reminds; HEAL never adds a second one |

- No reminder is repeated to nag, and dismissing one costs nothing.
- **The lock screen names no medication, strength, instruction or value.** The shared store holds only an opaque reference.
- A reminder repeats what the player entered. It never implies that PokéLife checked it. No notification button records a dose or a drink.

### Pokémon

What holds in every module is in `../FEATURES/POKEMON_ECOSYSTEM.md`, "What every module promises"; its method table lists HEAL's methods. Amounts are in `../../economy.md`. Only this is HEAL's own:

- **Rewards recognise that something was recorded, never what it says.** No reward depends on weight, body measures, calories, heart rate, stress, blood oxygen, skin temperature, sleep length or quality, symptoms, medicines, doses taken or missed, food, amount drunk, or reaching a goal.
- **Steps are the one count that pays by amount,** because they are movement and not a reading of the body.
- Paid: an activity of 10 minutes or more that ended within the last 12 hours, the day's first drink, today's steps, and reading a new kind of record in, once a day per kind.
- A workout read from Huawei Health pays like one logged by hand if it ended within 8 days and is not flagged as a repeat. A Health Connect workout never pays as a workout. The same session never pays twice, and older history never pays.
- Drinks and meals pay at most once a day, together: the day's first drink or meal logged pays and nothing after it does, so that rewards never push the player to log more. Saving a food or a meal pays nothing.
- Any other record typed by the player pays the flat "record kept" reward once, the same whatever it says. For a dose, "taken" and "skipped" pay the same. Templates and period starts pay nothing.
- The buddy may react to a finished activity or a find. It never comments on weight, food, sleep or readings.

### Privacy

- **Every HEAL row, setting and backup of them is sealed** on the phone (`../ARCHITECTURE/DATA_AND_MIGRATIONS.md`). It is never written unsealed.
- **Health content is never logged:** no values, medicines, symptoms, meals, notes or provider data, and no provider error text.
- No account, cloud, sync, advertising, profiling or telemetry. Nothing goes to anyone, except what a provider the player connected strictly needs, explained first.
- No measurement, meal, sleep, body, medicine, symptom, appointment or goal value reaches WORLD, the launcher, the reward service or another module. A reward event carries an opaque id, the module, a reference, a broad kind and times.
- The player can export everything or one kind, and erase one record, one kind, one app's imports or all of HEAL. Erasing HEAL leaves Pokémon, Poké, the Bag and other modules alone.
- Any future sync or sharing of health data needs an explicit decision by the owner.

### Outside HEAL

Unless the owner decides otherwise: diagnosis, treatment, prescribing, dose advice; a required watch, account or subscription; compulsory calorie counting, weight loss, check-ins or streaks; leaderboards, public profiles or sharing with friends; reading CARE or MINT; coaching plans and medical-grade reports.

## As built

Checked line by line at 0.389.0, and corrected where the code had moved on at 0.525.0.

- **Wake-up alarm** on the Sleep page: it sets one in the phone's own clock. It is one line with the time on a tap.
- **Weight unit,** kg or lb, is in Me under Date, time and units. While HEAL is locked, changing it asks for the screen lock first.
- **Drinks to add** are 150, 250, 330 and 500 ml until the player chooses their own in Settings, **Drink sizes**: one to six sizes, smallest first, each within what a drink may hold. The size of the last drink is the highlighted one. Any other amount can still be typed.
- **Places:** the side menu has Today, Activity, Body, Records and Settings. Connections opens from Settings and from Today's read key. Body is one list; a line opens Water, Sleep, Measures, one reading's page or the period calendar. The Period line is there before the first start. Activity's weekly goals open from the figure beside "This week", and the longer chart is behind "Longer view".
- **Today:** the lead in Mt. Discipline, saying the day's first idea; today's lines with icons, bars and keys; the read key; the next visit; one line when Pokémon are waiting; then the party. Each way of finding Pokémon sits on its own page: Safari walk and Poké Radar on Activity, the fishing rod on Water, Pokémon Sleep on Sleep, the nurse's egg on Records (`FEATURES/POKEMON_ECOSYSTEM.md`). HEAL has no egg meter any more; eggs already waiting still hatch. With rewards off, none of them count, and Undo does not let a drink or record count twice.
- **Pages:** Activity, Body, Water, Sleep, Measures and Records each open with a scene. Body shows the week's water above its lines and folds the watch readings into one line. Activity offers the last three kinds to start again. Records has one Add key for a medicine, visit, symptom or note; the medicine list folds into one line, and search appears past 8 records. Water leads with today's amount against the target, its drinks, and the keys for the usual amount and another one; Sleep leads with the week's chart and the nights. Trends, the target and the alarm fold below.
- **Workouts** are logged after they are done. There is no live session, no built-in exercise library and no personal records.
- **One drink target,** a daily amount, which the Water page and its reminders use.
- **Charts:** a day's drinks or workouts are drawn as one block each. Weight adds a thin line, the average of the last 7 days' weigh-ins.
- **Settings** holds the line to Connections, which lines show on Today, gentle ideas, the daily water target, the meal names and the food targets. Water reminder times are in Me under Notifications while HEAL's reminders are on, behind the screen lock if HEAL is locked. The reward switch, the reminders switch, the lock, export and erase are in Me. The Huawei reading reminder sits in Connections.
- **Health Connect** reads workouts, sleep (start and end), weight, body fat, drinks and one step total for each day, for the last 7 or 30 days. It asks for no write, background or history permission. It does not read heart rate, blood oxygen, temperature, stress, heart rate variability, calories, sleep stages, nutrition, medicines or symptoms.
- **Huawei Health** has three reads: new only, everything, and Browse. Each page is reported as Read, Can't open, No record model or Not supported. Sleep stages and activity rings have no record model. Two imported copies of one event from different apps are not matched to each other.
- Deleting a record and reading it again does not pay twice for steps or kinds; HEAL keeps those marks for 45 days.
- A file the player exports is plain and readable, not sealed.
- On a phone without the key, a sealed HEAL opens empty and the old rows are kept aside, still sealed.
- Health Connect has not been tried on a real phone. What the Huawei Watch Fit 4 Pro supplies has not been fully checked.

## Decided, not built

| What | Backlog |
|---|---|
| Checking which metrics the watch really supplies | REP-040 |

## Ideas

- **More food data.** USDA FoodData Central is free to bundle, but holds generic US foods. Open Food Facts suits barcodes, asks for a credit and share-alike, and its coverage of the Philippines is unknown.
- **Live workouts** (sets ticked while training, a rest timer, an exercise list, personal records). Planned earlier; the owner did not choose it when asked.
- **More from the watch:** hourly steps, sleep stages, heart rate through the day, heart rate variability. The owner has put these off; each needs a new sealed record type.
- **Other ways in:** Huawei's own export file, or its official Health Kit, which only the owner can apply for.
- An extension most often meets three rules: no judgement or advice, no health value in a reward, and nothing leaves the phone.
