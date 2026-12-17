# PokéLife — CARE Module

**Status:** Owner-approved target specification

> This is the single detailed source of truth for CARE; the Product Bible is the product-wide authority and `../IMPLEMENTATION_BACKLOG.md` records delivery status. Visual rules: `../FEATURES/DESIGN_SYSTEM.md`. Shared reminder scheduling, delivery, quiet hours, focus deferral and recovery: `../ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md#9-shared-reminder-and-notification-architecture`; this file defines only CARE-owned reminder sources, preferences and action semantics.

## 1. Purpose and boundaries

CARE is a private space for reflection, emotional self-care, routines, and practical coping tools. It should be useful without Pokémon rewards and should not turn self-care into a performance system.

CARE owns:
- Routines and self-care actions.
- Calm / grounding tools.
- Diary Cards and mood/context check-ins.
- Journals, notes, prompts and personal reflections.
- DBT/CBT reference material, skills and guided exercises.
- CARE history and trends.
- CARE's Pokémon interaction experience (Care Play and Dream, the dream world).
- CARE Egg progress and visitor relationship/recruitment events, using shared Pokémon and Bag services.

CARE does not own HEAL activity, fitness/workouts, nutrition, hydration, sleep, body measurements or personal health records. HEAL is the authoritative owner of physical-health records and is specified in `../MODULES/HEAL.md`. CARE may link to a HEAL record only through an explicit user action (REP-122: an activity only, as the label "Activity" and its day); it must not copy health measurements or create a competing health log. CARE may likewise link a journal entry to a LINK memory, a PLAN event, a MINT bill or a BASE chore only through an explicit user action (REP-121, owner, 7 December 2026; the link list built 0.336.0, the start-from actions 0.337.0, not run on a device): the link is two opaque ids in the integration layer (`../ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md` 8.1A), other modules show only "Journal entry" and its date, never the text or mood, a locked CARE shows "a CARE entry", and linking pays nothing. "Write about this" on a memory or event opens the editor with its title as the prompt; "Make it a memory" on an entry opens the memory form with the date only. CARE does not own a second Pokémon collection, party, Bag, currency or independent egg-hatching system. It uses the shared Pokémon collection, inventory and egg progression.

## 2. Visual presentation

CARE follows `../FEATURES/DESIGN_SYSTEM.md` and introduces no separate design language; it may be calmer and more expressive than PLAN. CARE-specific adaptations:

- Compact dialogue-box surfaces for Today actions, routine summaries, check-in status, prompts and feedback; a more expressive treatment for buddy/visitor interaction (do not turn the landing into a chat transcript).
- Diary Card and Journal prioritize writing comfort, legibility and content width; their inputs must not inherit cramped game dialogue typography or fixed speech-bubble sizes.
- Calm tools use restrained panels; animation, effects and sound are optional and subordinate.
- Dream keeps its scene-first composition; its panels use shared components.
- Do not wrap every routine row, metric or paragraph in its own box. Sensitive content must stay readable without relying on colour.

## 3. CARE landing and navigation

The CARE landing is a calm, action-oriented entry point. It must not compete with the Home dashboard or become a catalogue of every feature.

Primary areas (**owner decision, 23 November 2026: exactly these four, reached from the Sections key every module has at the end of its header (no row of keys on the page); Care opens on Today, and Back from any other goes to Today**):
1. **Today** — next useful action, today's routines, concise completion progress, the mood key, a Quick actions box (the commonly done actions: Calm, check in, write a journal entry; adding a routine is set-up and lives in Practice), and Care's party last (also in Dream); the order every module's main screen keeps (`DESIGN_SYSTEM.md` 5.1).
2. **Practice** — one destination with two halves chosen by a pill: **Routines** (add, edit, skip, archive and restore routines, and tick yesterday; 3.1) and **Calm** (the breathing break and the skills library, together: quick grounding, breathing and coping tools; 3.2). The Calm quick action on Today opens the calm half; adding a routine opens the routine half.
3. **Reflect** — one destination with two distinct modes: Diary Card (structured check-in) and Journal (free-form writing).
4. **Dream** — the Pokémon interaction environment (5), where the visitors (6) and Care Play (4) now live too; it is a companion experience, not another task dashboard.

The Sections key lists the four places with their state for today. Prior diary cards and the journal archive are secondary destinations inside Reflect. Care trends are in Me, next to Plan progress. Care's reminder switch is in Me → Settings → Notifications, and tracked urges are edited on the Diary card. The buddy should be present contextually, not as a large competing dashboard card. Visitor/party management must not crowd the daily-care workflow.

### 3.1 Today and routines

- Make the next useful action obvious without explanatory paragraphs.
- **First use (REP-056):** with no routine yet, Today's lead box is the one next action, "Add a routine" under a title and nothing else; once routines exist the checklist is that action. Calm is always one tap away, the first button of the Quick actions box; the lead never repeats it.
- Show a compact routine checklist and quiet daily progress (for example, `2 done today`; there is no daily reward cap, owner, 2 December 2026).
- Completion gives immediate, compact feedback. Support undo and skip where appropriate.
- Routine reminders are optional and individually configured; no time is required to create a routine. Scheduling and delivery use `../ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md#9-shared-reminder-and-notification-architecture`.
- Do not use shame copy, broken streaks, missed-day penalties, aggressive reminders or compulsory check-ins.
- Preserve routine history and allow safe archiving/restoration.

### 3.2 Practice: the calm half

Calm is one page: the breathing break first, then the skills library by DBT group. A skill opens as a **guided walk-through**, the way the breathing break is guided: a progress bar and one page at a time, never the whole list of steps at once. Page 0 says what the skill is for and where it comes from ("Begin"; each skill names its source, which is Linehan's DBT Skills Training Handouts and Worksheets, 2nd ed., and the steps follow the published method in our own words), each step has its own page with the instruction, a line of how or why, and, on most steps, a **personal prompt** (a question with a small text box, for example "What is the urge?" or "What will you look at?"; "Next" and "Back"; no timer, no wrong answer, nothing required), and the last page closes it: "I practised this" pays as before, and the breathing skill instead leads back to the break, which pays as a calm break. What is typed in a prompt lives on that page of the walk-through only: it is never saved, logged, exported or sent (skills responses are private CARE data, section 3.4), and it is gone when the walk-through closes. A step that carries a health caution says so on its page (TIPP's cold water: skip it with a heart condition or a heart-slowing medicine, ask a doctor first). Leaving at any page costs nothing. While a break runs the library is hidden. Provide short, accessible tools that can be entered and exited quickly. Activities should not require a mood disclosure or journal entry. Keep the tool itself distinct from diary tracking and avoid presenting the module as diagnosis or treatment.

### 3.2A My safety plan (17 December 2026; decided by the review the owner asked for)

A written plan the player makes for hard moments, following the headings of Stanley and Brown's Safety Planning Intervention (2012; confirm the citation as 3.2 cites Linehan). **The player writes all of it; the app writes none and builds in no helpline number** (numbers go stale and differ by country). Fixed headings: Warning signs; Things I can do on my own; People and places that take my mind off things; People I can ask for help (up to five, name and number); Professionals or services (up to five, typed by the player); Making my surroundings safer; My reasons to keep going. One fixed line at the top: "If you might act on thoughts of harming yourself, call your local emergency number now." A number has a **Call** key that opens the phone's dialler (no permission).

- **Where.** A fixed **My safety plan** key at the top of Practice, Calm. It is never opened, moved, suggested or counted because of a mood, an urge or any diary value (3.3); not on Home, not in search, insights or widgets. Empty state: "Write it on a calm day, so it is ready on a hard one."
- **Data and privacy.** `CareData.safetyPlan` (`SafetyPlan`, no migration: an absent field reads as none), kept with the sealed Care state and behind the Care lock, in the Care backup and export, with an **Erase** key that offers Undo. Text parts are capped at 600 characters.
- **Rewards.** None: saving or erasing it pays nothing, is not a "record kept", and is not an input to any rule.

### 3.3 Reflect

Diary Card and Journal remain separate data concepts and records while sharing one Reflect destination.

- **Diary Card:** structured, optional daily check-in for feelings, urges, skills used and optional note. Use a compact form with collapsible optional sections and one save action. **Feelings starts open (owner, 17 December 2026: the most common check-in is a mood and one feeling, so it must not cost an extra tap); the other optional sections stay closed.** Home's Quick actions has a **Check in** key while today has no card; it opens the Diary card. An independently configurable, optional once-daily reminder may be offered; shared scheduling and delivery follow `../ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md#9-shared-reminder-and-notification-architecture`.
- **Journal:** free writing, prompts, tags and past entries. Search, edit, delete, export and linking should be straightforward.
- A saved-state indicator and one clear action should make today's check-in status visible.
- **"Not logged today" (REP-056):** while today's Diary Card has no save, the Diary Card tab shows a quiet one-line "Not logged today" in the soft ink colour above the form: no icon, no badge, no count, no streak, no colour change and no reminder; it goes away on save, and past days show none. The Journal tab shows no such line (free writing has no daily expectation).
- No streak or penalty for missing a check-in.
- Never inspect or reward the emotion values, urge ratings, note content, positivity, or amount of personal disclosure. Saving a diary card or journal entry pays nothing at all (the contents are never inputs to rewards; a module's first-record egg is the only reward). **Changed 12 December 2026 (owner, review question 4A):** a record created here that earns nothing else now pays the flat record-kept reward once (`FEATURES/POKEMON_ECOSYSTEM.md` 13.2A). Its contents stay out of it.

### 3.4 Privacy boundary

Diary cards and journal entries (and the journal draft) are sealed at rest with the phone's own Android Keystore key, like HEAL's rows (`../ARCHITECTURE/DATA_AND_MIGRATIONS.md` 10.4.1); search, edit, delete and export work as before while the phone has its key, and without it Care shows nothing and writes nothing. Diary entries, journal text, mood data, urges, therapy-related content, skills responses and other sensitive personal records remain private CARE data. They must never be sent to World, the launcher, other modules, a shared profile, analytics, or the Pokémon reward engine. Only explicitly documented non-sensitive activity metadata may cross into shared progression. No content-derived rewards. Local-first storage and export/backup follow the Product Bible's privacy and data rules.

## 4. Care Play

> **First Pokémon** (`FEATURES/POKEMON_ECOSYSTEM.md` section 10.2.1): the first routine, calm break, skill, diary card or journal entry gives one Common egg of the Care Region that hatches into Care's party and leads it, once per save. It is not a calm break and leaves no record of its own.

Care Play is the Pokémon relationship interaction system. It should feel like spending time with Pokémon, not maintaining virtual pets or completing chores.

### 4.1 Pokémon participation

- The buddy is always accessible and is the primary companion.
- Current visitors can be interacted with while visiting.
- Other owned Pokémon may be invited from the shared collection without changing CARE party membership.
- No Pokémon requires daily attention. Leaving a Pokémon alone has no negative consequence.
- Interactions are freely repeatable.
- The first meaningful interaction with each Pokémon per day may grant the normal progression reward. Repeated interactions remain available for unique reactions, dialogue and enjoyment, but grant reduced or no additional progression.
- There is no daily interaction quota, forced schedule or missed-day penalty.

### 4.2 Entry and activity discovery

Use a hybrid entry model:
- Optional Pokémon/activity suggestions based on personality or context.
- An activity browser for deliberate selection.
- Optional “Surprise me” selection.

Suggestions never expire and ignoring them has no consequence. Do not force a single prescribed activity.

### 4.3 Individual preferences

Each Pokémon may have one primary and one secondary preferred affection/interaction style. Preferences are individual to that Pokémon, not automatically shared by all members of a species.

- Preferences begin undiscovered.
- Discover them naturally through Care Play; use subtle behavioral reactions, occasional dialogue or hints.
- Show only discovered preferences on the Pokémon profile.
- Discovery is gradual and optional; users do not need to test every activity.
- Preferred interactions produce a more meaningful response and may improve relationship progression, but other interactions remain valid and rewarding.
- No wrong answers, negative affection, compulsory discovery or repetitive testing.
- Preferences remain stable unless an authored evolution/story event explicitly changes them.

### 4.4 Activity design standard

- A varied set of short activities, generally 30–90 seconds.
- Activities map to interaction types such as grooming, toy play, puzzles, gift/treat selection, encouragement, gentle touch and shared quiet time.
- Simple touch, matching, observation and light timing; one-handed and interruption-friendly.
- No failure states, lives, punitive scores or difficult controls.
- Allow quick exit and safe resume where useful.
- Use species-specific reactions and dialogue only where supported by available content.
- Reuse existing visitor interaction categories and scene mechanics where they meet this standard; extend them rather than rebuilding without cause.

### 4.5 Rewards and sensitive-data isolation

- Bond and relationship development belongs to Pokémon relationship state.
- Meaningful Care Play interactions pay candy and friendship, but fill no point of the Care Egg meter (rules version 29).
- Visitor interactions may advance that visitor's recruitment relationship.
- CARE grants no CARE module XP and introduces no new currency.
- Use existing shared items/reward services only; do not create duplicate Bag, currency or ownership.
- Journal, diary, mood and other sensitive data never contribute to rewards.

## 5. Dream

The buddy and the visitors are asleep in one dusk scene, after the Pokémon dream world. **One screen holds it all:** the scene, then "Spend time" (Care Play, opened in place for any Pokémon you own), the dreamers (the visitors of 6, shown under that name) with the queue, and Care's party. No new art: the scene is the existing real garden scene, darkened; the sleepers use the sprites' own sleep and Zz.

Dream is a dedicated, fixed interaction scene for the buddy and visitors. It is not the Android launcher and does not simulate free roaming.

### 5.1 Scene and layout

- One scene fitted to the available width: the garden at dusk.
- No scrolling, panning or camera movement.
- Buddy has a consistent central position.
- Up to four regular visitors occupy designated surrounding positions.
- Assign visitor positions dynamically from a fixed set of spots; the scene composition remains recognizable at every visitor count.
- Pokémon do not freely roam, pathfind or autonomously move between activity areas.
- Available idle animations, occasional expression changes and simple reactions provide restrained ambient life.
- No hunger, fatigue, boredom, needs, schedules, simulated routines, resource farming or maintenance chores.
- No neglect mechanics, affection decay or time-based penalties.
- Environmental effects remain subtle and must not compete with Pokémon or interaction targets.

### 5.2 Controls and gestures

Keep persistent controls minimal:
- Back.
- Small visitor-queue indicator.
- Compact Care Egg progress indicator.
- No permanent activity toolbar.

Pokémon gestures:
- **Tap:** immediately triggers a lightweight, context-sensitive reaction using basic behavior/state and available assets. It is not necessarily a progression activity.
- **Long press:** opens a compact Pokémon interface with identity, discovered preferences, available activities, and visitor relationship progress when applicable.
- Provide an accessible alternative to long press (for example, a visible/selectable action exposed through TalkBack or a contextual control).
- Tap reactions have a short per-Pokémon cooldown. Repeated taps during cooldown must not restart full animations or repeatedly play cries; a subtle response is acceptable. Long press remains available during cooldown.
- Do not connect ordinary tap reactions to discovered affection preferences; keep that system separate and avoid extra state complexity.

### 5.3 Ambient reactions

Tap reactions can reflect simple states (sleeping, playful, relaxed, hungry when a treat is offered, etc.), but do not build a complex behavioral simulation. Prefer a small number of reusable reactions and graceful fallbacks.

### 5.4 Customization

Dream customization is deferred and is not a current priority. Use the existing environment and assets. Do not implement furniture placement, decoration inventories, theme shops or a building system as part of the initial Dream. Revisit only after core interactions and usability are complete.

## 6. Visitor system

Visitors are a permanent, low-pressure recruitment and relationship loop. They are not daily chores or expiring invitations.

### 6.1 Arrival, capacity and queue

- Visitors arrive naturally over time; multiple may arrive on one day.
- Arrival frequency is independent of routines, Diary Cards, mood check-ins and other personal-care activity.
- Maximum of four regular visitors at once, in addition to the buddy.
- New visitors enter a queue when all four slots are occupied.
- Queued visitors do not expire or disappear. When a slot opens, the next queued visitor may enter.
- Do not automatically replace or displace existing visitors.
- No arrival countdowns, attendance requirements or missed-day penalties.
- Queue display is visible but unobtrusive.

### 6.2 Visitor selection and individuality

- Select visitors from a varied, weighted species pool.
- Common and uncommon species can appear; rare species appear less often but do not require grinding or streaks.
- Previously encountered visitors may return.
- Seasonal or environment-themed visitors may exist only as permanent content, never as limited-time exclusives.
- Generate individual visitor identity/personality/preferences. Do not treat one visitor's favorite action as a permanent species-wide preference.
- The selection system should support a generous roster without forcing a fixed daily quota.

### 6.3 Befriending and relationship progress

- A visitor can be interacted with directly; the user does not need to complete another CARE activity first.
- Keep the visitor interaction scene, five interaction categories (kind words, sitting together, offering treats, tidying, gentle touch), species reactions, berry handling, cries and feedback where assets support them.
- Meaningful interactions advance persistent visitor relationship progress; Care Play itself fills no point of the Care Egg meter (rules version 29).
- Relationship progress never resets because of absence, app inactivity or a missed day.
- No daily attendance quota, expiring visit, forced interaction count or prerequisite routine completion.
- Favorite interactions can provide a stronger positive response or more efficient relationship progress, but no other interaction is a wrong choice.

### 6.4 Retention, departure and dismissal

- Visitors remain until befriended or manually dismissed.
- No countdown or automatic loss of relationship progress.
- New visitors arrive only when a slot is available; existing visitors are not automatically replaced.
- Dismissing a visitor does not revoke any Pokémon, egg or other permanent reward already earned.
- Dismissal should be deliberate and recoverable where practical; do not make it a routine maintenance action.

### 6.5 Recruitment reward

When a visitor is befriended, resolve one of two outcomes:

1. **Default outcome — visitor egg:** the visitor leaves an egg that hatches into that visitor species' first evolutionary stage.
2. **Rare outcome — direct recruitment:** the actual visiting Pokémon joins the shared collection directly, with a stronger starting friendship (150) as its only advantage: the starting level and the IV floor are the same as an egg's (rules version 29).

Rules:
- Every successful befriending permanently rewards a Pokémon, either through the egg or direct recruitment.
- Eggs remain the normal outcome; direct recruitment is a rare bonus.
- Visitor rarity modestly increases the chance of direct recruitment, but does not guarantee it. Common visitors can also join directly.
- Direct recruitment is not required for completing any collection or progression goal.
- Use shared Pokémon ownership and Bag systems; no CARE-only collection.

### 6.6 Egg hatching and inheritance

- **A visitor's egg hatches at once** (owner decision; it does not wait in the Egg collection). The moment the visitor becomes a friend, a scene plays in Dream (5): the visitor says goodbye, walks off and leaves an egg in the grass, and then the egg hatches (the shared hatching scene). The hatchling uses the shared hatching and origin systems.
- No real-time countdown, expiry or forced hatching schedule.
- Egg species is the visitor's first evolutionary stage.
- Visitor eggs may lightly inherit selected characteristics from the visitor: personality/nature influence, potential stat strengths, and a rare special trait. There is no cosmetic variation.
- Inheritance is probabilistic and light; it does not determine the hatchling's whole build. The hatchling receives its own individual traits.
- No breeding interface, pair selection, breeding optimization or repeatable breeding loop is introduced. This is a special visitor gift/recruitment outcome, not a general breeding system.
- Eggs and hatchlings retain a small origin record: visitor species and individual identity, befriending date, inherited traits where applicable, and a short origin note. Preserve the link after hatching.

### 6.7 Departure and return visits

- After befriending, the visitor leaves the dream following the recruitment scene, whether the outcome is an egg or direct recruitment.
- The visitor slot becomes available for the next queued visitor.
- The visitor's identity and relationship history remain represented by the egg origin record or recruited Pokémon record.
- Previously befriended visitors may occasionally return as familiar faces.
- Returning visitors are social/reunion appearances, not regular recruitment candidates; they do not occupy the four regular visitor slots and cannot award duplicate eggs or recruitment.
- Reunion interactions may include unique dialogue, reactions and references to the original visit and relationship history.
- No separate keepsake collection, memento album or keepsake inventory.

### 6.8 Adopted numbers and adaptations *(tune)*

The sections above say what visitors are; these are the numbers the code uses and the places it had to decide.

- **Arrivals:** one visitor a day, and a second one 35% of days (the same for a device and day), independent of anything done in CARE. A device's first arrivals are two. A few days away are caught up, at most three days' worth at a time. Arrivals pause while Dream (four visitors, `Visitors.MAX_VISITORS`) and the queue (six, `Visitors.MAX_QUEUE`) are full, which keeps "never expires" from meaning "grows forever"; nobody already here is dropped or replaced. A species is never here twice.
- **Slots:** the first four visitors by arrival are in Dream, the rest are the queue in order. When one leaves (befriended or sent away) the next takes the place.
- **Progress:** *warmth*, added at once by every interaction: its favourite 2, any other kind 1, each kind once a visit, a pat on its liked spot 1, noticing a small moment 1, its liked berry 4 (once per visitor). Sixteen makes a friend, which takes about two visits (a full visit is 6 to 11). It is never reset and never counts days.
- **A visit** has no fixed length: it ends when all five kinds are done, when the visitor is warm enough, or when the player leaves, and what it warmed is kept either way. After a visit the visitor rests three hours before another visit counts (playing with it is always possible). There is no daily limit on visits; the pace of friends is set by arrivals, with no daily cap on friends (owner, 2 December 2026).
- **Friends the world cannot pay today** (the daily limit of friends, `BEFRIEND_DAILY_CAP`, was removed at 0.301.0, so this is now only a refused payment): the visit ends, the visitor stays, ready, and its next visit makes it a friend.
- **Dismissal:** asked once, keeps what the visitor earned (nothing already given is taken back), and the visitor is kept (the last twenty) so it can be asked back, to the end of the queue with its warmth.
- **Reunions (6.7):** a befriended visitor is remembered (`CareData.friends`: species, form, visitor id, the day, whether it stayed). Once a day, with a 20% chance (the same for the same device and day), one friend may come back to say hello if none is waiting and it has not been back for 3 days. It holds no Dream place and does not count towards the four and the six, never expires, pays nothing and gives no egg or recruitment; greeting it says a line that remembers the day you became friends.
- **Egg inheritance (6.6):** an egg a friend leaves (not a visitor that stays) may take a temperament from it: the visitor's nature (40%), its strong stat raised to an IV of at least 24 (40%), and, rarely (5%), a second strong stat to at least 28 along with the other two. A visitor's nature and strong stat come from its id, so they are stable; what an egg takes comes from the visitor and the egg together, so it is the same on a retry. Shininess, ability, species and level are never touched. The hatchling's origin record (`Origin.visitor`: visitor, day, traits, a note such as "Left by a Pikachu you befriended; it took Jolly nature") is shown on its page.
- **Care Play (4):** time with the buddy, a visitor or any owned Pokémon (invited without touching a party). Six activities map to the five kinds of care (grooming, toy play, a treat, cheering on, gentle touch, quiet time), each a short run of taps that can be stopped any time; suggested (never expires), browsed or "Surprise me". Every Pokémon has a primary and a secondary liked kind from its id, undiscovered until it shows them (a delighted or happy reaction records the kind; any other reaction is pleasant and records nothing). The first time with each Pokémon on a day pays `CareKind.PLAY` (1 friendship step to that Pokémon, 1 Rare Candy, no point on Care's Egg meter (rules version 29), no total cap per day since 0.301.0); repeats pay nothing and are unlimited.
- **Dream (5):** one fixed scene (Care → Dream, with Spend time, the dreamers and the party below it): the buddy asleep in the middle and four visitor spots, no scrolling or roaming; tap is a reaction with a 0.9 s cooldown (a tap during it changes nothing and plays no cry), long press (or the "Details" accessibility action) opens a compact panel with identity, discovered likes and the way into Care Play; the queue and Care Egg progress sit small in the corners; a returning friend appears below with "Say hello". Tapping a sleeper wakes it for 2.5 s. Reduced motion stops the animations.

## 7. Asset and animation policy

PMD asset coverage is uneven by species, form, action and expression. The implementation must inspect actual availability and must not assume universal animation support.

Priority:
1. Existing PMD SpriteCollab overworld sprites, animations and portraits.
2. Existing compatible mainline/PokeAPI/Showdown assets as a fallback where PMD coverage is absent.
3. Existing project effects and sound effects for small feedback where appropriate.
4. Simple authored UI effects only where necessary; Pixelarticons remain UI glyphs, not Pokémon or environmental-art substitutes.

Implementation requirements:
- Build or use a per-species/form asset manifest describing available idle, sleep, hop, walk, eat, portrait expressions, cries and other supported reactions.
- Reuse available idle, sleep, hop, eating and directional sprites; do not fabricate missing animation frames or infer that all Pokémon support the same action.
- Graceful fallback order: closest available sprite animation; sprite nudge/scale or small positional reaction; portrait expression; subtle generic effect; static sprite. Select the fallback that best preserves pixel-art consistency.
- Do not play a cry for every tap. Use sound selectively and respect sound/reduced-motion settings.
- Preserve nearest-neighbor scaling, integer scaling where practical, stable sprite anchors and consistent pixel grid.
- Reuse the existing visitor scene, five interaction categories, sprite reactions, berry handling and sound mappings where they pass review. Audit sound mappings by listening rather than assuming enum names are correct.
- Do not create new backgrounds or decoration packs for the initial Dream. Existing world/scene/tileset assets are sufficient to prototype; customization is deferred.
- Track source, author, license, attribution, modification and distribution permissions for every asset. Existing asset audit notes include non-commercial/private-use restrictions for some sources; do not assume that current assets are cleared for public or commercial distribution.

## 8. Current implementation reuse and refactor direction

Visitors use persistent flexible interaction progress (6.3, 6.4, 6.8). Reuse the existing visitor scene, five interaction categories, species reactions, berry handling and shared Pokémon, Bag and egg services; keep per-visitor favourites distinct from the persistent per-Pokémon preference data; grant no module XP and invent no new currency. Do not claim a feature complete because a screen, model or asset exists: verify end-to-end behaviour, persistence, migration, tests and device presentation.

## 9. Data and event ownership

CARE owns private records and the visitor relationship state. Shared Pokémon services own actual Pokémon ownership, Bag items, eggs, hatching and global progression. A CARE event may emit only the minimum non-sensitive event metadata needed for the approved reward outcome.

Suggested conceptual records (adapt to the final architecture; avoid duplicate stores):
- `CareRoutine` and completion history.
- `DiaryCard` and `JournalEntry` as separate record types.
- `CarePlayPreference` keyed to an individual Pokémon ID, with primary/secondary preference and discovery state.
- `CareVisitor` with unique visitor ID, species/form, generated individual traits, arrival/queue state, relationship progress, favorite interaction and befriended/dismissed state.
- `VisitorOrigin` attached to the visitor egg and hatchling.
- Dream scene state for fixed spot assignment and queue order; presentation state must be reconstructible and not become a second Pokémon ownership store.

Use stable IDs and idempotent reward events. Do not derive rewards from private content. Persist visitor progress and queue state across app restarts and migrations. Define deterministic handling for duplicate visitor generation, a visitor species already owned, app restore, and dismissed visitors.

## 10. Acceptance criteria

### CARE utility and privacy
- CARE landing presents Today, Practice (routines and calm) and Reflect clearly, with Dream accessible without displacing core care actions.
- Diary Card and Journal remain distinct, searchable/editable/exportable records.
- Routine and diary reminders are optional and non-nagging.
- Sensitive CARE content never enters shared progression or World.
- Missed days do not break streaks, remove rewards or harm Pokémon relationships.

### Care Play and Dream
- Buddy, visitors and invited owned Pokémon can participate without changing CARE party membership.
- Activities can be selected through suggestions, browser or Surprise me.
- A user can complete or leave an activity in 30–90 seconds without losing state unexpectedly.
- Dream is one fixed scene, with central buddy and up to four designated visitor spots; no free roaming, camera motion or scrolling.
- Tap and long-press behavior is reliable, accessible and does not conflict with cooldowns.
- Missing PMD animations never cause broken sprites or fabricated frame sequences.
- Reduce Motion, sound settings, dark mode, enlarged text and TalkBack are supported.

### Visitors and rewards
- Visitors can arrive independently of CARE task/check-in completion.
- Capacity is four regular visitors plus buddy; queue entries persist and do not expire.
- Visitor relationship progress survives absence, process death and app restart.
- Befriending always results in a visitor egg or direct recruitment.
- Direct recruitment is rare; rarity only modestly affects odds.
- Visitor eggs hatch through the shared system, retain origin and use light inheritance.
- Befriended visitors can return without occupying regular slots or duplicating rewards.
- Dismissal never revokes permanent rewards.

### Engineering and QA
- Add unit tests for visitor selection, queue order, capacity, relationship progress, dismissal, recruitment odds, egg metadata/inheritance and return-visit duplicate prevention.
- Add migration tests for old visitor state, including visitors with progress from the older relationship-day model.
- Test process death, offline use, backup/restore, clock/time-zone changes and duplicate event delivery.
- Validate scene fit and touch targets on target Android device and common aspect ratios.
- Profile sprite decoding, animation lifecycle, memory and battery; stop animation work when Dream is not visible.
- Maintain asset provenance/licensing metadata and verify public-distribution rights before release.

## 11. Explicit non-goals

- Free-roaming Pokémon in Dream (free roaming belongs to the launcher).
- A pet-needs simulator: hunger, fatigue, boredom, neglect or maintenance.
- Visitor attendance streaks, expiring invitations, automatic departure or relationship decay.
- Daily interaction quotas or mandatory Care Play.
- CARE module XP or a new CARE currency.
- Content-derived rewards from mood, diary, journal or therapy-related records.
- General Pokémon breeding or breeding optimization.
- Dream furniture placement, decoration inventory, theme shop or customization in the current priority scope.
- A separate visitor egg/hatching implementation.
- A separate keepsake inventory or album.

## Shared data architecture
CARE owns its routines, diary cards, journal entries, check-ins and completion history. Shared persistence, transaction boundaries, backup/restore, deletion, migration and recovery follow `../ARCHITECTURE/DATA_AND_MIGRATIONS.md`; CARE must not create a parallel save store or expose private reflection content through generic events.

## Shared Pokémon ecosystem contract

CARE's acquisition identity is **Care Play and visitor befriending**, including persistent Care Eggs and the approved rare direct-recruitment outcome. CARE owns visitor eligibility, interaction and relationship lifecycle; the shared Pokémon ecosystem owns Egg persistence/hatching, canonical owned instances, global collection, party references, Bag/Poké and idempotent reward settlement. CARE has its own independent party. CARE's private journal, Diary Card, mood, urges, skills responses and therapy-related content must never enter Pokémon progression or reward events. See `../FEATURES/POKEMON_ECOSYSTEM.md`.

---

## Testing reference

CARE routine and journal persistence, reminder behavior, privacy isolation, interrupted completion and reward ownership must follow [`../ARCHITECTURE/TEST_STRATEGY.md`](../ARCHITECTURE/TEST_STRATEGY.md). Private journal/mood content must not appear in shared events, logs or notifications.
