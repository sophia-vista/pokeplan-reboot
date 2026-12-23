---
description: Audit the app, a module or a screen from screenshots, dark mode first, report ranked fixes and build only the ones the owner picks
argument-hint: "[whole app | module | screen] [what bothers you]"
---

UI audit of: `$ARGUMENTS`. If that is empty, ask which module or screen.

**Dark mode comes first (owner, 23 December 2026).** Draw and judge every state in dark before light. A problem that shows
in dark ranks one level higher than the same problem seen only in light.

1. **Render first.** Screenshot each screen in scope: empty, full, longest text and large font, in dark, then light. Audit
   from the pictures, not only the code.
2. **Judge** with the `refactoring-ui` skill and `docs/pokelife/FEATURES/DESIGN_SYSTEM.md`, and compare with the approved
   drawings in `docs/pokelife/DRAWINGS/`. For each screen also ask: is the main action clear in 5 seconds, and does a daily
   task take 2 taps or fewer?
3. **Check `docs/pokelife/IMPLEMENTATION_BACKLOG.md` and recent `git log`,** so nothing already fixed or planned is reported as new.
4. **Report before changing anything:** a numbered list, P0 to P2, each with its screenshot, the problem and the fix. Ask
   which to build.
5. **Build only the picked ones,** in one PR. Show before, approved design and as built, dark first, and wait for the
   owner's yes before merging.
