#!/bin/bash
cd "${CLAUDE_PROJECT_DIR:-$(pwd)}" 2>/dev/null || exit 0
git rev-parse --git-dir >/dev/null 2>&1 || exit 0
git fetch -q --prune origin 2>/dev/null || { echo "in-flight: could not reach origin, so this list may be out of date." >&2; }
git rev-parse -q --verify origin/main >/dev/null || exit 0
if [ "$(git rev-parse --is-shallow-repository)" = "true" ] && [ "$(git rev-list --count origin/main)" -lt 1000 ]; then
  git fetch -q --deepen=1000 origin main 2>/dev/null
fi

TOPIC="${1:-}"
ME="$(git rev-parse --abbrev-ref HEAD 2>/dev/null)"
DAYS="${IN_FLIGHT_DAYS:-3}"
SINCE=$(( $(date +%s) - DAYS * 86400 ))
SHOWN=0
MORE=0
UNKNOWN=0
out=""
while read -r ref; do
  b="${ref#refs/remotes/origin/}"
  case "$b" in HEAD|main) continue ;; esac
  ts=$(git log -1 --format=%ct "$ref")
  [ "$ts" -ge "$SINCE" ] || continue
  ahead=$(git rev-list --count "origin/main..$ref")
  [ "$ahead" -gt 0 ] || continue
  [ "$(git log --no-merges -1 --format=%s "$ref" | cut -c1-8)" = "release:" ] && continue
  git merge-base origin/main "$ref" >/dev/null || { UNKNOWN=$((UNKNOWN + 1)); continue; }
  subjects=$(git log --no-merges --reverse --format=%s "origin/main..$ref")
  [ -n "$subjects" ] || continue
  first=$(printf '%s\n' "$subjects" | head -1)
  areas=$(git diff --name-only "$(git merge-base origin/main "$ref")" "$ref" 2>/dev/null | awk -F/ 'NF>1{print $1}' | sort | uniq -c | sort -rn | head -4 | awk '{printf "%s ", $2}')
  hay="$b $subjects $areas"
  if [ -n "$TOPIC" ] && ! printf '%s' "$hay" | grep -qi -- "$TOPIC"; then continue; fi
  [ "$SHOWN" -lt 5 ] || { MORE=$((MORE + 1)); continue; }
  SHOWN=$((SHOWN + 1))
  ver=$(git show "$ref:VERSION" 2>/dev/null | head -1)
  age=$(( ( $(date +%s) - ts ) / 3600 ))
  [ "$b" = "$ME" ] && mark=" (this session)" || mark=""
  out+="  $b$mark - $ahead commit(s), last push ${age}h ago
      first: $first
      touches: ${areas:-nothing yet}${ver:+; VERSION $ver}
"
done < <(git for-each-ref --sort=-committerdate --format='%(refname)' refs/remotes/origin)

echo "In flight (pushed by other sessions, not on main yet):"
if [ -n "$out" ]; then printf '%s' "$out"; else echo "  nothing${TOPIC:+ matching \"$TOPIC\"}."; fi
if [ "$MORE" -gt 0 ]; then echo "  and $MORE more: .claude/hooks/in-flight.sh <word> filters."; fi
if [ "$UNKNOWN" -gt 0 ]; then echo "  $UNKNOWN branch(es) could not be compared: too little history here."; fi
echo "Latest on main (VERSION $(git show origin/main:VERSION 2>/dev/null | head -1)):"
git log origin/main --first-parent --format='  %h %s' -4
echo "Before picking a chunk: skip anything above that covers it, then run .claude/hooks/claim.sh \"<backlog id> <topic>\" as your first action."
