# PokéLife: integrations and privacy

## Purpose

How PokéLife reminds, asks for permissions, reads from other apps and services, joins its own modules, and keeps private things private. Modules own what their records mean; `DATA_AND_MIGRATIONS.md` owns storage, sealing, backup and restore; `docs/economy.md` owns every amount.

## Rules

### Principles

1. **Local first.** The only copy that leaves by itself is the encrypted safety copy to the player's own cloud, once set up. No PokéLife account, server, sync, telemetry, analytics, ads or tracking SDK.
2. **Every connection is optional and opt-in**, off until the player turns it on, and revocable. Manual use stays complete when a connection is missing, denied, offline or gone. No preselected opt-ins for sensitive data.
3. **HEAL and MINT are sealed** (AES-256-GCM, Android Keystore), and so is every copy of them. They are never written unsealed, never logged, and their content never reaches another module, a notification, a reward, WORLD or the launcher. The narrow exceptions are written down here: labels (Links between modules), the Mint widgets (Privacy by module) and the opt-in screenshot reader (AI).
4. **Private content never decides anything in the game**: not which Pokémon, rarity, reward, evolution or story.
5. **Nothing private leaves its module or the phone** without a documented purpose the player agreed to.
6. **Never collect** bank passwords, app PINs, CVVs, OTPs, recovery codes, session cookies, health credentials or unrelated notifications.
7. **No private APIs, undocumented endpoints, login scraping or protocol reverse engineering.** The on-phone readers under Screen and message reading are the only automation allowed.
8. **Fail closed.** A failure stops outside access and never damages or rolls back saved records.
9. **Say what is true.** Show the source, freshness and limits of outside data. Never call old data live, or show something as connected because an SDK or account exists.

### Permissions

- Ask only when the player uses the feature, never in a batch at onboarding. First say what is read or written and what still works without it.
- Ask for the narrowest access. Check it again on return and before each use.
- After a refusal, stop, keep local data, do not nag, and offer the phone's settings screen where that is the only way back.
- Every manifest permission has a built feature behind it. Remove unused ones. Hardware features stay optional.

### Connections

- Each connection is one of: **official provider API**, **Android platform API**, **user-assisted import**, or **unsupported / unverified**. The last kind is never advertised, and core features never depend on it.
- Access to one kind of record does not imply access to others. A developer portal, sandbox, payment or merchant API is not proof that a personal account can be read.
- Each connection declares what it reads or writes, its permissions, source, freshness, failures, and what disconnect and delete do. Raw provider data is not kept after it is turned into records.
- Provider code sits behind an adapter in the platform layer. Modules never see provider types. Outside ids are kept apart from local ids.
- **Imports** are chosen by the player, checked (size, type, encoding, contents, archive paths, decompression bombs), previewed, free of duplicates, safe to retry, and never overwrite a manual record silently. They keep their source and never replay old rewards. Missing data is not zero.
- **Use the system pickers** for photos and documents. Sharing out is always the player's action. Temporary export files are removed and are not in public storage by default.
- **Disconnect, revoke, delete by source, delete a record, delete a module and erase everything are separate actions.** Disconnect stops future reads and keeps what was imported.
- If a provider asks for a new kind of data, ask for consent again.

### Network and dependencies

- HTTPS only. The app works offline. Requests happen for a feature the player uses, with timeouts and bounded retries. No hidden refresh of sensitive data.
- No sensitive data in an address, and no private secret built into the app. Sign-ins use authorization code with PKCE and least scopes. Tokens stay in Keystore-backed storage.
- A new network feature declares its destination, what it sends, why, how long it is kept there, and what happens offline.
- Before adding a library, review its license, upkeep, permissions, network use, data collection, security advisories and exit route. Pin it. Telemetry, ads or fingerprinting rule it out.

### Screen and message reading

Three opt-in readers exist. Common rules: off until the player turns them on in Android's own settings or by a switch here; they read only the apps named below; anything from another app is dropped before a field is read, and nothing of it is kept, counted or logged. A new reader, or a new app for one, needs the owner's approval.

**Huawei Health (HEAL)**

- Reads Huawei Health only, through an accessibility service and a notification listener that are switched on separately. The one exception to HEAL's "no fragile accessibility automation" rule. It needs no Huawei account, cloud, developer approval or root.
- A read starts only on a tap. **Screen reading turns itself off after every read, however it ends**, because banking apps refuse to open while it is on. It is never hidden or disguised from those apps. The notification listener stays on, and the player can turn it off.
- The automated read may open, scroll and go Back, and touch the middle of a control that refuses a click. It never types. It never touches the Share or Stats button.
- **Browse** captures while the player moves around by hand. It never taps, scrolls or goes Back.
- Captures stay in memory. Nothing is saved until the player confirms a preview. A saved sample has every digit hidden. A missing time or value is left out, not guessed.
- Readings are history: never judged and never paid for their value. Of step counts, only today's can pay.

**Bank alerts (MINT)**

- Two separate switches, bank notifications and bank text messages, both off on a new save. One never stands in for the other.
- Reads only banks and wallets on the built-in list (GCash, Maya, MariBank, GoTyme, UnionBank, BDO, BPI, Metrobank, LandBank, CIMB, SeaBank) that match an active account, plus one app the player picked on an account.
- The app name or sender is checked before any content. Turning a switch off disables that Android component, so nothing is read.
- Parsed on the phone. The raw text is never stored. Only the amount, direction, merchant, day, last four digits and source wait, sealed, at most 40 alerts and one week.
- An alert is a proposal and is posted only when the player confirms it. An unclear amount or direction is refused, not guessed. An OTP, PIN or code message is always refused. No balance is ever worked out from an alert.
- MINT's own notification says only that a transaction is waiting, or how many. Never an amount, bank, merchant or date.
- **Erase captured alerts** removes everything waiting.
- **Never use accessibility for banking**, log in, scrape, or start a payment or transfer.

**Locket Photo Dater (GEAR, temporary)**

- Reads and taps only Locket's screens, only during a reading or a run the player started. It taps Share, Download and Cancel, may press Back to leave a menu, and swipes only across the photo. It never reads password fields. Screen text stays in memory. Removed when the owner's photos are done (`../MODULES/GEAR.md`).

### AI

**Answers from any AI app** (REP-195, built; what is left is in the backlog)

- PokéLife calls no AI. It gives a **prompt with a JSON format**. The player uses it in any AI app (Claude, ChatGPT, Gemini, DeepSeek) and shares or pastes the answer back. A file made in the chat can be shared straight to PokéLife. No Drive or server is needed. The file format is `FEATURES/AI_FORMAT.md`.
- Each item in the answer says where it goes, such as `plan.task` or `mint.expense`. One answer can hold items for several modules. All six life modules take part.
- There is one prompt for everything on Me, AI prompt, where the player ticks the modules, and a short one in each module's settings.
- **The prompt holds none of the player's names unless they tick Include my own names.** It then adds account, category, list and people names, censored as `G***h` unless the player turns that off. No phone, email, address or note.
- **Everything shared opens one screen, Add to PokéLife, and nothing is saved until the player taps Add** (owner, 22 December 2026). Each item shows where it goes and can be unticked. Each added item has Undo. **Money and health start unticked.**
- A module the player locked opens on that screen only after the phone's own screen lock.
- **An answer can also change what is already there.** The player exports the modules they tick and gives that file to the AI app. It is sent only by the player's own tap.
- **HEAL and MINT are never exported,** so an answer can only add to them. LINK's names and contacts are coded or left out.
- An answer never deletes. A change has Undo. **Marking something done waits for the player's yes,** so a file never earns a reward by itself.
- A change to an item that was edited after the export waits, with the reason.
- What cannot be read and what is already there is not added. It is listed on the same screen with the reason and can be filled in by hand. The rest is added. A MINT record that only looks like a double gets a warning, starts unticked and can still be added (`FEATURES/AI_FORMAT.md`).
- **The player's own names** (accounts, categories, folders, people) are hidden behind codes in the prompt. Only the phone knows what a code means. What hint goes with a code is an open question.
- An answer is untrusted text: it only fills records of the kinds above and runs nothing.

**As built, to be removed with REP-195:** MINT's own screenshot reader.

- **MINT's screenshot reader is the only feature that calls an AI service.** PLAN's notes and quizzes make no AI call: a text format is copied, and files are imported by hand.
- Off by default, with the player's own Anthropic key. The destination is `api.anthropic.com` and no PokéLife server is involved.
- **It asks before every send**, naming the destination and the data. No background or automatic send.
- Sent: up to 10 screenshots chosen then (20 MB together), the account's name, currency and type, the names of the open categories, and the instructions. Never sent: balances, other transactions, notes, other modules' data, or an id for the player or phone.
- One request per reading. If the model declines, Anthropic may pass the same request to another of its models.
- The key is sealed with its own Keystore key, sent only as the request header, and never in a log, error, backup or export. Removing it, or turning the switch off, stops all use.
- PokéLife keeps neither the screenshots nor the reply. The confirmation says that Anthropic's own terms decide what it keeps.
- The reply is untrusted text. It only fills the usual import preview, and nothing is saved until the player taps Add.
- When it fails, only this button stops working.

### Reminders

One engine serves every module. The module owns the record, the wording, whether it wants a reminder and what an action does. The engine owns timing, quiet hours, focus holding, delivery and recovery.

- **Rest days are quiet in every module.** No reminder is delivered on a rest day, and it is not made up later. Medicine reminders (a dose or a refill) still come.
- **Quiet hours are global.** No module can bypass them. A reminder due inside them comes at the next allowed time, or is dropped if it is stale by then. They work across midnight.
- **Focus holds reminders.** They wait for the session to end, then quiet hours and the record are checked again. A reminder may skip the hold only for a safety or time-critical need the owner approved; none does today.
- **Check before showing and before acting.** A reminder for a finished, archived, deleted, switched-off or outdated record is dropped.
- **No doubles and no backlog.** Each reminder has a stable id. Editing a record replaces its reminder, and finishing or deleting it cancels the reminder and any snooze. Repeats come from the record.
- **Times are local** and are worked out again after a clock or time-zone change.
- **Actions go through the owning module.** A CARE action never touches PLAN. Snoozing or dismissing never completes, creates or pays anything, and never records a dose as taken. A bill reminder never marks a bill paid.
- **A reminder never pays by itself.**
- **The engine stores only opaque ids and times.** No titles, notes, amounts, health details, names or household details are stored or logged. The text is read from the module at the last moment.
- **The lock screen shows generic text.** BASE and LINK name a record on an unlocked phone only by the player's choice.
- **Notification access is asked for once a feature needs it.** Without it, due items still show in the app.
- WORLD never uses private module activity as a trigger, and GEAR timers do not get a second scheduler.

### Links between modules

Modules stay separate. A thin link layer joins them, and no module depends on it.

- A link is two opaque ids, never a copy. At most 12 per record, no duplicates, none to itself.
- Another module's record shows **a label only**, read from its owner while that module is unlocked. A locked module shows a generic name, such as "a MINT record", and opens nothing. **A locked module never causes a link to be dropped.**
- **Nothing is copied from a sealed module into a clear one.** Copying into a sealed one is allowed.
- Linking pays nothing and is never a reward input.
- A link made by starting one record from another is stored only when the new record is saved.
- The unsealed link list shows by id that, for example, a bill and a journal entry are linked. This is accepted.

| Can be linked | Label shown elsewhere |
|---|---|
| LINK memory | Title and date |
| PLAN event, PLAN goal | Title, and the day of an event |
| CARE journal entry | "Journal entry" and its date. Never its text or mood |
| MINT bill | Name and due day. Never an amount |
| BASE chore | Title and due day |
| HEAL activity | "Activity" and its day. Never type, length, distance or note |

No other HEAL record can be linked: no medication, measurement, sleep or water.

| Other join | What crosses | What never crosses |
|---|---|---|
| LINK dates and open follow-ups in PLAN's calendar | Read-only all-day entries, with a switch for each (on). Not follow-ups already made a PLAN task | Anything into the phone's calendar, reminders, launcher or widgets. Hidden while LINK is locked |
| Chores and bills in PLAN's calendar and Home's day list | Label and due day (chores on, bills off by default) | Amounts. Nothing from a locked module |
| People on an event | Up to 12 person ids | Any LINK detail into the event itself |
| Save an event as a memory | Day, title and people | The memory stays when the event is changed or deleted |
| Start a memory from a journal entry | The date only | The entry's text |
| Start an event from a bill | The due day and the title "Bill due" | The bill's name and amount |
| Tick a chore on Home | BASE's own completion, paid once, with Undo | Nothing else can be ticked this way. A bill never |
| **On this day** on Home | Memory title, "Journal entry", linked event title, each with its year | Notes and text. Never in widgets, the launcher or notifications |

### Privacy by module

| Module | Stays private | What may cross |
|---|---|---|
| PLAN | Titles, notes, quizzes, goals, calendar details | A completion event; the joins above |
| CARE | Journal, diary, mood, urges, skill answers, notes | A generic activity event, never based on content |
| HEAL | Everything: measurements, sleep, food, symptoms, medication, appointments | An opaque "took part" event; the link label |
| MINT | Everything: accounts, balances, transactions, merchants, budgets, debts, bills | An abstract event with no values; the link label; the two Mint widgets |
| BASE | Belongings, stock, places, maintenance, notes | A minimal completion event; the joins above |
| LINK | Names, contact details, categories, notes, who is linked to what | An opaque follow-up event; the joins above |
| GEAR | Sensor, location and device readings | Nothing. Using a tool never advances the game |
| WORLD | Its own game data | It receives generic reward results and never reads a private record |

- **Reward events** are decided on the phone and carry only an opaque id, module, kind, time and policy version. No titles, notes, amounts, measurements, places or outside ids. Each counts once.
- **Mint widgets** are placed by the player on their own home screen. They show totals and the next bills by name. **Hide amounts** turns figures to dots, and with MINT's screen lock on they show no figure. They never show a category, note, account name or card detail. PokéLife's own launcher cards never show a MINT or HEAL figure.
- **An app lock is a door, not encryption**, and is never required.
- Sensitive content is kept out of the clipboard, screenshots, recent-app previews and the lock screen where Android allows, without promising more than Android gives.
- LINK never uploads contacts, reads messages or call logs, watches social apps, scores relationships or sends messages.
- **Location** is for named places only (`PRODUCT_BIBLE.md`, "Limits"): with consent, arriving at and leaving places the player saved, also in the background. Everything else is a single reading on a tap, approximate where that is enough. No route, timeline or history of other places. Saving a place is explained and removable.
- **Sensors and microphone** run only while their tool is open. Sound is measured on the phone and not recorded. Sensor readings do not become HEAL records.
- **The camera** asks when opened and uploads nothing. Opened over the lock screen it touches no save, calendar or key, shows no gallery and adds no place. A place is added to a photo only if the player turns that on.
- **Codes and scans** are read on the phone. Say so before a lookup sends a code to a service.
- **Food barcodes** go to Open Food Facts (openfoodfacts.org) on the player's tap, one product at a time, with no account. Only the number is sent. Its data is under the Open Database License: figures show the credit and licence, and nothing from it is bundled, published or shared.
- **Bluetooth** is used only for a verified direct connection. No scanning or list of nearby devices.
- **Installed apps** are read only for the launcher and for picking a bank's app on a MINT account. The list is never logged, sent or used for the game.

### Logs, exports and erasing

- Never log sensitive content, provider data, tokens, or messages from errors that could hold them.
- **Diagnostics** record numbers, names from the code and code locations: frame times, freezes over 700 ms, memory, start-up time, timed work, device facts, and why earlier runs ended. Never the player's text, HEAL or MINT values, or exception messages. They stay on the phone until the player shares the report. Turning them off clears them.
- Exports and backups never hold provider tokens or the AI key. A readable export of sensitive data needs a clear warning.
- There is no automatic backup to a PokéLife cloud. Android's own cloud backup and phone transfer are off. A portable backup is sealed with the player's passphrase; a forgotten passphrase means it cannot be opened.
- Deleting a module leaves other modules, Pokémon, Bag, Poké and reward history alone, and removes its attachments and caches.
- **Erase this device** clears every module, setting, on-phone backup, launcher layout, reminder and alarm, widget state and app-kept token. It does not reach copies saved elsewhere or Health Connect's own grants, and says so.
- If a key is lost, never reset the data silently or claim it can be recovered.
- PokéLife cannot protect a rooted or compromised phone, a compromised provider, or a readable copy the player shares. Say so plainly.

### Release key

- Published APKs are signed with the debug key in the repository. The owner accepts this while the repository and APKs stay private.
- A release build takes its key from CI secrets. Without them it stays unsigned and never falls back to the debug key. No release key or password is ever committed.
- Before a public build, the owner adds the release key as CI secrets, makes a v3 rotation from the debug key so that installs update without losing data (take a verified backup first), and registers the new SHA-1 wherever the old one was. CI then fails on a tracked release keystore or password.

## As built

**Small parts the rules above do not name**

- **One share entry, PokéLife,** for text, links and files. It opens **Add to PokéLife**: the module, then what to add it as. A web link offers BASE's recipe import, a note or zip file PLAN's note import, and an AI answer file lists its items (`FEATURES/AI_FORMAT.md`).
- **App update:** a notification when a new version is ready, and an Update mark in Me.
- **Diagnostics in Me:** a switch to record, then Share, Copy and Clear.

Checked against the code at 0.389.0. Not checked on a phone.

### Permissions in the manifest

| Permission | Used for | Asked |
|---|---|---|
| `INTERNET`, `ACCESS_NETWORK_STATE` | The network features below | No prompt |
| `POST_NOTIFICATIONS` | Reminders and alerts | When a feature needs it |
| `USE_EXACT_ALARM`, `SCHEDULE_EXACT_ALARM` (to Android 12L) | Reminders and timers on time | Android's settings |
| `RECEIVE_BOOT_COMPLETED` | Set reminders again after a restart | No prompt |
| `READ_CALENDAR` | Show phone calendars in PLAN | On connecting |
| `WRITE_CALENDAR` | PLAN's calendar sync | On turning it on |
| `READ_CONTACTS` | LINK's import | On Import contacts |
| Health Connect read: exercise, sleep, weight, body fat, hydration, daily step totals | HEAL's import. No write | Per kind |
| `RECEIVE_SMS` | MINT's bank messages | On turning it on |
| Notification access (Android setting) | Huawei Health step count; MINT's bank alerts | Set by hand, per reader |
| Accessibility (Android setting) | Huawei Health reader; Locket Photo Dater | Set by hand, per reader |
| `WRITE_SECURE_SETTINGS` | Switches a screen reader on for one read | Only by the player, from a computer |
| `READ_MEDIA_IMAGES` (`READ_EXTERNAL_STORAGE` to Android 12L) | Locket Photo Dater only | On starting a copy |
| `CAMERA` | Composition Camera and PokéLife Camera | On opening |
| `RECORD_AUDIO` | Sound meter | On starting |
| `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | GEAR's location tools; optional place on a photo | On use |
| `ACCESS_BACKGROUND_LOCATION` | Noticing arriving at and leaving a saved place (`FEATURES/PLACES.md`) | With the first saved place |
| `ACTIVITY_RECOGNITION` | Step counter for a walking evolution | When one starts |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE` | The notification of a running Focus session, and nothing else | No prompt |
| `QUERY_ALL_PACKAGES`, `REQUEST_DELETE_PACKAGES`, `EXPAND_STATUS_BAR` | Launcher | No prompt |
| `REQUEST_INSTALL_PACKAGES` | Installing an app update | Android's settings |
| `SET_ALARM`, `VIBRATE`, `WAKE_LOCK` | Hand an alarm to the clock app; haptics; keep a run awake | No prompt |

Not declared today: usage access, Bluetooth, writing health data.

### Connections

| Connection | Reads or writes | Module | Kind and state |
|---|---|---|---|
| Phone calendars | Reads the chosen ones. They never become tasks or pay | PLAN | Android platform. Built |
| Calendar sync | Both ways with one chosen calendar, while the app is open | PLAN | Android platform. Built, off by default |
| Health Connect | Reads the six kinds above on **Read now**, from 30 days before access was given | HEAL | Android platform. Built |
| Huawei Health | Its own screens and step notification | HEAL | Unofficial reader. Built, fragile, English only |
| Bank alerts | Notifications and texts, as ruled above | MINT | Android platform. Built, off by default |
| Statement file | CSV by file or paste | MINT | User-assisted. Built |
| AI screenshot reader | Sends chosen screenshots | MINT | Official API. Built, off by default |
| Bank and wallet accounts | Nothing | MINT | Unsupported. No verified personal-account access |
| Contacts | Reads names, phones, emails, organisation and birthday; preview first | LINK | Android platform. Built |
| Photos and files | Only what is picked | All | Android picker. Built |
| Note and quiz files | `.md`, `.txt`, `.json`, `.zip`, or the share sheet | PLAN | User-assisted. Built |
| Recipe link | One request to that page, with nothing about the player | BASE | User-assisted. Built |
| Weather | Sends the place the player searched for to Open-Meteo | Launcher | Built |
| Currency rates | Daily rates from Frankfurter; nothing about the player is sent | GEAR | Built |
| Network check | Times three requests to Cloudflare, on a tap | GEAR | Built |
| App updates | Reads the latest release on GitHub and checks the file before install | Me | Built |

**Calendar sync.** Writes only events PokéLife made or brought in, plus an edit or deletion the player makes by hand to any event in that one calendar (deletion always asks first). Events the player made there become PLAN events and pay only through a companion the player assigns. If both sides changed, the calendar wins and **Undo** offers PLAN's version. Companions, people, rewards, tasks and LINK dates never go out. No Google sign-in or token. Limits and details are in `../MODULES/PLAN.md`.

**Private additions to an event** (people, tasks, checklist, notes, links) stay in PokéLife and are never written to the phone's calendar.

**Bank alerts.** Until MINT has been opened once after an update, the whole built-in bank list applies. After that, only the player's accounts decide. An alert that fits no account waits under **To confirm** until the player picks one.

**Huawei Health.** Three reads: **New only** (up to 7 minutes, skips what HEAL has), **Everything** (up to 15 minutes) and **Browse** (off by itself after 20 minutes). It gives workouts, weight, body fat, sleep, steps and history readings. What an import pays is in `docs/economy.md`; a workout that may be a repeat is not paid as a workout. Heart and Emotional wellbeing have opened blank in automated reads, so Browse is the way in. Pages that cannot be read are tried once and listed as such. An optional reminder to read is Off, Nightly or Weekly (21:00 unless changed) and says only "Time to read Huawei Health".

Neither a direct link to the Huawei watch nor Huawei's own Health Kit is available. Health Kit needs Huawei's approval of the app. Reading Huawei's cloud with a login, or its Bluetooth protocol, is rejected.

### Reminder engine

| | |
|---|---|
| Sources | PLAN, CARE, HEAL, MINT, BASE, LINK. The evening reminder and weekly recap are PLAN's |
| Quiet hours | 22:00 to 07:00 unless changed |
| Looks ahead | 3 days, planned again on opening, on each alarm and at 04:00 every night |
| Missed alarms | Delivered late for up to 24 hours if still wanted |
| Snooze | PLAN 10 minutes, 1 hour or tomorrow; CARE and HEAL 30 minutes; MINT, BASE and LINK tomorrow |
| Repeats | PLAN only, at most 3 |
| Recovery | Restart, app update, clock or time-zone change, exact alarms newly allowed. Snoozes survive |
| Outside the engine | Focus alerts, World jobs and GEAR timers, which are not reminders about a record |

- The evening reminder and recap are dropped, not delayed, if they fall in quiet hours.
- BASE and LINK reminders are off by default and chosen per record. **Done** works for a chore or follow-up and pays once, as in the module. Maintenance, restocking and warranties have no such action.
- **Me, Settings, Notifications** shows what Android allows, the quiet hours and one switch per module. HEAL has no switch: its reminders are the times the player adds. Lead times and wording choices sit in each module's settings.

### Known gap in Erase this device

It does not delete damaged database copies, which go after 30 days (REP-166).

### Sealing

Sealed: all of HEAL and MINT, CARE's journal and diary, PLAN's notes and quizzes, and all of LINK with its photos. Not sealed on the phone: the rest of PLAN and CARE, BASE, and the link list. They stay in the app's private storage. Decided, not built: the rest of CARE will be sealed. BASE stays as it is (REP-034).

## Decided, not built

| Item | Backlog |
|---|---|
| Connections and imports move into each module's Settings; reminders, reward switches, locks, export and erase live only in Me | REP-162 |
| Safety copy to the player's own cloud, everything encrypted | REP-170 |
| CARE's once-a-day diary reminder | REP-036 |
| Search and capture across modules, with no private text leaving its module's screen | REP-038 |
| Check on the phone which Huawei records can be read, one metric at a time | REP-046 |

## Ideas

- If Browse cannot read Huawei's Heart page either, reading a screenshot is the next option. It needs its own specification.
- A bank connection could come through an official API or BSP Open Finance if it is ever open to an individual's app.
- A new connection may bend "nothing leaves the phone" only as the screenshot reader does: off by default, asked before every send, and declared here. Local first, sealing and "private content never decides the game" do not bend without the owner.
