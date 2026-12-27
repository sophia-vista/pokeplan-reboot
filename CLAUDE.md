# PokéLife (reboot)

- `docs/pokelife/` is the source of truth for what to build (start at its `README.md`). `docs/design.md` and `docs/economy.md` describe what the code does today and lose to it; a rule changes in the owning `docs/pokelife/` file first.
- The app is PokéLife; PokéPlan is now only its Plan module. Packages (`app.pokeplan.*`), the repo, the Android application id and the save keep the old name.
- Android is the only product platform. Local first: no Supabase, accounts, server or sync between devices; an encrypted safety copy to the owner's own cloud is wanted (REP-170); rewards are decided on the phone.
- Heal and Mint rows and every backup of them are sealed (AES-256-GCM, Android Keystore): never write them unsealed, never log them.
- Any new feature, screen or refactor: load `shared-parts` first. One job, one shared part or engine; never a private copy.
- No code comments. A reason the code cannot show goes to `docs/decisions/<module>.md`. `commentRatchet` (part of `jvmTest`) fails on a new comment; `/delete-comment` removes the old ones and lowers the limit.
- Art: real game assets only (PokeAPI/Showdown; PMD SpriteCollab sprites preferred, CC BY-NC 4.0, credit the artists). Never hand-draw, generate or procedurally draw pixel art. UI chrome is drawn in code.
- Cloud sessions: run `.claude/hooks/wait-for-setup.sh` (timeout 600000) before the first Gradle command (if it reports a failure: `CLAUDE_CODE_REMOTE=true .claude/hooks/session-start.sh`).
- Delegate without being asked: every Gradle gate or long build to `gate`; a spec lookup over more than one section to `spec-reader`. Anything else is your judgement (`swarm-workflow`). Game-rule and economy decisions and the final review stay in the main session.
- Standing request from the owner: when a session's work is done, load `ship-pr`, open the PR and merge it without waiting to be told. Ask first only for a schema migration, a store cutover, sealed Heal or Mint data, or a failing gate. A change to a screen or widget also waits for the owner's yes (see the screens rule below).
- Exception: the scheduled upkeep runs (`weekly-upkeep` skill) and `/release` open a pull request and never merge it.
- Asking the owner: write each question standalone (what it is in plain words, why it matters in one sentence, two or three lettered options, your recommendation), number them, and gather all of them into one list before building. For one left unanswered, use the recommendation and list it in the PR body under "Defaults applied".
- Screens are approved by picture: show each changed screen as three pictures side by side, **before**, the **approved design** (`docs/pokelife/DRAWINGS/`) and the **design as built**. Stick to the approved design, say where the build differs, and get a yes before merging.
- End a finished topic with a handoff prompt for the next session: what shipped (PR numbers), what is open and its state, decisions waiting on the owner, the next item and where its spec lives.
- Keep replies short; don't restate the diff.
- When compacting, keep: the task and its backlog id, the branch and `VERSION`, decisions the owner made this session, files changed and why, failing tests with their first error line, open questions. Drop: file contents already read, search output, Gradle logs, abandoned approaches.
