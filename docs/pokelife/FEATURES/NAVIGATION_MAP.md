# Navigation map

Written 16 December 2026 from a read of `composeApp/.../ui` (App.kt, Modules.kt, each module's section enum and `go(...)`). It records where things are and where Back goes; the rules are in `DESIGN_SYSTEM.md` 6.7 and win. Tap counts are by structure, not by a phone walkthrough. **The side menu and the settings move (REP-161, REP-162) are decided and not built, so this map still shows the Sections sheet.**

## Screen tree
- **Home tab** (`screens/Home.kt`): Today card, module cards, Quick actions. Shortcuts open Planner, Quick fill and Gear directly.
- **Modules tab** (`screens/Modules.kt`): a menu, then one module at a time. Each module opens a section menu, then its sections.
  - PLAN: Tasks (with Focus), Events, Notes, Settings. CARE, HEAL, MINT, BASE, LINK, WORLD: each with its own section enum and a Back handler that goes section, then module menu.
  - GEAR is a full-screen overlay (`model.gearOpen`) opened from the Modules header; it uses `SectionScaffold`, so its Back key and the system Back both close it, tool first.
  - Quick fill is the same kind of overlay.
- **Pokémon tab** (`pokemon/Collection.kt`): Party, PC, Pokédex, Bag, Mart, Quests. A detail page closes before its section.
- **Me tab** (`screens/Me.kt`): Stats, Settings, Backups, Help. Settings holds General, Privacy, Notifications, Diagnostics, About.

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
| Add a person | 2 (3 with the Quick actions box closed) | Home, Quick actions, Add person: opens the form |
| Export a backup | 3 | Me, Backups, Export a backup (Backups became an entry on the Me menu in 0.377.0) |
| Erase this device | 4 and a hold | Me, Backups, Erase data, Erase this device (left deep on purpose) |

## Findings
- **Fixed in 0.377.0:** Back from a non-Home tab used to leave the app; it now goes Home first. The MINT "Add bill or income" form had no Cancel; it has one. The LINK "Person" and Home "Add person" keys open the People add form directly (as "Memory" already did). Backups is its own entry on the Me menu. Edit forms with a Save beside them say **Cancel**, panels with nothing to save say **Close** (DESIGN_SYSTEM 12B 3).
- **Corrections to the first draft of this map:** "Add person" was already a Home Quick action; "Export a backup" (whole phone, encrypted) and "Export one module" are two features, not a duplicate; the MINT "Expense", "Income" and "Transfer" keys already open the entry form; Gear and Quick fill do handle Back.
- **Left as is, on purpose:** search behind the pull-down (owner, 28 November 2026, DESIGN_SYSTEM 12B 2); the "Add X" key that opens a form (12B 3); Erase this device two taps under Backups with a hold; "Bought" asks for a quantity on a supply so stock stays right; "Add task" on a key and "Add a task" in an empty state are a label and a sentence.
- **Open, needs your call:** starting a focus session from a task takes four taps (open the row, More, Focus on this, Start); a Focus key on the collapsed row would make it two. The Care check-in opens with "Feelings" collapsed. Home's "Add health entry" opens the Readings tab, not Activity.
