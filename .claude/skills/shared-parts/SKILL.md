---
name: shared-parts
description: The rules for reusing PokéLife's shared UI parts, design system and engines, and for adding a new one. Use before building any feature, screen, widget or WORLD game, before refactoring one, and when SharedPartsTest fails.
---

# Shared parts and engines

The owner wants one design system and one set of engines in the whole app (27 December 2026). Old code moves onto them, and every new feature starts from them.

1. **Look before you build.** Find the job in `docs/pokelife/FEATURES/DESIGN_SYSTEM.md`, "Shared parts", and the engine in `docs/code-map.md`. If one does it, use it.
2. **Extend, do not copy.** If it almost fits, add an option to it. Never make a private version in a module.
3. **A new shared part is written in that table first,** with its job and when not to use it, then built, drawn in the parts gallery (`ComponentGallery.kt` in `composeApp/src/jvmTest`), then used. To see every part before designing a screen: `./gradlew :composeApp:jvmTest --tests "*ScreenshotTest.componentGallery"`, then open `composeApp/build/screenshots/components-dark.png`.
4. **The second use makes it shared.** When a second screen needs the same thing, move it out of the first in the same pull request.
5. **Rules live in the engines, not in screens:** rewards, reminders, saving, dates, random draws and game turns.
6. **Leave a screen better.** When you change an old screen, move the parts you touch onto the shared ones.
7. **An exception needs a reason,** written in that module's own file.

## The guard

`SharedPartsTest` counts hand-made copies per file in `composeApp/src/jvmTest/resources/shared-parts-budget.txt`. It fails when a file gains one, and when a count is higher than what is left. After removing some: `UPDATE_SHARED_PARTS=1 ./gradlew :composeApp:jvmTest --tests "*SharedPartsTest*"`. Raise a line by hand only for something no shared part can do, and say why in the pull request.

A shared part's look is a change to every screen that uses it: show the owner pictures first (CLAUDE.md, screens rule).
