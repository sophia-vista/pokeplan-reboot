# Pokémon in PokéLife

## Purpose

One Pokémon world runs under every module. Doing something in real life finds, feeds and grows the same Pokémon, whichever module it happened in. This file holds the rules they share. A module's own file holds what is special to it, `../MODULES/WORLD.md` holds the adventure, `../../design.md` holds the formulas, and `../../economy.md` holds the amounts.

## Rules

### The goal of collecting

**One copy of every unique form, ordinary and shiny, each a separate Pokémon.** A shiny is its own Pokémon, never an ordinary one changed into a shiny. Every one of them must be possible to get. The odds that bring them are built (below). The special Pokémon have ways of their own (below).

- **What needs a copy of its own:** every species, so each evolution stage; regional forms; lasting other forms, such as Lycanroc's, Rotom's or male and female forms that look different; Mega and Gigantamax forms; and cosmetic looks, such as Unown's letters.
- **The met count.** Each species keeps two counts: every one ever met, and those met since its last shiny. One is added for each Pokémon that joins, never for an option not chosen. A shiny resets the second count. Release, evolving, undo and restore never lower them, and neither is shown. An older save is seeded once from the Pokémon owned, with at least 1 for each species caught.
- **A growing shiny chance.** While a shiny copy of a species is still missing, its chance is the usual one plus `met since last shiny ÷ G`, never over 100%. G is Common 26, Uncommon 17, Rare 7, Super Rare 3 *(tune)*. With no shiny copy missing it is the usual chance. A wild find in WORLD has the same growth, a regional form while that shiny form is missing. Special Pokémon have no growth here (see "Special Pokémon").
- **Missing means** fewer copies owned than the collection needs: one for each form and look a find can give, and one more for each Mega, Gigantamax and held-item form. Alcremie's shinies count once for each sweet. Female Frillish, Jellicent and Pyroar need a copy of their own. Any form of Rotom counts toward its appliance copies. Scatterbug's and Spewpa's patterns and Arceus's and Silvally's types do not count.
- **Any evolution stage can be found,** not only the first. Each species is in its region at its line's rarity, weighted first stage 1, second 0.5, third 0.35 *(tune)*.
- **Still missing something:** a species with an ordinary or a shiny copy missing is 12 times as likely as one with none *(tune)*. Its forms and looks come missing first, ordinary before shiny. A costume or rare form is as likely as any other.
- **A shiny Lure,** rare, triples the shiny chance in its scope.
- **Pace:** 95% of the shiny collection in 1.8 to 2.2 years of full use (six modules, 5 finds a day each). `./gradlew :plan-core:simulateCollection` checks it: 2.2 years. New Pokémon arrive about yearly, so the pace is not longer.

### What always holds

1. **One collection.** Every Pokémon exists once. Parties, teams and helpers point to it and never copy it.
2. **One Bag, shared Poké and Battle Points, one reward history.** Regional upgrade money stays local. Pay new milestones on crossing them. A fully grown Pelago still offers a Z-Crystal choice each 72nd settled hour with an occupied cave.
3. **One action pays once.** Undo, edit, restore and import never pay a second time.
4. **Nothing is lost.** No decay, expiry, hunger, attendance pressure or lost Pokémon. The one exception is a failed focus session, which loses that egg.
5. **Rewards read that something happened, never what it says.** See "Privacy".
6. **It works offline.** The phone decides every reward. Nothing costs real money.
7. **Useful without Pokémon.** No useful feature waits for a rank, a party or Poké.
8. **Easy to fill, hard to perfect.** Pokédexes fill easily. High IVs and the right nature stay hard, and nothing makes them easier to make up for. Shinies stay special, but come within reach over the years.
9. **Real art only.** A way of finding Pokémon that has no usable game art is changed, not drawn.

### What every module promises

PLAN, CARE, HEAL, MINT, BASE and LINK are equal: the same day, the same weights and the same way of finding Pokémon. PLAN is not a special case. GEAR gives no Pokémon, and WORLD works its own way.

- **An active day** is a day with any paid action in any life module. A task counts for the day it was ticked. An imported statement does not count.
- **The game's day turns at 4:00.** A record keeps the date its owner gave it.
- **Every action has a weight:** quick, done or rare, worth 2, 4 or 6 trainer points *(tune)*. PLAN's tasks and focus keep a finer scale.
- **A rare action pays better, not just more.** An example is MINT's mass outbreak, a choice of three better Pokémon with extra shiny chances, caught at once.
- **No limit on how often an action pays.** What limits a reward: it is real, it pays once, and it meets a small minimum (such as ten minutes for a workout).
- **No reward reads attendance:** not a streak, a run of days, the time of day, or being first that day. A total of active days with no deadline is allowed, and so is a count inside one calendar week with nothing carried over.
- **A plain record pays a small flat reward once,** for being created. Imports, edits and quantity changes do not.
- **Rewards can be turned off for each module.** Off means nothing is paid, then or later. Hiding a module is different: it keeps its rewards and reminders.
- **The first real record of a module** gives one Pokémon, once. It joins that module's party as its lead.
- **Where a new Pokémon goes:** the party of the module that found it, or the PC when that party is full.
- **A normal active day finds about five Pokémon** in each module the player uses. The modules give a similar amount without being alike.
- An action belongs to one module. A BASE chore shown in PLAN is paid by BASE only.

### Finding Pokémon: one way for each feature

Each feature of a life module finds Pokémon in its own way, taken from the games. A design note with the owner sets the loop, the pace and the scene before each one is built.

| Module | Feature | Way | State |
|---|---|---|---|
| WORLD | Rescue Base | **Recruits:** starters and Mystery Dungeon partners, met by playing that game, with no real-life event. Rules in `../MODULES/RESCUE_BASE.md` | Built |
| WORLD | Guild Expedition | **Recruits:** an Explorers partner for the first clear of each dungeon. Rules in `../MODULES/DEEP_DIVE.md` | Built |
| WORLD | Kanto's Safari Zone | **Egg:** a well-kept home leaves one per 10 active minutes, at most 6 a day for the park, of its line's first stage, shiny 1 in 512. Rules in `../MODULES/REGION_GAMES.md` | Built |
| PLAN | Focus sessions | Focus Egg | Built |
| PLAN | Tasks | Task Egg | Built |
| PLAN | One-off events and countdowns | **Mystery Gift**, waiting until opened. Repeating ones, days since and phone-calendar events give none | Built |
| PLAN | Notes | **Unown:** writing in a note on 7 different days brings one, with a letter not yet held, until all 28 are | Built |
| CARE | Routines | **Honey Tree:** honey is spread, and a Pokémon is there later | Built |
| CARE | Calm breaks and skills | **Hot spring:** a Pokémon strolls in and joins after a few breaks | Built |
| CARE | Writing | **Dream World:** befriend a dreaming Pokémon | Built |
| HEAL | Workouts | **Poké Radar:** the grass rustles, pick one of three | Built |
| HEAL | Steps | **Safari Zone:** every 20,000 steps (ten 2,000-step payments), one appears along the walk; pick one of three | Built |
| HEAL | Sleep | **Pokémon Sleep:** every third logged night, one gathers by the bed; pick one of three. Each night counts once, and only a night of the last week | Built |
| HEAL | Water | **Fishing rod:** the day's first drink casts the line; on the third such day something bites 10 to 60 minutes later | Built |
| HEAL | Health records and medicines | **Pokémon Center:** every fifth new record or dose (taken or skipped, at most 5 a day) the nurse hands over an egg that hatches 10 to 60 minutes later | Built |
| MINT | Logging a record | **Gimmighoul coins:** enough coins bring a Pokémon | Built |
| MINT | Balance check, weekly review, a savings target reached | **Mass outbreak:** pick one of three | Built |
| PLAN | A task of tier 4 or more | **Mass outbreak** | Built |
| CARE | The weekly rhythm | **Mass outbreak** | Built |
| HEAL | A workout, step or strength goal reached, once a week each | **Mass outbreak** | Built |
| BASE | Upkeep, on top of the Rotom step | **Mass outbreak** | Built |
| LINK | A follow-up made a week or more before it is finished | **Mass outbreak** | Built |
| MINT | Paying a bill, a card payment or an instalment | **In-game trade:** a trader offers one Pokémon of MINT's region, free, to accept or decline. One offer for each paid occurrence, at most one for each import, at most 5 waiting, not multiplied by pace | Built |
| BASE | Chores | **Secret Base visitor** | Built |
| BASE | Upkeep | **Rotom:** every third upkeep, Rotom comes out of an appliance, in a form not yet held while one is left | Built |
| BASE | Stock and items | **Rock digging:** every fourth day on which shopping is put away digs up a fossil, one not yet held while one is left. It is revived in WORLD | Built |
| BASE | Recipes | **Pokéblocks:** every third cook (a recipe counts once a day) a Pokémon of BASE's region is drawn, and can be met 10 to 60 minutes later | Built |
| LINK | Memories | **Pokémon Snap:** photograph three, keep one | Built |
| LINK | People | **Friend Safari** | Built |
| LINK | Finished follow-ups | **Delibird mail** | Built |

Every way has one of three shapes: *fill* (enough actions and a Pokémon is there), *wait* (it comes a little later) or *pick* (choose one of three). A waiting Pokémon never expires. At most five wait in one module, and progress beyond that is kept. One import brings at most one Pokémon, however many rows it has.

**Outbreaks.** Each action pays one once: undo, edit, restore, repeat and import never give a second. Rewards off give none. Only an opaque id and a kind leave the module. Shiny odds rise with the Shiny Charm and the party's shiny help, within the usual caps. At most 5 wait in each module; then no more is made, and a waiting one is never dropped.

**Pace.** An ordinary active day finds about five Pokémon in each module (owner, 24 December 2026), with no daily limit. So an action counts more than once towards its module's ways and meters *(tune)*: PLAN tasks 5/3, CARE 4, HEAL 5/2, MINT 6, BASE 9, LINK 9. Focus Eggs, Mystery Gift, Unown, rock digging, outbreaks and imports are not multiplied. The thresholds above are counted after it.

Every feature above now has its own way. PLAN's Task Egg and LINK's Delibird mail still count on the older egg meter (`../../economy.md`). An egg already waiting always hatches.

**A new feature** follows the same pattern: choose a moment from the games with real art, one of the three shapes, and an action that is real and pays once.

### Apricorn Balls

A player who holds an Apricorn Ball may throw it at any pick of three (a module's found scene, or a mass outbreak). It is spent, the Pokémon remembers it, and its page names it. A trade is not a pick. A plain catch costs nothing, as before. Each Ball does one small thing on arrival *(tune)*:

| Ball | Apricorn | Gives |
|---|---|---|
| Level | Red | 10 Attack EVs |
| Lure | Blue | 10 Special Defense EVs |
| Moon | Yellow | 10 Special Attack EVs |
| Friend | Green | 30 friendship |
| Love | Pink | 10 HP EVs |
| Fast | White | 10 Speed EVs |
| Heavy | Black | 10 Defense EVs |

Crafting is in `../MODULES/WORLD.md`, "Extras".

### One Pokémon, one place

A Pokémon is in exactly one place. Putting it somewhere takes it out of where it was.

| Place | Size | What it does |
|---|---|---|
| **Buddy** | One for the whole app | The face of Home and the launcher, and the companion in WORLD's story. Helps every module a little |
| **Module party** | One lead and five, for each of the six life modules | Helps rewards of its own module only |
| **Guardian** | One for each of the six life modules | A legendary or mythical that helps that module |
| **WORLD team** | Set by WORLD | Goes on trips. Cannot be moved while away |
| **Person's team** (LINK) | Up to six for a person | Kept with that person. Helps no rewards. The player's own page shows LINK's party, not a second team |
| **GEAR helper** | One for a tool | Decoration only |
| **PC** | No limit | Every Pokémon with no other place |

- Leaving a place sends a Pokémon to the PC. It never releases it. A party never fills or changes by itself.
- A Pokémon that goes along to a PLAN event stays in PLAN's party.
- An old save with a Pokémon in two places is settled once, keeping the first of: Guardian, WORLD team, buddy, party, helper.

### Buddy, party and Guardians

- **Party help stays in its module.** The lead gives most, and each of the other five adds a quarter of its type's strength. One kind of help is capped at 25%, and the total and its parts are shown.
- **The buddy** adds the help of its type at that same quarter in every module. It has a 3% chance *(tune)* to find one extra berry when something pays. It can be swapped at any time. It is never required and has no care meter.
- **A Guardian** adds its own help on top of the cap, up to 15%, more as it levels.
- Help never makes high IVs or a wanted nature more likely. It may raise shiny and egg luck, inside the cap. What was fixed when a focus session began does not change with the party.
- **Any Pokémon can be the buddy,** legendary and mythical ones included.
- An empty party costs nothing but its help.
- **The buddy appears** on Home, in the launcher and in WORLD's story. Module pages show their own lead. Outside WORLD it never speaks unasked, and never comments on health, money or anything private.

### Growing a Pokémon

- Each Pokémon has its own species, form, level (1 to 100), nature, ability, gender, IVs, EVs, moves, held item, friendship, shininess, nickname and origin.
- **Candy** levels and evolves. The everyday one is called **Exp. Candy**. A true **Rare Candy**, worth one full level, comes from rare actions, WORLD, lifetime marks, and shops at a high price: one with each Pokémon caught from a great outbreak, 2% of silver and 6% of gold treasure boxes, and 400 Poké at the Poké Mart *(tune)*. It keeps the candy already fed towards the next level. **Super Candy** evolves. The price of a level follows the species' growth rate in the games, against medium-fast (fast 80%, medium-slow 106%, slow 125%, and so on). A Pokémon far behind the party's best needs half the candy. Feeding can be undone if nothing else changed since.
- **Levelling up shows what it gave.** The level-up sheet stays open with the new level, the stats that rose and any new move, and offers the next level, Undo and, when a form is ready, Evolve. Undo takes back the last feed only, and no bar covers the page's keys.
- **Level up many at once** (owner, 28 December 2026). A **Level up** key in PC boxes opens a page with every Pokémon, and one in Party opens it with that party chosen. The Pokémon tab's own list gets no row for it (owner).
  - Tap Pokémon to choose them, or choose everyone from one level to another, the Plan party, or all that are shown. Search, sorting and filters are the PC's.
  - One level is set for all. Each chosen one shows its candies, and the foot shows the total beside what is owned: what is left after, or how many are short. **Party best** and **Most I can** set the level.
  - The price is the ordinary one, party first, so the others get the half price as soon as the party's best has risen.
  - All of them rise and the shown candies are spent in one step, or nothing changes. One already at the level is left alone, never lowered. No one evolves by itself.
  - After it: who rose, who is ready to evolve (a tap opens its page), and Undo for the whole group, if none of them changed since.
- **WORLD trips** give experience to each Pokémon on the team, in full and not shared out. One that joins later gets none for floors already climbed. This is separate from WORLD's own rank.
- **Friendship** never falls. A new Pokémon starts at its species' base friendship in the games; one already owned keeps what it has.
- **Evolution** keeps the same Pokémon, with its level, name and history. When a form is ready, Evolve is the page's gold main key; with only one form it asks straight away. It asks first and can be stopped with nothing used. An Everstone prevents it. Every evolution can be reached alone and offline: trades use a Link Cord, and special conditions are met with the phone, the party, an item or a trial in WORLD.
- **The evolution scene** plays full screen in a Mystery Dungeon Friend Area that fits the first type of the Pokémon before evolving, zoomed in on open ground, the words in a plain band below. Only one Pokémon is on screen: the old and new shapes flicker, then the new one stands there (owner: not side by side). An egg sits in the hatchling's place from the start (owner).
- **Moves:** four at a time, chosen freely from what the Pokémon could know. WORLD's team power is the only thing that reads them.
- No breeding, no player-versus-player battles, and no EV training plans.
- **Feathers:** Health, Muscle, Resist, Genius, Clever and Swift Feather give 1 EV in one stat when used. They are found in WORLD, on 4% of cleared Exploration floors *(tune)*.
- **Power items:** the six power items are held. A holder gains 1 EV in the item's stat for every 5 floors climbed in WORLD *(tune)*, inside the usual EV limits. The Kecleon Shop always sells them.
- **Move mastery:** a move known while 100 floors are climbed in WORLD *(tune)* gets a star. Each starred move a Pokémon knows adds 1% to its WORLD team power, 3% at most. The count is kept if the move is changed.
- **Research:** a few tasks for each species, shown for display only and never paid: meet one in WORLD, raise one to level 50, master a move with one, have a shiny one. They are worked out from what is already kept.
- Floors climbed means the trips that give experience, so Gather hauls and Battle fights count too. Floors climbed before this rule count for nothing.
- **Weekly bonus:** a task repeating on fixed days (weekly on two or more days, or every day) pays 10 Exp. Candy for each of those days once all of one week's are done in that week. At most 100 a week over all tasks, once per task per week. A skipped date is not asked for. Repeats counted from the day finished pay nothing. Nothing is said about a week missed, and nothing is taken back.

### Eggs and new Pokémon

- An egg hatches once, at once, into one Pokémon. Its result is fixed when it is made.
- **Shiny:** 1 in 128 for an egg, a little better after a long focus session, and growing while one is missing (see "The goal of collecting"). A wild find in WORLD has its colour from the moment it is met, at the 60-minute egg odds, and joins in that colour. Special Pokémon have their own chance (see "Special Pokémon"). A passing Pokémon that joins nothing (the start-up Eevee, a Rescue Base foe, a wild one in Gate Run) is shiny 1 in 512, for looks only (owner, 27 December 2026).
- **Legendary, mythical, Ultra Beast and Paradox Pokémon never come from an ordinary egg or find.** Each has a way of its own, or needs a special Lure (see "Special Pokémon" and "Lures").
- Every way of finding has its own scene, or says so in words with Reduce motion.
- The origin of a Pokémon is kept and shown on its page.

### Forms

- **Regional forms** come from their own region in WORLD. A find keeps its form when it joins.
- **Forms that need an item** show while the Pokémon holds it. **Mega** forms use their stone. Exclude Mega Zygarde from awards, sales and effects until it has real art. **Gigantamax** forms use the Dynamax Band. Dusty Bowl floor 9 unlocks additional Bands from Galar and the Battle Shop.
- **Arceus and Silvally change their look with a held item:** a Plate for Arceus, a memory for Silvally. Taking it away brings back the look the Pokémon had. Both come from WORLD treasure boxes and the Kecleon Shop.
- **Burmy takes its cloak from the last WORLD place it was sent to:** Sandy in mountains, caves and deserts, Trash in buildings (battle teams count), Plant anywhere else. **Mothim has one look.**
- Pokémon already owned keep the look they have.
- **Forms with no item** (a size, a plumage, a colour) are rolled when a Pokémon hatches. Costumes and event forms roll like any other, missing ones first.
- **Battle, ride, totem and boss forms** cannot be collected. Eternal Floette, original-colour Magearna, Dada Zarude and Bloodmoon Ursaluna count as boss forms. They show faded and never count.
- Every other form has a way to be found, and none is out of reach.
- **Cosmetic looks** (Unown's letters, Vivillon's patterns) are a side collection counted from what is owned now. They never count toward completing the Pokédex, but they are part of the full collection.

### Pokédex and regions

- One National Pokédex tracks *seen* and *caught*. Caught is permanent, even after a transfer.
- **Six module regions share out the whole National Pokédex.** Every species is in exactly one, and an evolution line is never split. Each has its starters, about 65 to 75 lines to hatch, two of the rarest lines, and its patrons at the end. Every region is open from the first day.
- Legendaries count toward a region, so a complete region needs their ways. Each is marked with its way.
- An entry says where a species is found. It never reads the save to say so.
- The games' own regions belong to WORLD.
- **The Pokédex page** opens with three bars: every Pokémon, every form, every shiny form. Below is a grid of all entries, a grey shape for one not caught, each with two small marks for normal and shiny. **Region** in the header narrows it.
- The buddy does not stand on the Pokémon tab. The tab keeps its short menu list (Pokédex, Party, PC boxes, Bag, Poké Mart and Special Pokémon).
- **A Pokémon's own page** follows the summary page of the fan games: everything on one scrolling page of Mystery Dungeon windows, light or dark with the app's theme. From the top: its portrait and sprite with level, type, progress to the next level and place; growth (experience to the next level, candies, friendship, what evolving still needs, the evolution line with a line when one is ready); about it (dex number, species, gender, shiny, nature with the stats it raises and lowers, ability, how and when it was met); the six stats and its best one; its moves in their type colours; how it helps (role, held item, what it adds as buddy or in a party). Honours and every action are under Menu. **Level up**, **Use item** and **Evolve** stay at the bottom.
- What a Pokémon was born with (0 to 31 for each stat) shows as one word. A tap shows the numbers.

### The PC and extra Pokémon

- Duplicates are normal. A duplicate is never removed or changed into candy by itself.
- **Transfer** turns an extra Pokémon into candy and Poké. It is refused for the buddy, a lead, the last of PLAN's party, and any legendary or mythical. It warns before a shiny or perfect one. A Pokémon that joined from a game pays a quarter *(tune)*.
- **Spares:** the PC can highlight copies beyond the best one, or only where the whole evolution line is owned. The best copy (level, then IVs, then the first caught), a starred, shiny or item-holding one, and the only female of a line that needs one are never spares.
- Several can be chosen and transferred together, held to confirm, after showing exactly what arrives.
- **Transfers are counted:** how many, where those Pokémon came from, and the candy and Poké they paid, by day for the last 90 days and by month for good. Me, Stats shows the total and the day counting began; the export holds the rest. Earlier transfers are never guessed. It holds no name or species, pays nothing and changes no rule.
- The PC shows Pokémon with no other place. **Show all Pokémon** lists every one with its place.

### Bag, items and Poké

- **A held item is equipment.** It is never used up, broken or lost, whatever it does. A Pokémon holds one, legendaries and mythicals included, and a Guardian too. Its effect counts as for any Pokémon, under the same caps. An item used for an evolution, a candy, a berry or a vitamin is used up once.
- **Every item says where it comes from.** Anything needed to progress or evolve has a sure way to get it, not only luck.
- **Two shops:** the **Poké Mart** in Pokémon sells candy and berries. The **Kecleon Shop** in WORLD sells what makes one Pokémon special. Nothing runs out for good, and there is no countdown.
- What grows a single Pokémon is cheap, because a player keeps many. Permanent WORLD upgrades keep their price.
- Buying either happens fully or not at all. A full stack turns the rest into Poké.
- Selling items is never needed.

### Lures

Built. Numbers are starting values *(tune)*. Lures work everywhere, not only in Focus.

| Lure | Common | Rare (guaranteed) |
|---|---|---|
| **Type** (18) | the type is 3 times as likely | every find has the type |
| **Rarity** | Super Lure: Rare and Super Rare weigh 3 times as much | Rarity Max Lure: 90% Rare, 10% Super Rare |
| **Region** (the six module regions) | 3 in 4 finds come from it | every find does |
| **Shiny** | none | the shiny chance is 3 times as high |
| **Special** | none | each find has a 5% chance to be a legendary of that region (not mythical, not one of WORLD's) |

- **Length:** 10 finds. A pick of three is one find. Days without the app cost nothing.
- **Scope:** one feature (a method, Focus, task eggs, outbreaks), one module or the whole app. It bends the roll, so it is used when the find is made, not when it is met. The shiny boost stays with a waiting find.
- **Overlap:** one of each kind per scope. When scopes overlap, the narrowest one of a kind works and only that one is used up.
- **No match for a guarantee:** rarity gives way first (to the nearest rarity, lower first), then region, never type. A Lure that could not hold is not used. The setup says so beforehand. A pick of three under a Type Max Lure may draw from other module regions to fill all three.
- **Special Lure:** the 5% is per find, not per choice. A legendary not owned yet comes first. With a Type Max Lure it must have that type; where none does, the Special Lure keeps its use.
- **Shiny Lure:** triples the whole shiny chance, growth included, up to certain.
- **Not affected:** WORLD floors, Unown, Rotom, fossils, in-game trades, the Friend Safari, visitors and the first egg.
- **Set from the Bag.** Each module's Today shows the Lures at work there.

| Source | Gives |
|---|---|
| Task drops | each type Lure at weight 1, Super Lure 1, each region Lure 0.25 |
| Module drops | one type Lure at weight 1: Care Fairy, Heal Water, Mint Steel, Base Normal, Link Flying |
| WORLD Farm, level 2 | type Lures, as before |
| Kecleon, daily shelf and permanent stock | type Lure 400 Poké, Super Lure and region Lures 600. Rare Lures cost 2,000 Poké in permanent stock |
| Great outbreak claimed | 8% a Max Lure, 2% Shiny Lure, 1% Special Lure |
| Gold treasure box | 4% a Max Lure, 1% Shiny Lure, 0.5% Special Lure |
| Sure ones, once each | a module region half caught: 1 Shiny Lure. All caught: 1 Shiny and 1 Special Lure |

### Special Pokémon

Built. Legendary, mythical, Ultra Beast and Paradox Pokémon each come by one way of their own, taken from the games. A special Lure is one more chance at some (see "Lures"). All numbers are *(tune)*. Every way finishes inside about 18 months for six modules in use, except WORLD quests and Guardians: their shiny ones are a long hunt of about 3.4 years.

**A find** is one Pokémon a life module brings by its own actions: an egg, a method opening or an outbreak. Rewards off gives none, and one import gives at most one.

| Way | How it works | For |
|---|---|---|
| **WORLD quests and Guardians** | As in `../MODULES/WORLD.md`, and again every 5 more clears | The 29 WORLD legendaries, Galar's birds among them |
| **Roamers** | One roams at a time, in one module in use. 10 finds there make a sighting, then it moves to another module. 4 sightings: it waits | Raikou, Entei, Suicune, Latias, Latios, Cresselia, Tornadus, Thundurus |
| **Sealed ruins** | One ruin is chosen, the Regi chamber at first. 6 seals of 30 finds, shared evenly by the modules in use. All open: choose one of that ruin, and it seals again | The five Regis, the four Tapu, the four Treasures of Ruin |
| **Complete the set** | Every member met once brings the master, and again each time every member has been met once more | Regigigas, Landorus, Enamorus, Keldeo, Calyrex, Phione (Manaphy and Ditto), Pecharunt |
| **Max Lair** | A WORLD trip of 24 hours for all free teams, power 300. It ends with a choice of 3, and opens again after 7 days | Uxie, Mesprit, Azelf, Cobalion, Terrakion, Virizion, Okidogi, Munkidori, Fezandipiti |
| **Key items** | 160 finds in a module bring the item, using it opens the meeting and spends it | Heatran and Ogerpon (BASE), Deoxys (PLAN), Manaphy (LINK), Genesect and Diancie (MINT), Glastrier and Spectrier (HEAL) |
| **WORLD invitations** | After an episode, one invitation every 7 days, and the player chooses whom to visit | Hoopa, Victini, Celebi, Jirachi, Marshadow, Shaymin, Darkrai |
| **Ultra Wormholes** | 250 finds open one. It waits, and the player chooses any of the ten | Ultra Beasts |
| **Past** | 4 points, then a choice of 3. A point for each new LINK memory paid and for the first On this day memory opened on a day | Ancient Paradox Pokémon |
| **Future** | 4 points, then a choice of 3. A point for each one-off event or countdown saved ahead and reached, and each follow-up made a week ahead and finished | Future Paradox Pokémon |
| **Mystery Gift** | Every 8th Mystery Gift: choose one of the five | Volcanion, Magearna, Zeraora, Zarude, Meltan |
| **WORLD event** | Each Master contest ribbon a Pokémon wins | Meloetta |
| **Big milestones** | First at 75% of the module region's ordinary species caught, then every 150 finds there | Cosmog (CARE), Type: Null (MINT), Kubfu (HEAL) |
| **Evolution** | A shiny comes from a shiny | Cosmoem, Silvally, Urshifu, Naganadel, Melmetal |

- **WORLD places:** after its Guardian, every 10th clear of Ultra Megalopolis opens a wormhole choice, and every 10th clear of Area Zero a choice of 3 Paradox Pokémon.
- **A special meeting** is shiny with chance `2% + 8% × times met since the last shiny`, so the 14th is certain. **WORLD quests and Guardians are rarer** (owner, 1 January 2027): 1% at first, 1% more for each meeting since the last shiny, and the 50th is certain. A shiny always joins. An ordinary one joins only if that species and form is not owned in ordinary colour. Any other meeting only raises the count.
- **Offers** put missing ordinary first, then missing shiny, then any.
- The module ways open at Trainer rank (feature "Special Pokémon"). WORLD's ways follow WORLD's own locks.
- The general quests are gone. A save with quests still loads, and Pokémon already earned stay.

### Trainer rank and quests

- Everything done in life modules earns trainer points. They are never spent and never fall.
- A rank only opens game extras, one step at a time.
- **Mini-quests:** three a day, one reroll, the same rewards for each and for all three. They come first from the player's own records, at most one from each module, the modules picked evenly by the day: a PLAN task due today or overdue, a CARE routine not yet done, HEAL's drink for the day, a MINT bill due or an account to check, a BASE chore due, a LINK follow-up due. A record quest ticks only when that action is done in its module, pays nothing extra to the module's own pay, and keeps its place for the day once picked. Fewer than three records are topped up with general tips, so there are always three. A hidden module gives none. A locked module, HEAL and MINT are named in general words only, never with a record's name.
- The **Special Pokémon** menu opens at Trainer rank.

### Privacy

Only an opaque id, the module, the kind of action and the time leave a module for a reward. These never do:

| Module | Never read for a reward |
|---|---|
| PLAN | Titles, notes, event text |
| CARE | Diary, journal, moods, urges, what was typed in a skill |
| HEAL | Body measures, food, readings, symptoms, medicines, sleep length. Steps are the one count that pays by amount |
| MINT | Amounts, balances, names, whether there is debt or income |
| BASE | Rooms, contents, quantities, notes |
| LINK | Names, contact details, how often anyone is contacted. Memory pay counts how many details are filled in, never what they say |
| GEAR | Readings and results |

If paying for something would need private details, it does not pay. Notifications, the launcher and WORLD never show what a record says.

## As built

**Small parts the rules above do not name**

- **PC:** sorting, and filters for shiny, starred and duplicates. **Pokédex:** search, and All, Caught or Not caught. The PC view (not the search) is remembered between visits (owner, 27 December 2026).
- **A Pokémon** can be renamed and starred.
- **Party perks** shows each kind of help a party gives, and which Pokémon it comes from.
- **Welcome back:** a card on Home after 7 days or more away, with a gift: 5 Exp. Candy and 2 berries. Kept (owner). It never says what was missed.
- **Rank up:** a card on Home that names the new rank and what it opens.

Checked in the code at 0.525.0.

- Every way in "Finding Pokémon" is built, for each feature of the six life modules.
- Each module's Today lists its waiting outbreaks, and the same popup handles them all.
- Upkeep logged without a schedule pays at most one outbreak a day. A follow-up handed to Plan counts as a Plan task there.
- A legendary or mythical can be a Guardian, a party member or the buddy, but not on a World team (`../MODULES/WORLD.md`). It holds items like any other Pokémon.
- A held form changes the picture, not the types or stats. Mega Zygarde has no art and keeps its own look.
- CARE's visitors also give Pokémon (`../MODULES/CARE.md`).
- **Each Pokémon keeps a history:** how and when it was met, each evolution with its date, and the nature it had at the start. Pokémon caught before this have no starting nature, and their earlier evolutions are not recorded. Its Ball is kept only when an Apricorn Ball was used.
- **Lifetime marks** are permanent and have no streaks or deadlines. Each gives one item, once, and past progress counts. They show with their ribbons on Me, under Stats. They pay whatever the module reward switches say, since they belong to no module.

| Mark | Item |
|---|---|
| 30 active days | Rare Candy |
| 100 active days | Lucky Egg |
| 250 active days | Nature Mint |
| 500 active days | Ability Capsule |
| 1,000 active days | Bottle Cap |
| Every 100 species caught, 100 to 1,000 | Rare Candy |
| Every species of a module region (Plan, Care, Heal, Mint, Base, Link) | Nature Mint |
- The economy is simulated for PLAN, HEAL's steps, the full collection and WORLD (`../ARCHITECTURE/TEST_STRATEGY.md`, "Simulations"). The other modules have only their finds a day measured (`../../module-parity-report.md`).
- A Pokémon's own page is one scrolling page of themed Mystery Dungeon windows. Level up, Use item and Evolve are at the foot; actions and Honours are under Menu.
- The Pokédex entry shows your Pokémon's special look.
- A Pokémon's portrait looks Happy after a feed and Joyous after a level up or a form change, then returns to Normal. The "Met at" line names the module in brackets.
- The level-up sheet says when a saved WORLD team is now ready to clear every floor of a place already visited.
- A hidden module offers **Mute <module> reminders**; showing the module again brings them back.
- The reward message of CARE, HEAL, MINT, BASE and LINK adds the progress to the module's next Pokémon.

## Ideas

- Limits already set for more activities (owner, 24 December 2026): one transformation in a battle, nothing that dies or must be watered daily, one friendship value and no second one, contests never read the player's body or fitness, no second battle engine (the owner excepted Paldea's and Galar's games on 26 December 2026, `../MODULES/REGION_GAMES.md`).

- New places for a module to open onto were dropped (owner, 25 December 2026).

**Where a new idea usually meets a rule:** one place for each Pokémon, one Bag, nothing expires, rewards never read contents, and real art. Bending one is allowed in a proposal that says which one and why.
