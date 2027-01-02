# Decision records: repo-tooling

Moved here from code comments in the comment audit (21 November 2026). Each entry is a decision, rule or constraint that
the code alone does not show. Entries are grouped by source file; a line saying "Documented in" means the owning doc
already holds the rule and the entry only points to it.

## `.claude/hooks/claim.sh`

### claim.sh clash rule

`claim.sh` looks for every word of four or more letters of the claim (the backlog id counts too) in the other unmerged branches. Two hits of different words, or a hit on the id, is a clash: exit 2 and nothing is claimed, unless FORCE=1.

### History is deepened before branches are compared

A cloud session starts from a shallow clone. Where `main`'s history is cut off, every old merged branch counts as unmerged, so false branches were listed and unrelated claims were refused (26 December 2026). Both hooks fetch 1,000 more commits of `main` when fewer are present: about 5 seconds, once per container. A branch that still shares no history with `main` is counted as not comparable instead of being shown as in flight.

## `tools/setup-cloud.sh` and `.claude/hooks/session-start.sh`

Codex runs the shared installer synchronously. Claude Code wraps it in a remote-only asynchronous hook so local sessions skip provisioning.

### Android SDK level in session-start.sh

The session start hook installs `platforms;android-37.0` and `build-tools;37.0.0` because `androidApp/build.gradle.kts` sets `compileSdk = 37`. Raise the hook's SDK level together with `compileSdk`, or cloud builds fail for want of the platform.

### Maven mirror init script

Maven Central rate-limits the shared cloud proxy, so the session start hook writes a Gradle init script (`~/.gradle/init.d/mirror.gradle.kts`) that tries Google's mirror of Maven Central first. It applies only where repositories are already declared, so the settings repositories (Google's Maven among them) stay in use.

### The warm-up compiles the app
The setup hook compiles `:composeApp:compileKotlinJvm` before it writes `.done`, so a fresh container pays for the daemon and dependency downloads while the session is still reading. It runs before `.done` so that no second Gradle build starts beside it and takes a second daemon's memory.

### The setup runs once, under a lock

Session start also fires when a session or a sub-agent compacts its context. Each run used to delete `.done` and start another Gradle build in the same folder, which removed class files under a running gate (26 December 2026). The hook now ignores compaction, holds a lock while it works and stops when the setup is already done. The lock is not handed to Gradle, because its daemon would hold it after the hook ends. A failed warm-up writes its reason into `.done`, so the next session retries it and the wait script says so.

## `.github/workflows/release-apk.yml`

### release-apk

A publish is never cancelled half way, because `latest` is deleted and then created again. That step tries up to five times and deletes again before each try: on 2 January 2027 one server error from GitHub between the two left the app with no release to read until the job was run again. Only `main` publishes, so a manual run on another branch cannot replace what the phone updates to; it only runs the tests.

### Release workflow concurrency

The release workflow runs in one concurrency group per branch (`latest-apk-<ref>`) with `cancel-in-progress: false`, so two merges close together cannot delete each other's release halfway. GitHub keeps one waiting run per group and cancels the one before it; the newer merge's release then carries both. The branch is in the name because a run started by hand on a branch would otherwise cancel a waiting release of `main`.

### Tests before a release

Until 28 December 2026 a merge was published without a test run on GitHub (REP-316). Now the `tests` job runs the affected test tasks with the release tier against `HEAD^1` (the merge's first parent), and the `publish` job needs it, so one failure publishes nothing and the phone keeps its version. A branch dispatch still runs the full regression after the affected release check. The next green merge publishes the blocked changes too: the version and the notes count from the last published tag.

- **Three jobs: the tests and the build side by side, then the publish.** Until REP-317 the build waited for the tests, which added about six minutes to every release. Only `publish` can write to the repository, and it starts only when both others passed. The tests keep a read-only token and their own time limit, so a slow test cannot cut a publish in half. A run started by hand on a branch runs the tests and publishes nothing; the other two jobs run on `main` only.
- **The APK goes from `build` to `publish` through the Actions cache,** not as an artifact, because artifacts hit the storage quota before. The key holds the run and the attempt, and `publish` checks the SHA-256 that `build` reported, so it can only publish what this run built. A missing entry stops the publish. GitHub drops an entry nobody read for a week: then use "Re-run all jobs", not "Re-run failed jobs".
- **`version.py newest` runs in both jobs.** "Re-run failed jobs" repeats only `publish`, with the version its build got at the time, so `publish` has to check again that no newer version is out.
- **`-PfreshTests`** turns off Gradle's build cache and local up-to-date reuse for tests. Some tests read files Gradle does not track (`androidApp`'s fixtures, `data`'s old databases), so a cached pass could hide a failure. Compiling still uses the cache.
- **`--continue`** lists every failing test in one run. It still fails.
- **Changelog fragments are checked by `versionToolTest`,** which the gate runs for any change in `changes/`. Until 2 January 2027 the gate skipped that folder, so a wrong first line still showed only after the merge. Eight of the 100 runs up to 28 December 2026 failed because a fragment began with `change`, which showed only after the merge.
- `tools/update/test_release_workflow.py` is part of `jvmTest` and fails when one of these rules is lost.

The [test tiers](../pokelife/ARCHITECTURE/TEST_STRATEGY.md) keep the standard pre-merge gate. Release runs fresh tests with a short list of detailed Compose exclusions. From 29 December 2026 to 1 January 2027 that list also held the design source checks (`CopyBudgetTest`, `TokenBudgetTest`, `MiddleDotTest`, `DegreeSignTest`), so a change to a screen passed the gate without them. They only read source and take seconds, so they are back in release; slow picture and spacing checks stay out (owner: no slow releases). A branch dispatch also runs the complete suite, even after a failed release check. The longer branch job allowance accounts for hundreds of opt-in screenshot scenarios. The release job retains its 40 minute limit. Compare step durations and the JUnit XML counts in the logs separately. Class times overlap across workers.

### Quick checks before a push

`.githooks/pre-push` runs `tools/checks/prepush.py`: changelog fragments, captions, comments and the asset list. Turn it on once for each clone with `git config core.hooksPath .githooks` (the cloud setup does it). It reads the working tree and starts no Gradle, so it does not replace the gate. Comments and assets are checked only in files changed since `origin/main`, because reading every source file takes half a minute and hashing all 51,000 assets takes many minutes on Windows. The caption rule moved from `CopyBudgetTest` to `tools/checks/captions.py`, so the hook and `jvmTest` (through `captionCheck`) share one copy.

### An old commit cannot replace a newer app

`version.py newest` stops the publish when the newest `vX.Y.Z` tag is not in the commit's history. Without it, "Re-run jobs" on an old failed run would give old code a new, higher version number and the phone would install it. Re-running the newest commit is still allowed, so a publish that stopped halfway can be finished.

### Pinned actions

A tag such as `v4` can be moved to other code, so each action is named by its commit. Pinned on 28 December 2026 to what `v4` meant then: `actions/checkout` 4.4.0, `actions/setup-java` 4.9.1, `gradle/actions` 4.4.3, `actions/cache` 4.3.0. Pillow is checked against the hashes in `tools/assets/requirements.txt` (Python 3.11 to 3.15, 64-bit Linux). To update, take the commit of the new version (`git ls-remote`, the `^{}` line when there is one) and change it in every job and here.

### The update manifests beside the APK

Every release carries `update.json` as well as its APK: version, build, asset name, size, SHA-256, commit and date. It is
a separate asset so the app can learn of a build without downloading 120 MB and without the GitHub API's
unauthenticated rate limit. The rolling release's manifest is attached under the fixed tag `latest`, which every merge
deletes and recreates (the asset URL stays the same); `pokeplan.apk` itself is never renamed, because the app builds its
download URL from that name. A version's own release (`vX.Y.Z`, one per merge, its number from `tools/update/version.py`; only the newest 10 are kept, the tags all stay) carries a
second manifest for the versioned APK (`pokeplan-vX.Y.Z.apk`), plus the small update patches. The repository is public,
so the app reads them without a token; making it private again would need an authentication path before the updater
could work.

### The version's release is published before the rolling one

The app reads the rolling release only to learn which version is newest, then reads that version's own release for the
APK and the patches (the builds the updater installs are the versioned APKs, so a patch's base is a released APK rather
than an arbitrary merge build). The workflow creates the version's release first and the rolling release last, so the
app never sees a version whose release is not ready. Each version's release carries patches from the last three
versioned APKs (`tools/update/make_patch.py`), about 4 to 20 MB each, and their `fromBuild` is read from the older
release's `update.json`. The patches are byte-for-byte reconstructions of the signed APK, so no signing key is ever in
the app; a patch that does not reproduce the manifest's SHA-256 is dropped and the full APK is downloaded instead.

## `build.gradle.kts`

### One command for the whole gate

Until the affected-test selector below, `./gradlew gate --continue` ran every `jvmTest`, `:androidApp:testDebugUnitTest` and `:androidApp:assembleDebug` in one Gradle run (REP-317). Sessions ran them one after another: 7m 9s, 2m 33s and 1m 42s on 28 December 2026. In one run the Android half compiles while the page tests run: from a clean build with the build cache off it took 7m 0s on four cores, against 11m 24s for the three commands of pull request 877. `--continue` finishes the rest when one part fails, and the next run repeats only what failed.

### Gate runs only the tests a change can affect

`tools/testing/affected.py` compares the working tree with the merge base of `origin/main` (or `--base` / `-PaffectedBase`), adds untracked files, and maps each changed path to its module's test task plus every module that depends on it. A test-only change runs only that module's tests; in Compose and Android, when every changed test is a named `*Test.kt` class with a matching declaration, a Gradle filter runs only those classes. Shared test helpers, production changes and dependency-driven selections keep the whole module. Shared build files, unknown paths, a clean tree or a missing base run every test; `-PgateAll` forces the full gate. A successful docs-only selection runs no tests. The module dependency graph is read from `settings.gradle.kts` and each module's `build.gradle.kts`, so a new module dependency is picked up without editing the selector. Tool changes select their own Python checks; module `jvmTest` no longer runs all tool tests. Compose tests default to the release tier; detailed UI checks need `-PtestTier=full`. The gate always builds `:androidApp:assembleDebug`. The release workflow uses the same selector with `--base HEAD^1 --gradle-args` and the release tier, and a selector failure stops the step instead of falling back silently. It does not run `toolGate` unconditionally. A branch dispatch still runs full regression.

Release builds keep generated version values in `app-version.properties` resources instead of Kotlin source, so changing the version or build number does not recompile Compose. `prepareComposeAssets` and `packComposeAssets` cache only the static asset tree, and `prepareComposeChangelog` writes the generated notes after packing without declaring it as a packed output, so notes changing every version do not invalidate the 51,000 static assets. The publishing job downloads older APKs and builds their patches in parallel.

### The migration check can crash by chance

`:data:verifyCommonMainDataDbMigration` failed once with "Comparison method violates its general contract!" (28 December 2026), and passed when repeated with no change. It comes from SchemaCrawler inside SQLDelight 2.4.1: it sorts tables in one thread while others still fill them in. SchemaCrawler has a switch, `SC_SINGLE_THREADED`, but SQLDelight starts the check in its own process and passes on neither a system property nor the environment, so it cannot be set from here (tried on 2.4.1; REP-344). With exactly this message, run the gate again; any other failure of this task is a real one.

### Test logging in root build

The root build sets Gradle `testLogging` to print a failing test's whole stack trace (the default is one line), so a failure can be diagnosed from the log.
