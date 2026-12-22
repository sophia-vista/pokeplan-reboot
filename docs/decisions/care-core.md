# Decision records: care-core

Moved here from code comments in the comment audit (21 November 2026). Each entry is a decision, rule or constraint that
the code alone does not show. Entries are grouped by source file; a line saying "Documented in" means the owning doc
already holds the rule and the entry only points to it.

## `care-core/src/commonMain/kotlin/app/pokeplan/care/Care.kt`

### Routine.icon

`Routine.icon` is the id of a real item icon in `assets/items` (the art rule allows real game assets only), or null for none; it is not a free emoji or a path.

### Routine.paidOn

`Routine.paidOn` is the last day a completion paid, kept apart from `completions` so undoing and ticking a routine again the same day never pays twice.

### Routine.paysOn

`Routine.paysOn` allows a payment only for the first completion of a day, even after an undo.

### Emotion rating scale

Diary card feelings are rated 0 (not at all) to 5 (very strongly), the scale of a DBT diary card; the same 0 to 5 scale rates urges.

### DiaryCard.mood

`DiaryCard.mood` is a one-tap 'how is today' from 1 (rough) to 5 (great), set without filling in the card, null when not given. Like the rest of the card it is private and never earns.

### CareData.met

`CareData.met` holds the species of every visitor the player has cared for, whether or not it became a friend; it is the 'met' album and is separate from `friends`.

### Rhythm pays weekly

The "kept a rhythm" moment pays at most once a week, because the rhythm is a weekly milestone.

## `care-core/src/commonMain/kotlin/app/pokeplan/care/CareTrends.kt`

### FeelingWeek averages

A `FeelingWeek` averages each feeling only over the diary cards that rated it, so an unrated feeling has no average rather than a 0.

### What counts as a planned day

A day counts as planned when a routine was on it or was done on it, since the routine may have been put away since.

## `care-core/src/commonMain/kotlin/app/pokeplan/care/Visitors.kt`

### Visitor.id

`Visitor.id` is built from the device seed, the day the visitor arrived and its place in that day's arrivals (`v<seed>-<day>-<n>`), so it is stable for as long as the visitor stays. A visitor from an old save without one is given `old-<species>-<day>` when loaded.

### Visitor.points legacy

`Visitor.points` holds the warm days of the old befriending system (four made a friend). It is read only from old saves and moved into `progress` once by `Visitors.migrated` (each day worth `LEGACY_DAY_PROGRESS`), then set to 0, so no visitor loses what it had.

### CareAction

`CareAction` names the ways to care for a visitor after Chapman's five love languages. The evidence that matching a person's language improves a relationship is weak (Impett and colleagues), so every action warms a visitor and the favourite only warms more; no action is a wrong choice.

### Bid

A `Bid` is a small moment a visitor offers during a visit, in Gottman's sense of a bid for connection; noticing it ('turning toward', `Visitors.notice`) warms the visitor by one.

### PetSpot

Where a visitor likes a gentle pat (`PetSpot`) is the same for a species every time (`Visitors.likedSpot`), so what the player learned stays learned.

### LEGACY_DAY_PROGRESS

`Visitors.LEGACY_DAY_PROGRESS` (a quarter of `FRIEND_PROGRESS`) is what one warm day of the old four-day befriending system is worth, so a migrated visitor keeps its place towards becoming a friend.

### Visitors.LEAN_WEIGHT

Care done in the last seven days tilts the type pool of new visitors by `LEAN_WEIGHT` (1.5): a paid calm break favours Water and Fairy, a routine Normal, a paid skill practice Grass. The tilt is small and arrival frequency never depends on care.

### Visitors.act bids

In a visit, an unnoticed `Bid` is let go without cost, and after every action but the last the visitor makes a new bid, chosen from the species, day and number of actions so it is the same for the same visitor and day.

### Visitors.likedBerry

The berry a species likes (`Visitors.likedBerry`, one of the five flavours) is the same every time, so what the player learned stays learned.

## `care-core/src/commonMain/kotlin/app/pokeplan/care/Skills.kt`

### Skill answers are never stored

A prompt's text box lives only on its page and is never saved, logged or sent, because skills responses are private CARE data. The method of a skill is the cited source's; the wording of the steps is ours.

## CARE, 22 December 2026

The Grounding walks are common exercises and not from the DBT handouts, so their source line says so.
