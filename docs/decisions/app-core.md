# Decision records: app-core

Moved here from code comments in the comment audit (21 November 2026). Each entry is a decision, rule or constraint that
the code alone does not show. Entries are grouped by source file; a line saying "Documented in" means the owning doc
already holds the rule and the entry only points to it.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/AppData.kt`

### AppData.activeDays

AppData.activeDays holds the days that keep the daily streak going: a day with a paid task or a finished focus session. `Streaks.daily` reads it together with rest days, the 4am day rollover and the perks' extra forgiven days.

### AppData.seenSpecies

AppData.seenSpecies records species the player has seen without necessarily catching them (a friend's buddy, a quest's Pokémon). Once seen, a species stays seen, like caught ones.

### AppData.shownCalendars

AppData.shownCalendars holds the ids of the phone's calendars shown on the day timeline. Calendar ids differ per device, so the field is device-specific and left out of the data export.

### GearTimer.endsAt

GearTimer.endsAt is the wall-clock time (epoch milliseconds) a running timer ends at; 0 means it is not running.

### GearTimer.pausedLeftMs

GearTimer.pausedLeftMs is the time left while paused, in milliseconds; -1 means the timer is not paused.

### GearStopwatch.laps

GearStopwatch.laps stores each lap as the total elapsed time at that moment, not the split since the previous lap.

### WakeAlarm.since

WakeAlarm.since is when the alarm was last turned on or changed. Moments before it never count, so an alarm set at 9:00 for 7:00 does not ring as a late one. A changed `since` also ends a snooze of the older version.

### WakeAlarm.onceOn

An alarm with no days rings once, on the date in onceOn, at its clock time wherever the phone is then. After that it turns itself off and stays in the list.

### WakeAlarm.skip

WakeAlarm.skip is the one date a repeating alarm stays quiet. It is cleared once that moment has passed.

### WakeShelf.rung

WakeShelf.rung remembers the last moment each alarm rang for, so a phone clock that is set back a few seconds does not ring it twice, while the same clock time in another zone still rings.

### GearData.manualRates

GearData.manualRates are rates the player typed (a money changer's quote), by currency code, in units of that currency per one unit of the home currency.

### GearData.unitFavorites

GearData.unitFavorites stores starred unit pairs as `category:from>to`; unitDecimals is how many decimals results show.

### GearData.pickerWeights

An option of the Picker with no entry in GearData.pickerWeights weighs 1; history is kept only while pickerHistoryOn is set.

### GearData.clockZones

GearData.clockZones is empty until the World clock is first opened, which then shows a few default places. seaLevelHpa is the sea-level pressure in hPa the Barometer tool used to estimate height; the tool was removed on 29 November 2026 and the value is kept as saved data only.

### GearData.soundOffsetDb

GearData.soundOffsetDb is added to the level below full scale to estimate a sound level in decibels; a phone microphone is not calibrated, so the Sound meter is an estimate the player can adjust.

### GearRates

GearRates.perUsd gives units of each currency per one US dollar, normalised to the dollar whatever base the rates service used. fetchedAtMillis is when this device got them (0 for a cache from before it was kept). They are reference rates, not what a bank, card or money changer gives.

### Settings.sound

Settings.sound is a master switch kept from the old Sound toggle: when off it silences effects and cries, and moving a volume slider turns it back on.

### Settings.criesVolume

Settings.criesVolume is 0 to 100; -1 means cries follow effectsVolume, which is the value of every save from before the separate cries setting existed.

### Settings.appBackground

Settings.appBackground is "day" (the time-of-day gradient) or the name of a scene or dungeon town; a veil keeps text readable over a scene.

### TaskSeries.firstTaskId

TaskSeries.firstTaskId is the plain task the player turned into a repeating one: it stays the task of its own day and is not an instance, so it keeps the minimum-age rule, but it still shows that it repeats.

### AppData.streakAt

AppData.streakAt is the single place the daily streak is computed, for the app and the evening reminder alike: the day turns over at Streaks.ROLLOVER_HOUR and the perks forgive extra missed days.

### StepWalk

StepWalk tracks a steps evolution from the phone's step counter (steps since it was switched on). A counter that goes down means the phone restarted; the walk then continues from the new count and nothing is lost.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/AppDataMigrations.kt`

### AppDataMigrations

An internal class over two lambdas, `nowMillis` and `today`: each migration takes an `AppData` and returns an `AppData`, and the clock is the only thing it reads, so a test can run one without a `GameStore`, storage or a real clock. Moved out of `GameStore` in 0.282.3 with no change in what any of them does.

### AppDataMigrations.migratePoke

World's old balance (`WorldData.legacyPoke`) is read once during the Poké merge and then set to 0 and never written again.

### AppDataMigrations.migrateRoles

Saves from before Pokémon roles were split used the buddy as Plan's lead. The buddy stays the global buddy and also becomes the lead of Plan's party if it is in that party, so nothing changes for the player; from then on the two are chosen separately. Care's lead already was a party lead.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/BuddyMood.kt`

### ReactionIcon

Buddy reactions show one icon above the head, as the Mystery Dungeon games show a feeling: a status icon where the games have one and a real item icon or Pixelarticons glyph otherwise. `key` is the stable name a widget keeps between runs.

### BuddyEvent

The buddy answers events with one icon above its head, like a game emote, and never with sentences: no permanent speech bubble, no needs and no mood meter.

### BuddyReaction

A pet or a berry makes the buddy show one icon, chosen from how that Pokémon is: its bond style (from its nature) decides most of them, its type adds flavour (a flame for Fire, a bolt for Electric) and the hour of day sometimes adds a sleepy or bright one. Never words, and never anything that reads as the buddy being unhappy.

### BuddyEventNow

BuddyEventNow pairs a BuddyEvent with the time its reward was paid, so a screen can celebrate it once instead of every time it is opened.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/Counters.kt`

### PeriodCounter

A PeriodCounter is a tally in AppData.counters for one period, named by its first day (for example `mq-2026-10-30-walk`: family, day, optional detail). Setting it drops the family's keys for other periods so the map never grows. The key format is part of the save: keep it.

### PeriodCounter.isOtherPeriod

Counter families can share a name prefix (`mq-` and `mq-reroll-`), so a key belongs to a family only if a date follows the prefix.

### Counters.WELCOME

The welcome-back gift counter is keyed by the last active day before the absence, so the gift pays once per absence.

### Counters.MAGIC_GUARD

The Magic Guard counter is keyed by the first day of the week, so it pays once a week.

### Counters.TOWN_FINDS

The counter for today's finds on the launcher town's floor holds one bit per find to record which are collected.

### Counters.mint

Mint counters are keyed per period: the day for a reconciled account, the first day of the week for a review.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/CrashLedger.kt`

### CrashLedger

A launcher that crashes at start is restarted by Android at once, so more than two crashes within a minute mean the normal screen cannot be trusted. The launcher then starts in safe mode (a plain list of installed apps and the crash log to copy) instead of looping. The logic is pure; the Android app keeps the encoded times in its preferences.

### CrashLog

A crash log holds the time, version and the exception types and where they were thrown, but never the exception message, because a message can carry what the player wrote or saved. This is the same rule as the rest of the app's logs.

### CrashLog app frames

A crash log keeps the app's own frames as well as the top ones. The top frames say where it died and the app's frames say who asked. The first out of memory log ended inside the JSON writer, 40 frames away from the caller.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/ExactInput.kt`

### ExactInput.parseMinuteOfDay

parseMinuteOfDay accepts `24:00` as 1440 only when allowEndOfDay is set, for the end of a block that runs to midnight.

### ExactInput.parseDurationSeconds

parseDurationSeconds reads a bare number in bareUnit (minutes for an estimate, seconds for a short timer). `1:30` is hours:minutes when bareUnit is minutes and minutes:seconds when it is seconds; `1:30:00` is always hours, minutes, seconds.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/FormDex.kt`

### FormDex.caught

Saves from before the form dex know only the species. A species caught then, with no form on record and none owned now, counts as having its default form.

### FormDex owned cache

The last computed result is kept and matched by the owned list's reference. It is read and written without a lock on purpose: the worst outcome of the race is one extra scan.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/GameStore.kt`

### GameStore.update

GameStore.update runs under SavedDocument.update, which holds the document's lock from reading the state before the change until the save, so two threads never start from the same state.

### GameStore.renameBaseLock

The module HOME was renamed BASE on 13 November 2026. A screen lock saved under the old name "HOME" is rewritten to "BASE" on every update, so players keep their lock after the rename; do not drop the HOME mapping while old saves can exist.

### GameStore.foldPoke

The Poké balance is `PlayerState.coins`, written by the ledger. World's rules hold no balance: what they earn arrives as `WorldData.pokeEarned`, which the store adds to the coins and clears in the same update, and the rules that spend are given the balance and charged by the store. `worldPay` reads pokeEarned itself in the same update for the reward log and the ledger note.

### GameStore.exportJson

The data export holds the player's own data, so it includes the Picker's list and what the Pokégear tools remember. It leaves out the calendars shown (device-specific) and the public exchange-rate cache.

### GameStore.start

GameStore.start returns at once if the save is already onboarded, because a second tap on the last onboarding line must not start the game twice.

### GameStore.sees Guardians screen

Feature visibility follows the trainer rank, except that the Guardians screen also opens as soon as the player owns one Guardian (a legendary or mythical from the World opening or a quest), whatever the rank. That way the Pokemon is listed somewhere reachable, its slot still waiting for the rank, and the PC does not hide it.

### GameStore.worldSummary

worldSummary holds what the World teams brought back since the player last dismissed the report. It is kept in memory only, because the reward log is the record, and is null when nothing came.

### GameStore.WORLD_SOURCE

GameStore.WORLD_SOURCE ("World") is the reward-log source for what WORLD gives, such as a recruit or the Guardian. It is not an egg, so entries with this source get no hatch scene and no hatch reaction, and the buddy's event logic ignores any hatch in them.

### GameStore.CARE_LOG_PREFIX

GameStore.CARE_LOG_PREFIX ("Care: ") starts every Care entry in the reward log. The entry names only the kind of moment, never what it was, so the log carries no routine, diary or mood text.

### GameStore.CARE_FRIEND_SOURCE

GameStore.CARE_FRIEND_SOURCE is the reward-log source of a befriended Care visitor. It carries the Care prefix, and unlike a Pokémon the World gives, its gift really is an egg, so it keeps the hatch scene and hatch reaction (MODULES/CARE.md section 6).

### GameStore.HEAL_LOG_PREFIX

GameStore.HEAL_LOG_PREFIX ("Heal: ") starts every HEAL entry in the reward log. The entry names only the kind of moment, never what it was, so the log carries no health detail.

### GameStore.MINT_LOG_PREFIX

GameStore.MINT_LOG_PREFIX ("Mint: ") starts every MINT entry in the reward log. The entry names only the kind of moment, never what it was, so the log carries no figure, account or merchant.

### GameStore.BASE_LOG_PREFIX

GameStore.BASE_LOG_PREFIX ("Base: ") starts every BASE entry in the reward log. The entry names only the kind of moment, never what it was, so the log carries no chore, area or supply.

### GameStore.OLD_BASE_LOG_PREFIX

GameStore.OLD_BASE_LOG_PREFIX ("Home: ") is what BASE reward-log entries started with before the module was renamed from Home (0.174.0). Entries with it in an old save are still recognised as BASE's, but new entries are never written with it.

### GameStore.LINK_LOG_PREFIX

GameStore.LINK_LOG_PREFIX ("Link: ") starts every LINK entry in the reward log. The entry names only the kind of moment, never what it was, so the log carries no person, date or follow-up.

### GameStore.LEDGER_NOTES_KEPT

GameStore.LEDGER_NOTES_KEPT (50) is how many LedgerNote records the save keeps. The database settles each note as it is written, so only the newest few are ever still waiting, which is why a small number is enough.

### GameStore.normalizeDocument

GameStore.normalizeDocument(text, nowMillis) returns a save as the app would hold it after loading it (every rule that tidies a save applied) and serialised again, or throws when it cannot be read. The live database applies it to a save it did not get from the app's own writes: the one it moves into the shared tables and a restored backup.

### GameStore.json classDiscriminator

GameStore.json uses the class discriminator "kind" because the rewards already have a field called "type". It is the same setting the reward engine uses over JSON.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/GrowthActions.kt`

### GameStore.setMoves

Choosing moves is free and can change any time (POKEMON_ECOSYSTEM.md 8.3), but the World teams are settled first so that floors already climbed count with the moves they were climbed with.

### undoFeed

Undo puts the candies back and restores the Pokémon; it is refused when the Pokémon changed in any other way since, the Bag has no room, or it was already taken back.

### levelUpMany and undoLevelUps

The page hands back the plan it showed. The plan is worked out again on the newest save inside one write, and nothing changes unless the same Pokémon still stand at the same levels for the same candies and the Bag still holds them. So a widget or a second window can never make it spend more than was shown, and candies are never taken without the levels.

`lastFeed` holds the latest feed or group. A group is undone whole or not at all: if one of them changed or left since, Undo is refused for all.

### undoItemUse

Undo returns the item and restores the Pokémon; it is refused when the Pokémon changed in any other way since or the use was already taken back, so nothing is lost or doubled.

### canHold

The held item goes back to the Bag, so a full stack of it means no swap. An item coming back from a Pokémon is never turned into Poké.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/LifePayments.kt`

### GameStore.link

A follow-up turned into a task pays through PLAN. LINK does not pay it while the task stands, nor after a paid task is deleted.

### GameStore.care payment

GameStore.care pays a Care moment into the shared world, at most CARE_DAILY_CAP of each kind a day whatever the Care module asks (each module's share is capped, POKEMON_ECOSYSTEM.md). It returns null when nothing was paid (not started, or capped). The reward log records only 'Care' and the kind of moment, never what the routine was.

### Care payment ledger id

CareEvent carries no id of its own, so the ledger event id is built from the kind, the day and the count paid that day. The same count never repeats on a day because the daily tally that caps payments also numbers them.

### GameStore.befriend dice

GameStore.befriend rolls the visitor egg (egg or direct join, IVs) from the device's own random source rather than from the visitor's seed, and makes at most BEFRIEND_DAILY_CAP friends a day. It returns null when nothing was paid.

### mintAll

Each Mint event id pays once, in the order given. Rows of a bulk import each pay their candy and Poké, but together they bring at most one Pokémon and mark no active day (owner, 22 December 2026).

### Playing is not a life action

Playing with a Pokémon pays its small reward and marks no day.

### kept

Reading, paying and recording happen in one update, so two calls for the same record cannot both pay. The shared save keeps an opaque key, never the module's record id (13.1: no source record id leaves its module's store).

### decide inside update

A payment is worked out from the save inside the update that writes it, so a change made by another writer is neither lost nor paid twice.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/PcActions.kt`

### transferMany

Each Pokémon is checked against what the transfers before it changed. A batch leaves one line in Recently, so thirty transfers leave a trace.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/TransferTally.kt`

### TransferTally

`AppData.transfers` answers how many Pokémon were transferred, when, from where and for how much, which the owner needs to judge the economy: a transfer removes the Pokémon and its origin, and Recently keeps only 50 entries. It is written in the same update as the transfer, so the two cannot disagree. Candy and Poké are what arrived, so candy past a full stack counts as the Poké it became.

It stays small: one sum for each of the last 90 days and one for each month, each with a count for each origin. `total` adds the months, never the days, which are the same transfers in more detail. Origins are kept by name as text, so an app that does not know a later origin still opens the save. `UNKNOWN` is a Pokémon from before origins were kept.

`since` is the day an app with the count first opened the save, not the day of the first transfer, so that a pace worked out from it is right. A save or a backup without the field starts at that day with nothing counted: earlier transfers cannot be recovered. It is part of the `save` document, so it needed no schema migration.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/Places.kt`

### Places.vacate

Places.vacate returns the save with a Pokémon out of every place it is in: no longer the buddy, in no party, not a Guardian, off its World team and not a Pokégear helper, so it ends in the PC. It does not re-derive party leads, so the caller must. A Pokémon whose World team is out on an expedition is left where it is.

### Places.guardiansToModules

Places.guardiansToModules migrates a save from before Guardians were per module (0.158.0): the old global slots, in order, become Plan's, Care's, Heal's, Mint's, Base's and Link's Guardian, which is the order the database already stored them in, so no table rows move, and the old list is emptied. A Pokémon that is not a Guardian species goes to the PC. Nothing is removed from the collection or paid, and running it again changes nothing.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/RewardLog.kt`

### RewardLog holds the pure reward-log rules (REP-107)

`RewardLog` (`add`, `noted`, `LOG_SIZE`, `LEDGER_NOTES_KEPT`) holds the rules that trim the reward log and the kept ledger notes; `GameStore` delegates to it. The grant, achieve and log call sites (about 20 callers of `log`) stay in `GameStore` and are left for a later pass. No rule or save change.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/StoreGrants.kt`

### GameStore.grantIn

grantIn is grantPokemon as one step of a larger update, so a 'grant once' flag and the Pokemon are written together. The widget and the app can both reach a grant, and whichever comes second finds the flag set and grants nothing (used by WorldActions for the Guardian and legends).

## `app-core/src/commonMain/kotlin/app/pokeplan/app/StoreLog.kt`

### GameStore.moduleEvent

moduleEvent returns the moment a module's lead celebrates on that module's page, counting only what that module paid. The prefix is the module's log prefix; null means Plan, whose rewards carry no prefix, so anything another module, World or a mini-quest paid does not count.

### Hatch moment excludes World

A Pokemon granted by the World is not an egg hatching, so rewards logged by the World source are excluded from the buddy's hatch moments.

### quietRewards

Rewards not yet announced are offered to a short message only when it can carry them: a hatch whose scene has not played waits for it, or the scene would be lost.

### markScenePlayed

A started arrival scene is saved, so opening the app again does not replay it.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/TutorialEggs.kt`

### TutorialEggs holds the pure tutorial egg rules (REP-107)

`TutorialEggs` (`offered`, `eggFor`) decides which tutorial egg is offered and which egg a tutorial gives; `GameStore` delegates to it. No rule or save change.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/World.kt`

### World.care null result

`World.care` returns null, not an empty list, when nothing was paid (Care not started yet, or today's share is used up), so a caller can tell "paid nothing" from "paid a reward list".

### World is an aggregate of five ports (REP-101)

`World` extends `CareWorld`, `HealWorld`, `MintWorld`, `BaseWorld` and `LinkWorld`, one port per module, and `GameStore` still implements `World`. Each module store takes only its own port, so a store can reach only the effort-event call meant for its module. Behaviour, rewards and the save are unchanged.

### World.ownedDecorations

`World.ownedDecorations()` returns the Secret Base decorations the player owns, which is what Base's room may place (BASE.md 9.5). A store that does not know the game, such as a widget, answers with an empty set, so Base then places nothing.

### World.visitorLuck

`World.visitorLuck()` is Care's Visitor luck as a percentage (a Double such as 5.0 means 5%), summed from the lead and party of Care's party; it is 0.0 for a store without a game.

### World.kept

A record that earns nothing else pays a small flat reward, once. The id names the record so the same record can never pay twice (owner, 12 December 2026).

### World.noteWritten

Writing a note pays nothing. It only counts the day for a quest, and the event carries no note id.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/base/BaseReminders.kt`

### BaseReminderKind keys

The `key` of each `BaseReminderKind` (chore, maintenance and the other kinds) is stable and must never be renamed, because it is part of a reminder's id; a renamed key would orphan alarms already scheduled.

### BaseReminders low-stock reminder

A low supply asks once, at the first reminder hour after it became low or after its last quantity adjustment. Once that hour has passed it asks nothing more, so a supply that stays low never nags.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/base/BaseStore.kt`

### BaseStore.updateSupply

`BaseStore.updateSupply` never changes a supply's quantity. The quantity changes only through `setQuantity` and `adjust`, each of which leaves an adjustment record, so every change of stock has a trace.

### BaseStore.restocked

Marking a restocking entry bought gives a supply its new quantity and removes the entry. A supply that is on the list only because it is low needs the new quantity, because nothing else takes it off the list; marking it bought without one is refused. It pays nothing.

### BaseStore.defaultFirstDue

A maintenance schedule added by name only gets its first due date as today plus one interval (a week for a one-time schedule), so a new schedule never starts due or overdue.

### BaseStore.updateSchedule

`MaintenanceSchedule.firstDue`, the date a schedule counts its repeats from, moves only when the next date or the kind of repeat changed. Renaming a schedule that started on the 31st therefore does not make it drift to the 28th. Records of work already done are never touched.

### BaseStore.setChoreRemind

Turning on a chore's own reminder also turns on Base's master reminder switch (Base, Settings, Reminders) if it is off, so that "Remind me" is always offered and a chore's reminder never silently does nothing (REP-029 a).

### BaseExport

`BaseExport` is the one place that knows which fields of the Base document belong to each `BaseKinds` kind. A new field of `BaseData` must be added to its kind here, or it is missed by export and erase.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/care/CareReminders.kt`

### CareReminders.upcoming

The list starts at yesterday because quiet hours can push a late routine reminder into this morning.

### CareReminders

Care's routine reminders go off at each routine's own time, on the days it is meant for, while it is not yet done that day. They are gentle: no repeats and no streak talk. The user chose the time, so Plan's rest days do not move it. Delivery follows the shared `ReminderPolicy`: global quiet hours (no module may bypass them) and a focus session, which holds a reminder until it ends.

### CareReminders.DAYS_AHEAD

Care's reminder alarms are set only `DAYS_AHEAD` (2) days ahead; the app sets them again on every change and after each fired reminder, so the window keeps moving.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/care/CareStore.kt`

### CareStore.completeRoutine

A routine ticked for today pays on the first tick of the day; ticking again after an undo never pays twice. A routine may also be ticked for yesterday, but that only records the completion: nothing pays and no rhythm is counted for a day that is over. Any other day is ignored.

### CareStore.visitors

`CareStore.visitors()` adds the arrivals since the last visit day the first time it is called on a new day, up to the room there is. The same list holds on this device all day because the day's arrivals are saved the first time they are seen.

### CareStore.arrive

`CareStore.arrive()` brings the day's arrivals and a possible reunion once per day. Care's landing page and the Meadow call it when they open, so the landing page knows a friend is back too; the visitor getters still do the same on first use for callers that skip it.

### CareStore.leaveVisit friendship of a joined visitor

A visitor that joins directly starts with the high friendship that only a direct join gives (RewardEngine befriend friendship), while a visitor that leaves an egg starts low. `leaveVisit` checks the hatched Pokemon's friendship to tell the two outcomes apart for the Friend record.

### CareStore.setMood

Today's one-tap mood (1 to 5) lives on today's diary card and keeps whatever else is on it; a card left with nothing is dropped. Setting or clearing a mood never pays, because Care journal and mood data stay private and never reach the world.

### CareStore.tidy save migration

Every Care save that comes in passes through `CareStore.tidy`: visitors of an old save get an id and their warm days become progress, so nothing earned is lost when the visitor model changed.

### CareStore days and pays

Once a day game rules turn over at 4:00 while records keep their calendar date. The reward id for a kept record never carries text or a mood. A check in pays by day, not by card, so clearing and filling it again pays nothing more.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/diag/Diagnostics.kt`

### Diagnostics and PerfTally

`Diagnostics` and `PerfTally` are pure and not thread safe; the platform recorder (`AndroidPerfRecorder`) wraps them in a lock. They hold numbers and code locations only, never player text or exception messages.

`PerfText.frames` and `CrashLog.format` keep the app's own frames: the top 8 frames plus every `app.pokeplan` frame.

### Diagnostics content

Performance diagnostics hold names and numbers only, never a title, note, amount, health value or person. With no recorder installed every call does nothing.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/gear/GearTimers.kt`

### GearTimers clock behaviour

A running Gear timer stores the wall-clock time it ends at, so it survives the app closing, the process dying and a reboot. If the phone clock is changed while it runs, the end moves with the clock (as the phone's own Clock app behaves), and a stopwatch never counts a clock set back as negative time. A Focus session is Plan state, not one of these timers, and a direct Gear timer pays nothing.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/heal/HealStore.kt`

### HealStore.export

`HealStore.export` returns the chosen kinds of Heal record (all by default) as readable JSON exactly as saved. Nothing of the game (Pokemon, Poke, Bag, rewards) is in it.

### HealStore.erase

`HealStore.erase(kind)` removes every record of that kind and nothing else: other kinds, the settings, Pokemon, Poke, the Bag and the other modules are not touched.

### HealStore.eraseAll

`HealStore.eraseAll` erases all of Heal's records but keeps its settings and what Field Research paid. `resetAll` is the separate full-device reset that also clears the settings.

### HealStore.pay rules

A typed record pays the flat record kept reward once, never for an import or for one that already paid a Heal event. Templates and period marks pay nothing, and medication records are private reference that never earn a reward beyond that flat one. Undoing a dose gives supply back only if logging it took one off. Heal never suggests a supply count.

### HealStore.huaweiKnown

The newest day already held is taken only from rows that the All data lists give (ranges, lengths, steps), not from the single value the Health page shows for today.

### HealStore water target

Heal has one water target. An active drinks a day goal fills it only while it is empty and is archived in the same step, so clearing the target later never fills it again.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/link/LinkReminders.kt`

### LinkReminderKind keys

The `key` strings of `LinkReminderKind` are stable because they are part of a reminder's id; renaming one would orphan reminders already scheduled.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/link/LinkStore.kt`

### LinkStore.setAvatar

A person's avatar is a Pokémon species id chosen by the player; 0 clears it. It is cosmetic and never pays.

### LinkStore.importContacts counters

The counters are reset at the start of each run of the update block, because the document update can run its change again after a write clash and each run must count afresh.

### LinkStore.setFollowUpRemind

A follow-up handed to Plan cannot ask for a LINK reminder, because Plan is its only reminder source after conversion; this avoids two reminders for one task.

### LinkStore.eraseAll

Erasing all LINK records keeps its settings and what Postcard Trail already paid; only resetAll (the full-device reset) also clears settings.

### LinkStore memory rewards

A new record pays the flat reward once, with an id holding only the kind and a random record id. A new memory pays once by how much it holds. Editing, importing or saving it again never pays.

### LinkStore anniversaries

A couple's anniversary is one shared record. When two people become partners, anniversaries on the same day merge (the older one wins, with its year and reminder) and a lone one becomes shared. Different days are left for the player to settle.

### LinkStore.saveMemory

A memory and every staged photo change are one write, so a refusal leaves the archive unchanged and Cancel is just not calling it. Photos of other memories are never touched, and a photo can only tag people the memory names. A kept photo stored as a file has empty data here because it was checked when added.

### LinkStore.repair

Repair never deletes a photo: photos whose memory is gone move into Recovered photos memories in one write. Erasing is final, so photo files no longer referenced go at once instead of after the usual grace.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/mint/MintReminders.kt`

### MintReminders.upcoming lookahead

Bill reminders are planned over lead plus DAYS_AHEAD days from today, because a due day that far ahead can have its reminder fall inside the days the scheduler looks at.

### MintReminders.stillWanted legacy refs

A reminder ref starting with 'plan:' was made for a single installment before bills became monthly (MINT.md 5.6C item 7). It is dropped so an alarm still scheduled with that ref is replaced by its monthly bill's reminder.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/mint/MintStore.kt`

### MintStore.noonOf

A record made for a day other than today is stamped at noon on that day in the phone's zone, so it keeps its day when the zone changes later.

### MintStore.updateAccount

An account's type may change only to another type on the same side (asset stays asset, liability stays liability). Its opening balance can be corrected because the balance is derived. Its currency changes only while it has no history, since every record and bill linked to it is in that currency (MINT.md 5.2).

### MintStore.deleteAccount

An account with any history cannot be deleted and is archived instead, so no transaction, reconciliation or bill loses its account (MINT.md 4.6).

### MintStore.deleteCategory

A category used by a transaction, split, budget or bill cannot be deleted and is archived instead, so no history loses its category (MINT.md 6).

### MintStore.updateTransaction

An edit cannot change the account's currency under a record, and an ADJUSTMENT record keeps its source so a reconciliation difference stays an explicit adjustment (MINT.md 15.2 item 8).

### Transactions tied to an installment plan

A transaction that an installment plan counts on (its purchase or an allocated repayment) keeps its type, amount and accounts; the player changes the plan instead (MINT.md 5.6A).

### MintStore.updateTransaction on closed accounts

Editing a record on an account closed since stays allowed so its history remains readable; the check runs with every account treated as active, so only the amount rules apply.

### MintStore.setTransactionStatus

Transaction status meanings: excluded stays in history but is left out of spending; voided is kept but counted nowhere. A plan's purchase record cannot leave POSTED while the plan exists.

### MintStore.planOfPurchase

The purchase record of an installment plan cannot be deleted or voided while the plan exists (MINT.md 5.6A); the plan must be deleted first.

### MintStore.updateBill

A bill's first due day and frequency change only while no occurrence has been settled, so no past occurrence is rewritten; with payments recorded they keep their old values (MINT.md 8.3).

### MintStore.updateInstallment

Only an installment that is unpaid and whose fee is not yet recorded can change its due day or fee, so nothing that already happened is rewritten; the installments stay in due-day order.

### MintStore.deletePlan

Deleting an installment plan leaves every record it made (purchase, fees, repayments, refunds) in place, unlinked, as ordinary records.

### MintStore.setProgression

Turning Ledger Research off stops new Mint rewards only; it never touches a record and never hides a feature.

### MintStore.erase

Erasing the accounts kind also removes the transactions and reconciliations that point at those accounts. Nothing else is touched: other kinds, settings, Pokémon, Poké, the Bag and the other modules stay.

### MintStore.eraseAll

Erasing all Mint records keeps its settings and what Ledger Research already paid; categories come back as the starting set so a fresh start can record an expense at once.

### MintStore captured alerts

A captured alert is only ever a pending proposal: it never posts by itself and never pays. An alert that no account claims waits for the player instead of being dropped. Removing captured records affects only pending ones.

### MintStore pending skips and import pay

A skipped pending record is kept as voided so the same days are not estimated again and a captured one is not proposed again. An imported file pays the flat record logged reward once per saved row in one save. The old status is read before the update because the update applies at once.

### MintStore balance checks

A plan purchase and schedule can be deleted together only when nothing has been recorded on them. A quick balance check records nothing. A reported balance of zero is valid, and a manual adjustment must say why, stored as its note, so the history stays readable.

### MintStore.quickFill

Filling a category pays the record logged event once per record, remembered by id so undoing and refilling never pays twice. A record that already paid pays nothing.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/plan/MiniQuestActions.kt`

### meetMiniQuest

A record that is the very thing a mini-quest asks for ticks it: logged once, seen twice (audit L4).

## `app-core/src/commonMain/kotlin/app/pokeplan/app/plan/Nudges.kt`

### Nudges.nextAt search window

The search over days 0 to 8 always finds the target time because nine consecutive days contain every weekday, so the error branch is unreachable.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/plan/PlanViews.kt`

### Reopening a linked task

A PLAN task whose record another module owns is reopened by taking back the owner's completion through the link owner. PLAN does not change the task itself, and syncLinks then shows it open again.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/plan/TaskLinks.kt`

### LinkState.Open.occurrence

`LinkState.Open` carries the title and planned day to show plus an `occurrence` key. A repeating chore moves to the next occurrence when its turn comes, so a linked PLAN task follows the chore's current occurrence, not a fixed one.

### GameStore.syncLinks

GameStore.syncLinks brings every task linked to another module's record in line with that record: words, day and state follow the owner, and nothing is paid or recorded in PLAN. A repeating chore's task moves on to the next occurrence, and a chore that is gone takes its projection with it (restorable, never the chore's data). It runs when the owner's data changes and when the app opens, and writes nothing when nothing differs.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/plan/TrackerActions.kt`

### settleGifts

A one-off event seen while it was still ahead brings one Mystery Gift when its day comes (`MODULES/PLAN.md` 8.7).

## `app-core/src/commonMain/kotlin/app/pokeplan/app/platform/`

### Platform ports

The 13 platform port files (backup, calendars, capabilities, contacts, device gate, file saver, haptics, integrations, message capture, motion, sensors, services, torch) are not UI, so they live in app-core and the stores can use them without depending on composeApp. `ui/media/MediaItem.kt` stayed in composeApp because `PhotoViewerConfig` takes the UI type `ModuleAccent`.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/platform/BackupAccess.kt`

### Automatic backups

The app takes one automatic backup a day and keeps the newest three (`BackupAccess.automatic`).

### eraseLeftovers scope

A full-device erase must also remove what the stores do not write blank: the daily backups, the copies a migration or restore kept aside, held reminders, and the old `save.json` and `care.json` rollback files. `BackupAccess.eraseLeftovers` does this and is a no-op where the platform has none.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/platform/Calendars.kt`

### CalendarSource is Android-only and blocking

`CalendarSource` reads the phone's calendars read-only (Google Calendar's among them once its account syncs on the phone). Only the Android app provides one. The reads can take a moment, so callers run them off the main thread.

### Calendar events filtering

`CalendarSource.events` returns events of the given calendars that touch the days from to to, with recurring ones expanded. Declined and cancelled ones are left out.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/platform/DeviceGate.kt`

### DeviceGate.leftAt

DeviceGate.leftAt returns when the app last went out of sight in epoch milliseconds, and 0 when it has not since the app started; callers compare it with the clock and the grace period, so 0 means no departure to measure.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/platform/FileSaver.kt`

### FileSaver.save return value

FileSaver.save and ImageViewer.share return a short human-readable string: a note on what happened, or an error message in words. The caller shows it to the player as is; there is no separate error channel.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/platform/Integrations.kt`

### HealthSource.granted

HealthSource.granted reports the record types Android currently allows the app to read; it is rechecked on every call and never remembered by the app, because the player can revoke access in Android settings at any time.

### HealthSource.request

HealthSource.request opens Android's own permission screen. Android may show it only a limited number of times, so a request can return without the screen appearing; done receives the kinds now allowed either way.

### HealthSource.read

HealthSource.read is read-only and fetches at most the last 30 days of the chosen record kinds; done gets the records, or null and a reason in words.

### HealthSource.revoke

HealthSource.revoke takes back every permission the app holds in Health Connect, but records already imported into HEAL stay.

### HuaweiReaderState.canSwitchItself

HuaweiReaderState.canSwitchItself is true only when screen reading can be turned on for a single read without opening Android's settings, which needs WRITE_SECURE_SETTINGS granted over adb; otherwise the player turns it on by hand in Accessibility settings.

### HuaweiReader browsing

Reading Huawei Health turns screen reading on only for the read and off afterwards. Browse yourself mode only captures what the player opens, never taps, scrolls or goes back, and switches itself off after 20 minutes (owner, 1 December 2026).

## `app-core/src/commonMain/kotlin/app/pokeplan/app/platform/Motion.kt`

### PhoneState.exactAlarms

PhoneState.exactAlarms is false when the phone does not let the app set exact alarms, so reminders and timers can arrive minutes late; Settings then tells the player. It defaults to true on platforms without the restriction.

### PhoneState.call

PhoneState.call only opens the dialer with the number typed in; it never places the call, the player does. Message and email likewise only open the composer.

### PhoneState.setAlarm

PhoneState.setAlarm hands a wake-up alarm for the given hour and minute to the phone's own clock app, which shows it for the player to keep. It then rings with the phone's alarm sound, even in Doze or silent mode, which an in-app reminder could not do.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/platform/Torch.kt`

### Torch.set

Torch.set returns whether the light is on afterwards rather than echoing the request, because the camera may be in use by another app and the light then stays off.

### Torch.observe

Torch.observe calls its listener on the main thread whenever the light goes on or off, whoever did it (another app or the system as well), and returns a function that stops listening.

### Torch.release

Torch.release turns the light off only if this app turned it on; a light another app switched on is left alone. It is called when the tool or the app is left.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/platform/Capabilities.kt`

### Capability detection

What a Pokégear tool needs from the device is found out at run time on Android and never inferred from the phone model's name. Every other platform reports none, so a tool that needs one says it is not available there instead of faking a reading.

### CapabilityStatus.granted

`CapabilityStatus.granted` is null when the capability needs no permission, true or false otherwise.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/platform/Sensors.kt`

### SensorMath.Tilt signs

`SensorMath.Tilt` is in degrees from gravity: `pitch` is positive when the top edge is up and `roll` is positive when the right edge is down.

### Barometer removed

The Barometer tool was removed on 29 November 2026 (`docs/pokelife/MODULES/GEAR.md 5.13`).

## `app-core/src/commonMain/kotlin/app/pokeplan/app/reminders/ReminderAdapters.kt`

### Bill, household and connection reminder snooze

MINT, BASE and LINK reminders offer one snooze, until tomorrow morning, because a bill, household or connection reminder is not a minute-by-minute matter. Nothing overdue repeats by itself.

### PlanReminderAdapter clock

`PlanReminderAdapter` makes the streak reminder and the Sunday recap only when it is given a clock. Without one (the default) only task reminders exist.

### ReminderCoordinator.schedule held requests

`schedule` returns everything the modules rebuild from their records plus the held requests (snoozes and repeats) whose source still wants them. A held request wins over a rebuilt one with the same id, so a snooze is not replaced by the original time.

### ReminderCoordinator.missed

`missed` returns the reminders that came due between the last plan and now without going off (phone off, or an alarm that came too late), rebuilt as planned at the earlier time with delivery rules applied. A reminder already delivered or no longer wanted is left out, only the latest per source and kind is kept (a daily routine missed three times is one reminder), and one the modules plan again under the same id is theirs. The caller holds each to go off at once and `onFire` checks it again.

### ReminderCoordinator.deliveredKey

A reminder counts as gone off by its id together with the time it was asked for (`id@atMillis`), so the next occurrence of a source that reuses one id is still owed.

### Rest days

A rest day is quiet in every module. Only medicine reminders still ring.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/reminders/ReminderPolicy.kt`

### ReminderModule.parse HOME alias

`ReminderModule.parse` maps the stored name "HOME" to BASE. A held reminder or an alarm written before the 13 November 2026 rename of HOME to BASE carries the old name and must still resolve.

### ReminderPolicy.MAX_PASSES

`deliverAt` repeats its focus-then-quiet-hours adjustment up to 4 times (`MAX_PASSES`): a focus end that lands inside quiet hours moves to their end, which a single focus window cannot cover again, so a few passes settle it and the loop cannot run forever.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/storage/SavedDocument.kt`

### SavedDocument unreadable save

`SavedDocument` is the one place a store's save is read. A save that is unreadable (damaged, or holding something the rules reject) never blocks the app and is never overwritten: it is kept aside with `Storage.keepAside` and the document starts again as empty. A readable save goes through the store's own `tidy` check.

### SavedDocument.open backup fall-back

An unreadable save is kept aside and the storage's copy from before its last write is used instead, and written back so the next write keeps a good copy, not the damaged one. Only without a backup does the document start empty.

### SavedDocument.update

`update` builds the next document from the current one and saves it as one step under the store lock, so another thread's change waits and neither starts from a document the other already replaced. Listeners are told after the lock is let go.

### SavedDocument.sync

`sync` picks up what another store in the process wrote to the same document (a widget's tap, a notification's Done) and tells the listeners. It is cheap when nothing was written, so it can be called on every tick.

### SavedDocument catch-up

If another store wrote the shared document since this one last read or wrote it, this copy is old, so a change must start from the saved one rather than overwrite it.

### SavedDocument.current

The document every store in the process should see is what could not be saved yet (`SharedDocuments.unsaved`), else what is on the disk.

### SavedDocument.writeLocked

The memory follows the disk: when a save throws, the document and every listener stay as they were.

### SavedDocument.reload

`reload` picks up a change another process made to the save (an Android widget). Nothing is written back, so the app never overwrites a widget's tap with its older copy, and a save caught half-written changes nothing.

### SavedDocument.decode exception

A `SerializationException` is an `IllegalArgumentException`, and so is a failing `require` in a rule on a decoded value, so catching `IllegalArgumentException` covers both a damaged save and one the rules reject.

### SavedDocument.catchUp never waits

The catch up runs on the main thread twice a second, so it never waits for the store lock and takes none when nothing was written. A report on 12 December 2026 showed freezes of 1 to 4 seconds from waiting here. Skipping unchanged documents avoids a full read and compare on resume.

### Write behind retries

A queued write is visible to other stores in the process until it is on disk. A failing write is retried because the screen already shows the change and the loss would only appear after a restart. A lasting failure goes into the diagnostics report without content and raises the failed signal.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/storage/Storage.kt`

### Storage.saved full phone

`Storage.saved` says whether the text is now on the disk. A false answer from a background write counts as a failed write (`StoreWrites.failed`), so the app says the change is not saved. It returns false when the storage could not keep it and chose not to throw (a full phone); the stores then carry on from memory and share that memory (`SharedDocuments`) until a save fits.

### Storage.keepAside

`keepAside` keeps a save that could not be read somewhere `save` will not overwrite, so it can still be recovered.

### Storage.loadBackup

`loadBackup` returns the save as it was before the last `save`, if the storage keeps one, to fall back on when `load` gives something unreadable.

### Storage.shareKey

`shareKey` names the document a storage holds, the same for every storage over that document in the process (the app's, a widget's, a notification's), so stores opened on the same key see each other's writes instead of saving an older copy over them. It is null for a storage nothing else opens.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/storage/StoreLock.kt`

### StoreLock

Every change to a store is made one at a time across all stores in the process: the app, a widget and a notification each open their own store on the same save, so a lock per store would not keep them apart. A store is changed from the UI thread, widgets, notification receivers and background work, and a change reads the document, builds the next and writes it, so two at once would start from the same document and the later write would silently drop the earlier. The lock is re-entrant so a change may call another store function, and changes are short.

### The decoded save is reused

Every widget, reminder and receiver opens its own store, and each open read and decoded the whole save while holding the store lock: 444 times in five hours on the owner's phone, often five in a second (diagnostics, 24 December 2026). The decoded value is kept against the revision it was read at, so a change or restore makes the next open read again, and any write to the storage clears it. Only the main save has a cache; it holds no sealed Heal or Mint row.

### Listeners have their own lock

Subscribing from the screen waited behind whatever held the store lock, which froze a frame for over a second on the owner's phone. The listener list has its own lock. A change is assigned before the listeners are copied, so a listener added during a change either gets the call or already sees the new value.

The "lock ..." timings in the diagnostics report say how long opening, updating and reloading each document held the store lock.

### newStoreLock platforms

The platform lock is one re-entrant lock for the whole process on the JVM and Android, and none in the browser, where there is one thread.

### SharedDocuments.revision

`SharedDocuments` counts how many times each shared document (`Storage.shareKey`) was written by any store in the process. A store that last saw another number knows its copy is old. It is read and written only under the store lock.

### SharedDocuments.unsaved

`SharedDocuments.unsaved` holds the newest document of a key whose storage could not keep it (a full phone). Every store on the key reads it instead of the older one on the disk, so none writes the older one back over changes that live only in memory. The next save that fits clears it.

### Write behind queue

There is one write queue slot per file, shared by every store on it, so the newest text wins and stores cannot overwrite each other with older text. All of it is used under the store lock. A restore drops queued and unsaved text so the next read sees the disk. Encoding is lazy to keep it off the calling thread.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/world/WorldActions.kt`

### worldSettle

A settle that climbs nothing still saves the whole result when the clock was set back: the rewind mark stops the same hours paying twice.

### worldSettle prunes transferred Pokémon

A Pokémon transferred away leaves its World team, and a team left empty comes home, so no team slot is held by a Pokémon that is gone.

### worldGuardian single write

Setting the Guardian-granted flag and granting the Pokémon are one `update` that re-checks the flag under the store lock, so the widget and the app cannot both grant it.

### worldLegends and Plan quests

Every legendary also has a quest in Plan's quest list (`Quests`). A Pokémon already owned from there is not given twice, and the World quest still counts as done so the layer's boost applies either way. Dialga is the exception: Primal Dialga (the home Guardian) is a form of its own, so owning it does not stand in for Sinnoh's Dialga.

### worldLegends single write

Each legend grant is one write that re-checks the quest under the store lock, like the Guardian grant.

### worldPay

`worldPay` applies a World change that pays as one write: the change, the Poké earned (folded into the balance by `update`), the staged items moved into the shared Bag, the reward-log line and a `LedgerNote` under the event id, so the database ledger records the event by its own stable id instead of a net change (DATA_AND_MIGRATIONS 7.3.0, WORLD.md 3.1 and 6). Entries of the same source within ten minutes share one log line, so a team climbing while the screen is open does not flood the log.

### worldAssign vacates from the changing document

The Pokémon are vacated from the document being changed inside `update`, not from the copy checked before, because the save may have moved on in between (a widget, a notification).

### worldApplyPreset

Applying a preset puts on the team only the members of the preset that are still owned and either in the PC or already on this team. A Pokémon in a party, slotted as Guardian or helping a tool is not taken.

### worldQuickSend

Quick send takes the first team slot that is not out and gives it the best (up to four) of its own members and the idle Pokémon for that specific dungeon, so a type the dungeon favours counts for its 20% more (`WorldSim.bestTeam`) rather than levels alone. A Guardian candidate is never picked, the team keeps its members when they are already best, and it fails when every team is out, no one is free or the dungeon is not open.

### worldMoment adoption

`worldMoment` first counts what an older save already reached as seen (`WorldMoments.adopted`), so an old save does not replay every rank or chapter moment it has already passed.

### worldRecruit single write

Taking a find off the list and granting its Pokémon are one write, so an interruption between them cannot leave a Pokémon both joined and still waiting.

### worldClaimMission event id

A job can come back on another day, so the day (in the player's time zone) is part of its ledger event id: `world:job:<id>:<day>`.

### World treasure Rare Candy chance

A silver treasure box gives a Rare Candy 15% of the time and a gold box 35%. The first guesses of 60% and 175% paid hundreds of Rare Candies a year in the World economy simulation. Numbers are starting values (tune).

## `app-core/src/commonTest/kotlin/app/pokeplan/app/SaveCompatibilityTest.kt`

### Saved fields need defaults

Every field added to the save since the first release must have a default so a save from an older version still loads. `ALWAYS_THERE` lists only the fields that have always been there (`player`). Adding to it means a newer field lost its default, which breaks old saves.

### Region.PLAN stored name

The Plan region is still stored in saves under its first name, "HOME" (`Region.PLAN`'s serial name), so existing saves keep decoding after the renames.

## `app-core/src/commonTest/kotlin/app/pokeplan/app/base/BaseRemindersTest.kt`

### Base reminder planning window

Base reminders are only planned over the next few days (`BaseReminders.DAYS_AHEAD`, 4), so a reminder whose lead puts it further than that ahead (a month-long warranty lead) is not in the scheduled set yet; the maximum lead is clamped in `BaseStore`.

## `app-core/src/jvmMain/kotlin/app/pokeplan/app/storage/FileStorage.kt`

### FileStorage atomic write and .bak

FileStorage writes the save to a temporary file, syncs it to disk and replaces the save in one atomic step, so a reader such as a widget never sees half of it and a crash leaves either the old save or the new one; if the step fails the save throws and the file on disk is untouched, because the save is never written over in place. The save before the last write is kept as `<name>.bak`, which the document falls back on when the main file cannot be read.

### FileStorage.replace fallback

FileStorage moves a temporary file over the save with an atomic move; where the file system cannot do that atomically it falls back to the plainest move it has, which is still a replacement and never a write in place.

## `app-core/src/jvmTest/kotlin/app/pokeplan/app/SaveFixtureTest.kt`

### SaveFixtureTest 0.123.0 save fixtures

The real saves written by version 0.123.0 (REP-003) are committed under app-core/src/jvmTest/resources/fixtures/0.123.0 so the next storage layer can be tested against them: every one must still load unchanged, without being set aside as damaged, and keep what it holds. To write fixtures again, only when adding a new baseline in a new folder named after the version that wrote them, run POKEPLAN_WRITE_FIXTURES=1 ./gradlew :app-core:jvmTest --tests "*SaveFixtureTest*".

## `app-core/src/commonMain/kotlin/app/pokeplan/app/DexLocations.kt`

### DexLocations

The Dex location box is a view over rules that already exist (egg lists, wild lists, rescue missions and legend quests). It never reads the player's save, so it can say where to look for a species that has only been seen.

### Module regions and methods

Every species is in exactly one module region and no evolution line is split between regions. Only Plan hatches eggs. Every other module has its own method, and rarity still applies because each one rolls within its own region's list.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/PcSpares.kt`

### PcSpares.spares

Spare copies are grouped by species and form, and also by gender where the line evolves by gender, so the only female is never a spare. The best copy (level, then IVs, then first caught) is kept. Shiny, starred, item holding and untransferable ones are never spares. Pokemon in a party, team or helper place count as copies but are never offered.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/ai/AiAnswers.kt`

### AiAnswers untrusted input

An answer file is untrusted. Preview writes nothing and apply does only what the player ticked. It can add records and change open tasks, never delete or set a reward. What is exported holds codes for lists and people, so names of the player's own stay on the phone.

### AiAnswers ticks and later edits

Money, health and marking done start unticked. A task the player has touched since the export is left alone, and completing has its own Undo window. A failure never carries the exception message because it can hold the record's own words.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/ai/AiTarget.kt`

### AiTarget

A target's hint holds fixed values only. Names from the player's records join the AI prompt only when the player ticks them on the AI prompt page, masked unless they turn that off; a masked name is matched back on the phone and nothing about the mask is stored. It writes through the module store's own functions so rewards and limits match a record typed by hand, never logs a value, and writes nothing until the player ticks a change.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/ai/BaseTargets.kt`

### BaseTargets limits and Undo

A line the store would silently shorten is refused instead. Undo of a supply is blocked once it has stock history or a shopping line, because deleting the supply would drop both.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/ai/CareTargets.kt`

### CareTargets scope

Care accepts routines only. The journal, Diary Card and other sealed records are never written from shared text. Undo leaves a routine alone once it was ticked, skipped or edited.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/ai/HealTargets.kt`

### HealTargets sealed data

Files and shared text can add only water, weight, sleep and activity to Heal, never medicines, symptoms or appointments. Heal is sealed, so nothing here logs and no refusal or exception quotes a value.

### HealTargets day rules

A record with no time gets now for today and noon for an earlier day, as manual entry does. A bedtime later in the day than the waking time belongs to the evening before. An activity is filed under the day it started.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/ai/MintTargets.kt`

### MintTargets parsing

Mint is sealed, so no refusal carries an amount, name or account. Text the store would shorten is refused. Amounts must be plain digits or groups of three, because Money.parse alone would drop signs and letters, and an ambiguous lone comma is refused.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/diag/PerfText.kt`

### PerfText.clean

Every string in the shareable report is cleaned so no stray text can ride along. Only code locations are kept, never a message: the top frames and then the app's own frames, because the framework frames between them filled the line and cut off the useful part in the first report.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/heal/HealReminders.kt`

### HealReminders stale day

A reminder for a day already over (held to the morning by quiet hours) is dropped.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/integrations/PlanCalendarSync.kt`

### PlanCalendarSync scope and Undo

The sync is off until the player turns it on and picks a calendar. Undo is offered only when the sync changed or removed something in Plan, not for events brought in. Turning it off can remove only events the app itself put in the calendar. Direct edits of other events keep no Plan copy and never touch the sync links. A pass that is still running when the player turns the sync off or changes a switch keeps the new setting: it saves its links only, and "Remove them" also removes what that pass wrote.

### PlanCalendarSync.sync ordering

Turning the sync back on for the same calendar resumes its links so nothing is copied twice. Notes of an event the calendar deleted are marked as kept before events change, so pruning leaves them. An event that did not land locally must not stay linked, or the next pass would treat it as deleted here and delete it in the calendar.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/integrations/PlanPeople.kt`

### PlanPeople separation

Plan and Link stay separate: this document holds only opaque ids and neither module's data is read. One link covers every repeat of a series. Nothing in it is a reward input, and linking never edits or deletes either record.

### PlanPeople pruning

An enrichment is deleted only on the player's own tap. A module that is locked, keyless or still opening is left out of pruning so its links are kept, and a phone calendar key is never dropped. The old references field stays only so older documents still read.

### PlanPeople calendar payments

Bills in the Plan calendar are off until the player turns them on, because Mint is a sealed module.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/life/LifeLedger.kt`

### LifeEvent privacy and days

A life event carries no title, name, amount, health value or note text. Days are kept for two years. The game day turns at 4:00 (owner, 22 December 2026) while records keep their calendar date. A bulk imported row does not count and does not mark the day active.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/notes/NotesStore.kt`

### NotesStore privacy and pay

Notes are sealed by storage and nothing logs a word of one. Copying old goals into a note and importing notes pay nothing. A finished quiz pays once a day per note, ignoring the score and keeping nothing about the run.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/platform/ExifWorkshop.kt`

### ExifWorkshop

The photo editor saves a copy and never changes the original. It uses no network and remembers no file name.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/platform/ImageWorkshop.kt`

### ImageWorkshop memory

Pictures are held as handles and decoded one at a time, never larger than asked, so many large photos are never in memory together. No network and no storage permission.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/platform/LocketProbe.kt`

### LocketProbe privacy

The screen reading is limited to the Locket app, runs only when asked, and keeps what it read in memory until cleared. Nothing is logged, stored or sent. The feature is temporary.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/platform/MediaWorkshop.kt`

### MediaWorkshop commands

The ffmpeg command is a list of arguments built from typed options, with placeholders for the input and output files, so no text a person types is ever part of a command. Nothing uses the network.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/platform/MessageCapture.kt`

### MessageCapture switch

Turning alert reading off disables the Android components, so Android never binds the listener or wakes the receiver and nothing is read.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/storage/StoreWrites.kt`

### StoreWrites ordering

One queue keeps a single write order across all documents, so a tap never waits for encoding, fsync, backup or sealing. Call flush before reading what was saved. A restore runs on the writer thread under the store lock so nothing lands in between, and a timed out one that never started never will, so the caller can say nothing changed.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/world/WorldAlerts.kt`

### WorldAlerts settlement

Settlement depends only on elapsed time, so an alarm at the next floor's instant pays exactly what polling would. The alarm and returning to the foreground are the only triggers needed.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/world/WorldDigest.kt`

### WorldDigest

The World overview states each fact once: section rows keep only their own local detail and nothing repeats a count shown elsewhere.

## `app-core/src/commonTest/kotlin/app/pokeplan/app/mint/MintFeesAndInterestTest.kt`

### Daily interest precision

The expected figure guards a past bug in which the quotient was divided twice and gave 238 instead of 16,438.36 a day.

## Events list

- A timed event that ends at midnight is not listed on the next day.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/ai/HealTargets.kt`

### Meals from an AI file

A saved food is reused only when the file says nothing different about it. A saved figure is never changed by an import, and Undo removes the food only if the import made it and nothing else uses it.

## CARE, 22 December 2026

The daily check-in has its own switch: turning routine reminders off or on leaves it alone.

## CARE's Dream World

A journal entry and a check-in each pay through `GameStore.kept`, so the Dream World counts there, once a game day (`Counters.DREAM_DAY`). It counts the day the writing is done, not the day written about, and never reads it.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/plan/TaskActions.kt`

### TaskActions.saveTaskTemplate

Keeps [taskId] as a template named [name] (the task's title by default); saving a name again updates that template. Null when the task is not one to copy.

### TaskActions.saveRepeatPreset

Keeps [repeat] as a saved repeat (PLAN 5.1A), read with [start]. False when it was already saved or the limit is reached.

### TaskActions.useTaskTemplate

A fresh task from a template, planned for [planned] (no day when null). The list is dropped if it no longer exists.

### TaskActions.reviewLeftover

One answer in the outstanding-task review (PLAN 3.5C): moves the task, or marks it won't do. Pays nothing.

### TaskActions.acceptSuggestions

Puts the accepted suggestions on the calendar (PLAN 3.4A); a task that is no longer open is skipped.

### TaskActions.moveTaskInList

Moves an open task one place up (-1) or down (+1) among its list's tasks (PLAN.md 4.8).

### TaskActions.moveTasksToList

Bulk actions (PLAN.md 4.8); archive and delete return the ids they changed so one Undo puts exactly those back. Nothing here pays.

### TaskActions.restoreTaskStates

Puts tasks back as they were before a bulk move or plan (Undo).

### TaskActions.completeTasks

The bar's Done (PLAN.md 4.8): each ticked open task completes as it does alone; ids not open or not found are skipped.

### TaskActions.undoCompletions

Undoes each of these that is still inside its window; returns the ids undone.

### TaskActions.applyToFutureRepeats

"This and future" for a repeating task (PLAN 5.5): what the player edited on this copy (title, notes, difficulty, list, time, estimate, reward focus, icon, steps, reminders) becomes the series' template and is copied onto the later copies nobody has touched. Earlier and finished copies, days and the repeat itself stay as they are; nothing is paid. False when the task repeats on no calendar rule (or not at all).

### GameStore.applyToFutureRepeats

A step that already paid on a later copy stays paid, so ticking it again pays nothing.

### Won't do on a linked task

For a task linked to another module's record, 'won't do' is the owner's skip: PLAN calls the link owner and records no state itself, and syncLinks then shows the result.

### completeTask after a linked completion

After the link owner completes a linked task, its own save may already have shown the task done through syncLinks, so completeTask reads the task again from the store either way instead of trusting the copy it started with.

### GameStore.makeRepeating

makeRepeating makes an open task repeat from its planned day (today when it has none). The task itself stays the one of its own day and pays as a one-off task with the minimum age; only the next instances are created ahead. On a task that already repeats, instances not yet touched are made again on the new schedule.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/plan/EventActions.kt`

### EventActions.applyEventChanges

Changes the calendar sync decided on: each replace or removal applies only if the event is still exactly the one the sync looked at (an edit made meanwhile wins and the next sync deals with it). A replaced event goes through the same companion rule as any edit (8.2): a new day, time, length or repeat restarts what its companion was there for. Returns how many were applied.

### EventActions.newEventId

A fresh id for a PLAN event made outside the store's own add calls (an event brought in from a phone calendar).

### EventActions.setEventDetails

The words and the reminder of a PLAN event (the whole series). They are not what a companion was there for, so nothing restarts.

### EventActions.restartCompanions

An event the edit made (a dragged occurrence, the future half of a split) starts its companion now, so no occurrence that had already passed pays on its account.

## `app-core/src/commonMain/kotlin/app/pokeplan/app/plan/FocusActions.kt`

### FocusActions.startFocusBreak

Accepts the break offered after a hatch (PLAN 6.3A): a countdown that pays nothing and cannot fail.

### GameStore.settleFocus

A focus session can be settled long after it finished (the app was closed). It counts for the day it finished, and its emergency pauses count only against the game day it started.

### GameStore.startFocus double start

A second tap on Start before the screen has changed returns the session already running, rather than failing, so a double tap is harmless.

### PlayerState.atStartOf

The perks that count for a focus session are those of Plan's lead when it started, kept by FocusSession.leadIdAtStart, and only while that Pokemon is still in Plan's party. Otherwise the current lead's perks apply.

## Mini-quests from records (REP-176)

The day's picks live in `AppData.counters` (`mq-pick-`), so no schema change was needed. A pick holds the module and a hash of the record id (`keptKey`), never the id or a name; Heal and Mint picks hold only the kind of action. Picks are made once a day so the list does not shift under the player, and the reroll swaps only the general tips.
