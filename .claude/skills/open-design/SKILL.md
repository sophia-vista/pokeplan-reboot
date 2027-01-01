---
name: open-design
description: Prototype a new or redesigned PokéLife screen in OpenDesign and get the owner's yes before building it in Compose. Use when a screen needs a new drawing or the owner asks for design options; not for small fixes or screens that already have an approved drawing.
---

# OpenDesign prototypes

## Before designing
- Read the backlog row, the module's file in `docs/pokelife/MODULES/`, `docs/pokelife/FEATURES/DESIGN_SYSTEM.md` and `docs/pokelife/DRAWINGS/README.md`. Where a prototype and a rule differ, the rule wins.
- Open the Open Design app first, then start the coding agent. If calls time out, the app has restarted on another port: restart the agent.
- Use the PokéLife design system in the project.

## Never
- Put real data in a prompt or a file. Use made-up examples. Never Heal or Mint records.
- Draw or generate art. Leave a sprite's place empty for a real game asset.
- Copy prototype HTML or CSS into the app. Write Compose with the shared parts (`shared-parts`, `compose-ui`, `spacing-system`).

## Steps
1. Make 2 or 3 phone options (360 wide), each in light and dark.
2. The owner picks one by picture.
3. Save the picked picture as `docs/pokelife/DRAWINGS/<name>.png` and add its table row. Nothing else from OpenDesign goes into Git.
4. Build it, then show before, approved design and as built, and wait for the owner's yes.

A generation run spends the agent's own usage allowance and can take 5 to 30 minutes. Start one only when the owner asked for designs.
