# Rescue Base

A standalone incremental game inside WORLD, opened from Rescue Team on the map. Built. Every number is *(tune)*; `RescueSimTest` checks the pace.

## Rules it is allowed to break

The owner said on 25 December 2026 that this game may break WORLD's rules. It has its own currency, a base to manage, real-time play, grinding and optional resets. These stay: no daily visits, streaks, expiring rewards or notifications, no flashing, Reduce motion.

## What leaves the game

Keep recruitment. First clearing floor 10 also sends three Sweet Berries to the Bag. All dungeon supplies stay local.

## Recruits

- **Who (51):** the 27 starters of the nine generations, and Pikachu, Eevee, Meowth, Psyduck, Machop, Cubone, Skitty, Phanpy, Vulpix, Shinx, Riolu, Zorua, Litwick, Axew, Pancham, Espurr, Goomy, Rockruff, Yamper, Applin, Toxel, Pawmi, Charcadet and Tinkatink.
- **Boss:** every third boss (floor 30, 60 and so on) beaten **for the first time ever** gives one of them not recruited yet, until all are.
- **Luck:** 1% on each floor climbed **past the record**, any of the 51. A new team replaying floors brings nobody. Floors farmed while away give nothing.
- **Roll:** 200 Stones for any of the 51, repeats allowed, 1.5 times more each time. A new Rescue Team or a challenge does not lower it. Trading for Guild Stars starts it over, from 200 Stones plus 200 for each star held *(tune)*.
- **A recruit joins the PC** at once, shiny 1 in 512 with no growing chance and without raising it for later meetings, origin "Joined at the Rescue Base". Transferring one pays a quarter of the usual candy and Poké *(tune)*.
- **In the game:** a recruit can take any of the six helper places. It does not change the place's numbers.
- **Jobs are remembered:** each Pokémon keeps Gather or Battle when swapped, after a new team and after a challenge.

## The base game

- **Resources:** Apples (level helpers) and Stones (build the base).
- **Helpers:** six, met one after another with Apples. Meet all offers the affordable helpers in order and shows the count and total cost, stopping at the first unaffordable helper or the challenge limit. When no helpers are met and Apples per tap exceeds the combined cost of every helper allowed, the main Meet button offers everyone for that combined cost instead. Each is set to **Gather** or **Battle**.
- **Helper level:** the cost grows 15% a level. Output grows with the level and doubles every 25 levels.
- **Gather:** tapping the tree gives Apples. Gatherers give Apples every second.
- **Battle:** fighters and taps lower the foe's health. Health grows 55% a floor up to floor 31, then 27%. Every tenth floor is a boss with eight times the health. A beaten foe gives Stones. Occasionally an active-play normal encounter is a **Monster House**: a group of foes with twice the health, beaten on the same shared health bar for three times the Stones, bonus Apples and one Gummi. Away farming never triggers or climbs a Monster House.
- **Rescue mail:** one optional request at a time, taken or replaced for free and never expiring. It asks to reach a floor, defeat a boss, or defeat enemies. Progress already past the target counts as done. Claiming pays local Apples scaled to the floor and current Apple income, Stones scaled to the floor, and 2 to 4 or more Gummis, and clears the request.
- **Battle room:** one room on the squares of the place's own tiles, with an opening at the top and one at a side, both always clear. Everyone stands in the middle of a square: the foe on the middle column, fighters every second square, three in front and the rest behind.
- **Holding a finger down** taps at a steady rate.
- **Base:** Basic, then Construction (after boss 1), then Final (after boss 2). Each stage costs Stones and multiplies all output by 1.5.
- **Away:** half output for up to 8 hours. Gatherers bring Apples, fighters farm the current floor (the one before, at a boss) without climbing. A clock set back pays nothing and never pays twice.
- **New Rescue Team:** once floor 20 is beaten, start again. Apples, Stones, helpers, floors and the base reset. Rescue Points stay: (floors beaten ÷ 10) squared, rounded down, each making everything 10% faster. Each new team gets the next of the 16 base designs. Asked twice before it happens.
- **Later skills:** tier 2 needs 1 Guild Star and costs three times as much: Gummi Nose (+1% drops, 5), Fast Scouts (10% quicker, 5), Long Boost (boost +5 s, 6). Tier 3 needs 3 stars and costs ten times: Team Spirit (+5% all, no limit), Deep Pockets (+10% Stones, no limit), Boss Hunter (+25% on bosses, 10).
- **Skills:** bought with Rescue Points and kept through a prestige. Spending never lowers the 10% bonus, which counts all points earned. Level n costs n points: Green Thumb (gathering +50%, 5 levels), Long Nap (away 4 hours longer, 4), Night Watch (away rate +10 points, 5), Strong Team (battle +50%, 5), Heavy Tap (tap ×2, 3), Auto Tap (2 taps a second, 3). **Learn all** buys the cheapest next level first, ties going down the list, only while the tier is unlocked and the cap and free points allow; its button previews the levels bought and the total points spent. It never changes a chosen IQ skill.
- **Saved:** one `rescue` block in the World save, with a default, so no schema migration.

## Growth *(all numbers tune)*

- **Evolving:** a helper evolves at level 25 and 50. Where a species has more than one evolution (Eevee), including a regional or other form (Hisuian Typhlosion, Alolan Raichu, Lycanroc's three), the player picks one, can change it for free, and it stays unevolved until then, with 1.5 times the output each time.
- **Gummis** have a type. A boss drops 3, plus 1 more every 50 floors, and 5% of floors drop 1; three in four match the area's types (Fairy drops as Normal). One matching the helper's type gives 3 IQ, others 1. Gummis saved before types give 1. Gummis and IQ last through a new team.
- **IQ** has no cap: each point adds 0.3%. At 3, 6, 10, 20, 35, 50, 75 and 100 the helper has one of two skills, changed for free; the first is chosen until the player picks. 3: Hard Worker (+20%) or All-Rounder (+20% without advantage). 6: Dungeon Sense (advantage a third stronger) or Lone Wolf (+25%). 10: Leader (team +5%) or Gatherer (+50% gathering). 20: Brawler (+50% battling) or Gourmet (matching Gummi gives 5). 35: Lucky Find (+2% drops) or Boss Breaker (+50% on bosses). 50: Long Power (boost 15 s longer) or Quick Charge (recharge 30% shorter). 75: Mentor (team +3%) or Star Pupil (+50%). 100: Legend (+50%) or Captain (team +5%).
- **Changing team** is quick: tap a helper, then **Swap**. The list puts the hardest hitters first and shows this area and the next. **Best team** swaps in, one battler at a time, whoever adds the most damage against the current foe; gatherers stay, and so does a helper whose power-up is running. It uses the evolution branches already picked and counts no power-up a partner has not started.
- **Feeding** takes one tap: the best Gummi the helper can use (a matching one first, then a plain one, then one no other helper matches). The others sit folded. **Feed all Gummis** distributes every held Gummi deterministically across the current helpers in the same order: matching first, then plain, then typed Gummis no helper matches. It skips unusable Gummis and reports the Gummis consumed and the IQ gained. Feeding never changes chosen IQ skills.
- **Buying levels:** x1, x10, Next (up to the next multiple of 25) or Max, each showing its total; holding the key repeats it. **Level all**, the main key, spends on the cheapest helper until nothing is affordable. How many levels at a time, the next helper to meet, those at the other job and the Gummis are behind **More** (owner, 28 December 2026).
- **Floors have no end.** Bosses every 10th.

## Power-ups

A helper whose Pokémon has a Mega or Gigantamax form (not a regional one) can use it for 30 seconds: Mega is twice as strong and uses the form's types, Gigantamax three times. That helper place then recharges for 5 minutes after Mega, 10 after Gigantamax. Nothing needs to be owned. The boost does not count while away. *(all numbers tune)*

## Pacing

Simulated by `RescueSimTest` at four five-minute sessions a day: about floor 50 on day 2, 110 on day 14, 160 on day 28 and 180 on day 56, still climbing. One session a day reaches floor 50 in a week and about 120 in eight weeks.

## Areas and teams

- **Areas:** each 10 floors is one of nine themes named for Mystery Dungeon Rescue Team dungeons (Tiny Woods, Stormy Sea, Magma Cavern, Mt. Thunder, Great Canyon, Sinister Woods, Buried Relic, Sky Tower, Mt. Steel) covering all 18 types, in a random order that changes with each new team. All nine appear before any repeats. Each has its own foes, three bosses and floor tiles. Foes are evolved once from floor 51 and twice from floor 101.
- **Type advantage:** a battler with a type strong against the foe hits 1.5 times as hard (3 times on a boss); one whose best type is resisted hits 0.75 (0.5 on a boss).
- **Mixed team:** everything is 4% faster for each different first type beyond the first.
- **New face:** a Pokémon that was not in the team when the last run ended is 25% stronger.

## Explore

Scouts cost 500 Apples, 1.35 times more per area, and take 5 minutes plus 30 per area, at most 8 hours. Each opens one of the 57 Friend Areas, to look at, worth 3% speed for good. Every return also brings one recruit of the pool, repeats allowed, who joins the PC. Once all 57 are open, scouts can still go out at the last price and time, for the recruit only.

Recruited friends appear as residents in the matching unlocked Friend Area for their main type. Tapping a resident shows its name and a short message. A recruit still reaches the PC even when its matching area is locked.

## Challenges, stars, milestones

- **Challenges** (after the first new team): Hands Off (taps do nothing), Lone Ranger (one helper, six times as strong), Lean Season (gathering halved), Rookies (evolving adds no strength), Camp Out (no base bonus or building), Bare Paws (IQ does nothing). In Hands Off the first helper is free, since taps cannot earn it. A running challenge can be stopped, which restarts the run without it. Starting one restarts the run without points. Each has five levels, won at floor 30, 60, 90, 120 and 150, each 25% speed for good.
- **Guild Stars:** the first star costs 100 Rescue Points, each next one 100 more. Trading spends all points and skills and restarts the run. Each star triples speed, on top of the last. The roll price starts over, at 200 Stones plus 200 for each star held.
- **Milestones:** 13 goals (floors, areas, recruits, new teams), each 2% speed.
