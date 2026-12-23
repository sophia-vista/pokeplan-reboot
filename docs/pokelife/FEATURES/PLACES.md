# Saved places (REP-169)

Approved. What it serves: `MODULES/PLAN.md`, "Events: tracked days and countdowns".

## First version
- **Events, menu, Places.** A list of saved places and **Add this place**.
- **Adding a place:** stand there, give it a name, pick a size: Small (150 m), Medium (300 m) or Large (800 m). No map and no address search, so no network and no map key. At most 20 places.
- **A saved place,** opened from the list: size, what arriving there marks in each tracker, **Delete**.
- **Tracked days:** a place can name a tracker state ("at Office, mark Office"). Arriving marks that day, below what the player set and calendar words, above the weekly pattern.
- **Reminders:** a task can remind **when I arrive** at or **leave** a place, once.
- Nothing else is kept: the places and the days they marked. No route, no times, no history.

## Permission and battery
- Asked only when the first place is used: precise location, then Android's own screen for **Allow all the time**. Without it, places are saved but notice nothing, and the page says so.
- Android's geofences (`play-services-location`) do the watching; the app never polls. Arriving can be noticed a few minutes late, and short visits can be missed.
- They are registered again after a restart or an update. A phone without Google services cannot use this; the page says so.

## Sealing
Places are sealed with the notes key, in a document of their own (`places`), in backups too. A day a place marked is a tracked day like any other.

## Later
Pokémon from places, and a place on a memory, event or expense.
