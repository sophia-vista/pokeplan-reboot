# Battle systems

Shared pieces any fight in the app can use (REP-326).

## Move effects
- An attacking move plays the effect Explorers of Sky plays for it, read from the game's own move table. A move the game has no readable effect for, or that is newer than the game, shows the plain hit.
- The attacker plays Attack, Shoot or Charge as the game says, falling back to a hop.

## Grid engine
Built on its own, to be applied to Guild Expedition later. Move types, ranges, uses and ailments are Guild Expedition's (`DiveMoves`).

- Eight directions. No step and no close attack cuts a wall corner.
- Sight: the whole room a Pokémon stands in, two squares in a hallway.
- Line moves travel up to four squares and stop at the first Pokémon or wall. A lunge closes one square and hits.
- Room moves reach every foe in sight.
- Burn and poison take a twelfth of full HP each turn. Paralysis skips every other turn.
- Damage is move power times Attack over Defense, divided by five, then type and any multiplier the game mode gives. At least 1.
- Foes start awake or asleep. A sleeper wakes when a foe stands next to it or hits it.
- An awake foe attacks when a move reaches, otherwise walks to where it last saw a target, otherwise follows its hallway or leaves its room by an exit.
