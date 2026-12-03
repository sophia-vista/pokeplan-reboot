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
