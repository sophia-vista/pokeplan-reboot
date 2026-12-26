#!/bin/bash
STATUS="$HOME/.pokeplan-setup"
[ "${CLAUDE_CODE_REMOTE:-}" != "true" ] && exit 0
idle=0
for _ in $(seq 1 300); do
  if [ -f "$STATUS.done" ]; then
    if [ -s "$STATUS.done" ]; then echo "$(cat "$STATUS.done")" >&2; fi
    exit 0
  fi
  if [ -f "$STATUS.failed" ]; then
    echo "Session setup $(cat "$STATUS.failed"); run it by hand: CLAUDE_CODE_REMOTE=true .claude/hooks/session-start.sh" >&2
    exit 1
  fi
  if flock -n "$STATUS.lock" true; then idle=$((idle + 1)); else idle=0; fi
  if [ "$idle" -ge 30 ]; then
    echo "Session setup is not running and never finished; run it by hand: CLAUDE_CODE_REMOTE=true .claude/hooks/session-start.sh" >&2
    exit 1
  fi
  sleep 2
done
echo "Session setup is still running after 10 minutes." >&2
exit 1
