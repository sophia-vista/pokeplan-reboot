# PokéLife test quality audit

**Decision for PR #902 — hold publication.** A successful host gate is evidence for the paths exercised. It cannot establish that every first-open privacy path is safe, that the Android installer accepted an update, or that every screenshot scenario completed. No production data, phone, real payment account or live provider was used.

## Scope and inventory

[File and method inventory](test-inventory.csv) covers the tracked source sets on this branch, based on 9462a1eda. Main later added the held-item picker in #904. Inventory labels are inferred from source and intended as a navigation aid. A file may exercise several layers. The inventory covers every declaration, with focused manual review of high-risk behavior and source-wide pattern searches. It does not certify every assertion.

Regenerate the tracked inventory with `python3 tools/testing/inventory.py > docs/test-inventory.csv`. The method index is a source count, including utility methods. Use Gradle XML for execution totals. The table includes 24 Robolectric test files and five other Android host files.

- 14 Kotlin modules, 526 test files and 11 supporting Kotlin files. 4,100 annotated methods after the changes, including two opt-in utilities. Three Python suites declare 27 checks. The fourth Python file in the index is a reporter. SQLDelight schema verification, the comment ratchet and assembly are tasks outside those counts.
- Common Kotlin tests run on JVM. Android host tests include Robolectric, fake platform providers and an in-process test key store. Compose uses desktop scenes with Skia. There is no connected Android instrumentation gate. No test spans an installed app, a real hardware key, a real provider and an upgrade through the Android installer.
- No static Kotlin Ignore or Disabled annotations or empty annotated bodies found in the scan. Two opt-in methods used to return green without work. The patch probe and fixture writer now report assumptions when unconfigured. A configured probe missing its inputs must fail. The regular committed patch and old-save read tests still run.
- Standard pre-merge `./gradlew gate --continue` now selects the affected JVM and Android module tests from changed paths and module dependencies, plus debug assembly; `-PgateAll` runs everything. Release reruns the affected tests fresh and builds concurrently; branch dispatch also runs full regression, including screenshot and trap reel output. Only explicit class names defer detailed checks. New tests enter release by default. Change-specific selection uses `--tests` with feature and consumer classes. See [commands and rules](pokelife/ARCHITECTURE/TEST_STRATEGY.md).

## Test to feature map and minimum critical outcomes

Keep the following release checks even for unrelated changes. The list identifies sentinel cases within the broader mandatory suites. The last column describes evidence to add or retain before considering any further reduction.

| Domain | Representative implementation checks | Required observable outcome |
|---|---|---|
| Android startup and recovery | androidApp LiveStoreTest, CannotOpenTest, DeviceResetTest, composeApp StartupScreenTest, FirstRunTest | Launch an empty store into interactive onboarding. Restart from real saved records. Never overwrite a newer schema. Recover the newest valid copy or ask before older fallback. |
| Data, migrations and crash consistency | data DataStoreTest, LiveDocumentsTest, BackupRestoreTest, app-core SaveFixtureTest, CrashLedgerTest | Upgrade all supported schemas. Reopen after a failed write and compare every related table, identity and balance. |
| Restore and privacy | data PortableBackupTest, BackupRetentionTest, HealSealingTest, MintTablesTest, NotesSealingTest, androidApp OffPhoneTest, MintCaptureScopeBoxTest | Wrong key, wrong phrase, malformed archive, unavailable folder and short write leave the prior state whole. Persist no clear private marker in rows, journals, backup, notification or widget. |
| MINT and shared rules | mint-core InstallmentsTest, CardCyclesTest, MonthlyBillsTest, MintCaptureTest, app-core MintStoreTest, MintBatchPayTest, kit-core shared checks | Conserve minor units, apply dates and fees at boundaries, reject bad inputs, and award one event once across replay. |
| PLAN and reminders | plan-core TaskRulesTest, FocusSessionTest, app-core TaskLinksTest, composeApp TasksPageTest, androidApp SharedRemindersTest | Create, complete, reopen and reschedule with no duplicate reward or reminder. Exercise process death, time-zone change and denied permissions. |
| Pokémon progression | pokemon-core GoldenVectorTest, EggTest, LevelGainTest, EvolutionRulesTest, app-core LevelUpManyTest, composeApp PokemonDetailTest | A fixed action changes exactly the expected XP, inventory, partner and evolution. Replay cannot pay twice. |
| WORLD | world-core Phase3Test (ChoicesTest), app-core WorldLedgerNotesTest, composeApp WorldPagesTest | Verify exactly one chosen reward, no early reset, successful backup before restart and no state loss on refusal. Filter a real roster and return via Back. |
| CARE, HEAL, BASE, LINK | care-core CareRulesTest, heal-core FoodImportTest, base-core BaseRulesTest, link-core ContactImportTest, app-core module stores | Check record edits and linked tasks across reload. Check explicit consent and refusal, no duplicate imports or unintended external transmission. |
| Integration boundaries | integrations-core CalendarSyncTest, HuaweiSourcesTest, androidApp AndroidContactsTest, composeApp FoodScreensTest | Reconcile valid changes, stale or duplicate records, denial and provider outage. A fake response only proves handling of that response. |
| UI and accessibility | composeApp SemanticsTest, BackChainTest, NavigationTest, BackupsPageTest | Verify a usable action, destination, state and Back behavior. Keep labels at both scales and 48 dp icon checks. |
| Updater and distribution | composeApp UpdatesTest, UpdatePatchTest, tools/update/test_version.py, test_release_workflow.py | Reject corrupt patches and stale releases, reconstruct exact bytes, verify workflow ordering and the same-run APK digest. Test actual install and preservation separately. |

## What could pass incorrectly

| Priority and evidence | Escaping defect | Stronger check and disposition |
|---|---|---|
| P0 • HealSealingTest.withoutAKeyHealStaysInClearAndNothingBreaks | The test explicitly permits a write to never-sealed HEAL when the key is absent. LiveStoreTest.withoutTheKeyHealAndMintFailClosedAndTheirRowsStayForTheNextStart first obtains a working key. The two passing tests concern different states. | [The legacy rule](pokelife/ARCHITECTURE/DATA_AND_MIGRATIONS.md) conflicts with the repository's unconditional privacy rule. SaveFile.healStorage gates on isSealed, and LiveStore.storage can fall back to a file. Require a decision before shipping. Test unavailable keys **before the first open**, legacy import and database unavailability separately. Require locked or nonpersistent behavior, unchanged files and successful recovery. No real-device leak was demonstrated. |
| P0 • SaveFixtureTest and LiveStoreTest | Equal Pokémon and reward counts can hide replaced records. A nonempty CARE list can lose all but one routine. Decoding both expected and actual with today's serializer can also erase an old field on both sides. | Compare full lists including routine completions, identities and reward contents. Added these comparisons. Add independently reviewed per-fixture business constants for fields at risk of a shared decoder regression. Keep historical saves until REP-020 is complete. |
| P0 • WorldPagesTest.restart | An always-success fake or a final-state-only assertion can miss a destructive reset before persistence. | Hold the fake backup on a separate queue, check unchanged XP before completion, one call, both messages, failure preservation and successful retained assets. Extend with a real database round trip and rejection after a partial write. The fake alone cannot prove bytes are restorable. |
| P0 • BackupsPageTest.everyActionIsReachableAndASavedFileAlwaysHasItsPassphrase | Finding action text does not prove restore, erase or export. A short or mismatched phrase could reach saveCopy. | Check disabled states, no callback before valid input, exact saved arguments and disabled state after success. Added. Still need tap-through failure, cancellation and retry with real staging and a reopen. |
| P0 • InstallmentsTest.aRequestIsCheckedForTheAccountTypeTheCountAndTheFee | An upper bound that rejects 100%, missing fee cap or inverted order can pass. JVM assert also depends on assertion enablement. | Replaced six plain assertions with Kotlin test assertions. Added exact endpoints, empty and reversed dates, negative fees, excess totals and rounding. See experiments below. |
| P0 • MintBatchPayTest and GoldenVectorTest | A deduplicated ID list can coexist with a second payout. Iterating only generated golden keys silently drops a scenario. | Compare duplicate and unique seeded outcomes, pay history, balance, trainer points and unchanged replay state. Require identical golden key sets before comparing values. Added. Keep independent fixed expectations alongside equivalence checks. |
| P1 • ChoicesTest.anAnswerPaysTheChosenOptionOnceAndNothingIsEverTaken | Returning on no pending choice can skip the assertions. Nondecreasing counters also allow no payment. | Supply a valid pending fork. Require one treasure for one route, increased Poké for the other, unchanged unrelated balances and no second redemption. Keep the independent choice-generation scenario. Added. |
| P1 • StartupScreenTest and FirstRunTest | A blank screen can replace the opening text. The starter test enters at step three, bypassing name entry. | Require actionable dialogue and an enabled name field on a fresh launch. Add a sustained journey through starter choice, task completion, force stop and reload. |
| P1 • FoodScreensTest and UpdatesTest | A URL suffix can match a wrong host. Preselected lookup state does not prove that a user actually consented. A successful HTTP status can return HTML and leave stale state. | Assert the exact HTTPS URL and one request. Added success → malformed response → recovery on the same update client. Next, prove no network traffic before the real confirmation action, plus mismatched version/tag and interrupted package download handling. |
| P1 • UpdatePatchTest.aRealReleaseApkIsRebuiltWhenAsked | Absent probe files falsely appeared as reconstruction success. | Report an unconfigured probe separately. Fail incomplete configured inputs. The committed fixture still checks exact rebuilt bytes, hash, progress, truncation and missing input. A real release pair was not supplied. |
| P2 • ViewMediaActivityTest.theActivityOpensWithNoFileAtAll | Merely creating an activity can miss a permanent spinner or unusable Back control. | Assert visible failure and functional dismissal. Existing sibling tests prove URI filtering and null decode, not the final UI. |
| P2 • ScreenshotTest, TrapReelTest and PmdAssetsTest | Byte size or 125 files can pass for the wrong screen or 125 identical frames. A missing derived-shiny manifest skipped every row. | Require the manifest, validate mapped files, and check key scene states and different frames at known phases. Retain the 11 approved images and tolerances. No golden was changed. Split WORLD menu from the remaining scenes so one failure cannot prevent the next test. |

## Review of the six intermittent release failures

[Run 52543992051](https://github.com/sophia-vista/pokeplan-reboot/actions/runs/52543992051) passed the full suite including startup and screenshots. Its separate release invocation failed at six UI interactions. Earlier runs also showed intermittent PLAN and WORLD failures. The failed Ghost case had already found the labelled type. The shop, Lookout and Maison diagnostics showed the preceding controls after accepted actions. This pattern warrants fixing the shared timing boundary. It does not identify a specific scheduler stall or prove the product never loses a tap.

Both page drivers previously drained a runnable queue while advancing frame time by 50 ms and sleeping 4 or 8 ms. Delayed continuations still used wall time. Drive composition delays and frames together on a scene-local test scheduler and flush snapshot notifications before rendering. The restart backup stays independently controlled. Keep the following six checks in release.

| Case | Coverage decision |
|---|---|
| PLAN focus | Rename the overstated every-length check to the selected five-minute case. FocusSessionTest cannot establish that Other → 5 minutes displays 05:00 and starts a 300,000 ms session. |
| WORLD shop | Replace the ineffective unfunded click with a funded selection of Lucario’s stone. A no-op could leave the shop open. Require the selected item and exactly 500 coins left from 2,500. GameStoreTest buys a Link Cord directly and cannot catch the wrong UI selection. |
| WORLD Lookout | FloorPayTest and WorldLoopStoreTest cover prices and levels. Keep the missing-species display, Build control, resulting level and debit through the map. |
| WORLD region | Keep the locked message, opening action, newly open region, resulting balance and map return. Store rules alone miss a stale map. |
| WORLD Maison | Keep the More → Team → picker journey and exact saved species. A rental or suggested team could otherwise be saved silently. |
| WORLD contest | TeamPickerTest checks pure filtering, sorting and empty results. The UI case uniquely verifies an actionable Ghost button and visible removal of Charizard while retaining Gengar. |

**One standalone test consolidated, zero unique scenarios deleted.** TasksPageTest.fourTabsAndOneKeyThatOpensTheQuickAdd repeated the opening action in theQuickAddSaysWhatItUnderstoodAndSavesIt. Move its tab labels and closed/open field assertions into that journey before input, preview and persistence. The two classes now contain 31 cases instead of 32. Keep the adjacent Details checks because one verifies Back to the originating tab and the other checks content isolation. Keep the menu matrix because the Jobs check covers only Explore. Keep the no-file activity smoke test pending a stronger dismissal check. Old-save fixtures, opt-in tools and approved baselines retain separate contracts.

## Isolation and confidence

The dominant risk is incomplete boundaries. I did not find widespread substitution of business logic with mocking frameworks or a confirmed instance of a test merely asserting its own mock's configured value. The BASE, LINK and MINT spies delegate to real stores. MemoryStorage is useful for rules, but cannot demonstrate SQLite transactions, WAL durability, Android process teardown or actual key loss. BackupRestoreTest exercises real database transactions with minimal records. PortableBackupTest adds actual stores and separate test keys. FakeAndroidKeyStore substitutes for device hardware. Neither Robolectric processDeath() nor a desktop scene kills an installed process.

The scan found 46 Kotlin test files referencing ImageComposeScene and 35 using Thread.sleep. The EDT rule prevents a documented concurrent layout issue, but does not control Dispatchers.Default or asynchronous art. REP-401 remains open. In the failing run the type buttons had empty labels and both restart checks failed at their result message. The button now owns its label before decoding. No thread trace established the reason for the original stall. No evidence demonstrated save corruption. Do not hide repeat failures by retrying the same publication.

ScreenshotTest.pinDay changed the process time zone without restoration. An after hook now restores it. Failed render and warm-up scenes now close in finally blocks. Isolate golden writing, fixture generation and real-package probing from release execution. Reward regeneration already checks a rules version change. No evidence establishes that past snapshot updates lacked human review. Require before/after/diff review and forbid baseline-writing switches in CI.

## Isolated fault injection

Only the InstallmentsTest class was scored. The experiment compiled a copy of the Installments object in a temporary directory against the branch's built model types. A guarded nullable map key needed an explicit non-null conversion for compilation across modules. The same adjustment was used in every variant, including control. Each variant ran in its own JVM with assertions enabled. The replacement tests ran against the same compiled variants. No altered production file, database or mutation binary was committed.

| One change at a time | Original 7 tests | Revised 10 tests |
|---|---|---|
| Unchanged control | Pass | Pass |
| Give an additional row the remainder | Detected | Detected |
| Truncate percentage fees instead of rounding | Detected | Detected |
| Remove account eligibility | Detected | Detected |
| Reject exactly 10,000 basis points | Missed | Detected |
| Remove empty schedule validation | Missed | Detected |
| Reverse due date ordering | Missed | Detected |
| Allow a total fee above Money.MAX_MINOR | Missed | Detected |

This targeted experiment demonstrates four concrete blind spots. It is not a repository-wide mutation score. Next target replay after commit, interrupted restores, denied access before first write, and mismatched update metadata. For each, run the unmodified control first, use synthetic records and verify the persisted result after reopening.

**Separate boundary probe.** The original compiled Installments object accepted 1 minor unit over two periods, generated [1, 0], and rejected those rows in checkExisting. With 2 units it produced [1, 1] and both checks accepted them. New purchases and already-owed plans have distinct entry points. The [MINT rule](pokelife/MODULES/MINT.md) describes remainder distribution but does not settle whether zero rows are valid. Prefer refusing a count above available minor units before writing. Verify against product intent before changing money behavior.

## Merge and release policy

1. Stop on any integrity, privacy, progression, financial correctness, unusable startup or updater failure. Do not promote a branch with an unresolved critical finding even if its release subset passes.
2. Run the standard gate plus relevant detailed cases when code changes. Include real store and adapter tests whenever their contracts change. A known failure in a touched feature needs investigation even when its test runs outside release.
3. Request full regression on the reviewed branch before major UI or shared-rendering changes. Audit elapsed durations and actual test results separately. Keep expensive image output on demand. The APK workflow retains its main-only publishing condition, independent test and build requirements and checksum and version checks.
