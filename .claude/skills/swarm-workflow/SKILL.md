---
name: swarm-workflow
description: Token-aware working style for PokéLife sessions: when to use the project agents (scout, spec-reader, builder, docs-writer, gate), when not to, model and effort choice, the advisor, and keeping Gradle output and images out of context. Use at session start, before spawning a sub-agent, before a long build, or when deciding who does a task.
---

# Swarm workflow and token use

Every request resends the whole context, and a cold cache costs about 20 to 25 times a warm one. Keep sessions short and single-topic, and keep big files and noisy output out of context.

- **Model and effort (owner, 15 November 2026):** choose once at session start and keep it. Sonnet 5.5 for implementation and routine work; Opus 5.5 for game-rule, economy, migration and sealed-data sessions. No `opusplan`, no mid-session `/model`, no fast mode on unattended runs. `/clear` between unrelated tasks; `/compact <focus>` only at a natural break.
- **Advisor:** call `advisor` once after orienting and before writing code, for game-rule and economy changes, schema migrations, anything touching sealed Heal or Mint data, and new module work. Skip it for UI tweaks, tests, docs and one-line fixes. Call it early: each call re-reads the whole transcript uncached. Sub-agents do not call it.
- **Delegate only when it saves context:** a broad search, a spec lookup, a long build, or independent edits in parallel. A task you can finish in a few tool calls you do yourself; a cold sub-agent re-reads what you already know. A user's "use subagents" never means forcing one onto a small edit. Give each sub-agent a self-contained prompt (files, goal, what to return), run independent ones in parallel, ask for short reports, and check them before reporting done.
- **Repo-wide checks** ("is everything still good"): `gate` for the build and test commands, one `scout` per module for docs-versus-code drift; the main session only collects the short reports.
- **Gradle output is long:** run builds and tests with `--console=plain` and trim to what matters, e.g. `./gradlew jvmTest --console=plain 2>&1 | grep -E "FAILED|BUILD|e: |Test.*>" | head -40`, or hand the run to `gate`. Re-run only the failing module or class (`--tests`). Run the slow ones (`simulateEconomy`, `assembleDebug`, the wasm build) only when the change needs them, in the background where you can.
- **Images cost tokens:** open a `ScreenshotTest` PNG or a sprite only for the screen or Pokémon you changed, never a whole folder.
