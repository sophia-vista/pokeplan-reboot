# PokéLife product review, second pass (12 December 2026)

Read-only review of the product and the UI, after the 11 December report (`docs/archive/review-2026-12-11.md`); nothing here repeats it. The PC findings (discoverability, Back, the quote, spares safety, the batch log) were fixed in 0.374.0 and are left out.

## Features and flows

1. **A task can pay nothing, silently.** Quick add defaults to rank C, and a C task pays only once it is 10 minutes old, so "log what I just did" pays nothing and no screen says why (`TaskRules.kt:28`, `Planner.kt:372`).
2. **A task added on Plan's home disappears.** It is filed with no date while the card above says "Nothing planned for today" (`Planner.kt:233`; Tasks' Today view uses `AddTo.TODAY`).
3. **Trainer rank hides what rewards already hand out.** The Bag, Evolve and Goals open at rank 1, the Mart and the Poké chip at rank 2, while berries, drops and Poké arrive from day 1. Hiding Goals makes a utility feature depend on the game (Bible §3) (`TrainerRank.kt:5-12`).
4. **Trainer rank moves almost only through Plan.** Mint logs pay 0 points, Heal is capped at 4 a day, Care at 1 per action (`RewardEngine.kt:407-454`).
5. **Every empty party says "Start a focus session"**, including Care, Heal, Mint, Base and Link, whose parties fill from their own records (`Collection.kt`).
6. **Mint, Base and Link never show their egg meters** (`GameStore.mintEggMeter`, `homeEggMeter`, `linkEggMeter` have no UI caller).
7. **Onboarding introduces a Plan app, not eight modules**; the first task is a placeholder and no module can be hidden from Home or the Modules menu (`Onboarding.kt:59-63`, `Home.kt:269-277`).
8. **First-record eggs miss record kinds**: Link counts people, dates and follow-ups but not memories; Heal and Base have the same gap (`Link.kt:244`; POKEMON_ECOSYSTEM 10.2.1).
9. **The 20-a-day cap on the record-kept reward** was added without an owner decision (owner question).
10. **Exp. Candy sizes (XS to XL) were never built**, and the one item is called Exp. Candy in some places and Rare Candy in others (`Items.kt`, `WhatsNew.kt:33-34`).
11. **Rank-up lines don't open what they name** (`Home.kt:828-840`).
12. **Mint "close an account" has no UI**; a closed account is labelled Archived (`MintStore.kt:206`, `Mint.kt:653-661`).
13. **No Plan task can be linked to a Mint bill** (`Task.kt:23-26`).
14. **The Home reward box shows the last 3 unseen rewards and hides the rest** (`Components.kt:56`).
15. **Each module's rewards switch has a different name, and Care has none** (`progression`, `fieldResearch`, `postcardTrail`).
16. **World's 12-hour away cap works like an attendance nudge** (`WorldSim.kt:60`).
17. **World may have no one to send at first**, since eggs fill parties before the PC (plausible, not traced).

## UI and UX

1. **Tapping a task's title on the Today widget finishes it, with no undo** (`GlanceWidgets.kt:254-256`); the launcher agenda finishes a task on a tap anywhere in the row and shows no undo (`LauncherWidgets.kt:410-417`).
2. **Feeding candy is silent**, and with Reduce motion a level-up shows nothing (`PokemonDetail.kt:333-337`).
3. **Colours carry more than one meaning**: Warning marks Starred and the Restore keys; Red marks transfer warnings (`PokemonDetail.kt:234,544`, `Settings.kt:313,389`).
4. **The biggest key in About is Credits** (`Settings.kt:508`).
5. **Each Mart row has three lead keys**, and a disabled key never says why (`Mart.kt:50,68-69`).
6. **"Send away" means a permanent transfer in one place and a returnable Dream World stay in another** (`PokemonDetail.kt:543`, `CareDream.kt:258`).
7. **Help is out of date**: it lists two modules, mentions a berry key and a streak that are gone, and nothing on transferring (`Help.kt`).
8. **Widget touch targets are under 48 dp** (`GlanceWidgets.kt:128,213-215,422`), and the launcher side panel's icons are 44 dp with selection shown by tint alone (`SidePanel.kt:198-201`).
9. **The pull-down search has no visible handle** (`PullReveal.kt:91`).
10. **A short tap on a hold-to-confirm key does nothing and says nothing** (`HoldToConfirm.kt:54-74`).
11. **PC tiles and Pokédex rows show no pressed state** (`quietClickable`).
12. **The PC pick bar scrolls away on long boxes** (it is not pinned).
