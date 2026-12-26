# Decision records: repo-tooling

Moved here from code comments in the comment audit (21 November 2026). Each entry is a decision, rule or constraint that
the code alone does not show. Entries are grouped by source file; a line saying "Documented in" means the owning doc
already holds the rule and the entry only points to it.

## `.claude/hooks/claim.sh`

### claim.sh clash rule

`claim.sh` looks for every word of four or more letters of the claim (the backlog id counts too) in the other unmerged branches. Two hits of different words, or a hit on the id, is a clash: exit 2 and nothing is claimed, unless FORCE=1.

### History is deepened before branches are compared

A cloud session starts from a shallow clone. Where `main`'s history is cut off, every old merged branch counts as unmerged, so false branches were listed and unrelated claims were refused (26 December 2026). Both hooks fetch 1,000 more commits of `main` when fewer are present: about 5 seconds, once per container. A branch that still shares no history with `main` is counted as not comparable instead of being shown as in flight.

## `.claude/hooks/session-start.sh`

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

A publish is never cancelled half way, because `latest` is deleted and then created again. Only `main` publishes, so a manual run on another branch cannot replace what the phone updates to.

### Release workflow concurrency

The release workflow runs in one concurrency group (`latest-apk`) with `cancel-in-progress: false`, so two merges close together cannot delete each other's release halfway.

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

### Test logging in root build

The root build sets Gradle `testLogging` to print a failing test's whole stack trace (the default is one line), so a failure can be diagnosed from the log.
