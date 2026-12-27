# Plan: REP-171 Lures, REP-172 special Pokémon, REP-175 full collection

All numbers are starting values *(tune)*. Nothing was written to the repo. Paths are under `/home/user/pokeplan-reboot`; `~` means `src/commonMain/kotlin/app/pokeplan`.

## 0. Shared rules used by all three

- **Step = one module find.** This is one Pokémon a life module brings by its own actions: an egg, a method opening or an outbreak. REP-068 tuned all six modules to about 5 a day, so steps favour no module, need no new pace table and read only that something happened. Rewards off gives no steps, and one import gives at most one.
- **Met count.** Each species keeps its number met since the last shiny.
- **Special shiny chance:** `min(100%, 2% + 8% × met since last shiny)`. The average is 4.8 meetings, and it is certain by the 14th.
- **What joins from a special meeting:** any shiny; an ordinary one only if that species and form in ordinary colour is not owned now. So Cosmog comes again after the first one evolves. Any other meeting only raises the count.
- **Offer order:** missing ordinary first, then missing shiny, then any.
- **Gate:** keep the current trainer rank 2 feature (`Feature.LEGENDARY_QUESTS`), renamed "Special Pokémon". It covers the module ways only. No other rank or Pokédex-share gate.

A passing encounter that joins nothing (the start-up Eevee, a Rescue Base foe, a wild one in Gate Run) is shiny 1 in 512, for looks only (owner, 27 December 2026).

## 1. One way for every special Pokémon

I enumerated these from `species.json`, `SpecialSpecies.kt` and `Legends.kt`: **71 legendary + 23 mythical + 11 Ultra Beasts + 20 Paradox = 125 species.** A script checked the table: 125 names, 125 unique, no difference from the app's set. WORLD already covers 29 of them; the other 96 get new ways.

| Way | No. | Species | Trigger and threshold |
|---|---|---|---|
| **WORLD quests and Guardians** (kept) | 29 | Articuno, Zapdos, Moltres (Kanto and Galarian are separate quests), Mewtwo, Mew, Lugia, Ho-Oh, Kyogre, Groudon, Rayquaza, Dialga, Palkia, Giratina, Arceus, Reshiram, Zekrom, Kyurem, Xerneas, Yveltal, Zygarde, Solgaleo, Lunala, Necrozma, Zacian, Zamazenta, Eternatus, Koraidon, Miraidon, Terapagos | First time as today: 3 clears, Guardian 1. **Again:** 10 more clears of that dungeon (Guardian 5) |
| **Roamers** | 8 | Raikou, Entei, Suicune, Latias, Latios, Cresselia, Tornadus, Thundurus | One roams at a time, in a named module in use. 10 finds there = a sighting, then it moves on. **8 sightings = meeting.** It moves after a sighting, never by the clock |
| **Sealed ruins** | 13 | *Regi chamber:* Regirock, Regice, Registeel, Regieleki, Regidrago. *Ruins of the Tapu:* Tapu Koko, Lele, Bulu, Fini. *Shrines of Ruin:* Wo-Chien, Chien-Pao, Ting-Lu, Chi-Yu | The player picks one ruin, which has **6 seals of 60 finds**, one for each module. With fewer modules in use, the seals are shared between those. All open: choose whom to meet from that ruin, and it seals again |
| **Complete the set** | 7 | Regigigas (Regirock, Regice, Registeel). Landorus (Tornadus, Thundurus). Enamorus (Tornadus, Thundurus, Landorus). Keldeo (Cobalion, Terrakion, Virizion). Calyrex (Glastrier, Spectrier). Phione (Manaphy, Ditto). Pecharunt (Okidogi, Munkidori, Fezandipiti) | Every member met once brings the master. **Again** each time every member has been met once more: lifetime `min(met of members) − met(master)` |
| **WORLD lair** ("Max Lair") | 9 | Uxie, Mesprit, Azelf, Cobalion, Terrakion, Virizion, Okidogi, Munkidori, Fezandipiti | One **24-hour trip**, power 300 (Platinum). It ends with a **choice of 3**. Returns after 14 days, like an ordinary guild job |
| **Key items** | 8 | Heatran (Magma Stone, BASE), Deoxys (Aurora Ticket, PLAN), Manaphy (Mystery Egg, LINK), Genesect (Plasma Card, MINT), Diancie (Carbink Jewel, MINT), Glastrier (Iceroot Carrot, HEAL), Spectrier (Shaderoot Carrot, HEAL), Ogerpon (Teal Mask, BASE) | **400 finds in that module** bring the item. Using it opens the meeting and spends it. MINT and HEAL alternate their two items; BASE does the same. All eight icons exist in `assets/items*` |
| **WORLD invitations** (Mythical episodes, kept) | 7 | Hoopa, Victini, Celebi, Jirachi, Marshadow, Shaymin, Darkrai | First: the episode, as today. **Again:** once an episode is done, one invitation every 14 days, and the player chooses whom to visit |
| **Ultra Wormholes** | 10 | Nihilego, Buzzwole, Pheromosa, Xurkitree, Celesteela, Kartana, Guzzlord, Poipole, Stakataka, Blacephalon | **500 finds across the app** open one in the module of the last find. It waits; choose any of the ten |
| **Past** (Ancient Paradox) | 10 | Great Tusk, Scream Tail, Brute Bonnet, Flutter Mane, Slither Wing, Sandy Shocks, Roaring Moon, Walking Wake, Gouging Fire, Raging Bolt | **8 points**, then choose 1 of 3. One point for each new LINK memory paid, and for the first On this day memory opened on a day |
| **Future** (Future Paradox) | 10 | Iron Treads, Iron Bundle, Iron Hands, Iron Jugulis, Iron Moth, Iron Thorns, Iron Valiant, Iron Leaves, Iron Boulder, Iron Crown | **8 points**, then choose 1 of 3. One point for each one-off event or countdown saved ahead and reached (the Mystery Gift moment), and for each follow-up made a week ahead and finished |
| **Mystery Gift** (the games only gave them out) | 5 | Volcanion, Magearna, Zeraora, Zarude, Meltan | **Every 10th Mystery Gift** is a special one; choose one of the five |
| **WORLD event** | 1 | Meloetta | Each **Master contest ribbon** a Pokémon wins |
| **Big milestones** (gifts in the games) | 3 | Cosmog (CARE), Type: Null (MINT), Kubfu (HEAL) | First: **75% of that module region's ordinary species** caught. Again: every 300 finds there |
| **Evolves from one above** | 5 | Cosmoem, Silvally, Urshifu, Naganadel, Melmetal | Existing evolution rows. A shiny comes from a shiny |

**WORLD places** are a second door to the same group, as the spec allows. After its Guardian, every 20th clear of **Ultra Megalopolis** opens a wormhole choice, and every 20th clear of **Area Zero** gives a choice of 3 Paradox Pokémon. No new dungeon is needed.

**Load check** at 4.8 meetings each, in active days for a user of all six modules:

| Way | Days |
|---|---|
| Roamers | about 620 |
| Ruins | about 760 |
| Wormholes, with Poipole twice for Naganadel | about 900 |
| Key items, two in one module | about 780 |
| Milestones | about 540 to 600 |
| Future | about 900 at 3 points a week |
| Lairs | about 1.7 years |

All fit inside 5 years with slack.

## 2. Lures

| Lure | Common (weight × 3) | Rare (guaranteed) | Art |
|---|---|---|---|
| **Type** (18) | the existing `lure-<type>` items | `max-lure-<type>` | existing; `max-lure.png` with the type icon |
| **Rarity** | Super Lure: Rare and Super Rare × 3 (60/30/9/1 becomes 50/25/22.5/2.5) | Rarity Max Lure: 90% Rare, 10% Super Rare | `super-lure.png`, `max-lure.png` |
| **Region** = one of the six **module** regions | 3 in 4 finds come from it | all of them | `lure.png` with the region name |
| **Shiny** (rare only) | none | shiny chance × 3 | `sparkling-stone.png` |
| **Special** (rare only) | none | each find has a **5%** chance to be a legendary-class species of that region (not mythical, not one of WORLD's) | `enigmatic-card.png` |

A region Lure must mean module regions. Otherwise a player who hides a module can never finish that module's species.

- **Length:** 10 finds. A pick-one-of-three counts as one find.
- **Scope:** one feature (`method:HONEY_TREE`, `focus`, `task-egg`, `outbreak`), one module, or the whole app. The Lure bends the roll, so it is used when the find is **made**, not when it is met.
- **Overlap:** one of each kind per scope. If scopes overlap, the narrowest one of that kind works and only that one is spent.
- **No match for a guarantee:** relax rarity first, then region, never type. If nothing matches at all, no use is spent. The setup sheet says so beforehand.
- **Not affected:** WORLD floors (a trip must settle the same however often it is opened), Unown, Rotom, fossils, bill trades and Friend Safari (fixed per person).
- **Focus:** a failed session spends nothing. A session already running with the old `lure` field still pays under the old rule.

| Source | Gives |
|---|---|
| Task drops | the 18 type Lures at weight 1 each, unchanged, plus Super Lure 1 and region Lures 0.25 each |
| Each non-PLAN module table | one common type Lure of its region, weight 1 |
| WORLD Farm, level 2 | unchanged |
| Kecleon, daily shelf | type 400 Poké, Super and region 600. Rare Lures are never sold |
| Great outbreak claimed | 8% a max Lure, 2% shiny, 1% special |
| Gold treasure box | 4% max, 1% shiny, 0.5% special |
| Sure ones | a module region at 50% caught: 1 shiny Lure; at 100%: 1 shiny and 1 special, once each |

## 3. Full collection

**What counts**

- 1,217 ordinary slots over the 900 non-special species (forms, looks, and one copy for each Mega, Gigantamax and item form), plus the 54 regional forms of those species from WORLD.
- Then 125 special species and the 3 Galarian birds.
- Shiny is the same, less looks whose shiny is identical: Alcremie counts 7, so 1,160.
- Excluded because the look is not visibly different: patterns of Scatterbug, Spewpa and Mothim, and the held-item types of Arceus and Silvally.

**Rules**

1. **Met count:** one for each Pokémon that joins. Unchosen options do not count. A new shiny resets the growing part. Release, undo and restore never lower it, and it is never shown.
2. **Growing chance:** `1/128 × perks + met since last shiny ÷ G`, where G = Common 600, Uncommon 400, Rare 150, Super Rare 40. It grows only while a shiny form of that species is missing; after that it is a flat 1/128.
3. **Any stage:** pools hold every species of a region at its line's rarity, weighted first stage 1, second 0.5, third 0.35.
4. **Still missing something:** weight **12** if any ordinary or shiny slot is missing. This replaces today's × 6 for uncaught only. Forms and looks are rolled missing-first. The 1-in-20 gate on costumes goes, or Pikachu's 16 never finish.
5. **WORLD Finds:** the same growing chance. The missing form comes first where a dungeon has a regional form.

**Simulated** in Python with the real pools: 6 of 7 days active, 5 finds in each of six modules. Evolution, Lures and WORLD were not counted, so real pace is a little faster.

| Setting | Every ordinary | 90% shiny | 95% shiny | 100% shiny |
|---|---|---|---|---|
| Flat 1/128, weights as today | 6.7 y | - | - | never in 15 y (half by 10.5 y) |
| G 800/500/200/60, weight 12 | 3.4 to 4.3 y | 4.7 y | 5.5 y | 8.6 to 10.5 y |
| **G 600/400/150/40, weight 12 (chosen)** | **4.1 y** | **4.0 y** | **4.9 y** | 8.8 y |
| G 800/500/200/60, 3 finds a module a day | 6.6 y | 7.6 y | 9.2 y | - |

- Evolving spare shinies and using Lures should close the last 5%.
- Side effect: about 0.7 to 1 shiny a day in the first three years. A 5-year pace for about 1,200 shinies requires that.
- With the chosen weights, 95% of species are met by about day 190.

**Committed simulator:** `./gradlew :plan-core:simulateCollection`, new `plan-core/src/jvmMain/kotlin/app/pokeplan/plan/tools/CollectionSimulator.kt`.

- It uses the real `HatchRules`, `Methods`, `RewardEngine.outbreak`, `Shiny` and Lure code.
- Profiles: 6 modules at 5 finds, 6 at 3, and 3 modules with region Lures. Five seeds each.
- It prints years to 50, 90, 95 and 100% ordinary and shiny, shinies a year, the slowest species, and a WORLD stand-in of 1 find a day. `plan-core` cannot see `world-core` or `app-core`, so special ways are simulated from the threshold constants only.
- **Target:** 95% shiny at 4.5 to 5.5 years for the first profile.

## 4. Pull requests

**Order:** the met count and simulator go first, because REP-171 and 172 both need them.

| PR | Contents | Files |
|---|---|---|
| **1. REP-175a: count and simulator** | `met` data, `Shiny.chance` with growth, seeding, simulator. No change to pools yet | `pokemon-core/~/core/pokemon/Rules.kt`, `Hatching.kt`, `~/core/reward/RewardEngine.kt` (`PlayerState`, `join`), `EffortRewards.kt`, `Outbreak.kt`, `BefriendRewards.kt`, `Safari.kt`, `~/core/life/Methods.kt`; `app-core/~/app/StoreGrants.kt`, `AppDataMigrations.kt`; new simulator and `plan-core/build.gradle.kts` |
| **2. REP-175b: pools and weights** | Any stage, missing weight 12, missing form first, WORLD Finds | `~/core/dex/HatchRules.kt`, `~/core/pokemon/FormRoutes.kt`, `CosmeticForms.kt`, new `~/core/pokemon/CollectionNeeds.kt`; `world-core/~/world/WorldData.kt` (`Find`), `WorldSim.kt`; `app-core/~/app/DexLocations.kt`, `FormDex.kt`, `world/WorldActions.kt` |
| **3. REP-171a: Lure engine** | Rules, active Lures, all roll sites | new `~/core/pokemon/Lures.kt`, `Items.kt`; `EffortRewards.kt`, `Methods.kt`, `Outbreak.kt`, `moduleEgg` in `RewardEngine.kt`; `app-core/~/app/life/LifeLedger.kt`, `LifePayments.kt`, `Outbreaks.kt`, `plan/FocusActions.kt` |
| **4. REP-171b: sources and screens** | Drops, Kecleon, boxes, milestones, Use in the Bag, "Lures at work" row on each module's Today | `DropTable`, `world-core/~/world/KecleonShop.kt`, `Pursuits.kt`; `composeApp/~/ui/pokemon/Bag.kt`, `ItemUse.kt`, `MethodPanel.kt`; `assets/items`, `assets-manifest.tsv` |
| **5. REP-172a: engine and WORLD** | The way table, meeting rule, WORLD repeats, invitations again, Max Lair, contest event. Quests stay, so nobody loses a way | new `pokemon-core/~/core/special/SpecialWays.kt` and `SpecialMeetings.kt`; `world-core/~/world/Legends.kt`, `Extras.kt` (lair copied from the raid pattern), `WorldData.kt`; `app-core/~/app/world/WorldActions.kt` |
| **6. REP-172b: module ways** | Roamers, ruins, sets, key items, milestones; the Special Pokémon screen | new `app-core/~/app/special/SpecialActions.kt`; hooks in `LifeLedger.kt`, `LifePayments.kt`, `Outbreaks.kt`; `composeApp/~/ui/screens/Quests.kt` becomes the new screen; `Collection.kt` |
| **7. REP-172c: last ways, quests removed** | Wormholes, Past, Future, Mystery Gift, WORLD places. Then delete `quest/Quests.kt`, `plan/QuestActions.kt`, their tests and the "Earned by quest" text | also `TrackerActions.kt`, `LinkStore.kt`, `Help.kt`, `DexLocations.kt`, `ScreenshotTest.kt` |

Each PR that changes pay or rolls raises `RewardRules.VERSION` (now 55), regenerates the golden vector, and updates `docs/economy.md`, `POKEMON_ECOSYSTEM.md` and `WORLD.md`. PRs 1 to 4 also re-run `ModuleParityTest`.

**Saved data:** all optional JSON fields with defaults, so **no SQL migration**.

- `PlayerState.met: Map<Int, Int>` (lifetime) and `metSinceShiny: Map<Int, Int>`. Seeded once from Pokémon owned now, with at least 1 for each caught species; `metSeeded: Boolean` marks it done. `PlayerState` is in the golden vector, so regenerate it.
- `AppData.lures: List<ActiveLure>`, holding kind, value, sure, scope and left.
- `AppData.special: SpecialState`, holding progress as `Map<String, Int>`, the roamer and its module, the chosen ruin, and waiting meetings.
- `WorldData.legendClears: Map<String, Int>` (clears at the last meeting), `lairAt`, `invitationAt`; `Find.shinyChance: Double? = null`, where null keeps the old roll.
- Keep `AppData.quests` readable but unused, so old saves and backups still load.

**Reusable functions**

- `HatchRules.pick(region, rarity, lures, needs, rng)`: the only place that weighs a pool. It replaces the four copies of "known × `UNCAUGHT_WEIGHT`".
- `Shiny.chance(species, metSince, missing, perks, lure)` and `SpecialShiny.chance(metSince)`.
- `PlayerState.meet(pokemon)`: joins, counts and marks caught.
- `CollectionNeeds.of(state)`: missing slots by species, cached like `FormDex.ownedSets`.
- `Lures.active(lures, scope)` and `Lures.spend(...)`.
- `SpecialWays.wayOf(speciesId)`, `SpecialWays.found(state, module, count)`, `SpecialMeetings.offer(way, state)` and `SpecialMeetings.settle(...)`: used by WORLD and the modules alike.

**Tests that matter**

- Every `isSpecial` species is in exactly one way, every offer list is non-empty, and every set member has a way of its own.
- A meeting settles once after retry or restore.
- Ordinary joins only when missing; the 14th special meeting is always shiny.
- A guaranteed Lure works for every type in every region, or spends nothing.
- Every counted form is reachable.
- An old save with quests in progress loads.
- One import gives at most one step.

## 5. For the owner to review

1. **Special forms worn with an item** (Therian, Origin, Mega and so on): I count them as recorded on the one ordinary and one shiny Pokémon, not as separate copies. The rule "only a shiny joins" makes separate ordinary copies impossible. Ordinary species still need a copy for each Mega and Gigantamax form.
2. **The stored met count** is marked "ask first" in the backlog. This plan takes "go with your recommendations" as the working answer; the owner should confirm it before PR 1 merges.
3. **About one shiny a day** at full use is the cost of a 5-year pace. If shinies should feel rarer, G 1000/700/300/80 gives 95% in about 6.4 years.
4. **The table itself:** the backlog wants it approved before code, so PRs 5 to 7 wait for that. PRs 1 to 4 do not.
5. **Order:** PRs 1 and 2 of REP-175 move ahead of REP-171 in the backlog's list.
6. **Left out as "boss" forms today:** Eternal Floette, original-colour Magearna, Dada Zarude and Bloodmoon Ursaluna. I kept that rule.

**Risks**

- Any-stage pools change what a "starter find" looks like, so `HatchRulesTest`, `GameStoreTest` and `ModuleParityTest` will need new expectations.
- Rolling with needs runs on every find, so cache `CollectionNeeds`.
- I found no wormhole or ruins art by file name. Use existing scene and WORLD backgrounds with the Pokémon's own sprite, or check `docs/assets.md` first.

### Critical Files for Implementation
- /home/user/pokeplan-reboot/pokemon-core/src/commonMain/kotlin/app/pokeplan/core/dex/HatchRules.kt
- /home/user/pokeplan-reboot/pokemon-core/src/commonMain/kotlin/app/pokeplan/core/reward/RewardEngine.kt
- /home/user/pokeplan-reboot/pokemon-core/src/commonMain/kotlin/app/pokeplan/core/life/Methods.kt
- /home/user/pokeplan-reboot/app-core/src/commonMain/kotlin/app/pokeplan/app/life/LifeLedger.kt
- /home/user/pokeplan-reboot/app-core/src/commonMain/kotlin/app/pokeplan/app/world/WorldActions.kt
## Owner override, 25 December 2026 (replaces every pace number above)

- The ways are approved.
- Full collection pace: about **2 years**, not 5 (new Pokémon arrive roughly yearly). Target: 95% shiny at 1.8 to 2.2 years at full use. Tune the growing-shiny divisors in the simulator to hit it.
- Every special way must finish inside about 18 months for a six-module user, so roughly halve the thresholds above (roamer sightings, seals, key items, wormholes, past and future points, milestones) and check the load table again.

## Built: Lures (26 December 2026)

Section 4, PRs 3 and 4, are built. The table in `POKEMON_ECOSYSTEM.md`, "Lures", wins over section 2. The simulator's three-module profile with a region Lure always at work reaches 95% of ordinary in 2.2 years and 95% of shinies in 3.4; without one it never gets past the three regions.

## Built: the collection odds (25 December 2026)

Section 4, PRs 1 and 2, are built. The numbers in `POKEMON_ECOSYSTEM.md` and `economy.md` win over the ones above.

- G is Common 26, Uncommon 17, Rare 7, Super Rare 3. The simulator gives 95% of shinies in 2.1 years at full use.
- The growing chance and the weight of 12 look only at copies a find can give. A regional form grows only for its own WORLD find.
- For REP-172, the simulator's stand-ins finish inside 18 months with: 4 sightings per roamer, 30 finds a ruin seal, 160 finds a key item, 250 finds a wormhole, 4 Past and Future points, milestones every 150 finds, every 8th Mystery Gift and a Max Lair return of 7 days. WORLD's own ways are assumed rates, to be checked against their real rules.

## Built: the special ways (26 December 2026)

Section 4, PRs 5 to 7, are built in one PR with the thresholds above. `POKEMON_ECOSYSTEM.md`, "Special Pokémon", wins over section 1. All module meetings wait on the Special Pokémon page. Area Zero and Ultra Megalopolis give a choice every 10th clear. Regional forms: a missing one is weighted 12 in WORLD finds.
