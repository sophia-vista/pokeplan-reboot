# Region games (WORLD)

One deep side game per region (owner, 26 December 2026). Rescue Team's is `RESCUE_BASE.md`, Explorers' is Guild Expedition (`DEEP_DIVE.md`). The ten below are planned. A game gets its own file here when it is built, and that file then wins.

## What always holds

- Opened from its region on the WORLD map, never from the WORLD menu or Town.
- Kanto is kept and built up; its days move on only when played. It also earns a little while away (below), Unova's Join Avenue sells while away, and Alola's isles gather while away (owner, 27 December 2026). No energy timers, and nothing is lost by staying away.
- Every region game has the same compact header: a small back key, a small title with its line under it, money and stars at the right (owner, 27 December 2026).
- No human appears, with these exceptions. Paldea's teams carry their owner's name only ("Cynthia's team"). Humans never speak: they are the guests of Kanto's Safari Zone, the shoppers of Unova's Join Avenue (owner, 26 December 2026) and the challengers of Kalos's Battle Maison (owner, 27 December 2026). Guests and shoppers face the way they walk and turn their back whenever they stop (owner, 27 December 2026 for the shoppers). Challengers are only ever seen from behind.
- The player's own Pokémon play in Contests, Pokéathlon and Paldea, as borrowed copies in the Battle Maison, and as the residents of Poké Pelago. Elsewhere each game has its own cast, with the buddy as a guest.
- Contests and Pokéathlon keep their ribbons, medals and Meloetta. A recruit transfers for a quarter.
- A legend here is a second, long way to meet it, once; its first way (`../FEATURES/SPECIAL_AND_COLLECTION.md`) stays as it is.
- Real art only: the region's own 2D art first, then other regions' and Mystery Dungeon art.

## What makes each one deep
Every game gets the same three layers, so none feels like a demo:

1. **A session** (3 to 12 minutes) with real choices, saved at every step.
2. **A campaign** that opens new rules, not only bigger numbers.
3. **A long goal** for weeks: a collection, a hard mode with modifiers, and one legendary.

Shared by all: a cast to recruit, Gummis and IQ skills (already decided), one upgrade tree, records, and the PC limits already in the spec. No energy timers, nothing lost by staying away.

## The ten games

| Region | A session | The campaign opens | The long goal | Legend |
|---|---|---|---|---|
| **Sinnoh: Underground** | Pick or hammer a wall before it falls; after each wall, bank the haul or dig a harder one | Six biomes with their own rules (ice hides, lava rushes, crystal reflects), new tools, helpers with dig skills, a secret base you furnish with finds | Complete fossil skeletons and a museum; daily-free "deep seam" runs with modifiers | Regigigas |
| **Hoenn: Contests** (`CONTESTS.md`) | Appeal round, then five turns of combos, jams and a crowd meter against three rivals with habits you learn | Pokéblock blending, condition, more move effects, themed halls, rivals who return stronger | Every ribbon, a Grand Festival season, a hall of your winners | Meloetta (as now) |
| **Johto: Pokéathlon** | A festival: three of the events back to back with one team of three, swapping tired athletes | All five courses, then new events; Aprijuice training; live rivals with fixed strengths; weather and crowd rules | Medals for every species, course records, a champion's relay | Celebi |
| **Paldea: Ace Tournament** | One cup: three to five full battles, choosing every move | Cups by generation, by type, Leaders, Champions; single and double battles; rules such as Tera, Mega, Z-Moves and Dynamax by era | Beat every team at its hardest level, a rental draft mode, a streak ladder | Ogerpon |
| **Galar: Stadium League** | One career (see below) | New scenarios, more trainees and supporters, rarer skills | Build bloodlines of graduates and a club that wins the Champion Cup | Kubfu, raised into Urshifu |
| **Kalos: Battle Maison** (idle) | You are the leaders: pick teams, then challengers come on their own, also while the app is closed | Three more lines to open, their Super versions, five upgrades | A trophy wall of the best runs for each line and each team style | Diancie |
| **Hisui: Village Defence** | Ten waves on a map with fixed posts; pick one of three boosts between waves | Maps with new paths, strong and agile style, crafting, walls, Nobles with their own patterns | Survey tasks for each species, hard modifiers, an endless night | Enamorus |
| **Kanto: Safari Zone** | A park day: build and arrange, open the gates, watch and fix, close the books | Six zones to unlock, habitat needs, breeding, rides, staff, guest wishes, park events | A five-star park with every habitat perfect and rare Pokémon thriving | Mew |
| **Alola: Poké Pelago** | An island day: place Pokémon, then watch beans, berries, ore and visitors pass from isle to isle | Five islands to grow, chains between them, bonds and hobbies, expeditions, decorating | All islands complete, every resident's story, rare visitors | Manaphy |
| **Unova: Join Avenue** | A trading day: buy stock, set prices, then work the rush | Eight kinds of shop, suppliers, trends you can read ahead, rival streets, staff, a loyalty club | A rank 100 avenue, exclusive goods, a second street | Victini |

**How the similar ones stay different:** Kalos is about which team holds which line. Kanto is about space and animals' needs. Unova is about price and demand. Alola has no money at all, only Poké Beans for building. In Paldea you choose every move; in Galar you raise the fighter and watch.

### Kalos in detail

First slice, the idle Battle Maison (owner, 27 December 2026). Rules in `world-core` `Maison.kt`, numbers *(tune)*. It replaces the café, which is kept for later in `LUMIOSE_CITY.md`.

- **Framing** (owner): the player is the leaders that people challenge. There is one team for each line.

| Line | Team | On the field | Opens with | A win pays |
|---|---|---|---|---|
| Singles | 3 | 1 | Open from the start | 8 BP |
| Doubles | 4 | 2 | A run of 7 in Singles | 9 BP |
| Triples | 6 | 3 | A run of 7 in Doubles | 10 BP |
| Rotation | 4 | 1 of 3, the best placed | A run of 7 in Triples | 9 BP |

- **Teams** are borrowed copies of the player's own Pokémon. The real ones never change and stay free for everything else. Legendary and Mythical Pokémon stay out. Empty places are filled by rentals, so a new player can start at once. "Suggest" fills a team, leaning to the week's type.
- **Flat rules:** level 50, final evolution (the player chooses where a line branches), four best attacking moves set by the game, the same hidden values for everyone.
- **A species leads only one line at a time.** Saving a changed team, or switching the Super line, starts that line's run again. Best runs stay.
- **Challengers** arrive one every 10 minutes and pick an open line at random. Their teams are fully evolved Pokémon that get stronger with the run. Every fourth one is a regular who announces a type, and the whole team is of that type.
- **A loss** ends the run, still pays 3 BP and the line starts again. A run ends only by a lost battle, never by time.
- **Bonuses,** added up: all one type +30%, all one region (generation) +10%, all never evolve +20% (each needs a full team of the player's own), the week's type up to +20% by how many match, +50% on a regular when at least half the team has a move that is super effective against their type. A run of 7, 14, 21 and 28 adds 1 BP each to a win.
- **Super line:** a run of 20 in a line opens it. Stronger challengers, half as much BP again.
- **While the app is closed** challengers keep coming for at most 8 hours, worked out from the time that passed. A clock set back earns nothing and holds the Maison for at most 8 hours, the same hours are never paid twice, and nothing is lost. What was earned away waits on a "While you were out" card.
- **While it is open:** a cheer brings a challenger at once (5 kept, one back every 20 minutes). Every win adds to a Mega charge; at 10 it powers the next battle of the chosen line, as the lead's Mega form, or 30% stronger where it has none.
- **Build,** bought with BP:

| Upgrade | Each level | Prices |
|---|---|---|
| Training room | Leaders hit 3% harder | 400, 1,200, 3,000, 7,000, 14,000 |
| Recovery corner | Leaders have 3% more HP | 400, 1,200, 3,000, 7,000, 14,000 |
| Spectator seats | Wins pay 6% more | 600, 1,600, 3,500, 8,000, 15,000 |
| Long corridor | Challengers come 1 minute sooner | 1,000, 3,000, 8,000, 16,000 |
| Entry rule | Challengers toughen more slowly on a run | 1,000, 4,000, 10,000 |

- **Trophy wall:** a Super run of 15 in each line (4) and a run of 20 with each team style (3). All seven bring Diancie, once, to the PC. Its first way (a Carbink Jewel from MINT) stays.
- **Kept apart:** BP buys only Maison things. No eggs, Poké or XP. Only Diancie and the special challenger's prizes leave the game.
- **Art:** the Battle Maison's own lobby and battle hall from X and Y, seen from above (owner, 27 December 2026): teams stand in front of the lobby stairs, the special challenger is fought on the hall's stage, without its chandelier. Emerald's Battle Frontier people, Mystery Dungeon sprites for the leaders.
- **Not built:** "one colour" style (the app has no colour data).
- **Measured** (bot, 3 Maisons of 100 days per style, two visits a day): rentals alone earn about 1,400 BP a day, a strongest team 1,700, all one type 2,100, all one region 1,900, all never evolve 1,900, a different style on each line 1,900. Upgrades are complete around day 64 to 80 with own Pokémon, about day 90 with rentals. Only a player who uses a different style on different lines fills the wall: Diancie on days 26 to 63.
- **Special challenger** (owner, 27 December 2026), the active part. One battle that the player calls turn by turn, with the Singles team and the BP upgrades. Rules in `MaisonChallenge.kt`, numbers *(tune)*.
  - Each turn the challenger shows a tell: ready to strike, a big hit coming, or guard raised. Answer with **Attack**, **Guard** (cuts a hit, and hits back against a big one) or **Switch**. Mega Evolve, or a power-up, once a battle.
  - Six challengers take turns, each with three Pokémon and a habit; the tricky habit sometimes gives a false tell. The next one comes after a win.
  - **Passes:** one every 8 hours, up to 3, never expiring. Only a win uses one. Practice any time for no prize.
  - **Prize,** shown before the battle: a Nature Mint, Bottle Cap, Ability Capsule or the gentleman's Mega Stone. One the Bag cannot hold becomes a Bottle Cap. The first win over the hiker, the lass and the gentleman also brings Onix, Togepi and Gible, once each; they transfer for a quarter.
  - **Measured** (bot, 100 battles each): reading the tells wins 98 to 100 in 100 (70 against the gentleman); only attacking wins 63 against the youngster and 0 to 27 against the rest.
- **Next slices:** regular challengers with their own faces, rule weeks, more styles.

### Sinnoh in detail

First slice, the session (26 December 2026). Rules in `world-core` `Underground.kt`, numbers *(tune)*.

- **Wall:** 11 by 13 squares of dirt over two to four buried finds and some solid rock, as in Platinum. The pick clears a small patch and wears the wall by 4; the hammer clears a wide one and wears it by 8. Solid rock wastes the wide swing.
- **Nothing is lost** (owner, 26 December 2026): every find dug up is kept at once. A fallen wall only ends the run.
- **Tunnels:** after a cleared wall, choose one of two, each named for what it mostly holds. A rocky one holds one more find. Walls get weaker the deeper you go; the first is easy.
- **Helpers:** Cranidos, Shieldon, Bronzor, Bidoof and Gible, two per run, each once per wall. Bidoof joins after wall 4 and Gible after wall 7.
- **Spheres** buy four upgrades: props, light pick, soft hammer, radar.
- **Finds** stay in the game's own collection, except fossils (owner, 27 December 2026): every fossil dug up also goes to the Bag, with no limit, and the Research Lab revives it for 500 Poké (`WORLD.md`, "Fossils"). Fossils found before this was decided reach the Bag once, one of each.
- **What a wall holds:** 10 spheres, 18 stones, 15 fossils, 16 Plates and the treasures, among them Max Revive, Nuggets and relics.
- **Caves** (owner, 27 December 2026): each tunnel also names a cave, open from the wall number given.

| Cave | From wall | Rule |
|---|---|---|
| Earth | 1 | None |
| Crystal | 3 | A hit that does not clang also strikes the mirrored square one layer (none on the middle column); it wears 1 more |
| Fossil bed | 4 | One more fossil and two more rocks |
| Ice | 5 | Radar and Bronzor see nothing; Gible may dig a hidden find; spheres worth 1.5x |
| Lava | 6 | Every tool hit wears 2 more; spheres worth 2x |
| Ruins | 8 | One more Plate or Odd Keystone |

- **Museum** (owner, 27 December 2026): a skeleton for each of the 15 revivable fossil Pokémon. It stands once each of its fossils has been dug 3 times, and pays 50 spheres once.
- **Deep seam:** opens after wall 10 is cleared, with no daily limit. Its walls are as hard as wall 10 from the start. Thin walls (+50% spheres), no helpers (+50%) and heavy rock (+25%) may be switched on.
- **Regigigas:** once all 16 Plates have been dug, clearing the third wall of a deep seam wakes it. It joins the PC, once.
- **Tools:** the pick and hammer, then a drill (250 spheres: one square to the floor, breaking its rock, wear 12) and a dowser (150 spheres: shows finds in a 3 by 3 area without digging, wear 6, nothing in an ice cave).
- **Secret base:** 12 spots on a stone floor for things dug up. Looks only.
- **Art** (owner, 27 December 2026): Diamond, Pearl and Platinum art. Platinum's furniture exists only as 3D models, so the base has no furniture.

### Kanto in detail

First slice, the park day (26 December 2026). Rules in `world-core` `Safari.kt`, numbers *(tune)*.

- **Framing** (owner): the Pokémon are residents who work here, and being the attraction is their job. They are invited, never bought or caught. They have a home, likes, a mood and breaks. No words that treat them as animals on display: no pens, feeding or escapes in what the player reads.
- **Park:** a map in FireRed's own tiles with eight fixed plots. A plot holds one home with one resident, a food stall, a photo spot, a lookout, or nothing. Pokémon are drawn at the map's own pixel size.
- **Humans are the guests.** They face the way they walk, turn their back whenever they stop (also in a queue), and never speak. A wish of theirs is only a small picture. Pokémon hold every job.
- **The buddy visits** as a guest, while planning and while the gates are open. It shows a small reaction where it stops, and smiles when tapped. Looks only.
- **Walking in:** a home is entered by the opening in its front fence. A newly invited resident walks in from the park entrance, a moved one walks over from its old home, and nothing crosses a fence.
- **Life on the map:** water and flowers move with the game's own frames, tall grass covers the feet of whoever stands in it, and a resident in the pond stands in the water. Reduce motion holds all of it still.
- **Residents:** 20 species of Kanto's Safari Zone, each with a home (tall grass, woods, meadow, pond, rocks), one friend and one kind of place it avoids. Neighbours are the plots beside, above and below.
- **Mood,** 0 to 4: starts at 2, +1 with the friend next door, -1 beside the avoided place, +1 for a nicer home. 3 or more is happy.
- **Money:** a new park has 120, Nidoran♂ and Doduo. Invitations cost 40 to 1,200. A home kind improves twice (150 at one star, 450 at two). A stall costs 60 and a second 480, the photo spot 250, the lookout 700. What was invited or built stays for good and moves freely.
- **Guests:** 4 + the residents' draw (2 to 7 each, × (2 + mood) ÷ 6, +10% per home level) ÷ 4 + 2 for the photo spot, the lookout and each shiny resident; at most 20.
- **Gates open** for 60 seconds. 5 + half the filled plots + the stars things come up: a meal break or a long queue (Chansey), litter (Machop), or a resident on a long break whom Growlithe politely walks home. Each waits 12 seconds and keeps its worker busy for 5. Unhappy residents take the long breaks first.
- **A missed one only lowers that day's rating.** The resident comes back alone and the takings stay the same.
- **Helpers grow** with the jobs they do, at 40 and 150 *(tune)*. Machop becomes Machoke, then Machamp; Growlithe becomes Arcanine and Chansey becomes Blissey at 40. A job takes 5 seconds, then 4, then 3.2.
- **Residents grow up:** after 5 days happy *(tune)*, counted in all, the player may let a resident evolve one stage from its home. It draws 1 more. Friend, avoided place and egg stay. Tangela, Pinsir, Tauros, Scyther and Kangaskhan do not grow.
- **Park events,** each about 1 day in 12, fixed by park and day and said before opening. Rain: pond residents +1 mood, 2 fewer guests. Festival: 4 more guests and 2 more things come up. Picnic day: more meal breaks, stall takings half as much again.
- **Rare visitors,** each about 1 day in 20: Mew at the tree line, Ditto disguised as a resident, Snorlax on the path. A tap shows them off. No reward, no catch, no penalty.
- **Friends' buddies:** about 1 day in 3, a Pokémon from one LINK person's Friend Safari visits, only while Friend Safari is on. A tap says whose it is, the one place a name shows here. Never written to the World save.
- **While the day runs** it can be paused or played at double speed; nothing can be sent while paused. While planning, each home carries a mood mark and every choice for a plot says the mood it would have there.
- **Books:** a ticket is 6 + 2 per star; a stall adds 2 per guest; a wish granted pays 20 + 10 per star. Meals and pay cost each resident's draw, upkeep 2 + 2 per level for a home and 4 for another place. Costs never exceed the day's takings, so nobody goes broke.
- **Rating,** 1 to 3: mood counts 40%, help 40%, filled plots 20%; 55 points give two, 80 three. Ratings add up and are never lost: 6, 24 and 60 give the park its three stars. Stars open more residents and places.
- **Shiny residents** (owner): a new resident is shiny at the 60-minute egg odds (about 1 in 114), plus 0.5 percentage points for each resident invited since the last shiny one. A shiny one brings 2 more guests, who prefer its home, and raises tickets and stall takings by 10%, at most 30% together. It wears its shiny colours and a star. The roll is fixed per park, so reloading changes nothing.
- **Eggs** (owner): a resident happy for 3 park days in a row can leave an egg on the map. The player takes it home and it hatches at once, as every egg does, into the first stage of its line. At most one a calendar week: none is laid while one waits or until 7 days after the start of the week of the last one. A waiting egg never goes away. Shiny odds are those of a 60-minute egg.
- **Three-star prize** (owner, 27 December 2026): a day rated 3 puts one item in the Bag, at most once a calendar date. 70 in 100 an evolution stone (Moon, Sun, Fire, Water, Thunder, Leaf), 25 a vitamin, 5 a Nature Mint *(tune)*. The item is fixed by park and day, so reloading changes nothing.
- **Kept apart:** park money buys only park things. No Poké and no PC Pokémon in the park, and the three-star prize is its only Bag item.
- **Days move only by playing** (ratings, moods, eggs, growing up). An open day pauses when the app is left. A day pays once.
- **While away** (owner, 27 December 2026), once a day has been played. Nothing is lost by staying away.
  - **The park keeps selling:** takings build up over 24 hours to 30% of the last day's takings, 35% with a food stall, and wait to be collected.
  - **Courier trips:** Pidgey (Pidgeotto after 5 trips, Pidgeot after 15) goes out for 1, 4 or 8 hours and brings 5, 15 or 25% of the last day's takings and a postcard. Dratini's line joins at three stars for 4 or 8 hours (20 or 35%).
  - **Visitors leave gifts:** one every 6 hours, up to 3 waiting on the path, each a keepsake and 3%.
  - **All idle money together** is at most half of the last day's takings until another day is played. What does not fit waits; postcards and keepsakes still come.
  - **Album:** postcards and keepsakes found, with who brought each. A collection only.
  - A clock set back pays nothing.
- **Lunch orders:** with a food stall, a home can order lunch during a day. A fourth helper, Pidgey, flies it over from the stall. It waits, can be missed and counts for the rating like any other job. A courier on a trip takes no orders.
- **Measured** (bot, 6 parks of 100 days): a careful player has everything between day 62 and 73, earns about 60 a day at first and 200 to 280 at the end, and reaches the stars on days 2, 8 and 20 (measured before idle play; taking every idle coin once a day, everything is had between day 41 and 51). A careless one invites 16 to 20 residents, reaches three stars around day 32 to 42 and never ends a day with nothing. Both get at most 15 eggs in 100 days.
- **Next slices:** more zones and rides; then the perfect park and Mew.

### Unova in detail

The idle avenue (owner, 27 December 2026): always open, with Rush Hour to play by hand. Only Join Avenue works this way. Rules in `world-core` `Avenue.kt` and `AvenueIdle.kt`, numbers *(tune)*.

- **Avenue:** Black 2's own Join Avenue seen from above, six lots, three a side. It starts with a Market and a Café.
- **Shops** (owner: the real Join Avenue kinds): Market, Café, Flower shop, Antique shop. Three levels with their own front. A shop sells 2 goods at level 1, 3 at level 2 and 4 at level 3 (owner, 27 December 2026), each with its own icon, cost, three prices, small shelf (3, 3 and 4 by level) and a stockroom behind it of 3 of each, enlarged to 9 (₽1,500) and 15 (₽12,000).

| Shop | Goods in the order they open | Cost |
|---|---|---|
| Market | Potion, Poké Ball, Super Potion, Revive | 20, 12, 30, 45 |
| Café | Fresh Water, Lemonade, Soda Pop, Moomoo Milk | 10, 15, 22, 30 |
| Flower shop | Pink, Yellow, Red, Purple Nectar | 10, 15, 18, 22 |
| Antique shop | Relic Copper, Vase, Band, Crown | 40, 60, 90, 120 |

- **Money** is shown as ₽ (owner).
- **Away:** keepers sell while the screen is closed, a quarter of a rush's crowd each hour, from the shelf and then the stockroom, until the stock is gone. Nothing spoils or is lost. Coming back shows the sales, the keepers' share, rank points and what ran out. A first full stock is mostly sold in about 10 hours.
- **Stocking:** always by hand: a unit at a time, one shop, or all of them. One price a shop, Cheap, Fair or Dear, also holds while away.
- **Trends** follow the calendar date, with a hint of tomorrow's that is right 3 times in 4. A trend favours a good, which is then wanted three times as often: heat (Café, Lemonade), rain (Market, Potion), flower festival (Pink Nectar), collectors (Relic Vase), payday (each shop's dearest good), bargain day (each shop's cheapest).
- **Demand:** a shopper wants one good of one shop. Cheap always sells; 75 in 100 buy at Fair and 40 in 100 at Dear. A shop's own trend and payday add 20; a bargain day makes it 100, 45 and 10. Each Cheap shop brings 3 shoppers more to the avenue, who go to it (owner: not only taken from the other shops). Dear draws a fifth less.
- **Neighbours** (beside, above, below): each different kind next door draws 20% more, at most twice; the same kind 25% less.
- **Keepers:** Audino (sells faster, +10 to every price), Pansage (3 more of each in the stockroom), Petilil (draws shoppers) and Minccino (buys cheaper, 10%) come free. Each shop needs one. Lillipup (4,000), Purrloin (10,000), Munna (20,000), Emolga (50,000), Cinccino (70,000) and Musharna (90,000) are hired later as the rank rises, the last three with several knacks. A keeper can be moved at any time.
- **Shiny keepers** draw more shoppers. The roll is at the 60-minute egg odds, fixed per avenue, with 0.5 points added for each hire since the last shiny one.
- **Crowd:** 8, plus 4 a shop, 2 a rank above 1, a level above 1, a shop of the trend's kind (3), and a drawing or shiny keeper (2), at most 60; Cheap shops' 3 come on top.
- **Rush Hour:** 60 seconds, any time, with no timer or energy. The shelves are topped from the stockroom as it opens; restocks in it are bought with money. Shoppers walk up the avenue with a picture of the good they want. A tap on a shop shows a tile for each good; a tap on a tile fills that shelf (the goods arrive 6 seconds later). A new price counts for whoever is still walking up, and changes who comes after the next 6 seconds. An empty shelf or a too dear price sends them on. The shop's sign on the map shows its lowest shelf, an empty one before one that is on its way.
- **Books:** rank points (double for the first Rush Hour of a date), sales, stock bought and the keepers' share.
- **Rank** 1 to 10 from points: 3 for a cheap sale, 2 fair, 1 dear. Each rank brings 2 more shoppers. The keepers' share is a tenth of each sale. Level 2 opens at rank 2 (₽5,000), level 3 at rank 5 (₽25,000). Lots cost 800, 3,000, 10,000 (rank 3) and 25,000 (rank 4).
- **Never stuck:** building, opening and hiring must leave 200. After the books, money and stock together are topped up to 200.
- **Kept apart:** avenue money buys only avenue things. No eggs, Poké or PC Pokémon, and a full regular's card is the only way a Bag item leaves.
- **The clock:** a clock set back pays nothing until it catches up. A rush pauses when the app is left and pays once.
- **Measured** (bot, 8 avenues of 100 days, pricing by the trend, 1 to 3 visits a day): rank 10 around day 80 to 97 with away sales alone and day 60 to 69 with one Rush Hour a day, which adds 23 to 40% to the money. Everything is bought between day 65 and 92.
- **Regulars** (next slice, the loyalty club): at most 3 shoppers, seen from behind and told apart by look, wait with a picture of a good and never leave. A filled wish is a stamp; full cards give keepsakes and exclusive goods. A full card also puts one item in the Bag (owner, 27 December 2026).
- **Next slices:** after the regulars, the other four shop kinds, suppliers, rival streets and staff; then the rank 100 avenue and Victini.

### Alola in detail

First slice, the five isles (owner, 27 December 2026). Rules in `world-core` `Pelago.kt`, numbers *(tune)*.

- **Residents** are the player's own Pokémon, on one isle each. Living there changes nothing about where else they can be used. 4 places an isle, 8 once grown.
- **Isles gather on their own,** also while the app is closed, for at most 8 hours until collected. A clock set back pays nothing twice.

| Isle | On its own |
|---|---|
| Abeens (Beans) | 3 Poké Beans an hour, and 1 more for each resident |
| Aplenny (Berries) | A Berry from each resident every 4 hours |
| Aphun (Cave) | With anyone there, one find every 8 hours: Pearl, Stardust, Big Pearl or Nugget |
| Evelup (Training) | 5 experience an hour for each resident |
| Avue (Spring) | A little friendship for each resident every 4 hours |

- **By hand:** each isle has 3 turns, all back after 8 hours. Pick beans (6), shake the tree (a Berry), dig (a find 1 time in 3), cheer (10 experience each), splash (friendship).
- **Poké Beans** only build on the isles. Growing an isle costs 200 and doubles its places.
- **Art:** the five isles from Sun and Moon, the Poké Bean, and Mystery Dungeon sprites.
- **Next slices:** more stages, expeditions, trophies, rare visitors and Manaphy.

### Galar in detail
[Uma Musume's career](https://www.goonhammer.com/getting-started-how-to-understand-career-mode-in-umamusume-pretty-derby), turned into Pokémon battles:

- **Set-up:** one trainee, two mentors (your past graduates) and six supporter Pokémon.
- **A season, about 36 turns:** train one of five skills (Attack, Defence, Speed, Special, Focus), rest, go out to lift the mood, or enter a cup. Training costs stamina and can fail. Supporters gather at a training spot; a close bond gives a big boost.
- **Events** with choices, and hints that teach moves, abilities and tactics.
- **Goals:** the eight Gym challenges, then the Champion Cup. The type of the next Gym is shown early, so you can prepare.
- **Battles** play out on their own from the build and tactics you chose, with one call per battle: Dynamax now or hold.
- **After:** the graduate gets a rank, passes traits on as a mentor, and joins your club for three-against-three club cups.
- No gacha: supporters come from play.

### Paldea in detail
- **Engine:** [Pokémon Showdown's simulator](https://github.com/smogon/pokemon-showdown/blob/master/sim/SIMULATOR.md), run offline inside the app by a small JavaScript engine ([quickjs-kt](https://github.com/dokar3/quickjs-kt), Apache 2.0).
- **First release:** champions and Gym Leaders of all nine generations, using their real teams, levelled to the cup. Generations 1 to 4 come from the game data; later ones are entered by hand and checked.
- **Opponent skill** in three levels, from simple to one that predicts switches.
- **Your team:** Pokémon from your PC, scaled to the cup's level so a new collection can compete, with abilities, natures and moves kept. Rentals fill gaps.
- **Picture:** the face-off view from Rescue Base with Mystery Dungeon sprites, in a room that matches the owner's type.
- **Fallback:** if the engine fails the test below, I stop and ask before writing our own.

## Build order

Doors on the map, engine test, Sinnoh, Kanto (moved up by the owner, 26 December 2026), Guild Expedition's next slice, Johto (`POKEATHLON.md`, owner, 26 December 2026), Hoenn, Paldea, Galar, Kalos (moved up by the owner, 27 December 2026), Hisui, Alola, Unova. Each ships in slices: the session, the campaign, the long goal.

**Engine test pass marks:** a turn in under half a second, start in under three, under 15 MB added, no network, licences confirmed. If it fails, ask the owner before writing another engine. **Passed on a computer, 26 December 2026:** `@pkmn/sim` 0.11.3 (MIT) bundled to 6.3 MB, 1.0 MB compressed; in QuickJS it loads in 1 second and a turn takes about 6 ms in generations 1, 4, 8 and 9, with 24 MB of memory. The phone is still to be measured.
