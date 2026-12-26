
## Sprite pixel size and shadows
- The sprite pixel size comes from screen density (`density * 1.75`), which matches the launcher town's pixel on common phones. The window width is not used: it is unreliable in the screenshot renderer, so pictures would not show what a phone shows.
- Featured Pokémon (Home buddy, Pokédex entry, cutscenes) may use double that size.
- Surfaces with their own shadow (the launcher town, the buddy stage) pass `shadow = false`.
