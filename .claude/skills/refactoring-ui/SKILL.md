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

## Audit order (diagnose before editing)
Sweep in this order, because fixing hierarchy changes what counts as a spacing problem: hierarchy, spacing, typography, colour, depth, images, finishing.
- **P0:** hierarchy collapsed, text unreadable or below AA contrast. Report even if not asked.
- **P1:** off-scale values, ambiguous group spacing, grey on colour, several primary actions.
- **P2:** missing polish, default-looking parts.

Report each finding as: lens, severity, place (`file:line` or screen), rule number above, what it is now, the fix. Fix structural findings first, then re-check on a real screenshot in both palettes (CLAUDE.md design rules).
