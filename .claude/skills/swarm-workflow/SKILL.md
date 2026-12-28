---
name: swarm-workflow
description: "PokéLife specifics for delegation and token use (the general rules are in the personal kit): when to use the project agents (scout, spec-reader, builder, docs-writer, gate), when not to, model and effort choice, and keeping Gradle output and images out of context. Use at session start, before spawning a sub-agent, before a long build, or when deciding who does a task."
---

# Swarm workflow and token use

- **Model and effort (owner, 22 December 2026):** `.claude/settings.json` sets `opusplan` at `medium` effort: Opus 5.6 in plan mode, Sonnet 5.6 otherwise (Claude Code 2.1.354 or later). Plan game-rule, economy, migration and sealed-data work in plan mode, or start those sessions with `/model opus`. No other mid-session `/model`, no fast mode on unattended runs. `/clear` between unrelated tasks; `/compact <focus>` only at a natural break.
- **Project agents:** `scout`, `spec-reader`, `builder`, `docs-writer` and `gate` in `.claude/agents/`. For repo-wide checks ("is everything still good"): `gate` for the build and test commands, one `scout` per module for docs-versus-code drift.
- **Gradle output is long:** run builds and tests with `--console=plain` and trim to what matters, e.g. `./gradlew jvmTest --console=plain 2>&1 | grep -E "FAILED|BUILD|e: |Test.*>" | head -40`, or hand the run to `gate`. Re-run only the failing module or class (`--tests`). Run the slow ones (`simulateEconomy`, `assembleDebug`) only when the change needs them.
- **Images:** open a `ScreenshotTest` PNG or a sprite only for the screen or Pokémon you changed.
- **Tests:** take the expected value from the spec (`docs/pokelife/`), never from the code under test.
