# WORLD

## Purpose

WORLD is PokéLife's Pokémon Mystery Dungeon game. The player forms teams from their own collection, sends them into dungeons, takes jobs, recruits the Pokémon they meet and follows a story in each region.

- It is a Pokémon exploration game with idle mechanics, not an idle game about collecting Pokémon.
- It is fun without any real-life activity, and asks for no daily visit. The loop is: collect what came back, pick a job, send a team that suits it, leave.
- It is not a travel log. Real trips have nothing to do with it.

**WORLD owns** teams, trips, dungeon and region progress, jobs, story progress, skills and facilities, research, the journal, and Finds until they are recruited. **It does not own** Pokémon, their levels, the Pokédex, the Bag or Poké (`../FEATURES/POKEMON_ECOSYSTEM.md`).

What it shares with every module is in `../FEATURES/POKEMON_ECOSYSTEM.md`, "What every module promises". Amounts paid and prices are in `docs/economy.md`.

## Rules

### What always holds

- **Regions open as you play** (owner, 28 December 2026: "unlock as you play"). A new game starts with two, and each Guardian faced opens the next (*Opening regions*). A save from before keeps every region it had open, unless its owner restarts WORLD. An evolution trial is never out of reach: a region where a trial waits is offered first.
- The player chooses the order from the regions offered.
- **No humans** and no human institutions. Every role is held by Pokémon. Exceptions (`REGION_GAMES.md`): a team in Paldea's tournament is labelled with its owner's name, and silent humans visit Kanto's Safari Zone as guests, Unova's Join Avenue as shoppers, who turn their back whenever they stop, and Kalos's Battle Maison as challengers, seen from behind (owner, 26 and 27 December 2026).
- **Nothing is lost.** No stamina, streaks, expiring rewards, injury, recovery time, item loss, durability or Pokémon loss. Nothing can be missed because of time, weather or season. The Battle Maison counts wins in a row, as the games do: a run ends only by a lost battle, never by a day missed (owner, 27 December 2026).
- No location, account or network is ever needed.
- **Life activity never moves a trip or a WORLD rank**, and WORLD receives no private record from another module. GEAR may only open WORLD.
- Poké, items and Pokémon XP go to the shared services. WORLD has no currency, bag or collection of its own.
- **A reward is paid once**, also after a retry, a restore or watching a scene again.
- Numbers here are starting values. Changing one needs the World simulation first (`./gradlew :world-core:simulateWorldEconomy`). Do not make the game less generous without a reason.

### Places

| Place | Holds |
|---|---|
| **Map** | Regions and their places, raids, legendary quests, story progress, each region's own game. **Jobs** in its header opens the board |
| **Teams** | Three views: **Explore**, **Gather**, **Battle**. Teams, sending, recall |
| **Town** | Facilities, Café, Kecleon, Mega Stones, Form Items, Swap Shop, Dojo, and the way to Finds and Skills |
| **Journal** | Log, Research, Story, Records |
| **Game Corner** | Optional games that shorten a trip |
| **Settings** | WORLD's own options |

The menu is Today, Map, Teams, Town, Journal, Game Corner. Each region's own game opens from that region on the map (`REGION_GAMES.md`) and, like the Game Corner, has no menu key (owner, 28 December 2026).

- **Today:** the scene is the place where a team is now, with that team walking in it and its progress under it. Then **Waiting for you**: a choice, Finds to meet, a job to collect, each with one key. Then the free teams with **Send**.
- **Map:** the region and its banner, the region's own game and **More in** the region as two rows, then the list of places with how many are cleared (owner, 2 January 2027: less on the page). A tap on a row opens that place in a pop-up: floors, time, favoured types, Pokémon found there, **Pick team** and **Send best**. **More in** the region holds the raid den, legendary quests, the Lookout and the story chapter. Every place and every region says how many of its Pokémon are still missing, and a place's pop-up shows the missing ones first (owner, 28 December 2026: "picking places for recruiting Pokémon I don't have yet"). **Jobs** is a key in its header. A place with a held, unfinished job or an open evolution trial is marked in the list, and the pop-up lists each under **For you here** with its own send key; the trial key sends that Pokémon plus the best of the free others, and is off while it is out or busy elsewhere.
- **Sending** is one page: the team, how far it gets, how it suits the place, what it may find, a job waiting there, **Send**.
- **Town** is the picture of the game's town square with its places to tap, and the same places as a list below.
- **Game Corner** is a short list, with the team it helps on top.

**The other pages**

- **Kecleon's is one shop** for today's shelf, Mega Stones, Form Items, supplies, regional prize choices and the Battle Shop. Items are a grid, and a tap shows what one does with **Buy** at the foot. A full stack blocks a purchase or claim.
- Keep the rotation. Always sell trade and trial held items for 500 Poké, all Lures, Apricorns for 100, fossils and halves for 1,000 and held perks. One offer per item per listing. Scroll of Waters is 400 in both categories. Treasure prefers supported Mega Stones missing from both Bag and holders, then allows repeats.
- Shared BP buys each feather, vitamin, Power Item, Mint, Capsule, Patch, Bottle Cap, Tera Shard, standard Z-Crystal, held battle perk and additional Band individually. No meeting keys or local supplies. See `../../economy.md` for rates. Each ladder or Tower win pays BP, even on repeats. First clears add training items alongside all existing prizes. Loss and exit keep winnings.
- **A team** is picked from pictures. Its four places are on top, then how it suits the dungeon and how far it may get, then the Pokémon, best first. **Save** and **Best team** are at the foot.
- **The journal** is a diary by day, with the next research reward on top, and Story and Records below.
- **Every game** has one frame: its name, the team it helps, the score, the board and one line of rules. Going back counts what was done.
- **Story scenes** fill the screen, with the text in a box over the picture and the speaker's portrait. No black bands.

### Map

- One region shows at a time. Each has its own places, story and Guardians. Teams, rank, Poké, Bag and Town are shared by all.
- The regions are Rescue Team, Explorers, Kanto, Johto, Hoenn, Sinnoh, Unova, Kalos, Alola, Galar, Paldea and Hisui.
- **A dungeon** has floors, a floor time, a rank it needs, a chapter it needs, favoured types, a table of wild Pokémon, and two one-time milestones: berries at a middle floor, Exp. Candies and Poké at the top. A few give something special instead.
- Each dungeon lists **Pokémon found here**: every species in its table, most common first, each marked caught or not, with a count. The list is the same before and after a trip.
- **Region banner** (owner, 2 January 2027: no points, it is there for looks): every region opens with a picture of the same size, a Mystery Dungeon room in the tiles of one of its dungeons. The legendary that waits there stands at the top and the region's first partners face it. Nothing on it can be tapped; places are picked from the list. Reduce motion holds it still. A locked dungeon says what opens it and never makes the region look locked.
- **A dungeon pays by the time its floors take and by its rank** (*Pay*, below), so a harder place that the team clears is always the better one, and the same rank pays the same in every region. A new region is simulated before it is added.

**Dungeons in the ten mainline regions** (nine each)

| | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 |
|---|---|---|---|---|---|---|---|---|---|
| Floors: Kanto, Johto, Hoenn | 5 | 8 | 10 | 12 | 12 | 14 | 16 | 18 | 20 |
| Rank | Normal | Normal | Bronze | Silver | Silver | Gold | Gold | Platinum | Diamond |
| Floors: Sinnoh, Unova, Kalos, Alola | 5 | 8 | 10 | 12 | 14 | 16 | 18 | 18 | 20 |
| Floors: Galar, Paldea, Hisui | 8 | 8 | 10 | 12 | 14 | 16 | 18 | 18 | 20 |
| Rank | Normal | Normal | Bronze | Silver | Gold | Gold | Platinum | Platinum | Diamond |

- Floor time before the team's power counts rises from 30 minutes (48 where the first dungeon has 8 floors) to 4 hours. The ninth dungeon holds the region's Guardian.
- **Rescue Team** has five: Tiny Woods (5 floors), Thunderwave Cave (8), Mt. Steel (10), Frosty Forest (12), Sky Tower (18, Guardian).
- **Explorers** has nine: Beach Cave (5), Drenched Bluff (8), Waterfall Cave (12), Crystal Cave (12), Crevice Cave (14), Sealed Ruin (16), Hidden Land (16), Temporal Tower (20, Guardian), and after the story the Spacial Rift (25 floors, 5 hours a floor).

### Opening regions

All numbers are *(tune)*.

- **Start:** Rescue Team and Kanto.
- **Each Guardian faced opens one more region.** There are 11 Guardians before the last region and 10 regions to open, so no order can get stuck.
- **Two regions are offered at a time.** Regions where an owned Pokémon's evolution trial waits come first, the most waiting first, and holding an Everstone does not count. A region not offered yet can be looked at and says which to open first.
- **The price** of the first region is 10,000 Poké and 15 species met; of the second twice that; and so on to the tenth. The regions open always hold more species than the next price asks.
- **Each region opened is a step up.** What a floor asks is multiplied by 0.70 in the first two regions and by 0.06 more for each step, up to 1.30. What an hour of floors is worth is multiplied by 0.75, and 0.025 more for each step, up to 1.00. From the first region opened on, the ranks below Diamond are also lifted halfway to it, in both. Only the first two regions' Normal places clear whatever the team.
- A region that is not open has no trips, jobs, raid, Battle ladder, story or region game. Its game keeps its progress.
- A save that had every region open keeps the numbers under *Pay* and *Outcome* as they stand there.

**Restart WORLD** (owner, 28 December 2026: "Add a restart") is a key in WORLD's settings. It is optional, asks first, makes a backup first, and does nothing when that backup fails. Nothing else starts it, and no other page brings it up.

| Starts again | Stays |
|---|---|
| The three ranks, dungeon clears and depths, Guardians faced and the bonuses they gave, Battle ladders in progress, open regions, chapters | Every Pokémon, the Pokédex, Poké, the Bag, Finds and treasure |
| Jobs not done yet and the daily offers | Research and its rewards, photos. Jobs done are paid first; one that waits for berries is kept |
| Trips under way, after what they earned is paid. Exploring teams above the first rank's four, and Gather and Battle teams, send their Pokémon home, after a raid if one is on | The other teams, team names, saved teams, skills, Town, Lookouts, honours, ribbons, best records |
| | Region games, evolution trials done, legendary Pokémon and their boosts, scenes and episodes seen |

A one-time reward is never paid a second time: not a floor's milestone, a Guardian, a legendary Pokémon, a one-time job, a raid's first win or research.

### Jobs

- The board opens at chapter 2 of Rescue Team or of Explorers. **Eight jobs at a time** across the three lists below. A job not yet done can be given up. No job expires.
- A job says who asks, what for, where, what it needs and what it pays. A job that cannot be taken says why.
- **Daily board:** eight offers made from any dungeon the player has open, each asked by a Pokémon. A new day fills only the empty places; an offer stays until it is taken or dismissed, so nothing is missed by time. Once a day the oldest offer can be swapped for a new one. Half ask for a type, which pays half as much again.
- **Chains:** one three-step request in each region, taken in order. The last step pays a gold box, an Ability Patch and a Pokémon of that region.
- **Guild jobs:** the fixed list, as before.
- **Errand jobs:** four repeatable jobs in Kanto, Johto, Hoenn and Sinnoh that pay apricorns as well as Poké.
- **Photo jobs:** six jobs ask for a photo of a Pokémon that lives in a dungeon. Reaching the named floor takes it. Claiming the job keeps the photo, shown in Journal's Records, and pays Poké and an apricorn.
- **Claim all** takes every finished job at once.

| Kind | Done when |
|---|---|
| Explore, Rescue, Deliver | A team clears the floor. A rescue also brings the Pokémon as a Find |
| Find items | Enough berries are found, in any dungeon |
| Escort | The floor is cleared by a team of at least the size asked |
| Challenge | The floor is cleared by a team of at most the size asked |
| Defeat | The floor is cleared by a team with the power asked |
| Investigate | Enough floor events are opened in the dungeon |
| Story | A chapter opens |

| Returns (guild jobs) | |
|---|---|
| One time | Never |
| Ordinary | After 14 days, so repeating is no faster than exploring |
| Weekly | After 7 days |
| Daily berry run | At the player's midnight |

- **A daily offer pays** Poké by the floor asked and one prize: Exp. Candy, a vitamin, a Nature Mint, an Ability Capsule or an evolution stone. One offer in ten brings a Pokémon instead of an item.

### Teams

- Exploring, Gathering and Battling each have **four teams from the first day**, one more with each rank of that view, up to eight.
- A team has up to four Pokémon. A Pokémon is on one team at a time, across all three views, and nothing moves one off another team silently.
- Each view has its own teams, and a team only does its own view's trips.
- Twelve saved teams, each with a name. A saved team skips members who are gone or busy. Teams have a name of up to 16 characters and one of six colours.
- A Pokémon that leaves the collection leaves its team. No legendary or mythical Pokémon joins a World team (Ultra Beasts and Paradox Pokémon may) (owner, 27 December 2026). One already on a team goes back to the PC when its trip ends.
- **Send my strongest** is the quick way: the best team for the place from the PC, favoured types included.
- **Recommend team** is for choosing by hand: Pokémon with a favoured type first, then strength. It gives a reason for each pick, and says so when nobody matches. It is a suggestion, and every pick can be changed.
- **The last team is never cleared for the player.** If under a third of it has a favoured type, the app says it suits the place poorly. **Replace team** swaps the whole team at once.
- **Sending** has three steps: place, team, start. Back and Next keep the choices. Both quick keys stay.
- Recall is always free. It settles the time up to that moment and keeps everything earned.
- **One tap:** Send again (same team, same place), Send all idle (each idle team to its last place, or the best open one), Fill empty teams, Recall all.
- **The team's floor on a small map** (owner, 28 December 2026): an open team that explores or gathers shows its floor. What it has walked is blue, the rest faint, the team a yellow dot, with the stairs. It moves with the floor's own time and changes nothing about the trip. Battle teams have none. `../DRAWINGS/team-map.png`.
- **All teams** shows every team of the three views on one page with what it is doing.

### How a trip runs

- **Time decides, not the screen.** The same trip gives the same floors and finds whether it is settled often or once. A trip never needs the app open.
- **A trip repeats** from floor 1 after the top, until it is recalled or turned back.
- **At most 24 hours count at each settlement.** Time beyond that is not credited, and nothing earned is removed.
- **A clock set back never freezes a team and never pays an hour twice.** Changing time zone changes nothing.

**Power.** Each member adds `level × (1 + 20% if it has a favoured type + its share)`. The share is at most 25%:

| Part | Adds |
|---|---|
| A damaging move of a favoured type, at most two | 6% each |
| One damaging move of power 80 or more | 4% |
| A support move | 2% |
| An ability of a favoured type, or a general fighting ability | 6%, or 3% |
| Holding Leftovers or a Scope Lens | 4% |
| Holding its own Mega Stone | 6% |

An ability that helps a WORLD skill does not count here. **How fast?** names every part, and claims nothing that has no effect.

**Floor time** = the dungeon's floor time ÷ (1 + power ÷ 100), never under a quarter. The Temporal Tower's Guardian then takes off a tenth, everywhere. Legendary boosts take off up to 50%. Skills, facilities and the Café never change it.

**Pay** *(tune)*. Before the team's power counts, an hour of floors is worth:

| Rank needed | Normal | Bronze | Silver | Gold | Platinum | Diamond |
|---|---|---|---|---|---|---|
| Poké an hour | 11 | 13 | 15 | 19 | 22.5 | 26 |

- A floor's share follows its height: later floors of a dungeon pay more than its first ones. Exploration XP is a quarter more than that share. A stronger team takes less time and earns more an hour.
- Treasure boxes, berries, Pokémon XP, skill XP, feathers and hauls follow the time a floor takes. Boxes and hauls also grow 6% each rank.
- Why: a floor of 30 minutes and one of 4 hours used to pay almost the same, so the first forest was the best place in the game at every level.

**Outcome.** Power is compared with what the floor asks: the dungeon's number × floor ÷ floors.

| Rank needed | Bronze | Silver | Gold | Platinum | Diamond |
|---|---|---|---|---|---|
| Number | 90 | 150 | 220 | 300 | 400 |

| Power against that | Result |
|---|---|
| 70% or more | Cleared in full |
| 35% to 70% | **Setback:** half the Poké and Exploration XP. No treasure, find, event, choice, milestone or dungeon clear. Only berry jobs move on. Members still get their XP, and berries still count |
| Under 35% | **Turns back:** the team comes home safely and can go again at once |

The first floor always clears, and so does every Normal dungeon outside the regions opened later, so a new player is never stuck. A later failure never takes back what an earlier floor gave. The team page says beforehand how far the team clears.

**What a floor may give** *(tune)*

| | Base | Raised by |
|---|---|---|
| Berries | 70% a floor: one, and one more for each full hour the floor takes | Foraging, berry season |
| Treasure box | 3% for each hour the floor takes, and 6% more of that each rank | Camp, the Café, a lucky day, legendaries. Silver from the middle floor, gold at the last two |
| Wild Pokémon | 1.3 a day for each team, by the time it is out, never by floors | Scouting, Sky Guardian, the Café, curious Pokémon, legendaries: about two a day with all of them |

**Member XP.** Every member gets the full amount for each floor, haul or won fight, never a share of it. Only Pokémon on that trip get it. Exploration XP is paid once a floor, not once a member.

**Extras** only ever add, and no story or Guardian needs one.

- **Floor events:** one floor in ten, never the first. Seven are opened by a field move (Cut, Surf, Rock Smash, Strength, Flash, Dig, Fly) that a member can learn, from level 10. Four hazards (fumes, heat, ice, static) need a member of a matching type. A traveller needs nothing. A team that cannot open one walks around it at no cost.
- **Choices:** 4% of floors from the third offer a fork or a spring, with two safe rewards. At most three wait at once. An unanswered one takes the first option after 12 hours, and a fourth takes it at once.
- **Today's bonus:** about a third of dungeons have one each day (UTC). It is 20% more Poké, berries 20 points likelier, treasure 4 points likelier, or 20% more finds.
- **Evolution Trials:** some special evolutions are done by a team member reaching a set floor of a dungeon in the right region. Evolutions that ask for a long walk are done at floor 5 of any dungeon.

### Gather and Battle

They are sent and shown exactly like Exploring. They differ in what a floor pays. Nothing in one view is needed for another, and an hour of each should be worth about the same.

| | Gather | Battle |
|---|---|---|
| Opens at | Bronze Exploration Rank | Gathering Rank 2 |
| Where | A dungeon cleared at least once | A region's ladder of Pokémon teams, or the Battle Tower |
| A floor is | One haul, at the pace Exploring has there. A slower place gives a bigger haul | One fight, 30 minutes before power counts, never under a quarter |
| Can fail | Never | Power (on the types that beat that team) below the sum of the team's levels |
| Rank XP | 6 for each hour a haul takes before power counts, 6% more each rank, at least 3 | 10 a win, and 5 more for each step up the ladder on a first win |

**Ranks**, the same for both, each earned only from its own work:

| Rank | 1 | 2 | 3 | 4 | 5 |
|---|---|---|---|---|---|
| XP | 0 | 30 | 120 | 400 | 1,200 |
| Teams | 4 | 5 | 6 | 7 | 8 |
| Items a haul | 1 | 1 | 2 | 2 | 3 |

**Gathering styles.** A team gathers in one style, chosen when it is sent. Each style has its own mastery from its own hauls: level 2 at 40 hauls, level 3 at 200. The items a haul in the table are for a place with floors of up to two hours. A longer haul gives more (half the items again for each hour before power counts, and 6% more for each rank the place needs), and the top floor of each pass gives one more.

| Style | Level 1 | Level 2 adds | Level 3 adds |
|---|---|---|---|
| **Farm** | Berries | Lures of the place's types | Nature Mint, Exp. Candy |
| **Mine** | Berries, stones of the place's types | Fossils, Pearls, Stardust | Z-Crystals, Bottle Cap, Nugget |
| **Fish** | Berries, Pearls | Big Pearls, Stardust, a water Pokémon now and then | Nuggets, Vitamins |

Kecleon's daily shelf can hold a type Lure (400 Poké), a Super Lure or a region Lure (600). A Gold treasure box can hold a rare Lure. Rules in `../FEATURES/POKEMON_ECOSYSTEM.md`, "Lures".

Anything besides a berry is a rare draw: one in 24 for the level 1 and level 2 items, one in 60 for the level 3 items. **Pearls, Big Pearls, Stardust and Nuggets** are sold to Kecleon for Poké (60, 200, 120, 500).

**Battling.**

- **A trip repeats** until it is recalled. A lost fight keeps everything won and starts again from the first team of the tier.
- **Five tiers** for each ladder. After the eighth team the ladder starts again with teams 25% stronger each tier. A first win in a tier pays Poké equal to the team's strength and a prize; a repeat win pays a sixth. After tier five, tier five repeats.
- **Battle Tower:** endless floors, open with Battling. A floor asks 40 + 12 × floor power. A loss starts again from floor 1. The best floor is recorded. A first clear of a floor pays Poké equal to what it asks; a repeat pays a sixth. A first clear of every fifth floor also pays a prize: 2 Exp. Candy, a vitamin, an Ability Capsule, a Bottle Cap, then a Pokémon, then round again.
- **Ladders:** Kanto and Johto open at Battle Rank 1, Hoenn and Sinnoh at 2, Unova and Kalos at 3, Alola and Galar at 4, Paldea at 5. Rescue Team, Explorers and Hisui have none.
- An opposing team is a fixed set of Pokémon named after its strongest member ("Team Onix"), taken from the games. Fights are automatic.
- No player against player, and no leaderboards.

### Town

Everything here is a small help. Nothing locks core progress, and there is no city to manage.

| Place | Does |
|---|---|
| **Camp** (5 levels) | 1 point more treasure chance a level. Recruited Pokémon walk in its yard |
| **Research Lab** (5 levels) | 10% more Exploration XP a level |
| **Spinda's Café** | Three berries make a 3-hour brew: 30% more Exploration XP, treasure 5 points likelier and 10% more finds. One at a time |
| **Kecleon** | Evolution stones and a few items always, and five others that change each day, plus Mega Stones and form items, Plates and memories among them. No candy. Silver and gold treasure boxes can also hold a Plate or a memory |
| **Mega Stones, Form Items** | Every one, always for sale |
| **Swap Shop** | Three berries of one flavour for one of another |
| **Dojo** | Poké for 60 XP in a chosen skill |
| **Lookouts** | One in each region, on its map. Three levels, for 25,000, 60,000 and 120,000 Poké *(tune)*. Missing Pokémon of that region become 14, 22 and 32 times likelier than caught ones, from 8 (owner, 28 December 2026: something big to save Poké for) |

Each place says in one line what it does and what the next step costs. A silver or gold treasure box may hold a Mega Stone, picked from those not owned while any is missing.

### Journal

- **Log:** the last 40 events, by kind. **Records:** the two Guardians, raids won, contest ribbons, the best Pokéathlon medal, jobs done, and deepest floor and clears for each dungeon. Jobs and raid wins are counted in full from 0.438 on.
- **Research:** a notebook of species met in each region, and one-time rewards at 3, 6, 10, 15, 25, 35 and 45 species. They wait until collected.
- **Story:** every scene seen, to watch again, the people met, and the Mythical invitations.

### Game Corner

- **A game pays nothing itself.** It adds time to one trip the player picks, and the trip pays as usual. With no team out, a game is just for fun.
- Every game ends in 0 to 5 points. **Minutes added = 3 + 3 × points.** Zero points still adds 3.
- **No tickets, energy, daily limit or waiting.** In a rolling hour the first three rounds count in full. Each further one counts 80% of the one before, never under 25%.
- A round counts once. The added time is used before real time, on any of the three views, within the same 24 hours.
- Games are turn-based or untimed (Gate Run is the one that runs in real time; with Reduce motion it steps one row a tap), can be stopped at any moment, and use only real game art and Pokédex data. A new game needs its own entry here.

| Game | Points |
|---|---|
| **Gate Run**, a runner | Eight rows of three gates (add, multiply, take away) scroll in. Start with 10 in the middle lane; between gates the swarm can move one lane. A boss waits at the end. Share of the best route's swarm: each full fifth is a point |
| **Voltorb Flip**, 5 by 5 | One for each 5 banked, 5 for finding every ×2 and ×3. A Voltorb ends the round and keeps the bank. One ×1 starts face up |
| **Who's That Pokémon?**, five silhouettes | One a correct answer. From Pokémon met, once at least five have been |
| **Sound Memory**, repeat cries | One a round, five rounds |
| **Sprite Memory**, six pairs | 5, less one for every three misses |
| **Ball Merge**, 2048 with Poké Balls | By the best ball reached |
| **Word Guess**, five letters, six tries | 5 for a quick solve. Any five-letter Pokémon name is accepted |
| **Guess the Pokémon**, one of sixteen | Fewer questions pay more. A wrong final guess gives 0 |
| **Slide Puzzle**, 3 by 3 | By moves. Always solvable |
| **Berry Sort**, four flavours, six tubes | By moves |
| **Sudoku**, one solution, three hearts | 5, less one for each mistake or hint, at least 1 if solved. Unsolved with over half filled: 1 |

**Look** (not built for Voltorb Flip, REP-273): all the games share one frame: the game's name, one score line, the board, the keys. Colours and pieces come from the games where they exist. **Voltorb Flip** looks like the original: coloured hints for each row and column with a Voltorb and its count, and a Mark key to note where one may be.

Pictured Pokémon are every species, 1 to 1025: Showdown's Generation 5 sprites up to 649, the app's own sprites in the same style after that.

### Region games

Each region has one deep game of its own, opened from that region on the map (owner, 26 December 2026). They pay recruits and small items, and a Pokémon that joined from a game transfers for a quarter. Gummis and IQ work the same way in each, with separate progress. The Game Corner rules do not apply to them. Rules in `REGION_GAMES.md`, `RESCUE_BASE.md`, `DEEP_DIVE.md`, `CONTESTS.md` and `POKEATHLON.md`.

### Extras

Chosen by the owner from `../DRAWINGS/world-extras.png` on 23 December 2026. All are built, optional, never expire and cannot be missed. A first-time prize is paid once. Numbers are *(tune)*.

**In a Battle fight** one member of a team transforms, the first that can in this order. None can lower a team's power.

| Transformation | Needs | Does |
|---|---|---|
| Mega Evolution | Holding its own Mega Stone | Fights as its Mega form and counts both forms' types. Today shows the Mega sprite and one line |
| Z-Move | Holding a Z-Crystal and a damaging move of its type | 8% more power. The 18 type Z-Crystals turn up in silver (5%) and gold (10%) treasure boxes |
| Terastal | A Tera type (from a Tera Shard) and holding a Tera Orb | Counts its Tera type too. Kecleon sells the Orb for 1,000 Poké |

**Dynamax.** A fourth transformation: holding the Dynamax Band, a Pokémon adds 8% of its level to power. It is last in the order above.

**Choosing.** Where a fight offers more than one transformation (a Battle team or a raid), the player picks one before it. The pick is kept for that team or for raids, and there is still only one in a fight. Without a pick, the order above decides. A change made during a trip counts from the next fight.

**Apricorns and Balls.** Apricorns come in seven colours, from an apricorn tree on a floor, one Farm haul in 12, and some jobs. At the Camp one apricorn makes one Ball of its colour. What a Ball does is in `../FEATURES/POKEMON_ECOSYSTEM.md`, "Apricorn Balls".

**Picnic.** At the Camp, 4 berries give one party a picnic: each Pokémon in it gains friendship, as a small fixed source. No limit beyond the berries, and nothing is lost by never having one.

**Ranger field moves.** Four more floor events, each opened by a member of a type, never by a learned move: Burn (Fire, dry brush, berries), Soak (Water, embers, Exploration XP), Recharge (Electric, a stopped lift, Poké) and Tackle (Normal or Fighting, an apricorn tree, one apricorn). Like every floor event, a team that cannot open one walks around it at no cost.

**Fossils.** A silver (6%) or gold (12%) treasure box may hold one of the 11 whole fossils of Kanto, Hoenn, Sinnoh, Unova and Kalos. The Research Lab revives it for 500 Poké as one Pokémon, with no wait. The Underground (`REGION_GAMES.md`) gives those 11 and Galar's four halves, which come from nowhere else. The Lab joins two halves for 500 Poké: Bird and Drake make Dracozolt, Bird and Dino Arctozolt, Fish and Drake Dracovish, Fish and Dino Arctovish.

**Cooking.** At the Camp, three berries make a curry for one team. It waits until that team next sets out, then gives 10% more Pokémon XP on its first 30 floors. Six berries make a big curry, which lasts 60 floors. One meal waits for a team at a time.

**Raids.** Each of the twelve regions has one den with a strong Pokémon that is not legendary. All teams that are free fight together for 1 hour. The fight can start only when their power together reaches the den's. The first win: the Pokémon waits in Finds, 400 Poké and a gold box. A later win: 150 Poké and a silver box.

**Max Lair.** On the raid den page. All free teams go for 24 hours when their power together reaches 300, and come home with a choice of 3 of the lair legendaries. It opens again 7 days later.

**Honours.** Ribbons, event medals, a Tower mark (floors 10, 25 and 50) and an explorer's mark (25 dungeon clears as a member) belong to the Pokémon and are shown on its page, where one can be picked as its title. Each complete set (all four ribbons of a category, all five gold medals, the floor 50 mark, the explorer's mark) adds 2% to its power in World, 10% at most.

### Exploration Rank and skills

Only WORLD earns Exploration XP: from floors, floor events, choices and jobs.

| Rank | XP | Exploring teams |
|---|---:|---:|
| Normal | 0 | 4 |
| Bronze | 300 | 5 |
| Silver | 1,500 | 6 |
| Gold | 6,000 | 7 |
| Platinum | 20,000 | 8 |
| Diamond | 60,000 | 8 |

| Skill | Each level adds |
|---|---|
| **Exploration** | 2% Poké |
| **Foraging** | 1 point berry chance |
| **Scouting** | 3% more finds |

**Sky Guardian** (the Rescue Team story complete) finds 40% more Pokémon in every region (owner, 22 December 2026; the number follows finds by time, 28 December 2026).

Skills go to level 10, and a level takes 30 × level² XP in all. They grow with use or at the Dojo. Each member with a helpful ability (Pickup for Foraging, Keen Eye for Scouting, Run Away for Exploration, and others) counts as one level more, at most three.

### Finds and recruiting

- A wild Pokémon met on a floor becomes a **Find**. It waits for the player, never expires and never takes a place by itself. It is not an egg and has no hatching scene.
- Meeting a species marks it discovered. **It counts as caught only when recruited.** Recruiting makes one Pokémon in the shared collection. Doubles are allowed.
- A region's Pokémon are chosen by hand from its own Pokédex and habitats. A species that does not belong there needs a lasting special encounter.
- A Find takes the form of its region: Alolan, Galarian, Hisuian or Paldean. Every regional form can be had in its home region, by a Find or by evolving one. A species whose regional form is not owned in ordinary colour is 12 times as likely as a Find in that region, and the missing form comes first.
- **A species not caught yet is 8 times as likely** as one already caught, more with a Lookout. One already waiting in Finds does not count as missing, so the next find is another species. Everything in a dungeon's table can still be met.
- **Legendary and mythical Pokémon are never floor finds.** They come from quests, Guardians, story scenes, invitations and the Max Lair.

### Legendary Pokémon

- A quest is met by clearing a dungeon enough times. It is met again every 5 more clears of that dungeon *(tune)*, under the special meeting rule in `../FEATURES/POKEMON_ECOSYSTEM.md`, "Special Pokémon": an ordinary one already owned does not join, a shiny always does. Its boost works either way.
- **A boost works in its own region only.** Primal Dialga's works everywhere.
- **Boosts grow with the Pokémon's level:** `1 + (level - 1) ÷ 99`, so level 100 doubles them, rounded down. It counts wherever that Pokémon is. If there are several, the highest counts.
- After its Guardian, every 10th clear of Ultra Megalopolis opens a wormhole choice and every 10th clear of Area Zero a choice of 3 Paradox Pokémon.
- A legendary placed as a module's Guardian follows `../FEATURES/POKEMON_ECOSYSTEM.md`.

"Type" means dungeons that favour that type are 10% faster. Three clears are needed, except for a Guardian, met at the top of the last dungeon.

| Region | Quests | Guardian |
|---|---|---|
| Rescue Team | None | Sky Tower. Gives no Pokémon |
| Explorers | None | **Primal Dialga**, Temporal Tower: every trip 10% faster |
| Kanto | Zapdos, Power Plant (Electric). Articuno, Seafoam Islands (Ice). Moltres, Mt. Ember (Fire). Mew, Cerulean Cave after the Guardian (treasure +3) | **Mewtwo**, Cerulean Cave: 10% more finds |
| Johto | Lugia, Whirl Islands (Water, Flying) | **Ho-Oh**, Tin Tower: treasure +3, 5% more finds |
| Hoenn | Groudon, Mt. Chimney (Ground, Fire). Kyogre, Seafloor Cavern (Water) | **Rayquaza**, Sky Pillar (Flying, Dragon): 5% more finds |
| Sinnoh | Dialga, Mt. Coronet (Steel). Palkia, Spear Pillar (Water) | **Giratina**, Distortion World (Ghost): treasure +3 |
| Unova | Reshiram, Dragonspiral Tower (Fire). Zekrom, N's Castle (Electric) | **Kyurem**, Giant Chasm (Ice): treasure +3 |
| Kalos | Xerneas, Victory Road (Fairy). Yveltal, Lysandre Labs (Dark) | **Zygarde**, Terminus Cave (Ground): treasure +3 |
| Alola | Solgaleo, Mount Lanakila (Steel). Lunala, Aether Paradise (Ghost) | **Necrozma**, Ultra Megalopolis (Psychic): treasure +3 |
| Galar | Zacian, Route 10 (Fairy). Zamazenta, Giant's Seat (Fighting). Galarian Articuno, Slumbering Weald (Psychic, 5% more finds). Galarian Zapdos, Dusty Bowl (Fighting, 5% more finds). Galarian Moltres, Galar Mine No. 2 (Dark, treasure +3) | **Eternatus**, Energy Plant (Poison): treasure +3 |
| Paldea | Koraidon, Socarrat Trail (Dragon). Miraidon, Zero Lab (Electric) | **Terapagos**, Area Zero (Normal): treasure +3 |
| Hisui | None | **Arceus**, Temple of Sinnoh (Normal): treasure +3 |

Treasure is points of chance on a floor. Galar's birds are shown everywhere as their Galarian forms, and owning the Kanto bird does not block one. Side legendaries (the beasts, Celebi, Latias and Latios, Jirachi, Deoxys, the regis and others) belong to modules, not regions, apart from Mew in Kanto.

### Story

- **The opening** is Mew's prank on the player and the buddy. It teaches a first trip, a job and recruiting, and ends with Mew joining. No prophecy, chosen one or catastrophe ties WORLD together.
- **Mythical invitations:** seven optional episodes, each with its own Mythical Pokémon, which then joins as a Find, once: Hoopa, Victini, Celebi, Jirachi, Marshadow, Shaymin, Darkrai.
- **The player is the Witness** and has no figure on screen. The buddy is the companion. Changing buddy resets nothing and gives no advantage. Lines suit whoever it is.
- **Regions retell the games' stories** with Pokémon only: known characters, places, conflicts and big moments, not scene for scene. Rescue Team and Explorers stay two separate stories. There is no shared timeline. Each is another world's version of its game, where a Mythical drops the pair for its own amusement: Mew for Rescue Team, Hoopa for Explorers. The lines say so at the start and at the way home. It is never a memory of the past.
- A region follows five parts (arrival, investigation, awakening, confrontation, resolution), and its box legendary is felt from the start. The frame and the stories still to tell are in `../FEATURES/STORIES.md`.
- **Scenes** can be skipped, resumed and watched again. Skipping ends in the same state as watching. Going back out of the opening closes it for that visit; the next visit to WORLD goes on from the same scene, and Mew joins when it is finished. Story choices are only remembered in later lines and never decide a reward or a dungeon. Each choice keeps one answer: the latest pick replaces the earlier one, and Skip keeps it.
- The lines of the episode being watched can be read again in a log. Lines can also advance by themselves (off unless turned on), and always wait at a choice.
- Dialogue is written by hand, in character, without filler.
- How a scene is written and staged is in `../FEATURES/STORIES.md`. No music without a licensed source, and no drawn weather.

**A chapter opens** by rank and by how many different dungeons of that region have been cleared, so repeating an easy one does not count.

| Chapter | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 |
|---|---|---|---|---|---|---|---|---|
| Mainline regions | Normal, 0 | Bronze, 2 | Silver, 3 | Gold, 5 | Platinum, 7 (8 in Kanto, Johto, Hoenn) | | | |
| Rescue Team | Normal, 0 | Bronze, 1 | Bronze, 2 | Silver, 2 | Platinum, 2 | Platinum, 3 | | |
| Explorers | Normal, 0 | Bronze, 1 | Silver, 1 | Gold, 2 | Platinum, 3 | Platinum, 4 | Diamond, 4 | Diamond, 5 |

### Reminders

- WORLD's alerts are optional and use the shared engine's rules (`../ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md`, "Reminders").
- An alert is only for something that matters: a job done, a Find, a story or Guardian moment. Never for a floor, a berry or a routine reward. Several become one.
- **World job alert** is on by default. **World news** (a Find or a Guardian) is off until the player turns it on, and one alert names everything waiting.
- No alert is ever needed to keep, settle or collect a reward.
- The widget and launcher show WORLD and change nothing. A link to something gone opens a safe page.

### Pokémon

- WORLD's teams are places of their own (`../FEATURES/POKEMON_ECOSYSTEM.md`). They are separate from every module party, and a Pokémon on a trip cannot be moved until it ends.
- WORLD's way of finding Pokémon is Finds and quests, not eggs. One exception: Kanto's Safari Zone gives at most one egg a week (`REGION_GAMES.md`).
- WORLD has the richest use of art and sound (`../FEATURES/ASSETS_AND_AUDIO.md`), within the shared design system. Long text uses the plain font, and not every row is a dialogue box.
- What a trip shows is honest: moving sprites picture a settled result, not a live battle. It pauses when hidden, and Reduce motion stops it.

## As built

Checked in the code at 0.525.0.

- **The overview** shows a team's lead, Exploration Rank and Poké, then what is happening now, each fact once: a choice waiting, teams out, Gather and Battle, jobs ready, Finds. With nothing waiting and a team free, it offers the next place. After a trip, a report card lists floors, setbacks, finds, hauls and fights.
- The **Menu** key lists Today, Map, Teams, Town, Journal, Game Corner and Settings. Finds and Skills are in Town's Menu, Research notebook and All events in the Journal's.
- **Settings** has no switch of its own, only the line to Me's notifications, where the World job alert and World news are, and **Restart WORLD**. Reduce motion stops the scrolling floors.
- **Settling** happens on opening WORLD, on returning to the app, before each team action, from the widget, and at a silent alarm for the next floor. While WORLD is open one timer waits for the next floor. Nothing polls.
- **Alerts:** the finished job, on by default, and World news, off by default. Neither goes through the shared reminder engine, so quiet hours and rest days do not hold them yet (REP-309). Berry, Investigate and Story jobs cannot be forecast.
- **The widget** shows rank, Exploring teams, Finds and jobs ready, and opens WORLD.
- **Region banners:** all twelve regions, `world/RegionBanner.kt`. Miraidon has no Mystery Dungeon sprite, so Paldea shows Koraidon.
- **Jobs** exist for the two Mystery Dungeon regions, Kanto, Johto, Hoenn and Sinnoh.
- **The team picker** shows the 24 strongest from the PC. Search covers the whole PC.
- **Stories:** every chapter of all twelve regions has an episode. Rescue Team and Explorers also have episodes after the story.
- WORLD still keeps its own Exploration XP and its unopened treasure boxes.

## Decided, not built

| Item | Backlog |
|---|---|
| Settlements and routes on the maps | REP-037 |
| Alerts for story moments. Finds and Guardians have World news | REP-037 |
| Something to do in a region after its story | REP-037 |
| Further Mythical episodes | REP-037 |
| Later regions, one each: other Mystery Dungeon continents, Orre, the Ranger regions (Fiore, Almia, Oblivia) | REP-037 |
| Town and dungeon music, from a licensed source | REP-037 |
| Storage and the Duskull Bank, and more skills (Mining, Archaeology, Survival, Navigation) | REP-037 |
| A relaxed setting for the games: hints shown longer, lighter silhouettes | REP-271 |
| Jobs for Unova, Kalos, Alola, Galar, Paldea and Hisui | REP-271 |
| Power that also counts stats, conditional abilities and what a move does | REP-271 |


## Ideas

- Extending WORLD most often bends two rules: no humans, and nothing gained from real-life activity.
- From earlier lists: Friend Area camps, team roles and equipment, Picross from sprites (would turn real art into generated puzzles), games for two, a game of manual battling, Unown and Berry Blend games.
- Special spaces (Hyperspace Lumiose, Ultra Space) as Guardian-level places in their own region.
- A cry that bends over its length, or follows voice acting. The cries would have to be made again outside the app.
- **Open:** which module features which side legendary, and which Guardian helps which module?
- **Open:** do spin-off settings each become a region of their own? Assumed yes.

