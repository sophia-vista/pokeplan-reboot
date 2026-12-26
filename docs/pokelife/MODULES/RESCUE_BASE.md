# Rescue Base

A standalone incremental game inside WORLD (REP-279). Decided, not built. Every number is *(tune)* until the pacing simulation passes.

## Rules it is allowed to break

The owner said on 25 December 2026 that this game may break WORLD's rules. It has its own currency, a base to manage, real-time play, grinding and optional resets. These stay: no daily visits, streaks, expiring rewards or notifications, no flashing, Reduce motion.

## What leaves the game

Only recruited Pokémon (the owner's choice, 26 December 2026). No Poké, items, candy, XP, Finds, trip time or ranks. Life events give the game nothing.

## Recruits

- **Who (38):** the 27 starters of the nine generations, and Pikachu, Eevee, Meowth, Psyduck, Machop, Cubone, Skitty, Phanpy, Vulpix, Shinx and Riolu.
- **Boss:** each boss beaten **for the first time ever** gives one of them not recruited yet, until all are.
- **Luck:** 2% on each floor climbed **past the record**, any of the 38. A new team replaying floors brings nobody. Floors farmed while away give nothing.
- **Roll:** 200 Stones for any of the 38, repeats allowed, 1.5 times more each time. A new Rescue Team or a challenge does not lower it. Trading for Guild Stars starts it over, from 200 Stones plus 100 for each star held *(tune)*.
- **A recruit joins the PC** at once, shiny 1 in 512 with no growing chance and without raising it for later meetings, origin "Joined at the Rescue Base". Transferring one pays a quarter of the usual candy and Poké *(tune)*.
- **In the game:** a recruit can take any of the six helper places. It does not change the place's numbers.

## First playable version

- **Resources:** Apples (level helpers) and Stones (build the base).
- **Helpers:** six, met one after another with Apples. Each is set to **Gather** or **Battle**.
- **Helper level:** the cost grows 15% a level. Output grows with the level and doubles every 25 levels.
- **Gather:** tapping the tree gives Apples. Gatherers give Apples every second.
- **Battle:** fighters and taps lower the foe's health. Health grows 55% a floor. Every tenth floor is a boss with eight times the health. A beaten foe gives Stones.
- **Holding a finger down** taps at a steady rate.
- **Base:** Basic, then Construction (after boss 1), then Final (after boss 2). Each stage costs Stones and multiplies all output by 1.5.
- **Away:** half output for up to 8 hours. Gatherers bring Apples, fighters farm the current floor (the one before, at a boss) without climbing. A clock set back pays nothing and never pays twice.
- **New Rescue Team:** once floor 20 is beaten, start again. Apples, Stones, helpers, floors and the base reset. Rescue Points stay: (floors beaten ÷ 10) squared, rounded down, each making everything 20% faster. Each new team gets the next of the 16 base designs. Asked twice before it happens.
- **Skills:** bought with Rescue Points and kept through a prestige. Spending never lowers the 20% bonus, which counts all points earned. Level n costs n points: Green Thumb (gathering +50%, 5 levels), Long Nap (away 4 hours longer, 4), Night Watch (away rate +10 points, 5), Strong Team (battle +50%, 5), Heavy Tap (tap ×2, 3), Auto Tap (2 taps a second, 3).
- **Saved:** one `rescue` block in the World save, with a default, so no schema migration.

## Growth *(all numbers tune)*

- **Evolving:** a helper evolves at level 25 and 50. Where a species has more than one evolution (Eevee), the player picks one, can change it for free, and it stays unevolved until then, with 1.5 times the output each time.
- **Gummis:** 3 from each boss, and 1 on 5% of floors. Giving one adds 1 IQ to that place. IQ 3 Hard Worker (+20%), IQ 6 Dungeon Sense (favoured type hits double), IQ 10 Leader (+5% for everyone). Gummis and IQ last through a new team.
- **Favoured types**, a band of 10 floors each, in turn: Grass and Normal, Water and Ice, Fire and Rock, Electric and Psychic, Fighting and Ground. A battler of one hits 1.5 times as hard.
- **Buying levels:** x1, x10, Next (up to the next multiple of 25) or Max, each showing its total; holding the key repeats it. **Level all** spends on the cheapest helper until nothing is affordable.
- **Floors have no end.** Bosses every 10th.

## Explore

Scouts cost 500 Apples, 1.35 times more per area, and take 5 minutes plus 1 per area, at most 60. Each opens one of the 57 Friend Areas, to look at, worth 3% speed for good.

## Challenges, stars, milestones

- **Challenges** (after the first new team): Hands Off (taps do nothing), Lone Ranger (one helper, six times as strong), Lean Season (gathering halved). In Hands Off the first helper is free, since taps cannot earn it. A running challenge can be stopped, which restarts the run without it. Starting one restarts the run without points. Beating floor 30 in it gives 25% speed for good.
- **Guild Stars:** 100 Rescue Points trade for 1 star, spending all points and skills and restarting the run. Each star is 50% speed. The roll price starts over, half as dear again for each star held, the same as the speed a star gives.
- **Milestones:** 13 goals (floors, areas, recruits, new teams), each 2% speed.
