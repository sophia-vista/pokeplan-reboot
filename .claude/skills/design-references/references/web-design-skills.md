# Rules from four web design skills

Read on 3 December 2026 at the owner's request, from each repo's README and main `SKILL.md` only (the `references/` files of hallmark and taste-skill, and eleven of jakubkrehel's fifteen skills, were not read). All four are MIT-licensed and **web-only** (HTML, CSS, Chrome checks); none is installed here and none can run on this Android app. Only the rules that fit a pixel Compose app are kept. `DESIGN_SYSTEM.md`, `spacing-system` and the Art rule outrank all of it.

- Hallmark: <https://github.com/Nutlope/hallmark>
- UI/UX Pro Max: <https://github.com/nextlevelbuilder/ui-ux-pro-max-skill>
- Taste Skill: <https://github.com/Leonxlnx/taste-skill>
- jakubkrehel/skills: <https://github.com/jakubkrehel/skills>

## Take this
| Rule | From | Already in the app? |
| --- | --- | --- |
| No eyebrow, no label in tracked capitals or small caps above a title | hallmark | Yes: none exists. Keep it that way. |
| Never invent a number, a quote or a testimonial; a fact not given is absent | hallmark, taste-skill | Yes (`docs/design.md` rules out growth tricks). |
| No caption under a picture or visual; credits in one line | taste-skill | Mostly: the Pokédex credit is one line. |
| One heading scale; one section per screen; equal left and right edges | taste-skill | Yes: 24 / 18 / 16 (`DESIGN_SYSTEM.md` 5.5) and `Spacing.Page`. |
| A pressed key gives feedback within 80 to 150 ms | ui-ux-pro-max, jakubkrehel | Yes: 120 ms, 98 % (`pressScale`). Keep ours, not their 0.96. |
| A card or key under a pointer lifts a little (2 px, or 3 % here) and only for a pointer | taste-skill, jakubkrehel | Yes: `HOVER_SCALE` in `Ease.kt`. |
| Never one duration and easing for every transition; exits shorter than enters; transition only what changes | ui-ux-pro-max, jakubkrehel | Partly: check new motion against `Ease`. |
| Small things 150 ms, menus about 250 ms, sheets 350 to 450 ms | jakubkrehel | Matches `Ease` guidance (50 to 200, 250 to 400). |
| Touch target 48 dp; icon contrast 3:1; body text 4.5:1 | ui-ux-pro-max | Yes (`DESIGN_SYSTEM.md` 5.2, 5.1). |
| Fixed bars stay clear of the status bar and gesture area | ui-ux-pro-max | Yes (App shell insets). |
| Test at the largest text size; a drag or swipe always has an alternative | ui-ux-pro-max | Yes (130 % and 180 % renders; scrollable lists). |
| Changing numbers use tabular numerals | jakubkrehel | Yes (rule 13 of `refactoring-ui`). |
| Review by evidence, not taste: a written project rule beats a preference, but a missing accessible name, no visible focus or a colour-only state is always high | jakubkrehel | Yes (the audit order in `refactoring-ui`). |

## Not that
- **Carousels, tilt, timed tabs, scroll fade-ins, parallax** (taste-skill bans them; the owner removed the Home party carousel on 3 December 2026 for looking wrong).
- **Vector-only icons, glass or soft shadows, a 1 px outline on pictures, blur cross-fades, eased scales on sprites** (ui-ux-pro-max, jakubkrehel): they smear or replace pixel art. Sprites animate frame by frame.
- **Dealt palettes, Google Fonts pairings, stock or generated photos, brand-icon fetching** (hallmark, taste-skill): the palette, the two pixel fonts and the art are fixed; the Art rule in CLAUDE.md applies.
- **Install steps** (`npx skills add`, `uipro init`, Chrome and Node checkers): the checkers render web pages; the app's check is `ScreenshotTest`.
- **Web numbers** (16 px body, 1.5 line height, 44 pt): `DESIGN_SYSTEM.md` 5.5 sets the app's own scale and a line height equal to the font size.

## Two more, read 16 December 2026 (owner shared the links)
Impeccable (<https://github.com/pbakaus/impeccable>, Apache 2.0; README, `SKILL.src.md` and `reference/craft-floor.md` read, its 24 command playbooks and 63 detector rules not) and Emil Kowalski's skills (<https://github.com/emilkowalski/skills>, MIT; README, `emil-design-eng/SKILL.md` and the two cheatsheets read, the other ~25 skills not). Taste Skill was re-read (nothing new). All web-only; the numbers are the authors' heuristics.

| Rule | From | In the app? |
| --- | --- | --- |
| Never `ease-in` on UI motion; enter and move with ease-out, so it feels quicker at the same length | emil | Yes: `Ease.Smooth` and `Ease.Out`; `Ease.Glide` for a screen edge crossing the page. |
| Exits shorter than enters (e.g. 250 ms in, 200 ms out) | emil | Check new motion. |
| Do not animate what happens dozens of times a day or on a key press; keep delight for rare moments | emil | Yes: a tick or a tap only presses (120 ms). |
| Press feedback 100 to 160 ms | emil | Yes (`PRESS_MS` 120). Their 0.97 scale is ours 0.98. |
| Stagger a group 30 to 80 ms apart, and never block input while it runs | emil | Not used. Only if a list ever enters in turn. |
| Animate only what changes, never `transition: all`; do not set state every frame, draw from state read in the draw phase | emil | Yes: `barFill` is read in the draw lambda. |
| Hover effects only for a real pointer | emil, taste-skill | Yes (`HOVER_SCALE` only on hover). |
| Body measure 65 to 75 characters; tabular numerals for changing numbers | impeccable, emil | Measure: cap on wide windows (rule 21). Tabular: not verified for the pixel font. |
| Secondary text on a coloured surface is a tint of that colour, never grey | impeccable | Yes (`refactoring-ui` rule 6). |
| States to check on every screen: hover, disabled, loading, error, empty, focus | impeccable | The audit order in `refactoring-ui`. |

**Not that:** "Reduced motion means fewer and gentler animations, not zero" (emil): here Reduce motion means no motion (DESIGN_SYSTEM 12A item 3). Blur cross-fades, scale-from-0.9 entries and springs with bounce on sprites or chrome. Impeccable's bans (a one-sided accent bar on a card, nested cards, hero-metric templates, section numbers, a kicker above a title, emoji as icons) match what the app already avoids; keep them off.
