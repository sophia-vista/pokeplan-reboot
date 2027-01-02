# Economy: what pays, what it costs, what limits it

## Purpose

The exact amounts the code uses, under rules version 75 (`RewardRules.VERSION`). The rules behind them are in `pokelife/FEATURES/POKEMON_ECOSYSTEM.md`. The formulas are in `design.md`.

**Keep it true.** A change to what an event pays raises the rules version, updates this file and regenerates the golden test in the same pull request. How to do that is in the `game-rules` skill. PLAN's pace comes from `./gradlew :plan-core:simulateEconomy`, and WORLD's from `./gradlew :world-core:simulateWorldEconomy`.

Candy means Exp. Candy (`rare-candy` in the code). "Pts" are trainer points. "Lead +1" is one friendship step for that module's lead. Every number is a starting value that a simulation may move, except where the owner set it.

## What each action pays

### PLAN

| Action | Pays |
|---|---|
| **Focus session,** 5 minutes or more | One egg by length (below) · candy 3 per 5 minutes · Poké 5 per 5 minutes · pts 1 per 5 minutes · 1 berry · lead +3 |
| **Focus session cut short** after 5 minutes or more | candy 3 per 5 minutes done, nothing else |
| **Quick fill card** that gives a task its time, once for each task | 1 candy · 10 Poké · 2 pts · lead +1 |
| **Task,** difficulty 1 to 5 (E to A) | Candy (below), perhaps Super Candy · Poké 10 × difficulty · pts 2 × difficulty · item chance 8% + 2% × difficulty · egg meter + difficulty · lead +1 |
| **Task Egg:** meter at 5 | An egg like a 15-minute session. One task pays up to two; the rest carries over |
| **Subtask** | 1 candy, once each |
| **Every repeat day of a task done in one week** (2 days or more) | 10 candy a day · at most 100 candy a week over all tasks · once per task per week |
| **Timed event with a companion** | To that Pokémon, for 15 minutes or more: 1 candy's worth of experience for each 30 minutes, at least 1 and 4 at most, and a 10% item chance. Settled only for events of the last 2 days |
| **Writing in Notes** (a note grown by 20 characters in all); **finishing a quiz** (5 or more questions answered) | The flat record reward: once for each note, and once a day for each note's quiz. No overall limit |

Candy for a task grows by a tenth for each of these: done on time, focused on, chosen by "Pick for me". Then the party's help is applied, and the result rounds and never falls below the base.

| Difficulty | Candy | Super Candy chance | How many |
|---|---|---|---|
| 1 (E) | 6 to 10 | 10% | 1 to 2 |
| 2 (D) | 8 to 20 | 15% | 2 to 3 |
| 3 (C) | 10 to 26 | 20% | 3 to 4 |
| 4 (B) | 12 to 34 | 30% | 4 to 5 |
| 5 (A) | 14 to 40 | 40% | 6 to 7 |

**Reward choice, one for all tasks, in Plan settings, read when a task is ticked.** *Exp:* as above. *Egg:* half the candy, and the meter gains 1.5 × difficulty, rounded up. *Items:* half the candy, twice the item chance. Poké and points never change.

### CARE

| Action | Pays |
|---|---|
| **Routine,** first tick that day | 3 candy · 10 Poké · 2 pts · lead +1 · Honey Tree +1 |
| **Calm break** of a minute or more | 4 candy · 1 berry · 10 Poké · 4 pts · lead +1 · Hot spring +1 |
| **Skill,** each once a day | The same as a calm break |
| **Care on 4 days of a week,** once a week | 15 candy · 3 berries · 30 Poké · 6 pts |
| **Care Play,** first with each Pokémon that day | 1 candy · 1 pt · that Pokémon +2 |
| **A visitor befriended** | The visitor itself, 10% of the time plus a fifth of the visitor luck (friendship 150, every IV at least 10), otherwise a friend only · 3 pts |
| **Diary card or journal entry** | The flat record reward · Dream World +1, once a day |

### HEAL

| Action | Pays |
|---|---|
| **Activity** of 10 minutes or more, ended within 12 hours (8 days if read from Huawei Health) | 4 candy · 1 berry · 10 Poké · 4 pts · lead +1 · Poké Radar +1 |
| **First drink** of the day | 1 candy · 10 Poké · 2 pts |
| **Each full 2,000 steps** today | 1 candy · 2 pts · lead +1 |
| **Records read in,** each kind once a day, if new and within 8 days | 1 candy · 2 pts. Steps and paid workouts are not counted again |
| **Sleep, a measurement, a goal or a medicine dose** typed by the player | The flat record reward |
| **A second drink, a short or old activity, a new medication, a period start, a workout template** | Nothing |

### MINT

| Action | Pays |
|---|---|
| **Expense, transfer or bill paid,** typed and dated today | 1 candy · 10 Poké · 2 pts · lead +1 · Gimmighoul coins +1 |
| **Each imported row,** income and old dates too (no statement import today; records from an AI file pay as typed ones do) | The same, but one import brings at most one Gimmighoul-coin Pokémon |
| **Quick fill card** that gives a record its category | The same, once for each record filled. A record that already paid when typed or imported pays nothing here |
| **Balance checked,** once a day for each account | 3 candy · 10 Poké · 6 pts · lead +1 · an outbreak |
| **Bill, card payment or instalment paid,** dated today | Also a free trade offer of one Pokémon, once for each paid occurrence, at most one for each import |
| **Weekly review,** once a week | 5 candy · 10 Poké · 6 pts · lead +1 · 1 Nature Mint · an outbreak |
| **A savings target reached,** once for each target, whatever its size | 15 candy · 30 Poké · 6 pts · lead +1 · an outbreak |
| **Income, refund, fee, adjustment, older record; a budget, savings target, bill, account or balance set up** | The flat record reward |
| **A bill, plan or card payment with an older date** | The flat record reward |

**Outbreaks** are described under "Everywhere".

### BASE

| Action | Pays |
|---|---|
| **Chore** | 2 candy · 10 Poké · 4 pts · lead +1 · Secret Base visitor +1 · house point +1 |
| **Upkeep** | 4 candy · 10 Poké · 6 pts · lead +1 · Rotom +1 · house points +2 |
| **Cooking a recipe to the end,** once a day for each recipe | Pokéblocks +1, nothing else |
| **Putting shopping away,** once a day | Rock digging +1; every fourth is one fossil |
| **Quick fill card** that gives a supply its amount or area, once for each supply | 1 candy · 10 Poké · 2 pts · lead +1 |
| **House points** | Building site at 10, finished house at 40, one more house for every 50 after that (`MODULES/BASE.md`, "The house") |
| **A new area, chore, supply, item, warranty, upkeep, note, project or recipe** | The flat record reward |

### LINK

| Action | Pays |
|---|---|
| **Quick fill card** that gives a person a group, birthday, phone or email | 1 candy · 10 Poké · 2 pts · lead +1, once for each person, however many cards are filled, with no daily limit |
| **Follow-up finished** | 2 candy · 10 Poké · 4 pts · lead +1 · egg meter +1 |
| **New memory** | 1, 2 or 3 candy for 0 to 1, 2 to 3, or 4 to 5 details filled in · 10 Poké · 4 pts · lead +1 · Pokémon Snap +1 |
| **Friend Safari visit,** once for each person a day | One Pokémon, and the new-species gift if it is new |
| **A new person, note, date, connection, era, follow-up or reminder** | The flat record reward. A new group or memory photo pays nothing |
| **A person's team** | 8 XP a day to each member, +20 for a new memory with that person, +80 on their milestone date, at most 160 XP a week. No Poké, candy or points |

### Everywhere

| Event | Pays |
|---|---|
| **The flat record reward** | 1 candy · 5 Poké · 2 pts, once for each record |
| **A GEAR tool used** | The flat record reward, once a day for each tool |
| **First of a species** | 5 candy and 1 Super Candy |
| **A module's first real record** | One Common Pokémon of its region, once |
| **Mini-quest,** three a day | 1 berry and 2 candy each. The third adds 1 berry and 5 candy |
| **Back after 7 days or more** | 5 candy and 2 berries |
| **Any paid action in CARE, HEAL, MINT, BASE or LINK** (not steps, records read in, a visitor befriended or the flat reward) | A 10% chance of an item from that module's table |
| **The same, or a PLAN task, with a buddy** | A 3% chance of 1 berry |

**Outbreak:** choose one of three different Pokémon of the module's region, caught at once. It joins that module's party while there is room. A great outbreak (the CARE weekly rhythm, a HEAL goal, the MINT weekly review or a savings target reached) also gives 1 Rare Candy when its Pokémon is caught.

| Module | Brings one | Once for each | Rarity and shiny rolls |
|---|---|---|---|
| PLAN | A task of rank B or A (tier 4 or more) finished, after its undo time | task | Good |
| CARE | The weekly rhythm | week | Great |
| HEAL | A goal for workouts a week, steps a day or strength days a week reached, checked when an activity pays or records are read in | kind of goal a week | Great |
| MINT | A balance check; a weekly review; a savings target reached | the same as its pay | Good; Great; Great |
| BASE | Upkeep, on top of its Rotom step | scheduled occurrence; upkeep logged without a schedule: one a day | Good |
| LINK | A follow-up finished 7 days or more after the day it was made (not one handed to Plan) | follow-up | Good |

**Good:** 60% Uncommon, 30% Rare, 10% Super Rare, 2 shiny rolls. **Great:** 70% Rare, 30% Super Rare, 3 shiny rolls. The shiny odds are also raised by the module party's shiny help (Electric and Ice types, Illuminate, Magnet Pull, and a Shiny Charm held by the lead), by at most 25%, plus a Guardian's. A module with rewards off makes none. At most five wait in each module. While five wait, no more is made for that action, and a waiting one is never dropped.

### Filling a way of finding Pokémon

Each action counts more than once (rules version 53): PLAN tasks 5/3 on the Task Egg (rounded up), CARE 4, HEAL 5/2, MINT 6, BASE 9, LINK 9 on both methods and egg meters; fractions are carried. Imports, Focus Eggs, Mystery Gift, Unown and outbreaks are unchanged. One task can hatch up to 3 Task Eggs.

| Module | Way | Needs | Older egg meter | Needs |
|---|---|---|---|---|
| PLAN | Mystery Gift | One event reached | Task Egg | 5 |
| PLAN | Unown, a letter not yet held | Writing in a note on 7 different days | none | none |
| CARE | Honey Tree | 3 routines, then 10 to 60 minutes | - | - |
| CARE | Hot spring | 3 breaks or skills | - | - |
| CARE | Dream World | 3 days of writing | - | - |
| HEAL | Poké Radar | 2 activities | none | |
| HEAL | Safari Zone | 10 step payments (20,000 steps) | none | |
| HEAL | Pokémon Sleep | 3 logged nights | none | |
| HEAL | Fishing rod | 3 days with a drink, then 10 to 60 minutes | none | |
| HEAL | Pokémon Center | 5 new records or doses (at most 5 counted a day), then 10 to 60 minutes | none | |
| MINT | Gimmighoul coins | 4 records | none | |
| MINT | In-game trade | 1 paid bill, card payment or instalment; not multiplied by pace | none | |
| BASE | Secret Base visitor | 5 chores | none | |
| BASE | Rotom | 3 upkeeps | none | |
| BASE | Rock digging | 4 days of putting away, for a fossil | none | |
| BASE | Pokéblocks | 3 cooks, then 10 to 60 minutes | none | |
| LINK | Pokémon Snap | 2 memories | Delibird mail | 3 |

Each rolls like a 15-minute session, from that module's region, with the weights and growing shiny chance of "Collecting". Unown is always Unown.

## Eggs

| Focus minutes | Common | Uncommon | Rare | Super Rare |
|---|---|---|---|---|
| 5 to 19 | 60 | 30 | 9 | 1 |
| 20 to 39 | 45 | 35 | 15 | 5 |
| 40 to 59 | 20 | 45 | 25 | 10 |
| 60 to 119 | 5 | 35 | 40 | 20 |
| 120 or more | 0 | 30 | 45 | 25 |
| Above that, with Deep Focus | 0 | 10 | 50 | 40 |

Deep Focus moves a session down one row. A session is at most 180 minutes, so the code's rows for 240 minutes are never reached by length.

### Collecting

Within a rarity, a species is weighted by its evolution stage (first 1, second 0.5, third 0.35), and 12 times when a copy is still missing. Missing forms and looks come first. A shiny chance is the usual one plus `met since last shiny ÷ G` while a shiny copy is missing (a Rescue Base or Guild Expedition recruit is the exception: flat 1 in 512, and it does not count as a meeting): G is Common 26, Uncommon 17, Rare 7, Super Rare 3. This holds for eggs, ways, outbreaks, the Safari, befriending and WORLD finds. The rules are in `pokelife/FEATURES/POKEMON_ECOSYSTEM.md`, "The goal of collecting".

For a focus egg, the day's spotlight type is twice as likely.

**Lures** bend the roll for 10 finds in their scope, never in WORLD. What each does and where it comes from: `pokelife/FEATURES/POKEMON_ECOSYSTEM.md`, "Lures".

## Items

**Task drops,** by weight: a vitamin 8 each (six) · a berry 4 each (five) · Link Cord 2 · Super Lure 1 · 0.25 each: 6 region Lures · 1 each: 18 type Lures, every evolution stone, trade and gender item, Lucky Egg, Oval Charm, Star Piece, Scope Lens, Leftovers, Amulet Coin · 0.5 each: Shiny Charm, Bottle Cap, Nature Mint, Ability Capsule · 0.1 each: 18 Tera Shards. Never: Ability Patch, Dynamax Band, Mega Stones.

**Module drops,** by weight (each table also holds its type Lure at 1: Care Fairy, Heal Water, Mint Steel, Base Normal, Link Flying):

| Module | Table |
|---|---|
| CARE | Strawberry Sweet 4 · Oval Stone, Everstone 2 · Moon, Shiny, Dawn Stone 1 · Leftovers 0.5 |
| HEAL | Each vitamin 3 · Razor Claw, Razor Fang, Sun, Leaf, Water Stone 1 |
| MINT | Nature Mint 6 · 10 Gimmighoul Coins 3 · Bottle Cap, Amulet Coin, Star Piece 1 |
| BASE | Fire, Water, Thunder, Leaf Stone, Everstone 2 · Ice, Dusk Stone, Oval Stone 1 |
| LINK | Link Cord 4 · each trade item 1 |

**Launcher floor and town maps:** three places a day, shared between them, each with a 25% chance of a find: a berry (weight 4 each), a vitamin (2 each), or 10 to 30 Poké (8).

## Prices and uses

| Shop | Prices in Poké |
|---|---|
| Poké Mart | Exp. Candy 5 · Rare Candy 400 · Super Candy 100 · berry 20 |
| Kecleon Shop, always | Evolution items including Scroll of Waters 400 · Link Cord and trade or trial held items 500 · Everstone 300 · 50 Gimmighoul Coins 150 · other form item, Plate or memory 1,500 · supported Mega Stone 2,000 · fossil or half 1,000 · Apricorn 100 · type Lure 400, Super and region 600, other Lures 2,000 · held perks at shelf prices |
| Kecleon Shop, five a day | Trade and held evolution items 500 · vitamin 100 · helpful held item 500 · Shiny Charm 1,500 · Tera Shard 1,000 · Nature Mint 400 · Ability Capsule 600 · Bottle Cap 800 · Ability Patch 2,000 |

| Used | For |
|---|---|
| Candy | One level: `2 + level² ÷ 300`, rounded down. 1,249 from level 1 to 100. Half when more than 5 levels behind the party's best |
| Super Candy | 1 for an evolution by level, friendship, time, chance, or gender, move, party, stats and the like. A trial that spends something else takes none |
| Stone, Link Cord, evolution item | 1 for the evolution that needs it |
| Vitamin | 10 EVs in one stat |
| Feather | 1 EV in one stat. Found on 4% of cleared Exploration floors |
| Power item | 500 Poké, always sold at the Kecleon Shop. Held: 1 EV in its stat for every 5 floors climbed |
| Mastered move | After 100 floors. 1% World team power each, 3% at most for a Pokémon |
| Berry | 1 friendship |
| Transfer a Pokémon | Gives 8, 12, 22 or 60 candy by rarity, plus a fifth of the candy it was fed. Poké is twice the base candy. Its held item comes back. One that joined from a game (Rescue Base, a Safari Zone egg) gives a quarter of the candy and Poké for its rarity |

**Lifetime marks,** once each: 30 active days a Rare Candy, 100 a Lucky Egg, 250 a Nature Mint, 500 an Ability Capsule, 1,000 a Bottle Cap. Every 100 species caught a Rare Candy. Each completed module region a Nature Mint. An item the Bag cannot hold pays Poké.

## Friendship

From 70 up to 255. Petting gives 2, a focus session 3, everything else 1. A Pokémon's nature doubles one kind of care, or adds half to every kind. See `design.md`.

## Limits

| Limit | Value |
|---|---|
| How often an action pays | No limit, except those named above |
| Exp. Candy or Super Candy in the Bag | 9,999. The rest becomes Poké |
| Any other item | 999. The rest becomes Poké |
| Help from the party and buddy, each kind | 25%. A Guardian adds up to 15% on top |
| EVs | 252 a stat, 510 in all |
| Waiting finds in a module; waiting outbreaks in a module; waiting trade offers | 5 each |
| Task reward undo | 10 seconds |

**What can be lost:** the egg of a failed focus session (a Lure is kept), a Pokémon the player transfers, and items used on purpose. Nothing expires.

## Special Pokémon

| What | Amount |
|---|---|
| Roamer | 4 sightings of 10 finds in its module |
| Sealed ruin | 6 seals of 30 finds |
| Key item | 160 finds in its module |
| Ultra Wormhole | 250 finds |
| Past, Future | 4 points each |
| Mystery Gift | every 8th |
| Milestone | 75% of the region caught, then every 150 finds |
| Max Lair | 24 hours, power 300, again after 7 days |
| Invitation | every 7 days |
| WORLD quest again | every 5 more clears; Ultra Megalopolis and Area Zero choice every 10th |
| Shiny chance | 2% + 8% for each meeting since the last shiny. WORLD quests and Guardians: 1% + 1% each, certain on the 50th |

None of these pays Poké, items or experience.

## WORLD

WORLD pays in its own data and the shared Bag, outside the rules version.

| Source | Pays |
|---|---|
| A floor | (5 + 2 × floor + 0 to 4) × share Poké · 1.25 × (4 + floor) × share Exploration XP · 70% berries, one and one more a full hour · 6% × half the hours, and 6% more each rank, a treasure box · 2 experience an hour for each Pokémon on the team (20 make one candy's worth; none at level 100). Hours are the dungeon's floor time before power. The rate is 11, 13, 15, 19, 22.5 and 26 from Normal to Diamond, and the share is hours × rate ÷ (8 + floors) *(tune)* |
| A find | 1.3 a day for each exploring team, by time out, before bonuses. One not caught yet is 8 times as likely as one caught, and 14, 22 or 32 times with that region's Lookout *(tune)* |
| A floor the team is too weak for | Half the Poké and XP, or the trip ends safely |
| A Paldea floor | 30%: 1 to 8 Gimmighoul Coins, as many times as the floor gives berries (once, and once more a full hour) |
| The top floor of a dungeon, once | 1 to 10 candy and 100 to 8,000 Poké. Some floors on the way also pay once (berries, a Dynamax Band in Galar) |
| A floor event or choice | Two floors' berries, or (10 + 3 × floor) × share Poké, or 1.25 × (4 + floor) × share XP, or a treasure box, or one apricorn (the apricorn tree). Twelve field move and type events and a traveller share one floor in ten |
| A treasure box | 2, 3 or 4 berries by tier · 1 candy: 15% silver, 35% gold · 1 Rare Candy: 2% silver, 6% gold · a Mega Stone, one not in the Bag if any: 3% silver, 10% gold · a Plate or memory, one not owned if any: 8% silver, 20% gold *(tune)* |
| First Battle win in a tier | Poké equal to the other team's levels added up, 25% more each tier up to tier 5, and an evolution stone. A rematch pays a sixth |
| Battle Tower floor | First clear: Poké equal to 40 + 12 × floor. A repeat pays a sixth. Every fifth floor, once: in turn 2 Exp. Candy, a vitamin, an Ability Capsule, a Bottle Cap, a rare Pokémon |
| A daily board offer | Poké of floor × (30 + 15 × the dungeon's rank), half that in XP, and an Exp. Candy, vitamin, Nature Mint, Ability Capsule or evolution stone; 1 in 10 a rare Pokémon. A wanted type pays half as much again |
| A chain | Three steps. Steps 1 and 2 add an Exp. Candy; step 3 an Ability Patch, a gold box and a Pokémon of the region |
| A gathering haul | Items by rank level, times half the hours the haul takes before power and 6% more each rank of the place, never under one times. Berries; by style and mastery, 1 in 24 a lure, stone, fossil, Pearl, Big Pearl, Stardust or water Pokémon, and 1 in 60 a Nature Mint, Exp. Candy, Z-Crystal, Bottle Cap, Nugget or vitamin. A Farm haul also has 1 in 12 of one apricorn |
| An errand job (weekly, four of them) | 80 Poké, 40 XP, 2 apricorns |
| A photo job (every 14 days, six of them) | 60 to 250 Poké, half that in XP, 1 apricorn |
| The Underground | Spheres for upgrades and tools (50 for each museum skeleton), fossils and halves (500 Poké to revive), newly dug evolution finds and Everstones into the Bag (old dig finds get no new evolution backfill; the historical fossil backfill stays), and Regigigas once. A full stack waits for space |
| Kanto's Safari Zone | Every guest pays in full, with no running costs. A day away is worth about 10 open minutes. A granted wish pays 20 park coins plus 10 a star, up to 3. Helping a neighbour pays 5 tickets, a meal costs 10 and things for the homes 150 to 5,000. Helpers add 2% per stage, carrying fractions forward. A regional visitor costs 20,000 park coins at a home of the top level. Park money stays in the park. Active play only: up to 6 take-home eggs a day, one a home per 10 minutes of good care (first stage, shiny 1 in 512, transfers for a quarter), one daily prize at the 20th guest with four well-cared-for plots (stone, vitamin or Nature Mint and three Sweet Berries), and Mew once at a perfect five-star park |
| Kalos's special challenger | A pass every 8 hours, up to 3, used only by a win. A Nature Mint, Bottle Cap, Ability Capsule or Mega Stone. The first wins over three challengers bring one Pokémon each |
| Unova's Join Avenue | Each of three regulars takes one good a date; at 5 stamps a card puts one item in the Bag: an evolution stone, a vitamin or a Nature Mint, by regular. Avenue money stays on the avenue |
| Kalos's Battle Maison | Diancie once, when the trophy wall is full. Local BP stays in the Maison, with up to 8 hours away. Additional shared BP: 1 per defence win, 6 per non-practice challenger win |
| Galar's Stadium League | 3 BP per side cup, 6 per badge, 14 for the Champion Cup and a Band choice each championship, redeemable after Dusty Bowl floor 9 |
| Paldea's Ace Tournament | 4 BP per win plus 6 for a championship. First title adds an Ability Patch, a Tera Shard choice and ribbons for owned finalists |
| Alola's Poké Pelago | An Exp. Candy every 8 hours of Training, Berries, and one Pearl, Stardust, Big Pearl or Nugget every 8 hours, go to the Bag. At most 8 hours wait until collected. Poké Beans stay on the isles |
| Hisui's Village Defence | 3 Sour Berries for the first clear of waves 5 and 10 each. Supplies stay in one defence |
| Treasure sold to Kecleon | Pearl 60, Big Pearl 200, Stardust 120, Nugget 500 |
| A contest ribbon, per Pokémon and rank | 100, 200, 300, 400. The first of each rank ever also 200, 400, 600, 1,000, and Master an Exp. Candy |
| Grand Festival, first win of seasons 1 to 5 | 600, 800, 1,000, 1,200, 1,500 Poké |
| A Pokéathlon course | The team's first 600, 900 and 1,140 festival points (the average of three events) pay 400, 800 and 1,600. The medal book pays 300, 800 and 2,000 once, at 10, 25 and 50 species with an athlete medal. The Champion's relay pays nothing and gives Celebi once |
| The daily berry run | 100 Poké |
| Species recruited: 3, 6, 10, 15, 25, 35, 45 | 100 Poké · 200 and 3 berries · 400 · 800 and 1 candy · 1,500 · 3,000 and 2 candy · 6,000 and 3 candy |

- **Time away** counts for at most 24 hours. A daily job comes back after a day, a weekly one after 7, a one-time job never. Other jobs wait their own period.
- **Skills, facilities and abilities** add at most 26% Poké, 13 points of berry chance, 39% more finds, 5 points of treasure chance and 50% XP. The Café brew, dungeon modifiers and legend boosts come on top.
- **Poké is spent on** the Camp and Research Lab (from 400 and 600, three times more each level, five levels), the Dojo (200 for 60 skill XP), the Lookouts (25,000, 60,000 and 120,000 in each region, 2,460,000 for all twelve), the Kecleon Shop, and in a new or restarted WORLD the regions (10,000 for the first, 10,000 more each time, 550,000 for all ten). There the Poké and XP of a floor are 0.75 of these in the first two regions and rise to these with the tenth opened. The Café takes 3 berries. A curry takes 3 berries (30 floors) or 6 (60 floors), a picnic 4 (+2 friendship for each Pokémon in one party, more for a matching nature), and one apricorn makes one Ball.

## Shared Battle Points (rules 70)

At Kecleon's Battle Shop choose any feather for 2 BP, vitamin for 10, Nature Mint for 25, Power Item, Leftovers or Scope Lens for 30, Ability Capsule for 40, Bottle Cap for 50, Tera Shard for 60, standard Z-Crystal for 80, Ability Patch or additional Dynamax Band for 120. Shared BP starts at zero. Local Maison balances, including pending money, never convert. A full stack blocks a purchase or choice.

Each WORLD ladder and Tower win pays 2 BP. Keep the old first clears and add 3 feathers on odd floors, a vitamin on even ones, a Capsule instead on each fifth, a Bottle Cap on each tenth. Repeat wins retain BP even on a failed climb.

These extras go alongside the existing prizes:

* Each improved Pokéathlon course medal gives 3 matching feathers and a vitamin. First Champion relay victory adds a Power Item choice. Each awarded contest rank or festival gives 3 matching berries, a Mint and a vitamin choice.
* Safari's three-star prize adds 3 Sweet Berries. Each Avenue regular's second full card adds a trade item choice. Pelago's occupied cave adds an evolution item every 24th settled hour and an extra Z-Crystal choice every 72nd. Each isle grown gives a Z-Crystal choice.
* Rescue Base gives 3 Sweet Berries once on crossing floor 10 only. Guild Expedition keeps 3 Sweet Berries per first recruiting boss win. PMD supplies stay local.

### Measured battle pace

`simulateWorldEconomy`, rules 70. Previously all four modes paid zero shared BP. Times below are projections from assumed input speed, not timed play sessions. A vitamin costs 10 and a Patch 120.

| Scenario | Simulation result | Vitamin / Patch at average rate |
|---|---|---|
| Ace, 1,000 brackets, 75% independent chance per match, 3 minutes per match | 2,356 matches, 445 titles, 9,874 BP | 7 / 86 minutes |
| Stadium, 60 trained seasons, first event choice, balanced gains, Steady and Dynamax after two turns, 10 seconds per training turn and 45 per battle | 1,808 turns, 452 battles, 392 badges and 38 titles, 2,884 BP | 2.2 / 27 minutes |
| Kanto ladder, four level 50 members, 8 hours | 88 BP | 55 minutes / 10.9 hours |
| Tower, same team and time | 94 BP | 51 minutes / 10.2 hours |
| Maison, 60 fresh rental teams, 8 hours each | 2,340 wins in 2,880 battles, 39 shared BP per team, 22,844 local BP total | 2.1 / 24.6 hours |

Ace at 2 per win plus 6 per title would pay 6,272 BP for those same results. Raising each win to 4 brings a vitamin within one title and a Patch within seven perfect runs. Stadium takes 36 training turns for a title, so two perfect seasons cover a Patch. Passive modes remain useful without demanding a visit. The Maison estimate spans multiple settlements under its existing eight-hour limit.

## Pace

- PLAN, simulated for a typical player (`./gradlew :plan-core:simulateEconomy`, 28 December 2026): 142 of the 157 species of its region after 90 days (a pace that stays; the owner left the choice to Claude, 28 December 2026), and not all of them within 180. A heavy player fills it by about day 109. Trainer rank 4 after 30 days, 6 after 60, 7 after 90. In 60 days: 254 Task Eggs, 21,700 Poké, 12,600 Exp. Candies (11,700 before focus paid 3 for each 5 minutes), and the buddy at level 100. The older target of about 45 days for the region is not met since finds were slowed to fit the full collection *(tune)*.
- The full collection, simulated (`./gradlew :plan-core:simulateCollection`): 95% of the shiny collection in 2.1 years with six modules at 5 finds a day, 3.1 years at 3, and 3.2 with three modules and a region Lure always on. About 240 shinies a year. 100% of ordinary Pokémon takes 2.5 years at 5 finds and 4.3 at 3. 100% of shinies takes more than 8 years. The special ways are simulated from their thresholds and all finish inside 18 months (WORLD quests, sets, contests and evolutions are assumed rates).
- The simulation does not play CARE, HEAL (except steps), MINT, BASE, LINK, mini-quests, shops, drops from modules, or the Egg and Items choices. Of these, only the finds per module have been measured (`docs/module-parity-report.md`).
