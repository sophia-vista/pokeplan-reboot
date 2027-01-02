# Decision records: data

Moved here from code comments in the comment audit (21 November 2026). Each entry is a decision, rule or constraint that
the code alone does not show. Entries are grouped by source file; a line saying "Documented in" means the owning doc
already holds the rule and the entry only points to it.

## `data/src/commonMain/kotlin/app/pokeplan/data/BackupBundle.kt`

### BackupBundle.portable

`BackupBundle.portable` re-seals Mint and Heal under a passphrase for a portable backup. Each document arrives sealed with this phone's key (looked up by document name in `devices`) and is opened first; if one cannot be opened here (another phone's key, or no key on this run) the whole result is null, because the phone cannot honestly re-seal what it cannot read. A document that is not sealed (an older backup's, or Heal on a phone whose key was unavailable) is sealed under the passphrase as it is; a backup with neither is returned unchanged. The passphrase is validated by `PassphraseSealer.refusal` before the call.

## `data/src/commonMain/kotlin/app/pokeplan/data/BackupRetention.kt`

### BackupRetention policy

`BackupRetention` keeps the newest automatic backup of each of the last 7 days that have one and, of those taken before that, the newest of each of the last 4 weeks that have one (weeks start on Monday): at most eleven copies. Counting days and weeks that have a backup, not calendar days, means a phone that was off for a while keeps what it has instead of dropping it for being old. Days are the player's days, via the time zone offset.

### BackupRetention week boundary

1 January 1970 was a Thursday, so `BackupRetention` shifts the day number by three before dividing by seven to make a week begin on Monday.

## `data/src/commonMain/kotlin/app/pokeplan/data/BaseTables.kt`

### BaseTables.activate

`BaseTables.activate` starts BASE in its tables: the document (null on a fresh install) is split into rows, every row is read back and the assembled document is compared with the given one; the active marker is set only when they are equal, all in one transaction, so a difference leaves the database exactly as it was. Already active does nothing.

## `data/src/commonMain/kotlin/app/pokeplan/data/CareTables.kt`

### CareTables.activate

`CareTables.activate` moves Care into its tables: the document (null on a fresh install) is split into rows, every row is read back and the assembled document is compared with the given one; the active marker is set only when they are equal, all in one transaction, so a difference leaves the database exactly as it was. Already active does nothing.

### CareTables.canonical

`CareTables.canonical` leaves out what a read back cannot tell apart, so the post-write comparison is not fooled: an empty list of records is not stored (nothing to put in a table), a routine never done has an empty `completions` array or none and comes back as the same thing either way, and the days of a routine are a set so their order does not matter.

### CareTables row cache

Care keeps the opened diary and journal rows in memory only, so a save need not decrypt every sealed row (one Keystore call each). The cache is used only while the sealed state, key object and each sealed table's row count and text length still match. Nothing is cached for a locked Care.

### CareTables sealing

Every Care table is sealed (REP-034). A phone that had sealed only the diary and journal keeps reading with that scope until `seal` converts the rest, marked by `care_sealed_all`. The days a routine was ticked move inside its sealed row, because `care_routine_completion` has a plain date column; the table stays, empty, so no schema change is needed.

The sealed marker is never cleared. Sealing runs in one transaction and reads the whole document back equal. Without a key nothing is written. Exceptions are caught inside the transaction body because one leaving a nested transaction would roll back the outer one. Afterwards a vacuum and checkpoint remove old plain text from free pages and the log, retried until it succeeds.

## `data/src/commonMain/kotlin/app/pokeplan/data/HealTables.kt`

### HealTables.isSealed marker

The Heal sealed marker (`META_HEAL_SEALED`) is set once by `HealTables.seal` and is never cleared, not even by `HealTables.clear`, so a sealed Heal stays sealed after an erase.

### HealTables.locked never throws

`HealTables.locked` reports whether any stored Heal row is sealed and cannot be opened with this phone's key (a database copied from another phone, or no key on this run). It is always false while the rows are in clear. It never throws so it is safe inside a transaction: an exception inside a nested transaction would roll the outer one back.

### HealTables.activate

`HealTables.activate` starts HEAL in its tables: the document (null on a fresh install) is split into rows, every row is read back and the assembled document is compared with the given one; the active marker is set only when they are equal, all in one transaction, so a difference leaves the database exactly as it was. Already active does nothing.

### MintTables opened rows

Each row's first decryption is a Keystore call, and reading MINT made one per row at every open, about three seconds on the owner's phone while everything else waited on the store lock (diagnostics, 24 December 2026). The opened text is kept in memory against the sealed text it came from. A changed row has a new sealed text, so nothing here needs checking against the database. It is dropped when the key changes and when MINT records are erased, and it is never written anywhere.

### HealTables row cache

Heal keeps opened rows in memory only so a save need not decrypt every row, which took seconds on a phone with hundreds of rows (owner, 21 November 2026). The cache is dropped when the sealed state, key or any table's row count or text length no longer matches. Reading already opens every row, so no separate locked check is run first.

### HealTables.scrub

After sealing, a vacuum and a truncating checkpoint remove the old plain text from the file. A failure leaves it recoverable, so it is retried at every start until it succeeds. The done marker holds no figure, date or path.

## `data/src/commonMain/kotlin/app/pokeplan/data/LinkTables.kt`

### LinkTables.activate

`LinkTables.activate` starts LINK in its tables: the document (null on a fresh install) is split into rows, every row is read back and the assembled document is compared with the given one; the active marker is set only when they are equal, all in one transaction, so a difference leaves the database exactly as it was. Already active does nothing.

## `data/src/commonMain/kotlin/app/pokeplan/data/LiveDocuments.kt`

### LiveDocuments.normalizer

`LiveDocuments.normalizer` is the app's own check of a save (what `GameStore` does to every save it loads: numbers back in range, the Poké merge, one place per Pokémon, habits merged), `(document, nowMillis) -> document`. The app sets it so `:data` does not depend on the app model. It runs only on a save that did not come from the app's own writes: the one being moved into the Pokémon tables and a restored backup. Without it those documents are taken as they are and a save the tables cannot represent is refused.

### LiveDocuments.movePlanToTables

`LiveDocuments.movePlanToTables` moves PLAN's part of the save from its row into PLAN's tables once: the rows are written and read back equal to the document, the marker is set, the whole old row is kept under `aside:save:plan:<millis>` (never deleted) and the `save` row keeps only what is not PLAN's, all in one transaction so a failure leaves the save row as the live save. It does nothing once done, so it can run on every start.

### LiveDocuments.movePokemonToTables

`LiveDocuments.movePokemonToTables` (schema 6, REP-014) moves the player's side of the save into the shared Pokémon, Bag and ledger tables once, after PLAN's move. The save first passes through `normalizer`, then is written as rows; the balances become one opening-balance event and nothing is paid. The whole save is read back and compared with the normalized one, the marker is set, the old save is kept under `aside:save:pokemon:<millis>` (never deleted) and the `save` row keeps only what is neither PLAN's nor the player's, all in one transaction: any difference, or a save the tables cannot represent, rolls everything back and the rows stay the live save. It does nothing once done.

### LiveDocuments.moveCareToTables

`LiveDocuments.moveCareToTables` moves the Care document from its row into Care's tables once: the rows are written and read back equal to the document, the marker is set and the old row is kept under `aside:care:tables:<millis>` (never deleted), all in one transaction, so a failure leaves the document row as the live Care save. It does nothing once done, so it can run on every start.

### LiveDocuments.moveHealToTables

`LiveDocuments.moveHealToTables` starts HEAL in its tables once. HEAL has no earlier home, so on a normal start only the marker is set and every later `write("heal")` goes to the `heal_*` rows. A `heal` document row that already exists (a backup restored before this ran) is imported, read back equal and kept aside under `aside:heal:tables:<millis>`. A failure leaves the database as it was and is tried again at the next start.

### LiveDocuments.moveMintToTables

`LiveDocuments.moveMintToTables` starts MINT in its tables once, exactly as `moveHealToTables` does for HEAL: nothing to move on a normal start, a `mint` document row left by a restore is imported, read back equal and kept aside under `aside:mint:tables:<millis>`. A failure leaves the database as it was.

### LiveDocuments.moveLinkToTables

`LiveDocuments.moveLinkToTables` starts LINK in its tables once, exactly as `moveBaseToTables` does for BASE: nothing to move on a normal start, a `link` document row left by a restore is imported, read back equal and kept aside under `aside:link:tables:<millis>`. A failure leaves the database as it was.

### LiveDocuments.moveBaseToTables

`LiveDocuments.moveBaseToTables` starts BASE in its tables once, as `moveHealToTables` does for HEAL: nothing to move on a normal start, a `home` document row left by a restore is imported, read back equal and kept aside under `aside:home:tables:<millis>`. A failure leaves the database as it was.

### LiveDocuments.eraseKeptCopiesAndHolds

A full-device erase, after the stores have written their blank state, also removes every copy kept aside by a migration or a restore (they hold the old documents whole) and every held reminder (`LiveDocuments.eraseKeptCopiesAndHolds`, one transaction). It leaves the live documents alone (the stores own those) and the daily backup files (the platform deletes those).

## `data/src/commonMain/kotlin/app/pokeplan/data/MintTables.kt`

### MintTables.locked never throws

`MintTables.locked` reports whether any stored Mint row cannot be opened with this phone's key (a database copied from another phone, or a lost key). It never throws so it is safe inside a transaction: an exception inside a nested transaction would roll the outer one back.

### MintTables.activate

`MintTables.activate` starts MINT in its tables: the document (null on a fresh install) is split into rows, every row is read back and the assembled document is compared with the given one; the active marker is set only when they are equal, all in one transaction, so a difference leaves the database exactly as it was. Already active does nothing. It first calls `cipher()` so it refuses to start without the key.

## `data/src/commonMain/kotlin/app/pokeplan/data/PlanTables.kt`

### Tables.write transaction contract

`PlanTables.write` (and the other `*Tables.write` methods built on `RecordRows`) must only be called inside one of the store's transactions: it diffs and changes rows one by one and relies on the caller's transaction for atomicity.

### plan_series keys and day

A series record has no id of its own: the key is the series id carried by its `template`, and its day column is the start of its recurrence rule, or its creation when it has none.

### PlanTables.canonical

`PlanTables.canonical` drops what a read back cannot tell apart before a save is compared with what was read: an empty list of records or days is not stored and comes back as the model's own empty default, and a day set is a set, so its order is ignored.

### PlanTables row cache

Plan keeps the last written rows to see what changed without reading every table. The cache is used only while each table's row count, text length and sum of row ids match, so a rolled back write is noticed too.

## `data/src/commonMain/kotlin/app/pokeplan/data/PokemonRepository.kt`

### PokemonRepository.placeOf null

`PokemonRepository.placeOf` returns null for a Pokémon in the PC, but also for one on a WORLD expedition team or helping a GEAR tool, because those modules keep their own records of that place and the `pokemon_place` table has no row for it.

## `data/src/commonMain/kotlin/app/pokeplan/data/PokemonTables.kt`

### PokemonTables.write contract

`PokemonTables.write` must run inside a transaction and takes `rest`, the other part of the same save, so it can refuse a Pokémon that is in two places (a World team or GEAR helper in `rest` plus a row here) before anything is written. Only rows that changed are touched, and the balance and the Bag move through one ledger event.

### Legacy global Guardian list in a restored save

A module's Guardian slot is that module's index in `GUARDIAN_MODULES` (since 0.158.0). A save that still has the old global Guardian list, for example a restored backup from an older build, has it read into the free module slots in order, which are the slots the old rows had.

### PokemonTables row cache

`PokemonTables` keeps the last written Pokémon rows, so a save need not read every row back to see what changed (about half the time of a save with 1,000 or more). They are kept only after the commit, so a rolled back save is never remembered. Each copy carries a turn number that every other writer moves on (`changed()`), and SQLite's `data_version`, which notices a write from another connection. On any mismatch the rows are read as before. `data_version` needs one lasting write connection, as Android has; the desktop file driver opens one per transaction. New code that writes `owned_pokemon` must call `changed()`.

### PokemonTables.begin

`PokemonTables.begin` marks the player's side as living in the tables after `write` has put the save in as an opening balance. It refuses tables that already hold Pokémon or ledger rows, because those are a legacy import and not this save; the caller reads the save back and compares it before the transaction ends.

### PokemonTables.clear keeps the ledger

`PokemonTables.clear` erases the Pokémon, their places, the Dex and the single values in one transaction but not the reward ledger, which is append-only history.

### pokemon_place write order

In `writePlaces`, every place that moved or went away is removed before the new ones are inserted, so a slot that another Pokémon takes over is free when it is written (`pokemon_place` has a unique slot per kind and ref).

### Pokemon fields without a column

A Pokémon field without a column is kept whole in `extra_json`; so is the `partyId` of a Pokémon that is not in a party. It means nothing there, but it must come back unchanged on a read.

### Collection positions

Positions in `owned_pokemon` are kept as they are so a change touches only its own row; they are renumbered from 1 only when an insert in the middle or a reorder makes the old numbers disagree with the list.

### PokemonTables.canonical

`PokemonTables.canonical` drops what a read back cannot tell apart, so a save can be checked for coming back equal: a set is a set (its order is not kept) and a Bag entry of zero is not a stack.

### Canonical Guardians

In the canonical form the Guardians are per module: the old global list counts as the first free modules in order, and an empty list or map is the same as none, so an old save and the same save written per module compare equal.

## `data/src/commonMain/kotlin/app/pokeplan/data/Records.kt`

### OwnedPokemonRecord.position

An `OwnedPokemonRecord.position` of 0 asks `PokemonRepository.add` to put the Pokémon last in the collection's list; otherwise it is the place in the order the Pokémon were owned.

## `data/src/commonMain/kotlin/app/pokeplan/data/Sha256.kt`

### Sha256 in plain Kotlin

`Sha256` is a plain Kotlin implementation because the common source set has no hash function; it gives an import its identity and checksum.

## `data/src/commonMain/sqldelight/app/pokeplan/data/Data.sq`

### owned_pokemon origin columns

`origin_how` and `origin_region` are the lookup columns of a Pokémon's origin, the way it joined the collection; both are null for Pokémon from before the origin was recorded.

### dex_history

The Dex history (species and forms ever seen, caught or owned as a shiny) survives a transfer, so a Pokémon leaving the collection never takes its Dex entry with it (`POKEMON_ECOSYSTEM.md` section 5).

### care_dismissed_visitor

Visitors the player sent away are kept in their own table so that a dismissal can be undone; visitors in the meadow and queue are stored in arrival order.

## `data/src/commonMain/sqldelight/migrations/5.sqm`

### Migration 5 pokemon_place carry-over

Migration 5 to 6 carries the old party, buddy and Guardian rows into `pokemon_place` by the app's own priority (Guardian, then buddy, then party), so a Pokémon the old tables had in two places keeps the first and is dropped from the others.

## `data/src/javaMain/kotlin/app/pokeplan/data/LiveBackup.kt`

### LiveBackup folder layout

A `LiveBackup` backup is one folder per backup (`<millis>/save.json`, `care.json`, ...) with a `DONE` marker written last, so a folder cut short is never used. It reads the database in one transaction so it is consistent, files are sealed when a cipher is given, and with `requireSeal` no backup is taken at all while there is no cipher, rather than written in clear.

### LiveBackup.hasRoomFor

`LiveBackup.hasRoomFor` asks for twice the backup's size plus a margin, because a file is written beside the copy it replaces; a backup is skipped, never half written, when there is not that much room.

### LiveBackup.restoreNewest key fallback

LiveBackup.restoreNewest restores the newest backup that can be opened: a backup sealed with a Keystore key this phone no longer has is passed over in favour of the one before it, so a lost key does not block a restore.

## `data/src/javaMain/kotlin/app/pokeplan/data/BackupArchive.kt`

- One PBKDF2 key per file, not per entry: 600,000 rounds for each photo would take minutes.
- Each entry is sealed with its own path as associated data, so entries cannot be swapped.
- Photos are written one at a time so a large archive is never one string in memory.
- The manifest is in clear, like the older format. It holds the date, names and checksums only, so a file can be checked and described before the passphrase is typed.
- Since version 3 every document is sealed. `locked` keeps the rule for older files in one place: in version 2 only the private modules were.
- `upTo` reads a stream by hand because `InputStream.readNBytes` is only on Android 13 and later.
- `write` answers how many LINK photos it could not read, or null when a document could not be opened. A missing photo never stops a copy, because the rest is worth having (REP-318).

## Files a copy misses

`LiveDocuments.withFiles` reads and opens each note file and recipe photo, so it finds a file that is there but cannot be opened. `missingFiles` only asks whether each file exists: it runs in the daily backup and after a restore, where opening every file would take too long. `LiveBackup` keeps the counts in a `MISSING` file beside `LEFT`.

## `data/src/javaMain/kotlin/app/pokeplan/data/UpgradeBackup.kt`

- A copy of the file, not of the documents: the queries of the new version do not fit the old tables, so the documents cannot be read before the upgrade.
- Not sealed with the backup key. It sits beside the database, which is no more sealed than the copy, and a copy that needs a key would be lost with it. Private rows keep their own seal.
- `VACUUM INTO` would do it in one step, but needs a newer SQLite than Android 8 to 10 has. So the write-ahead log is folded in first, and the copy is refused while anything is left in it.
- The version is read from the file's header. It only ever goes up, so a header at the current version needs no second look, and a normal start opens nothing extra.
- A damaged database is not copied: it must not replace a good copy. The usual recovery handles it.
- `PUT_BACK` is written before the database is touched. Whatever a kill leaves behind, the next start does it again from the copy.
- With no room for a second file, the copy itself is moved into place: the data back in use matters more than the spare.
- `deleteClear` goes by what the database said about sealing when it was copied. A rule on the run alone would also delete the copy after a restore into a new database, which seals itself too.

## `data/src/javaMain/kotlin/app/pokeplan/data/OffPhoneBackup.kt`

### BackupFolder.write contract

BackupFolder.write always creates a whole new file and the name never exists yet; OffPhoneBackup relies on this so a failed copy never overwrites or touches an earlier one.

### OffPhoneBackup.run device ciphers

OffPhoneBackup.run takes the phone's Mint and Heal ciphers (their rows are stored sealed to this phone) and opens them to seal again under the passphrase. If BackupBundle.portable returns null, one of them cannot be opened here, and nothing is written.

## `data/src/javaMain/kotlin/app/pokeplan/data/Pbkdf2Sealer.kt`

### Pbkdf2Sealer text format and passphrase normalisation

Pbkdf2Sealer texts are `p1.<salt>.<iterations>.<iv, ciphertext and tag>` with URL-safe Base64 parts (so none contains a dot). The passphrase is NFKC-normalised first, so the same words typed on another keyboard open the same backup. The context string is AES-GCM associated data, so a text sealed for another use never opens here. PBKDF2WithHmacSHA256 and AES-256-GCM are available on every supported Android (API 26 and later) and on the JVM.

### Pbkdf2Sealer iteration cap on open

The iteration count is read from the file being opened, so Pbkdf2Sealer refuses a count above MAX_ITERATIONS (and below 1) instead of running it: a crafted backup file must not be able to make the phone work for minutes.

## `data/src/jvmTest/kotlin/app/pokeplan/data/LiveDocumentsTest.kt`

### Released schema 1 file has no user_version

The committed SQLDelight schema dump (databases/1.db) carries no PRAGMA user_version, while a released database had it set to 1. Tests that open it as a released database must set user_version = 1 themselves.

## `data/src/jvmTest/kotlin/app/pokeplan/data/MintTablesTest.kt`

### MintTablesTest write counting

With progression on, a logged Mint record also marks itself paid, which is a second write. The write-count test turns progression off so it counts plain saves only.

### Sealed cell plain text search

A sealed cell is random base64 in which a short secret can appear by chance, so the test searches only what is outside the sealed cells.

## `data/src/jvmTest/kotlin/app/pokeplan/data/PokemonTablesTest.kt`

### Poke balance is the ledger sum

The Poke balance equals the sum of the ledger entries, and each change is an event of its own that is never edited or removed. The opening balance is its own event.

### Pokemon places when old tables hold several

When old tables put a Pokemon in several places, the first place by priority wins (Guardian, then buddy, then party) and the others are closed up behind it so the one-place rule holds.

## `data/src/jvmTest/kotlin/app/pokeplan/data/PortableBackupTest.kt`

### PortableBackupTest clear-text check

The clear-text check searches for "PHP" with its JSON quotes: three letters can turn up by chance inside any base64 text, the quotes cannot, so the check does not fail at random.

## `data/src/commonMain/kotlin/app/pokeplan/data/RecordRows.kt`

### RecordRows long rows

Android fails to read a row larger than its 2 MB cursor window, which a Link photos row can reach. Long rows are read in slices and joined. The slice size stays under half the window even at 4 bytes a character. The stored row is never changed.

## `data/src/javaMain/kotlin/app/pokeplan/data/RetiredBaseRecords.kt`

### RetiredBaseRecords

Retired home projects and notes are erased only after a backup that holds them has been written, so a failed backup deletes nothing and the next start tries again. A restored old backup is cleaned the same way.

## `data/src/jvmTest/kotlin/app/pokeplan/data/GuardianModulesTest.kt`

### Guardian slot order

The pokemon_place table stores a Guardian's slot number, not its module, so the slot order in data must always equal the module order in pokemon-core. Reordering either list would give Guardians the wrong module. data cannot depend on pokemon-core, so the JVM tests check it.

## `data/src/commonMain/kotlin/app/pokeplan/data/LinkTables.kt`

### Sealing LINK (REP-043)

Documented in `docs/pokelife/ARCHITECTURE/DATA_AND_MIGRATIONS.md`, "Sealing". Photo files are sealed before any row, and each file says by its first four bytes whether it is sealed, so an interrupted run leaves every picture readable and is finished at the next start. The rows, the kept copies and the marker change in one transaction that must read back equal. A save checks for the key before it writes any photo file. Opened rows are cached, as in `CareTables`, so a save does not make one Keystore call per row. Kept copies are sealed one at a time because each holds its photos.

## `data/src/commonMain/kotlin/app/pokeplan/data/LiveDocuments.kt`

### LINK in a snapshot

`snapshot(linkClear = true)` is only for a backup that seals every whole file itself. Daily copies keep a sealed list of photo IDs with the LINK document. Each numbered photo file carries its ID inside the seal. Opening checks every file before replacing records. A saved copy exported later reads those files, even when the live collection has changed.

When a restore keeps the old LINK document aside, it stores each file separately under `aside:link:<time>:photo:<index>` in the same transaction. The index is the position among distinct file IDs in document order. A conflicting incoming photo gets a new ID so the old file survives both rollback and a later undo. If the transaction fails, only files created for that attempt are removed.

## Note attachments

- Picture and PDF bytes are sealed files outside the notes document. The daily copies on the phone leave them out (eleven kept copies of 30 MB each would fill the phone), so the sweep waits 35 days, longer than the oldest copy.
- A copy that leaves the phone carries them inside the notes document under `blobs`, so the passphrase seals them with the words. A restore puts them back into files before the document is written.

## Saved places

- Places, their tracker marks and place reminders live in one sealed document, so tasks and trackers need no schema change. It is read again before every change, because a geofence can write it while the app is open.

## Records this phone cannot open (REP-300)

- A null from `RowCipher.open` means a wrong key or damaged text. Anything else the keystore throws is a fault, asked three times and then thrown as `KeyFaultException`. Reading a fault as null once made a full module look empty, and the next save moved the real rows aside.
- `write` on a sealed module throws while its rows cannot be opened. `startOver` is the only way rows are set aside, because only the player's own choice or a restore says the old rows may leave their place.
- A set-aside copy holds each row's key and position with the sealed text, so it can be put back. The older format held the text alone.
- `canOpen` catches inside the transaction body. An exception that leaves a nested transaction rolls the outer one back, even when it is caught.
- `DataStore.transaction` throws when the outer transaction was rolled back without an exception. A reward note that could not be paid once undid whole saves that were reported as saved.
- `replaceAll` lets a key fault through, so a restore that meets one changes nothing instead of leaving a module out.
- `LiveBackup` names what a copy left out from the copy itself, because a key that answers a moment later would hide the gap.
- `markInUse` is set before a database is handed to the app. A recovery only ever deletes a database without that mark.
