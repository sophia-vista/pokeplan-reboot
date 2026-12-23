---
name: ship-pr
description: Opening, gating and merging a pull request for PokéLife: branch names, CI rules and labels, the test gate, the merge rule, the billing fallback with a hand-built APK. Use before opening, updating or merging a PR, or when CI or Actions misbehave.
---

# Shipping a PR

The owner's rules. This file is the full text; CLAUDE.md keeps only the standing request to open and merge the PR when a session's work is done.

## Branches and pull requests
- `main` is the stable branch. Don't push to it directly (the one exception is the first "Initial commit"): every change reaches it through a pull request.
- **Every change starts a new branch from the latest `main`** (`git fetch origin main && git checkout -b <name> origin/main`), even a one-word fix. **One PR per session (owner's rule, 6 November 2026): bundle everything a session does, several backlog items included, into one branch and one PR, and run the full local gate and merge once at the end, not after each item.** Commit per item inside the branch so the history stays readable. Split off a separate PR only for a change the owner may want to revert on its own (a risky migration, a store cutover) or one that cannot wait for the rest. Never reuse a branch whose PR is merged or closed (a cloud session's own branch is the one exception, below).
- **Branch names:** `<type>/<area>-<topic>`, lowercase, words joined with hyphens, the topic 1 to 4 words. It must match `^(feat|fix|content|design|chore|docs)/(auth|home|focus|tasks|pokedex|party|settings|data|ui|build|repo|care|heal|mint|link|gear|world)-[a-z0-9]+(-[a-z0-9]+)*$`.
  - Types: `feat` (new behaviour or screen), `fix` (something broken), `content` (Pokédex entries, FAQ text, rarity and reward tables, strings), `design` (layouts, styles, drawables), `chore` (dependencies, Gradle, cleanup), `docs` (CLAUDE.md, README, comments).
  - Areas: `auth` (the starter pick and first run), `home`, `focus` (timer, eggs, Deep Focus), `tasks` (planner, reminders, candy rewards), `pokedex`, `party` (party, PC, levelling, evolution), `settings` (settings and profile), `data` (the stores in `app-core/` and the database in `data/`), `ui` (shared widgets and navigation), `build` (Gradle, CI), `care`, `heal`, `mint`, `link`, `gear` and `world` (that module), `repo` (everything else). A change that touches several areas but serves one takes that area; otherwise `ui` or `repo`.
  - Examples: `fix/focus-deep-focus-threshold`, `content/pokedex-gen-three`, `feat/tasks-recurring-reminders`, `chore/build-upgrade-agp`.
- **Claude sessions:** a cloud session is handed its own branch (`ccr-…`, `claude/…`) and may push only there, so it works on that branch (`claim.sh` and `in-flight.sh` already assume it) and the naming rule above applies to branches made by hand. If its PR is already merged, restart the same branch from the latest `main`. Never push to `main`.
- **After the changes, open a PR** into `main`: bring in the latest `main` first, run `./gradlew jvmTest` from the repo root, and read the diff once more. **Test locally and merge on that (owner, 25 November 2026, confirmed 22 December 2026).** When the session's environment cannot run a check (a sandbox without AAPT2 or Skia, for example), say so in the PR body. Title: `<type>(<area>): <what changed>`, sentence case, no final period, e.g. `fix(focus): Reset the timer when the screen turns off`. **Once the local gate passes and the PR has no merge conflict, Claude merges it (a merge commit)** (the owner's standing rule; the cloud sandbox cannot delete remote branches, so GitHub's "Automatically delete head branches" setting or the owner removes them); while the gate is red because of the PR, Claude fixes it first.
- **If GitHub Actions cannot run because of billing** (the checks fail to start or the run says the account is locked or payments failed, not a red test), CI is not a gate: run `./gradlew jvmTest` locally instead, merge the PR once those pass and it has no conflict, and **end the session by building the APK by hand with a build number**, since `release-apk.yml` will not run. Use `POKEPLAN_VERSION="$(python3 tools/update/version.py next)" POKEPLAN_BUILD=<N> ./gradlew :androidApp:assembleDebug` (fetch the tags first), where N is one more than the build in the title of the newest "Latest build (vX.Y.Z, build N)" release (`list_releases`); N labels the build in About, while the `versionCode` comes from `POKEPLAN_VERSION`. Send `androidApp/build/outputs/apk/debug/` `*.apk` to the owner with `SendUserFile`, saying the version and build number. The handoff prompt says Actions was down, so the owner knows the release was not published and the next build number may need correcting.

## The gate, merging, scope
- **The test gate:** `./gradlew jvmTest` takes a few minutes since it skips the screenshots (all of them took about 12 more; `-Pscreenshots` renders them, CI does). While working run only the targeted tests (`:module:jvmTest --tests ...`, `:composeApp:compileKotlinJvm`); run the full `./gradlew jvmTest` once, on the merged head, just before the PR (if `main` moves after that, see below). While it runs in the background, draft the PR body and re-read the diff; do not poll. Trust the run you started last: a Monitor notice from an older run is stale, so check it against the current run before acting on it.
- **When `main` moves after your gate passed (owner, 22 December 2026):** run the full gate once per session. Merge the new `main` in, then recheck only what the new commits can affect (`git diff --stat HEAD...origin/main`, run before merging). The heaviest matching row wins:

  | What the new `main` commits touch | What to run |
  |---|---|
  | Only docs or `changes/` | Nothing |
  | Only modules your change does not depend on and that do not depend on yours | `./gradlew :composeApp:compileKotlinJvm` |
  | A module yours depends on or is used by, or the same files | `jvmTest` of the affected modules |
  | A schema migration, sealed Heal or Mint data, reward rules, or Gradle files | Full `./gradlew jvmTest` |

- **"Merge" means all of it:** commit, push, fetch `main` and merge it in (prefer `main`'s version of a feature both sides built), run the gate (or the recheck below), add the fragment in `changes/`, open the PR, merge it once it is clean (see Branches and pull requests), then say what merged. Do not stop after the push, and if something blocks the merge, say exactly what.
- **Close the record after the merge:** the backlog row and the fragment move together. A backlog row that is only partly built is never marked done.
- **Keep PRs scoped (owner's one-PR-per-session rule still holds):** inside the one branch, commit per item, and split off a separate PR only for something risky or urgent, as that rule says; a small urgent fix (a visible bug) is such a case and should not wait for the rest.

- **Android unit tests are not part of `jvmTest`:** run `./gradlew :androidApp:testDebugUnitTest` (Robolectric on the JVM: `LiveStore`, sealing with `FakeAndroidKeyStore`, reminders, receivers, widgets' save) after touching `androidApp/` or an `androidMain` source set. A cloud sandbox may lack the Android SDK's AAPT2 and the Skia natives; say in the PR body exactly what could not run.
- **A PR that ships something adds `changes/<branch-topic>.md`** (format in `changes/README.md`) and leaves `VERSION` and `CHANGELOG.md` alone. The release workflow takes the next version from the tags (`tools/update/version.py`). `VERSION` is only the lowest number it may use: edit it to start a new major.

## CI and Actions
- **Actions are used sparingly (owner's rule, 6 November 2026):** only `release-apk.yml` runs, and it skips merges that change only docs or notes. The local `./gradlew jvmTest` is the gate.
- `.github/workflows/release-apk.yml` publishes every merge to `main` as the "latest" GitHub release with `pokeplan.apk` (the debug build, signed with the shared committed key; the R8 release build of REP-141 is on hold since 0.373.0 did not open on the owner's phone), so the newest app can be installed from a phone.
