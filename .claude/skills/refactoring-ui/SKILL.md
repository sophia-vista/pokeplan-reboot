---
name: refactoring-ui
description: Refactoring UI's hierarchy, spacing, colour and typography rules, filtered to what fits PokéLife's Compose pixel-art screens, with a P0/P1/P2 audit order. Use when building, restyling or reviewing a screen, card, list, form or dialogue box in composeApp or the widgets, or when asked to critique a screen's hierarchy.
---

# Refactoring UI, for PokéLife

Source: <https://github.com/edisonmbli/refactoring-ui-skill> (unofficial, MIT; from the book by Adam Wathan and Steve Schoger; web and Tailwind). Read on 29 November 2026 from its README and `SKILL.md` only; its `references/01-08` were not read. **It never outranks `docs/pokelife/FEATURES/DESIGN_SYSTEM.md`, the `spacing-system` skill or the Art rule:** where they disagree, they win. The skill's Tailwind, token-generator and shadow parts are web-only and do not apply (the palette is the rainbow table, chrome is drawn in code with stair corners).

## Rules that fit (and where PokéLife already says them)
1. **Hierarchy is the job.** Rank content and actions primary, secondary, tertiary before styling. One `PrimaryButton` per action group (DESIGN_SYSTEM 6.3).
2. **Emphasise by de-emphasising.** To make the key thing stand out, soften its neighbours (a lighter text colour, a smaller weight) instead of enlarging it.
3. **Every value from a scale.** Spacing from `Spacing`, type from the semantic scale, colour from tokens; no bare numbers (`spacing-system`).
4. **Space between groups exceeds space within groups.** A label sits closer to its own field than to the previous group; a header closer to its list than to the section above.
5. **Weight and colour, not only size.** Two weights and three text tones carry most of a hierarchy; keep body text at regular weight or heavier.
6. **No grey text on a coloured panel.** Use a tint of the panel's hue (or the panel's own text token) so it keeps contrast.
7. **Never colour alone.** A state also gets a word, icon or shape (DESIGN_SYSTEM 9).
8. **Hierarchy outranks semantics.** A destructive action that is not the main one is not a red filled button; confirm it in a dialogue instead.
9. **Measure.** Long copy stays at about 45 to 75 characters a line (cap the width on wide windows); line height grows with line length.
10. **Design the empty state with the feature,** and hide controls that do nothing until there is content (DESIGN_SYSTEM 6.10, 12A).
11. **Elevation only for real layering.** A static card gets no extra lift; use the minimum (DESIGN_SYSTEM 5.4).

## Rules folded in from two other skills (29 November 2026)
From a Game UX audit skill ([claudskills.com/skills/game-ux](https://claudskills.com/skills/game-ux/)) and an Android Material 3 review skill ([android-ux](https://www.claudepluginhub.com/skills/rcosteira79-android-skills-plugins-android-skills/android-ux)); read as summaries, not the repos. Only what fits PokéLife is kept: its pixel components replace M3 components, shape and tonal-elevation rules, and game balance, art quality, camera and control-feel checks are out of scope.

**Information tiers (game HUD, applied to Home and module screens)**
12. Sort what a screen shows into three tiers: *critical* (the day's next action, what is due or at risk), *secondary* (streaks, currency, timers, party) and *tertiary* (detailed stats, history, logs). Tier 1 is visible without scrolling; tier 3 sits a tap away (Sections key, a detail screen).
13. Do not let decoration or the buddy cover tier 1 or 2 text; a number that changes updates in place (tabular numerals), not by re-laying out the row.

**Navigation and menus**
14. Any function is reachable in about three steps from Home; back and cancel behave the same everywhere; a list keeps its scroll position and filter when you return to it.
15. Every tap gets immediate feedback (pressed state) and anything slow shows a progress state; a destination's icon always has its label, and the current place is marked (DESIGN_SYSTEM 6.7).
16. Settings coverage: sound (master, music, effects), reminders, motion (Reduce motion), text size and contrast, language, hints on or off. A missing standard setting is a P2 finding.

**Onboarding and hints**
17. Teach by doing: one concept per step, a short contextual hint beats a text wall, a hint can be skipped, turned off and found again later. The first meaningful action comes within about a minute and the first reward soon after (the starter pick and first focus).

**Feedback**
18. Rate each user action's feedback as *clear* (visible change plus a word, icon or sound), *quiet* (change only) or *missing*; *missing* is P1 for a reward, a save or a destructive action. Rewards may celebrate, but gently and never blocking input (Reduce motion respected).

**Accessibility and adaptive layout (from the M3 audit, kept to what the repo does not already say)**
19. Contrast: 4.5:1 for body text, 3:1 for large text and for icons, outlines and bar fills that carry meaning; check both palettes.
20. TalkBack: a row of several parts is merged into one spoken item; section titles carry the heading role; reading order matches the visual order (DESIGN_SYSTEM 9).
21. Wide windows and foldables: cap body width (about 840 dp) instead of stretching rows; a dialogue box stays centred on a wide window; nothing interactive sits across a fold's hinge; a folded cover screen counts as compact.
22. Motion: short for small things (about 50 to 200 ms), medium for a screen change (about 250 to 400 ms), ease out when entering and ease in when leaving, always interruptible, and off or instant under Reduce motion.
23. Both palettes get a look; one theme, one place per colour (no per-screen overrides of a token).

**Quick greps for an audit (signals, not rules)**
- `Color(0x` in `composeApp/src/commonMain` outside `theme/` and the art files (`Scene.kt`, `DayBackground.kt`, `world/`): a hard-coded UI colour.
- Bare `N.dp` outside `theme/` (about 340 today): spacing that skips `Spacing`; judge each, a size of a drawn pixel is fine, a gap is not.
- A clickable with no `semantics`/`contentDescription` and no 48 dp target.

## Audit order (diagnose before editing)
Sweep in this order, because fixing hierarchy changes what counts as a spacing problem: hierarchy, spacing, typography, colour, depth, images, finishing, then flow and feedback (rules 12 to 18) and accessibility and adaptive layout (19 to 23).
- **P0:** hierarchy collapsed, text unreadable or below AA contrast, a destructive action with no confirmation. Report even if not asked.
- **P1:** off-scale values, ambiguous group spacing, grey on colour, several primary actions.
- **P2:** missing polish, default-looking parts.

Finish with a verdict per screen (polished, good, needs work, poor) and the count of P0 and P1. Report each finding as: lens, severity, place (`file:line` or screen), rule number above, what it is now, the fix. Fix structural findings first, then re-check on a real screenshot in both palettes (CLAUDE.md design rules).
