# Test strategy

## Purpose

What has to be proven before a change ships, and with which check. Each feature's file says what correct behaviour is. The steps for shipping and merging are in [`ship-pr`](../../../.claude/skills/ship-pr/SKILL.md).

## Rules

### What counts as proof

- Specified, implemented, tested and accepted on a phone are four different states. Never claim a higher one from a lower one.
- Say a test passed only if it ran on this code. Say what could not run.
- A fake provider proves our side only. It does not prove a bank, watch or phone offers the feature.
- Emulator and desktop results do not replace a phone. The phone that counts is the Samsung Galaxy S26 Ultra; no second device is required. The app supports Android 8.0 to 16.
- Automated tests stand in for device checks. The owner is never handed a checklist; they report what they notice.

### How tests are written

- Test a rule at the lowest level that can prove it. Rules are tested without Compose, Android or storage.
- Clocks, time zones and randomness are passed in, so a result can be repeated. No test depends on luck. WORLD runs can be repeated from their start state and seed.
- Storage tests use a real SQLite file, not a mock.
- Use made-up data. Never commit real health, money, journal or personal data.
- A fixed bug gets a test. Do not remove a test because it fails: find out whether it shows a bug or an old rule.
- Keep the suite lean. A render that only proves something was drawn is not worth keeping.
- A flaky test is repaired, not skipped or retried until it passes.
- A reference image or golden file changes only on purpose, and someone looks at the difference.

### What must always be covered

| Area | Must be proven |
|---|---|
| Rewards | One event pays once, after a retry, a restart, an undo or a re-import too. Balances match the ledger. The ledger cannot be edited |
| Pokémon | One acquisition makes one Pokémon. It keeps its identity through evolution, transfer and restore. It is never in two places |
| Held items | Equipping, using, evolving and restarting never use up, lose or copy one |
| Migration | Ids, records, balances and history match. A failure leaves the old data. A newer database is not touched |
| Sealing | No HEAL or MINT figure, name, note or date in any row, backup or kept-aside copy, and the same for CARE's journal and diary and PLAN notes. No key means nothing is read or written. Rows from another phone's key are set aside, sealed. A sealing that cannot finish changes nothing |
| Backup | Damaged, cut-short, newer or wrong-passphrase files are refused and change nothing. A failed copy leaves earlier ones alone and foreign files untouched |
| Privacy | Nothing private in reward events, reminders, notifications, logs or WORLD |
| Module boundaries | No module writes another's records or keeps its own Bag, Poké or Pokémon |
| Reminders | Snooze, quiet hours, time zone changes, restarts and repeated taps. A refused permission loses no record |
| Offline | Core actions work without a network. A provider failure keeps the last good data |
| Screens | Labels, touch targets, Back, light and dark, large text, Reduce motion |

A change to storage, rewards, reminders, Pokémon ownership or a privacy boundary runs that area's whole suite.

### What blocks a release

- **Always:** data loss or corruption, a duplicated reward or Pokémon, a broken backup, restore or migration, leaked private data, an exposed signing secret, or a core offline action that fails.
- **Unless the owner accepts it:** a main module action that fails, a lost or repeated reminder, a serious accessibility or layout fault in a core screen, a clear slowdown, or a launcher, widget or notification that does not work as claimed.

## As built

### Three test tiers

See the [quality audit](../../test-quality-audit.md) and [file and method inventory](../../test-inventory.csv) for verified gaps and fault-injection results.

| Tier | How to run | What it proves |
|---|---|---|
| Mandatory release | `./gradlew <affected test tasks> -PtestTier=release -PfreshTests --continue` | The affected core modules, their dependents and tool checks, real database migrations, Android unit tests and the default set of UI checks, run fresh. GitHub builds the APK alongside this job. Both must pass before publication. |
| Change-specific | `./gradlew :composeApp:jvmTest --tests '*TeamPickerTest' --tests '*WorldPagesTest'` | Select the changed feature and its consumers. Use the owning module's JVM tests for rule changes, Android tests for platform changes and all of `:composeApp:jvmTest` for shared controls. For a screen also select `--tests '*ScreenshotTest.methodName'` with its actual method. |
| Full regression | `./gradlew jvmTest :androidApp:testDebugUnitTest -PtestTier=full -PfreshTests --continue` | Includes the screenshot and trap reel classes. Run on demand locally or dispatch Latest APK on a **non-main branch**. That branch runs release checks first, then full regression, and cannot publish. Dispatching on main is a release. |

Before merging, run `./gradlew gate --continue`. It selects the module tests affected by the working tree against `origin/main` (a module's own tests, its dependents and its tool checks), then builds the debug APK. A test-only change to named `*Test.kt` classes narrows Compose and Android tasks to those classes; shared test helpers and production changes still run the whole affected module. Tool checks run only for changed tools. The default Compose tier is `release`; `-PtestTier=full` adds the detailed UI checks and `-PtestTier=standard` keeps the old local set. Shared build changes, a clean tree or an unknown path run the full suite; `-PgateAll` forces it. `-PaffectedBase=<ref>` compares against another ref. A docs-only change selects no tests. Continue to run `python3 -I tools/species/generate.py` after editing the Dex generator and check the diff. A known critical regression in any tier blocks a merge.

Release selection is conservative. New classes run by default. Only the exact Compose classes in `detailedChecks` and the two opt-in render classes are outside release. The focused picker sorting and filtering cases complement a real tap through the WORLD page that stays mandatory. The quick source checks on design (raw sizes and colours, long captions, middle dots, the degree sign) run in release, because a change to a screen is what they guard. Detailed animation, text measurement, spacing across search destinations and individual art and sound inventories run in the standard suite. The packaged asset manifest, core accessibility, startup, navigation, task completion, WORLD restart, finance, privacy, progression, updater, signing and workflow protections remain mandatory.

### Audit at 0.437.1

- REP-050 depends on REP-020. Old saves and fallback readers remain supported. Retain their fixtures and migration assertions.
- The two accessibility tests used 33 scenes. Share the normal-size scene for labels and target sizes, retaining 22 scenes and all checks across 11 destinations. This saves 660 render calls.
- A PNG byte threshold alone is weak evidence. Keep the on-demand review images for design approval, layout reports and the golden comparisons. Do not treat a successful render as proof of a workflow.
- REP-401 stays open. Watch for clustered Tasks and WORLD failures. Keep their tests in release. See [Compose decisions](../../decisions/composeApp.md) for the restart and picker evidence.

What the gate includes besides ordinary tests:

- **Migrations:** the numbered migrations are checked against the committed older schemas. A schema edit without one fails.
- **Golden vector:** fixed events must give fixed rewards. Regenerating it after a changed result requires a new rules version.
- **Old saves:** five saves from version 0.123.0 must still load.
- **Storage:** sealing, backup, restore, off-phone copies and ledger, on real SQLite files with test keys.
- **Semantics:** 11 main places at normal and 1.3 times text. Every control has a label. Icon-only controls are at least 48 dp, checked at normal text.
- **Navigation and Back**, and **contrast** of the colour pairs.
- **Budgets:** no long captions, no raw sizes or colours beyond each file's allowance, no middle dots as separators.
- **Assets:** sprite sheets, icons and sounds match their tables.

The Android suite runs on the computer through Robolectric. It covers the database cutover, damage and recovery, sealing with a test keystore, daily and off-phone backups, erasing, reminders for tasks, events and routines, chores, follow-ups, medication and bills, notification capture, the Today widget's tick, and a focus session across a restart.

### Simulations

Run these after changing a number, and compare the result with "Pace" in `docs/economy.md`. They write reports and do not pass or fail.

| Command | Plays | Report |
|---|---|---|
| `./gradlew :plan-core:simulateEconomy` | PLAN only: rewards, rank, eggs, candy, transfers | `docs/economy-report.md` |
| `./gradlew :plan-core:simulateCollection` | Years of collecting, from the finds of six modules a day | `docs/collection-report.md` |
| `./gradlew :world-core:simulateWorldEconomy` | A year of WORLD: floors, jobs, facilities, shops | `docs/world-economy-report.md` |

No simulation plays CARE, HEAL (except its steps), MINT, BASE or LINK. `ModuleParityTest` measures how many Pokémon each finds and writes `docs/module-parity-report.md`. The steps for a rule change are in [`game-rules`](../../../.claude/skills/game-rules/SKILL.md).

### Limits today

- **11 screens are compared with committed images** in `composeApp/src/jvmTest/resources/screenshots`. A missing image fails. The comparison allows 8 of 255 per colour channel and 0.2% of pixels. Those screens are drawn on a fixed day with a fixed random seed, after a first throwaway drawing that loads the pictures. `UPDATE_SCREENSHOTS=1` writes the images again, on a computer whose fonts match later runs; look at them before committing. The gate skips screenshots, so run them with `-Pscreenshots` when screens change.
- There is no test suite that runs on a phone or emulator, and no lint, static analysis or dependency check in the gate.
- Robolectric only imitates alarms, battery saving, the Keystore and permissions.
- No phone acceptance pass is recorded.

### On a phone

For a session that has a phone connected: use `tools/ui-check/device-accessibility.sh` and its checklist, `tools/ui-check/device-accessibility.md`. Write down the phone, Android version, app version, commit, date, and pass, fail or not run for each check.

Only a phone can prove:

- TalkBack order, the real font setting and Reduce motion
- alarms, notification buttons, battery saving and restart
- widgets, the launcher as default home, and falling back to the system launcher
- permissions, camera, sensors and files
- install over an older version, backup, restore and full storage
- speed, memory, battery and heat
- sound when another app plays

## Decided, not built

- REP-033: tests that draw the widgets, reviewed reference images for the named screens, and a test of a kill during a write (which first needs a design decision, since the last unsaved change may be lost by design). Tests on a device only for what Robolectric cannot reach.
- REP-050: drop the tests for old save shapes once REP-020 retires them, and renders that add nothing.

## Ideas

- Open question: should lint, static analysis and a dependency check join the local gate?
- Open question: should a simulation play the other life modules? Their pacing is worked out by hand today.
- Open question: what start-up, memory and battery limits should block a release? None are set; they should come from measurements on the phone.
- A new kind of check may bend **Keep the suite lean** if it proves something only a phone proves today.
