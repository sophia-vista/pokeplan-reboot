# Rescue Base

A standalone incremental game inside WORLD (REP-279). Decided, not built. Every number is *(tune)* until the pacing simulation passes.

## Rules it is allowed to break

The owner said on 25 December 2026 that this game may break WORLD's rules. It has its own currency, a base to manage, real-time play, grinding and optional resets. These stay: no daily visits, streaks, expiring rewards or notifications, no flashing, Reduce motion.

## Sealed economy

Nothing leaves the game: no Poké, items, candy, XP, Finds, Pokédex entries, trip time or ranks. Life events give it nothing.

## First playable version

- **Resources:** Apples (level helpers) and Stones (build the base).
- **Helpers:** six, met one after another with Apples. Each is set to **Gather** or **Battle**.
- **Helper level:** the cost grows 15% a level. Output grows with the level and doubles every 25 levels.
- **Gather:** tapping the tree gives Apples. Gatherers give Apples every second.
- **Battle:** fighters and taps lower the foe's health. Health grows 55% a floor. Every tenth floor is a boss with eight times the health. A beaten foe gives Stones. 30 floors, three bosses.
- **Holding a finger down** taps at a steady rate.
- **Base:** Basic, then Construction (after boss 1), then Final (after boss 2). Each stage costs Stones and multiplies all output by 1.5.
- **Away:** half output for up to 8 hours. Gatherers bring Apples, fighters farm the current floor without climbing. A clock set back pays nothing and never pays twice.
- **New Rescue Team:** once floor 20 is beaten, start again. Apples, Stones, helpers, floors and the base reset. Rescue Points stay: (floors beaten ÷ 10) squared, rounded down, each making everything 20% faster. Each new team gets the next of the 16 base designs. Asked twice before it happens.
- **Skills:** bought with Rescue Points and kept through a prestige. Spending never lowers the 20% bonus, which counts all points earned. Level n costs n points: Green Thumb (gathering +50%, 5 levels), Long Nap (away 4 hours longer, 4), Night Watch (away rate +10 points, 5), Strong Team (battle +50%, 5), Heavy Tap (tap ×2, 3), Auto Tap (2 taps a second, 3).
- **Saved:** one `rescue` block in the World save, with a default, so no schema migration.

## Later

Explore with Friend Areas, automation, more skills with Explore, challenge runs.
