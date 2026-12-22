# PokéLife design review (22 December 2026)

Owner request: "do full design review". Look and usability of every module, the Pokémon tab, Me, Gear and the launcher.

**Method.** All 755 `ScreenshotTest` renders were made at 0.381.2 (build passed); about 75 were looked at, covering every area in light and a sample in dark and large text. Suspects were then checked in the code. **Not done:** no phone, no TalkBack, no real Glance widget render. Blue frames in the standalone Gear and month renders come from the test setup, not the app, and are not findings.

Priority: P0 unreadable or misleading, P1 breaks a written rule or hides the main thing, P2 polish. Status is **open** for all.

## Whole app
| # | Pri | Finding | Where | Fix |
|---|---|---|---|---|
| A1 | P1 | Wrapped text is looser than the spec: 18 sp text asks for 18 sp lines and gets about 25; 16 sp gets 23. A title then sits closer to its caption than the caption's own two lines do. Cause: `baselineShift` on every style stretches the line (without it: about 20 and 18). Measured on the desktop renderer only | `PixelTheme.kt:141` | Lift the letters without `baselineShift`, keep `TextCentreTest` green, add a line-pitch test |
| A2 | P1 | No screen has a visually dominant action. Save, Pay, Start and Add are outlines like every other key; the only filled keys are selected pills, so the eye lands on "Today" or "25 min" instead of Start | `Controls.kt` `keyLook`, `DESIGN_SYSTEM.md` 5.6 | Owner question 1 |
| A3 | P1 | An undone item shows a tick, a done one shows an undo arrow. At a glance an open list reads as finished. The launcher already uses an empty square | task, routine, chore, follow-up and milestone rows | Owner question 3 |
| A4 | P1 | Middle dots as separators, which 5.7 forbids: 111 matching lines, most in BASE (22) and LINK (13) | `ui/` | Comma or new line, plus a test like `CopyBudgetTest` |
| A5 | P1 | Colours with more than one meaning: Warning also marks Starred, shiny and a complete collection; Red fills the Pokédex bars and marks the party lead | `PokemonDetail.kt:234`, `Pokedex.kt:150,201,219,221`, `PartyPanel.kt:203,234` | A gold token for starred, shiny and complete; Blue for progress; the module tone for the lead |
| A6 | P2 | Box titles in two fonts: "Today" and "Quick actions" use the pixel title, "Party", "Report" and accordion headers use bold body (12E rule 13) | `PartyPanel.kt`, accordion header | `PixelTitle` for box titles |
| A7 | P2 | The buddy's emote is drawn over its name ("Moreluil Lv.1") | lead stage | Move the emote clear of the plate |

## By area
| # | Pri | Finding | Where | Fix |
|---|---|---|---|---|
| H1 | P1 | Home's real agenda starts below the first screen on a normal day: header and buddy, then up to seven count rows, a day stepper and a "Show the week" key come first | `Home.kt` | Owner question 2 |
| H2 | P2 | "Budget: money in and out" says nothing when there are no accounts | `Mint.kt:113` | Leave the row out, as 12C rule 1 says |
| P1 | P0 | White text on all-day events takes any calendar colour: on amber it is 2.1:1 | `DayPlan.kt:556` | `onFill(eventColor(e))` |
| P2 | P1 | A task in a list breaks its details line: list name in the middle of a three-line block, starting with a stray dot | `Planner.kt:532-539` | List name and details in one flowing text |
| P3 | P1 | The task Schedule tab is a wall of up to 24 equal keys | `TaskWhenTab` | Owner question 4 |
| P4 | P1 | On Plan's home, Quick fill sits above Today's tasks; the page order puts records straight after the lead | Plan home | Quick fill after Quick actions |
| P5 | P2 | "Add event" is teal inside orange Plan (one accent per module) | `DayPlan.kt:363`, `MonthView.kt:127` | Plan's accent |
| C1 | P2 | "Tap the chosen number again to clear it" repeats under every rated feeling, and the rows shift as it appears | `Care.kt:545` | Say it once, under the first row |
| C2 | P2 | "Great" sits alone on a second row of moods | Care Quick actions | Five equal keys on one row |
| L1 | P1 | "Chapters (your ar..." is cut off at normal size, and turns bold | `Memories.kt:581` | "Chapters" |
| B1 | P1 | "Shop..." is cut off at normal size in BASE Quick actions; "Reci..." too at large text | Base tabs | "Buy" on the key, or two rows |
| M1 | P0 | A credit card's debt is listed as plain ₱3,200.00 beside money you have | MINT Overview and Accounts | "₱3,200.00 owed" |
| M2 | P2 | "moved today · checked never" on every account, wrapping to a second line | `AccountList.kt` | Show only when a check is due |
| E1 | P2 | HEAL stacks six full-width Quick actions at uneven gaps; "Again" sits as far from its own action as from the next | `Heal.kt` | Pairs: Log activity + Again, Add a drink + Again, Log sleep + Medications |
| E2 | P2 | HEAL Activity's text and history sit loose on the page, outside any box | `Heal.kt` | One dialogue box |
| W1 | P1 | Eleven region keys over three rows push the map down, and repeat in Send a team. The rule is a dropdown from six options | `World.kt:411` | `PixelDropdown` |
| W2 | P2 | World's landing box is mostly unlock paragraphs | World home | "Opens at Bronze rank", the rest on tap |
| W3 | P2 | "Kecleon Sh..." is cut off on its Town card | `World.kt:611` | "Kecleon" |
| K1 | P1 | Mart: three equal Buy keys on every row; "Buy 10" can be off while "Buy 5" is on, with no reason given; the Poké balance scrolls away | `Mart.kt` | One Buy key a row opening an amount picker; balance in the header |
| K2 | P2 | "Level up" is dark yellow on white, the weakest text on the page for its main action | `PokemonDetail.kt:311` | Follows question 1 |
| G1 | P1 | Three missing icons leave a blank gap: Favourites, Recent, Diagnostics. The names are line glyphs, asked for as game items | `Gear.kt:116,121`, `Me.kt:44` | Draw them as glyphs or pick real items |
| G2 | P2 | The camera uses round shapes throughout ("nothing is round", 5.1) | `GearCamera.kt:299-517` | Stair shapes, or record an exception |
| S1 | P1 | Help is wrong: a task must exist a while before it pays (removed 12 December), a session counts for a streak (feeding the buddy a berry, listed here first, is right: the Buddy widget has the key) | `Help.kt:55,63` | Rewrite those answers |
| N1 | P2 | Launcher side panel keys are 44 dp, under the 48 dp rule | `SidePanel.kt:199,225` | `Spacing.Target` |
| N2 | P2 | Today widget: round rank badges ("never circles") | `GlanceWidgets.kt:253` | Square badge |

## Verdicts
Polished: onboarding, Modules list, Me, Bag, Focus. Good: CARE, HEAL charts, LINK, MINT home. Needs work: Home, Plan task card and calendar, World Explore, Mart, Help. Nothing is poor.

Two P0. The dark palette holds up well: every semantic colour passes 4.5:1 on a panel in both palettes. In light, Red text on the page background is 4.4:1.
