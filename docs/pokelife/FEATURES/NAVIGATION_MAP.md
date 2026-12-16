# Navigation map

Written 16 December 2026 from a read of `composeApp/.../ui` (App.kt, Modules.kt, each module's section enum and `go(...)`). It records where things are and where Back goes; the rules are in `DESIGN_SYSTEM.md` 6.7 and win. Tap counts are by structure, not by a phone walkthrough.

## Screen tree
- **Home tab** (`screens/Home.kt`): Today card, module cards, Quick actions. Shortcuts open Planner, Quick fill and Gear directly.
- **Modules tab** (`screens/Modules.kt`): a menu, then one module at a time. Each module opens a section menu, then its sections.
  - PLAN: Tasks, Calendar, Focus, Goals, Settings. CARE, HEAL, MINT, BASE, LINK, WORLD: each with its own section enum and a Back handler that goes section, then module menu.
  - GEAR is a full-screen overlay (`model.gearOpen`) opened from the Modules header; it uses `SectionScaffold`, so its Back key and the system Back both close it, tool first.
  - Quick fill is the same kind of overlay.
- **Pokémon tab** (`pokemon/Collection.kt`): Party, PC, Pokédex, Bag, Mart, Quests. A detail page closes before its section.
- **Me tab** (`screens/Me.kt`): Stats, Settings, Help. Settings holds General, Privacy, Notifications, Backups, Diagnostics, About.

## System Back
1. A form, picker, overlay or detail page closes first (each screen's own handler).
2. Then the section goes to its module menu, and the module menu to the Modules tab's first screen.
3. A tab other than Home then returns to Home (added 0.377.0, DESIGN_SYSTEM 6.7).
4. From Home, Back leaves the app.

## Taps from Home (by structure)
| Job | Taps | Path |
| --- | --- | --- |
| Add a task | 1 | Home, Add task |
| Open the Pokédex | 2 | Pokémon, Pokédex |
| Tick a chore, log a drink | 3 | Modules, module, the row's key |
| Open Settings | 3 | Me, Settings, section |
| Add a person | 4 | Modules, LINK, People, Add person |
| Export a backup | 4 | Me, Settings, Backups (or Privacy), Export |
| Erase this device | 5 and a hold | Me, Settings, Backups, Erase data, Erase this device |

## Findings
- **Fixed in 0.377.0:** Back from a non-Home tab used to leave the app; it now goes Home first. The MINT "Add bill or income" form had no Cancel; it has one.
- **Open, not changed:** Export a backup appears in both Privacy and Backups (`Settings.kt` 304 and 431); Erase sits under "Backups" with exports. Add a person and Export take four steps; Home has no shortcut for them. "Add a task", "Add task" and "Add another" name the same key in three places. HEAL and CARE use "Cancel" and "Close" for the same job. A deep link (`go(..., id, tab)`) lands without a line saying why you are there; not checked on a phone.
