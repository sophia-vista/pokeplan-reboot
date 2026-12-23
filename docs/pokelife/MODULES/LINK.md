# LINK

## Purpose

LINK is a private personal archive: the player, their people, how those people are connected, and the history they share. It keeps contact details, notes, memories with photos, life chapters, important dates and follow-ups in one calm place on the phone.

**Core principle:** remember what matters. Looking back must be easier than keeping up. The people in the player's life are never gamified.

LINK is not:

- a messaging, calling, email or social app, or a CRM;
- a measure of how close, popular or responsive anyone is;
- a tracker of locations, calls, messages or social media;
- a second calendar, task manager, reminder engine, cloud drive or photo editor;
- a place for passwords or payment details.

## Rules

### The archive never nags

- Recording is optional. No entry is late, and nothing decays while the player is away.
- No streaks, no daily logging, no missed-day penalty, no "keep in touch every N weeks".
- Never show relationship health, contact frequency, response time, "days since" counts, meters, hearts, scores, leaderboards or urgency colours.
- Never infer a relationship, trait or identity from names, contacts, photos or messages. No face recognition and no automatic tagging or categories.
- PokéLife never contacts, notifies or messages anyone. It may only open the phone's own app when the player taps a key.
- LINK works fully with every Pokémon reward off, and without contacts permission.

### Domains

LINK has three domains: **People**, **Memories** and **Reminders**. They read one archive: a memory belongs to people and chapters, and a person's page gathers their memories, photos, dates and follow-ups by association, never by copying.

### Today screen

- The order of the parts is the shared one (`../FEATURES/DESIGN_SYSTEM.md`, "Moving around").
- "Today from each domain" shows only what needs attention: follow-ups due now, dates coming soon, and memories from this calendar day in earlier years. With none of these, one quiet line says so.
- The box of recently added people and memories lists what the player added. It is not a score, and the Me card is left out.
- Quick actions: memory, person, to do. A date is added from Reminders.

**How the pages look** (built)

- **Today** follows the shared order: the scene with one line for Pokémon Snap, a memory from this day in an earlier year with its picture, what is coming up, Quick fill as one line, the keys Memory, Person and To do, then the party. Recently added things are not on it; they are in People and Memories.
- **People** in their groups, each with a Pokémon portrait and when you last met.
- **A person** is one page of lines without boxes: portrait and name, the keys Memory, Call and Message, birthday, last met, what is to do, a strip of photos, then a line each for likes and answers, personality and stars, notes, connections and Friend Safari.
- **Memories** in months with large pictures.
- **Reminders** is one list: to do first, then dates by month, then passed and archived dates. Finished ones open from a **Done** line. On screen a follow-up is called **To do**.
- Scenes: Beau Plains for Today, the town square for People, a sunset for Memories, Pelipper's post office for Reminders. They show once LINK has a lead Pokémon.

**Search** covers people, notes, slambook answers, connections, memories, chapters, photo captions, dates and follow-ups. Results are grouped by kind, show a line of context and open the exact record. Filters: kind, category, person, chapter, year, and open or done. Search works offline and respects the module's lock.

**The other pages** (built)

- **A chapter** opens like an album: a cover picture, its years, the people in it, then its memories by year.
- **Search** is one field over everything, with results grouped by kind and the match marked. Filters are behind one key.
- **Slambook answers** are a list that reads as answers, with one key for the next question. No count of what is missing.
- **Question sets:** General, Family, Friends and Work, plus sets the player makes. A person gets the set picked on their answers page, else the player's own set named like their category (so older School, Services or Colleagues sets still apply), else Family, Friends or Work (Colleagues too) from the category, else General. No answer is ever removed with a set or a question.
- **Stars and personality** share one page, a line for each.
- **Contacts to import** are in two groups, new ones and possible doubles, each with a tick. People already in LINK are one line; what differs is shown after.

### People

| Topic | Rule |
|---|---|
| Person | Only a name is needed. Everything else is optional: preferred name, phone, email, organization, role, address, category, groups, tags, pin |
| Main category | At most one, from Family, Friends, Colleagues, Work, School, Services. The player cannot make new ones. A word already on an old record stays |
| Groups | The player's own, or brought in from the phone's contact groups when ticked. A person can be in any number. The player renames, orders and deletes them; deleting a group deletes nobody |
| Sorting | By group (the start), by name, recently updated, or My order. Under By group each person appears once, under their first group, with "No group" last. My order is only the player's arrangement. Never rank by importance |
| Pin | A convenience for finding someone, not a rating |
| Duplicates | Possible matches are suggested. Nothing is merged silently |
| Notes | Free text with a date, no type or form to fill in. Never in a notification or a reward |
| Connections | A word between two people, shown on both pages, with no direction. Several different words are allowed for one pair, the same word only once. Added by hand only |
| Address | A tap opens it in Google Maps. No geocoding, no stored coordinates, no map in LINK |
| Picture | A Pokémon the player picks. Cosmetic only |

**Me.** One person is the player, pinned first in every sort. It is an ordinary person that can be deleted, exported and erased. Making it pays nothing. It cannot be archived.

**Archiving** puts a person away without deleting anything. They leave the People list, the pickers and **Coming up**, and their reminders stop. A shared date goes quiet only when everyone it names is archived. Search still finds them and memories still name them.

**Deleting a person** asks what to do with their dates and follow-ups. Their notes and connections go. Their memories stay, without them. A shared anniversary stays with the other person.

**Last met** is the day of the latest memory with that person that has a full date. It is shown as a fact and never triggers anything.

**Slambook profile.** All of it is optional, private and typed by the player.

- **About:** socials, likes, dislikes and answers to classic questions. Each category has its own question set, with a general set for no category. The player can add, hide and reorder questions per set. Changing a set never deletes an answer and changes no other set.
- **Mind:** results of tests taken elsewhere (MBTI, Enneagram, love languages, attachment, DISC, Big Five), each with a plain reading. LINK offers no test.
- **Stars:** worked out on the phone from the Birthday date plus an optional birth time, UTC offset and place: a Western chart, the Chinese zodiac, Four Pillars, Kua number and Life Path. Only what the player typed is stored. What is not known is said, not guessed: a body that changes sign that day reads "A or B", no birth year means the sun sign only, and Chinese readings stop outside 1902 to 2098.
- Every reading carries a visible line that it is for fun. Readings never score, compare or judge anyone, and never reach a notification, a search ranking or a reward.

### Memories

**A memory** is one event, trip, milestone or everyday moment.

- A title, a note, a date or a photo is enough on its own. A place or a time alone is not. An untitled memory is named by its note's first line, else its date.
- The date is as exact as the player knows: a year, a month or a day, or nothing, with an "Around then" mark. A month needs its year and a day needs its month. A blank date is unknown, never guessed.
- It can name any number of people (Me too) and any number of chapters.
- It opens on a page to read first, with editing one key away.

**A chapter** (an era in the code) is a stretch of life the player names, such as a school period. It needs a title. Its start and end use the same flexible dates, either end may be open, and chapters may overlap. Chapters are never inferred. Deleting one never deletes a memory, and deleting a memory never deletes a chapter.

**Photos**

| Topic | Rule |
|---|---|
| Limits | Up to 9 a memory. PNG, JPEG or WebP, reduced to fit 1,400,000 base64 characters. Captions up to 200 characters |
| Sources | The Android photo picker (several at once), the system file picker, one frame from a video. No storage or media permission |
| Video | Only the chosen frame is kept, never the video |
| Saving | Added and removed photos, captions, tags and the cover wait in the form. Save writes everything at once or nothing; Cancel drops it |
| Who is in it | Ticked by hand from the memory's own people. Once any photo of a memory is tagged, only the tagged ones show on a person's page; with no tags they all do |
| Cover | The player may choose one. Otherwise the first photo stands for the memory |
| Turning | A photo keeps its turn. The stored image is never changed |
| Deleting | Deleting a memory deletes its photos. |

**Browsing.** One set of records, three views: **Timeline** (newest first by year, unknown years last, with search and filters), **Chapters** and **Gallery** (2 to 6 columns, titles on or off, by memory date or date added). The gallery remembers its last view.

**On this day** and looking back use only the player's own records. LINK suggests nothing from outside and ranks no memory.

### Reminders

One place for dates, follow-ups and what is coming.

**Dates**

- A birthday, anniversary, milestone or other date: a title, a day and a month. The year is optional for a yearly date and needed for a one-time date. A person and a note are optional.
- 29 February is observed on 28 February in a year without one.
- A person has one birthday. If several exist, the one that knows its year stays (else the oldest) and takes over a missing reminder and note.
- A couple (two people connected as Partner, Spouse, Husband or Wife) shares one anniversary: one record on both pages, with one reminder. When two people become partners, matching anniversaries merge and differing ones are left for the player. Someone with several partners picks one.

**Follow-ups**

- A light note of something to do or come back to. Only a title is needed. A person, a day and a note are optional.
- It is open, done or cancelled, and can be reopened. A late one reads "Due since" and the day, with no shame, escalation or penalty.
- LINK never creates one by itself.
- The player can turn it into a PLAN task. PLAN then owns the task, its reminder and its one reward. LINK shows its state and cannot finish or cancel it. Unlinking leaves a normal PLAN task, and deleting either side never silently deletes the other. A follow-up once handed over never pays in LINK.

**Coming up** on Today shows the to dos due now and the dates of the next 14 days *(tune)*, each with who it is about. A follow-up that is a PLAN task is PLAN's to show.

**Being reminded**

- `../ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md` owns scheduling, quiet hours and delivery. LINK only says which records want a reminder.
- Everything is off until the player asks. Choosing a reminder on a date, or in a contacts import, turns LINK's reminders on.
- A date can remind on the day or 1, 3 or 7 days before. A follow-up reminds on its day. Each is one nudge.
- The text is "You have an upcoming reminder" unless the player turns on names. The lock screen always shows the general text.
- Dismissing a reminder changes no record and costs nothing.

### Contacts

**Contacts import** is optional and Android only.

- The permission is asked for only when the player chooses to import, after saying what is read. Refusing it leaves everything else working.
- The player picks who to import, nobody is picked beforehand, and matches are shown before anything is written.
- Import never replaces what is there unless the player picks it on the changes page (see "As built"). Imported people remember their source, so importing again adds nobody twice.
- No background sync, upload or lookup. Taking the permission away deletes nothing.
- Never ask for call logs, messages, notifications, accessibility, location or social accounts for LINK.

Any other outside connection needs a privacy review and the owner's agreement first.

### Links with other modules

| Module | What may be linked | Limit |
|---|---|---|
| PLAN | LINK dates and dated follow-ups show in PLAN's calendar, read-only. Up to 12 people can be tied to an event. A memory can be saved from an event or attached to one | LINK never creates or edits an event. The memory and the event live separately. A private phone event's location is never copied |
| CARE | A memory and a journal entry | Shown as "Journal entry" and its date, never its text or mood |
| HEAL | A memory and an activity | Shown as "Activity" and its day, never its details |
| MINT, BASE | A memory and a bill or a chore | A label only |

A link is an id, never a copy. Linking pays nothing. The shared rules are in `../ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md`.

### Settings

LINK Settings holds the options of its domains (the slambook question sets), the contacts import. Reminders, reward switches, locks, export and erase belong in Me.

**Check my archive** looks for links to records that are gone, reading ids only. The repair drops dead links in one step with Undo. It keeps every photo, moving lost ones into "Recovered photos" memories. Repeated ids are reported, never changed.

### Pokémon

The shared rules are in `../FEATURES/POKEMON_ECOSYSTEM.md`: "What every module promises" and the method table. Amounts are in `docs/economy.md`. What is special to LINK:

- **The boundary.** A reward is for the player's own act of recording or finishing something. It is never for a person, a relationship, how often anyone is contacted or how it went. It must not encourage needless contact or made-up follow-ups.
- **What never pays:** importing people, editing, tagging, pinning, browsing, photos added later, linking, cancelling, rescheduling and reopening. A new record that earns nothing else pays the flat kept-record reward once.
- **What leaves LINK** for a reward is only an opaque id and reference, the kind of event, the time and the policy version. The Safari also sends a capped count of people.

| Feature | Method | How it works |
|---|---|---|
| Memories | Pokémon Snap | Every 2 new memories *(tune)* give photos of three Pokémon; the player keeps one |
| Finished follow-ups | Delibird mail | 3 finished follow-ups *(tune)* bring a Pokémon. Delibird carries it in |
| People | Friend Safari | Below |
| People | Person teams | Below |

**Memory rewards.** A new memory pays once, on its first save from the form, with no gate and no daily cap. The amount depends on how many of five details it holds: a full date, a place, a person, a note of 40 characters or more, a photo. The steps are 0 to 1, 2 to 3, and 4 to 5. The wording is never judged.

**Friend Safari.** Every person, Me included, has a small pool of Pokémon that only their page opens.

- The person's opaque id decides the pool. No name, birthday or other detail is read.
- A pool has 2 places, plus one for every 6 people in LINK, up to 5. Me does not count, and the count stops at 20 people *(tune)*. New people add places and never reshuffle old ones.
- It opens once the card holds 3 *(tune)* of six details: a way to reach them, an organization or role, a category or tag, a date, a note, a memory.
- A visit is free, asks first, and catches one Pokémon directly. One visit per person a day, with no daily total. A species not caught yet is six times as likely.
- It pays the Pokémon and any new-species candy, nothing else. It has its own switch and is off when LINK's rewards are off.
- A Safari backdrop uses real game art, from any Pokémon game.

**Person teams.** Each person but Me can keep up to six owned Pokémon. Me's team is LINK's own party, not a second one.

- A team is filled from the PC box, one place for each Pokémon. It helps no rewards.
- A person's page keeps the Pokémon apart from the records: a bar pinned to the foot with the six places and Safari.
- Each member gains 8 experience a day, plus 20 when a new memory names that person and 80 on a milestone date of theirs, up to 160 a week. The days count whether or not LINK is opened.
- Nothing decays and nothing is lost by doing nothing. Days before the team existed pay nothing.
- Removing a person, or erasing people, sends their team to the PC box.
- With LINK's rewards off, a team stays and does not grow.

Pokémon art stays with the today scene, the party, chosen pictures and these moments. Contacts are never presented as Pokémon.

### Dates outside the app

Both are off until added by the player, and are read from the phone only.

- **Dates widget** (Android): counts by default ("Today: 1 date"), first names only when turned on in LINK Settings.
- **Coming up** (launcher): the next dates, first names only.
- While LINK is locked, both say "Locked. Tap to open Link" and read nothing.

### Privacy and data

- Records live on the phone. No account, sync, advertising or telemetry holds LINK data. LINK reads nothing from the network.
- Names, contact details, notes, memory text, captions, photos and photo paths never reach logs, crash reports, WORLD, rewards or another module, beyond the labels and links allowed above.
- Export covers everything or one kind: people with their notes, groups and connections; dates; follow-ups; memories with chapters and photos.
- Erase works by the same kinds. Erasing people keeps their dates, follow-ups and memories, with nobody named on them.
- Erasing LINK never deletes PLAN tasks, other modules' records or Pokémon.
- A photo's image is a file in the app's private storage, apart from its record. Backups and exports carry the image inside them. Removed images stay on the phone long enough for Undo; erasing removes them at once.

## As built

**Small parts the rules above do not name**

- **Write about this** on a follow-up or a memory starts a journal entry in CARE.
- **Gallery order** can be turned around.
- **Birthplace** is picked from a list or typed as latitude and longitude.
Checked in the code and in desktop pictures (REP-201). Not looked at on a phone.

- **Today** covers 14 days of dates. Places open from the **Menu** key.
- **A person's page** also lists their dates and open to dos. Likes, stars, notes, to dos, connections, memories and Friend Safari open as their own pages. Phone, email, address, tags, a **To dos** key, **Plan a catch-up** (starts a PLAN event) and the combined timeline sit under **More**.
- **Search** on People and Memories is the word on the first heading. On Memories it also brings out the year keys.
- Pages with a scene of their own leave the lead's name plate off.
- **Reminders:** a to do has a day but no time. Its reminder choice appears only once LINK's reminders are on.
- **Settings** holds Link's own options and three lines that lead to Me for notifications, rewards and the lock. Export and erase are on Me, Backups. The contacts import sits in People under **More**.
- **Contacts import** reads names, phones, emails, companies and birthdays, and keeps every number and email (one main, up to four others).
- **A second import** shows what differs, person by person. A blank in LINK is filled unless unticked; where LINK already has a value it stays picked until the player picks the contact's. A further number or email is added only when ticked. A birthday LINK holds is left alone. Nothing is written without Save.
- **Phone groups** come in only when the player ticks it on import (off at the start). A LINK group with the same name is reused; nobody is taken out of a group.
- **Several numbers and emails.** Call, Message and Email use the main one. Others are under More, each number with its own Call key, and are added, removed or made main in the edit form.
- **People on an event's row** (day, week, month list and Home's coming days) read "with Ana, Ben and 2 more", first names, in the app only. Nothing shows while LINK is locked, and nothing reaches the phone's calendar or the launcher widget.
- **Search** reads everything on each keystroke, with no index: 12 to 29 ms on a desktop with 500 people and 5,000 memories (REP-089). Not timed on a phone.
- **Quick fill** offers, for a person who is missing it: a group (Family, Friends, Work and the player's own), a birthday, a phone or email. At most 30 cards at a time. A person pays once (1 candy, 10 Poké, 2 points, lead +1), with no daily limit, and only while "Find Pokémon from finished records" is on. A birthday given on a card pays nothing extra as a new date.
- **Sealing (REP-043).** Every LINK record and photo file is sealed on the phone with LINK's own Keystore key; existing ones are sealed once, at the first start of the update. Without the key LINK shows as locked. A copy you save or send off the phone carries LINK only sealed, so it opens on another phone only with the passphrase. LINK's own export stays a readable file.

## Decided, not built

| Item | What to build | Backlog |
|---|---|---|
| One home per setting | Built: reminders, reward switches, export and erase are in Me. Imports and connections sit in LINK Settings | REP-162 |

Long lists show a page at a time with Show more: people, the timeline, the gallery, done to dos, a person's history and search results.

## Ideas

- **Open question:** should very old notes and memories ever be rolled up to save space? It would delete data, so nothing is done (REP-132).
- An extension may bend the domain list or the sources of photos and people. It should not bend "never nags" or "never infers", which are the reason LINK exists.
