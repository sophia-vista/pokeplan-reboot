# UX audit

Owner request, 17 December 2026: audit every module on existence, entry point, discoverability, navigation, interaction, workflow, context, feedback, recovery, integration and Pokémon integration; class every gap; fix what is clear. This file is the record. Rules live in `DESIGN_SYSTEM.md` and the module specs, which win; `NAVIGATION_MAP.md` has the screen tree.

**How it was made.** Six read-only passes over `composeApp/.../ui` and the specs, each capped at about fifteen file reads, so a feature that was only located and not walked is marked *unverified*. Several findings in the first pass turned out wrong when read against the code (a task delete that already had Undo, a maintenance tick that already had Undo, a Home LINK row that already opens the due list, an MINT expense form that already opens); those are listed at the end and are not findings. Nothing here was run on a device.

**Classes.** *Hidden*: it exists, a user may not find it. *Fragmented*: it exists, reaching it is awkward. *Incomplete*: it exists, the intended workflow cannot finish. *Not implemented*: the spec promises it, the app does not deliver it.
**Priority** P1 (blocks or misleads), P2 (costs taps or confusion), P3 (polish). **Complexity** S (a line or two), M (a screen), L (new behaviour or a spec decision). **Type** UI, logic or new.

## Fixed in 0.378.0
| # | Class | Where | Was | Now | Type |
| --- | --- | --- | --- | --- | --- |
| F1 | Fragmented | `plan/Planner.kt` task row | Starting a focus session from a task: open the row, More, Focus on this, Start (four taps) | A clock key on an open task's collapsed row opens Focus setup with the task chosen; Start is the second tap | UI |
| F2 | Hidden | `screens/Home.kt` Quick actions, `care/Care.kt` Diary card | No Home entry to the check-in; the Feelings section opened closed | Home has **Check in** while today has no card; Feelings starts open | UI |
| F3 | Incomplete | `screens/Home.kt` "Add health entry" | Opened HEAL Readings, which has no add control | **Log health** opens HEAL Today, where the activity, drink and weight keys are | UI |
| F4 | Incomplete | `screens/Home.kt` Care "Journal" row | Opened the Diary card, not the Journal | Opens the Journal with the add form ready | logic |
| F5 | Incomplete | `screens/Home.kt` "+250 ml" | A drink from Home could not be undone | Offers Undo | UI |

## Status after the third pass (17 December 2026)
The owner asked for the large features too and for the review to decide ("do large new features, just let opus decide recommendations"); the decisions are in the changelog and the owning specs.
**Fixed:** P1, P2 (a hint, no new key), P3, P4, P5, C1, C2, C3, C4, H1 (closed: Today's Quick actions is the Log chooser; Readings stays a tab, owner answer 3A), H2, H3, H4, H5 (a finished workout with exercises and templates, HEAL.md 4.3A; hydration reminders already existed), M1, M2, M3 (Period filter and a budget's Records key), M4, M5, M6, M7 (Select several, Delete N with one Undo), M10, M11, B2, B3, B5, B6 (Undo on project and supply delete; Recipes fine), L1, L3, L4, L5 (archive a person), G1, W1 (a Dojo line; Facilities and Café already said what they do), R1 and R2 (reward headings say why; one heading function for every module), R3, R4 (Exp. Candy Undo).
**Already fine (the first pass was wrong):** B1, B4, W2, M8, M9; W3 (the team's step 3 already is the summary).
**Dropped, with a reason:** C5 (owner, 17 December 2026: remove the safety plan; it was built and then taken out before release), L2 (the archive check covers all of LINK, so it stays in Settings).
**Deferred:** H6 nutrition (REP-147: a new sealed table and migration needing owner sign-off; D12 researched, `HEAL.md` 5.2A).
**Largest text checked (17 December 2026, rendered here at 2x font scale, `ScreenshotTest.auditLargestText`):** Mint Overview, Activity and Plans, Heal Today and Activity, LINK People, BASE Belongings. Fixed: label/value rows split words ("Medica/tions"), payees truncated, a wrapped compact button spilled out of its plate, a supply name squeezed beside its quantity. Left: the four-tab Belongings row shortens "Shopping" and "Recipes" with an ellipsis.
**Open:** X1 to X3, TalkBack, a real device and R5 (REP-148).

## PLAN
| # | Class | Where | Existing | Why unintuitive | Change | Workflow after | Pri / Cx | Type |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| P1 | Hidden | `plan/Tasks.kt` 110, `plan/Planner.kt` 159 | Search and filters sit behind a pull-down | Nothing on screen says it exists | A visible Search key that reveals the same panel (owner decision of 28 November 2026 keeps the pull-down; add the key, not a new place) | Tap Search, type | P2 / S | UI |
| P2 | Hidden | `plan/DayPlan.kt` 235 | Dragging an event moves it | No handle, no label | A visible Move action in the event panel (drag stays) | Open event, Move, pick time | P2 / M | UI |
| P3 | Fragmented | `plan/Tasks.kt` 98 | Manual reorder is only on the More tab and is off while a filter is on | The reason it is off is not said | Say "Clear the filter to reorder" where the keys would be | Read the line, clear filter | P3 / S | UI |
| P4 | Incomplete | `plan/Focus.kt` 246 | Another task is found only through a button that opens a search | Extra tap | Inline search field | Type in the setup | P3 / S | UI |
| P5 | Hidden | `plan/Focus.kt` 218 | Deep Focus rules are an icon-only toggle | Purpose not obvious | Text label "Rules" | Tap Rules | P3 / S | UI |
| P6 | Unverified | Calendar, Goals, Lists, templates, reviews, Settings | Not walked | | Follow-up audit | | | |

## CARE
| # | Class | Where | Existing | Why unintuitive | Change | Workflow after | Pri / Cx | Type |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| C1 | Incomplete | `care/Care.kt` 944 | A mood key saves on tap with no Undo | A mis-tap stays | Offer Undo | Tap Undo | P2 / S | UI |
| C2 | Hidden | `care/Care.kt` 541 | Tapping the chosen rating clears it | No hint | Short line under the first emotion row | Read, tap | P3 / S | UI |
| C3 | Hidden | `care/Care.kt` 166 | Journal search is a pull-down shown only with more than three entries | Appears and disappears | Same visible Search key as PLAN | | P3 / S | UI |
| C4 | Fragmented | `care/Care.kt` 622 | Home "Routine" ticks the next routine at once | Which routine is not said | Say the routine's name in the line ("Routine done: Stretch") | Read the name, Undo if wrong | P2 / S | UI |
| C5 | Not implemented | `docs/.../CARE.md` | No safety plan found in `care/` and none in the spec headings | Confirm whether the spec wants one | Decision first | | P2 / L | new |

## HEAL
| # | Class | Where | Existing | Why unintuitive | Change | Workflow after | Pri / Cx | Type |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| H1 | Fragmented | `heal/Heal.kt` 320-333 | Wellness has Overview, Water, Body, Readings; Activity has Exercise, Sleep; medication is under Records | Logging is spread over four places | One Log chooser on HEAL Today (activity, drink, weight, sleep, dose); fold Readings and Period into Overview. Spec names Readings as a tab (`HEAL.md` 64, 2.4E), so spec first | Today, Log, one tap each | P2 / L | UI + spec |
| H2 | Incomplete | `heal/Heal.kt` 748-790 | Readings has no add control, only provider history | "Nothing here" with no reason | Say where readings come from ("Read from your health app") | Know what to do | P2 / S | UI |
| H3 | Fragmented | `heal/Heal.kt` 253-271 | No "Log sleep" or medication entry on Today | Three taps | Add both to Today's keys when they apply | Today, key | P2 / M | UI |
| H4 | Hidden | `heal/Heal.kt` 1218 | The insight setting reads "Show a plain fact on each page"; the spec says "Show insights" | Different word for the same thing | Align the label | | P3 / S | UI |
| H5 | Not implemented | `HEAL.md` 4 (203-234), 13 | Workouts, templates, hydration and goal reminders unbuilt | The Exercise tab promises more than a manual activity | Label honestly now; build later | | P2 / L | new |
| H6 | Not implemented | `HEAL.md` 556 | Nutrition: phase 2 | | None | | P3 / L | new |

## MINT
| # | Class | Where | Existing | Why unintuitive | Change | Workflow after | Pri / Cx | Type |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| M1 | Hidden | `mint/Mint.kt` 323 | The whole overview box opens the breakdown | No visible key | A "Breakdown" key | Tap it | P2 / S | UI |
| M2 | Fragmented | `mint/Overview.kt` 44-69 | Breakdown lines are not tappable | Cannot reach an account's or bill's records | Account and bill lines open Activity filtered to them | Tap a line | P2 / M | UI |
| M3 | Fragmented | `mint/Mint.kt` 1572 | Budgets show no records | Cannot see what built the number | "Records" on a budget, filtered by category and month; needs a month filter on Activity (owner question 5, answered B so far) | Tap Records | P2 / L | logic |
| M4 | Fragmented | `mint/Mint.kt` 1970, 2031 | A bill shows no payment records | Cannot check what was paid | Payments listed under the bill | Open bill | P2 / M | UI |
| M5 | Incomplete | `mint/Mint.kt` 647, 670 | Deleting an account asks to confirm, no Undo | Different from every other delete | Offer Undo | | P2 / M | logic |
| M6 | Incomplete | `mint/Plans.kt` 467-489 | Deleting a plan or purchase has no Undo | Same | Offer Undo (spec says some cannot be deleted; check first) | | P2 / M | logic |
| M7 | Incomplete | `mint/Mint.kt` 1216 | Bulk edit is category only | No bulk delete | Multi-select delete with one Undo | | P3 / L | new |
| M8 | Fragmented | `mint/Mint.kt` 2193 | A review-inbox item for To confirm opens a hub | Extra step | Open the To-confirm box directly | | P2 / S | UI |
| M9 | Hidden | `mint/Interest.kt` | Captured notifications waiting for review are not counted on the Overview | The player does not know they exist | A pending count line | | P2 / S | UI |
| M10 | Incomplete | `mint/Mint.kt` 2495 | Deleting a category shows no record count and has no Undo | Cannot judge the effect | Show the count; offer Undo | | P2 / M | logic |
| M11 | Hidden | `mint/Mint.kt` 2104 | Insights sit inside Review | Not linked from the Overview | A link from the Overview | | P3 / S | UI |

## BASE
| # | Class | Where | Existing | Why unintuitive | Change | Workflow after | Pri / Cx | Type |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| B1 | Hidden | `base/Base.kt` 231, 674 | Belongings is one card holding Stock, Shopping, Items, Recipes | The card does not say so | Counts on the card ("12 supplies, 3 to buy") | See before opening | P2 / S | UI |
| B2 | Fragmented | `base/Base.kt` 738-751 | A supply does not show it is on the shopping list | Two places, no link | "On the shopping list" on the supply; the shopping line opens the supply | Either way | P2 / M | UI |
| B3 | Incomplete | `base/Base.kt` 751 | Archiving a supply has no Undo | | Offer Undo | | P3 / S | UI |
| B4 | Hidden | `base/Base.kt` 498, 694, 905 | Archived chores, supplies, items are behind toggles | The count is not shown | Show "Archived (n)" | | P3 / S | UI |
| B5 | Fragmented | `base/Base.kt` 1197 | An item lists its maintenance, but a supply has no maintenance link | Inventory and upkeep are partly connected | An add-maintenance key on an item | | P3 / M | UI |
| B6 | Unverified | Projects and Recipes detail, `BASE.md` 4.4A/4.4B | Not walked | | Follow-up audit | | | |

## LINK
| # | Class | Where | Existing | Why unintuitive | Change | Workflow after | Pri / Cx | Type |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| L1 | Hidden | `link/Memories.kt` 581 | The archive of eras is the "Chapters" tab of Memories, four taps down | The name does not say archive | Label it "Chapters (your archive)" and add a shortcut on People | Fewer taps | P2 / S | UI |
| L2 | Hidden | `link/Link.kt` 1102 | "Check my archive" is in Settings | Far from the archive | Move it beside the Chapters view | | P3 / M | UI |
| L3 | Hidden | `link/Memories.kt` 374 | Gallery pinch and the timeline pull-down have no hint | | A visible Search key and a "Pinch to zoom" line | | P3 / S | UI |
| L4 | Hidden | `link/Link.kt` 675 | Tags show as text, not tappable | A tag looks like a link | Tap sets the search | | P3 / S | UI |
| L5 | Not implemented | `LINK.md` 2.1 | People have no archive state | Spec silent | Decision first | | P3 / L | new |

## WORLD, GEAR and the Pokémon layer
| # | Class | Where | Existing | Why unintuitive | Change | Workflow after | Pri / Cx | Type |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| W1 | Not implemented | `world/World.kt` 275 | No first-use "what to do here" line on any Town page | A new player sees empty states only | One guidance line per page; spec first | | P1 / M | UI + spec |
| W2 | Fragmented | `world/World.kt` 878 | A locked gathering site says "Clear a dungeon on the Explore pill first" | No link | A key that opens Explore | | P2 / S | UI |
| W3 | Fragmented | `world/World.kt` 872, 934 | Sending a team is staged: pick a site, Next, swap team | | One summary step | | P3 / M | UI |
| G1 | Hidden | `gear/ToolCatalog.kt` 7, `gear/Gear.kt` 87 | About thirty tools in seven categories; search is a pull-down | Looking for a tool means scrolling | A visible Search key; hint text with an example | | P2 / S | UI |
| R1 | Incomplete | `screens/Components.kt` 55, `ui/RewardText.kt` 33 | The reward box names the source, not why ("Task: " is stripped) | The link between the act and the Pokémon is lost | "for finishing <title>" line | Know why | P2 / M | UI + spec |
| R2 | Incomplete | `screens/Home.kt` 156 | The reward box appears only on Home; other modules show a line | Inconsistent | One shared line style | | P3 / M | UI |
| R3 | Hidden | `screens/Me.kt` 112, `pokemon/PartyPanel.kt` 77 | Rank, EXP and evolution are shown as labels with no explanation | The game rules cannot be learned in the app | A "How the game works" section in Help | Read once | P2 / M | content |
| R4 | Incomplete | `pokemon/Bag.kt` 127 | Using a candy has no Undo | A mis-tap spends it | Offer Undo or confirm | | P2 / S | UI |
| R5 | Unverified | Pokédex, PC, Mart, Quests | Not walked | | Follow-up audit | | | |

## Cross-module
| # | Class | Existing | Missing connection | Change | Pri / Cx |
| --- | --- | --- | --- | --- | --- |
| X1 | Fragmented | MINT bill to PLAN task exists; BASE chore to PLAN link exists | A MINT bill due date does not show on the BASE chore or LINK person it relates to | Leave; add only where a record already names the other | P3 / L |
| X2 | Incomplete | A reward is paid in the background on a drink, a chore, a bill | The Pokémon that earns it is not named at the moment | R1 above | P2 / M |
| X3 | Fragmented | Home tiles open modules | A Home concern row opens a module section, not the record | Where a row names one record, open that record | P3 / M |

## Findings from the first pass that were wrong
- Deleting a task already offers Undo (`model.deletedTask`).
- Completing maintenance already offers Undo (`tickMaintenance`).
- Home's LINK row already opens the due list (`openReminders`).
- MINT's Expense, Income and Transfer keys already open the entry form.
- "Export a backup" (whole phone) and "Export one module" are two features.
- Add person was already a Home quick action.

## Usability checks still open
Large text (130 % and 180 %), TalkBack order and empty, loading and error states are covered by `ScreenshotTest` and the rules in `DESIGN_SYSTEM.md` 9, not by this read of the code. They need a device or a screenshot run.
