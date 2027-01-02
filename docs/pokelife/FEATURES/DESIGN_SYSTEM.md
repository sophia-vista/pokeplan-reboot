# Design system

## Purpose

How PokéLife looks, moves, reads and is navigated. It covers every screen: layout, spacing, type, colour, controls, motion and wording.

The look comes from Pokémon Mystery Dungeon (PMD) dialogue boxes, on a clean and minimal Android app. It should feel like a polished PMD game, not a productivity app with Pokémon stuck on. It is a shared style, not a speech bubble round everything: a list, calendar, chart or form keeps the layout that suits its job.

What the modules are is in `../PRODUCT_BIBLE.md`. Which art may be used is in `ASSETS_AND_AUDIO.md`. The launcher's own layout is in `LAUNCHER.md`.

## Rules

### Principles

1. Pokémon gives the personality, the plain interface gives the clarity. Art and effects never hide, delay or compete with a real-life task.
2. Records come first, and what is not needed on every visit stays hidden until asked for.
3. One thing leads the eye on each screen. Use size, weight and spacing before another border or box.
4. Use a shared part or token before making a new one ("Shared parts" below). A new shared part is written here first.
5. Never punish a missed day in words, colour or layout.

**Two strengths of the style.** PLAN, CARE, HEAL, MINT, BASE, LINK and GEAR use it with restraint, with compact rows, tables, calendars and charts. WORLD and the launcher may be more immersive: scenes, portraits, dialogue, maps. They still share the tokens, controls, states and accessibility rules. WORLD's game look is not used in the other modules.

A module may change its layout and density. It may not change type, spacing, borders, controls, state colours or behaviour. A real exception goes in the module's own file with its reason.

### Shared parts

One job, one part, in every module, WORLD's games included. Where a job lists several parts, they are being merged into the first one (REP-327); new screens use the first.

| Job | Part | Not for |
|---|---|---|
| A record or fact in a list | `RecordRow`; in WORLD `FactRow` | A setting |
| A setting or one value of a form | `SettingLine`; a switch is `ToggleRow` | A record |
| A count badge on a menu row or card | `CountBadge` | A status word or a value |
| A list of places | `MenuRows`, `MenuList` | Records |
| A hand-built row you can tap (tap sound and keyboard ring; `RecordRow` has it) | `Modifier.rowTap` | A key |
| The line between rows | `Rule`, at the full Border colour; inside a group `GroupLine`, which starts under the words | Space between groups, which is a gap |
| A group of rows: a heading on the box's edge, a thin-edged box, a line of help under it | `GroupBox`; the box alone `Modifier.groupPlate` | The page's one framed box, `TextBox`; text and keys, which are `ContentGroup` |
| A group of text, fields or keys: the same box with 16 dp inside on every side and 12 dp between its parts | `ContentGroup`; in a form `FormGroup` | Rows, which bring their own space |
| A section that folds | `Accordion`; inside a form `FormDisclosure` | A single hidden line |
| A key | `PixelButton`; an icon alone `PixelIconButton`, `GlyphKey`. On a coloured band inside `OnBand` | A whole row |
| Two to four short choices or views, one picked | `PageTabs`, `PixelChoice`, `ModuleTabs`, all drawn by `Segments` | Several at once, which are pills |
| A dropdown | `PixelDropdown` | |
| Something that moves | `PixelGlide` and `rememberGlide`; a section that opens `Reveal`; a row that is finished `FinishingRow` with `Modifier.crossOut`; a figure that changes `RollingNumber` | Sprites, scenes and games, which keep their own timing |
| A field, a date, a time | `PixelField`, `PixelDateField`, `PixelTimeField` | |
| The end of a form | `FormSave` | |
| A pop-up | `NavSheet`, on `PixelSheet` | A Pokémon moment, a full-screen picture |
| Asking before something is lost | `Confirm` | What Undo can bring back |
| Nothing here yet, or a permission to ask for: a thin box, never the thick frame (owner, 2 January 2027) | `EmptyState`, `PermissionBox` | |
| A page with Back | `SectionScaffold` and `pageFrame` | |
| A module's menu | `ModuleMenuKey` | |
| A bar | `PixelBar` | |
| A chart over days, weeks or months | `ChartPlot` under a `Headline`, with `ChartLabels` or `ChartEnds` below it. Its marks are `chartLine`, `chartDot`, `chartGap`, `chartPicked` and `chartDotted` | One figure, or a share of a whole |
| A date, a clock time | `AppFormats` | |
| A length of time | `formatHms`; a fixed `mm:ss` reading `formatClock` | |
| A moving scene's clock | `rememberRunningSeconds` | |
| A WORLD game that saves: pause, save and leave | `GameSession` | A short round with nothing to keep |
| One line of a game's books | `BookLine` | |
| A Pokémon's feet and shadow, wherever it stands | `AnimatedSprite`, `Sprite`; on a canvas `footing` and `spriteShadow` | A person or an object |
| Pokémon standing on a game's backdrop | `GameScene`; over a room of dungeon tiles with its `backdrop` | A map the player scrolls or taps |
| A region game's header, with its money, and every other WORLD page with Back | `SectionScaffold`, the same as everywhere, with `Purse` | The slim header of a full-screen dungeon |
| How much of a game's day is left | `DayBar` | |
| A picked box or key in a game | `pickFrame`, `KeyFrame`: WORLD purple with a tint | Starred, shiny or complete, which is gold |
| A move, in every game | `MoveKey`, laid out by `MoveKeys`: name, type plate, uses, one note. A grey frame is only to read | Any other key |
| Picking one of the player's Pokémon, or a team | `TeamGrid`, with `TeamSlots` above it for a team: sort, type and search, 24 at a time, no levels shown | A cast that belongs to one game |
| Who is fighting, and how they are doing | `BattleBlock` with two `BattleHealth`: green, yellow under half, red under a quarter | A fight on a map with many foes |
| A row of two to four short choices, one picked | `PickKeys` | Choices that need a line each |
| The foot of a game screen | `GameFoot`: one filled main key, and a small neutral one beside it. What is used less waits in a `NavSheet` behind **More** | A screen with one key |
| A small heading with a fact at its right | `SheetHead` | |
| A floor tile in a drawn scene | `drawTile`, `ATLAS_TILE` | Art that is not on a 24-pixel sheet |

- **Extend, do not copy.** A part that almost fits gets an option. A module makes no private version.
- **The second use makes it shared:** the same change moves it out of the first screen.
- **Rules live in the engines, not in screens:** rewards, saving, reminders and game turns. `docs/code-map.md` says where each is.
- `SharedPartsTest` counts the hand-made copies left in each file. The count only goes down. `EngineCopiesTest` lets no game write its own type strengths, wall pieces or time away.

### Moving around

- **Four bottom tabs are the only app-wide navigation:** Home, Modules, Pokémon, Me. They stay visible inside a module. A module page has no module switcher: tapping Modules again returns to the list.
- **A module opens on its today screen** in one tap from its Home card or from Modules. The six share `ModuleHome`, `TodayStack` and `TodayBox`; until a module has its own lead, the companion stands in its scene. Every today screen has the same order: the lead Pokémon scene, one framed box titled Today with what is due from each domain, the Quick action keys, the one-line rows (Quick fill, next visit, progress to a Pokémon), the party, then the box for a found Pokémon. In BASE the house is that scene, and tapping it opens the inside.
- **The scene on a today screen** shows the module's lead, which walks about and reacts to a tap. A Pokémon that the player's actions attracted appears there too, and its progress is one line, not a box.
- **Every domain page of the six life modules opens on a smaller scene** with a place of its own. Rows carry a real game item as their icon, a page leads with one large chart where it has figures, and keys repeat what is done often. Pages for writing (a note, a journal entry) stay plain. The lead does not speak in a bubble. What is left is REP-163.
- **Two scene heights** in the six life modules (owner, 23 December 2026): 208 dp on a today screen, 128 dp on every other page, the hot spring, Dream and Visitors with its play box included. Views the player is inside, the breathing break and a focus session, keep their own size.
- **Where Pokémon stand in a scene.** Feet on open, level ground. Never on a wall, rock, plant, roof, plank or counter, and only swimmers in deep water. Nobody is cut off by the edge, overlaps another, or hides the thing the place is known for. The lead stands nearest and near the middle; others stand to the sides. A Pokémon behind something is drawn behind it. Each place has its own checked standing spots and walking area. On module pages the lead stands mid-scene, or in front of a tree, house or hay that fills the middle. A shop keeps its Mystery Dungeon keeper behind the counter: Kangaskhan on Stock, the green and purple Kecleon on Shopping, each greeting you in a dialogue box below the scene, and the lead stands in front of the counter.
- **All module scenes come from one set, Pokémon Mystery Dungeon** (Rescue Team and Explorers), so that they match the sprites. Never mix in battle scenes or main-game maps:

| Page | Place |
|---|---|
| PLAN | Sky Blue Plains |
| CARE | Healing Forest |
| CARE, Calm | The Hot Spring of Explorers (`assets/sky-maps/P02P01A.png`) |
| CARE, Dream | Mist Rise Forest |
| HEAL | Mt. Discipline. Activity in Safari, Body at Waterfall Lake, Records at Turtleshell Pond |
| MINT | Boulder Cave |
| BASE | The house (`../MODULES/BASE.md`) |
| LINK | Beau Plains |
| LINK, People | The Pokémon square |
| LINK, Memories | A sunset at the summit |
| LINK, Reminders | Pelipper's post office |

- **Quick actions** are things done often (add a task, a drink, an expense). Setting up a routine or an account is not one.
- **Side menu.** One key, **Menu**, at the right end of the module's header, opens a menu from the right. It lists Today, the module's domains, a line, then **Settings**. The place you are in is marked, not by colour alone. Choosing a place opens it and closes the menu. Back or a tap outside closes it. It opens from the key only, never from an edge swipe, because Android uses that swipe for Back. It is a flat panel with no frame: the module's name on a band in its colour, ruled rows each with a line icon (not item sprites), the current row marked by a colour bar and a bold title, and Settings at the foot. It slides in from the right and out again, with no motion under Reduce motion.
- **A pop-up is a plain panel from the bottom:** no frame and no Close key, only an X at its top right (owner, 27 December 2026) and a short grey grip at the top. The X, Back, a tap above it or a pull down on its head closes it.
- **A found Pokémon pops up** as it is found, with Catch and Later and no skip. It waits while the keyboard, a scene or Quick fill is up. Later leaves a one-line row on the module page that opens the pop-up again; nothing is lost.
- **Back and Menu are icons alone** (a chevron and three lines), the same size, in every header: white with a dark pixel shadow, no box, 16 dp from the edges (owner, 28 December 2026). The header is one line, 68 dp. Modules, Pokémon and Me have no Back, so their title stands in the middle, one step larger, and their text is a fifth larger (`MainText`, up to 150%; text the player already set larger stays as it is). Home keeps its own header and text size (owner, 28 December 2026: "home as settled, the rest as new idea"). **WORLD uses this same header, its region games included** (owner, 2 January 2027; before, they had their own): the same title size and icon places, with room for a small second line and the money. Only a full-screen dungeon keeps its slim one. The 16 dp is measured to the picture, not to its touch target, on both sides; `ScreenHeader` does this itself. A screen reader hears their names.
- **A menu lists domains, not features.** A domain may hold two or three related views behind one row of pills, the only row of keys on its page. A domain that is not built is not listed.

| Module | Domains in its menu |
|---|---|
| PLAN | Tasks, Events, Notes |
| CARE | Routines, Calm, Dream |
| HEAL | Activity, Body, Records (a goal sits next to what it measures) |
| MINT | Accounts, Activity, Plans |
| BASE | Chores, Stock, Things, Recipes |
| LINK | People, Memories, Reminders |
| WORLD | Map, Teams, Town, Journal, Game Corner |

- **A setting has one home and is not repeated.**
  - **Module Settings:** options grouped by domain, and the module's imports and connections. Every life module has one, CARE included.
  - **Me, for all modules together:** reminders, Pokémon rewards switches, locks, and data (export and erase).
- **The Modules list** is compact rows (icon, title, badge) in the order of the accent table below, each with a light wash of its accent. **Jump to** is hidden until the list is pulled down. It finds a module or place by its fixed name and never reads a record.
- **GEAR is not a life module.** It is a row at the top of the Modules list, set apart from the life modules, and it is in Jump to.
- **Erase this device** stays deep in Me, behind a hold, on purpose.

**Back**

- What is open closes first, one level at a time: form or picker, page, domain, module. A press never skips a level or discards a draft.
- From the first screen of another tab, Back goes to Home. From Home it leaves the app.
- **After a jump** to a record elsewhere (a link, a Home row, a calendar entry), the first Back returns to where the jump started. It works once, and lapses when the player taps a tab or moves on.
- **Every tab keeps its place:** the open section, record and scroll position. Arriving from a widget, shortcut or notification replaces what was open.
- Tab, module, section and page survive the app being killed. Unsaved form text survives in PLAN, BASE, CARE and LINK. HEAL and MINT text is never written to saved state.

### Home

Home is one list of what is due today across all modules, then a row for each module.

1. **The buddy** stands in the header with the trainer name, rank bar and Poké count. There is no buddy XP bar and no Exp. Candy count.
2. **Today** is always shown, agenda first: tasks, routines and chores lead and are ticked in place, with Undo. An empty day is one sentence, with no key to add anything.
   - A day shows at most six agenda rows and a week four rows a day, then how many more. The day stepper and week view sit behind **Other days**. A finished row is crossed out, then closes.
   - The agenda and the counts come from the same source, so they cannot disagree.
   - A past day shows what happened: bills that fell due, chores and upkeep done, with nothing to tick. Today and days ahead show upkeep with chores.
   - A thing with nothing today is left out. Each row opens its module, section or record.
   - HEAL shows water only. An unlocked MINT bill shows its name and day, never an amount.
3. **Module rows**: those that need attention in a **Modules** box, then the rest in a box of their own behind a closed **More** header. A row names the module's next step, so Home has no "Next up" key. It shows one line, the most pressing thing, and carries no key of its own: a tap opens it (owner, 22 December 2026).
4. **Today in numbers**, **On this day**, **Quick fill**, **Mini-quests** and **Recently** start closed, in that order. **Today in numbers** holds the counts, two a row, without bars (owner, 22 December 2026). Each of the other four can be turned off in Me, Settings, "Home shows". On this day holds up to five records of today's date from earlier years and never appears in a widget or the launcher. A journal entry shows only that it exists, with its year.
5. **No keys stay above the tabs.** Home adds nothing: adding happens inside each module (owner; an Add key and a line for the next find were drawn and turned down on 28 December 2026). **Rest day** is one quiet row at the foot of Home.

A locked module's row shows only "Locked" and opens on a tap, never a count, and its records leave Today and On this day.

The calendar's switches for other modules' entries (Me, Settings) affect the PLAN calendar only, not Home.

**What's New.** After an update Home shows one card, "What's new in (version)", with one line per change and one **Got it** key. A version with no entry shows no card. It never covers the screen.

### Me and first run

- **Me** is one page: the buddy's portrait, the trainer's name and rank, three numbers (active days, Pokémon, trainer points, which every module earns), then one line per group of settings: look and sound; date, time and units; home and modules; Pokémon rewards; notifications; locks and privacy; backups; launcher; help and about. No page holds only a single box.
- **No module above another.** First run, Help and Me name no module as the main way to play.
- **First run** shows all 29 starters on one screen, with the chosen one large below them and one key to take it.

### Settings

Not built (REP-221): a single line for every setting inside the module Settings pages that still use fields (targets, meal names, areas, categories, lists).

- **Every setting has one home.** Me holds what counts for the whole app, a module's Settings only what is its own. At the foot of a module's Settings, three lines lead to its notifications, rewards and lock in Me.
- **A setting is one line:** its name and what is set, or a switch. A tap opens the choice.

| In Me | Holds |
|---|---|
| Look and sound | Theme, background, long text in plain letters, Reduce motion, effects, cries, vibration |
| Date, time and units | First weekday, 12 or 24 hours, date style, kg or lb, °C or °F, currency |
| Home and modules | Modules in use, what Home shows |
| Pokémon rewards | On or off for each module |
| Notifications | Quiet hours, each module with its hour, **Names in notifications** |
| Locks and privacy | A lock for each module, Hide amounts |
| Backups; Launcher; Help and about | Their own pages. Backups is described below |

**The Backups page** says first when the last backup was made and whether a copy is kept off the phone. While none is, setting one up is the main key; **Back up now** is the second. A copy off the phone older than three days says its age, and **Make a new copy there** is the main key until it is made. Then one line each: Go back to a backup, Save a copy as a file, Restore from a file, Export one module, Erase data. The dates have a page of their own; tapping one offers Restore or Save as a file. The copy from before an update is in the same list and offers Restore.

**These settings go:** Name the bill and both Name it switches (one Names in notifications takes their place), Scrolling floors in WORLD (Reduce motion does it), Cards side by side and Open ready to type in PLAN, Insights in HEAL, the launcher's widget grid switch, and Walk about beside How lively (one line: Still, Calm, Lively).

**No setting may change:** what things pay and the odds; the Focus rules; the absence of streaks and blame; encryption; module colours, order of parts and spacing; pixel letters for titles and keys; Undo and asking before erasing. Text size follows the phone.

### Frames and page layout

- **A module page has one framed box, its main one** (owner, 24 December 2026). On a today screen it is Today. On a section page it is the page's summary, where the page has one. Every other group is a `GroupBox`: a bold heading on the box's edge and a thin-edged box (owner, 28 December 2026: "main box only"). Pages move to it one group of modules at a time (REP-400).
- **Settings pages** open with one box where a Pokémon speaks, then open sections.
- **No dialogue boxes** on pages for writing and reading (notes, journal, memories, recipes), forms and calendars, apart from the page's one summary box.
- **The thick game frame always stays** on Pokémon moments (hatching, finds, evolution, reward messages), WORLD story and speaking boxes, each region game's main summary, questions, Home's Today box, locked and empty modules, and a shopkeeper or visitor speaking.
- **A region game page** keeps its own look in the scene and the pieces you play with. Its menus, lists, prices, records and upgrades are `GroupBox`es, and its main key stays at the foot.
- **One frame per group.** No box inside a box and no box round every row. To pick one Pokémon from a list, `GamePokemonRow` in a `GroupBox` marks the picked row with a wash and a tick. Rows use spacing or a thin divider.
- A box grows with its content. No fixed height for boxes, cards, fields or buttons.
- **Nothing is smooth.** Corners may be rounded, but always in stair steps of whole 2 dp art pixels, drawn in code (`pixelRound`; owner, 28 December 2026). Swatches, badges and dots are pixel squares. A circle that must be one (the breathing circle, the compass, map markers) is a stepped pixel disc. Material's rounded fields, switches, sliders and menus are not used.
- No coloured strip down the left edge of a card. Shadows are short and rare. The only texture is the dithered background, which no screen paints over.
- **Records are rows, places are cards.** Sections that hold records are rows in one group: icon, title, count. A menu card is an icon and a title.
- **Modules on Home are open rows** under the Today box: icon, name, what matters now, and a thin line between them. No frame and no colour band.
- A dense comparison, history or chart gets a layout made for it, not many small cards.
- A row of five or more equal keys becomes a dropdown. Long reference cards fold. Reorder keys appear only in an edit mode. An empty lead box carries its one action. A month cell shows colour bars, and the chosen day names them.

| Window width | Layout |
|---|---|
| Under 600 dp | One column, tab bar at the bottom. Phones stay in portrait |
| 600 to 839 dp | A centred column, at most 640 dp wide |
| 840 dp and up | The same column, with a 96 dp side rail for the four tabs |

**The tab bar.** Every tab icon is drawn in the same 32 dp box. The selected tab has a full-strength icon and label, a lighter wash and a short bar above the icon. The others are dimmed. The bar sits above the system bar, and every page can scroll its last card clear of it. Tab icons are real item sprites: Town Map, Explorer Kit, Poké Ball, Member Card.

A header has no icon beside a page's name, apart from a module's own on its today screen. A header's second line is live progress or money the page does not show elsewhere (a wave, guests, coins), never a breadcrumb or a count of what is listed below.

### Spacing

Take every gap and inset from the scale. No 6 or 10 dp, no bare numbers. Keys sit at least `S` (8 dp) from each other and from the text above or below them; a field label over its own control and the days of a calendar grid are the exceptions. `LayoutSpacingTest` checks every place the search opens.

| Name | dp | Use |
|---|---|---|
| `Tight` | 2 | Hairline gaps |
| `XS` | 4 | Icon to its label |
| `S` | 8 | Related items, pills, boxes of one group |
| `M` | 12 | Lines inside a box |
| `L`, `Page` | 16 | Page sides, top and bottom, **between boxes on a page**, between form groups |
| `XL` | 20 | Tick boxes, inside a large card |
| `XXL`, `Section` | 24 | Large breaks |
| `BoxX`, `BoxY` | 24, 18 | Inside a dialogue box, sideways and up and down |
| `Target` | 48 | Smallest touch target, both ways |

- Every scrolling page uses the one page frame: 16 on every side, 16 between boxes. A page never sets its own margins.
- A `GroupBox` keeps 16 inside sideways and 8 up and down, so its first and last lines never touch the edge, with each row adding its own padding. Its title stands above the box, never inside it.
- A `Rule` or `GroupLine` only shows between two rows: the group hides one that lands on its first or last edge, so a row may always draw its own.
- A `GroupBox` inside another box draws no frame of its own, only its title and rows.
- Space between groups is larger than space inside them.
- **Keys that do the same kind of job have one height** on every page, and keys in one group line up in equal widths.
- **Text never touches a frame.** Every box keeps its `BoxX` and `BoxY`.
- **No framed box inside a framed box.** An empty state inside a box has no frame of its own.
- Keys that wrap or stack fill their 48 dp target, so the gap a person sees between rows is the real 8, not 8 plus hidden target.
- What shares a row shares one centre line.
- Icons and sprites use the size tokens: icons 24, 32, 40; sprites 56, 72, 96.

### Type

| Size | Use |
|---|---|
| 24 sp | Screen titles, big numbers |
| 18 sp | Body, section titles, button labels |
| 16 sp | Second lines, labels, tab labels |

- **Everything grows with the phone's text size,** titles and key labels included.
- **Long text** (notes, journal, memories, recipes) is in pixel letters, with a switch in Settings to the phone's plain letters.
- Nothing in the app is smaller than 16 sp. Widgets use 15 for a title and 13 for the rest.
- When a screen seems to need another size, use weight, colour or spacing.
- **One large heading on a page:** the title of its main box, such as Today. Every other group heading, a folded section's included, is small and bold, 18 sp (owner, 1 January 2027): `GroupBox` and `SectionLabel` do this. `PixelTitle` is for the main box, a pop-up and a whole-page message; a form opens with `FormHeadline`.
- **Bold is for group headings, totals and the picked tab.** Everything else in a list is regular, one amount included, so figures line up. Second lines are InkSoft.
- Line height equals the font size. A wrapped line gets no extra gap, and bitmap titles get no letter spacing.
- Titles, labels and buttons use the PMD dialogue font. Body and typed text use the Pokémon DP font. A box title always uses the title font; bold body text names an item inside the box.
- The dialogue font is the only font of WORLD's game scenes and the launcher.
- Letters are centred by measurement, within 1 dp. Never fix centring with a baseline shift.
- Numbers that line up use equal-width digits.

### Colour

**Colour means one thing.** Colours come from tokens. A new colour is a decision recorded here with its reason.

| Token | Light | Dark | Meaning |
|---|---|---|---|
| Paper | `#F7F5F0` | `#14151F` | Page |
| Panel | `#FFFFFF` | `#1F2132` | Box |
| Shade | `#ECECF2` | `#2B2E44` | Empty tracks, second surfaces |
| Border | `#E1E1E8` | `#3A3E58` | Lines |
| Ink | `#252637` | `#ECEDF5` | Text |
| InkSoft | `#5A5F72` | `#B4B9CD` | Second text, neutral keys |
| Red | `#D23B2E` | `#F2665A` | A few main game actions: start a focus, choose a starter |
| Blue | `#2C6CCC` | `#5B96EE` | Selected, focused, links |
| Green | `#1E7F52` | `#34B07A` | Done, a running session |
| Warning | `#946000` | `#D99A1E` | Something to heed, nothing else |
| Danger | `#B42332` | `#EC6A75` | Data at risk only |
| Gold | `#B07E00` | `#FFCB05` | Starred, shiny, complete: a mark or a bar, never small letters |
| Chrome | `#2B3050` | `#2B3050` | Header and tab bar outside a module |

- Progress is blue or the module's colour, never red.
- Type colours of Pokémon stay with Pokémon.
- Body text has contrast of at least 4.5:1, and large text (24 sp, or 18.66 bold) 3:1. The one exception is the faint SpriteCollab credit line, the owner's choice.
- Light and dark are two designed palettes, not an inversion.
- **In dark mode** the game frame stays and is drawn dimmed (owner, 24 December 2026). A scene's background is dimmed and its Pokémon stay bright. The scene dimming is not built (REP-177).

**One accent per module.** Inside a module its accent colours the header, tab bar, frames, cards and main key. Quiet items such as Settings stay neutral. An accent never means success, warning, error or money. GEAR stays first and WORLD last; the shades may be tuned.

| Module | Hue | Header, both palettes | Dark accent |
|---|---|---|---|
| GEAR | Rose | `#B83A4B` | `#F0707F` |
| PLAN | Orange | `#B35309` | `#EE9040` |
| MINT | Ochre | `#8A6700` | `#D4A82A` |
| BASE | Olive | `#4D7C0F` | `#8DB83A` |
| CARE | Green | `#1E7F52` | `#34B07A` |
| HEAL | Teal | `#0F766E` | `#2DB5A8` |
| LINK | Blue | `#2C6CCC` | `#5B96EE` |
| WORLD | Violet | `#6D3FD6` | `#9B7BF0` |

### Keys and controls

**Only what can be pressed is raised** (owner, 28 December 2026: "raised, icons bare"). A key with a word is a pixel key with a lit top and a darker foot. A key that is only an icon has no box. Fields, rows, boxes, tick boxes and the tab bar are flat.

**Two strengths of key.** One **main** key at most on a screen or form, filled with its colour (Save, Pay, Start, Add). The rest are **quiet**: a pale tint of their colour, with letters dark enough to read on it (4.5:1).

| State | Look |
|---|---|
| Rest | A pale tint of the key's colour, raised. Neutral keys have ink letters |
| Hovered | A little more tint, pointer only |
| Pressed | Sinks at once, and stays down 80 ms at least. An icon alone gets a patch of colour |
| Main | Filled and raised |
| Selected | Filled and pushed in, and announced as selected |
| Focused | A 2 dp blue ring, keyboard only |
| Disabled | Soft letters at 55%, not tappable |
| Loading | Three blinking pixels, same width, not tappable. A screen reader hears "(label), working" |

- Letters on a filled key are white or dark ink, whichever contrasts more.
- A key looks 42 dp tall (36 compact) with its foot, inside its 48 dp target.
- **Joined tabs** are one flat track with a raised, bold word for the picked one. When the words don't fit, the track takes a second row.
- **A switch** is 48 by 28 dp, and only its knob is raised.
- **Ticking off:** an undone task, step, routine, chore, follow-up or milestone shows an empty box. The tick appears once it is done.
- **Pills or a dropdown.** Pills are for two to four short fixed options, several-at-once choices such as weekdays, date and time presets, and tabs that swap a view. Use a dropdown when the options come from what the person made, when there are six or more, or when a label is too long for three on a 360 dp phone. "All" or "None" is its first entry.
- **A tap sound** plays at 6% of the Sound effects volume, so game sounds stand out.

### Forms and typed values

1. The figure or name the form is about comes first and is the largest.
2. Related fields sit together, 8 apart; groups are 16 apart. No key hangs alone on a line.
3. One small label above each field, dropdown or choice. A placeholder may stand in when a key sits beside the field.
4. One control per decision.
5. Optional and advanced fields fold behind one "Additional details" row, closed until needed.
6. Fields and keys are 48 dp, with one full-width **Save** at the bottom in the module's colour.
7. A form box has 16 dp inside instead of 24. Short pairs (a time and "Now") share a line.
8. An error replaces the helper line under its field and is announced. What was typed is kept.

**One style for every form** (built 27 December 2026 with `FormSetting`; not yet the food form, memory form, routine steps, tracker, question sets and quick add). The title or figure is large at the top. Below it each setting is one line: its name, what is set, and a tap to change it. Settings sit together in a `GroupBox`, also inside a `FormDisclosure`. **Save** is the one key at the foot. A form that needs something special is shown to the owner first.

**Exact entry.** Every date, time and length can be typed, not only picked. One input per value: a date is a row of keys whose last one opens the calendar and a typed box; a time or a length is its keys and one typed box. No nudge keys and no second line echoing the value. A valid value applies at once and is rewritten in the app's own spelling when the box loses focus. A text that is not a value says what the box takes. A number that could be read two ways is never guessed. A record's date can be corrected later; that never pays and never takes back.

### Lists, search and record pages

- **A tap opens the record.** Edit and Delete live inside it, not on the row.
- **A swipe left deletes, with Undo.** It is never the only way: the opened record shows Delete, and screen readers get the action.
- **Search, filter and sort sit behind a pull-down** at the top of the list, in every module. A swipe up with nothing typed, the close key or Back puts it away. A search or filter in use keeps it open and always shows how to clear it. A picker inside a form keeps its search field in view.
- **One "Add X" key opens the form.** It closes after saving, and is already open when the list is empty. A quick action that adds a record opens the form directly.
- **Information that grows** (history, stats, a second chart) goes in an accordion that shows a summary while closed.
- **Rare actions on a record** (rename, star, transfer) sit in one **More** accordion, transfer last. Rare or destructive controls of a page sit in closed accordions at its bottom.

### Feedback, empty and waiting

- **One feedback line** above the tabs for saved, reward and error, the same on every screen. A problem that lasts stays until it is fixed. Notices are calm: what happened, whether data is safe, what to do.
- **Undo before confirm.** A finished item, a deletion, a used item and a removed widget offer Undo. Confirm only what is destructive or hard to reverse, and say what it will do.
- **Quiet rewards.** A routine reward is one short toast with a haptic and no key. A WORLD story scene waits until WORLD is open. Hatching and evolution stay full screen, brief and skippable. A hatch that was not shown is never marked as seen.
- **An empty state** is a title and one action: add the thing, go to what fills the list, or clear the search. Never a dead end.
- **A module with nothing in it** shows its scene, one short sentence on what it is for, and the key that adds the first thing. A second key may bring things in. No row of empty boxes. Built for MINT and HEAL; CARE is not (REP-177).
- **A locked module** keeps its header colour and its scene, says it is locked and has one key, **Unlock**. It shows nothing private.
- **Notifications** is one open list: quiet hours, then each module with what it reminds of and a switch. When the phone blocks notifications, a line on top says so with **Allow**.
- **Waiting** is three blinking pixels, never a spinner or a shimmer. A placeholder has the shape and measured size of the real content. The opening screen is the wordmark, the pixels and one status line, in the palette the app closed in; it admits a longer wait after 2.5 seconds. Work runs off the screen's thread, so the pixels keep moving.
- **Permissions** use one box everywhere: the reason, Allow, then a link to the phone's settings once refused.
- Stale, offline, refused and partial data are shown where they apply.
- A progress bar has words beside it when its meaning is not plain. Not every number needs a bar.

### Motion

**Pixel motion never waits** (owner, 28 December 2026). Motion marks a screen change, a reward or a reaction, and follows four rules:

1. It answers in the first frame after the press.
2. It draws at the screen's full rate, and every position is a whole 2 dp art pixel. No blur and no half pixels.
3. It eases by how often a pixel step comes, never by stopping. A short way takes a short time, so no picture stays longer than 60 ms (`PixelGlideTest`).
4. It ends, and nothing draws again until something changes.

| What | How |
|---|---|
| A key | Sinks and comes up |
| Joined tabs | The picked key reaches over and pulls its back edge in, 190 ms |
| A switch | The same, with the green following the knob, 170 ms |
| Finishing a task or step | The tick is drawn column by column. A row that leaves is crossed out and closes, 330 and 170 ms |
| A pop-up | Rises in 210 ms, leaves in 150 ms. The page behind darkens in dots |
| Going deeper or back | The page slides with a ragged pixel edge, 250 ms. It carries its background and header, so the page under it never shows through |
| A full page over the tabs (Gear, Quick fill, Notes, something shared in) | The same slide |
| Moving sideways | The new page fades in over the old one, which stays solid, 120 ms |
| A dropdown list | Drawn from the left, 210 ms |
| Something opens under a row | Drawn from the left as it opens, 210 ms in, 170 ms out |
| A bar changes | Fills column by column in up to 320 ms, with a bright front that blinks out. It never passes its edge, and its first draw does not move |
| A figure in a chip changes | Its digits roll, 190 ms each |
| A reward line | Rises and its item hops with six sparks, 430 ms |
| A scene appears | Fades in over 150 ms. A hatch, evolution or story scene fades out the same way |

- Sprites keep their own frame timing.
- A module's icon or header band does not travel from its card to its page: too busy.
- **Reduce motion means no motion.** The phone's own "Remove animations" setting counts as well.
- **Battery saver stops motion** while **Stop animations on battery saver** is on, its default (owner, 27 December 2026). The launcher keeps its own battery saver setting.
- What loops pauses when the screen is off or the app is in the background. No shimmer, flashing, glow or idle pulsing.

### The buddy, leads and pixel art

- The buddy lives on Home, and small on the trainer card in Me. Module pages show their own party and lead. The buddy never chats and has no needs.
- A module's lead stands in a window, 208 dp high, in the module's own scene, with level and progress small in a corner. A tap pets it.
- Pixel art is scaled with hard edges, in whole steps where possible. No blur, smoothing, glow or noise. A stretched frame keeps its corners.
- In a WORLD box, text starts 9 art pixels inside the fill.

### Wording

- **A caption says something the screen does not already show.** No restating the title, no reassurance ("Only you see this"), no tutorial paragraph, no "tap here". A rule that matters goes in Help, once.
- **No taglines, helper text or second labels** (owner, 2 January 2027). If a screen needs one to make sense, fix the layout: the price goes on the key, the limit in the label, the state in the value. A row shows nothing for "not yet" and "any time". Food safety, privacy, "cannot be undone", errors, the games' own lines and the owner's own records stay.
- No sentence-length text outside Help, What's New and the story. Errors, confirmations, feedback and screen reader labels are exempt.
- Plain, specific words, using the games' own terms: "Send a team into a dungeon", not "Unleash your team's potential". No made-up terms and no internal names.
- **Verbs:** Add, Save, Delete, Cancel. Not New, Create, Record or Log for the same actions. **Cancel** leaves a form that has a Save; **Close** shuts a panel with nothing to save.
- No emoji as icons, and no middle dot between items: use a comma or a new line.
- Ask the player to decide only where they already mean to choose. Show no setting that does nothing yet.
- A statistic says what it counts and over which time. Time spent, tasks finished and goal progress are not the same thing.

### Accessibility

The owner has parked further accessibility and text-size work. These rules stand.

- Every control has a role, a spoken label and its state, in the order it is seen. A frame is not announced.
- Nothing depends on colour, sound, motion, a long press, a drag or a swipe alone.
- Layouts work on a 360 dp phone and grow with the phone's text size. From 1.3 times, a key moves under text it no longer fits beside. Essential text is not cut off, and nothing essential scrolls sideways.
- Charts have a text summary.

### Quick fill

A deck of cards that asks for what records are missing, one question about one record at a time.

- **Swipe right** saves the suggestion or what is typed; **left** means Later. Visible **Save** and **Later** keys, screen reader actions and **Undo last** do the same. Picking an answer saves at once. With no suggestion, a swipe right saves nothing until there is an answer.
- A card put off returns once at the back of the deck, then waits until the deck is opened again. Put-off cards are not remembered between openings. **Decided, not built (REP-119):** a put-off card stays put off until tomorrow.
- Home shows one card with a count and module names, never a record's name or an amount. PLAN, MINT, BASE and LINK each show a card for their own deck. With nothing missing there is no card.
- Nothing is guessed from a name. A card shows the record's title and one detail line only. A locked, sealed or still-opening module gives none.
- An answer saves exactly as a hand edit would.
- **Every module pays the same small reward for a finished card,** once for each record. MINT, PLAN, BASE and LINK pay.
- At most 30 cards a module, 20 for PLAN.

| Module | What it asks |
|---|---|
| MINT | Category of a posted expense or income that has none and is not split. Suggests the last one used for that payee and type |
| LINK | Category of a person, from the player's own |
| BASE | Amount of a supply that was never entered, or the area of a supply that has none |
| PLAN | Estimate of an open task planned or due within seven days: 5, 15, 30, 60 or 120 minutes |
| CARE, HEAL | None: CARE's fields are optional on purpose, HEAL never shows outside itself |

**Look:** the question stands in the open without a box, with how many are left. The answers are large keys in two columns low on the page, Undo last and Later below them. The drawing has "Other" and "No idea" keys; they are not built, as what "No idea" does is open.

A card pays 1 candy, 10 Poké, 2 points and lead +1, once per record. A supply asked both its amount and its area pays once.

### Photo viewer

- **Look:** the photo fills a black screen. Back, the count and **More** at the top; its title, caption, date and the words at the bottom (Open memory, Turn, Share). A tap leaves only the photo. Previous, Next, zoom, Fit and the details are under More.
- One shared full-screen viewer for every module's pictures. No module builds its own. Back returns to the same place on the page.
- Swipe between pictures; pinch or double-tap to zoom, and drag when zoomed; Fit or Fill. A tap hides the bars.
- Rotating never changes the file. LINK remembers the turn; elsewhere it is for viewing only.
- Share appears only where the module allows it. A details key holds the facts and the module's own keys. MINT's QR codes may use a light backdrop and a bright screen.
- Only the picture in view and its neighbour are loaded.
- Under More: **Slideshow** and a **thumbnail strip**. **Save a copy** and **Open in another app** appear only where Share does, so sealed pictures never leave the app unsealed by these keys.
- A picture or video opened from the phone's files shows in the same viewer, is not copied or kept, and uses Android's own video player.

## As built

Read from the code at 0.525.0, not looked at on a phone.

- **Built:** Back, Home, the Modules list with Jump to, colours, keys, typed values, motion, the feedback line, Quick fill and the photo viewer.
- **Home** is as drawn (`DRAWINGS/home.png`): the framed Today box with each tick box at the start of its row, then the module rows and the closed sections, Today in numbers first, with no frame. No keys stay above the tabs, Rest day is a row at the foot and an empty day is one sentence.
- **Me** is one open page and **first run** shows every starter on one screen (`DRAWINGS/settings.png` A, `pokedex-first-run.png` E). Me's third number is trainer points, and first run, Help and Me name no module above another. It has a line for each group under "Settings" above, with AI prompt and Stats; Launcher is there on Android.
- **Look back** (`DRAWINGS/look-back.png`, REP-385) is the first line under Me, Stats. **Week** steps back to the first week with a record: tasks finished with a bar for each day, focus time, events so far, the Pokémon that joined and are still here, and the finished tasks, closed at first. **Year** is a square for each day in the colour of its mood, twelve months side by side. Neither compares, praises or scolds, and there is no target. Plan progress and Care trends stay the pages for charts. With CARE switched off there is no Year. With CARE's screen lock on, Year and Care trends ask for it first.
- **Space between boxes is not even.** The rule is 16, and the shared page frame gives it. Focus and CARE's writing pages still use 12, and the today pages of BASE and LINK set their own gaps.
- **Menu:** each module has a **Menu** key that opens a side menu from the right. HEAL's Goals open from Today and from the pages they belong to, and Connections from its Settings and Today.
- **Settings:** a module's Settings hold only their own, with lines at the foot to Me's notifications, rewards and lock (PLAN has no lock line, WORLD only notifications). The reminder switches, reward switches, locks, export and erase are in Me.
- **GEAR** opens from a key in the Modules header.
- **Today screens** of the six life modules share one layout (`ModuleHome`, `TodayStack`, `TodayBox`) in the agreed order.
- **WORLD's page** has its own order (the team on the way, what waits, free teams) and no party.
- **Search:** some lists also show a visible Search key that opens the pull-down: Tasks, the CARE journal, the LINK timeline and GEAR.
- **Focus from a task** is a clock key on the task's row, one of the few row keys.
- **Swipe to delete** is on saved records in every module that offers Undo. Deletes that ask first, cannot be undone, or remove an installment plan have no swipe.
- **Typed dates** follow the phone's day and month order.
- **Wording:** some keys still say Log, such as **Log care** and **Log maintenance done** in BASE.
- **Titles and key labels** are bitmap letters that grow with the phone's text size in whole steps, and wrap.
- **Tests that hold these rules:** raw sizes and colours per file (the budget only goes down), contrast, letter centring, long wording, middle dots. `LayoutSpacingTest` checks the gaps between keys and text on the pages it opens. No test checks that every gap uses the right size or that things line up. That needs a look at a real screenshot in both palettes, on every change to a screen.

## Decided, not built

- **REP-177:** the faults the owner confirmed on real screens (uneven gaps between boxes and keys, uneven key heights and widths, Berry plots text against its frame), fewer frames as under "Frames and page layout", the last forms in the one style, empty modules with their scene and one key, and ready examples (chores, supplies, upkeep, lists) only while a page is empty.
- **REP-178:** the owner sees pictures from before and after for each module as a whole and says yes before it is merged, and an automatic check fails on wrong gaps and sizes.
- **REP-221:** one line for each setting on the module Settings pages that still use fields.
- **REP-163:** GEAR as a row in the Modules list, and a scene, item icons and one large chart on the domain pages that still lack them.

## Ideas

A new feature most often meets these rules: four tabs, domains in the menu and not features, one main key, one frame per group, one accent per module. An idea may bend one if it names it.
