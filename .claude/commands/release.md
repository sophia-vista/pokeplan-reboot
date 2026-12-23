---
description: Move published changelog fragments into CHANGELOG.md in one PR, then stop for the owner's approval
argument-hint: "[--dry-run]"
---

Release what `main` has merged since the last `vX.Y.Z` tag. Arguments: `$ARGUMENTS`.

**Dry run** (`--dry-run` in the arguments): change nothing. No file edits, no branch, no commit, no push, no PR, no label. Do
steps 1 to 4 read-only, say which commands steps 5 and 6 would run, and print the report (the end of this file) with the
changelog entry as it would be written.

How releases work here: `release-apk.yml` publishes every merge to `main`, takes the next version from the tags
(`tools/update/version.py next`) and creates the `vX.Y.Z` release. PRs add a fragment in `changes/`. This command only
moves published fragments into `CHANGELOG.md`. **Never tag by hand, and never merge the release PR:** the owner approves it.

## 1. Collect

1. `git fetch origin main '+refs/tags/v*:refs/tags/v*'` (not `--tags`: the rolling `latest` tag moves on every merge and
   makes that fetch fail), on a branch from `origin/main`.
2. `python3 tools/update/version.py collect` prints the sections; if it prints nothing, stop.
3. A dry run stops here. Otherwise `python3 tools/update/version.py collect --write`.

## 2. Tidy the sections

One opening line per section: what it is about, whether reward numbers changed (`RewardRules.VERSION`), and whether stored
data needs a migration. Plain words, lead words in bold, PR number at the end of each bullet.

## 3. The PR

One commit, `chore(repo): Update the changelog`. Open the PR, add no CI label (`ship-pr`), and **stop**.

## Report

```
Changelog up to <X.Y.Z>   [DRY RUN: nothing changed]
PR: <url, or "would open">
```
