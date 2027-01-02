# Decision records: world-core

Moved here from code comments in the comment audit (21 November 2026). Each entry is a decision, rule or constraint that
the code alone does not show. Entries are grouped by source file; a line saying "Documented in" means the owning doc
already holds the rule and the entry only points to it.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/BattleIdentity.kt`

### BattleIdentity.VERSION

`BattleIdentity.VERSION` must be bumped whenever any of the battle identity numbers (move, ability or item percentages and the cap) changes, so a report can say which rule version it was computed under.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/Choices.kt`

### Choices.WAIT_MILLIS

`Choices.WAIT_MILLIS` is 12 hours, deliberately the same as the longest time away World counts (`WorldSim.MAX_AWAY_MILLIS`), so a choice cannot outlive the offline progress that raised it.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/Contests.kt`

### Contests.edge

A festival rival gets 2 hearts a season, up to 10, before the first turn. Without it, and with festival rivals as careless as Master ones, a full-condition Charizard won 40 of 40 festivals; now it wins 37 of 40 in season 1 and 34 of 40 in season 6.

### ContestShow.current

`ContestShow.current` is false for a show saved before the Emerald rules: it has no order and no standings, and its hearts were counted another way. Such a show is not converted. It is skipped, and replaced by the next one.

### Contests.bestSet

`Contests.bestSet` looks for the best pair first (a starter and its follower), because a combo is where most hearts are, then adds the strongest other move and one that shrugs off jams. Moves that cost a turn are left out: over five turns they earn less than they show.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/ContestMoves.kt`

### ContestEffect.worth

`ContestEffect.worth` is what a move earns on average, for the best set and for the rivals' choice. It differs from the hearts shown where those hearts depend on the order, the stars, the crowd or luck, and where the move costs later turns.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/ContestStage.kt`

### ContestRivals.WANDERS

`WANDERS` is how often a rival picks by chance: always at Normal, 85%, 70% and 60% at Master. The rivals' own moves are the game's, so this is the only number that sets how hard a rank is. It was tuned with 400 Pokémon at level 20 so that a player who reads the screen wins most Normal shows and about half of Master, and one who taps at random wins clearly less at every rank. The numbers are in `docs/pokelife/MODULES/CONTESTS.md`.

### ContestRivals.OPENING_STEP

A rival's hearts in the appeal round are its condition in Emerald in steps of 120, which gives 0 to 4. Emerald also weighs its sheen and scarf, which this app does not have.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/EvolutionTrialSites.kt`

### EvolutionTrialSites.WALK_FLOORS

`EvolutionTrialSites.WALK_FLOORS` is 5: a steps evolution (Pawmo, Bramblin, Rellor) also counts as walked when a team containing that Pokémon climbs this many floors of any dungeon in one trip, for phones that cannot count steps. The number is a starting value *(tune)*.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/FloorEvents.kt`

### FloorEvents.kindAt floor and index

In `FloorEvents.kindAt` and the matching `Choices.kindAt`, `floor` is the 1-based floor within the dungeon (floors below 2 never have an event) while `index` is the floor's position in the whole trip; the index feeds the seed (`WorldSim.eventSeed`) so a settle gives the same result however it is split.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/FloorPay.kt`

### FloorPay pays by time and rank

A floor used to pay by its height only, so floors of 30 minutes paid 3 to 8 times more an hour than floors of 4 hours and the first forest was the best place at every level (audit, 28 December 2026; the old best was 102.7 Poké an hour in Viridian Forest against 25.1 in Cerulean Cave for four Pokémon of level 50). `FloorPay.share` spreads the hour's worth over a dungeon's floors, so later floors still pay more than the first ones and a whole climb pays its time times the rank's rate.

### FloorPay.POKE_PER_HOUR

The rates keep a full set of strong teams near what the best place paid before, so nobody earns less by playing on, while the first forest falls to what its half hours are worth. 11, 14, 17, 21, 25 and 30 were tried first and paid about a third more a day at level 100 than the old best.

### FloorPay.BOXES_PER_HOUR

Treasure boxes follow time and a little rank, not the Poké rate. At the Poké rate, a player whose teams already work the hard places got three and a half times the boxes they got before. The owner chose to keep boxes, berries and stones near the old pace and let Poké be what a harder place pays more of (28 December 2026).

### FloorPay.VERSION

`FloorPay.VERSION` must be bumped whenever a rate, the XP share or the training pace changes.

### FloorPay.training

Pokémon experience is counted as the difference between two running totals, not rounded floor by floor, so a trip teaches the same however it is split between settlements.

### FindPace

Finds come by the time a team is out, not by floors. By floors, three visits a day in quick places brought over a hundred Pokémon a day, far more than anyone meets one by one (audit, 28 December 2026). The bonuses that used to add points of chance now add a share, in the same order of worth.

### Lookouts

A Lookout changes which Pokémon turns up, never how many, so it can be sold for Poké without bringing the flood of finds back.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/Missing.kt`

### Missing counts a find that waits as caught

A species waiting in Finds is left out of the missing ones when the next find is drawn, so two teams do not bring the same new species again and again. On the map it is left out as well, because the player already has it to meet.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/Missions.kt`

### Missions.available now parameter

`Missions.available` and `Missions.board` default `now` to `WorldData.lastSeenAt` (the settle time), because a quiet World would not have stored the current clock; screens pass the real clock so repeat periods are judged against it. A job is available when the board is open, the rank is reached, its dungeon is open, and a one-time job is neither done nor already taken.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/Notebook.kt`

### Notebook derivation

The research notebook of a layer is derived from data already saved and has no field of its own: the species its dungeons can show (wild tables plus the Pokémon its jobs rescue), each marked met via `WorldData.discovered` and owned via the collection.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/Outcomes.kt`

### Outcomes.VERSION

`Outcomes.VERSION` must be bumped whenever `CLEAR`, `RETREAT` or the recommended-power numbers change, so a report can say which rule it was settled under.

### Outcomes.CLEAR and RETREAT

0.7 and 0.35 since version 3, from 0.4 and 0.2 (audit, 28 December 2026). At 0.4 a team cleared the last dungeons at well under half the strength they ask, and nothing late in the game was ever hard.

### Outcomes.recommended

The power `Outcomes.recommended` asks for the top floor of a dungeon, by rank, is set close to (a bit under) what the Defeat jobs ask at Bronze, Gold and Platinum; the Normal value is never used to judge a floor because Normal-rank dungeons always clear, and exists only so the scale is complete.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/PmdStories.kt`

### Rescue and Explorers story source

The Mystery Dungeon arcs (`RescueStory`, `ExplorersStory`) have no separate script document: the chapter text in code is the source of the story. Rescue Team has six chapters ending at the Sky Tower; each chapter opens by rank and the number of this layer's dungeons cleared.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/ReportSummary.kt`

### ReportSummary

ReportSummary is what the teams brought back since the player last looked, built from the events of one or more settles. It is never saved: the shared reward log stays the one record. Rewards are split into three kinds so a chance is never read as a promise: every floor (Exploration XP, Poke), milestones (a fixed reward for reaching a floor the first time) and chance finds (berries, treasure, wild Pokemon). Berries and Poke are already in the Bag when it is shown; wild finds wait to be recruited.

### ReportSummary.trialsDone

Each entry of ReportSummary.trialsDone is a string of the form `name:evolves into`, so the report can show both the Pokemon and the evolution the trial unlocked.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/TeamAdvice.kt`

### TeamAdvice.POOR_MATCH_PERCENT

A team counts as a poor match for a dungeon when fewer than 33 percent of its members have a type the dungeon favours: one of three members is enough, one of four is not. Poor matches only trigger a warning; the expedition formula is untouched.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/WorldData.kt`

### WorldData.milestonesPaid

WorldData.milestonesPaid holds keys of the form `dungeon:floor`, one per milestone already paid, so each milestone pays exactly once.

### WorldData.brewUntil

WorldData.brewUntil is an absolute instant in epoch milliseconds until which Spinda's Cafe brew applies; 0 means no brew.

### WorldData.seenRank and seenChapters

WorldData.seenRank is the highest rank whose moment was shown; -1 means nothing is recorded yet, so a save from before this existed adopts the rank it already has instead of replaying every rank-up. seenChapters maps a layer id to how many story chapters were shown, with the same adopt-without-replay rule.

### WorldData.legendsSeen

WorldData.legendsSeen is null when no legendary scene has been recorded yet; an older save then adopts the quests it already has instead of replaying their scenes. An empty set means recorded and none seen.

### WorldData.scenesDone and episodesDone

scenesDone and episodesDone (keys `<layer>:<chapter>`) record the story scenes and episodes watched to the end. They feed the Story archive only and never gate a reward.

### WorldData.storyFlags and storyResume

storyFlags holds the answers given in story choices, kept only for later callbacks and never as a reward gate. storyResume maps an episode key to the index of the next scene, so an unfinished episode resumes where it stopped.

### WorldData.recall

WorldData.recall assumes the team was settled just before: the app settles first (worldRecall), so what the team found is already counted and bringing it home loses nothing.

### WorldData.acceptMission day

acceptMission must be given the same UTC offset the mission board and the claim use, which is the player's, otherwise a job the board offers could be refused here.

### WorldData.brew

WorldData.brew returns null while a brew is still running. The caller takes the berries only when it gets a result, so berries are never wasted on a brew that would change nothing.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/WorldRegions.kt`

### WorldData.regions

Null means every region is open, so a save from before the rule loads unchanged and is never migrated. A list holds the open regions in the order they were opened, and that order is what a region's step is counted from.

### WorldRegions.offers

Offers are worked out from the save each time and never stored, so a trial that starts to wait after a Guardian was faced still brings its region to the front.

### WorldRegions.grade

A `DungeonDef` from the catalogue carries the even grade. `WorldData.here` gives the same place with its region's grade, and everything that compares power with a floor or pays for one must use it.

### WorldRegions.ASK_FIRST

At a full ask the first Guardian took a player who opens the app once a day more than six weeks. At 0.7 the career run meets the first Guardian on day 17, 30 and 48 for three, two and one visits a day, and faces the last one on day 47, 80 and 132.

### WorldRegions.restarted

Choices still open are answered with their first option, as when their time runs out, so nothing earned is dropped. The marks that say a reward was paid stay, and `legendClears` starts empty, which the store reads as a new baseline and not as a new legendary.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/WorldMoments.kt`

### WorldMoment.SpecialEpisode

A SpecialEpisode is an optional episode after a layer's story (chapter 101 and up). It is never queued by itself; it is played only from the Story archive.

### WorldMoments

World moments are derived from saved state (seenRank, seenChapters) against what the save has reached, not from events, so they do not depend on how progress happened (exploring while away, claiming a job, a research reward). A save from before this existed adopts what it already reached without replaying it.

### WorldMoments.migratedFromHome

A save from before the home layer was removed has its opening (episode `home:1`) counted as the new opening; the old home chapters 2 to 6, their episodes and place in the story, and the layer's chapters-seen count are dropped. Dungeon clears, Guardian and everything else are kept, since the dungeons live on in the Rescue Team and Explorers layers, so nothing pays twice. The migration is safe to repeat.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/WorldSim.kt`

### SpeedExplanation

SpeedExplanation is built from the same numbers WorldSim.floorMillis uses, so what the player reads is what happens. skillHelp (what members' abilities add to World's skills) is shown but does not change floorMillis.

### WorldSim.bestTeam

bestTeam ranks candidates by contribution alone. Ties go to a favoured type, then the higher level, then the id, so the choice is the same every time.

### WorldSim.settle away cap

When elapsed time exceeds MAX_AWAY_MILLIS, settle sets the settle point to now, so the excess time is dropped instead of carried over. Within the cap the leftover fraction of a floor carries over.

### WorldSim.jobsDoneAt

jobsDoneAt gives the moment each accepted, unfinished job will be done if its team keeps exploring: when a team in the job's dungeon climbs to the job's floor and meets its team size or power. COLLECT jobs depend on what floors give and have no entry. It is what the job-done alarm is set for; the alarm settles World, and only a job that really is done is announced.

### WorldSim.jobsDoneAt

Investigation jobs depend on what the floors hold and story jobs on the story, so jobsDoneAt gives neither a forecast.

### WorldSim.doneAt

doneAt is only a forecast of when a trip will have climbed N more floors. It follows the same clock-rollback rule as settle (floors before the rewoundFrom mark count on the earlier clock, the rest from the mark), but settle moves the settle point itself.

### Paldea Gimmighoul Coins dice

On Paldea floors Gimmighoul Coins use their own random generator (the seed xor a constant), so adding or tuning them never changes anything else a floor gives for the same expedition seed. Gimmighoul needs 999 coins.

### WorldSim.findFor wild finds

A floor's wild find in WorldSim.findFor comes only from species that can hatch: never a legendary or mythical (Dex isSpecial), because those are story discoveries (Legends quests), not floor finds.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/story/IntroMewChapter.kt`

### IntroMewChapter story anchors

The opening episode (Mew's Unofficial Welcome) ends with Mew added to Finds via the MEW_JOINED flag from GameStore.worldEpisodeDone, so replaying it never gives a second Mew. Other arcs lean on three facts of the opening: what Mew takes is the pair's lunch, Pelly keeps the request board and Braviary the team register, and every arc begins with a Mythical turning up and ends with the pair walking back to this board. Keep these when rewriting.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/story/SceneState.kt`

### StoryScene.problems branch check

A Branch event may or may not run, so StoryScene.problems requires that show and hide events inside it cancel out; otherwise who is on stage would depend on a flag.

### Dialogue scene two-character limit

A dialogue scene draws at most two characters at once, so StoryScene.problems rejects a DIALOGUE script that has a third on stage at the same time; a third would not appear.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/story/StoryModels.kt`

### Expression fallback

The portraits cover only the first six Expression values (NORMAL, HAPPY, JOYOUS, INSPIRED, DETERMINED, SURPRISED); the remaining ones fall back to NORMAL where a Pokémon has no such face.

### SceneEvent coordinates and placeholders

Positions in a scene script are grid cells of the scene (x across, y down, floats). A line's text may contain the placeholders {buddy} and {player}, which the player substitutes at run time.

### StoryScene.background

A StoryScene's background is a scene image name; for a DUNGEON scene the scene is drawn on the tiles of its dungeonId instead.

### StoryEpisode.key

A StoryEpisode's key is "<layer id>:<chapter number>"; the opening episode, which belongs to no layer (layer null), is "intro:1".

### StoryEpisode.special

An optional post-story episode (chapter number SPECIAL_BASE and up) opens when its layer's story is complete (its Guardian has been faced) and is never played on its own.

### SPECIAL_BASE

Optional post-story episodes are numbered from 101 (SPECIAL_BASE); a layer's regular chapters count up from 1 and never reach that number, which is how special is told from chapter.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/story/StoryPlaces.kt`

### Explorers of Sky map codes

In the Explorers of Sky map names (map:sky-<code>), the leading letter names the ground map kind: T Treasure Town, G the Guild, V and P story scenes, H cliffs, D dungeon backgrounds.

## `world-core/src/commonTest/kotlin/app/pokeplan/world/FinishTest.kt`

### WORLD rules hold no balance

The WORLD rules (WorldData) hold no Poké balance: callers are given the balance and the rules charge nothing; the app charges the price (for example Dojo.COST), so WorldData.train takes the balance as input.

## `world-core/src/commonTest/kotlin/app/pokeplan/world/HisuiTest.kt`

### Hisui species lookup

Hisui has no Region of its own in the Dex (its species live in the Sinnoh dex or another regional dex), so a check of Hisui's wild species must test against the union of all regional dexes.

## `world-core/src/commonTest/kotlin/app/pokeplan/world/WorldTest.kt`

### WorldSim.bestTeam favoured-type test data

In the bestTeam test, favoured types get a 1.2 multiplier: Grass 34 and Bug 33 become 40.8 and 39.6 and beat a plain Water level 40 and Fire level 39, so level alone would pick the wrong team. Moves, abilities and items add a little, so the order inside the team follows the whole contribution, but the three favoured types are in and Fire is out.

## `world-core/src/jvmMain/kotlin/app/pokeplan/world/tools/WorldEconomySimulator.kt`

### WorldEconomySimulator team

The simulated team alternates species 25 (Electric, so it favors Thunderwave Cave) and species 74; the rest of the pool is neutral, so a team of size n has about n/2 favoured members.

### WorldEconomySimulator hourly yield

Hourly yield of one team in one dungeon is measured over 24 hours of staying, settled one hour at a time so the away cap (WorldSim.MAX_AWAY_MILLIS) is never hit.

### WorldEconomySimulator turned-back team

A team that turned back is home (WORLD.md 3.6, nothing is lost), so the simulation has the player send it again at the next hour.

### WORLD rules hold no balance

The WORLD rules hold no Poké balance, so the economy simulation keeps its own Journey.balance; earned Poké is banked after every call that can earn.

### WorldEconomySimulator simulated player

The simulated player opens the app a set number of times a day and keeps one team out (a second team is not played). They take jobs that fit the dungeon they are in, claim jobs and research, build the Camp and Lab (the lower level first), brew at the Café with three berries, and spend the rest of their Poké on shop Rare Candies. Deliver jobs and the Dojo are not played unless asked.

### WorldEconomySimulator best dungeon

The simulated player picks the deepest dungeon that can be started and where the team would not turn back (the team page explains this, WORLD.md 3.6). The roster's levels stay fixed, which is the pessimistic case, since real members gain a level's worth of experience from the floors.

### WorldEconomySimulator job filter

The simulated player only accepts jobs the team can do: an Escort needs enough Pokémon and a Defeat enough power, because a job that cannot be done would sit in one of the three job slots for ever.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/GameCorner.kt`

### Minigames pay nothing

Game Corner games only credit extra expedition time and pay nothing. Repeated rounds within an hour ease off to a floor. A Voltorb Flip board starts with one card face up so no round begins with a blind guess.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/GameCornerGames.kt`

### Game Corner design

Each game is seeded, has no failure worse than a low score and ends with 0 to 5 points. Any five letter Pokémon name is a fair Word Guess, while answers are limited to pictured ones. The slide puzzle is shuffled by legal moves so it is always solvable.

### Ball Merge animation data

The slides and spawned fields of a board are for animation only and change no rule.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/KecleonShop.kt`

### Form items shelf

Mega stones and form items are always on their own shelf, because the rotating catalogue would take months to cycle through them.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/Pursuits.kt`

### Fight time

A fight takes as long as a floor of an average dungeon. At 900 a strong team cleared a whole ladder in an hour (economy report, 18 December 2026).

### Gathering floor time

Gathering uses the dungeon floor time and speed ups so that an hour of it is paced like an hour of Exploring. Battling keeps its own base.

### Stone rarity

Evolution stones are a rare draw, because equal odds would out earn Exploring against the Kecleon Shop price of 400 Poké (economy report, 18 December 2026). Deeper sites bring more items per haul so the hardest places are not the worst to work.

### Hauls follow time

A haul's Gathering XP grows with the time a floor of the place takes and a little with its rank (`FloorPay.haul`), as floors do for Exploring. Half an hour at Normal is one haul as before. Its items grow a quarter as fast (`FloorPay.hauled`) and never fall under one haul: at the full rate, a player whose teams already work the hard places got more than twice the berries and stones they got before, with nothing to spend them on (owner, 28 December 2026).

### Hauls are recomputed

Hauls are deterministic for a team, trip and index, so they are recomputed rather than stored.

### Ladder order and rematches

Saved progress counts Kanto teams from the first, so Kanto keeps its order while other ladders are sorted by rising strength. A beaten ladder is fought again from the first team for a sixth of the Poké and no bonus.

### No humans in World

Opposing teams are Pokémon only and named after one of their own.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/Rank.kt`

### Town item pictures

Town pages use the Mystery Dungeon item pictures (owner, 23 November 2026), and the flavour berries match the floor pictures in floor-items.tsv.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/RegionalForms.kt`

### Regional forms

A regional form belongs to the World layer of its home region, and Hisui is its own layer although its Pokédex is merged into Sinnoh.

### White-Striped Basculin

PokeAPI files White-Striped Basculin as a plain alternate form, so it is listed by hand as Hisuian. Without it Basculegion could not be obtained.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/story/MythicalChapters.kt`

### Mythical recruits table

MythicalRecruit is the one table that both the story archive and the save read, so episode key, join flag and species cannot drift apart. A replay grants nothing, and joining is never a gate on a reward.

## `world-core/src/commonTest/kotlin/app/pokeplan/world/Phase2Test.kt`

### Retired save fields

Saves that still hold worldVersion and shopCandies load because the JSON reader ignores unknown keys.

## `world-core/src/commonTest/kotlin/app/pokeplan/world/ReachabilityTest.kt`

### Collection must be reachable

Every species needs a route through a module egg, a World find of its home layer or evolution. A species with none is a bug.

## `world-core/src/commonMain/kotlin/app/pokeplan/world/story/StoryCatalog.kt`

### Merging choice flags into the save

Saved story flags also hold join flags and gifts, so a new answer removes only the flags of its own choice. A save that already holds two answers to one choice keeps both until that choice is answered again. No choice option may be a Mythical join flag, or replacing it could grant the Pokémon twice.

### Find.shiny

A wild find's colour is rolled from a seed of its own fields, not stored. It shows the same before and after recruiting, survives a restart, needs no new saved field, and finds saved before this rule get a fixed colour too.

### Gate Run lanes

The swarm moves at most one lane between gates. With free choice the biggest gate of each row would always be right and there would be nothing to plan. It is the one Game Corner game in real time, by the owner's choice (REP-278).

### Safari Zone day

A day's guests, routes and troubles all come from one seed, so an open day is saved as a few numbers and looks the same after a restart. `Safari.close` pays only the park's current day, which is what stops a second payment when a day is saved twice. The week of the last egg is kept as the date it began and compared by 7 days, not by "is it another week": turning the clock back or changing the first day of the week then never gives a second egg.

### Safari zones, rides and Mew

The six zones are kept as plots 0 to 23 of one park, so a save from before has its eight plots as the first two zones and nothing moves. A map is those plots eight at a time, and `Safari.page` hands the drawing code an eight-plot park of its own. Neighbours never cross a map, because the player cannot see two maps at once. Stars four and five open zones but raise no ticket or wish, so the measured takings of the first eight plots stay as they were; the extra zones pay through more guests instead. A perfect park asks for happy homes, not for every friend next door: the friends form one chain longer than a map, and Dratini's friend avoids ponds, so a full mood everywhere cannot be reached.

### Underground fossils to the Bag

`DigProgress.bagged` records how many of each fossil have been sent to the Bag, so a wall saved twice never pays twice. It is null on a save from before fossils could be revived: the first visit then gives one of each already found and counts the rest as sent. The four Galar halves are kept out of `Items.fossils`, so treasure boxes, gathering and Rock digging roll exactly as before.

### Join Avenue day

The rush is worked out from a list of shoppers fixed when the day opens, so it plays the same at any tick length and after a restart, and a price changed in the rush counts only for shoppers who have not decided yet. A new price also draws the shoppers more than 6 seconds away again from the same seed. Before that, opening Cheap for the crowd and raising the price in the first second earned about a quarter more than any honest price. The open day carries its own copy of the shops and money and `Avenue.close` writes them back only for the current day, so a day saved twice pays once. Shelves are a few goods deep so that the rush needs hands: with a shelf per shop it was mostly watching. The price stays one per shop so the sheet stays readable on a phone at large text. A Cheap shop's 3 extra shoppers are sent to it rather than drawn by weight, so no other shop loses one. Dear buys at 40 in 100: at 50 a player who always charged Dear earned about 15% more than one who read the trend, so the trend line had no use. A bargain day does not draw extra shoppers to Cheap shops: with 100, 45 and 10 in 100 buying it already pays best there, and a pull would take shoppers from the others. Spoiling was removed with idle selling, since it punished being away. `AvenueState.day` now only counts rushes, which is what stops a rush paying twice; the trend comes from `AvenueDay.date`, the calendar date. Prices of lots, levels, rooms and keepers and the rank points were raised so that selling all day still makes a weeks-long goal. Cheap now wins a single rush less often without spoiling, but still ranks fastest. Emptying a shelf before an upgrade or a keeper change refunds it at the price it cost, otherwise a cheaper buyer or a better good would turn old stock into money. A restock arrives after 6 seconds rather than costing more, so buying well in the morning matters. Shelves live in `AvenueShop.shelves`; a save from before has a single `stock` number, which is ignored.

### Join Avenue away sales

`Avenue.settle` walks fixed ten-minute slots counted from the epoch, each with its own seed, and keeps the last slot in `AvenueState.settled`. So settling every minute or once a month gives the same avenue, and a clock set back pays nothing. A clock that ran far ahead and was then corrected holds the avenue for 8 hours at most, as in the Maison. The keeper's cut is taken per sale, because a cut of each settle's total would round differently by how often it ran. The first settle only marks the time, so old saves are not paid for the past. `GameStore.avenueAway` waits while a rush is open, since `Avenue.close` writes that day's shops and money back over the avenue.

### Join Avenue regulars

A regular takes one stamp a calendar date, which is what bounds the Bag items: three regulars fill at most three cards in five days. The wish is saved as the good's id, not drawn when shown, so opening a shop or building a level never changes what a regular already waits for. They pay the Fair price whatever the sign says, so switching to Dear for the hand-over earns nothing. The last stamp is refused while the Bag cannot take the item, so a full card is never lost.

### Safari guest pace

The step in `SafariContinuous.advance` stops at every birth and park clock move, because both change how fast guests come. Without that, one long step and many short ones would give different parks. Away guests ignore events, so leaving during a festival gains nothing. Income grows with the square root of pull, so a late home still helps but cannot run the economy away. Running costs were removed (2 January 2027): they made a growing family lower income.

### Safari three-star prize

A park day takes a minute and can be played again at once, so the Bag item is capped at one a calendar date. The date only moves forward, so a clock set back cannot earn a second one, and a later three-star day is never used up.

### Battle Maison

The state keeps the time it has been settled to and never moves it back, so a clock set back earns nothing and the same hours are never paid twice. A clock that ran far ahead and was then corrected would have stopped the Maison for as long as it was wrong, so it now waits 8 hours at most, the most the jump can have paid. The next arrival is kept as a time of its own, so settling in small steps plays the same battles as one long settle, and each battle is seeded from the park seed and its number. Past the 8 hours the wait that was left is carried over to now. A team is a snapshot (species form and shiny colour), so releasing the real Pokémon never breaks a team. Changing a team or the Super line ends the run: otherwise a run built with a strong team could be handed to a one-type team for its trophy. Rentals never count for a style, or four one-type rentals would win the bonus for free. Battles use the app's type chart read at the games' strength (2, a half, and a quarter for an immunity so no battle stalls), because the softened values made type matter too little here. Rentals are middling fully evolved Pokémon, weaker than a suggested team on purpose. Legendary and Mythical Pokémon stay out, as in the games' Maison, so one of them cannot decide every line.

### Rescue Base after a clock change

A clock far ahead that is put right holds the base for its longest away time at most, the most the jump can have paid. Power-ups and the scout move back by the same amount, so none of them is lost or stays on for longer.

### Time away

`TimeAway` holds the two sums every idle game needs: how much of the time since a mark counts, and how far a mark lies beyond the longest wait. The caps stay with each game. `EngineCopiesTest` fails when a game writes its own.

### Wall pieces

The floor art of the region games and of the launcher lists the same 47 wall pieces in two orders, because two tools cut the sheets. `WallPieces` holds the one rule (a corner counts only between two sides) and both orders.

### Special challenger

A pass is taken on a win, not on entry, because nothing in WORLD is lost by failing. The prize is fixed when the battle starts so the one shown is the one paid. Each battle has its own seed from a count of battles started, so leaving and returning does not reroll a turn, while a new attempt is different.

### Poké Pelago

The isles are worked out an hour at a time from the park seed and the hour's number, so settling often pays the same as one long settle. The time already counted is never moved back, so a clock set back pays nothing twice. The 8 hour store is counted against what is still waiting, not against time away, so opening the screen without collecting does not restart it. The residents are species of the isles' own cast, saved under a new name so a save from the first slice, which held the player's Pokémon, still loads with empty isles.

### Village Defence

A wave is stepped a tenth of a second at a time with no random numbers, and the whole wave (walkers, waits, hits) is in the save, so leaving in the middle neither rerolls nor skips it. Boost offers are seeded from the defence and the wave number, so reopening shows the same three. A save only replaces the defence with the same seed, so a screen left behind cannot overwrite a newer defence. Sending a defender back pays everything spent on it, only between waves: a mistake in the first placing costs nothing, and a wave cannot be exploited by moving people ahead of the walkers. Nothing leaves the game, so there is no reward to farm by restarting.

### Stadium League

A battle is not saved as rounds: it is worked out from the season seed, the turn and the round the Dynamax call was made, so leaving mid-battle and returning shows the same fight, and the call changes only the rounds after it. Supporter spots are worked out the same way. Type matchups are read at 2, 0.6 and 0.3 because the app's softened chart made preparing for the next Gym matter too little. A lost goal ends the season rather than allowing a retry, which keeps one career short and gives the next one a reason through mentors. The season pays nothing outside the stadium, so it needs no reward rule.

### Ace Tournament

The battles run on Pokémon Showdown's simulator, not on an engine of our own: it knows every move, ability and Terastallizing. A battle is saved as its seed, its team snapshot and the player's choices, and the engine replays them, so a closed app resumes exactly and no engine state is stored. If an engine update makes a saved choice illegal, the screen says the battle could not load and the player goes back to the bracket. The team is a copy taken at the start, so levelling or releasing a Pokémon never changes a battle under way.

Opponents' teams are three Pokémon each from that trainer's teams in the games, rematches and later tournaments included. Where their own team is smaller (Viola, Grant and a few more) the third comes from the same Gym or family. Their moves are the strongest attacks of each Pokémon's learnset, the same picker the Battle Maison uses, so no status moves and no held items yet. Rounds get harder in two ways: the opponent's IVs rise from 12 to 22 to 31, and it picks a random move 30, 15 and then 0 times in 100. The opponent never looks at the player's choice and does not Terastallize. The other three matches of a round are a seeded coin flip.

### Floor settings come from the games

`FloorTable.kt` is generated by `tools/tiles/floor_styles.py`; never edit it by hand. One line a tileset: name, dungeon, then that dungeon's floors in order, such as `S5.15.5dp10w25*2`: shape (S small, M medium, L large, R outer ring, X crossroads, I line, C cross, B beetle), rooms asked for, links, extra hallways, `d` dead ends allowed, `p` the number of water structures, `w` water in walls with that many separate lakes, `*` repeated. A `~` before the dungeon means no dungeon uses that tileset and the one whose ground and walls look closest was taken. Floors with a fixed room or one of the two Monster House shapes are left out, because the generator does not make those, and a long dungeon keeps 20 floors, evenly spread. Scenes that share a tileset under another name are looked up through `TownTiles.source`, so the pairs are kept once.

### Where our floors still differ from the games

Neither game ever asks for ragged rooms (the setting exists and no floor uses it). They stay on wherever the art allows, as the owner's app has had them. Extra hallways and lakes scale with the floor's area, because 25 lakes made for 56 by 32 squares would cover a phone screen. The rooms a floor asks for are drawn over the whole grid, left-out columns included, as the games do it, so a small floor gets hallway corners as well as rooms. Linking always starts on a grid square that is in use; starting on a left-out one links nothing, and ten such tries in a row gave one big hall.

### An arena's openings are placed first

`FloorGenerator.arena` picks the two openings before the corner rocks, and no rock may stand on the square inside an opening. Before, a rock could, which left one wall square standing in the doorway.

### Guild Expedition walks by itself

`DivePilot` only calls the turns a player used to tap, so the rules stay in `DeepDive` and a run is still the same for the same seed and answers. It never answers a question. A question is a `DiveAsk` in the save, so a run resumes on it.

`DivePilot.away` stops before low health and throws away a turn that would end the run. That is what keeps a closed app from losing one.

The leader looks for the nearest square not seen yet, over the real floor, not only the part on the map. It may so turn towards a room a player could not know of; following only the drawn part made it walk back and forth between hallways.

`DiveNote` and `DiveState.owed` keep entries that nothing sets any more. A save from before may hold them, and the save reader stops on a name it does not know. `DeepDive.prepared` gives an unpaid shop tab back.

### A move's reach in a dungeon

`DiveRangeTable.kt` is generated by `tools/rip/dive_ranges.py` from the ranges in Explorers of Sky's own move table; never edit it by hand. Six later moves come from Bulbapedia's list of ranges in later Mystery Dungeon games. The fallback for the rest follows what most special and physical moves of the game do.

### A team's floor on the small map is only a picture

`TripFloors` draws the floor from the trip's start time and the floor's number, so it is the same each time the page opens and nothing is saved. What the team meets or brings back is worked out elsewhere and does not look at it.
