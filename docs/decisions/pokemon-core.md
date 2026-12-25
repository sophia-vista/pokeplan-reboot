# Decision records: pokemon-core

Moved here from code comments in the comment audit (21 November 2026). Each entry is a decision, rule or constraint that
the code alone does not show. Entries are grouped by source file; a line saying "Documented in" means the owning doc
already holds the rule and the entry only points to it.

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/dex/Dex.kt`

### Dex.learnset for Mega and Gigantamax forms

`Dex.learnset` gives a Mega or Gigantamax form the learnset of its species default form, because the data holds only the older games rows for those forms. A form with no moves of its own also falls back to the default form; a form with none anywhere gets `Learnset.EMPTY`.

### Dex.lineEvolutions pairs

`Dex.lineEvolutions` lists every evolution in a species line from its first stage down, once per pair of species: rows that differ only by form (Pikachu into Raichu and Alolan Raichu) count once, and the row for the default forms wins over a regional variant row.

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/dex/DexModels.kt`

### Region stored names and retired game regions

`Region.PLAN` was the Home Region and keeps its stored name `HOME` (saves, focus sessions, the reward function); `BASE` is saved as `HOUSEHOLD`. The games regional dexes (Kanto to Paldea) are retired (0.44.0, owner decision): only the module regions are collected. The game regions stay in the enum, never released, only so saves, sessions and events that name one still load, and `Region.open` sends them to Plan.

### SpeciesInfo units

`SpeciesInfo.id` is the National Dex number. `femaleEighths` is the chance of female in eighths (0 to 8), null when genderless. `heightDm` and `weightHg` are the default form height in decimetres and weight in hectograms, as the games store them; `genus` is the Pokédex category ("Seed Pokémon"); `cosmeticForms` are purely visual variants (Unown letters, Vivillon patterns).

### Learnset data semantics

`Learnset` holds the moves one form learns from the newest game it appears in; `levelUp` pairs a move id with the level it is learned at (first is the move id, second the level).

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/dex/DexParser.kt`

### Regions table HISUI list

The `regions` Dex table maps a region name to its ordered species ids and also holds an extra `HISUI` list, which is not a collecting region; it is used to pick the Hisuian variant when a species hatches in Sinnoh.

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/pokemon/EvolutionRules.kt`

### EvolutionRules.trialId

`EvolutionRules.trialId` gives one id per evolution row: two rows between the same pair of species (Mr. Mime and Galarian Mr. Mime) differ in the form they require or give, so the id includes the required and evolved form.

### Default form keeps generic rows

The default form keeps every generic evolution row beside its own form rows, so that Wormadam's cloak rows do not shadow Burmy's generic branch to Mothim.

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/pokemon/EvolutionTrials.kt`

### TrialNeed.Stats sign

`TrialNeed.Stats.sign` is 1 when Attack must be above Defense, -1 when below and 0 when equal (Tyrogue evolutions).

### Toxtricity Amped natures

Toxtricity takes its Amped form for the natures in `EvolutionTrials.AMPED`; every other nature gives Low Key, as in Sword and Shield.

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/pokemon/Gear.kt`

### GearTool names are persisted

`GearTool` constants are stored by name (favourites, recents, helper assignments), so a tool is never renamed or removed; new tools are only appended.

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/pokemon/Items.kt`

### Item ids are plain strings

Item ids are plain strings so they match the ids used in the evolution data.

### ItemEffects contract

Each `ItemEffects` function returns the changed Pokémon and does not touch the bag; the caller removes the item.

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/pokemon/Moveset.kt`

### Moveset.TUTOR_LEVEL

Tutor and machine moves may be chosen only from level 30 (`Moveset.TUTOR_LEVEL`, a starting value to tune), so a young Pokémon cannot hold the strongest moves of the game.

### Moveset.active

`Moveset.active` uses the stored move choice only while it is still legal for the Pokémon form, since an evolution can leave a move behind; otherwise it falls back to the natural moves. The result is at most `MAX` moves and never repeated.

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/pokemon/OwnedPokemon.kt`

### OwnedPokemon.withMoves

`OwnedPokemon.withMoves` stores the identifiers as given and does not validate them; callers check `Moveset.canSet` first. An empty list means the Pokémon goes back to its natural moves.

### OwnedPokemon.evolvedInto

Evolving keeps IVs, EVs, nature, friendship and shininess; the ability keeps its slot; a nickname still equal to the old species name follows the evolution.

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/pokemon/Perks.kt`

### PerkContext.taskRank

`PerkContext.taskRank` is the finished task difficulty rank as 1 (E) to 5 (A).

### Legend bonus scaling

A legend's bonus doubles linearly from level 1 to level 100, rounded down (owner, 26 November 2026).

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/pokemon/Rules.kt`

### FriendshipRules daily caps

`FriendshipRules` does not cap anything: the daily caps on friendship gains are applied by the caller.

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/pokemon/StatCalculator.kt`

### StatCalculator Shedinja HP

`StatCalculator` gives any species whose base HP is 1 (Shedinja) exactly 1 HP at every level, as in the main games, instead of applying the Gen 3+ HP formula.

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/reward/CandyReward.kt`

### CandyRates thresholds

`CandyRates.superAbove` is a threshold out of 100: a roll of 1..100 above it adds Super Candies on top of the always-paid Rare Candies, so a higher value makes Super Candies rarer. Higher task priority (1 to 5) uses a more generous row.

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/reward/Outbreak.kt`

### Outbreak.shinyRolls

`Outbreak.shinyRolls` is a multiplier of the ordinary shiny chance applied to the caught Pokémon, not a probability: 1 means the ordinary odds.

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/reward/BefriendRewards.kt`

### egg lead assignment

When a hatched or recruited Pokémon joins a module's party, the lead the party already has (chosen, or implicitly its first member) keeps leading; a newcomer becomes lead only of an empty party. This fixed a reported bug where each new Pokémon took over the lead. The same rule applies to every module's egg and outbreak catch.

### RewardEngine module eggs

Care, Field, Ledger, Habitat and Postcard Eggs are rolled like a Task Egg from the module's region with the ordinary shiny odds and IVs: a module egg fills the Pokédex, it does not make a better Pokémon.

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/reward/CareRewards.kt`

### Playing with a Pokémon

Playing is not a life action, so it keeps a single point.

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/reward/FillRewards.kt`

### Kept record events

A module record that earns nothing else still pays a small flat reward (owner, 12 December 2026). The event carries only the module and an opaque id, never a figure, name or word.

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/reward/HealRewards.kt`

### RewardEngine.heal item drops

Only deliberate Heal moments (an activity, the first drink) can drop an item. Step payments (up to five a day) and imports (up to three a day) would otherwise drop one most days.

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/reward/MintRewards.kt`

### Mint shiny rolls

Shiny rolls are a fixed property of the rare action. A streak or how often the player showed up never changes a reward.

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/reward/RewardEngine.kt`

### PlayerState.caught

`PlayerState.caught` is every species ever owned and never shrinks: transferring a Pokémon keeps its Pokédex entry.

### PlayerState.guardians

`PlayerState.guardians` is the old global Guardian list from before 0.158.0. On load the app (`Places`) moves each into `moduleGuardians` and empties this list, so the field must stay to read old saves.

### PlayerState.rolesVersion

`PlayerState.rolesVersion` is 0 for a save from before the global buddy and each module's party lead were separate roles, and 1 once `planLeadId` has been set from the old buddy (the app does this once on load). Before the split Plan's lead was the buddy.

### PlayerState.party

`PlayerState.party` is Plan's party, the one whose lead and perks the reward engine applies to Plan's rewards. Other modules use `partyOf(PartyIds.X)`; the global buddy is not part of it.

### PlayerState.lead

A module party's lead (slot 1) is the chosen lead id if that Pokémon is still in the party, otherwise the party's first member, otherwise none. A null lead id therefore means the first member leads.

### PlayerState.planLead

`PlayerState.planLead` is the Pokémon whose perks and friendship Plan's rewards use. It is not the global buddy, which is cosmetic and never changes a reward (owner, 7 November 2026).

### Reward.Evs

`Reward.Evs` is no longer paid (training plans are gone, rules version 4) but stays in the sealed hierarchy so reward-log entries written by older versions still decode and display.

### Reward.Poke

`Reward.Poke` is World's own money entry in the reward log. Only World's log entries carry it; the reward engine never pays it, and the engine's `Coins` reward is the Plan and module currency.

### EffortEvent.epochDay

`EffortEvent.epochDay` is the player's local day number (not the UTC day); it picks the day's spotlight type for the egg roll.

### BefriendEvent.visitorId

`BefriendEvent.visitorId` is the befriended visitor's own id; it decides the look of a visitor that joins.

### CareKind

A `CareKind` event is a Care moment of participation only. Diary cards, journal entries and notes are never events and earn nothing, and a practised skill carries no word of which skill it was.

### CareEvent

`CareEvent` has no field beyond kind, ids and time: no titles, mood or health values reach the shared world. Daily caps are the caller's job, not the engine's.

### CareEvent.pokemonId

`CareEvent.pokemonId` is set only for `CareKind.PLAY`: it names the Pokémon played with, which takes the friendship instead of Care's lead.

### ModuleDrops.COIN_HANDFUL

`ModuleDrops.COIN_HANDFUL` makes a Gimmighoul Coin drop pay 10 at a time, because Gimmighoul needs 999 coins to evolve.

### ModuleDrops.add

`ModuleDrops.add` adds a module's drop roll to an outcome; an item that would exceed the Bag limit is converted to Poké, as everywhere else in the engine.

### RewardEngine purity

`RewardEngine` is pure: the same state, event and random source always give the same outcome, so a result can be replayed or previewed. Daily limits and idempotency are the caller's responsibility, not the engine's.

### RewardEngine.MODULE_POKE

`RewardEngine.MODULE_POKE` pays 10 Poké for each deliberate paid moment of a life module (rules version 26, owner 14 November 2026: the economy was stingy outside World). Care Play, Heal's step and import payments and a befriended visitor pay none, as they drop no item either.

### Buddy find

The buddy's small find is a chance of one extra berry on a paid event, with no daily limit and nothing stored.

### Trainer point floor

Every paid module action gives at least 1 trainer point (owner, 12 December 2026).

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/reward/Safari.kt`

### SafariRules.PEOPLE_CAP

`SafariRules.PEOPLE_CAP` must equal `LinkRules.SAFARI_PEOPLE_CAP` (20): the reward module and LINK cannot share a constant across the module boundary, so a test (`LinkSafariTest`) keeps them equal.

### SafariRules.seed

`SafariRules.seed` hashes a person's opaque ref with FNV-1a over its characters into a 64-bit seed, the same on every platform (the literal -3750763034362895579 is 0xcbf29ce484222325, FNV's offset basis). `String.hashCode` is not used because it is not stable across platforms.

### SafariRules.seed literal

The signed Long literal in `SafariRules.seed` is the FNV-1a 64-bit offset basis 0xcbf29ce484222325.

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/reward/TrainerRank.kt`

### TrainerRank.thresholds

`TrainerRank.thresholds` are quick at first: a typical player reaches Apprentice on day 2 and Ace in under two weeks, so the feature reveal never makes anyone wait; later ranks are slower, for the Guardians and quests. Values are starting numbers (tune).

### TrainerRank.unlockedRegions

The games' regions (Kanto and the others) are retired: every released region is open at any rank, and eggs go to the module regions, with the Plan Region as the default.

### Feature reveal

Utilities and what rewards already hand out are shown from the start (owner, 12 December 2026). Mythical quests start at Trainer rank and each legendary quest keeps its own higher rank.

## `pokemon-core/src/commonTest/kotlin/app/pokeplan/core/reward/RewardFocusTest.kt`

### RewardFocusTest.candies

In an achievement outcome the task's own candy rolls come before its Poké reward; a hatched Task Egg pays its new-species candies after them, at any reward focus.

## `pokemon-core/src/jvmTest/kotlin/app/pokeplan/core/reward/GoldenVectorTest.kt`

### GoldenVectorTest

`golden.json` holds one fixed input and the exact JSON the reward engine must give for it, so any change to the reward rules is deliberate. After a deliberate rule change regenerate it with `UPDATE_GOLDEN=1 ./gradlew :pokemon-core:jvmTest --tests "*GoldenVectorTest*"`; new outcomes need a new `RewardRules.VERSION`, and regenerating refuses to write them under the version already in the file.

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/dex/HatchRules.kt`

### Region pools are cached

Pools by rarity are built once per region, in Dex order. Rebuilding them on every call blocked the main thread for about 5 seconds on a screen of LINK people.

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/life/LifeModule.kt`

### Modules are equal

The six life modules are equals (owner, 22 December 2026). Each rule reads a module's row and none names PLAN. GEAR pays no Pokémon and WORLD is the game itself.

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/life/Methods.kt`

### Method encounters

Encounters never expire. Progress beyond the waiting limit is kept and pays out when one is met. A bulk import opens at most one encounter and its remainder never reaches a second.

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/pokemon/CosmeticForms.kt`

### Cosmetic forms

Cosmetic forms are a side collection, never part of the form dex or of Pokédex completion. Gender differences are not a find of their own.

### A visitor's look

A CARE visitor's cosmetic form comes from a hash of its visit id, so the scene, the lists and a visitor that joins all agree without a stored field.

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/pokemon/FormRoutes.kt`

### Forms that never count

Battle forms, ride modes and Totem or boss forms are runtime state, not owned identity, and are never counted.

### Variant roll

A species with natural variants picks uniformly among them and the base form. One with only rare variants gets one at RARE_ODDS. A species without variants draws nothing from the random source, so existing rolls are unchanged.

## `pokemon-core/src/commonTest/kotlin/app/pokeplan/core/pokemon/PerksTest.kt`

### Early Bird

Early Bird is a flat candy perk, because no reward may depend on the hour or on the first task of the day.

## `pokemon-core/src/commonMain/kotlin/app/pokeplan/core/pokemon/PersonTeams.kt`

### Person teams

- A person's team is a party of its own kind, `person:<person id>`, so it needs no new table and no schema migration.
- The save holds only opaque person ids for teams. Names stay in LINK's sealed records.
- Team experience is not a reward event: it pays no Poké, candy or points and leaves `RewardRules.VERSION` and the golden vector alone.
- A team member never counts as the partner level that caps experience elsewhere.
