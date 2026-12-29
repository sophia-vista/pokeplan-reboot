# PLAN

PokéLife Notes and PokéLife Calendar also open directly from Android’s launcher. They share the same notes and events as PLAN.

## Purpose

PLAN captures what needs doing, shows the right amount of it at the right time, and gives focused time to do it. It has three domains: **Tasks** (with Focus), **Events** and **Notes**.

It is not a team tool or a project suite. It has no projects, goals, priorities, categories, tags on tasks, habits or frequency targets.

## Rules

### What PLAN owns

- Tasks, lists, focus sessions, its own events, tracked days, countdowns, notes and quizzes.
- Everything else stays with its owner. PLAN may show another module's record or, when the player asks, make a task linked to it. It never copies the record. Who completes and who pays is in `PRODUCT_BIBLE.md`, "When two modules meet".
- A CARE routine is never a PLAN task in disguise. If one is shown in PLAN it is marked as CARE's, and ticking it runs CARE's completion and reward. Turning a routine into a task takes an explicit choice that says the new record follows PLAN's rules.

### Today screen

- The order of parts is in `FEATURES/DESIGN_SYSTEM.md`, "Moving around".
- Tasks on it: at most three of today's open tasks, each with a check key, then "All N tasks". One title when nothing is planned.
- The scene is Sky Blue Plains. The picture is cut above its tree, to the mountains and the hill, and no name plate covers the picture.
- Quick actions are two keys: **Add task** and **Focus**. **Pick for me** is on the Tasks page's menu, and a new note is made in Notes.
- From Notes it shows up to two pinned notes, and nothing when none is pinned.
- A task that is merely unfinished, or has no date, is not shown as due today.

### Tasks: the views

The list comes first. One row of tabs (Today, Upcoming, All, Done) sits under the header, and one key, **Add a task**, at the foot. Search, filter, lists and Select are in the menu. Rows are open, without boxes.

| View | Shows |
|---|---|
| **Today** (opens first) | Three groups: **From before**, **Today** and **This evening**. Overdue, due and planned today, repeats due today, nudges; done items folded. A task is under This evening when its time is 18:00 or later, or when the player chose This evening without a time. A deadline that names only a day has no time, so it stays under Today |
| **Upcoming Tasks** | A strip of the next seven days to jump to one, then tasks by date, overdue included. No events |
| **All** | Every open task by list, "No list" included; an **Archived** box, folded, at the foot |
| **Done** | Finished and won't-do tasks, latest first |

- Each list shows its open count. Lists are made, edited, archived and deleted in Plan settings.
- **Search** and **Filter** (search, status, difficulty, one list) work on All and Done. "Any" status leaves archived tasks out.
- **Focus** is a view of Tasks, on the phone only.

### Tasks: a task

- A title is enough. Everything else is optional and nothing forces the player to sort a task.
- **Planned** is when the player means to do it. **Deadline** is when it must be done. They are separate and named apart when both are set. Overdue is worked out, never stored.
- States: open, done, won't do, archived, deleted (restorable for 30 days).
- **Subtasks** go one level deep. Finishing them all shows progress and never finishes the parent.
- **Quick add** saves on Enter, reads a date and `#list` from the text, plans for today when used on Today, and files into the list it is used in. Typed text survives an accidental close.
- **Day keys**, the same everywhere: Today, This evening, Tomorrow, This weekend (the coming Saturday), Next week (the coming Monday), Pick a day, and No date where it applies. Two keys never mean the same day.
- A time is typed or picked from four common ones.
- **Row:** check key first, then the title, then short date and list facts. No Focus key on the row.
- **A task has one page.** Title and note first, then one line for each setting (Planned, Deadline, Reminder, Repeat, List, Time needed, Difficulty), opened with a tap, then the steps. **Focus on this** is the main key. Archive, duplicate, template, won't do, delete and **Make an event** are under More. Make an event is for an open task of PLAN's own that does not repeat: the event takes its title, note, open steps, planned day (else deadline, else today), time and length, a task with no time makes a whole-day event, the task goes to the Trash, Undo puts both back, and nothing is paid.
- **Undo** is offered after every completion, archive, delete and batch.

### Tasks: lists

A list is the one way to group tasks. Its kind can change without losing items, and every item stays an ordinary task.

| Kind | Behaviour |
|---|---|
| **Tasks** | The default |
| **Checklist** | Items to tick and reset, on its own schedule or never. Unticked items at a reset cost nothing. Ticking all never finishes the parent; the list offers "Done". It can keep its items as a template for a new checklist |
| **Tracker** | Long-running items to learn, earn or finish, with a count and no due date |

### Tasks: order, batches, archive

- **Manual order** (Up and Down) exists only inside a list in All, and only while no search or filter narrows it. Dates always order Today and Upcoming.
- **Select** in All acts on many tasks: Move to list, Plan for, Archive, Delete, Done. One Undo covers the batch. A batch Done pays exactly what ticking each task alone would.
- **Archive** is for an open task that no other module owns and that is not a copy of a repeat. It leaves every view, count, reminder and widget, keeps its content, and pays and costs nothing. Restoring never lets a paid task pay again.
- **Templates:** at most 30. One keeps the title, notes, difficulty, list, estimate, reward choice and steps, and no dates, reminder, repeat or link. A task owned by another module cannot be one.
- **Review** walks through what was left behind, oldest first: Today, Tomorrow, Next week, No date, Won't do or Skip. The deadline moves with the task so it does not stay late. Nothing is scolded or paid.

### Tasks: repeats

- One repeat system: daily, weekdays, weekly on chosen days, monthly, yearly.
- **Counts from** the planned day (the start) or the day the task is finished. Counting from the day finished, only one copy waits at a time: finishing, skipping or deleting it sets the next one that interval later, never on the same day or before the finished copy's own day.
- **Ends** never, on a day, or after a number of times. Counting from the day finished, it ends never or on a day.
- Intervals: every 1 to 365 days, 1 to 52 weeks, 1 to 24 months, 1 to 10 years. The card says the repeat in words.
- **Saved repeats:** at most 12, applied with one tap. A saved repeat holds the repeat only.
- Each occurrence is its own. Finishing, moving or skipping one does not touch the others or the past. The same occurrence is never made twice.
- An ordinary edit changes this copy only. **Use this for future repeats** passes the content on to later copies nobody has touched. The repeat editor changes the repeat. Finished copies are never rewritten.
- Completion history is never lost. Missing a day costs nothing and is never mentioned; no PLAN screen shows a streak.

- **The repeat page** says the repeat in words at the top, sets it with a few keys and all seven weekdays on one line, and lists the next days. **Ends** and **Counts from** are a line each. A second tap on the lit unit turns repeating off. Saved repeats are kept and copied to later repeats from the task's More.

### Tasks: adding and tidying

- **Quick add** is one line to type. The date, time and list it understood are marked in the line and written out below it. Date, Repeat, List and More are keys under it. Templates are under **More**.
- **From before** shows one unfinished task at a time: Today, Tomorrow, Next week, Pick a day, No date, Already done, and quietly Won't do or Leave it. One key moves all of them to today.

### Tasks: Focus

- **The start page** has the scene with the egg, the time in large figures, one row of lengths, what is being worked on, Deep Focus, and **Start** at the foot.
- A session runs for any open task, or for none. Lengths: 5, 10, 15, 25, 45, 60 and 90 minutes or a typed one. The last length and Deep Focus choice are remembered. The Start Focus shortcut uses the last length (`../FEATURES/LAUNCHER.md`).
- **Count up** is a switch under Deep Focus: the clock runs from zero and **Stop** ends it. From 5 minutes it is a finished session of the whole minutes done, and it ends by itself at 180. Stopped earlier it ends like any session cut short. Leaving the app or moving the phone ends it as they do a timed one.
- **Strict, by the owner's choice.** Leaving the app for more than 10 seconds, or moving the phone in **Deep Focus**, ends the session. **A session cut short after at least 5 minutes pays candy for the minutes done, at the same rate as a finished one** (the lead's candy perk included). Its egg is lost, and it pays no coins, points, berry or friendship.
- The only allowances: two emergency pauses a day of up to 3 minutes, a phone call, Magic Guard, and allowed apps.
- **Allowed apps:** none by default. Opening one through Focus gives up to 5 minutes away *(tune)*, and that time counts as focused. The app never checks which app is in front.
- The time comes from saved timestamps, so a session survives a locked screen, a call, a killed app, a restart and a changed clock.
- A running session shows one silent notification with the time left, the task title (hidden on the lock screen) and **Give up**.
- The end shows a summary: time focused, finished or not, the task and the pay. An unfinished session is kept in the history and reported as a plain fact, with a short retry offered.
- After a hatched egg, one 5 minute break is offered *(tune)*. It pays nothing and cannot fail. There is no automatic cycle.
- **Do Not Disturb during Focus** (Android 15 or later, off by default, in the reminder settings) turns on a PokéLife mode in Do Not Disturb while a session runs, not while paused. It needs Do Not Disturb access, which the phone asks for. The session's notification always carries the line **Focus session**, for a phone routine to match.
- While the phone is on Do Not Disturb, whoever turned it on, the buddy on a scene dozes and app sounds stay silent. No reward changes.
- The Deep Focus rules are in Focus's menu. The timer screen has no charts, rings or other distractions.

### Events: the calendar

- Four views as tabs: **List, Day, Week, Month**. Events open on the last one used.
- **Suggest times** is in the calendar's menu, not a key on the page.
- **List** shows everything coming up, day by day, in plain rows. Empty days are skipped.
- **Day** shows its hours at once. Tasks without a time wait in a **To plan** bar at the foot, pulled up to place them.
- A task has a completion state; an event is something that happens. An event is never turned into a task by itself.
- It shows PLAN events, tasks with a day or time, the phone calendars the player picked, and entries from other modules: LINK dates and follow-ups, BASE chores, MINT bills (off by default). Those entries are read-only here, are never sent to the phone's calendar, and never pay, remind or reach the launcher or widgets.
- **Colour is never the only cue.** Each event names its source in words: PLAN event, Google Calendar or Phone calendar. A private event shows only that it is busy.
- Tasks and events are placed by dragging or by tapping a task and then an hour. In Day, tapping an empty hour with nothing picked opens a new event at that hour; nothing is kept until Save.
- In Day and Week, events of whole days are coloured bars above the hours.
- **Suggest times** proposes free starts for today's untimed and undated tasks: on the quarter hour, between 08:00 and 20:00 (evening tasks from 18:00), with 10 minutes between, 30 minutes when there is no estimate. A deadline today goes first, then harder tasks, then the oldest. Nothing is scheduled until the player accepts.
- Calendar access is optional. Refusing it leaves PLAN working and is not asked about again and again.

### Events: PLAN's own

- Title, start and end or whole days, place, description (4,000 characters), one reminder, and a repeat: daily, weekdays, weekly, every 2 weeks, monthly, yearly.
- An event has no completion state and pays nothing for being made, viewed or attended.

### Events: the phone's calendars

Every phone calendar is read-only, except **one** the player may choose for two-way sync.

- The sync is off by default and uses the phone's own calendar storage only: no sign-in, no network code.
- **Going out:** PLAN events only, with title, place, description, times and repeat. Never tasks, people, companions, rewards or other modules' records.
- **Coming in** (a switch, on by default): events the player made in that calendar and PLAN can hold. Invites, unusual repeats and series with edited days stay in the calendar and are shown from there.
- PLAN writes, changes and deletes only the rows it is linked to. A change here writes only what was changed, so an end past midnight or a longer text in the calendar stays. A repeat PLAN cannot hold is left as the calendar has it. At most 500 new events each way in one pass, the rest in the next; finished events older than 30 days are left out.
- **When both sides changed,** the calendar wins and PLAN's version is offered through Undo. A deletion on one side deletes on the other, unless PLAN's copy was edited since. A deletion that came from the calendar can be undone.
- A linked event keeps the clock time and time zone it was made in, wherever the phone is.
- It runs with the app open only: shortly after a change, every 5 minutes, and on **Sync now**.
- Each event shows once. Turning the sync off asks whether to keep or remove PLAN's events there. Turning it on again never doubles them.
- **Any other event in that one calendar** can be edited or deleted directly. A repeating one asks for this event or the whole series; its repeat rule and colour are kept. Deleting asks first and has no Undo here. A refused write says so and changes nothing. Such an event stays the calendar's: it is no task, no PLAN event, and never pays.

### Events: private additions

Any shown event can carry notes kept only in PokéLife: people (12), related tasks and records (12), a checklist (30 lines), private text (4,000 characters).

- They are never written to the calendar and never reach rewards, WORLD, widgets or reminders.
- If the phone's event disappears, its additions are kept under **Kept notes** until the player deletes them for good. An event the player deletes takes them with it.
- A link to a journal entry or bill shows a label only, never its text or amount.

### Events: tracked days and countdowns

**Tracked days** answer "where was I": a tracker such as Work has a few named states such as Office and WFH, each with a colour and a word. A day's state is the first of:

1. what the player set, for one day or a range;
2. words the player mapped, found in an event's title in a phone calendar PLAN already reads. Two matches leave the day blank and marked;
3. the player's saved places (`FEATURES/PLACES.md`);
4. the weekly pattern;
5. nothing. A blank day is fine and is never chased.

The player is never asked to confirm a day. Past days do not change when the pattern or mapping does, and a tracker says nothing about days before it was made except ones the player sets. The month view shows the chosen tracker's states and counts them, and **Set today** (or the chosen day) sets one day or a run of days.

**Countdowns** have a title, a date, an optional repeat (yearly or every N months) and reminders. They have a page of their own in Events, the next ones also show in the List view, and one of the player's choice can be a home-screen widget (**On the home screen widget** in the countdown; with none chosen it shows the next one). A countdown can also count **days since** a past date, never shown as a streak. Past dates are kept as history. A countdown is not a task and is never overdue.

Neither is written to the phone calendar. Tracking days pays nothing; a countdown's only reward is its Mystery Gift (see Pokémon). GEAR keeps timers; LINK keeps important dates.

### Notes

Notes is to replace the owner's other notes app: quick notes, study reviewers, reference.

- **Links:** a note can link tasks and events (**Link a task or event** in its menu). They show under the words with their day, open on a tap and have **Unlink**. A link shows the record and never copies it; a deleted record's row is gone. Links are not exported.
- **A home screen shortcut, New note,** opens an empty note.
- **Pictures and PDFs** (**Add a picture**, **Add a PDF** in the note's menu): 5 MB each, 30 MB for all notes together; a picture is shrunk to 2048 pixels first. A picture shows in the note, a PDF as a card with its pages and size. Either opens full screen with pinch to zoom, **Remove**, and for a PDF **Previous**, the page number and **Next** (swipe too). Files are sealed with the notes key and never written in the clear.
- **Tables** (**Add a table**): up to 6 columns and 50 rows, the first row the headings, changed in a sheet.
- **Links between notes** (**Link a note**): a line "See also: title" that opens the other note; a deleted note's line says it is gone.
- **Templates:** New from a type also starts a Reviewer (a topic and a tap to reveal question) and a Checklist.
- **Copies:** files go with exports (a `.zip`), saved and off phone backups, and erase. The phone's daily copies do not repeat them: a file taken out of every note stays on the phone 35 days, so restoring one of those copies still finds it.
- **A note:** optional title (120 characters), body (200,000), one folder, tags, a pin, a type.
- **Types that do something:** **Plain** (no label shown), **Reviewer** (the only one with Study and quizzes), **Checklist** (shows how many lines are ticked) and **Reference**. The type shows on the note's row, and the menu filters by it. A note without a chosen type is a Reviewer when it has a quiz or a hidden answer, else Plain.
- **Types with their own lines,** above the words, each optional: **Certification** (status: Planned, Studying, Booked, Passed, Not passed; exam date; expires), **Subscription** (renews on; every: Once, Month, 3 months, Year; cancel at; no amounts, money stays in MINT), **Book or course** (status: To start, In progress, Finished; progress; finished on) and **Meeting** (date; with; a new one starts with a Follow ups check list). **New from a type** in the Notes menu starts one; **New note** stays a blank note. A note changed to another type keeps what was filled in, hidden.
- **A countdown from a date line:** off by default, on exam date, expires, renews on and a meeting's date. It takes the note's title (else the type's name, never its words) into Countdowns, which are not sealed, and the switch says so. A subscription's repeats. It follows the note, and ends when switched off, the date is cleared, the type changes, it is deleted in Countdowns, or the note is deleted for good.
- **Written visually, stored as Markdown.** The player never has to see the symbols. Headings, bold, italic, lists, check lines and hidden answers. No text colours, highlighting, handwriting or drawing. Markdown the editor does not know is kept unchanged.
- **Files are first-class.** Import `.md`, `.txt`, a `.json` quiz or a `.zip`, by picker or Android Share. A known note asks Replace or Keep both. Export one note as `.md` or all as a `.zip`. The format is in `FEATURES/NOTES_FORMAT.md`.
- **No AI call.** Outside agents write files; the app reads, shows, quizzes and gives them back. **Copy format for AI** copies the format for them.
- **Full screen,** over the app's tabs. The list has a search field, the folders in one row, then rows: pinned first, each with its title, first line, date and folder. **New note** is the key at the foot. The rest is in the menu. **Reading and writing are one page** with no Edit key: a tap on the text starts writing, while check boxes and hidden answers still react to their own tap. All formats sit in one row of small signs above the keyboard, with none behind a second tap. A Reviewer has a **Study** key.
- **Quiz questions are changed, added and deleted in the app,** in every kind: one or more right answers, true or false, typed, matching. Files still import as before.
- **Quiz:** one question at a time, lettered answers, the right one marked and explained, then the score and the missed ones again. **Previous** and **Next** move between questions, and a question can be skipped. **Overview** shows the current status, a key for every question's number to jump to it, and all answered questions with your answer. Questions left open count as missed when the quiz is finished. With Show each answer off, nothing is marked and answers can change until the end. The same questions work as flashcards, with the same keys. **No result is ever kept.**
- Archive, and a Trash that is emptied only by the player.
- A check line in a note is not a task. A link shows another record and never copies it. HEAL and MINT data is never copied into a note.

### Settings

One Plan settings page, by domain:

| Group | Holds |
|---|---|
| Lists | Make, edit, archive, delete |
| Rewards | What finished tasks pay most in |
| Events | Phone calendars shown, calendar sync, which modules' entries appear |
| Notes | Sort by |
| Quizzes | Questions in a run (all, 5, 10, 20), shuffle questions, shuffle choices, show each answer, ask AI for multiple choice only |
| Old goals | Copies saved goals into one note, while an old save still holds any |

Focus has no settings: it remembers the last session. The week's first day is an app-wide setting. Reminder switches are in Me.

### Reminders

The engine, quiet hours, permissions and delivery are in `ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md`. PLAN never runs its own. What is PLAN's:

- **Tasks:** up to three reminders before the time (at the time, up to a week ahead), or one **nudge** at a date and time with no due date. A nudge shows on Today, never makes the task overdue, and clears when the task is done.
- **Events:** one reminder, for every occurrence. A whole-day event counts from 09:00. Quiet hours move it later, or drop it if the event has begun.
- A finished, archived, deleted or moved record updates or cancels its reminder. A button on a notification checks the record still stands before acting.
- Focus says when it is running and when it ends, so other reminders can wait. It can alert at the halfway point (sessions of 15 minutes or more) and at the end.
- All of a task's reminder choices open from its one Reminder line.
- **Repeat until answered** is a choice for each task, off unless the player turns it on. The **evening reminder** is off by default and never mentions a streak or a count. It fires when something is still due today, streak or not.

### Pokémon

What every life module promises is in `FEATURES/POKEMON_ECOSYSTEM.md`, "What every module promises", with the method table. Amounts are in `docs/economy.md`. Only PLAN's own rules are here:

- **Focus Egg:** a completed session of 5 minutes or more. A cut-short session, a pause or a cancel gives no egg.
- **Task Egg:** finished tasks fill a meter by difficulty; the rest carries over.
- **Mystery Gift:** a one-off PLAN event or countdown made before its day brings a gift that waits. Repeating ones, days since and phone-calendar events bring none.
- **Reward choice:** Exp (the default), Egg or Items, chosen once in Settings for all tasks. The last two trade half the candy for faster eggs or more items. Poké and trainer points never change. It is read when the task is ticked.
- **Event companion:** a Pokémon of the PLAN party can go along to a timed event and gains exp when it ends, once per occurrence, with no tap. It must have been set, and the event last edited, before that end, and it must be in the party then and able to gain exp. Whole-day events pay nothing. With the app closed, the last two days are still paid. Undoing a change to events never makes one pay again.
- **Notes and quizzes:** the first writing in a note (20 characters or an attachment) pay the flat record reward **once for each note**, and a finished quiz (5 answers, any score) pays it **once a day for each quiz**. There is no overall limit. A note from before this rule pays once when 20 more characters are typed in it. Import, restore and undo never pay.
- Planning, editing, sorting and viewing never pay.

### Privacy

- A reward event carries an id, a kind and a time. Never a title, note, list name or event text.
- Notes, their attachments and every copy in a backup are sealed like HEAL and MINT, with a key of their own. If the key fails, Notes shows nothing and writes nothing. Search reads them in memory only, and note text is never logged.
- Notes are part of the passphrase backup, so a lost phone does not lose them. A Markdown export is readable by anyone and says so first.

## As built

Checked line by line at 0.389.0, and corrected where the code had moved on at 0.525.0. None of this file is confirmed on a phone.

- **Lists:** each has a colour and an icon, and a new one can start from an example.
- **Events:** a colour of their own. A repeat ends on a day or never.
- **Repeats:** a monthly task can fall on the last day of the month.
- **Day view:** a placed task can be made shorter or longer, or lose its time.
- The **Menu** key lists Today, Tasks, Events, Notes, Settings. The module page has no events or notes of its own, and also carries the Quick fill entry (open tasks of the next 7 days with no estimate). A card pays what a MINT card does (1 candy, 10 Poké, 2 points, lead friendship), once for each task.
- Goals are gone from every screen. Saved ones stay in the save and its backups; an old link to one shows its name and opens nothing. Old habits and frequency targets were turned into repeating tasks, paying nothing.
- A session is at most 180 minutes. At most three allowed apps. Suggest times offers at most six at once. A checklist resets never, every day or every week.
- Calendar sync and direct editing were tested against a stand-in only. Untested on a real phone: whole-day repeats with skipped days, how Google treats edited single days, and a calendar account that is removed and added again (additions then show as kept and cannot be re-attached).
- **Adding to a note** that has already paid pays nothing.
- **Notes settings:** Sort by, which is also in the list's Menu.
- **A note's page** still shows some Markdown signs: `_italic_`, `~~strike~~`, links, inline code, `>`, `---` and tables. A hidden answer turned back into a normal line keeps its answer below. Unsaved text of a quiz question is kept until the app closes.
- Note import takes files up to 5 MB and 500 files in a `.zip`.

## Decided, not built

| Work | Backlog |
|---|---|
| Links from a note to records other than tasks and events | REP-153 |
| CARE routines shown as CARE's own entries in the calendar, if switched on | REP-266 |
| **PokéLife Calendar** and **PokéLife Notes** each have their own app icon and card in the app switcher, like the camera. Same data and rewards as PLAN (owner, 25 December 2026) | REP-305 |
| The evening reminder without the streak condition | REP-315 |

## Ideas

- An extension most often meets these rules: no copies of another module's record, strict Focus, one synced calendar, nothing kept about quiz results, no AI call.
