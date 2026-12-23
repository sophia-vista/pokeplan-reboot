# Code review, December 2026

Scope: all live code and tooling (`legacy-android/`, `assets/` and `rip/` not reviewed). Eight read-only reviewers, one per area, on `main` at 0.411.0 to 0.412.0. Nothing was tried on a real phone. Large areas (Compose screens, camera, `tools/` extractors) were sampled.

Status words: **Fixed** (in this change), **Open** (not changed), **Owner** (needs your call).
Evidence: **checked** means re-read against the code by the main session. **Reported** means one reviewer's reading, not re-checked. No Open finding was reproduced by a test.

Short paths: `GS` is `app-core/.../app/GameStore.kt`, `data/` is `data/src/commonMain/.../data/`.

## Needs your call first: data safety

All touch sealed Heal or Mint data, or files the LINK sealing branch (REP-043) is changing now. Nothing here was edited.

| # | Sev | Where | Problem | Evidence |
|---|---|---|---|---|
| S1 | High | `data/LiveDocuments.kt:75`, `:227`; `LiveStore.openOrRecover` | Restoring after a damaged database writes into a fresh one with no sealed tables active, so Mint, Heal and Care are written **unsealed**. Large documents may also exceed Android's 2 MB row limit and block later backups. | checked (path), size limit reported |
| S2 | High | `AesGcmCipher.open`, `HealTables`, `MintTables`, `SavedDocument.open` | Any decrypt error, including a passing Keystore fault, reads as "empty". A later save can then delete the real rows, or move them all aside. | checked (`open` swallows every error); the fault itself is plausible |
| S3 | High | `SaveFile.kt` (`mintStorage`, `lockedModules`) | When Mint or Care has no key, or the Mint table move failed, the module looks empty and editable. Everything typed is lost on exit. | checked |
| S4 | Med | `LiveDocuments.snapshot`, `OffPhoneBackup` | A locked module is silently left out of backups, the run reports Done, and rotation later drops the last copy that had it. Partly listed as a known gap. | reported |
| S5 | Med | `LiveStore.kt:83`, `DeviceReset.kt` | Old clear-text `heal.json` (and `.bak`, Care, Link, Home files) is never deleted, not even by "Erase this device". | reported |
| S6 | Low | `DeviceReset.kt`, `MintCaptureScopeBox.kt` | Erase can leave sealed rows and `mint-capture-scope.sealed` behind. One failed decrypt of that file stops bank capture until Mint is reopened. | reported |

## Fixed

| Sev | Where | Was |
|---|---|---|
| High | `WorldActions.worldSettle` | A clock set back, then forward, paid the same expedition hours again. |
| High | `BaseRules.trimEntries` | A finished one-time chore came back after 400 days. |
| High | `CareReminders.upcoming` | A late-evening routine reminder held by quiet hours was cancelled by the next reschedule. |
| High | `CalendarSync.run` | A removed calendar read as empty and deleted the linked events in PLAN. |
| High | `GameStore.townFinds` | Town finds could be collected twice across midnight. |
| High | `mint/Plans.kt` | After paying a statement the filled form stayed open, inviting a second payment. |
| High | `MainActivity` reminder signature | Adding or moving an event did not reschedule its reminder. |
| Med | `GameStore.settleFocus` | A focus session settled next day was credited to that day. |
| Med | `GameStore.link` | A follow-up could pay twice after its paid task was deleted. |
| Med | `heal/Heal.kt` | After midnight, a drink was logged on yesterday. |
| Med | `LauncherScreen` | The launcher's agenda and calendar kept yesterday after midnight. |
| Med | `reminders/Alarms.kt` | A receiver could finish before its save reached disk. |
| Med | `release-apk.yml` | A manual run could publish another branch; a newer merge could cancel a publish half way. |
| Med | `claim.sh` | Run on `main`, it pushed to `main`. |
| Low | `GameStore`, `GearActions` | Yesterday's emergency pauses used up today's; a gear tool paid twice around midnight; "apply to future" reset a paid step. |
| Low | `mint/Activity.kt` | A refund link from another account blocked saving. |

## Open

### Saves, backups, data
- **High, reported** `data/PokemonTables.kt` `settleNotes`: an unaffordable negative ledger note fails a nested transaction, which would silently roll back a restore or later saves.
- **Med, checked** `AndroidBackups.LIVE_DOCUMENTS` lacks `INTEGRATIONS`, so after a restore the open store overwrites the restored document. One line; left because REP-043 is editing the file.
- **Med, reported** `LiveStore`: a corrupt database with no readable backup starts an empty game without a recovery prompt.
- **Low, reported** `LiveBackup`: one backup taken with a future clock stops automatic backups until that date.

### Rewards and game state
- **Med, reported** `GS` (`care`, `martBuy` and others): the outcome is computed outside `update {}`, so another writer's change can be lost.
- **Med, reported** `BaseRules`: "Put off" often does nothing; Skip and Put off do nothing on undated chores.
- **Med, reported** `Cutscenes.kt`: "Leave the story" on the intro reopens it at once.
- **Low, reported** `BaseStore`: an undated chore pays again if undone and redone on another day.
- **Low, reported** bulk Undo and `restoreEvents` can reset a `paid` flag and allow a second payment.

### Calendar and planner
- **High, reported** `CalendarEventMapping.fit`: an event crossing midnight imports clipped, and a later edit writes the short length back. Not simply fixable: refusing to import it makes sync overwrite a linked event.
- **High if Google writes it, reported** `CalendarEventMapping`: `BYDAY` or `BYMONTHDAY` that only repeats the start date is unreadable, so such events are not imported and PLAN overwrites linked ones.
- **Med, reported** single deleted or moved occurrences are not synced; linked events shift when the time zone changes; monthly on the 31st differs from the calendar app.
- **Low to med, reported** turning sync off during a run can turn it back on; no sync past 500 links; `PlanCalendar` shifts skipped days for Weekdays series; Huawei sleep is one hour off on DST days.

### Screens
- **Med, reported** Android "Remove animations" is ignored by the launcher, Town, Focus, cutscenes and more (about 60 reads of `settings.reduceMotion`). Needs one shared value.
- **Med, reported** event title typed then Back is lost; task edits can be overwritten when switching Details and More quickly.
- **Low, reported** new-event draft loses colour and repeat after process death; event notes can lose the last 600 ms; cancelled account edits come back.

### Android
- **Med, reported** launcher, receivers and widgets crash when the database cannot be opened.
- **Med, reported** `MintCapture`: two identical purchases on one day are merged as one alert.
- **Low, reported** a share during the loading screen is dropped; shared files are read on the main thread; a secure camera instance may be reused unlocked; switching bank capture back on reads alerts from the off period; widget actions hold the receiver with `delay`.

## Owner: release and repository

- **No tests run before a release.** A merge with a failing test still publishes to the phone. Adding tests to `release-apk.yml` costs Actions minutes.
- **The gate misses Android breakage** from a `commonMain` change: `jvmTest` does not compile `androidApp/`. Suggest `:androidApp:compileDebugKotlin` in `ship-pr`.
- **The update signing key is public** (repository is public), and the shipped build is debuggable. Both are known choices; together they weaken the sealing of Heal and Mint.
- `release-apk.yml` still deletes then recreates `latest`, and a draft versioned release is never completed. Write token is visible to the build; actions and downloads are not pinned or checksummed.
- `legacy-android/app/google-services.json` holds a Firebase API key: confirm that project is shut or locked down.
