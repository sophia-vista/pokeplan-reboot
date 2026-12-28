# Guild Expedition (WORLD)

Explorers' own small game (owner's choice, 26 December 2026): turn-based Mystery Dungeon runs as a roguelike. Rescue Team's is `RESCUE_BASE.md`.

All four parts are built: map and starter, the run, rooms and growth, the base. What is left is under "Decided, not built".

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
- **A turn:** tap a square to step towards it, in any of eight directions; everyone else then moves once. Walking into a foe attacks it, and the **Attack** button hits the weakest foe beside you. A corner cannot be cut. A turn can also be waited out. No timer.
- **Doors:** at the stairs choose 1 of 2 next floors (plain, Kecleon shop, Monster House), leave with the treasure, or stay on this floor. A boss floor has one door.
- **Foes:** each place has its own, more of them on each floor. Their level is the floor number, a boss one higher with twice the health. About 1 in 4 starts asleep and wakes when you stand beside it or hit it.
- **How foes think (owner, 27 December 2026: follow the games' engine, from pret/pmd-red):** one that sees you comes straight at you, trying 45 then 90 degrees to each side when blocked. One that loses you walks to where it last saw you. Otherwise it picks a way out of its room at random, follows the hallway and turns at random where hallways meet. In reach it picks at random between its move and a regular attack; the games weight that choice by tables not read, so here it is even.
- **Health:** the leader gets 1 back every 2 turns. An ally who faints is back on the next floor. If the leader faints the run is over. Real Pokémon are never harmed.
- **Belly:** 100, falling 1 every 2 turns. An Apple fills it. At 0 you lose 1 health a turn.
- **Saved** after every turn, so a run can be left and resumed.

## Rooms and growth

- **Special floors:** a monster house and Kecleon's shop are built ("Kecleon Shops and Monster Houses"); two more doors may come up, a treasure room (six heaps, three traps) and a choice.
- **Upgrades in a run:** pick 1 of 3 on a level, after a Monster House is beaten and after a boss. They end with the run. *(tune)*

| Upgrade | Does | Most |
|---|---|---|
| Vigor | 10 more health | 5 |
| Power | 2 more damage | 5 |
| Focus | moves of your own type hit a quarter harder | 2 |
| Deep PP | 2 more uses for each move | 2 |
| Reach | Line moves go 1 square further | 2 |
| Leech | 4 health back when a foe is beaten | 3 |
| Thorns | a foe that hits you takes 3 | 3 |
| Snack | the belly falls slower | 2 |
| Mend | health comes back twice as fast | 1 |
| Pack | 1 more bag space | 2 |
- **Evolution chamber:** after the bosses of floors 5 and 10. It changes species, types and moves; with several branches you choose. A Pokémon that cannot evolve gets 20 more health and an upgrade. In the run only.
- **Allies:** a beaten foe asks to join 1 time in 8 *(tune)*, and a lost Pokémon can be taken along. At most 2. A fainted ally is back on the next floor.
- **Choices** *(tune)*: a spring (full health, or full belly), a lost Pokémon (take it, or 8 treasure a floor), a sealed chest (20 treasure a floor for a quarter of your health), a humming stone (an upgrade for 30 belly).

## Items, traps and leaving

- **Treasure** lies on each floor, more the deeper. It is the permanent currency.
- **Poké:** found on each floor, spent in shops, and gone when the run ends.
- **Bag:** 4 things. An **Apple** gives 20 health. A **Geo Pebble** hits the nearest foe within 4 squares for 12. Using one takes a turn.
- **Traps:** 3 a floor, unseen until stepped on. Poison takes 8 health (never the last), Warp moves the leader, Slumber gives foes 3 free turns, Trip drops the last thing picked up.
- **Leaving** or winning keeps all the treasure; fainting keeps half.

## Moves, growth and base

- **Moves:** the leader and each ally have up to four damaging moves from their own learnset, different types first, refilled each floor. Uses: 6 up to 50 power, 5 up to 70, else 3.
- **Floors:** 56 by 32 squares, the games' size, with every wall piece of the games' tilesets. Each place uses its real dungeon's settings (rooms, links, hallways, dead ends, shape), its five floors spread from that dungeon's first to its last. Water is still left out.
- **Fights run on the grid engine** (below). A move aims itself; with nothing in range it is not spent.
- **Damage:** the games' formula (pret/pmd-red): attack plus move power, less a share of defense, plus a level term, then the type, 1.5 for a move of your own type, and a swing of an eighth either way. Move power is the main games' power divided by 3, a regular attack 8. A foe's hit is then taken at 0.14 plus 0.01 a floor. *(tune)*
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
- **Line** moves travel up to four squares and stop at the first Pokémon or wall. A **lunge** closes one square and hits. **Room** moves reach every foe in sight.
- Foes start awake or asleep. A sleeper wakes when a foe stands next to it or hits it. An awake one attacks when a move reaches, else walks to where it last saw a target, else follows its hallway or leaves its room by an exit.

**Move effects.** An attacking move plays the effect Explorers of Sky plays for it, read from the game's own move table, and the attacker plays Attack, Shoot or Charge as the game says, or a hop. A move with no readable effect, or newer than the game, shows the plain hit. Rescue Base and the Battle Maison's special challenger use them. Contests have a set of their own, one effect for each type.

## Seeing and the map

- **Rooms:** entering a room shows all of it and its doorways. In a hallway you see 2 squares around you. Foes in sight move on screen; items and stairs stay on the map once seen.
- **Map:** drawn over the floor as in the games, with room and hallway shapes, the stairs, items, allies and foes each in their own colour. A tap on it makes it bigger or hides it.
- **Top bar (owner, 27 December 2026):** "Guild Expedition", the level, the belly, the floor and the Poké. Tapping it lists the run's upgrades.
- **Messages:** in the games' dialogue box over the floor, away from the leader, letting taps through. Doors and upgrade picks are drawn over the floor too.

## Kecleon Shops and Monster Houses (owner, 26 December 2026)

A floor has one only when you choose its door. Never floor 1 or a boss floor.

- **Shop:** the games' carpet, a Kecleon keeper and three things for sale: Apple 50, Geo Pebble 30, sometimes a Gummi 150 *(tune)*. A thing picked up goes on a tab. Stepping off the carpet pays it from the run's Poké. **Put it back** returns what you still hold.
- **Theft:** with too little Poké, the first step off only warns. The next one is theft: the keeper and two more Kecleon attack, more arrive until the stairs, and they move twice as fast. What still lies on the carpet is then free. A Gummi not yet paid for is not kept by fainting.
- **Monster House:** a room that fills with foes as you walk in, with extra items and traps. Its foes are of the dungeon's own kinds: 3 to 5 of them *(tune)*, with two thirds of the usual health, at least 3 squares away and asleep until you come close (owner, 27 December 2026: it was too deadly).

## What leaves the game

The first win over the boss of Beach Cave, Drenched Bluff or Apple Woods recruits its partner to the PC (origin "Joined in Guild Expedition") and gives 3 Sweet Berries, once. It is paid as the boss falls, even if you faint later. A recruit transfers for a quarter. Crystal Cave and endless floors pay treasure only. Nothing else leaves.

## Decided, not built

- Move effects and attack poses in Guild Expedition's own fights (REP-326).
