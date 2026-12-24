# Decision records: kit-core

Decisions, rules and constraints that the code alone does not show, grouped by source file.

## `kit-core/build.gradle.kts`

### Kit stays neutral

kit-core holds building blocks every rule module can share and knows nothing about Pokémon, rewards, money or health. A module may depend on it, never on another life module to get a rule.

## `kit-core/src/commonMain/kotlin/app/pokeplan/kit/DatePattern.kt`

### Date pattern rules

The player types a date pattern, and older stored list names are still converted, with a bad value becoming the default. Removing the year or weekday also removes its punctuation and never leaves a pattern a date cannot be read from.

## `kit-core/src/commonMain/kotlin/app/pokeplan/kit/Names.kt`

### Name cleaning is shared, limits are not

Trimming, capping and case insensitive duplicate checks are shared, while each module owns its length limit and which names count as taken.

## `kit-core/src/commonMain/kotlin/app/pokeplan/kit/QuickFill.kt`

### Quick fill cards

Cards know nothing about rewards, stores or screens: each module builds them from its records and saves through the same store call a hand edit uses. Suggestions are typed by the player or offered, never guessed into the record. Card ids are stable so a skipped card is the same card later; a card skipped twice waits until the deck is reopened, so none is lost or asked in a loop. Undo of a saved answer is the caller's job.

## One display format

`DisplayFormat` holds the date style, clock and first weekday so that core and Android builders share them with the screens. Short forms drop the year and weekday from the chosen style instead of using a fixed one. Month titles stay as words. The owner chose both.
