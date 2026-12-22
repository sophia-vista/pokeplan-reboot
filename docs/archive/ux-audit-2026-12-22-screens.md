# PokéLife UX audit: modules, main screens, launcher (22 December 2026, REP-158)

Owner request: audit module by module, then the main screens, then the launcher, for clutter, cognitive load, reach, tap count, reward noise and missing states.

**Method.** Desktop renders from `ScreenshotTest` at 0.383.1, about 100 of them looked at, light palette only, with some findings checked in the code. The render run had not finished, so some screens come from the earlier, partial run. **Not done:** dark palette, large text, TalkBack, a phone, real widgets, Gear tools beyond its home, the Pokémon tab's first screen (read in code only).

**Priority.** P0 something is cut off or cannot be hit. P1 hides the main action or overloads the screen. P2 polish.

## Across the app
| # | Pri | Finding | Fix |
|---|---|---|---|
| X1 | P1 | Back and Sections are at the top of every module screen, out of thumb reach. Kept for now (owner: leave navigation alone) | Revisit after REP-156 |
| X2 | P1 | Empty leads are a title with nothing to tap ("Add your first chore", "Add your first person"), against 12E.7 | Put the one action inside the box |
| X3 | P1 | Where all options are keys, screens become walls: Care feelings, Slambook questions, Link filters, Base examples, launcher editor | Fold, or one row that opens a picker |
| X4 | P2 | The main action's place varies: bottom (Focus, Heal Activity), top (Journal, Projects, People), middle (quick actions) | One rule: the lead key sits last, or pinned low |

## 1. Modules

### Plan
| # | Pri | Finding | Fix |
|---|---|---|---|
| PL1 | P1 | Tasks: a quick add box and two rows of filters come before the first task | One row: a view dropdown and a list dropdown |
| PL2 | P1 | Plan home: the next task appears again inside Quick actions, under Today | Show it once, in Today |
| PL3 | P2 | All view repeats "planned Tue 22 Dec" on every row, three lines each | Group under day headings, as Upcoming does |
| PL4 | P2 | Repeating task schedule is still a wall of keys; Details has six estimate keys and a free field | Dropdowns |
| PL5 | P2 | Month view cuts event titles to "Finis..", "The ..." | Colour bars only; titles in the day panel |
| Good | | Focus: one picture, one choice, one filled Start at the bottom. Use it as the model | |

### Mint
| # | Pri | Finding | Fix |
|---|---|---|---|
| MT1 | P1 | Home is dense small text: available, net position, bills, accounts and budgets in one box. Expense, the main action, is one outline key among equals | Show Available and what is due; the rest behind Breakdown. Fill Expense |
| MT2 | P1 | Activity form with More open: Save stays grey far from the amount, and "Transaction type" repeats what From and To imply | Keep More closed for a transfer; hint beside Save |
| MT3 | P2 | Accounts: a long group name pushes its total onto its own line; a single card's group total repeats the row | Total on the right, name ellipsized; no total for one row |

### Base
| # | Pri | Finding | Fix |
|---|---|---|---|
| BA1 | P0 | Maintenance empty title is cut off: "No maintenance yet. Add..." | Shorter title, hint on a second line |
| BA2 | P1 | Chores empty: eight example keys plus the add form below | Three examples and "More ideas" |
| BA3 | P2 | Maintenance offers "Add work done" and a separate add form, unclear which to use | One form |

### Care
| # | Pri | Finding | Fix |
|---|---|---|---|
| CA1 | P1 | A done routine shows an undo arrow instead of a ticked box, so it reads as an action still to take | Filled tick box; tapping it undoes |
| CA2 | P1 | Diary card: feelings are 6 keys a row for 6 or more rows | One row per feeling that opens a 0 to 5 picker, or a stepper |
| CA3 | P2 | Journal: search sits above the Diary card / Journal tabs | Tabs first |
| Good | | Home opens on the tickable list; Calm has one filled Start | |

### Heal
| # | Pri | Finding | Fix |
|---|---|---|---|
| HL1 | P1 | Wellness overview: a "last read" box leads, then ten small tiles with tiny charts | Show what has data today; the rest under "All metrics" |
| HL2 | P1 | Huawei screen has about eight keys and four folds | One lead key (Read new); modes in a dropdown |
| HL3 | P2 | Medications live in a section titled "Records" | Call it Medications |

### Link
| # | Pri | Finding | Fix |
|---|---|---|---|
| LK1 | P1 | Person page stacks profile, details, memories, photos, connections and Safari, with about eight keys | Profile and next follow-up first; the rest folded |
| LK2 | P1 | Settings: Slambook questions show Up, Down and Hide on every row, dozens of keys | One "Edit order" mode, or a menu per row |
| LK3 | P2 | Search filters: eight type keys and six pickers at once | Type as a dropdown |
| LK4 | P2 | Long name is cut in the header and repeated right below | Header says "Person" once the profile is on screen, or ellipsize on one line |
| LK5 | P2 | Empty home offers Date and Follow-up before any person exists | Person only until there is one |

### World
| # | Pri | Finding | Fix |
|---|---|---|---|
| WD1 | P0 | Fork choice is cut off: "The narrow, winding path: a treasure b..." | Let the key wrap to two lines |
| WD2 | P1 | World home: "A team is waiting", the one thing to do, is the fourth row | Put it first, as the lead |
| WD3 | P2 | Locked Gathering and Battling rows have arrow keys like open ones | No arrow until open |

### Gear
| # | Pri | Finding | Fix |
|---|---|---|---|
| GR1 | P0 | "Image con..." is cut off on its card | Two lines |
| GR2 | P2 | One or two large cards per category make a long scroll | Compact rows |

## 2. Main screens

### Home
| # | Pri | Finding | Fix |
|---|---|---|---|
| HM1 | P1 | A task in Today has no tick box. The Done key is on the Plan card, below the first screen | Tick in place |
| HM2 | P1 | Header and buddy take over a quarter of the screen; then a day stepper and two keys, so one agenda line fits before the counts | Stepper and week view folded |
| HM3 | P1 | A reward box with OK pushes Today down | Short toast |
| HM4 | P1 | "Quick actions (9)": nine equal choices behind a fold | One filled Add task pinned low, the rest under More |
| HM5 | P2 | "Today (2)" counts the count rows, while the list shows one item | Count the things to do |

### Pokémon
| # | Pri | Finding | Fix |
|---|---|---|---|
| PK1 | P2 | The tab opens on a plain list of six rows with no Pokémon on it (from code) | Lead with the buddy or party |
| PK2 | P1 | Pokémon detail is very long: traits, growth, stats, moves, evolution, role, perks | Growth and Level up first; the rest folded |
| PK3 | P2 | Dex: two progress boxes and a region picker before the list | One box |
| PK4 | P2 | Quests: long story text on every card | Text on tap |
| Good | | Party grid, PC boxes, Bag, Mart picker | |

### Me
| # | Pri | Finding | Fix |
|---|---|---|---|
| ME1 | P2 | Backups screen rendered with only "Erase data" (no backup provider in the desktop render; check on the phone) | Check |
| ME2 | P2 | Modules list: the code works out a status line per module ("3 to do today") and the list never draws it | Show it under each name |
| Good | | Me and Settings are short and clear | |

## 3. Launcher
| # | Pri | Finding | Fix |
|---|---|---|---|
| LN1 | P1 | The first page shows date, buddy, shortcuts and apps, but no task or next step; the daily loop needs a swipe | Offer "Next up" or Today in the default layout |
| LN2 | P1 | Five boxes cover most of the Town, so the Pokémon walk behind them | Fewer default boxes: merge shortcuts and app buttons |
| LN3 | P1 | Daily life panel: four actions, next up, forecast, six module tiles, apps and battery | Fold the module tiles |
| LN4 | P0 | Panel edit: with a width key present, the delete icon shrinks to a sliver at the edge | Wrap the row, keep 48 dp targets |
| LN5 | P2 | Grid edit: name chips cover the widgets' own labels ("App buttons" over "All apps") | Chip above the box |
| LN6 | P2 | Panel widget settings are a wall of keys (show, direction, eight currencies) | Dropdowns |
| LN7 | P2 | Buddy box is half empty | Name and level beside the portrait |

## Suggested order
1. P0 batch: BA1, WD1, GR1, LN4.
2. Home (REP-158): HM1 to HM5.
3. Daily-loop screens: CA1, PL1, PL2, MT1, X2.
4. Walls of keys: X3, CA2, LK2, PL4, LN6.
5. Launcher defaults: LN1 to LN3.
