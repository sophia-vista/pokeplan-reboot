# Game mechanics

## Purpose

The formulas and tables behind the Pokémon game, as the code runs them at 0.409.0. The rules they serve are in `pokelife/FEATURES/POKEMON_ECOSYSTEM.md`, and that file wins where they differ. Amounts paid and prices are in `economy.md`. How focus, tasks and habits work is in `pokelife/MODULES/PLAN.md`; screens are in `pokelife/FEATURES/DESIGN_SYSTEM.md`; WORLD's numbers are in `pokelife/MODULES/WORLD.md`.

Numbers marked *(tune)* are starting values.

## Aims of the balance

- **Many real actions beat one big one.**
- **An old partner stays worth using.** New Pokémon catch up quickly but do not replace it.
- **Fast at first, deep at the end.** The first region fills in about six weeks *(tune)*. Shinies and perfect builds take months or years.
- **Every module region gives about as many Pokémon** as PLAN's does, for similar use.

## Stats

- HP = ⌊(2 × base + IV + ⌊EV ÷ 4⌋) × level ÷ 100⌋ + level + 10 (a species with base HP 1 always has 1)
- Any other = ⌊(⌊(2 × base + IV + ⌊EV ÷ 4⌋) × level ÷ 100⌋ + 5) × nature⌋, where nature is 1.1, 0.9 or 1
- IVs are 0 to 31, rolled at hatching. EVs come from vitamins (10 at a time), feathers (1 at a time) and power items (1 for every 5 floors climbed in World while held): 252 a stat, 510 in all.
- An Apricorn Ball thrown at a pick of three is spent and remembered (`ball`): 10 EVs in one stat, or 30 friendship for the Friend Ball. A World picnic gives each Pokémon of one party a small fixed friendship source. In a Battle fight or raid one transformation applies (Mega, Z-Move, Terastal, Dynamax with a held Dynamax Band); the player's pick is kept in `world.transforms`, else that order decides.
- A move known while 100 floors are climbed in World is mastered. Each mastered move a Pokémon knows adds 1% to its World team power, 3% at most.
- A species has four research tasks, shown only: met in World, raised to level 50, a mastered move, a shiny held.
- There are 25 natures. Five change nothing.
- An ability is rolled from the species' normal ones. An Ability Capsule swaps between them, and an Ability Patch gives the hidden one.
- A Bottle Cap raises one IV to 31. A Nature Mint changes the nature. A Tera Shard sets the type that the Pokémon's help uses.

## Levels

- A level costs `2 + level² ÷ 300` candies times the species' growth percentage, rounded down, at least 1 *(tune)*. Medium-fast is 100%: 2 at the start, 5 at 30, 10 at 50, 34 at 99; 30 to reach level 16, 106 to 36, and 1,249 to 100.
- The growth percentage is the species' experience at level 100 against medium-fast (`dex/species.json`): erratic 60, fast 80, medium-fast 100, medium-slow 106, slow 125, fluctuating 164.
- A Rare Candy (`true-rare-candy`) is one full level, and keeps the candy already fed. Exp. Candy is `rare-candy` in the code.
- More than 5 levels behind the party's best, it costs half, rounded up.
- WORLD experience and event companions move the same bar: 20 points are one candy.

## Friendship

From 0 to 255. A new Pokémon starts at its species' base friendship from the game data (most start at 70 or 50; a befriended Care visitor at 150). `economy.md` has the amounts. The nature sets what it likes best:

| Style | Natures that raise | Counts double |
|---|---|---|
| Presence | Attack, Speed | Focus, calm breaks, skills, and the work of HEAL, MINT, BASE and LINK |
| Comfort | Defense, Sp. Def | Petting, routines |
| Gifts | Sp. Atk | Berries |
| Balanced | Neutral | Half more from everything, rounded up |

## Evolution

Each of the games' conditions has one that can be met alone.

| In the games | Here |
|---|---|
| Level | The same level, and a Super Candy |
| Stone or item | That item |
| Trade | A Link Cord, holding the item if one is needed |
| Friendship | 220 or more, and a Super Candy |
| Day, dusk or night | Day 6:00 to 17:00, dusk 17:00 to 19:00, night the rest |
| Gender, a known move, a held item, the party (every Pokémon of that party, PC included), stats, nature | Checked at once, and a Super Candy (a gender evolution by item spends the item) |
| Special amounts | 400 Exp. Candy (Meltan), 999 Gimmighoul Coins (Gimmighoul) |
| Turning the device | Inkay: phone upside down for 1.5 seconds. Milcery with a Strawberry Sweet, by day: a full turn about the screen's axis within 5 seconds |
| Walking | 1,000 steps on the phone's counter, or a WORLD trip of 5 floors (Pawmo, Bramblin, Rellor) |
| A battle, a place or weather | A trial: reach a floor of a WORLD dungeon in that evolution's own region. The Pokémon's page names it |
| By chance (Wurmple) | Decided at hatching |

Inkay also needs level 30. Turning, walking, trials and Wurmple spend a Super Candy too, unless the trial spends something else.

One known gap: Hitmontop evolves by level, not by equal Attack and Defense.

## Rarity and hatching

- A line's rarity comes from the highest base stat total in it. 580 or more is Super Rare. The rest are ranked: the lowest 30% Common, the next 40% Uncommon, the top 30% Rare *(tune)*. The whole line shares it.
- Legendary, mythical, Ultra Beast and Paradox Pokémon are in no egg.
- A region holds every one of its species that is not special, at any evolution stage.
- The tables by session length and the pull toward missing species are in `economy.md`.
- **Shiny:** 1 in 128, times `1 + 0.5 × minutes ÷ 240` (at most 240), times the Shiny hunter help, plus `met since last shiny ÷ G` while a shiny copy is missing (`economy.md`, "Collecting"). A Task Egg counts as 15 minutes. A wild find in WORLD is rolled as 60 minutes plus the same growth when it is met, is drawn in that colour and joins in it.
- **Spotlight:** each day has one of the 18 types, in turn.

## Module regions

Six lists hold all 1,025 species once each. A test fails if one is missing or doubled, or if a rarity is empty. None checks that a line stays together. To change one, edit `tools/species/regions/`, then see the `game-assets` skill.

| Region | Starters | Character | Patrons |
|---|---|---|---|
| Plan | Unova, Paldea | Everyday routes, workers, thinkers | Uxie, Mesprit, Azelf |
| Care | Kanto, and Rowlet and Popplio | Soft Fairy, Grass, Water, Normal | Cresselia, Shaymin |
| Heal | Hoenn, Galar, and Litten | Fighting, Fire, Water, fast runners | Raikou, Entei, Suicune |
| Mint | Sinnoh | Steel, Rock, Ground, fossils, gems, hoarders | Diancie, Melmetal |
| Base | Johto | Kitchen, garden, hearth, closet, pets | Tapu Bulu, Ogerpon |
| Link | Kalos | Post birds, loyal dogs, pairs, singers | Latias, Latios |

## Help from the party

**PLAN's kinds of help**

| Kind | Types | Grows with | Does |
|---|---|---|---|
| Egg luck | Normal, Flying, Fairy | Speed | A chance that an egg is one rarity higher |
| Candy yield | Fighting, Rock, Ground, Steel | Attack | More candy |
| Super Candy chance | Psychic, Dragon, Ghost | Sp. Atk | Adds points to the chance |
| Item finder | Grass, Bug, Dark | Defense | Adds points to the chance |
| Shiny hunter | Electric, Ice | Sp. Def | Better shiny odds |
| Egg warmth | Water, Fire, Poison | HP | A chance of one more point on the egg meter |
| Poké | None: items and abilities only | - | More Poké |

- **A lead's type** gives up to 15%, by half its level and half the matching stat (250 is full), times up to 1.2 for friendship, and 1.1 or 0.9 for nature. A second type gives half.
- **A quarter** of that comes from each of the other five and from the buddy.
- **Held items** give the lead 4% (Amulet Coin 10%). Legendaries and mythicals hold items too. **Abilities** give 3% to 10%, times the friendship factor. Guts works on A tasks, Technician on sessions of 5 to 20 minutes.
- **Magic Guard** on the lead saves the egg of one failed session a week, if 5 minutes or more were done. It pays as a session of the minutes done.
- A Quick fill card that gives a task its time pays 1 candy, 10 Poké, 2 points and lead friendship, once for each task.
- A session cut short after 5 minutes or more pays candy for the minutes done, at the finished rate. No egg, Poké, points, berry or friendship.
- **A Mega Stone** held by the matching lead raises its Egg luck and Shiny hunter by a quarter for a focus session.
- Focus reads the lead chosen when the session starts. Tasks read the lead when the reward is paid, after the 10-second undo.

**The other modules' kinds of help** depend on type, level and friendship, not on stats, items or abilities.

| Module | Kinds and types |
|---|---|
| CARE | Friendship gain (Normal, Fairy, Water) · Berry finder (Grass, Bug, Fighting) · Visitor luck (Flying, Psychic, Ghost) |
| HEAL | Friendship gain (Fighting, Normal, Fire, Electric, Flying, Dragon) · Berry finder (Water, Grass, Ground, Ice, Bug, Fairy) |
| MINT | Candy finder (Steel, Rock, Ground, Normal, Electric, Psychic) · Friendship gain (Ghost, Dark, Poison, Fire, Fairy, Dragon) |
| BASE | Candy finder (Grass, Normal, Bug, Ground, Fire, Water) · Friendship gain (Fairy, Flying, Ice, Electric, Psychic, Ghost) |
| LINK | Candy finder (Normal, Flying, Water, Grass, Bug, Ground) · Friendship gain (Fairy, Fighting, Electric, Psychic, Fire, Dragon) |

**Guardians** give 10% in the kind of their first type and 5% in that of their second, times `1 + (level - 1) ÷ 99`. At most 15% in one kind. In PLAN, five have a kind of their own: Uxie Super Candy chance, Mesprit and Celebi Egg warmth, Azelf Candy yield, Jirachi Egg luck.

## Trainer rank

| Rank | Points | Opens | A typical day |
|---|---|---|---|
| Rookie | 0 | Tasks, focus, buddy, party, PC, Pokédex, Bag, candy, Poké | 1 |
| Apprentice | 50 | Evolution, mini-quests | 2 |
| Trainer | 150 | Held items, the party help page, Quests | 5 |
| Ace | 325 | Mints, caps, capsules, Tera Shards; stats and the IV judge | 11 |
| Veteran | 650 | Guardians and legendary quests | 22 |
| Expert, Elite, Champion, Master, Legend | 1,150 · 1,900 · 3,000 · 5,000 · 9,000 | Harder quests at Elite and Master | |

Items drop and help counts before the rank that shows them. The Guardian page also opens as soon as one is owned.

## Quests

| Quest | Asks | Opens at |
|---|---|---|
| Uxie | 15 focus sessions, notes on 5 days (any day something is written in a note, new or old, or a quiz is finished) | Veteran |
| Mesprit | A routine or repeating task on 21 days, 21 active days | Veteran |
| Azelf | 10 Deep Focus sessions, or 30 things outside PLAN; 10 bigger things; 7 active days | Veteran |
| Other legendaries | 5, 8 or 12 Deep Focus sessions, or three times as many things outside PLAN; 8, 15 or 25 bigger things; 14, 21 or 30 active days | Veteran, Elite or Master, with 50, 60 or 70% of its region caught |
| Mythicals | 45 active days; 120 things in any module; 1,200 focus minutes, or 120 things outside PLAN | Trainer |

- The strength of the Pokémon chooses among the three sizes.
- For "or" lines, one module that suits the Pokémon counts double.
- A bigger thing is a B or A task, or any action outside PLAN that is not a quick one (a workout, a chore, a calm break, a skill, upkeep, a MINT check or review, a memory, a follow-up and the like).
- Legendaries that WORLD gives have no quest here.

## Days and small rules

- The day turns at 4:00.
- One missed day a week does not break the run of days. A run is history: Home shows active days, which never fall.
- **Rest days:** up to 14 a month. Every module's reminders are quiet, except medicine reminders. Repeating tasks and routines do not skip.
- **Lifetime marks** (`LifetimeMarks`): 30, 100, 250, 500 and 1,000 active days, every 100 species caught and each completed module region give one fixed item, once (`AppData.marksPaid`). Checked on each tick, so past progress pays when the app opens. Restore and import never pay again.
- **Pokémon history:** `originalNature` (set at creation) and `evolutions` (species before and after, with the time) live on the Pokémon.
- **Weekly bonus:** every fixed repeat day of a task done inside its week pays 10 candy a day, at most 100 a week (`WeeklyBonus`, paid when the last undo window closes).
- **Mini-quests:** three a day, one reroll. They come first from the player's own records, at most one from each module (a Plan task due, a Care routine, a drink in Heal, a Mint bill or balance check, a Base chore, a Link to do), and tick themselves when that action is done. They are picked once a day. General tips from a pool of about 30 fill the rest and are ticked on trust; the reroll changes only those.
- **A Pokémon's page:** the portrait looks Happy after a feed and Joyous after a level up or a form change, then returns to Normal. The "Met at" line names the module in brackets.
- **Level up** says when a saved WORLD team is now ready to clear every floor of a place already visited.
- **Hidden modules:** Settings offers "Mute <module> reminders"; showing the module again brings them back.
- **Reward messages** of CARE, HEAL, MINT, BASE and LINK add the progress to the module's next Pokémon.
- **In-game trade:** paying a MINT bill, card payment or instalment, dated today, brings one free trade offer to accept or decline. A bill's occurrence is its due day, an instalment is its number on its plan, and a card without plans is its cycle. Each is claimed once, one import of an AI answer offers at most one, at most 5 offers wait and they never expire. MINT has no egg meter.
- **Outbreaks:** a rare action in any module brings a pick of three Pokémon of its region (`economy.md`, "Everywhere"). The shiny odds are the outbreak's rolls times the Shiny hunter help of that module's party. Each action pays one once, at most 5 wait in each module, and a waiting one is never dropped.

## What there is to collect

| Collection | Complete with |
|---|---|
| Pokédex | Every species |
| Forms | Every form, normal and shiny, except battle and boss forms. Mega and item forms count while the item is held, and stay counted. A held form shows on the Pokémon. Arceus shows a Plate's look and Silvally a memory's, Burmy takes its cloak from the last WORLD place it was sent to, Mothim has one look |
| Shiny | A shiny of each species |

The full collection is one ordinary and one shiny copy of each, each a separate Pokémon (`pokelife/FEATURES/POKEMON_ECOSYSTEM.md`, "The goal of collecting").
| Cosmetic looks | A side collection of what is owned now |

## Ideas

- **Perfect builds** as a collection of their own: 31 IVs, a full EV spread, a fitting nature and ability.
- **Lures:** the item drops, but focus offers no way to use one and nothing makes one from berries. They are to work everywhere (REP-171).
- Secret Base scenes with a photo mode, contests and seasonal days. See the ideas in `pokelife/FEATURES/POKEMON_ECOSYSTEM.md`.
