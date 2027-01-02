# PokéLife (reboot)

- `docs/pokelife/` is the source of truth for what to build (start at its `README.md`). `docs/design.md` and `docs/economy.md` describe what the code does today and lose to it; a rule changes in the owning `docs/pokelife/` file first.
- The app is PokéLife; PokéPlan is now only its Plan module. Packages (`app.pokeplan.*`), the repo, the Android application id and the save keep the old name.
- Android is the only product platform. Local first: no Supabase, accounts, server or sync between devices; an encrypted safety copy to the owner's own cloud is wanted (REP-170); rewards are decided on the phone.
- Heal and Mint rows and every backup of them are sealed (AES-256-GCM, Android Keystore): never write them unsealed, never log them.
- Any new feature, screen or refactor: load `shared-parts` first. One job, one shared part or engine; never a private copy.
- No code comments. A reason the code cannot show goes to `docs/decisions/<module>.md`. `commentRatchet` (part of `jvmTest`) fails on a new comment; `/delete-comment` removes the old ones and lowers the limit.
- Art: real game assets only (PokeAPI/Showdown; PMD SpriteCollab sprites preferred, CC BY-NC 4.0, credit the artists). Never hand-draw, generate or procedurally draw pixel art. UI chrome is drawn in code.

## Working in this repository

- Claude Code imports this file. Codex and OpenCode read it directly. Skills live in `.claude/skills/<name>/SKILL.md` and are linked from `.agents/skills/`. Read the relevant file directly if discovery is unavailable.
- In OpenCode, Claude-specific models, hooks and named agents do not apply; use OpenCode's own subagents.
- Before searching or reading code, use CodeGraph (`codegraph_codegraph_explore`, or `codegraph explore` in a shell). A new worktree has no index: pass the main checkout as `projectPath`, and read the worktree's file before editing it.
- OpenDesign is for prototypes of new or redesigned screens only: load `open-design`. Compose and `docs/pokelife/FEATURES/DESIGN_SYSTEM.md` win over a prototype.
- For gameplay use `game-rules`, for art use `game-assets`, for screens use `compose-ui` and `spacing-system`. Before picking backlog work check `parallel-sessions`. The release and UI audit procedures live in `.claude/commands/`.
- Claude-specific models, hooks and named agents apply only in Claude Code. In Codex, work directly unless delegation is authorized. Keep game decisions and final review in the main session.
- In a fresh Codex Linux environment needing Android builds, run `bash tools/setup-cloud.sh` from the checkout (see README for side effects). Claude remote sessions use the startup hook instead. Skip setup for documentation work.
- Turn on the quick push checks once for each clone: `git config core.hooksPath .githooks`.
- Run targeted tests with `./gradlew :<module>:jvmTest --tests '<pattern>' --console=plain`. Before merging run `./gradlew gate --continue --console=plain`. Redirect long output to a log and preserve the exit status. Report the first failure and log path.
- Respect the assigned branch. Never force-push, push directly to main, hard-reset to origin/main, or read SQLDelight database snapshots or kotlin-js-store/yarn.lock. Follow the active environment's authorization rules for publishing, merging and remote claims.

## Delivery

- Standing request from the owner: when a session's work is done, load `ship-pr`, open the PR and merge it without waiting to be told. Ask first only for a schema migration, a store cutover, sealed Heal or Mint data, or a failing gate. A change to a screen or widget also waits for the owner's yes (see the screens rule below).
- Exception: the scheduled upkeep runs (`weekly-upkeep` skill) and `/release` open a pull request and never merge it.
- Asking the owner: write each question standalone (what it is in plain words, why it matters in one sentence, two or three lettered options, your recommendation), number them, and gather all of them into one list before building. For one left unanswered, use the recommendation and list it in the PR body under "Defaults applied".
- Screens are approved by picture: show each changed screen as three pictures side by side, **before**, the **approved design** (`docs/pokelife/DRAWINGS/`) and the **design as built**. Stick to the approved design, say where the build differs, and get a yes before merging.
- End a finished topic with a handoff prompt for the next session: what shipped (PR numbers), what is open and its state, decisions waiting on the owner, the next item and where its spec lives.
- Keep replies short; don't restate the diff.
- When compacting, keep: the task and its backlog id, the branch and `VERSION`, decisions the owner made this session, files changed and why, failing tests with their first error line, open questions. Drop: file contents already read, search output, Gradle logs, abandoned approaches.
