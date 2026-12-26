---
name: game-rules
description: Changing a PokéLife game rule or number (reward, rank, egg, candy, transfer, World), the golden vector, RewardRules.VERSION, the economy simulations, or adding a life-module event. Use before any change that alters what an event pays or how a rule behaves.
---

# Changing game rules

- Read the relevant `docs/pokelife/` spec first. The rule changes in the owning `docs/pokelife/` file first; then update `docs/design.md` when the code's behaviour changes. Numbers marked *(tune)* there are starting values.
- A rule that changes what an event pays bumps `RewardRules.VERSION` and updates `docs/economy.md`.
- Golden vector (`pokemon-core/src/jvmTest/resources/golden.json`, checked by `GoldenVectorTest`): after a deliberate rule change regenerate it with `UPDATE_GOLDEN=1 ./gradlew :pokemon-core:jvmTest --tests "*GoldenVectorTest*"` and bump `RewardRules.VERSION`.
- Economy simulation: `./gradlew :plan-core:simulateEconomy` writes `docs/economy-report.md` (generated, git-ignored, about 1 to 2 minutes). Re-run it after changing any reward, rank, egg, candy or transfer number and compare with the pacing targets in `docs/design.md`.
- World simulation: `./gradlew :world-core:simulateWorldEconomy` writes `docs/world-economy-report.md` (generated, git-ignored; floors, jobs, facilities, Café, Swap Shop, Dojo, shop over a year). Re-run it after changing any World number.
- A life module (`care-core`, `heal-core`, `mint-core`, `base-core`, `link-core`) knows nothing about Pokémon or rewards. (One exception today: `care-core` depends on `pokemon-core`.) Its store in `app-core` pays through the `World` interface with a minimal event (`CareEvent`, `HealEvent`, `MintEvent`, `BaseEvent`, `LinkEvent`) that never carries a figure, a name or a private word.
