---
name: delete-comment
description: Remove code comments from PokéLife, keep the decisions they hold in docs/decisions, file shortcuts they excuse in the backlog, and lower the comment limit. Use when asked to delete or clean up comments, or when commentRatchet fails.
---

# Delete comments

The tool is `tools/comments/comments.py` (run from the repo root). It covers all code. Comments that tests or tools read (`copy-ok`, `noinspection`, `language=`, `shellcheck`, `noqa`, `type: ignore`, shebangs) stay and are not counted.

## Steps

1. Bring in the latest `main`. Run `.claude/hooks/in-flight.sh` and leave out every file a live branch changes (`git diff --name-only origin/main...origin/<branch>`).
2. List what is there: `comments.py count`, then `comments.py show <files>`.
3. Read every comment and sort it:

| Kind | What it is | Action |
|---|---|---|
| Tautology | Repeats what the code shows | Delete |
| Stale | About code or information that is no longer true, or an old spec section number | Delete |
| Excuse | Makes a shortcut acceptable | Delete, and add a row to `docs/pokelife/IMPLEMENTATION_BACKLOG.md` naming the file and the fix |
| Decision record | A reason, rule or constraint the code cannot show | Write it in `docs/decisions/<module>.md`, then delete |

Unsure means decision record. Game rules stay owned by `docs/pokelife/`. For many files, give each agent its own file list and have it write records and excuses to scratch files; agents do not edit source.

4. Remove them: `comments.py strip <files>`. Never remove them by hand.
5. Check that only comments changed: `comments.py verify origin/main`.
6. Lower the limit: `comments.py update`. It can only lower numbers.
7. Run `./gradlew jvmTest :androidApp:testDebugUnitTest`.
8. Report the comment lines removed and the number left (`comments.py count`).

## The limit

`config/comment-baseline.txt` holds the comment lines each file may still have. A new file may have none. `./gradlew commentRatchet` checks it, and every `jvmTest` runs it. Never raise a number by hand. It also fails when a limit is above the real count: run `python3 tools/comments/comments.py update`.
