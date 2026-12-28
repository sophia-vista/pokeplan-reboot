# Guild Expedition (WORLD)

Explorers' own small game: Mystery Dungeon runs as an **idle roguelike** (owner, 28 December 2026). The Pokémon walks, picks things up and fights by itself, turn by turn. The player makes the choices; there is no tapping to move, no Attack and no Wait. Rescue Team's is `RESCUE_BASE.md`.

All four parts are built: map and starter, the run, rooms and growth, the base. A run is about 850 to 1,600 turns and 40 choices. Screens as drawn: `../DRAWINGS/guild-walk-and-path.png`, `guild-upgrade-and-boss.png`, `guild-along-the-way.png`.

## Start

- **Starter:** a run offers 3 Pokémon drawn from your unlocked pool; you pick 1 and go in alone. The offer is saved, so leaving does not draw it again. A new offer is drawn when a run starts.
- **Pool:** the first partners of all nine regions that can be drawn walking. Unlocks add other young Pokémon: Pikachu, Eevee, Meowth, Psyduck, Machop, Growlithe, Vulpix, Phanpy, Skitty, Shinx, Riolu and Rockruff.

## The run

- **One expedition (owner, 27 December 2026):** camp has one button, in the guild room with Wigglytuff. The run is cut into sections of 5 floors, and each section is one place, drawn at random. No place repeats until all four have come up, never twice in a row, and a run never starts where the last one did.

| Place | Boss | First win recruits |
|---|---|---|
| Beach Cave | Kingler | Azurill |
| Drenched Bluff | Omastar | Bidoof |
| Apple Woods | Shiftry | Sunflora |
| Crystal Cave | Steelix | none |

- **Winning:** the boss of floor 15 is the win. The run then goes on with no end, still in random sections, harder each floor. Leaving after floor 15 counts as a win.
- **Strength** follows the floor number only, so any place can come first.
- **A turn:** the leader does one thing, then everyone else does. A corner cannot be cut. The walk stops at every choice and never decides one.
- **What it does by itself:** fights what it sees, takes what lies in sight (food and pebbles only with room in the bag), looks for the stairs, then takes them. It walks round traps it has seen, a shop's goods and a sleeping guard. It eats an Apple when the belly is at 20. After 260 turns on a floor it only looks for the stairs *(tune)*.
- **Speed:** 1x or 2x, remembered.
- **Path:** the floors up to the next boss are shown as a map, one, two, three and two wide, then the boss. From the stairs one or two ways lead on. A new place starts with a quiet floor. The player can also leave with the treasure.

| Floor | What it holds |
|---|---|
| Quiet floor | A third of the health back on arrival, 2 fewer foes |
| Kecleon Shop | Three things for sale |
| Monster House | A crowd, then an upgrade |
| Treasure room | Six heaps, three traps |
| Something stirs | A choice |

- **How to fight,** changed at any time: **Close in** hits 15% harder and is hurt 10% more; **Keep away** is hurt 25% less and hits 10% softer, shoots along a line, lets foes come and backs into a hallway from a crowd; **Save moves** keeps moves for strong foes, a crowd and low health *(tune)*. A tap on a move uses it first whenever it reaches.
- **Foes:** each place has its own, more of them on each floor. Their level is the floor number, and past floor 15 three more for each floor beyond it *(tune)*. A boss is one higher with twice the health. About 1 in 4 starts asleep and wakes when you stand beside it or hit it.
- **How foes think (owner, 27 December 2026: follow the games' engine, from pret/pmd-red):** one that sees you comes straight at you, trying 45 then 90 degrees to each side when blocked. One that loses you walks to where it last saw you. Otherwise it picks a way out of its room at random, follows the hallway and turns at random where hallways meet. In reach it picks at random between its move and a regular attack; the games weight that choice by tables not read, so here it is even.
- **Health:** the leader gets 1 back every 2 turns. An ally who faints is back on the next floor. If the leader faints the run is over. Real Pokémon are never harmed.
- **Belly:** 100, falling 1 every 2 turns. An Apple fills it. At 0 you lose 1 health a turn.
- **Low health:** below 30% with a foe awake in sight the run stops once a floor: eat an Apple, run for the stairs (no more fights or loot there), or fight on. On a boss floor a Pebble takes the place of running. Eating lets it ask again.
- **Saved** at every choice and every 25 turns.
- **App closed:** the walk goes on to the next choice at most and waits there. It stops before low health, so a run is never lost while away. A clock set back moves nothing.

## Rooms and growth

- **A guarded chest:** on half of the quiet, treasure and choice floors from floor 3, an evolved foe with half as much health again sleeps beside a chest that holds an upgrade. Fight it, go around it, or throw a Pebble first. *(tune)*
- **Boss plan:** on the floor before a boss the game shows its types, how far it hits and which of your moves work, then asks how to fight and one thing to do first: Rest (full health), Train (an upgrade) or Search (an Apple and a Pebble).
- **Upgrades in a run:** pick 1 of 3 on a level, from a guarded chest, after a Monster House is beaten and after a boss. They end with the run. At most **8 kinds** are carried, so each run becomes its own build; after that only those get better. An upgrade is offered only when the leader can use it, and the card names what you hold that it goes with. *(tune)*

| Upgrade | Does | Most |
|---|---|---|
| Vigor | 10 more health | 5 |
| Power | 2 more damage | 5 |
| Focus | moves of your own type hit a quarter harder | 2 |
| Deep PP | 2 more uses for each move | 2 |
| Reach | front moves go 1 square further | 2 |
| Leech | 4 health back when a foe is beaten | 3 |
| Thorns | a foe that hits you takes 3 | 3 |
| Snack | the belly falls slower | 2 |
| Mend | health comes back twice as fast | 1 |
| Pack | 1 more bag space | 2 |
| Kindle | your ailments last 2 turns longer | 3 |
| Spread | ailments jump to foes 1 square away | 2 |
| Press On | foes with an ailment take a quarter more | 3 |
| Pierce | line moves go through foes | 1 |
| First Strike | a foe at full health takes 35% more | 2 |
| Last Stand | 35% more damage at a third of your health or less | 2 |
| Swim | cross water, where foes cannot follow (Water and Flying types) | 1 |
| Splash | a quarter more damage beside water (Water and Flying types) | 2 |
| Leader | allies hit 35% harder | 3 |
| Welcome | foes ask to join twice as often | 1 |
| Cover | an ally beside you takes 1 hit in 4 for you | 2 |
- **Evolution chamber:** after the bosses of floors 5 and 10. It changes species, types and moves; with several branches you choose. A Pokémon that cannot evolve gets 20 more health and an upgrade. In the run only.
- **Allies:** a beaten foe asks to join 1 time in 8 *(tune)*, and a lost Pokémon can be taken along. At most 2. A fainted ally is back on the next floor.
- **Choices** *(tune)*: a spring (full health, or full belly), a lost Pokémon (take it, or 8 treasure a floor), a sealed chest (20 treasure a floor for a quarter of your health), a humming stone (an upgrade for 30 belly).

## Items, traps and leaving

- **Treasure** lies on each floor, more the deeper. It is the permanent currency.
- **Poké:** found on each floor, spent in shops, and gone when the run ends.
- **Bag:** 4 things. An **Apple** gives 20 health. A **Geo Pebble** hits the nearest foe within 4 squares for 12. Using one takes a turn, and either can be used at any time.
- **Traps:** 3 a floor, unseen until stepped on. Poison takes 8 health (never the last), Warp moves the leader, Slumber gives foes 3 free turns, Trip drops the last thing picked up.
- **Leaving** or winning keeps all the treasure; fainting keeps half.

## Moves, growth and base

- **Moves:** the leader and each ally have up to four damaging moves from their own learnset, different types first, refilled each floor. Uses: 6 up to 50 power, 5 up to 70, else 3.
- **Floors:** 56 by 32 squares, the games' size, with every wall piece of the games' tilesets. Each place uses its real dungeon's settings (rooms, links, hallways, dead ends, shape), its five floors spread from that dungeon's first to its last. Lakes and ragged rooms are on. Water stops a step but not a move, and no room is favoured for its size.
- **Fights run on the grid engine** (below). A move aims itself; with nothing in range it is not spent.
- **Damage:** the games' formula (pret/pmd-red): attack plus move power, less a share of defense, plus a level term, then the type, 1.5 for a move of your own type, and a swing of an eighth either way. Move power is the main games' power divided by 3, a regular attack 8. A foe's hit is then taken at 0.12 plus 0.018 a floor. *(tune)*
- **Types:** the games' type chart. Super effective x1.4, not very x0.7, no effect x0.5, each of a foe's two types counting.
- **Status:** some moves burn or poison (3 turns) or paralyse a foe (acts every other turn, 4 turns). A foe loses a twelfth of its health a turn, the leader 2. The leader can be burnt or poisoned, never paralysed, and it never takes the last health.
- **Levels and experience:** a beaten foe gives 4 plus twice its level, a boss five times that. Each level raises health, attack and defense by the Pokémon's own base stats and gives an upgrade. These curves are ours: the games' tables were not read. *(tune)*
- **Gummis:** about 2 floors in 5 hold one. Each is 1 IQ, kept even after fainting.
- **IQ skills**, 3 on at once: Trap Seer (IQ 3), Type Master (6, super effective hits x1.6), Survivor (10), PP Saver (15).
- **Base:** saved treasure buys upgrades (health, bag space, an Apple to start) and new starters, 200 treasure each *(tune)*. A new starter is one of the three offered on the next expedition, then joins the pool.

## The grid engine

`world-core/.../world/grid/GridBattle.kt`. Any fight on a floor of squares may use it. Move types, ranges, uses and ailments come from `DiveMoves`.

- Eight directions. No step and no close attack cuts a wall corner.
- **Sight:** the whole room a Pokémon stands in, two squares in a hallway.
- **Reach is each move's own,** as in Explorers of Sky: **Front** one square (some round a corner), **2 ahead**, **Line** ten squares, stopping at the first Pokémon or wall, **Around** every square beside, **Room** every foe in sight. Six later moves use the reach later Mystery Dungeon games give them. A move in none of them: a special one reaches one square round corners, a physical one one square. No move is aimed at a foe out of sight.
- Foes start awake or asleep. A sleeper wakes when a foe stands next to it or hits it. An awake one attacks when a move reaches, else walks to where it last saw a target, else follows its hallway or leaves its room by an exit.

**Move effects.** An attacking move plays the effect Explorers of Sky plays for it, read from the game's own move table, and the attacker plays Attack, Shoot or Charge as the game says, or a hop. A move with no readable effect, or newer than the game, shows the plain hit. In a run the leader's move plays first, then everyone moves, then the others' moves play; a turn never lasts more than about two seconds. Damage shows over the one hit. Reduce motion skips all of it. Rescue Base and the Battle Maison's special challenger use them. Contests have a set of their own, one effect for each type.

## Seeing and the map

- **Rooms:** entering a room shows all of it and its doorways. In a hallway you see 2 squares around you. Foes in sight move on screen; items and stairs stay on the map once seen. Ground not seen yet is drawn darker, with nothing on it (owner, 28 December 2026: no blank gaps).
- **Map:** drawn over the floor as in the games, with room and hallway shapes, the stairs, items, allies and foes each in their own colour. A tap on the floor makes it bigger or hides it.
- **Top bar (owner, 27 December 2026):** "Guild Expedition", the level, the belly, the floor and the Poké. Tapping it lists the run's upgrades.
- **Messages:** in the games' dialogue box over the floor, away from the leader, letting taps through. A choice takes the lower part of the screen and the floor stays in view; the path takes the floor's place. With large text the floor gives way to the choice.

## Kecleon Shops and Monster Houses (owner, 26 December 2026)

A floor has one only when you choose its door. Never floor 1 or a boss floor.

- **Shop:** the games' carpet, a Kecleon keeper and three things for sale: Apple 50, Geo Pebble 30, sometimes a Gummi 150 *(tune)*. The walk stops at the shop and lists what the purse can pay, until you move on.
- **Theft** is a choice there, **Take it all and run**: the keeper and two more Kecleon attack, more arrive until the stairs, and they move twice as fast. What lies on the carpet is then free, and the walk gathers it.
- **Monster House:** a room that fills with foes as you walk in, with extra items and traps. Its foes are of the dungeon's own kinds: 3 to 5 of them *(tune)*, with two thirds of the usual health, at least 3 squares away and asleep until you come close (owner, 27 December 2026: it was too deadly).

## What leaves the game

The first win over the boss of Beach Cave, Drenched Bluff or Apple Woods recruits its partner to the PC (origin "Joined in Guild Expedition") and gives 3 Sweet Berries, once. It is paid as the boss falls, even if you faint later. A recruit transfers for a quarter. Crystal Cave and endless floors pay treasure only. Nothing else leaves.

## Measured

An automatic player on real floors, 200 runs each *(28 December 2026)*: with a new camp it wins 29% with poor choices, 48% with any and 60% with good ones; with a grown camp 79% with any. Before this change any choices won 50% and 73%. Most losses are at floor 5's boss. Runs that go on after floor 15 mostly end between floors 20 and 30.

## Not built

- Foes that swim or fly do not cross water yet (REP-366).
