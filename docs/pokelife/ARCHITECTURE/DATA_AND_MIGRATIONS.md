# Data and migrations

## Purpose

How PokéLife stores, seals, backs up, restores, erases and migrates what the player owns. Everything lives on the phone.

It does not own what a record means (the module files), what an action pays (`docs/economy.md`), Pokémon and Bag rules (`../FEATURES/POKEMON_ECOSYSTEM.md`), or permissions, imports and reminders (`INTEGRATIONS_AND_PRIVACY.md`). How it is tested is in `TEST_STRATEGY.md`.

## Rules

### Local and offline

- The database on the phone is the authority. There are no accounts, sync between devices or server. The only cloud write is the encrypted safety copy, which never becomes an authority.
- Creating, reading, editing, completing and exporting records never needs a network.
- A provider refresh that fails leaves the last good copy in place, marked stale where that matters. Manual entry always works.
- Android is the only platform the storage is judged on.

### Sealing

**HEAL and MINT rows, and every backup of them, are sealed with AES-256-GCM. The keys are made in the Android Keystore. They are never written unsealed and never logged.** This covers rows, settings, drafts, copies kept aside, daily backups and copies that leave the phone.

- Each sealed kind of data has its own key, so losing one does not lose another. Keys cannot be exported and ask for no password or screen lock.
- A sealed text carries a fresh random IV and a context string, so a text sealed for one use never opens as another. The table's day column stays empty, so a row shows no date either.
- Every CARE row and its saved state are sealed the same way. A routine's ticked days are inside its row.
- PLAN notes are sealed whole. They are never written to a plain file.
- LINK is sealed the same way: every row and state field, its kept copies, and each photo file, with LINK's own key. Photos are sealed before the rows, and a photo file says itself whether it is sealed, so an interrupted run leaves every picture readable.
- **Without its key, a sealed module is neither read nor written.** The rest of the app works, and the module opens at the next start that has the key.
- Rows that another phone's key sealed are never overwritten: they are set aside, still sealed, before the first new write.
- Sealing a store that was in clear is all or nothing: everything is read back and compared, and any difference rolls it back.
- A copy that leaves the phone cannot use a Keystore key, which does not survive the phone. It is sealed under a passphrase the player chooses.
- The one unsealed way out is a module's own export, a readable file the player asks for.
- Reward events, reminders and links between modules carry an opaque id, a kind and a time, never a figure, name, title or private word.
- Sealing protects copies of the files. It does not protect the running app, a rooted phone while it is open, a screenshot or an unlocked screen. Module locks are a separate feature.

### One authority for each kind of data

| Data | Owner |
|---|---|
| Tasks, events, lists, focus history, notes | PLAN |
| Routines, diary, journal, calm breaks, skills, visitors | CARE |
| Activity, sleep, hydration, body, medication, vitals, periods | HEAL |
| Accounts, transactions, budgets, bills | MINT |
| Chores, supplies, belongings, recipes, household records | BASE |
| People, their notes, dates, follow-ups, memories | LINK |
| Story, dungeons, expeditions, jobs, town | WORLD |
| Tool preferences and history kept on purpose | GEAR |
| Owned Pokémon, places, Pokédex history, buddy | Shared Pokémon service |
| Poké, Bag, reward ledger, rank points | Shared economy service |
| Snoozes and delivery times, never the record itself | Shared reminders |
| Imported facts | The provider. PokéLife keeps a local copy with source and time |

- Another module links to a record by module and opaque id. It never keeps an editable copy and never writes another module's tables.
- A combined view is rebuilt from its sources and is never a second original.
- A link is dropped only when its target module can be read and the record is gone, never because a module is locked.
- Game rules and module rules do not depend on Compose, Android or the database. Screens do not write tables or decide rewards.
- One database, one stack (SQLite through SQLDelight), one process. Moving a widget or receiver to another process reopens this decision.
- Photos and other large files are files with a record in the database, not text in a table.
- An unknown or missing value stays unknown. It never becomes zero.

### Identity and history

- Ids never change, are never reused and say nothing about the record. An id from an older save is kept. If one is invalid or collides, the old and new ids are recorded.
- A provider's id is stored beside ours, never as ours.
- Completions, payments, evolutions, acquisitions and import sources survive edits and migrations.
- Pokédex and shiny history survive the Pokémon leaving.
- Removing a linked record never removes a Pokémon, a ledger entry or a past completion.

### Saving

- A change is one unit: all of it or none of it. A reward and the key that stops it paying twice are in the same change.
- The change shows at once and is written to disk a moment later by one background writer, in one order across all stores. A save never blocks a tap.
- The writer is flushed when the app leaves the screen and before a backup, export, restore, erase, or anything else that reads the saved copy.
- A hard kill inside that window may lose the last change, never half of one.
- A failed write is retried up to 3 times. After that the player is told once, in general words, and the diagnostics hold the error type only, never content.
- A write that would leave a balance or stack below zero, or one Pokémon in two places, is refused whole.

### Rewards and the ledger

- An event id comes from the module, the record and the kind, plus the occurrence where a new one may pay again. It is never only random, a title or an edit time.
- A repeated event returns the first result and pays nothing.
- Ledger entries are only added, never changed or deleted. A correction is a new, opposite entry that names the original.
- The save holds the Poké balance and the Bag. Each change to them is written to the ledger in the same transaction, so the ledger's sum equals both.
- Old activity is never replayed as new rewards, not by a restore, a migration or a new reward rule.
- A held item is reusable equipment. Its rules are in `POKEMON_ECOSYSTEM.md`; storage must never lose, copy or use one up through equipping, evolving, a restart or a restore.

### Migrations

- **Ask the owner before a schema migration, a store cutover, or any change to sealed HEAL or MINT data.**
- Every schema change has a numbered migration, and the build fails without one.
- A migration finishes completely or leaves the old data usable. The version moves only when every step has passed.
- No migration may destroy data without a verified copy of it first.
- Unknown data is kept, not dropped. Ids, history, balances, items and Pokémon must match the source afterwards.
- Running a migration again must not import or pay twice.
- A database from a newer version is refused and not touched. The app never downgrades one.
- The schema version, backup format version, reward rules version and app version are separate numbers.
- Nothing sensitive is written to a log during any of this.

### Backup and restore

- **Backup** is the whole data set at one moment. **Export** is a readable file for one module and is not a backup. **Restore** replaces what is here. **Merging** would be a separate feature with its own conflict rules, never what restore does.
- **Before the database is upgraded, the app saves a backup by itself.** It keeps the last one, with private parts sealed.
- **No copy, no upgrade.** When the copy cannot be made, nothing is changed and the app says why. Only the player can go on without it.
- An upgrade that stops, or that ends in a database that is not sound, gives the player the old data back exactly.
- A failed backup never harms an earlier one.
- A restore checks the whole file first, shows its date and contents, and needs a confirmation. What it replaces is kept aside, and a failure changes nothing.
- A module that is missing from a backup is left as it was, never wiped.
- A module that cannot be opened here cannot be put in a passphrase copy. The copy is refused and the player is told why.
- A passphrase is at least 10 characters. The player is warned that a lost one cannot be recovered.
- The passphrase locks every part of a copy that leaves the phone: BASE, all of PLAN, Pokémon, WORLD, the launcher, and the private modules. The date, the names of the parts and their sizes stay readable, so the app can show what a file holds.
- Every file the player saves asks for a passphrase. A saved copy without one goes; older ones still restore on this phone.
- No backup contains a credential.

### Damage and lack of space

- A damaged database is never replaced silently by an empty one, and its file is kept.
- Once the database has been live, a failed open never falls back to old files without asking. They are only as new as the day they were left behind.
- Damaged copies are kept 30 days. The newest set is always kept.
- When storage is full, the change is refused whole and the last saved state stays.

### Deleting and erasing

- Deleting a record also removes its photos, search data and caches. The ledger keeps only the opaque facts it needs.
- Erasing the phone's data needs a deliberate hold. It covers records, photos, backups kept by the app, sealed leftovers and stored credentials.
- Copies the player saved elsewhere are theirs. The app says it cannot erase them.
- Messages about data say what happened, whether the original is safe and what to do next. They never show raw data, paths, SQL errors or tokens.

## As built

Checked at 0.417.0. **Schema version 19** (18 numbered migrations). Backup format version 3 (a zip file; versions 2 and 1 still restore). The database is `pokelife.db`, in app-private storage. Android's own app backup is off.

### Stores

| Module | Where | Sealed |
|---|---|---|
| PLAN | `plan_*`: tasks, lists, events, series, goals (kept but hidden), reviews, focus records, days, state | No |
| PLAN notes | One `notes` document | Yes, whole |
| CARE | `care_*`: routines, diary, journal, calm breaks, skill practice, visitors, dismissed visitors, state. `care_routine_completion` stays empty once sealed | Yes, every row |
| HEAL | `heal_*`: activity, hydration, sleep, measurements, goals, steps, vitals, medications, doses, periods, symptoms, appointments, health notes, foods, saved meals, meals, state | Yes, every row |
| MINT | `mint_*`: accounts, categories, transactions, budgets, bills, payments, reconciliations, reviews, state | Yes, every row |
| MINT, waiting alerts | One small file, until MINT opens (7 days at most). One that cannot be opened is set aside, sealed, until a week after its last write | Yes, with MINT's key |
| BASE | `home_*`: areas, chores and entries, supplies, adjustments, restock, belongings, schedules, maintenance, warranties, references and projects (retired), room (retired), plots, recipes, state | No |
| LINK | `link_*`: people, notes, dates, follow-ups, state (which holds the memories and photo records). Photo images are files in `link-photos/` | Yes, every row and photo file |
| WORLD, GEAR, settings, reward history, transfer count | Inside the `save` document | No |
| Links between modules | The `integrations` document | No |
| Pokémon | `owned_pokemon`, `pokemon_place`, `dex_history`, `player_progress`, `pokemon_state` | No |
| Economy | `currency_balance`, `bag_stack`, `reward_event`, `reward_ledger_entry` | No |
| Reminders | `reminder_hold`: snoozes and repeats, with opaque ids | No |
| Upkeep | `app_meta`; kept-aside copies in `live_document` | HEAL, MINT, notes and, once sealed, CARE and LINK copies are |

A copy of the database file therefore shows PLAN, BASE and WORLD in clear.

Preferences that belong to this phone, such as the launcher layout, are outside the database and are not in a backup. The passphrase for off-phone copies is also outside it, sealed with its own Keystore key.

### How a record is stored

- A record is a row with a key, a position, sometimes a day, and the record as JSON. A field this version does not know is kept.
- SQL cannot filter on a field inside the JSON. A screen that needs that gets a new column through a migration.
- A save compares and writes only the rows that changed. HEAL, CARE and LINK keep their opened rows in memory, so a save need not open every sealed row.
- Pokémon and the ledger have typed columns, with limits enforced by the database: levels, IVs, EVs, friendship, one place per Pokémon, no negative balance.
- The app still reads and writes one save. The storage layer splits it into PLAN's tables, the Pokémon and economy tables, and the rest.
- A Pokémon is the buddy, in a module party or a Guardian; no place means the PC. WORLD teams and GEAR helpers are stored in the save, and the write checks that they do not overlap with the table.
- A paid action records its own ledger event. Whatever that does not explain becomes one "net change" event for that save.
- Foreign keys are checked at every open, and the store refuses to run without them.
- The tables for an event outbox and import history exist, but the app does not use them.
- The desktop build is for development and keeps JSON files.

### Opening

The shared save opens before the first frame. Module stores open in the background when first needed, and a screen shows a loading state until then. HOME does not open MINT. The Backups page opens everything. Backups, widgets and reminder workers do not depend on what the player has opened.

| Situation | What happens |
|---|---|
| A key that does not answer | It is asked three times. If it still fails, the module shows as locked for this run and its rows are not touched |
| No key, or another phone's key, with sealed rows (HEAL, MINT, CARE, LINK) | The module shows as locked. Nothing is read, written or moved for it, and no new key is made |
| No key and no sealed rows | A new key is made |
| No HEAL key, HEAL never sealed (an old install) | HEAL works in clear for that run and is sealed at the first start with the key |
| Notes that cannot be opened | Notes are locked. They are not overwritten |

A locked module leaves its records off every other screen, and links to its records are kept. It opens again when the key answers, when a passphrase copy is restored, or when the player chooses to start it fresh. Only a restore or a fresh start sets its rows aside, sealed and with their places.

**Known privacy gap:** the never-sealed HEAL fallback above describes existing behaviour, not an exception to the sealing rule. It conflicts with the rule that HEAL is never written unsealed and must fail closed without its key. See the [test quality audit](../../test-quality-audit.md) before changing this path; ask the owner before changing sealed HEAL data.

After an old install is sealed, the file is compacted so the clear text does not remain in it, and older daily backups that hold it in clear are deleted. The files from before the database are deleted too: `link.json` once LINK is sealed, `heal.json`, `home.json` and their `.bak` copies once a daily backup holds those records. They stay if the player started fresh after damage. `save.json` and `care.json` stay, because they are the older data a damaged phone may offer. Blocks the phone's storage chip keeps after a delete are out of reach.

### Backups

| | On the phone | A copy you save | Off the phone |
|---|---|---|---|
| Made | Daily job, or by hand | By hand | Daily job once set up, or by hand |
| Where | App-private folder | Any place the player picks | A folder the player picks, such as one a cloud app syncs |
| Sealed | Every file, with a Keystore key. No backup is made without that key | Every part, with the passphrase | Every part, with the passphrase |
| Opens on another phone | No | Yes, with the passphrase | Yes, with the passphrase |
| Kept | 7 daily and 4 weekly | The player's | The newest 7. Only files with the app's exact name pattern are touched |

- The daily jobs wait while storage or battery is low, and make a copy when the newest is more than 20 hours old. A backup is skipped when there is not room for twice its size plus 5 MB. When the Keystore key cannot be opened no backup is made: **Back up now** says so, and the daily job is tried again.
- A saved copy and an off-phone copy are one zip file: a list of entries with a checksum each, one entry for each document, and each LINK photo as its own entry. Every document and photo is sealed with one key made from the passphrase. Copies made before this kept BASE, the save, the links between modules and the launcher readable; they still restore. Every entry is checked before anything is replaced. A file over 2 GB is refused. JSON files made before this still restore, up to 64 MB.
- An off-phone copy is read back and checked before any old one is removed. The card says so quietly when the last good copy is over 3 days old. Stopping forgets the folder and passphrase and leaves the copies.
- The passphrase key comes from PBKDF2-HMAC-SHA256 with 600,000 rounds and a random salt. The passphrase is kept only for the daily off-phone copy, sealed.
- PLAN notes are in every backup, always sealed. A file from before this holds none, and restoring it leaves the phone's notes as they are. An older app refuses a file that has them.
- The launcher's layout and settings are in every backup, as the `launcher` document. It is never written to the database: a restore hands it back to the launcher. An older app refuses a file that has it.
- While a module cannot be opened, the newest daily backup that still holds it is never deleted, and neither are off-phone copies that hold it.
- A lost backup key is replaced only after a day, or at once when no sealed backup exists.
- A backup dated in the future does not stop the daily one, and is the last to be put back.
- When CARE, HEAL, MINT or LINK cannot be opened on this run, the copy is made without that module and says so: after the action, on the backup's line, and after restoring it.
- A LINK photo, note file or recipe photo that is gone or cannot be read is counted and said the same way, and the rest of the copy is still made. After a restore the app says how many files are on neither the phone nor the backup. A daily backup does not carry note files and recipe photos themselves; it only says which are gone.
- A daily backup and the copy kept aside by a restore keep LINK photo files separately, one sealed image at a time. An older backup with inline images still restores. A restore never overwrites an existing photo with different bytes. A second local backup started at the same millisecond must use its own folder.

- The archive holds every document and photo, not the raw database file: its private rows are sealed with keys that never leave the phone, so the file would not open anywhere else.
- An off-phone copy older than three days shows its age in Backups, where making a new one becomes the main key. From seven days on, a phone notice says it too, at most once a week. It holds the number of days and nothing else.

### Restore, damage and migration

- A restore refuses a file that is damaged, cut short, from a newer version, or holding something unknown. Otherwise it replaces the documents in one step and keeps the old ones aside.
- A HEAL, MINT, CARE, LINK or notes document this phone cannot open is kept aside, sealed, and what is here stays.
- A damaged or missing database is moved aside and the newest daily backup that opens is put back, into tables that are already sealed. If the app stops halfway, the next start does it again.
- When no backup opens, the player chooses before anything opens: try again, use the older files if there are any, or start fresh. An empty app never starts by itself on a phone that was in use.
- A schema step runs in one transaction, after a copy of the database file (`UpgradeBackup`): unwritten changes are folded in, the file is checked for damage, copied to `before-upgrade` in app-private storage and compared by checksum. It needs twice the database's size plus 5 MB.
- The copy is the file as it is, so private rows keep their own seal and no Keystore key is needed to make it or put it back. PLAN, BASE and WORLD are as readable in it as in the database itself.
- If the upgrade fails, the file is compared with the copy, and the copy is put back if they differ. A kill in the middle of putting it back is finished at the next start. Until it works, nothing opens (`LiveStore.heldUpgrade`).
- A held upgrade has one screen (`UpdateHeld`) in three wordings: no room, the copy did not work, the upgrade did not finish. Each says the data is unchanged and offers Try again. The first two also offer to go on without a copy, for that one upgrade. The last offers the newest daily backup when one can be read. Opening the app again tries once more by itself.
- The copy of the last upgrade that worked stays until the next one. A copy from an upgrade that failed stays 30 days. Copies from before HEAL, CARE and LINK were sealed go as soon as they are sealed.
- The copy is in Backups as **Before the update**, next to the daily ones, and restores like them. It is opened as a second file and only read. A copy this version cannot open says so and stays.
- Moves into tables read everything back before they count, and keep the old text aside.

### Erase

**Erase this device** (hold to confirm) clears every module, the Pokémon, notes, kept-aside copies, daily backups, app preferences, the off-phone setup, every old save file and its copies, modules that were locked, and MINT's waiting alerts. The ledger's past entries stay, with opaque ids and amounts only. It deletes damaged database copies and the copies from before an upgrade too.

### Not proven on a phone

Low storage, a kill during a write, the time the passphrase takes, the folder picker and its files, and key creation on a phone without a hardware keystore.

## Decided, not built

- REP-020: one storage system. Retire the JSON documents and the file fallbacks.
- REP-050: remove the tests for old save shapes once REP-020 retires them.
- REP-104: repository interfaces per module, in place of one whole save. It touches the save and the schema, so ask the owner first.

## Ideas

- BASE will not be sealed.
- With REP-104: move WORLD teams and GEAR helpers into the shared Pokémon place table, and keep a history of each Pokémon's evolutions.
- A new kind of record needs an owner module, a decision on sealing, a table and a place in backup, export and erase. An idea that needs sync, a second process or a shared copy bends **One authority for each kind of data** or **Local and offline** and has to say so.
