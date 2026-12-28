# PokéLife in Claude Code

@AGENTS.md

- Claude remote sessions: run `.claude/hooks/wait-for-setup.sh` (timeout 600000) before the first Gradle command (if it reports a failure: `CLAUDE_CODE_REMOTE=true .claude/hooks/session-start.sh`).
- Delegate without being asked: every Gradle gate or long build to `gate`; a spec lookup over more than one section to `spec-reader`. Anything else is your judgement (`swarm-workflow`). Game-rule and economy decisions and the final review stay in the main session.
