# PokéLife — WORLD Module Specification

**Version:** 1.0  
**Status:** Owner-approved target specification  
**Decision status:** Approved; individual expedition participants each receive the full per-Pokémon XP award (not a divided pool)  
**Last consolidated:** 5 November 2026

> This document defines WORLD's module-specific requirements and contracts. It is not a claim that every described feature is implemented. The Product Bible remains the product-wide authority; the Implementation Guide records status and delivery work. Shared Pokémon ownership, progression, battle identity, Bag, Poké and reward-ledger contracts are defined in `../FEATURES/POKEMON_ECOSYSTEM.md`. Shared visual rules are owned by `../FEATURES/DESIGN_SYSTEM.md`; shared reminder scheduling and delivery are owned by `../ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md#9-shared-reminder-and-notification-architecture`.

## 1. Purpose and boundaries

WORLD is PokéLife's Pokémon Mystery Dungeon-inspired exploration game. It is the one module whose purpose is the Pokémon adventure itself: players form teams from their existing collection, send them into dungeons, complete missions, discover and recruit Pokémon, develop exploration capabilities, and experience authored regional campaigns.

**Design principle:** do not make an idle game where players collect Pokémon; make a Pokémon exploration game that happens to have idle mechanics.

WORLD must be enjoyable as a game without requiring real-life module activity. Its idle mechanics make exploration continue while the user lives their life; they do not create a daily obligation.

### 1.1 WORLD owns

- Expedition team definitions, presets, assignments and active expedition state.
- Dungeon, route, place and regional exploration progress.
- Expedition settlement calculations and WORLD-specific event outcomes.
- WORLD mission/request progress and claim eligibility.
- Regional campaign, chapter, scene, branch and playback progress.
- Exploration research notebook and regional discovery records.
- WORLD skill and facility progression.
- Exploration Finds awaiting recruitment.
- Expedition journal and WORLD-specific historical records.
- WORLD-originated reward eligibility events and pending delivery references.

### 1.2 WORLD does not own

- The canonical Pokédex or owned Pokémon instances.
- Pokémon levels, individual XP balances, evolution, moves, abilities, forms or stats.
- Global Exploration XP/Rank authoritative balance.
- The shared Bag, item quantities, Poké currency or reward ledger.
- Guardian Pokémon ownership or the shared Guardian collection/perk configuration.
- Real-life tasks, health activity, financial records, household records, relationship records, journals or personal reflections.
- Android launcher persistence, global notifications, shared reminders or backup/restore infrastructure.
- A separate travel/journey system for real-life trips. WORLD is distinct from any future Explore/travel feature; no separate Explore module is part of the approved eight-module product. **Explore** is WORLD's own first destination (2), the Atlas and the Guild under one place, not a module.

### 1.3 Product rules

- All regions and maps are accessible from the beginning, with suitable entry-level content.
- Individual dungeons, chapters, facilities, bosses and special encounters may require relevant rank or regional progress.
- Regional campaigns are self-contained and can be played in any order.
- No humans, trainers or human institutions appear in WORLD.
- No punitive streaks, stamina lockouts, expiring essential rewards, permanent Pokémon loss, missable seasonal content or forced login cadence.
- No mandatory account, network connection, cloud save, multiplayer service or external game API.
- The game remains optional; no real-life module feature is gated behind WORLD progression.

## 2. Primary navigation and information architecture

WORLD has four primary destinations (owner, 23 November 2026; `../FEATURES/DESIGN_SYSTEM.md` 6.7). Secondary functions remain contextual rather than becoming additional top-level destinations.

| Destination | Purpose | Primary contents |
|---|---|---|
| **Explore** | Geographic exploration and requests | One place with two views behind a pill: the **Atlas** (regions, maps, settlements, routes, landmarks, dungeons and Guardian locations) and the **Guild** (rescue, retrieval, delivery, escort, investigation, challenge and story requests) |
| **Expeditions** | Main gameplay loop | Team roster, team presets, dungeon selection, active expeditions, recall and expedition reports |
| **Town** | Exploration headquarters and community | Rank summary, facilities, active team summary, Finds, Guild attention and story continuation |
| **Journal** | Discoveries and history | Research notebook, expedition history, dungeon records, recruitment history, story archive and Guardian records |

Facilities are reached through Town. Research and story history live in Journal. Team setup is available from Expeditions and may be opened contextually from a dungeon. Bag access opens the shared Bag; it is not a WORLD-owned inventory screen. **Skills** and **Finds** stay secondary places in the Sections key (reached from Town as well, so a shortcut can still open them), beside Settings, after the four primary destinations.

### 2.1 Town — exploration headquarters

Town is the player's central home within WORLD. It should feel like a functioning Pokémon settlement rather than a dense management dashboard.

Landing hierarchy:
1. Exploration Rank and next meaningful milestone.
2. Compact PMD-style headquarters scene.
3. One context-sensitive primary action.
4. Active expedition summary.
5. Finds awaiting recruitment.
6. Guild requests requiring attention.
7. Current regional story progress.
8. Facility shortcuts.

The Town page opens on the headquarters picture, as big as the width allows (the team base of the first partner from the Rescue Team games, plain, under construction or finished as the Camp grows), then the rank strip and a menu of the places in it (Facilities, Café, Kecleon Shop, Mega Stones, Swap Shop, Dojo), each on its own page with its own banner, plus Finds and Skills; Research is a Journal page, not a Town page (2.5). The primary action and the story, Finds and Guild lines of the landing hierarchy live on the WORLD menu above it, not on this page.

The primary action is state-dependent: begin the introductory adventure for a new save; prepare a team when none is active; review an expedition when teams are away; recruit a Pokémon when Finds are waiting; review a completed request when a claim is ready; or continue a chapter when a story scene is available. Do not show every available statistic and shortcut at once.

### 2.2 Atlas — regions, places and dungeons

Atlas represents the geography of WORLD. It includes the custom Pokémon-only home setting/Frontier, PMD campaigns, mainline Pokémon regions, and later Pokémon Ranger regions and selected spin-off settings.

Distinguish geographic entities:
- **Region:** a campaign/map grouping with its own identity and progress.
- **Settlement:** a community with characters, facilities, shops or story scenes.
- **Route:** a geographic connection or explorable area.
- **Landmark:** a notable location, ruin, structure or point of interest.
- **Dungeon:** an expedition destination with floor-based progression and encounter/reward rules.

A place may contain services, characters, story scenes or dungeon entrances. A dungeon is not synonymous with a map marker.

Map states should distinguish unknown, discovered, available, currently exploring, cleared, story-relevant and Guardian locations. States must not rely on color alone. Every map interaction must have an accessible list-based alternative. All regions remain selectable from day one; a map marker must not imply that the entire region is locked merely because a specific dungeon requires higher rank.

### 2.3 Expeditions — core gameplay

An expedition is a persistent, timestamp-based journey undertaken by a team of up to four owned Pokémon.

Workflow:
1. Select a region and dungeon.
2. Review dungeon floors, rank requirement, difficulty, favored types, possible discoveries and reward categories.
3. Select an available team or apply a saved preset.
4. Review team suitability and a concise explanation of estimated floor time.
5. Dispatch the team.
6. Allow the expedition to progress while the app is open or closed.
7. Settle progress and review significant events/rewards.
8. Continue or recall the team.

Team rules:
- A team contains up to four stable owned-Pokémon IDs.
- A Pokémon may be assigned to only one active expedition team at a time.
- Assignment is explicit; do not silently remove a Pokémon from another team.
- Recalled Pokémon become available for reassignment.
- Rank determines the number of expedition team slots; preserve current baseline slots unless simulation justifies a change.
- Preserve the current six saved team presets, team names and accent identity unless usability testing identifies a material problem.
- Presets must validate ownership and availability when applied; missing, released or currently assigned members are skipped with clear feedback.
- Provide a strongest-team recommendation as an optional shortcut, never as an automatic replacement for the user's choice.
- **Choosing a team that suits the dungeon (REP-054).** When picking by hand, **type suitability comes before strength**. For the chosen dungeon the app offers *Recommend team*: candidates are ranked by whether they have any of the dungeon's favoured types at all, strength within that group second (a two-type match does not outrank a one-type match); each pick shows a short reason (favoured type, coverage, strength, any limit); when the idle roster has no good match it says so and offers the best available. A recommendation is a preview the player applies, and every member stays changeable. The ranking is a selection aid only: it does not change the expedition formula in 3.2, and any change to that formula is simulated first.
- **The previous team is never cleared for the player.** It stays saved; when the chosen dungeon changes, a team that suits it poorly is marked so, and *Replace team* swaps the whole team in one action instead of removing members one by one. The manual list shows Pokémon of the favoured types first, with type filters and search, and keeps the chosen members at the top.
- `TeamAdvice` (world-core), `worldRecommend` and `worldReplaceTeam` (app-core): the Teams editor has dungeon chips, Recommend team and Replace team keys, a poor-match alert (under 33% of the team matching the favoured types) on a saved team, and a search over the whole PC; when nobody matches, the reason line says "strongest instead". Nothing is stored and the formula in 3.2 is unchanged.
- Team suitability should explain relevant type coverage, moves, abilities and dungeon modifiers without demanding competitive optimization.

Expedition status must show team identity/portraits, destination, current floor, floor count, progress since last settlement, significant discoveries and recall action. Do not simulate literal real-time combat or movement when the result is timestamp-calculated. A visual expedition feed may animate the latest state but must remain honest about what is simulated.

### 2.4 Guild — missions and requests

Guild owns WORLD request definitions, acceptance, progress and completion state. Initial categories:
- Exploration: reach a specified dungeon/floor or discover a place.
- Retrieval: obtain specified shared items through eligible expedition events.
- Delivery: deliver an item or complete an expedition to a destination.
- Rescue: find and assist a Pokémon.
- Escort: complete an expedition with a specified team size or condition.
- Challenge: meet a dungeon, team composition or strength condition.
- Investigation: reveal a discovery, event or research milestone.
- Story request: advance an authored regional chapter.

Each request shows requester, concise narrative, objective, requirements, destination, reward preview, progress and status. Distinguish one-time story/rescue requests from repeatable requests. Retain the existing three-active-mission limit as the initial behavior; review only if real usability evidence shows it creates friction. Repeatable mission availability and claim windows must be explicit. No mission should expire in a way that destroys essential progression or rewards.

### 2.5 Journal — research and history

Journal consolidates WORLD's records without becoming another task list. Sections:
- **Expedition history:** significant completed expeditions and major events.
- **Regional research:** discovered species and regional research milestones.
- **Recruitment history:** Pokémon that joined the shared collection.
- **Dungeon records:** deepest floor, clears and permanent milestones.
- **Story archive:** completed chapters, episodes and replayable scenes.
- **Guardian records:** legendary encounters and outcomes.
- **Mission history:** completed requests and their rewards.

Research records discoveries; it does not own the Pokédex. Recruited species count as caught through the shared Pokémon service. A species may be discovered in WORLD before it is recruited. Research milestones must be claimable without revisiting an old screen and must not pay twice.

## 3. Core gameplay systems

### 3.1 Expedition settlement and offline progress

Expeditions progress through deterministic timestamp-based settlement. The app calculates the completed floors when the user opens/resumes WORLD or when a relevant state transition requires settlement; no always-on process or continuous UI polling is required.

Preserve the current 12-hour away-time cap as the baseline: up to 12 hours of elapsed away-time is credited per settlement. The cap is a progression-rate boundary, not a loss mechanic. If elapsed time exceeds the cap, excess time is not credited, but previously earned progress and rewards remain permanent. Revisit the cap only with explicit simulation evidence and product approval.

Requirements:
- Deterministic floor outcomes: settling frequently or after a long absence must produce the same outcomes for the same expedition seed/state.
- Stable expedition/team/floor/reward identifiers.
- Preserve fractional elapsed time between settlements where the cap is not exceeded.
- Clock rollback must not freeze a team until the clock catches up; reconcile the settlement timestamp safely.
  - The settlement point follows a clock set back, and the moment it came from is kept (`WorldData.rewoundFrom`); when the clock reaches that moment again, each team's settlement point moves up to it, so a clock set back and forward again does not credit the same stretch twice. What a team climbs on the earlier clock is kept, so the most a back-and-forward change can add is the time really spent on the earlier clock.
- Time-zone changes must not create or erase elapsed progress; use absolute instants for elapsed-time calculations.
- Handle process death, reboot, app update, interrupted settlement, multiple active teams and repeated settlement idempotently.
- No reward or floor may be paid twice after retry, migration or restore.
- The expedition must not require the app to remain open.

### 3.2 Team strength and simplified battle identity

The final simulation belongs to the shared Pokémon battle/expedition model in `../FEATURES/POKEMON_ECOSYSTEM.md`. It must preserve meaningful canonical identity without turning idle expeditions into a competitive battle simulator.

Inputs include:
- Individual Pokémon level and relevant canonical stats.
- Type effectiveness and dungeon type modifiers.
- Moves and their role, type, power/utility and target/range abstraction.
- Abilities and relevant passive/conditional effects.
- Team size, coverage and synergy.
- Dungeon difficulty and authored modifiers.

The current baseline uses the sum of member levels, adding 20% for each member with a type favored by the dungeon. Floor time is calculated from dungeon base time divided by `1 + power / 100`, with a floor-time minimum of 25% of base; Guardian mastery and relevant legendary bonuses may further reduce time. This is a verified starting implementation, not the final battle model. Preserve its understandable explanatory output while evolving the formula through balance simulations. Skills that improve reward discovery must not silently change floor time unless explicitly documented.

**`BattleIdentity` (numbers *(tune)*):** each member's contribution is its level times (1 + 20% for a favoured type + its identity share), where the share is the sum of named parts, at most 25%: each damaging move of a type the dungeon favours +6% (at most two), one damaging move of power 80 or more +4%, a support (status) move +2%, an ability tied to a favoured type +6% or a general fighting ability +3% (the abilities World's skills use never count here), a held Leftovers or Scope Lens +4%, a Mega Stone held by its own Pokémon +6%. The moves are the owned record's moveset (`OwnedPokemon.moves`; none stored means the natural moves, the last four level-up moves by level). "How fast?" lists every part by name; a move, ability or item not in these rules adds nothing and is not said to. Not done: move effects beyond type and power, conditional abilities, held items beyond the two and the Mega Stone, and tests across level bands for the whole rank range (the economy report covers the common teams).

The final model must provide a human-readable suitability explanation and must be tested across team sizes, level bands, type matchups, abilities, moves, dungeon modifiers and rank tiers. No single species, move or type should dominate every dungeon. Broad experimentation must remain viable.

### 3.3 Exploration Rank and skills

Exploration XP and Exploration Rank are authoritative shared progression records, not WORLD-owned balances. WORLD is the sole source of ordinary Exploration XP events: completed WORLD expedition floors and approved WORLD milestones. Real-life tasks, habits, routines, health records, finance activity, household actions, contacts and GEAR utility use do not advance expedition floors or Exploration Rank.

Preserve the current six-rank structure as the baseline:

| Rank | Baseline Exploration XP threshold | Expedition teams |
|---|---:|---:|
| Normal | 0 | 2 |
| Bronze | 300 | 2 |
| Silver | 1,500 | 3 |
| Gold | 6,000 | 3 |
| Platinum | 20,000 | 4 |
| Diamond | 60,000 | 4 |

Thresholds and team slots may be tuned only after progression simulation; do not casually nerf generosity. Rank unlocks deeper dungeons, additional team capacity and relevant facilities/content. It never locks an entire region.

WORLD owns three module skills:
- **Exploration:** improves Poké reward yield.
- **Foraging:** improves berry discovery.
- **Scouting:** improves Pokémon discovery.

Preserve the current level-10 skill ceiling as a baseline. Pokémon abilities may contribute a small, transparent skill bonus while assigned to a team. Skill progression and bonuses must be understandable, testable and not mandatory for success.

### 3.4 Facilities and settlement

Facilities are useful, limited systems inside Town, not a regional city-management simulator. Preserve and refine:
- **Exploration Camp:** expedition/treasure-related bonuses and community identity.
- **Research Lab:** Exploration XP or research-related bonuses.
- **Spinda's Café:** temporary expedition bonus purchased with shared Bag berries.
- **Kecleon Shop:** purchases useful approved items using shared Poké.
- **First-use lines (17 December 2026).** Each Town page says what it does in one static line (Facilities: each says what its next level adds; Café: the brew and its cost; Dojo: "A lesson costs 200 Poké and gives 60 skill XP in the skill you pick"). They keep no "seen" state and are not tutorial ids (tutorials give eggs).
- **Croagunk Swap Shop:** exchanges berry varieties using shared Bag quantities.
- **Dojo:** improves WORLD exploration skills and team capability.

Each facility has a clear effect, level/cost preview and visible benefit. Facility spending uses the shared Poké service and items use the shared Bag. Avoid a second inventory, facility-specific currency, excessive upgrade tiers or upgrades that make core progress inaccessible. Cosmetic customization is optional and lower priority than core gameplay.

### 3.5 Dungeon events and variety

Reuse and extend the existing floor-event foundation:
- Optional side paths and forks.
- Field-move interactions based on team member capabilities.
- Environmental events and hazards.
- Springs, treasure and research discoveries.
- Choices with clear outcomes and safe default resolution when no response is provided.
- Bonus rewards and milestone events.

Events must be deterministic per expedition/floor seed. A missing capability may mean a bonus is unavailable, never that an essential route or reward is permanently lost. No event may permanently injure, delete or release Pokémon, destroy owned items, or create a punitive recovery timer. Pending choices must have bounded storage and a safe default resolution after their response window.

### 3.6 Expedition outcomes, defeat and recall

**`Outcomes` (numbers *(tune)*):** a floor is cleared, a setback or a safe retreat by one deterministic comparison of the team's power (the sum of levels, 20% more for a favored type) with what the floor asks: the dungeon's recommended power (by the rank it needs: Bronze 90, Silver 150, Gold 220, Platinum 300, Diamond 400) times floor/floors. At 40% or more the floor is cleared in full; from 20% to 40% it is a **setback** (half the Poké and Exploration XP, no treasure, find, milestone, side path or choice, no dungeon clear, a job does not move on; the members still get their Pokémon XP and berries still count); under 20% the team **turns back** and comes home safely (the expedition ends). The first floor and every Normal-rank dungeon always clear in full, so a new player with a single starter is never stuck; only Bronze rank and above can set a team back. Nothing earned is rolled back, nothing is injured or locked, the team can be sent again at once, the report and the journal say what happened, and the team page explains how far it clears in full. Moves, abilities and held items count in the power (3.2). Not done: the shared battle service.

Expeditions must have meaningful outcomes without making Pokémon disposable or turning failure into a punishment loop.

- A team may clear a floor, encounter a setback, retreat or be defeated. These outcomes are resolved by the shared expedition model and recorded against the floor's stable event ID.
- A defeated or forced-to-retreat team returns safely to Town. Pokémon are never permanently lost, injured for a real-time recovery duration, or made unavailable by a punitive timer.
- A failed floor may award reduced/partial floor rewards according to a transparent, versioned outcome rule. Do not award the full clear reward for an uncleared floor, but preserve rewards from earlier completed floors.
- Previously earned rewards, completed floors, discoveries, Finds and XP are never rolled back because a later floor fails.
- Recall is always available. Recall settles eligible elapsed progress up to the recall instant, then returns the team; it does not erase completed-floor outcomes.
- The expedition report distinguishes completed floors, setbacks/defeats, partial rewards, discoveries and the reason the team returned.
- No equipment durability, item destruction, Pokémon injury, team wipe penalty or consumable recovery requirement.

The shared battle/expedition specification owns the reusable outcome vocabulary and calculation. WORLD owns dungeon-specific modifiers and the presentation of the report. Balance simulations must cover both successful and failed expeditions.

### 3.7 Expedition presentation and optional active play

The expedition experience should communicate an adventure in progress, not just a timer and a number.

- Use a lightweight side-scrolling or tile-based expedition scene with assigned Pokémon sprites moving automatically through the dungeon. This is presentation of timestamp-settled state, not manual tile navigation or a continuously simulated battle.
- The live feed prioritizes meaningful events: floor cleared, new place/species discovered, Find created, mission objective advanced, Guardian/story event, significant reward, setback or return. Routine low-value events are summarized rather than spammed.
- A concise event history remains available in the expedition report. The live scene must not become a scrolling wall of every calculation.
- Optional active interactions may include reviewing a meaningful choice, choosing a discovered side path or using an available team capability. The expedition remains fully playable if the user does not open WORLD during progress.
- Optional acceleration may shorten remaining expedition time only through an explicit, understandable control. It must not require paid currency, create a competitive advantage in real-life modules or become necessary to receive normal rewards.
- Local day/night may influence atmosphere using device-local time. Weather and seasonal presentation are optional and configurable; no reward, encounter, story or progression may be missable because of real-world time, weather or season.
- Respect reduced motion, battery/performance limits and sound preferences. Pause scene animation when the screen is not visible.

### 3.8 Game Corner: optional speed-up minigames

Owner interest (interview, 15 November 2026; games chosen 2 December 2026): speed-up minigames are wanted, optional and lower priority than team selection. They are the explicit acceleration control 3.7 allows, modelled on the Pokémon Game Corner and on the optional minigames of idle games. They are entertainment with a time credit; they never pay anything themselves.

- **Where.** A "Game Corner" secondary place in WORLD (after the four primary places, beside Settings; `FEATURES/DESIGN_SYSTEM.md` 6.7), opened any time, with an active expedition or without. Credit goes to the team the player picks, and only an active expedition can take it; with none, the games are still playable for fun.
- **Voltorb Flip** (Game Corner, HeartGold and SoulSilver). A 5×5 board of face-down cards, each ×1, ×2, ×3 or a Voltorb. Row and column hints show each line's point total and its Voltorb count. Flipping a card banks its value. A Voltorb ends the round and keeps what was banked (nothing is lost); "Take it" ends the round at any time. One ×1 card starts face up, so no round begins with a blind guess. Banked card value gives 0 to 5 points (one point per 5 banked, 5 for finding every ×2 and ×3). Each board has a seed, a few minutes of play at most, no animation needed. Pokémon art: Voltorb, Electrode and Hisuian forms from the app's existing sprites.
- **Who's That Pokémon?** (the silhouette quiz). Five rounds: a silhouette and four names chosen from the species the player has seen in their own Dex. The silhouette is the real Showdown sprite drawn in one dark colour at render time; no art is drawn or altered by hand. Showdown's Generation 5 front sprites (not PMD) are the source, species 1 to 649 only (`assets/showdown/`, `tools/sprites/fetch_showdown.py`), so the quiz asks about those; Showdown assets are private use under the project's release gate (`FEATURES/ASSETS_AND_AUDIO.md` 10).
- **More games (owner, 3 December 2026).** The Game Corner also holds the following, all turn-based or untimed, all ending in 0 to 5 points and the same credit below; each is seeded and can be stopped at any time keeping what it earned, and uses only real game assets and Dex data:
  - **Sound Memory** (Simon): four Pokémon from the Dex the player has met; repeat their real cries in order, one longer each round for five rounds; one point per round repeated.
  - **Sprite Memory**: six pairs of Showdown sprites on twelve face-down cards; a mismatch turns back on the next flip; 5 points for a clean clear, less with misses.
  - **Ball Merge** (2048): a 4 by 4 board; two balls of one kind merge into the next (Poké, Great, Ultra, Premier, Luxury, Timer, Nest, Net, Dive, Repeat, Master); swipe or arrow buttons; points by the best ball reached.
  - **Word Guess**: a five-letter Pokémon name (species 1 to 649) in six tries, on an on-screen keyboard; any five-letter Pokémon name of any generation is accepted as a guess (answers are only the pictured ones); the keyboard keys take the colour of what the guesses have said about each letter (green, yellow, grey); 5 points for a quick solve.
  - **Guess the Pokémon**: sixteen candidates, one hidden; questions about a type, two types or evolving rule candidates out; fewer questions, more points; a wrong final guess ends the round with 0.
  - **Slide Puzzle**: a 3 by 3 slide puzzle of a Showdown sprite cut to the Pokémon's own bounds (the files are a 96 by 96 frame with the Pokémon small inside), always solvable; points by moves.
  - **Berry Sort**: four flavours of berry in four tubes plus two empty, drawn as large tubes three to a row (each berry a colour block with its picture); pour only onto the same flavour or an empty tube; Undo; points by moves.
  - **Sudoku**: the real 9 by 9 game with numbers 1 to 9 and exactly one solution (34 to 40 given). Three hearts: a wrong number is refused and costs a heart; at none the round ends. Notes, Undo, Erase (notes), a number pad that counts what is left, and Hint (fills a square, costs a point). 5 points less one per mistake and per hint, never under 1 when solved; unsolved with over half the blanks filled is 1.
  - **Layout.** The Game Corner uses the full screen width (no page padding beyond a small gutter) so boards, tubes and keys are as large as the screen allows, and every sprite is cut to the Pokémon's bounds before it is fitted.
  Not built: Picross from sprites (it would turn real sprites into generated puzzles), and the two-player and card games.
- **Credit.** Every game ends in 0 to 5 points (Voltorb Flip: banked card value mapped to points; Who's That: correct answers). Credit is `minutes = 3 + 3 × points` of extra elapsed expedition time, 3 to 18 minutes (all numbers are (tune)). Even a round with no points credits the minimum, so playing is never worse than not playing.
- **How the credit applies.** It is added to the chosen team's elapsed time at the next settlement, so floors, rewards and discoveries still come only from the deterministic settlement in 3.1, and 3.1's existing 12-hour away-time cap still governs settlement as it does for all elapsed time (this section adds no cap of its own). Credit past the expedition's last floor is dropped. Nothing is paid by a game itself (no currency, item, candy, egg or Find).
- **Soft limits only.** Nothing locks, runs out or waits: no daily limit, energy, ticket or cooldown. To keep a game from being the only thing worth doing, credit eases off gently with heavy play: within a rolling hour of games the first 3 pay in full and each further one pays 80% of the one before, never below 25% (tune). A rest brings it back to full. The player is never told they cannot play.
- **Idempotent.** Each round has a stable id; a retry, restore or interrupted settlement credits it once. The credit is stored on the expedition and removed when applied.
- **No coupling.** The games read and write only an expedition's time credit. They do not touch Plan, Care, Mint, Heal or Link, give no advantage there, and are never required for normal rewards.
- **Accessible.** Both games are turn-based, so reduced motion needs only a static reveal. A "relaxed" setting shows hints longer and keeps the silhouette tinted lighter. A round can be dismissed at any point, keeping the credit earned so far. Sound follows the sound preference.
- **Out of scope for now.** Other games (Unown slide puzzle, Berry Blend timing, a Ranger-style capture game, which stays entertainment only under `GEAR.md` 7), leaderboards, anything paid. A new game needs its own entry here.

### 3.9 Pursuits: Exploring, Gathering and Battling

Owner decision (2 December 2026): WORLD grows in three stacked pursuits, each its own place with its own progression. They are called pursuits, not layers: a layer is a map region (14.1). Exploring is everything in 3.1 to 3.8; Gathering and Battling are new.

- **Order and unlock.** Exploring is open from the start. Gathering unlocks at Bronze Exploration Rank; Battling unlocks at Gathering Rank 2 (tune). An unlock only adds a place: no pursuit is needed for the rewards of another, and nothing is missable.
- **Places.** The Expeditions place gets one row of pills, Explore, Gather and Battle (`FEATURES/DESIGN_SYSTEM.md` 6.7: related views sit behind one row of pills). A locked pursuit shows what unlocks it.
- **Sent exactly like Exploring (owner, 3 December 2026: same rules and setup, floors and screens).** All three use one flow: the pursuit's rank card, a status card for each team that is out (place, floor n of m, progress bar, time per floor, Game Corner time waiting, Recall), then the staged Place, Team, Start dispatch with Send my strongest and the same team editor (Recommend team, Replace team, search, saved teams, names and colours, up to four Pokémon). A Gathering site is drawn as its dungeon, with the dungeon's floors; a ladder is drawn as a place whose floors are its trainers and whose favoured types are the next trainer's. They differ only in what a floor pays: items for Gathering, a trainer fight for Battling.
- **Teams (owner, 3 December 2026: different teams for each pursuit).** Each pursuit has its own teams: Exploring teams follow Exploration Rank (3.3); Gathering and Battling teams follow their own rank, one at ranks 1 and 2, two at 3 and 4, three at 5 (tune). Team ids are 1.. for Exploring, 101.. for Gathering and 201.. for Battling. A team belongs to one pursuit and does only its trips; a Pokémon is still on one team at a time across all pursuits (the shared-roster rule). Recall and reassignment are always free.
- **Own progression.** Each pursuit has its own XP and rank, earned only from its own work and shown on its own screen: Exploration Rank (3.3), Gathering Rank and Battle Rank. A pursuit's rank speeds or deepens that pursuit; it never affects the others. Thresholds are set by simulation before building (tune).
- **Same settlement.** All three settle by timestamp as 3.1 does: deterministic, idempotent, the same 12-hour away cap, no always-on process, clock rollback handled the same way. No pursuit's progress or reward depends on the app being open.
- **No new currency.** Pursuits pay only what the game already has: Poké, item and berry bag entries, Pokémon XP and their own rank XP. Paid currency is never involved, and no pursuit gives an advantage in the real-life modules.
- **Game Corner credit (3.8)** applies to every pursuit: it is spent before real time on whichever trip the chosen team is on, once per round.

#### 3.9.1 Gathering

A Gathering team works a site and brings back items.
- **Sites** are places the player has already explored (a dungeon the team has cleared at least once). Each site has a table of the items it can yield (berries, evolution stones, apricorns and the like), drawn only from items that exist today (`Items`); no new items or recipes.
- **Hauls.** A team makes one haul per floor of the site, and a floor takes what it takes Exploring the same dungeon (3.2: base time divided by 1 plus power over 100, never under a quarter of the base), with the same Guardian mastery and legend speed-ups Exploring gets there, so an hour of Gathering is paced like an hour of Exploring. The floors loop; the top floor of each pass is a milestone and brings one more item (tune). Each haul draws a deterministic number of items from the site's table by seed, so settling often or rarely gives the same result. **Stones are rare** (one draw in 24, only from Gathering Rank 2: the Kecleon Shop sells a stone for 400 Poké, so a common one would out-earn Exploring); berries are the staple. **A deeper site hauls more**: a site needing Silver or Gold adds one item to every haul, Platinum or Diamond two, so the hardest places are not the worst to work (economy report, 18 December 2026, tune).
- **No failure.** A haul always yields something; a weak team is slower, never empty-handed, and nothing is lost.
- **Gathering Rank** comes from hauls. A trip uses the rank it started with, so settling often or rarely gives the same hauls; a new rank applies from the next trip. Higher rank widens a site's table (rarer items), raises haul size a little and adds site choices. No item is only available from Gathering that the player needs to progress.
- **What a site can find.** The site list shows, for each site, the items it can yield at the player's Gathering Rank as icons with names, and the items a higher rank adds ("From Gathering Rank 2: ..."), so the player knows what a site is worth before sending a team.
- **Report.** The report lists hauls and items, like the expedition report. It appears in the same Report card as an expedition's, headed by the number of hauls, with each kind of item and its count.

#### 3.9.2 Battling

A Battling team fights a ladder of opposing Pokémon teams, automatically. **No humans (section 2 and Bible 6; owner, 12 December 2026, review question 3A):** the ladders were the games' gym leaders, kahunas and a champion; each is now a team of Pokémon named after its strongest member in the PMD style ("Team Onix, the rock team of Pewter City"), with the same species and levels, so saved progress and the numbers are unchanged.
- **Ladder.** Each region that has a ladder has teams of rising strength: Kanto, Johto, Hoenn, Sinnoh, Unova, Kalos, Alola, Galar and Paldea. Rescue Team, Explorers and Hisui have no ladder. A region's ladder opens at a Battle Rank: Kanto and Johto at 1, Hoenn and Sinnoh at 2, Unova and Kalos at 3, Alola and Galar at 4, Paldea at 5 (tune); a locked ladder says what it needs. The Battle place lists one region's ladder at a time, with region chips like the Gather place. A team is a floor: the status card shows fight n of m. A team is fixed (species, levels), taken from the team a gym leader, kahuna or champion of that region's games fields, and named "Team <its strongest member>" with its type and home place as its title; never generated art, never a human name.
- **Automatic.** No move or turn input: a fight is resolved by comparing your team's power to the opposing team's with the same deterministic calculation as 3.2 and `Outcomes`, at each interval. Each fight is a short event in the report with the opposing team's name and the result. The Report card lists each fight (beaten, or lost and home safely) and the bonus of a first win.
- **A loss is not a punishment.** A team that loses returns home safely with the partial rewards earned so far (3.6): no injury, item loss, durability or lockout. It can go again straight away or with a better team.
- **Rewards:** Poké, Pokémon XP and Battle Rank XP per win, and a one-time bonus for each team first beaten (an existing item or berry). **A ladder already beaten can be fought again** from its first team (rematch): a sixth of the Poké, the base Battle XP only and no bonus item, so Battling stays worth an hour after the first clears without out-earning Exploring (economy report, 18 December 2026). A fight takes the time of an average floor (base 30 minutes, to a quarter of that at most). Numbers come from the economy simulation (tune); nothing is paid twice after retry or restore.
- **Out of scope for now:** manual battling (an optional Game Corner style minigame may be added later), PvP and leaderboards.

Balance must be simulated for all three pursuits together (`game-rules`): an hour of Gathering or Battling should be worth about the same as an hour of Exploring, so no pursuit is the only sensible choice. Changing what a pursuit pays changes `RewardRules.VERSION` and the golden vector when it is built.

## 4. Story and regional campaign architecture

WORLD has a gameplay progression system and a narrative experience. They complement each other; neither should make the other inaccessible.

### 4.1 Opening — Mythical Invitation

The opening is a simple Mythical-led adventure/tutorial, not a prophecy, chosen-one premise, universal catastrophe or mandatory overarching mystery. The custom home setting is Pokémon-only.

Mew's prank/welcome introduces the player and selected buddy to exploration. The opening naturally teaches the first dungeon, a request, team registration, expedition dispatch, settlement and recruitment. If satisfied with the pair's adventure, Mew chooses to join the shared collection. This is a permanent story/recruitment outcome and must be replay-safe.

Additional Mythical episodes may be introduced by Hoopa, Celebi, Jirachi, Victini, Shaymin, Darkrai, Marshadow and other suitable characters. Each episode has its own personality and adventure premise. Mythicals may act as tricksters/catalysts for dreams, memories and dimensional travel, but do not need a shared organization or master plan. Main plot remains low priority compared with regional adventures and PMD gameplay.

### 4.2 Player and buddy roles

The user is the player/Witness; there is no user avatar and no Pokémon avatar representing the user. The selected buddy is the visible recurring companion. The buddy can be changed to any owned Pokémon at any time, without resetting story, team or regional progress. Initial buddy selection follows the Product Bible and shared Pokémon specification.

Dialogue is authored for the buddy role and remains coherent when the selected Pokémon changes. Species-specific scenes use explicit authored variants or neutral role dialogue; do not mechanically rewrite a character-specific plot to fit a new species. Buddy choice is narrative/visual, not an unfair gameplay advantage.

### 4.3 Campaign families and content order

- **Custom Frontier:** original Pokémon-only home setting and tutorial environment.
- **Rescue Team:** distinct retelling inspired by Pokémon Mystery Dungeon: Red/Blue Rescue Team.
- **Explorers:** distinct retelling inspired by Explorers of Time/Darkness/Sky.
- **Mainline regions:** Kanto, Johto, Hoenn, Sinnoh and later regions as authored.
- **Additional PMD settings:** other Mystery Dungeon worlds and regions as content is developed.
- **Ranger regions:** Fiore, Almia and Oblivia, after the PMD/mainline foundation.
- **Selected spin-off settings:** only where the setting offers a coherent Pokémon-led adventure.

Rescue Team and Explorers remain separate, recognizable campaign experiences. Mainline stories are reinterpreted as Pokémon-only adventures, preserving recognizable characters, personalities, relationships, locations, conflicts and major events without copying the original games scene-for-scene. Do not require one universal chronology or forced crossover. Each campaign has independent chapter and completion state; shared collection, rank and achievements provide continuity.

All regions/maps are accessible from day one, with entry-level opportunities. Deeper content unlocks through relevant regional story progress, Exploration Rank and milestones. There is no mandatory regional travel order or travel timer.

### 4.4 Story runtime and presentation

Reuse the current story DSL/runtime, scene models, branch execution, resume state and archive foundations. Support:
- Dialogue with authored character portraits and expressions.
- Staged group scenes.
- Scripted dungeon interactions and sequences.
- Cinematic scenes for significant events.
- Background and environment changes.
- Scripted sprite movement and expressions.
- Narration, dialogue, sound effects and Pokémon cries. The engine adds sounds on its own (`StoryCues`: the emote clips of the Mystery Dungeon games for a speaker's changing face and for emotes, the stairs on entering a dungeon, a rumble under a long shake, wind, fire or electricity for a cold, fiery or stormy place, a tick on advancing a line), a script can name any `Sfx` with `sound("NAME")` (the Explorers of Sky cutscene clips are `STORY_*`, levelled to sit with the cries), and a cry takes a small voice (`CryVoice`): a stable detune of its own and a pitch and speed for the line's feeling, never more than 15% from the recording, a level by feeling and distance (default 100%, loud 120%, low 80%, injured 95%, seriously injured 85%; near, medium, far), and the cry of a speaker whose face turns strongly plays just before the face changes. Not built: a modulation curve over the cry's length (the report's "stroke") and cries guided by voice acting, which need the cries re-rendered offline, not a player setting.
- **Staging in the manner of the Mystery Dungeon cutscenes (owner, 30 November 2026).** Events that happen at the same time (`together`: two characters walk while a third turns and the camera pans; the group ends when its longest part does; a line, choice, branch or background change never sits inside one, and a character is given one job per group). A scripted camera on ground maps (`camera(x, y)` pans to a cell, `cameraAuto()` follows the characters again; other scenes ignore it). Character actions: asleep until woken (`sleep`, `wake`, with the games' sleep and wake animations), and short acts: hop, spin, pose, deep breath (the real sprite animations of the character) and nod or shake the head (a small movement of the sprite). Line voices: `say`, `think` (italic, pale blue), `shout` (bold, quick) and `whisper` (soft, slow), and `{pause}` inside a line holds the typing for a beat. Screen tints (`tone`: dawn, dusk, night, dread, storm, dream; a colour laid over the scene, never drawn art). Skip lands on the same end state as playing every event; Reduce motion plays none of the motion. Music, weather particles and camera zoom are not part of this (no licensed music source; no drawn effects).
- Branches, conditional lines, callbacks and flags.
- Scene/episode resume, replay and archive completion state.

Every scene must be validated for valid references, reachable branches, safe defaults, valid reward actions and resumability. Scenes can be skipped and replayed. Playback is never a reward gate; replay must not re-award recruitment, items, currency, XP or mission completion. Dialogue must be authored, character-consistent, emotionally coherent and natural. Avoid generic exposition and generated filler.

## 5. Pokémon acquisition and reward contracts

### 5.1 Exploration Finds — WORLD acquisition identity

WORLD's Pokémon acquisition method is **Exploration Finds**. A wild Pokémon discovered during an expedition becomes a Find awaiting the user's decision; it is not an egg and does not use a hatch scene.

Flow:
1. A deterministic expedition floor encounter identifies a species and records the encounter.
2. The species is added to WORLD's regional research notebook as discovered.
3. A Find record is created with stable identity, species/form, dungeon, floor, time and encounter provenance.
4. The Find appears in Town and Journal.
5. The user chooses to recruit it.
6. Shared Pokémon service creates one persistent owned instance with acquisition source `WORLD / Exploration Find`.
7. WORLD marks the Find as recruited/closed and records the shared owned-Pokémon ID.

Finds do not expire, disappear because the user was absent, consume a party slot automatically or replace another Pokémon. Recruitment is a deliberate action. Duplicate species are allowed as separate individuals. The species can count as discovered before recruitment, but it counts as caught/owned only after the shared service confirms creation.

Regional pools are configured per dungeon/region/floor. Regional forms retain canonical form identity. Mythical and legendary Pokémon are primarily story, investigation or Guardian acquisitions, not ordinary random floor finds. Cross-regional species require a permanent, justified special encounter.

Each dungeon's card shows **Pokémon found here**: every species in its wild table (all floors), most common first, each marked caught (a Poké Ball, the Dex's caught state: owned now or caught before) or not caught yet, with a count such as "3 of 7 caught". The list is read from the wild table, never from the save, so it is the same before and after a run. (Owner request, 18 December 2026.)

A Find in a region's layer takes that region's form (`RegionalForms`): Alolan forms in Alola, Galarian in Galar, Hisuian in Hisui (White-Striped Basculin included) and Paldean in Paldea. The wild table plus evolution covers every regional form in its home layer, so every regional form can be obtained there, and recruiting the Find grants the form (`Find.formIdentifier`). Legendary and mythical Pokémon still never appear as ordinary floor finds.

### 5.2 Individual Pokémon XP — approved distribution rule

Every owned Pokémon that actively participates in an expedition receives the full individual Pokémon XP award for each eligible completed floor. The XP award is **not divided** among team members. Every participating member receives the same base floor award, subject only to explicitly documented shared progression modifiers that apply equally or to a clearly specified individual effect.

- Only members assigned to the team for that floor receive the award.
- Pokémon outside the expedition receive no individual expedition XP.
- Recalled, removed or unavailable members do not receive XP for later floors they did not participate in.
- Each floor award is tied to a stable event ID and is idempotent.
- Individual Pokémon XP is written through the shared Pokémon progression service; WORLD does not maintain a shadow Pokémon XP balance.
- Exploration XP/Rank is a separate shared progression track and is awarded once per eligible floor, not once per participating Pokémon.
- Exact XP amounts and modifiers are tuning data owned by the shared progression/economy specification and must be validated through simulation. Generous progression is preferred; do not add a participation split or catch-up penalty.

### 5.3 Reward categories and delivery

WORLD may generate:
- Exploration XP for shared Exploration Rank.
- Individual Pokémon XP for participating team members.
- Shared Poké.
- Shared Bag berries and approved items.
- Treasure boxes, whose opening and contents use shared item/reward services.
- Rare Candy and other approved progression items.
- Exploration Finds.
- Research, mission, story and milestone rewards.
- Guardian recruitment and approved shared Guardian perks.

WORLD creates reward events; the shared economy/progression services validate, ledger and deliver them. A pending reward claim is a delivery state/reference, not a separate spendable balance or inventory. Reward events use stable idempotency keys such as `world:<teamId>:<expeditionId>:<floorIndex>:<rewardType>` and include source, rule version, timestamp and relevant opaque entity references.

Reward design:
- Generous, legible and validated over long-run simulations.
- No daily login requirement, punitive absence mechanic or expiring essential reward.
- No arbitrary cooldown solely to slow collection.
- No Pokémon purchases, breeding, trade requirement or seasonal exclusives.
- No real-life essential functionality gated by Poké or WORLD rank.
- Explain guaranteed, milestone and chance-based rewards separately.

### 5.4 Guardians

Guardians are major legendary Pokémon associated with regional campaign climaxes or special permanent investigations. Their lifecycle:
1. A story/challenge becomes available through relevant campaign progress.
2. The player completes requirements and encounters the Guardian.
3. Encounter outcome is recorded once.
4. Shared Pokémon/Guardian service grants the canonical Guardian/owned identity without duplicate ownership.
5. WORLD records the story and Guardian outcome.
6. Shared progression configures approved Guardian perk effects and rank-gated slots.

A Guardian's perk may benefit WORLD or another module only through the shared Guardian system and the receiving module's approved contract. WORLD cannot directly modify another module's private data.

## 5.5 Expanded Pokémon gameplay and item systems

WORLD is the primary player-facing home for the expanded mainline, PMD and Ranger-inspired Pokémon activities. The shared Pokémon domain remains authoritative for owned Pokémon, abilities, natures, moves, evolution, held-item assignments, item inventory, item effects and reward settlement. WORLD owns the presentation and local gameplay state for expeditions, shops, crafting, jobs, contests, Pokéathlon, Berry Garden, cooking, camps, fossils, raids/boss variants, outbreaks, research encounters and Ranger-style field interactions.

The approved staged scope and its rules (persistent reusable held items, source-backed item acquisition, the shared transformation framework, shared abilities, natures, moves and Ribbons, offline jobs) are `../FEATURES/POKEMON_ECOSYSTEM.md` Section 20. Contests, Pokéathlon, camps, cooking, Berry Garden, fossils, outbreaks, raids, Secret Bases and Ranger field mechanics are optional Pokémon activities and do not depend on personal health, financial, relationship, diary or household data.

WORLD facilities may expose shops, training, item refinement and crafting, research and activity interfaces, but all inventory mutations go through the shared inventory and economy services. Essential evolution and progression materials need reliable acquisition paths. No WORLD-only Bag, currency, friendship meter, collection or item ownership model.

## 6. Data ownership, relationships and persistence

### 6.1 Ownership matrix

| Data | Authoritative owner |
|---|---|
| Team definitions, presets and assignments | WORLD |
| Expedition state, timestamps, floor index and settlement state | WORLD |
| Dungeon/place/region progress | WORLD |
| Mission/request definitions and progress | WORLD |
| Regional story, chapter, branch and playback state | WORLD |
| Research notebook and expedition journal | WORLD |
| WORLD skills and facilities | WORLD |
| Finds and recruitment status | WORLD until shared recruitment succeeds |
| Canonical species and forms | Shared Pokémon system |
| Owned Pokémon instances, individual level/XP, moves, stats and evolution | Shared Pokémon system |
| Pokédex and caught state | Shared Pokémon system |
| Exploration XP and Exploration Rank | Shared progression service; WORLD is the eligible source of ordinary XP events |
| Bag and item quantities | Shared economy |
| Poké balance and spending | Shared economy |
| Reward ledger and idempotency | Shared economy/reward service |
| Guardian ownership and perk slots | Shared Pokémon/progression system |
| Android notifications and delivery | Shared reminder/notification infrastructure |
| Backup, restore, encryption and export | Shared data lifecycle architecture |

### 6.2 Cross-module relationships

| Module | Permitted relationship |
|---|---|
| PLAN | Pokémon acquired/developed through PLAN may be assigned to WORLD teams. PLAN tasks/focus do not advance WORLD expeditions or Exploration Rank. |
| CARE | Shared Pokémon and Bag berries may be used by CARE. CARE journal, mood, Diary Card and routine content never enters WORLD. |
| HEAL | Field Research acquisitions enter shared collection. Health records, measurements, diet, sleep, symptoms and medical information never enter WORLD. |
| MINT | No finance records, balances or transactions enter WORLD. |
| BASE | No chores, inventory, maintenance or household notes enter WORLD. |
| LINK | No contact data, relationship notes or personal correspondence enter WORLD. |
| GEAR | May provide navigation shortcuts only; utility use produces no WORLD progression/rewards. |
| Launcher | Read-only projection of WORLD rank, team state, Finds and approved scene state; launcher does not own WORLD records. |

WORLD does not receive sensitive real-life data. The fact that a Pokémon was acquired through HEAL or CARE may be retained as non-sensitive acquisition provenance in the shared Pokémon record, but the underlying activity and private record are not exposed to WORLD.

### 6.3 Logical persistence model

The following is a logical ownership model, not a mandate to create one table per node:

```text
WorldState
├── ExpeditionTeams
│   ├── TeamIdentity
│   ├── AssignedPokemonIds
│   └── ActiveExpedition
├── RegionProgress
│   ├── PlaceAndDungeonRecords
│   ├── DiscoveredPlaces
│   ├── StoryProgress
│   └── GuardianProgress
├── MissionProgress
├── WorldSkills
├── FacilityProgress
├── ResearchRecords
├── ExplorationFinds
├── PendingRewardDeliveryReferences
├── ExpeditionJournal
└── StoryPlaybackState
```

Use stable IDs, versioned schemas and transactional updates. WORLD may keep opaque references to shared owned-Pokémon IDs, reward event IDs and shared service receipts; it must not duplicate canonical shared records. Migration must preserve historical WORLD state and reconcile legacy balances/items exactly once.

## 7. Reminders, notifications and Android integrations

### 7.1 Notifications

WORLD notifications are optional, event-driven and rate-limited. Candidates:
- A mission/request is complete and ready for review.
- A meaningful expedition milestone has occurred.
- A new Find is waiting, if the user enables this notification.
- A story/Guardian milestone is available.

Do not notify for every floor, berry, minor item or routine reward. Notifications are never required to preserve, settle or claim rewards. Group/coalesce multiple events into a concise summary.

WORLD registers requests through the shared notification/reminder infrastructure and uses the shared notification delivery contract. It does not create a separate scheduler or override global quiet hours. Module-specific notification preferences belong to WORLD settings; global permission, quiet hours, delivery, reboot recovery and action routing remain shared.

### 7.2 Widgets, launcher and deep links

Preserve and improve the WORLD Android widget and launcher integration. Widget content may include rank, active teams/destinations, significant Finds and ready requests. It is a read-only projection and may deep-link to Town, Atlas, Expeditions, Guild or Finds. It must not duplicate WORLD persistence or reward logic.

Deep links must validate that the referenced record still exists and route to a safe fallback if it has been removed or migrated. No sensitive module data appears in widget or launcher surfaces.

### 7.3 Network, permissions and external services

WORLD works without an account or internet connection. It requires no location permission, account, multiplayer server, cloud save, social service or external Pokémon API. All required region, dungeon, story, species-pool and art metadata is packaged locally or imported through the approved app update/content process. If future optional external content is proposed, it requires a separate privacy, licensing, offline and dependency review.

## 8. Visual presentation

WORLD uses the immersive presentation intensity defined in `../FEATURES/DESIGN_SYSTEM.md`. It may use PMD scene composition, character portraits, expressive dialogue panels, pixel environments, sprites, tile maps and contextual sound, while retaining shared typography, spacing, tokens, borders, buttons, dialogs, interaction states and accessibility behavior.

Components, tokens and accessibility behavior are `../FEATURES/DESIGN_SYSTEM.md`'s (dialogue boxes, portraits, rows, progress indicators, dialogs and bottom sheets). WORLD-specific rules:
- Use actual PMD dialogue-box geometry; do not make every value or row a dialogue box. Panels are content-driven, with no fixed speech-bubble dimensions.
- Use system typography for long descriptions, dense data and accessibility-critical text; pixel fonts only for short accents or authored game dialogue.
- Preserve original pixel-art dimensions and nearest-neighbor rendering; nine-slice borders without stretching corners.
- Portraits, background changes and scripted sprite movement are for narrative emphasis, not decoration on every utility surface.
- Keep the primary action obvious; progressive disclosure for advanced controls. Avoid dashboard clutter, redundant captions, nested boxes and repeated reward fanfare.
- Sound effects, cries and music have separate controls; essential information never depends on sound.
- The map has a text/list alternative; color is never the only state indicator; long press, drag, swipe and timed choices have alternatives. Verify phone, landscape where relevant, tablet/foldable and narrow/wide layouts.

## 9. Privacy, security and data lifecycle

- WORLD stores only WORLD game records and opaque references to shared entities.
- No health, financial, CARE, BASE or LINK record content is copied into WORLD logs, story flags, reward events, notifications, widget text or analytics.
- No account, cloud sync, telemetry or third-party transmission is required.
- Notification text is concise and must not reveal unrelated private information.
- Reward logs include game event provenance, not sensitive real-life source data.
- Backup/restore and export use shared data lifecycle services. WORLD must support schema migration, interrupted restore and integrity validation.
- Imported/restored records must not replay rewards, recruitment, story grants or mission claims.
- Asset provenance/licensing is tracked separately; assets without clear distribution rights are not bundled in a public release.

## 10. Ownership rules for reuse and migration

Reuse and refactor `world-core`; never rewrite the expedition engine. WORLD-owned Poké, Exploration XP/rank derivation and permanent item or treasure inventory are retired in favour of the shared economy, progression record and Bag; WORLD keeps only its source events and pending delivery references. WORLD mutates shared Pokémon only through the shared progression and recruitment APIs. Do not discard pending reward state until all outstanding rewards are reconciled, and do not remove legacy storage before migration fixtures prove the data is represented in the new owners. Settlement is driven by WORLD entry, resume and persisted timestamps, never by UI polling. The open ownership item (World's own `xp` and `treasure`) is in 14.8.

## 11. Priorities

WORLD work follows the dependency-first roadmap in the Implementation Guide. Do not broaden campaign content while shared ownership and migration remain unresolved. Order of what is open:

1. **Deeper expedition gameplay (P2):** the shared battle-strength model for idle resolution (stats, types, moves, abilities, dungeon modifiers); more field moves, floor events, choices and side paths; useful Poké sinks; simulation of rank progression, team balance, XP, rewards, rarity and the long-run economy. Exit: team composition matters without competitive micromanagement; progression stays generous, understandable and sustainable.
2. **Regional content expansion (P2):** authored PMD and mainline coverage in a sustainable sequence, further PMD settings and permanent legendary investigations, then the Ranger regions (Fiore, Almia, Oblivia); settlements, routes, dungeons, regional rosters, missions, Guardians and postgame. Exit: every released region has coherent geography, regional availability, entry-level content, deeper progression, missions and authored story identity.
3. **Polish and release QA (P0 before release):** asset provenance and licensing review; offline settlement, restore, migration and duplicate-reward tests; widgets, launcher deep links and optional notifications; light/dark, TalkBack, font scaling, reduced-motion and touch-target review; battery, memory, rendering and large-save profiling; physical-device acceptance. Exit: no unresolved critical data, reward, privacy, accessibility, licensing, lifecycle or performance defects.

## 12. Acceptance criteria

> Boxes checked against the code in 0.236.0 (23 November 2026): a tick means built and found in the code; an unticked box says what is missing.

### Gameplay and progression
- [x] New save can complete the Mythical-led opening tutorial.
- [x] Teams can be created, edited, saved as presets and dispatched.
- [x] No Pokémon can be assigned to conflicting active teams.
- [x] All regions are accessible from day one at entry-level depth.
- [x] Expeditions progress while the app is closed and recover after process death/reboot.
- [x] Same seeded expedition produces the same floor outcomes regardless of settlement frequency.
- [x] Offline cap is transparent; no earned progress is removed.
- [x] Every participating Pokémon receives the full individual XP award per eligible completed floor; award is not divided.
- [ ] Exploration XP/Rank is awarded once per floor through shared progression. — partial: the rank record is shared, but WorldData still keeps its own Exploration xp (14.8)
- [x] Finds are permanent until the user recruits them; recruitment creates one shared owned instance.
- [x] No egg or hatch scene is used for WORLD recruitment.
- [x] Story, mission and Guardian rewards are replay-safe.

### Shared ownership and economy
- [x] One shared Pokémon collection and Pokédex.
- [x] One shared Bag and item quantity source.
- [x] One shared Poké balance.
- [ ] One authoritative Exploration XP/Rank record. — partial: WorldData still keeps its own Exploration xp beside the shared rank record (14.8)
- [x] Individual Pokémon XP is stored only by shared Pokémon progression.
- [x] Reward processing is idempotent across retries, migration and restore.
- [x] No pending reward is spendable as a parallel inventory.
- [x] Guardian ownership/perks use shared services without duplicate Pokémon.

### Story and content
- [x] Mew opening is separate from regional campaign progression.
- [x] Mythical episodes are optional and self-contained. — the seven follow-up Mythical episodes are authored (14.6); the rewritten Explorers chapters 5 to 8 and the regional adaptations remain (REP-037)
- [x] Rescue Team and Explorers remain separate.
- [x] Campaigns can be played in any order.
- [x] Dialogue is authored and character-consistent; no human characters.
- [x] Scenes can be skipped, resumed and replayed.
- [x] Buddy switching does not reset story or change gameplay advantage.
- [x] Replay cannot re-award recruitment, currency, items, XP or mission completion.

### Privacy, offline and reliability
- [x] WORLD works without account, network, location permission or external service.
- [x] No health, finance, CARE, BASE or LINK content enters WORLD records, logs, notifications or reward events.
- [x] Save migration and backup/restore preserve WORLD progress and do not replay rewards.
- [x] Repeated settlement and interrupted operations are idempotent.
- [ ] Notifications are optional, rate-limited and use shared delivery/quiet-hours policy. — partial: the one job alert is optional and settled once; it runs on AppAlerts, not the shared reminder/quiet-hours scheduler (REP-011 keeps it there by design)
- [x] Widget and launcher surfaces are read-only projections.

### Presentation and accessibility
- [x] Shared PMD dialogue-box language is consistently applied.
- [x] Pixel art remains crisp and correctly scaled.
- [x] No unnecessary dashboard clutter, redundant captions or nested containers. — the menu now states each fact once through `WorldDigest` (14.9); a full TalkBack/font-scale design review of every WORLD screen is still REP-048's to record
- [ ] Light/dark themes, enlarged text, TalkBack and reduced motion pass. — partial: themes and reduced motion ship; the TalkBack and font-scale pass is not recorded (REP-048)
- [x] Maps have accessible non-map alternatives.
- [x] Sound is optional and never carries essential information.
- [ ] Phone and larger responsive layouts remain usable. — not verified: no phone or larger-screen pass is recorded (REP-033)

## 13. Source-of-truth relationships

Shared persistence, transactional reward delivery, backup/restore, legacy save migration and recovery follow `../ARCHITECTURE/DATA_AND_MIGRATIONS.md`. WORLD owns adventure progress but not canonical Pokémon ownership, Bag, currency or the shared reward ledger.

- Product-wide intent and module ownership: `../PRODUCT_BIBLE.md`.
- Delivery order and status: `../IMPLEMENTATION_GUIDE.md`.
- Shared Pokémon collection, progression, battle identity, acquisition, economy and reward ownership: `../FEATURES/POKEMON_ECOSYSTEM.md`.
- Expanded item acquisition, persistent held-item rules, abilities, moves, transformations and optional Pokémon activities: `../FEATURES/POKEMON_ECOSYSTEM.md` Section 20.
- Shared PMD visual language and components: `../FEATURES/DESIGN_SYSTEM.md`.
- Shared notification/reminder delivery: `../ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md#9-shared-reminder-and-notification-architecture`.

This file is the single WORLD requirements source. Do not maintain parallel WORLD feature specifications with conflicting ownership or behavior. The story documents (`docs/world-story-*.md`) and the source code are references; when they conflict with the approved Product Bible or this specification, the current approved specifications take precedence.

## 14. Mechanics (rules and numbers)

The rules the code implements today, which code comments cite as the World rules. Numbers are starting values *(tune)*; the year-long simulation is `./gradlew :world-core:simulateWorldEconomy` (re-run it after any World number changes), and every reward source is in `docs/economy.md`.

### 14.1 Layers and dungeons
- A **layer** is data, not a new game: `WorldLayer` on `DungeonDef`. The layers are the two Mystery Dungeon arcs (Rescue Team, Explorers) and the mainline regions Kanto, Johto, Hoenn and Sinnoh, with Unova, Kalos, Alola, Galar, Paldea and Hisui added after them (14.7, decision 5; `WorldLayer`). Each has its own map picture, markers, story chapters and Guardians; teams, rank, Poké, Bag and Camp are shared. One layer shows at a time behind a switch on the map screen.
- Every layer is open on the first day; each dungeon keeps its own rank gate (and a story-chapter gate within its layer: chapters open by rank and by how many different dungeons of that layer were cleared, so one cheap dungeon cannot be farmed; clears in one layer never advance another's).
- A mainline layer's wild tables follow its regional dex, written by hand per dungeon from the species' habitats; its species are found only there. Finds are recruited, never hatched. Only Pokémon that can hatch are found: legendaries and mythicals never turn up as floor finds, they come from quests.
- A dungeon has floors, a base floor time (30 minutes for the first up to 4 hours for the end of a story), a rank gate, favoured types, a wild table and milestone rewards (a berry at the middle floor; Rare Candies 1 to 8 and Poké 100 to 4,000 at the top). Clears are counted per dungeon.
- Mainline layers have nine dungeons each, floors and rank rising together (5 Normal, 8 Normal, 10 Bronze, 12 Silver, 12 Silver, 14 Gold, 16 Gold, 18 Platinum, 20 Diamond; Sinnoh is 5, 8, 10, 12, 14, 16, 18, 18, 20). Kanto: Viridian Forest, Mt. Moon, Rock Tunnel, Pokémon Tower, Power Plant, Seafoam Islands, Mt. Ember, Victory Road, Cerulean Cave. Johto: Sprout Tower, Ilex Forest, Union Cave, Ruins of Alph, Slowpoke Well, Mt. Mortar, Burned Tower, Whirl Islands, Tin Tower. Hoenn: Petalburg Woods, Granite Cave, Meteor Falls, Mt. Chimney, Shoal Cave, Seafloor Cavern, Cave of Origin, Victory Road (Hoenn), Sky Pillar. Sinnoh: Eterna Forest, Oreburgh Mine, Wayward Cave, Old Chateau, Iron Island, Mt. Coronet, Victory Road (Sinnoh), Spear Pillar, Distortion World. The last dungeon of a layer is its Guardian's. The Mystery Dungeon arcs end in the Temporal Tower, with the post-story Distortion Rift (25 floors) after it.
- Pacing: a region's early dungeons pay about like Tiny Woods and its late ones about like the Temporal Tower, so a new layer never dwarfs or trivialises the others. Each new layer gets its economy simulation first.
- Maps are the official game maps built from the games' own tiles (`assets/world`), drawn at an integer scale with no smoothing, with markers (yellow open, green cleared, grey not yet open) and fog laid over in code; the Mystery Dungeon map reveals in eight stages as dungeons are cleared. A dungeon without its own Explorers of Sky tileset borrows the closest Red Rescue Team tileset.

### 14.2 Floor rewards and speed
- Per floor: Exploration XP = (4 + floor) times the Research Lab and Café bonuses; Poké = (5 + 2 x floor + 0 to 4) times the Exploration skill bonus; a berry 70%; a treasure box 6% (silver at the middle, gold near the top); a wild Pokémon find 3%.
- Floor time = dungeon base time divided by (1 + power / 100), never under a quarter of the base; Temporal Mastery (the home Guardian) cuts a tenth and a Guardian's own boost applies in its layer, capped at 50% in all. Skills, facilities and the Café never change floor time.
- Pokémon that leave the collection leave their team automatically; a Guardian may join a team while idle (not on a team, not slotted). The team picker shows the 20 strongest idle Pokémon, and "Send my strongest" picks the best team for the dungeon, favoured types included.
- Abilities help skills: each team member with a helpful ability (Pickup or Honey Gather for Foraging, Keen Eye for Scouting, Swift Swim or Run Away for Exploration) counts as a skill level, at most 3 in all.

### 14.3 Skills, facilities and research
- Skills (level 0 to 10, XP to reach a level = 30 x level squared), raised by use and by the Dojo: **Exploration** +2% Poké per level, **Foraging** +1% berry chance per level, **Scouting** +0.3% find chance per level.
- Facilities (five levels each, cost = base x 3 per level already built): **Camp** (base 400 Poké) +1% treasure chance per level, its yard shows the Pokémon recruited from finds; **Research Lab** (base 600) +10% Exploration XP per level.
- **Spinda's Café:** three berries from the Bag make a 3-hour brew (+30% Exploration XP, +5% treasure chance, +1% find chance). **Kecleon Shop:** Poké buys every evolution stone (400), a Link Cord (500), an Everstone (300), trade and held evolution items (500) and held perks (500; the Shiny Charm 1,500), plus a five-offer shelf that changes each day. Every Mega Stone is always sold too, on its own Mega Stones shelf (2,000 Poké, ten to a page in Town): all 99 Mega forms' stones, one each, and the daily five never carries them. Candies and berries are the Poké Mart's, not sold here (Rare Candy 5 Poké; no candy has been sold here since 0.187.0). Opening a silver or gold treasure box can also yield a Mega Stone (3% and 10%; only a stone the player does not own yet is picked). **Croagunk Swap Shop:** three berries of one flavour for one of another. **Dojo:** 200 Poké for 60 skill XP in a chosen skill.
- **Research:** species discovered while exploring count towards milestones at 3, 6, 10, 15, 25, 35 and 45 species, each paying Poké, berries or Rare Candies (100 Poké; 200 and 3 Sweet berries; 400; 800 and 1 Rare Candy; 1,500; 3,000 and 2; 6,000 and 3).

### 14.4 Floor events, choices and modifiers
All three are deterministic from their seed (dungeon, team, trip, floor), have their own random stream, only ever add, and are never needed for a story or Guardian.
- **Floor events:** one floor in ten (never the first) has one. Seven are opened by a field move (Cut, Surf, Rock Smash, Strength, Flash, Dig, Fly) that a team member learns and can use from level 10; four hazards (fumes, a heat vent, ice, static) are weathered by a team with a member of the matching type; a traveller needs nothing. The reward is berries, Poké, XP or treasure. A team that cannot open one goes around at no cost.
- **Choices:** 4% of floors from the third offer a fork or a spring with two safe rewards. At most 3 wait at once (a fourth takes the default at once); each waits 12 hours and an unanswered one takes the first option. Each choice is its own record.
- **Dungeon modifiers:** about a third of (dungeon, UTC day) pairs have one, each floor using the day it was climbed: +20% Poké, berries easier (+20 points), treasure (+4 points), or finds (+1 point). Rewards only.

### 14.5 Missions (jobs)
- The board opens at story chapter 2 of the home layer; three jobs at a time. Kinds: Explore, Find items, Rescue, Deliver, Escort (a team of a size), Defeat (a team power), Investigation, Challenge and Story. A job is one-time, ordinary (back after 14 days, so repeating is no faster than exploring), weekly (7 days) or the daily berry run (1 day, coming back at the player's midnight). The board states why a job is unavailable (rank, already done, days left).
- **Finished-job alert (Android):** when a team will climb to a job's floor, one alarm is set for the earliest such moment (`WorldSim.jobsDoneAt`, `WorldAlerts.nextJobDone`; Settings, on by default); it settles World and names the finished job or how many are ready. Berry jobs have no forecast. **Settlement moment:** opening WORLD, the app returning to the foreground (`MainActivity.onResume`) and one inexact idle-safe alarm at the next due floor (`WorldSim.nextFloorAt`, `WorldAlerts.nextFloorAt`, `AppAlerts.Kind.EXPEDITION`) are the only moments that settle. The floor alarm is silent (floor payouts are routine; the report waits in World) and reschedules itself from the settled save. There is no poll loop and no timer on the World screen: elapsed time alone decides what a settlement pays, so the three triggers pay exactly the same floors.

### 14.6 Story, quests and Guardians
- Each layer has a chapter list (`Story.chaptersOf(layer)`) opened as in 14.1: the Rescue arc six chapters ending at the Sky Tower, the Explorers arc eight with the Temporal Tower as its seventh (Primal Dialga); the mainline layers five (Kanto "The Genetic Crisis", Johto "The Sacred Balance", Hoenn "The Primal Awakening", Sinnoh "The Distortion of Creation"). Primal Dialga, the home Guardian, is its own Dex form and does not stand in for Sinnoh's Dialga. A new rank and each chapter play a short scene once; the story archive replays them (and each legendary quest has its own scene) without re-awarding.
- **Legendary quests** are given once, by clearing a dungeon enough times; a Guardian's quest is reaching the top floor of the layer's last dungeon, and "after the Guardian" means that layer's story is complete first. A quest never gives a legendary the player already owns in the same form (it still counts, so its boost applies). Boosts apply in their own layer, and a Guardian slotted in a module gives that module a matching bonus within the existing cap on Guardian effects *(tune)*. **Legends level up and their bonuses scale with level (owner, 26 November 2026):** a legend is an ordinary owned Pokémon that takes Rare Candies and XP (it arrives at level 1), and every bonus in the table below and every Guardian-slot bonus is multiplied by `LegendPower.scale(level) = 1 + (level - 1) / 99`: the table's numbers are level 1 and level 100 doubles them (Electric dungeons 10% faster becomes 20% faster; the finds and treasure shares double), rounded down per legend. The level is that of the owned Pokémon the quest granted (species and form; the highest if several), wherever it stands (a World team, a party, a Guardian slot). The cap on how fast a layer's legends make a dungeon (50%) and the +15% cap per Guardian in a module bucket are unchanged.

| Layer | Legendary | Requirement | Boost |
|---|---|---|---|
| Mystery Dungeon | Primal Dialga (Guardian) | Top floor of the Temporal Tower | Every expedition 10% faster (all layers) |
| Kanto | Zapdos / Articuno / Moltres | Power Plant / Seafoam Islands / Mt. Ember cleared 3 times | Electric / Ice / Fire dungeons 10% faster |
| Kanto | Mewtwo (Guardian) | Top floor of Cerulean Cave | A little more chance of a find |
| Kanto | Mew | Cerulean Cave 3 times, after the Guardian | A little more chance of a treasure box |
| Johto | Lugia | Whirl Islands 3 times | Water and Flying dungeons 10% faster |
| Johto | Ho-Oh (Guardian) | Top floor of the Tin Tower | More treasure and finds |
| Hoenn | Groudon / Kyogre | Mt. Chimney / Seafloor Cavern 3 times | Ground and Fire / Water dungeons 10% faster |
| Hoenn | Rayquaza (Guardian) | Top floor of the Sky Pillar | Flying and Dragon dungeons 10% faster, a little more finds |
| Sinnoh | Dialga / Palkia | Mt. Coronet / Spear Pillar 3 times | Steel / Water dungeons 10% faster |
| Sinnoh | Giratina (Guardian) | Distortion World, after its Guardian | 3% more treasure boxes |

- **Galar's three birds** are legend quests of the Galar layer: Galarian Articuno (Slumbering Weald cleared 3 times), Galarian Zapdos (Dusty Bowl 3) and Galarian Moltres (Galar Mine No. 2 3), each with no Guardian gate. The quest grants the Galarian form, not the Kanto one (`LegendQuest.form`), so owning the Kanto bird does not block it. **Everything that shows the quest shows the Galarian bird (owner, 26 November 2026):** the Legendary quests list, the Story archive row and the join scene use the granted form's sprite and name ("Galarian Articuno"; `LegendQuest.grantedForm()` and `displayName()`), never the Kanto default. They are quests like any other: legendary and mythical Pokémon never appear as ordinary floor Finds, only as quests, Guardians and story scenes.
- **Mythical follow-ups (built 0.237.0):** seven short optional episodes belong to no layer, like the opening: Hoopa "The Wrong Door", Victini "The Perfect Run", Celebi "One More Try", Jirachi "A Little Wish", Marshadow "The Unnoticed Path", Shaymin "The Long Way Around" and Darkrai "A Dream with Teeth" (`MythicalChapters`, chapters 2 to 8 of the layerless story, `StoryCatalog.mythicalEpisodes()`). Journal's Story archive lists them under **Mythical invitations**, with watched/unwatched state and a play key; a watched episode can be watched again and grants nothing twice. Finishing one whose episode sets its join flag adds that Mythical as a permanent Find once (`MythicalChapters.recruits`, `worldEpisodeDone`, a `GameStore.MEW_GIFT`-style marker); the Find is recruited through the ordinary path. Story flags never gate a reward or a dungeon.

- **Plan has no quest for a legendary World gives:** Zapdos, Articuno, Moltres, Mewtwo, Mew, Lugia, Ho-Oh, Groudon, Kyogre, Rayquaza and the other World-given ones (`Legends.coveredSpecies`; the list is `Legends.all`). A finished Plan quest stays finished and its Pokémon owned. Every other legendary keeps its Plan quest until a World layer or a module's arc gives it.
- A region's story follows five parts: Arrival, Investigation, Awakening, Confrontation, Resolution, with the box legendary felt from the start (signs, then mythology, then the encounter). The journey advances only through WORLD's teams: module quests and tasks never feed travel.

### 14.7 Decisions on record (owner)
1. The Mystery Dungeon world is a main map; regions are layers beside it; nothing existing is replaced.
2. All mainline regions in game order, one layer each (Unova, Kalos, Alola, Galar and Paldea are built, see 5), then Hisui as a historical layer (Arceus, and the items that unlock the Origin forms of Dialga, Palkia and Giratina), then the other Mystery Dungeon continents and spin-off settings (Ranger regions, Orre) one layer each. A region's extra areas are late dungeons of it; special spaces (Distortion Rift, Hyperspace Lumiose, Ultra Space, Area Zero) are Guardian-tier places in their region.
3. A region's Pokémon are found only in that region; official game map art for each.
4. Main (box) legendaries are quests and Guardians of their region; side legendaries (Mew also as a Kanto quest, the beasts, Celebi, Latias and Latios, Jirachi, Deoxys, the regis and the like) are featured by modules, not regions. A Guardian helps other places depending on the module it is placed in.

5. The Unova, Kalos, Alola, Galar, Paldea and Hisui layers are built (nine dungeons each from the regional dex, five authored chapters, the box legendaries as quests and Guardians: Reshiram, Zekrom, Kyurem; Xerneas, Yveltal, Zygarde; Solgaleo, Lunala, Necrozma; Zacian, Zamazenta, Eternatus; Koraidon, Miraidon, Terapagos; Arceus). They have no map picture yet (no game map art could be fetched), so their dungeons are a list. Evolution Trials happen there (`EvolutionTrialSites`): a team member that could make a special evolution reaches its trial floor in a dungeon of the evolution's region. Paldea's floors and milestones give Gimmighoul Coins.

### 14.8 Not built and open
- Settlements and routes as map nodes, fog of war, a story track versus an optional exploration track, regional jobs for the mainline layers, postgame per region (deeper floors, modifiers, rematches), fuller story text, the remaining regions and spin-off layers above.
- More skills (Mining, Archaeology, Survival, Navigation), Friend Area camps, Storage and the Duskull Bank, team roles and equipment.
- Open: `WorldData` still keeps its own Exploration `xp` and unopened `treasure` counts (the Poké and items already go to the shared services); moving the XP into the shared Exploration Rank record is unfinished. How the boosts of several Guardians in one region combine (owner decision D4: a single cap of the strongest boost; the code still adds them, REP-048); which module features which side legendary and which Guardian helps which module; whether spin-off layers follow the one-layer-each rule (assumed yes); marker positions on the region maps (read by eye, need a device check); a device test of the job alarm.

### 14.9 As built: the World menu and the staged dispatch
- **One overview, each fact once.** The lead box and rank line are followed by one "what is happening now" block (`WorldDigest`): teams out and the floor each is on, a waiting floor choice, jobs ready to report, Finds waiting, resting teams ready to go and the next place worth exploring. The section keys keep only their own local detail (they never repeat those counts), and the one-shot expedition report card still opens itself when a team has just climbed. No second summary, no duplicated status line.
- **Dispatch in three steps.** A team's **Send now** opens a staged flow: 1 choose the dungeon (rank and chapter gating, floor count, favoured types), 2 choose or edit the team (suggestion, saved presets, swap, send the strongest), 3 confirm the floor time and the outcome at the team's power, then Start. Back and Next keep the choices, and the team list's quick keys still dispatch in one tap when the team is already known.

## Shared Pokémon ecosystem contract

WORLD teams are independent of every life-module party and reference canonical owned Pokémon IDs; everything else (collection, XP, evolution, eggs, Bag, Poké, ledger) is owned by `../FEATURES/POKEMON_ECOSYSTEM.md` (and its Section 20). The XP and Finds rules are 5.1 and 5.2.

---

## Testing reference

WORLD deterministic simulation, expedition resume, story-state persistence, reward idempotency, Pokémon ownership and offline recovery must follow [`../ARCHITECTURE/TEST_STRATEGY.md`](../ARCHITECTURE/TEST_STRATEGY.md). Use fixed seeds and assert persisted outcomes, not transient UI messages.
