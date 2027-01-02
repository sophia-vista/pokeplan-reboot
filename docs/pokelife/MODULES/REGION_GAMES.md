# Region games (WORLD)

One deep side game per region (owner, 26 December 2026). Rescue Team's is `RESCUE_BASE.md`, Explorers' is Guild Expedition (`DEEP_DIVE.md`), Hoenn's is `CONTESTS.md` and Johto's is `POKEATHLON.md`; those files win over this one. The other eight are described here. All twelve can be played. "State of each game" says how far each one is.

## What always holds

- Opened from its region on the WORLD map, never from the WORLD menu or Town. It opens with its region (`WORLD.md`, "Opening regions"), and its progress is kept when WORLD is restarted.
- Kanto is kept and built up; its days move on only when played. It also earns a little while away (below), Unova's Join Avenue sells while away, and Alola's isles gather while away (owner, 27 December 2026). No energy timers, and nothing is lost by staying away.
- Every region game and every other WORLD page uses the app's one header (`../FEATURES/DESIGN_SYSTEM.md`, "Moving around"), with one fact under the title and money and stars at the right (owner, 2 January 2027).
- **No menu key in a region game or the Game Corner** (owner, 28 December 2026). The Map, Town, Journal, Teams and the other WORLD pages keep theirs.
- **One main key a screen** (owner, 28 December 2026): the filled one. What is used less waits behind **More**.
- Moves, team pickers and battle panels are the same parts in every game (`../FEATURES/DESIGN_SYSTEM.md`, "Shared parts"). Pickers show no levels (owner, 28 December 2026).
- No human appears, with these exceptions. Paldea's teams carry their owner's name only ("Cynthia's team"). Humans never speak: they are the shoppers of Unova's Join Avenue (owner, 26 December 2026) and the challengers of Kalos's Battle Maison (owner, 27 December 2026). Shoppers face the way they walk and turn their back whenever they stop (owner, 27 December 2026 for the shoppers). Challengers are only ever seen from behind.
- The player's own Pokémon play in Contests, Pokéathlon and Paldea, and as borrowed copies in the Battle Maison. Elsewhere each game has its own cast, with the buddy as a guest.
- Contests and Pokéathlon keep their ribbons, medals and Meloetta. A recruit transfers for a quarter.
- A legend here is a second, long way to meet it, once; its first way (`../FEATURES/POKEMON_ECOSYSTEM.md`, "Special Pokémon") stays as it is.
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
| **Hoenn: Contests** (`CONTESTS.md`) | Appeal round, then five turns of combos, jams and a crowd meter against three of Emerald's own rivals | Pokéblock blending, condition, every move's own effect and combos, themed halls | Every ribbon, a Grand Festival season, a hall of your winners | Meloetta (as now) |
| **Johto: Pokéathlon** | A festival: three of the events back to back with one team of three, swapping tired athletes | All five courses, then new events; Aprijuice training; live rivals with fixed strengths; weather and crowd rules | Medals for every species, course records, a champion's relay | Celebi |
| **Paldea: Ace Tournament** | Mark any owned Pokémon in its menu for the Battle Box. Filter the team picker to that saved list without moving Pokémon or changing picks. One tournament: a draw of 8, three full battles to win, choosing every move | Cups by generation, by type, Leaders, Champions; single and double battles; rules such as Mega, Z-Moves and Dynamax by era | Beat every team at its hardest level, a rental draft mode, a streak ladder | Ogerpon |
| **Galar: Stadium League** | One career (see below) | New scenarios, more trainees and supporters, rarer skills | Build bloodlines of graduates and a club that wins the Champion Cup | Kubfu, raised into Urshifu |
| **Kalos: Battle Maison** (idle) | You are the leaders: pick teams, then challengers come on their own, also while the app is closed | Three more lines to open, their Super versions, five upgrades | A trophy wall of the best runs for each line and each team style | Diancie |
| **Hisui: Village Defence** | Ten waves on a map with fixed posts; pick one of three boosts between waves | Maps with new paths, strong and agile style, crafting, walls, Nobles with their own patterns | Survey tasks for each species, hard modifiers, an endless night | Enamorus |
| **Kanto: Safari Zone** | A park day: build and arrange, open the gates, watch and fix, close the books | Six zones to unlock, habitat needs, breeding, rides, staff, guest wishes, park events | A five-star park with every habitat perfect and rare Pokémon thriving | Mew |
| **Alola: Poké Pelago** | An island day: place Pokémon, then watch beans, berries, ore and visitors pass from isle to isle | Five islands to grow, chains between them, bonds and hobbies, expeditions, decorating | All islands complete, every resident's story, rare visitors | Manaphy |
| **Unova: Join Avenue** | A trading day: buy stock, set prices, then work the rush | Eight kinds of shop, suppliers, trends you can read ahead, rival streets, staff, a loyalty club | A rank 100 avenue, exclusive goods, a second street | Victini |

**How the similar ones stay different:** Kalos is about which team holds which line. Kanto is about space and animals' needs. Unova is about price and demand. Alola has no money at all, only Poké Beans for building. In Paldea you choose every move; in Galar you raise the fighter and watch.

### Kalos in detail

First slice, the idle Battle Maison (owner, 27 December 2026). Rules in `world-core` `Maison.kt`, numbers *(tune)*. It replaces the café, which is kept under "Ideas".

- **Framing** (owner): the player is the leaders that people challenge. There is one team for each line.

| Line | Team | On the field | Opens with | A win pays |
|---|---|---|---|---|
| Singles | 3 | 1 | Open from the start | 8 BP |
| Doubles | 4 | 2 | A run of 7 in Singles | 9 BP |
| Triples | 6 | 3 | A run of 7 in Doubles | 10 BP |
| Rotation | 4 | 1 of 3, the best placed | A run of 7 in Triples | 9 BP |

- **The floor** (owner, 28 December 2026): each room shows its run out of its goal ("12 of 20"), a locked one what opens it. Tapping the picked room opens its team. **More** holds Team, Build, Trophies, Mega and the Super line. The picker fills a whole team in one visit and dims whoever leads another line.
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
- **Kept apart:** Maison BP buys only Maison things. Preserve upgrades, balance and away report. Each new defence win, including away, also pays shared BP at settlement. A prize duel win pays shared BP too. Keep Diancie and the challengers' prizes.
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
- **Finds** stay in the game's own collection. Newly dug fossils, fossil halves and usable evolution finds also enter the Bag once each; old dig finds get no new evolution backfill. Preserve the original fossil backfill and Research Lab.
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

**Framing** (owner, 2 January 2027): the Pokémon are residents and this is where they live. They speak for themselves, in the app's dialogue box with their portrait and an expression that matches their mood. No human appears or is mentioned. Those who walk the paths are visiting Pokémon, and Pokémon neighbours do every job. The rules below still say "guest" for a visitor and "offered" for one who may move out.

Target, continuous park (owner, 30 December 2026). This replaces the park-day rules below as the implementation moves over; numbers are starting values *(tune)*.

- **Habitats and families:** each home holds one evolutionary line, with individual Pokémon at different stages. Its three levels hold 3, 5 and 8 Pokémon. The player chooses when each eligible Pokémon evolves. A complete line attracts more guests.
- **Shinies and regional visitors** (owner, 2 January 2027): a top-level home has 2 more places, 10 in all, that ordinary babies never fill. Each birth is shiny 1 time in 100 *(tune)*, fixed per park. A home with 8 ordinary Pokémon keeps trying for a shiny in active play only. A top-level home can invite its line's regional form for 20,000 park money *(tune)*: Alolan Sandshrew, Vulpix, Exeggutor and Marowak, Galarian Ponyta and Slowpoke, and three Paldean Tauros. One place is kept free for the first. Each adds the usual 10% as a family member, evolves within its region and has its own Field Guide entry, but does not complete the Kanto line. Guests never catch shinies or visitors.
- **Care** (owner, 2 January 2027): the helpers keep every home fine, and the player's own care makes it great. Helpers still hold the four old care levels (0 to 3) at 2 or more from the start, so nothing is lost while away. They are not shown.
- **Four needs,** each fine or great, kept for the resident wherever its home moves:
  - **Meals:** each resident has one favourite of five flavours, fixed by park and found by trying. A meal costs 10 and lasts 10 minutes *(tune)*. Only the favourite is great.
  - **Home:** great with at least one thing its kind of home suits. A home has 1 place for things, and 1 more a home level. Each liked thing also adds 5% to the home's pull *(tune)*. Things are bought once for the whole park (150 to 5,000) and may stand in any number of homes.
  - **Friends:** great with the friend next door, or with a complete line of at least 3 in the family. A big family is never crowded.
  - **Play:** a toy is great for 15 minutes, then it gets boring until another takes its place. The tyre is free, the others cost 200 to 2,500 *(tune)*.
  - Meals and toys wear off in active play only, so a home looks the same on return.
- **Picnic** *(tune)*: a home with 6 happiness or more can hold one while the gates are open. Visitors come twice as fast for 2 minutes, then no home can hold another for 10. Active play only.
- **Requests** *(tune)*: after every 2 active minutes without one, a helper says a neighbour needs something: a fence (Machop), company at lunch (Chansey) or a lost toy (Growlithe). Sending the helper trains it by 5 jobs. Helping takes three taps on that home, trains it the same and pays 5 tickets. Left alone for 2 minutes, the neighbours sort it out themselves and nothing is lost.
- **Breeding:** well-kept homes produce first-stage offspring over time, including while away. Full homes stop breeding. Take-home eggs remain separate. Happiness 6 makes babies and eggs take 80% of the time, 8 takes 60% *(tune)*.
- **Care and breeding starting values** *(tune)*: each need starts at 3 and drops one step per 10 minutes; staff restore a need to 3 when it falls below 2. A nonempty habitat with room and all four at 2 or more makes one first-stage offspring per 5 minutes in those conditions. Breeding pauses while conditions are poorer or the habitat is full.
- **Helpers** *(tune)*: Chansey cooks and cares, Machop tidies and Growlithe plays. A meal from the player gives Chansey one job, a new toy for a bored home gives Growlithe one, and requests train all three. Each evolution stage adds 2% to park income.
- **Individual evolution starting values** *(tune)*: each resident becomes eligible for one evolution after 30 minutes with all four care needs at 2 or more, counting both active and away time. The player chooses whether to evolve it and, where there are choices, which direct evolution. Progress pauses when care is poorer and resets for that resident after evolving.
- **Take-home eggs** (owner, 2 January 2027; numbers *(tune)*): each 10 active minutes with all four care needs at 2 or more, a home can leave an egg. Homes take turns, one egg waits at a time and the park gives at most 6 a calendar day. An egg hatches into the first stage of its line, shiny 1 in 512 with no growing chance, and transfers for a quarter, like a Rescue Base recruit. Away time does not count toward eggs or Bag rewards.
- **Moving out** (owner, 2 January 2027): this is the Safari Pass below under its new name, with the same numbers. A visiting family may leave a thank-you gift, and half the time a spare the player has let go moves in with them for good. The player chooses who may go.
- **Safari:** the player opens or closes the gates and may sell an optional Safari Pass. Every guest pays standard entry and uses habitats and attractions. Pass buyers pay an add-on and may catch one offered surplus Pokémon. Only Pokémon explicitly offered as eligible surplus can be caught; founders and shinies are protected. Standard guests still visit when the pass is off or no Pokémon are offered.
- **Admission starting values** *(tune)*: standard entry is the existing ticket price. Safari Pass costs 4 plus 1 per offered Pokémon (up to 5) plus 2 per star (up to 3). Pass demand is 15% plus 10% per offered Pokémon (up to 5), 5% per star (up to 5), and 5% per photo spot or lookout, capped at 85%; it is 0 when nothing is offered. Each guest has a 50% chance to catch one offered Pokémon. A ticket is paid on arrival.
- **Loop** (owner, 2 January 2027): happy homes grow families, families bring guests, guests bring money and reputation, and those improve and expand the park. Staff do the routine care. The player grants wishes, reacts to events, and chooses homes, evolutions and offers.
- **Guests a minute** *(tune)*: 2 plus the square root of the homes' pull. A home's pull is its resident's draw, times (4 + happiness) / 12, plus 10% a home level, 5% for each liked thing, 10% for each family member after the first and 25% for a complete line (first stage to a last stage; a line with one stage is complete). The photo spot, the lookout and each shiny resident (up to 3) add 10% more guests each.
- **Prices** *(tune)*: residents from star 1 to 5 cost 2 to 6 times their first price. A home kind improves for 1,000 and then 8,000. Rides cost 4,000 a resident. Measured (bot, 4 parks of 42 days): 10 careful minutes a day reach the stars on days 1, 3, 6, 10 and 14, everything bought on day 15 and Mew on day 15 or 16. Three careless minutes a day reach three stars around day 10 and five around day 21 to 24.
- **Happiness,** 0 to 8, must be visible: the resident's own words, a bar and the four needs at the top of an open home, a mark on the map for every home below 6, and the count of happy homes on the main panel. It starts at 4, with 1 more for each great need, 2 less beside the avoided place and 1 more for a pond in the rain. 6 or more is happy. It changes visitors, babies, eggs, rides, wishes and the Mew goal.
- **Spending:** each guest also spends 2 at each food stall and 1 on each available ride. Helper stages add 2% each, carrying hundredths of a coin across visits and saves. There are no running costs, so a new home or baby never lowers income.
- **Park clock** *(tune)*: the old day number moves on every 3 minutes of active play, never while away. It brings events, rare visitors and friends' visits. Events change guests only during active play: rain 10% fewer and happier ponds, festival 50% more, market day half as much again from stalls.
- **Wishes:** one guest wish waits until the player grants it. It pays 20 plus 10 a star (up to 3) and 1 reputation. The next one comes when the park clock moves on.
- **Invitations:** 30 Kanto lines, one starting species per line. At 0 to 5 stars unlock 6, 6, 5, 5, 4 and 4 lines respectively. Add Sandshrew and Oddish at 1, Poliwag and Bellsprout at 2, move Pinsir and Tauros to 3, add Vulpix, Ponyta, Horsea and Onix at 4 and Seel, Eevee, Lapras and Aerodactyl at 5. Keep separately owned Nidorino and Nidorina families from older saves. Show owned, affordable, unaffordable and star-locked invitations separately. A perfect park needs any 20 distinct happy resident types, five stars and all five habitat upgrades at maximum.
- **Offers:** guests must leave at least one of each species present in each habitat, including each evolution stage. Founders, shinies and regional visitors always stay. Check this on old saves, after evolution and before a catch. Evolution is still the player's choice and clears that Pokémon's offer. Preview and confirm extras for one habitat or the whole park. Group offers by species and show offered and protected counts. Optional automatic offers apply only to newborn duplicates, even while away. Protect all withdraws every offer and turns automation off.
- **Settlement and sightings:** keep the latest paid timestamp even when the clock moves backwards. The guide covers each resident's whole evolution line and Mew. Only the first sighting counts as a discovery.
- **Reputation** *(tune)*: every 15th guest adds one point while an occupied home is well cared for, and every wish adds one. Target: five stars after about two weeks of 10-minute daily visits.
- **Park prizes** *(tune)*: the 20th guest served in active play on a calendar date brings the existing stone, vitamin or Nature Mint and three Sweet Berries, if at least four plots are occupied and every family is well cared for. At most once a date. The perfect five-star park still brings Mew once. Prize and Mew messages name what came and stay until dismissed.
- **Progress and field guide:** there is no numbered park day, 60-second session or end-of-day report. Guest income, reputation, care, breeding, evolution, staff experience and park improvements progress during play. Species seen in the park are recorded in the Field Guide. Ticket and purchase income is paid as guests visit, with a check-in report after time away.
- **Screens** (owner, 2 January 2027; drawings `safari-zone` and `safari-residents`): the map fills the page, under the guest wish and above income, happy homes and the next star. No park day is shown anywhere, the region map included. A tapped home opens over the map: its resident speaks first, then happiness, the four needs, the picnic, family, evolution, next egg, rides and the home upgrade. Meals, things and toys open as tiles, and what a resident owns stands in its home on the map. A request shows in a dialogue box under the map with its two answers. More holds income, moving out, helpers, couriers, album, Field Guide and the Mew goal. Each guest counted walks in through the gate once, and Machop and Growlithe do their rounds. The map shows one Pokémon of each stage in a home, plus every shiny and regional visitor; the home page counts the rest. Visitors' gifts are taken on the map. The report shows once on return.
- **Away:** the park runs for up to 24 hours. Guests come 144 times more slowly than in active play, so a full day away is worth about 10 open minutes *(tune)*. Families breed and grow at full speed, and closed gates stop guests but not growth. Offered surplus may be caught, but nothing is lost or deteriorates. Old uncollected idle takings are paid once at conversion and cannot pay again.
- **Existing parks:** preserve residents, habitats, money, upgrades, eggs, staff, courier trips, postcards, keepsakes and uncollected value. Convert each resident to a one-Pokémon family, settle an unfinished park day once, and migrate old admission or idle state safely.

Existing first slice, the park day (26 December 2026). Rules in `world-core` `Safari.kt`, numbers *(tune)*. These describe the current implementation until the continuous park replaces it.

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
- Park money stays local. A three-star prize also adds 3 Sweet Berries to the Bag.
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
- **Zones:** six zones of 4 plots. Center and East are the first 8 plots, open from the start; North opens at two stars, West at three, Lake at four and Peak at five *(tune)*. They show as three maps (Park, North, Peak) in the park's own art, with a row of keys once North is open. Neighbours never cross a map. A home or place can be moved between maps; each resident still works in one place.
- **A busier park:** each zone from North on with a resident in it lets 4 more guests in *(tune)*. A day brings at most 12 things to see to (14 in a festival), on whichever map they happen, and the helpers serve the whole park. Filled plots count for the rating up to 8.
- **Five stars:** ratings of 120 and 200 give the fourth and fifth star *(tune)*. They open zones only: the ticket and the wish stop rising at three stars.
- **Rides:** from two stars Doduo, Rhyhorn, Tauros and Kangaskhan can offer rides for 400 once each *(tune)*. A ride brings 1 per guest on a day the resident is happy, and a guest rides on its back while the gates are open.
- **Perfect park:** five stars, all 20 residents working and happy, and all five home kinds at their nicest. The planning panel counts what is missing from three stars on.
- **Mew:** the day that closes with a perfect park brings Mew to the PC, once.

### Hisui in detail

First slice, Village Defence (owner's plan, 27 December 2026). Rules in `world-core` `Village.kt`, numbers *(tune)*.

- **Map:** Jubilife Village from Legends: Arceus. Wild Pokémon walk one road from the shore to the south gate, past 8 fixed posts.
- **Cast,** the game's own Pokémon, each standing once. Any post, any time; training to level 2 costs the price again and to level 3 twice the price, each level hits 60% harder.

| Defender | Supplies | Hits | Every | Reaches | Knack |
|---|---|---|---|---|---|
| Starly | 50 | 4 | 0.45 s | 85 | Fast |
| Rowlet | 60 | 9 | 1 s | 115 | Long reach |
| Oshawott | 60 | 15 | 1.2 s | 75 | Hardest hit |
| Shinx | 70 | 4 | 1 s | 90 | Halves speed for 1.5 s |
| Cyndaquil | 80 | 7 | 1.4 s | 85 | Hits everything near its target |
| Your buddy, a guest | 0 (training 60, 120) | 9 | 1 s | 90 | Looks only its own |

- **Supplies:** a new defence has 120. Every Pokémon turned back gives some, and a cleared wave 20. Between waves a defender can be sent back for all it cost.
- **Ten waves** of Bidoof, Zubat, Geodude and Ponyta, tougher each wave. The tenth is the Noble Kleavor alone, which cannot be slowed. A wave starts only when the player says.
- **Gate:** 20. A Pokémon that gets there costs 1 (Geodude 2) and the Noble all of it.
- **Boosts:** after waves 1 to 9, one of three, and they add up: hit 15% harder, strike 12% faster, reach 10% further, 60 supplies, or mend 4 of the gate.
- **Stars** for a held village: 3 with 18 of the gate left, 2 with 10, else 1. The best is kept.
- **Saved** at every step and in the middle of a wave. A wave pauses when the app is left, and only moves while watched.
- Supplies stay local. Every fifth wave cleared for the first time sends 3 Sour Berries to the Bag.
- **Not built:** more maps, strong and agile style, crafting, walls, Noble patterns, survey tasks, hard modifiers, the endless night and Enamorus.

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
- Avenue money stays local. Each regular's second full card also earns a choice of trade item.
- **The clock:** a clock set back pays nothing until it catches up. A rush pauses when the app is left and pays once.
- **Measured** (bot, 8 avenues of 100 days, pricing by the trend, 1 to 3 visits a day): rank 10 around day 80 to 97 with away sales alone and day 60 to 69 with one Rush Hour a day, which adds 23 to 40% to the money. Everything is bought between day 65 and 92.
- **Regulars** (next slice, the loyalty club): at most 3 shoppers, seen from behind and told apart by look, wait with a picture of a good and never leave. A filled wish is a stamp; full cards give keepsakes and exclusive goods. A full card also puts one item in the Bag (owner, 27 December 2026).
  - Three regulars from the start: a lady, a hiker and a lass, standing in the middle of the avenue outside a Rush Hour.
  - Each waits for one good a shop sells, drawn from the avenue's seed *(tune)*. The wish stays until it is filled. After a stamp the next wish comes on a later date.
  - Filling is by hand, from the shelf first and then the stockroom. The regular pays the Fair price and the keeper takes the usual share. No rank points.
  - A card is full at 5 stamps *(tune)*. It gives that regular's keepsake (lady: Heart Scale, hiker: Star Piece, lass: Bloom Mail), counted on the card, and their exclusive good, which no shop sells: the one item of the full card, put in the Bag. Lady: an evolution stone. Hiker: a vitamin. Lass: a Nature Mint *(tune)*.
  - A full Bag holds the last stamp back until there is room.
- **Next slices:** after the regulars, the other four shop kinds, suppliers, rival streets and staff; then the rank 100 avenue and Victini.

### Alola in detail

First slice, the five isles (owner, 27 December 2026). Rules in `world-core` `Pelago.kt`, numbers *(tune)*.

- **Residents** are Alolan Pokémon only, never the player's own (owner, 27 December 2026): Generation 7, without legendary, mythical and Ultra Beasts. Eight live there from the start; newcomers wash ashore. One isle each, 4 places an isle, 8 once grown.
- **Isles gather on their own,** also while the app is closed, for at most 8 hours until collected. A clock set back pays nothing twice.
- Every 24th settled hour with an occupied cave adds an evolution item to its treasure, and every 72nd also earns an extra Z-Crystal choice at Kecleon's. Each isle grown earns a choice of standard Z-Crystal at Kecleon's.

| Isle | On its own |
|---|---|
| Abeens (Beans) | 3 Poké Beans an hour, and 1 more for each resident |
| Aplenny (Berries) | A Berry from each resident every 4 hours |
| Aphun (Cave) | With anyone there, one find every 8 hours: Pearl, Stardust, Big Pearl or Nugget |
| Evelup (Training) | With anyone there, an Exp. Candy every 8 hours |
| Avue (Spring) | With anyone there, a new Alolan Pokémon every 8 hours |

- **By hand:** each isle has 3 turns, all back after 8 hours. Pick beans (6), shake the tree (a Berry), dig (a find 1 time in 3), cheer (2 beans each resident), call from the spring (a newcomer 1 time in 3).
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

**First slice: one career** (Galar's door on the WORLD map). Numbers are *(tune)*.

- **Set-up:** a trainee (Grookey, Scorbunny, Sobble or Toxel), up to two mentors from your graduates and exactly six supporters. Six supporters are there from the start; four more arrive with your best season's 2nd, 4th, 6th and 8th badge. The buddy comes along as a guest and changes no number.
- **Skills:** all five start at 30, the trainee's own at 40. Attack powers taught moves (and Tackle), Special the trainee's own type, Defence health and toughness, Speed who strikes first and dodging, Focus critical hits.
- **A turn** is one of: train, rest (+45 stamina), outing (+1 mood, +10 stamina) or a cup. A season is 36 turns.
- **Training** costs 20 stamina. Below 50 stamina it fails with twice the shortfall as a percentage; a fail costs 1 mood. Gain: 8, +3 for each supporter at that spot, +10 instead for a close one at its favourite spot, then times 0.8 to 1.2 by mood.
- **Supporters** each turn gather at a spot (their favourite half the time) or stay away. Training with one adds 20 bond; at 60 it is close, and each shared training then has 1 chance in 4 to teach its knack.
- **Knacks:** moves (a new attacking type), abilities (Sturdy, Moxie, Regenerator, Sniper) and tactics (All out, Guard; Steady is always known).
- **Events:** after a train, rest or outing, 1 chance in 5 of one with two choices.
- **Cup:** costs 15 stamina; one foe at the current level. A win adds 4 to every skill and teaches a knack; a loss costs 1 mood.
- **Goals:** after turns 4, 8 and so on to 32, the Gyms: Grass, Water, Fire, Fighting, Fairy, Rock, Dark, Dragon. After turn 36 the Champion Cup. The next type and team are always shown. A lost goal ends the season.
- **Battle:** the trainee alone against the team, one round at a time. Type matters as in the games' strength (2, 0.6, 0.3). One call: Dynamax for three rounds (1.5 times health and damage). The last foe of a Gym or the Champion Cup has 1.4 times health.
- **Foes:** at level 1 to 9 a foe has 16 + 14 a level in each skill and 45 + 15 a level of health.
- **After:** the graduate's grade comes from its skills added up, 40 a badge and 200 for the Champion Cup: S from 1150, A from 900, B from 600, else C. As a mentor it adds 14, 10, 7 or 4 to its best skill and passes on its first move. The club keeps the newest 20.
- Stadium wins pay shared BP for cups and badges with a Champion Cup bonus. Each championship earns another Band, waiting for Dusty Bowl floor 9 if needed.

Not in this slice: club cups, Kubfu, new scenarios and rarer skills.

### Paldea in detail
- **Engine:** [Pokémon Showdown's simulator](https://github.com/smogon/pokemon-showdown/blob/master/sim/SIMULATOR.md), run offline inside the app by a small JavaScript engine ([quickjs-kt](https://github.com/dokar3/quickjs-kt), Apache 2.0).
- **The tournament** (owner, 27 December 2026): a random draw of 8, the player plus 7, from one pool of everyone feasible: every Gym Leader, Elite Four member, Champion, rival and villain boss with a real team from the games, plus Mystery Dungeon teams (Team ACT, Team Skull, Team Charm and others). Win three rounds. A loss ends the tournament.
- **Battles** (owner, 27 December 2026): names and Pokémon only, no human pictures. Teams of 3 at level 50. The player's own Pokémon fight as copies (the real ones never change), rentals fill gaps, and the player can use one transformation per battle. A matching held Mega Stone allows Mega Evolution, a held Dynamax Band allows three turns of Dynamax with Max Moves, and other eligible Pokémon can Terastallize. Switching ends Dynamax. Equipment stays with the original Pokémon.
- **Prize:** keep the first Patch and ribbons. Each Ace win pays shared BP, with a title bonus and a first title choice of Tera Shard.

All regional choices wait at Kecleon's without expiry.
- **Screens** (owner, 27 December 2026; court placement updated by owner): the League picture, the bracket, "Battle <name>" and "New tournament"; pick three against the shown team, which is one line; a battle on a Scarlet and Violet Gym court with yours near the left edge and the foe near the right edge, aligned and facing each other, an HP panel, a message line, eligible transformations, Switch and Give up, then four move keys with type and PP. The battle log shows turns, ability and type changes, HP and transformations. During battle, show current types, HP percentage, stat stages, field effects, and type-chart hints. Details lists the player’s stats and moves, plus only revealed foe moves.
- **Opponent skill** in three levels, one for each round. Later: one that predicts switches.
- **Measured on a computer,** 26 December 2026: `@pkmn/sim` 0.11.3 (MIT) is 6.3 MB, 1.0 MB compressed. In QuickJS it loads in 1 second, a turn takes about 6 ms in generations 1, 4, 8 and 9, and it uses 24 MB of memory. Not measured on a phone. If it proves too slow there (a turn over half a second, a start over three), ask the owner before writing another engine.

## State of each game

Checked at 0.525.0. A game is finished when it has all three layers. The owner wants the unfinished ones finished before anything new is added (REP-281).

| Game | Has | Still missing |
|---|---|---|
| Rescue Base | All three | Something new after about week 6, when climbing slows |
| Guild Expedition | All three | More places |
| Safari Zone | All three | - |
| Pokéathlon | All three | - |
| Contests | All three | - |
| Underground | All three | - |
| Join Avenue | Session, part of the campaign | Four more kinds of shop, staff and suppliers, rival streets, a second street, Victini |
| Battle Maison | Session, campaign, trophy wall | Regular challengers with faces, rule weeks, more styles |
| Poké Pelago | Session | A use for beans once the isles are grown, expeditions, decorating, rare visitors, Manaphy |
| Stadium League | One career | Club cups, new scenarios, rarer skills, Kubfu |
| Ace Tournament | One tournament | Cups by type, generation and rule, a rental draft, a streak ladder, Ogerpon |
| Village Defence | One map of ten waves | More maps, agile and strong style, Nobles, survey tasks, an endless night, Enamorus |

## Ideas

- **A Lumiose City add-on for Kalos** (owner, 27 December 2026: not scheduled). It is a section of its own, complete in itself, with its own places, gathering and battles. It is not a tab of the Battle Maison and does not share its BP. It would hold the café first planned for Kalos: read orders, build them, time the oven; recipes to discover, regulars with small stories, staff with skills; five stars, a full recipe book and festival shifts.
