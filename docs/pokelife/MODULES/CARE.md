# CARE

## Purpose

CARE is a private place for self-care routines, calm and coping tools, and writing about a day. It is useful with no Pokémon rewards and with any part of it left unused.

It is not a performance system, a diagnosis, therapy or a crisis service, and it never replaces professional help.

## Rules

### Tone

- No streak, quota, penalty, overdue mark or shame. A quiet day reads as a quiet day.
- No page asks for a mood, a feeling or a reason before it helps.
- Progress is said quietly ("2 done today"), never as a score or a percentage.

### Boundaries

| Record | Owner |
|---|---|
| Self-care routines, moods, urges, journal, skills practised | CARE |
| Tasks, events and other habits | PLAN |
| Workouts, sleep, medicine, body measures | HEAL. A stretch in a routine is not an activity unless the player logs it there |
| Household chores | BASE |
| Memories with people | LINK. **Make it a memory** copies nothing until the player saves the memory |

### Today

The order of the screen is in `../FEATURES/DESIGN_SYSTEM.md`, "Moving around". CARE's Today holds the next useful action, today's routines with quiet progress. Today asks no mood question (owner). Its scene comes first, then the routines, without a Skip key on the row. Quick actions are Calm and Write. On first use the only invitation is **Add a routine**.

### Routines

- Add, edit, skip, archive, restore and delete. Yesterday can still be ticked. A tick can be undone.
- A routine has a name, the days it is for and, if wanted, a time. A reminder is optional and set per routine.
- A missed day is not shown as a failure and changes nothing.
- **History** is inside the routine: a month at a time with the days done marked. Other days are plain, with no streak or percentage.
- The first routine form offers water, stretch, walk and wind down as keys that fill the name. Nothing is added until Save.
- **Skip** is inside the routine, not on its row.
- **Steps, if wanted.** A routine can have steps, gone through one by one, with a timer only on the steps the player chooses. Up to 12 steps, a timer of 1 to 60 minutes. **Done** on the last step ticks the routine; leaving early changes nothing. Editing the steps never unticks a day.
- **The routine editor** is one page in the shared form style: name, time, seven day keys in one row, steps, Save at the bottom. With no routine yet, the same form is already on the Routines page.

### Calm

- **Breathing break:** one to two minutes of paced breathing. Leaving early costs nothing. The rest of the page is hidden while a break runs.
- **Skills:** a library of DBT skills by group (mindfulness, distress tolerance, emotion regulation and the others). A skill is a guided walk: what it is for and its source page, then one step a page, with an optional prompt. The last page has **I practised this**. The paced breathing skill leads to the breathing break.
- The source is Linehan's DBT Skills Training Handouts and Worksheets, second edition, told in our own words.
- **Grounding** is its own group with two walks, 5-4-3-2-1 and a body scan. They are common exercises, not from those handouts, and each says so. They count and pay as any other skill.
- **Vibrate on each breath** (CARE Settings, off at first): one tick to breathe in, two to breathe out, for eyes closed. The screen stays on for the break. The app's vibration switch still applies.
- Text typed into a prompt stays on that page. It is never saved, logged, exported or sent.
- A step that carries a health risk says so on the step. Cold water (TIPP): skip it with a heart condition or a medicine that slows the heart, and ask a doctor first.

**How they look.** A breathing break (in for 4, out for 6) shows only the scene, a pixel circle that grows and shrinks with the breath, the breath in words and what is left, with **End** at the foot (owner, 23 December 2026). A skill shows one step on a page, with a bar for progress and Back and Next at the foot.

### Dream

Dream is where the player writes. It keeps its name: writing opens onto the Dream World, where dreaming Pokémon come.

- **It opens on the days,** newest first, under the scene. **Write** and **Check in** are pages of their own. A day opens its own page, where its check-in and entries are edited or deleted.
- **Check in** has one tap for each feeling, 0 to 5 (the chosen one tapped again clears it), then rows for Urges, Skills used, Tags and writing. Everything can be left out, and it saves by itself. A check-in with nothing left in it is not kept.
- **Mood** is saved from the mood widget only. Days that have one show it in Dream, History and Trends.
- Text saves a journal entry. Only a mood, rating, skill or tag makes that day's check-in (the Diary Card). Writing alone never makes one. Tags picked on Check in are kept with the card, sealed with it; tags on an entry stay with the entry.
- "Not logged today" shows only while the day has neither an entry nor a card.
- Earlier entries and cards can be searched, edited, deleted and exported.
- **Tags:** the six given ones and the player's own, added where tags are picked and removed there. The days can be filtered by one tag.
- **Tags and mood** (in Trends): a tag shows once 5 days of the month have both the tag and a mood, with the middle mood of those days. No advice, no ranking by mood.
- **History:** a page in CARE's menu, a month at a time, each day with its routines, breaks, entries and mood. **Export journal as text** warns first that the file is not locked.
- The player chooses which urges to track.
- Home offers **Check in** while today has no card.
- **A daily check-in reminder,** off at first, with its time set in Me. It has its own switch, says nothing about a mood, has no Done key, and is not sent on a day that already has a card or an entry.
- **A mood widget** on the phone's home screen has the five words. One tap saves today's mood; it then says only "Saved today", never which. A day that has a mood is not written over. Without the phone's key it writes nothing and opens the app.
- **Trends are in Me, not here.** They open on a month coloured by mood, then one line each for routines, calm, journal, and feelings and urges. Each line says its figure for that month and opens to more. The year of moods is in Me, Stats, Look back. CARE's screen lock covers both.

### The scenes

- **Dream's scene is Mist Rise Forest,** a glowing stump in the mist, with the lead asleep and only its dreaming Pokémon around it.
- **The hot spring belongs to Calm,** in the Mystery Dungeon version. Every module's scene is in `../FEATURES/DESIGN_SYSTEM.md`, "Moving around". Visitors and Care Play live there. CARE's Today stands in Healing Forest with the lead alone.

In Dream the lead sleeps, with a dreaming Pokémon when one has come. At the hot spring the lead and up to four visitors are awake and soak waist-deep in the game's own ripples, with the pool seen whole or nearly so (owner, 23 December 2026). Both scenes follow these rules:

- It is calm: nobody roams, nothing scrolls, nothing is needed, nothing decays.
- A tap gets a small reaction. A long press or **Details** opens that Pokémon's panel. A sleeper that is tapped wakes for a moment.
- Reduce motion stops the animation and keeps every function.

### Care Play

Care Play is a short game with any owned Pokémon. It does not change the party.

- Six activities of 30 to 90 seconds. None can be failed and each can be left at any time. The player picks a Pokémon from suggestions or the full list, or takes **Surprise me**.
- Each Pokémon has a favourite kind of care and a second one it likes. The player finds them by playing.
- The first time with each Pokémon on a day pays. More play is unlimited and pays nothing. There is no quota.

### Visitors

Wild Pokémon come to the scene, and spending time with one can make it a friend.

- **Looks:** a visitor of a species with cosmetic forms shows one, taken from the visit itself, and keeps it if it joins.
- **Arrival:** one a day, a second on 35% of days, two on the very first visit. Up to three missed days are caught up. Four stand in the scene and six more wait; then arrivals pause. A visitor never leaves on its own, is never replaced, and no species is there twice.
- **Warmth:** 16 makes a friend, usually over about two visits. In one visit each of the five kinds of care counts once: 2 for its favourite, 1 for the others. The spot it likes to be petted and a small moment noticed add 1 each. Its favourite berry adds 4, once.
- A visitor rests three hours between visits that count. Warmth never falls or resets.
- Sending one away asks once. The last twenty can be brought back.
- **A new friend** gives no egg (owner, 23 December 2026). One time in ten the visitor itself joins, with high friendship. Otherwise it stays a friend who may drop by.
- **Reunions:** a friend from before may drop by (a 20% chance a day, and not again within three days). It takes no visitor's place and pays nothing. It stands in the scene and waits for **Say hello**.
- **Speaker box:** what a visitor does or says is shown in a box under the scene, with its name.
- **Notebook:** from Visitors. A page per species that has visited: friend or visiting, the care it likes best, its pet spot and its berry, each a question mark until found. No counts and no completion bar.

### Settings

CARE's Settings holds what belongs to CARE alone: the breathing vibration and the urges tracked, with links to what Me holds. Reminders, Pokémon rewards, the lock, export and erase are in Me (`../FEATURES/DESIGN_SYSTEM.md`, "Moving around").

### Pokémon

`../FEATURES/POKEMON_ECOSYSTEM.md`, "What every module promises", holds for CARE. Of its own:

- Routines spread honey for the **Honey Tree**: three routines and a Pokémon is there 10 to 60 minutes later.
- A routine, a break of a minute or more, and a skill (each skill once a day) pay. So does care done on 4 days of one week. Amounts are in `../../economy.md`.
- **Hot spring:** three paid breaks or skills bring a Pokémon into the spring. **Meet** takes it in.
- **Dream World:** writing on three days (a journal entry or a check-in; a day counts once) brings a dreaming Pokémon to the Dream scene. **Befriend** takes it in. What was written is never read.
- Today keeps the Honey Tree line. A Pokémon waiting at the spring or in the dream adds one line there.
- A day's Diary Card, or a journal entry, pays the flat record reward once, for existing. Nothing written, rated or chosen is read.

### Privacy

- Diary Cards, journal entries and an unfinished entry are sealed with the phone's key. Without the key, CARE shows none of them and writes none of them. It never falls back to writing them open.
- Nothing from them reaches WORLD, the launcher, another module, a reward, a log or a notification.
- A notification for CARE is neutral: it names no mood, urge or text.

## As built

- **Journal prompts:** a question to write about, with Another question and Not this. Kept, but behind one small key, so the page stays empty for writing (REP-177).
- **Tracked urges** on the diary card can be added and stopped.
- **Care trends in Me:** the month of moods, and each feeling or urge week by week.
- The three domains Routines, Calm and Dream each have their own page, with everything above unless listed below.
- For seven days after a paid break, a routine or a skill, arriving visitors lean toward certain types (Water and Fairy, Normal, Grass; half as likely again). The player is not told (owner, 22 December 2026).
- Everything CARE stores is sealed with the phone's key: routines and the days ticked, breaks, skills, visitors and settings too. Without the key CARE shows nothing of its own and writes nothing.

## Decided, not built

Nothing.

## Ideas

- Decorating the Dream scene.
- Cooking for the Care party (Poffins or Pokéblocks), one moment and no hunger.

An extension may bend the scene, the visitors and what a skill looks like. It may not bend Tone or Privacy without the owner.
