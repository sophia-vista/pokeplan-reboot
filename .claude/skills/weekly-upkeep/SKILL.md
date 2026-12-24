---
name: weekly-upkeep
description: The weekly unattended upkeep run for PokéLife (dead code, flaky tests, docs, one chore a week). Use when the scheduled task "PokéLife weekly upkeep" fires or the owner asks for an upkeep run.
---

# Weekly upkeep

Nobody is watching the run, so it ends in one small pull request for the owner to merge, or in nothing. This overrides the standing request to merge and `ship-pr`'s merge rule. The rest of `ship-pr` applies.

## Before starting
1. List open pull requests (`gh api "repos/{owner}/{repo}/pulls?state=open&per_page=100"`). If one has "Weekly upkeep" in its title, change nothing and reply with its link.
2. Put the session's branch on the latest `main`: `git fetch origin main && git checkout -B <session branch> origin/main`. If the later push is rejected because the remote branch holds an upkeep PR the owner closed, run `git merge -s ours origin/<session branch>` so those commits stay out of the files, then push. Never force-push.
3. Run `.claude/hooks/wait-for-setup.sh` and `.claude/hooks/in-flight.sh`. Leave alone every file a live branch changes.
4. Pick the chore: `echo $(( ($(date +%s) / 604800 + 1) % 3 ))`. 0 is dead code, 1 is flaky tests, 2 is docs. If the owner names a chore, do that one.

## The chores
**Dead code.** Unused Kotlin, resources and tool scripts, each proven by search. Keep anything reached by name or from outside: save keys, database schema and migrations, backup formats, sealed Heal and Mint code, manifest entry points, serialized names and CI scripts.

**Flaky tests.** Run `./gradlew jvmTest --rerun-tasks` 3 times through the `gate` agent. A test is flaky if its result changes between runs with no code change. Fix the cause (time, randomness, order, shared state). A test that fails every time is broken, not flaky: report it, and fix it only if the cause is plain.

**Docs.** Check `README.md`, `docs/code-map.md`, `docs/design.md`, `docs/economy.md` and the skills against the code and correct the stale ones. `docs/pokelife/` says what to build and `CLAUDE.md` holds the owner's rules: where the code differs from either, report it and change neither.

## Limits
- At most about 300 changed lines. Leave the rest for a later run.
- No new dependencies. Never skip, disable or delete a test to get green.
- No change a player would notice, no screen or widget change, no reward or economy change.

## Ending the run
- Nothing worth changing: no pull request. Reply "Nothing to do" and name the chore.
- Otherwise: pass `./gradlew jvmTest` (plus `:androidApp:testDebugUnitTest` if Android code changed, saying so if it cannot run), push, and open a pull request titled `<type>(repo): Weekly upkeep, <what changed>`. Give the evidence for each change, and list anything unsure as a question instead of changing it. No `changes/` fragment, since nothing ships to the player.
- Never merge. Reply with the link and one line on what changed.
