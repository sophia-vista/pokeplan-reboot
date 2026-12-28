---
name: parallel-sessions
description: Several PokéLife sessions run at once, so two can pick the same backlog chunk. Use when picking the next chunk, claiming it, releasing it, or just before opening a PR to re-check for duplicate work.
---

# Parallel sessions

The session-start hook prints what other sessions have pushed and not merged (`.claude/hooks/in-flight.sh`, last 3 days, with each branch's first commit and folders). Run it again by hand any time; `in-flight.sh <word>` filters.

- **Building waits for the owner:** pick a chunk only when the owner opens building or names one.
- **Pick** the first backlog item in "Order of work" (`docs/pokelife/IMPLEMENTATION_BACKLOG.md`) that no in-flight branch or recent merge on `main` covers. When in doubt, read that branch's commits: `git log origin/<branch> --not origin/main`.
- **Take new backlog ids from "Next free id"** and raise it in the same commit. Two branches can still take the same one: on a merge, the branch that merges second renumbers its own rows.
- **Claim it as your first action**, before reading code: `.claude/hooks/claim.sh "<backlog id> <topic>"` checks the other branches for the same words (exit 2: pick another), then pushes an empty `claim: ...` commit on your session branch. `FORCE=1` only for a chunk that is really different. To drop a chunk or when it is already done elsewhere: `claim.sh --release "why"`.
- **Re-check before the PR:** `git fetch origin main`, run `in-flight.sh` again, merge `main` in. If `main` or another branch has the same work, stop and say so instead of merging a duplicate; port only what is missing. Do not edit `VERSION` or `CHANGELOG.md`: add a fragment in `changes/`.
- Files many sessions edit (`IMPLEMENTATION_BACKLOG.md`, `GameStore.kt`, `App.kt`): merge `main` in early and often; add your lines at the end of a section so conflicts stay trivial.
