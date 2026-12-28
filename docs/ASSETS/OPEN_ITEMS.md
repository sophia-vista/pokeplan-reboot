# Art and sound: what is still open

## Purpose

What is missing, unheard or undecided in the app's art and sound, and where a missing piece might come from. What the app has, with its sources, is in `../assets.md`. What may be used and what shows when art is missing is in `../pokelife/FEATURES/ASSETS_AND_AUDIO.md`.

`PMD_SPRITE_MANIFEST.json` beside this file is the full list for the species below, written by `tools/sprites/pmd_audit.py --cache DIR --write`. Run it again after a SpriteCollab update: it shows whether a sprite was approved.

## Open in the app

- **Two sizes in one list.** The 13 species on Black/White sheets are fitted to their box and look larger, and in another style, than Mystery Dungeon neighbours. Needs a decision on one scale.
- **No sound rendered from Rescue Team or Explorers of Sky has been checked by ear** (REP-370). See "Sounds to listen to".
- **One face for every event** on the 332 portrait strips that hold only the normal face (208 species, a third of generation 8 and nearly half of 9). A limit of the source.
- **Minior and one other form** have no still pair to take a shiny from, so they stay regular.
- **Sprites drift apart:** each keeps its own frame clock, so they cannot be shown in step. 19 idle sheets have a single frame.
- **Cries:** pitch and speed change together on the web player, and the short delay before a story cry (`StoryCues.CRY_LEAD_MILLIS`) is not exact.
- **Declared but played nowhere:** `QUICK_ESCAPE` and the story clips `FLOOD`, `HUMMING`, `OMINOUS`, `TEAM_CHARM` and `TEMPORAL` in `Cries.kt`.
- **Not fetched:** the faces Crying and Shouting, and the animations Charge, Shoot, Laying, EventSleep, Nod, Sit and LookUp. Whatever is fetched needs a fallback and the same credits.
- **Idea:** step through a Pokémon's faces and animations from its page.

## Sprites we lack

### Drawn, but not cleared (8 species)

None is in the app. Each needs the artist's permission or a SpriteCollab approval.

| Species | Where it is | Credit | Next step |
|---|---|---|---|
| Tranquill (520) | lxsmnsyc fork `compact/unova/0520/0000`, sylvainpolletvillard fork `sprite/0520`, Pokémon Auto Chess | Pokejavi. | Ask Pokejavi. on the SpriteCollab Discord |
| Shelmet (616), Frillish (592, both coats), Bouffalant (626) | lxsmnsyc fork | Pokejavi. | The same |
| Crustle (558) | lxsmnsyc fork, Pokémon Auto Chess | JFain | Ask JFain |
| Simisear (514) | lxsmnsyc fork | Only a Discord id, kept in the manifest | Find the contributor through SpriteCollab |
| Simipour (516) | lxsmnsyc fork | None recorded | Look in the fork's commit "add: simisear and simipour" |
| Okidogi (1014) | Pokémon Auto Chess only, no frame times | None recorded | Ask the Auto Chess maintainers |

### Another style only (9 species)

Squawkabilly (931), Mabosstiff (943), Shroodle (944), Brambleghast (947), Toedscruel (949), Klawf (950), Rabsca (954), Espathra (956) and Flamigo (973) are on DarkusShadow's Paldea overworld sheets, free to use with credit. They are not in Mystery Dungeon style and were not opened (the site asks for a login). Using them needs a decision on a fallback style.

### In SpriteCollab, but unfinished

These are in the app with at least an idle.

| Species | Missing of walk, attack, hurt, sleep |
|---|---|
| Stunfisk (618), Aromatisse (683), Toucannon (733), Dolliv (929), Grafaiai (945), Ting-Lu (1003), Gouging Fire (1020) | All four |
| Iron Treads (990), Raging Bolt (1021) | Walk, attack, hurt |
| Sirfetch'd (865), Copperajah (879) | Attack, hurt, sleep |
| Jellicent (593), Toedscool (948) | Attack, hurt |
| Stonjourner (874), Arctovish (883) | Hurt, sleep |
| Orthworm (968) | Hurt |
| Pecharunt (1025) | Attack |

Only one form exists for Pyroar (female), Falinks (Brass and Trooper), Gimmighoul (Roaming) and Miraidon (Low Power).

### Only a portrait

Blitzle (522), Zebstrika (523), Throh (538), Tirtouga (564), Carracosta (565), Amoonguss (591), Trumbeak (732), Gumshoos (735), Shiinotic (756), Oranguru (765), Carkol (838), Coalossal (839), Mr. Rime (866), Zarude (893), Maschiff (942), Brute Bonnet (986), Iron Jugulis (993), Wo-Chien (1001), Chien-Pao (1002), Iron Boulder (1022), Iron Crown (1023).

Next, in order of likelihood: ask the "Arène Pokémon" and Pokémon Battlegrounds channels where their sheets come from; ask on SpriteCollab's Discord what is being drawn; decide on Showdown's pixel sprites (REP-174). Hand-made art is against the art rule.

### Where we looked

| Source | Result |
|---|---|
| [PMDCollab/SpriteCollab](https://github.com/PMDCollab/SpriteCollab), CC BY-NC 4.0 | The source. Its `tracker.json` is behind its folders: trust `AnimData.xml` and the tree |
| [lxsmnsyc fork](https://github.com/lxsmnsyc/SpriteCollab) | Seven unapproved species. Credits were written by the maintainer, so not cleared |
| [sylvainpolletvillard fork](https://github.com/sylvainpolletvillard/SpriteCollab) | Tranquill, without a credit file |
| [Pokémon Auto Chess](https://github.com/keldaanCommunity/pokemonAutoChess) | Okidogi, Tranquill, Crustle. No artist, licence or frame times |
| [PokeBattle](https://github.com/GustavoGFV/PokeBattle) | Bouffalant in part, no artist |
| DarkusShadow, DeviantArt pages 967776690 and 967779547 | The nine species above, another style |
| [CustomSpriteCollab](https://github.com/audinowho/CustomSpriteCollab), [RawAsset](https://github.com/PMDCollab/RawAsset), [GameDataPacks](https://github.com/PokemonWorkshop/GameDataPacks), [pmd-agents](https://github.com/kevanwee/pmd-agents), pret's Rescue Team and Sky code | Nothing more for these species |
| Eevee Expo resources 1101 and 516 | Mainline style, not looked into |

Not searched: Discord archives, fan games and other artists' portfolios.

## Region maps we could use

Unova, Kalos, Alola, Galar, Paldea and Hisui show as lists, because their maps are not in `assets/world/`. These were found and checked. All are Nintendo and Game Freak art, for private use only, and no site grants a licence. pret has no code for generation 5 and later, so they are downloads: each needs a `fetch_<region>_map.py`, a row in `../assets.md`, `mapName`, `mapWidth` and `mapHeight` in `Layers.kt`, and a marker for each of its nine dungeons in `World.kt`.

| Region | Best source | Size | Note |
|---|---|---|---|
| Unova | `https://www.pokewiki.de/images/9/91/Map_Einall_%28S2W2%29.png` (Black 2 and White 2) | 256 x 168 | The game's own town map, same look as Sinnoh's |
| Kalos | `https://www.serebii.net/pokearth/kalos.png` | 320 x 210 | The X and Y fly map, low resolution |
| Alola | `https://images.wikidexcdn.net/mwuploads/wikidex/6/6c/latest/20160602144055/Alola.png` | 3200 x 2262 | Official painted map |
| Galar | `https://www.pokewiki.de/images/1/17/SWSH-Ingame-Karte_Galar_Pok%C3%A9mon_Schwert_Version_3.png` | 1920 x 4932 | The game's map, mainland only |
| Paldea | `https://www.serebii.net/pokearth/paldea/map/tile_3-{x}-{y}.png`, x and y 0 to 15 | 4096 x 4096 | A render without markers; not confirmed as the game's own screen |
| Hisui | `https://images.wikidexcdn.net/mwuploads/wikidex/5/5b/latest/20210819111244/Hisui.png` | 3840 x 2133 | Painted map; not confirmed as the game's own screen |

Cleaner painted maps exist for two: Unova, `https://images.wikidexcdn.net/mwuploads/wikidex/2/29/latest/20160818015101/Teselia_N2B2.png` (1536 x 1006), and Kalos, `https://images.wikidexcdn.net/mwuploads/wikidex/0/05/latest/20160917035956/Mapa_Kalos.png` (1032 x 676).

Unova and Kalos match the four maps we have. The other four would have to be shrunk to about 256 pixels wide with few colours, which converts a real picture but will look less crisp. The owner decides from pictures (REP-259).

## Sounds to listen to

Rendered by `tools/sprites/extract_sky_audio.py` as an approximation and never heard. Play each file in `assets/sky-sfx/` (the traps are in `assets/sfx/`) and fill in the last column (cursor, confirm, back, error, fanfare, drone). Interface sounds and a jingle for module events wait on this. The Rescue Team clips have the same question: `assets/pmd-sfx/README.md`. Record the result in `../assets.md`.

| File | Seconds | Sounds like |
|---|---|---|
| `se_sys-00.ogg` | 0.02 | |
| `se_sys-01.ogg` | 0.07 | |
| `se_sys-02.ogg` | 0.35 | |
| `se_sys-03.ogg` | 0.08 | |
| `se_sys-04.ogg` | 0.04 | |
| `se_sys-05.ogg` | 0.25 | |
| `se_sys-06.ogg` | 0.21 | |
| `se_sys-07.ogg` | 0.58 | |
| `se_sys-08.ogg` | 1.06 | |
| `se_sys-09.ogg` | 1.05 | |
| `se_sys-10.ogg` | 0.09 | |
| `me0000.ogg` | 1.86 | |
| `me0001.ogg` | 2.92 | |
| `me0002.ogg` | 2.25 | |
| `me0003.ogg` | 2.33 | |
| `me0004.ogg` | 1.45 | |
| `me0005.ogg` | 2.30 | |
| `me0006.ogg` | 1.86 | |
| `me0007.ogg` | 1.07 | |
| `me0008.ogg` | 2.70 | |
| `me0009.ogg` | 1.63 | |
| `me0010.ogg` | 4.60 | |
| `me0011.ogg` | 7.71 | |
| `me0012.ogg` | 2.72 | |
| `me0013.ogg` | 4.92 | |
| `trap-slumber.ogg` | 0.91 | |
| `trap-spin.ogg` | 1.00 | |
| `trap-gust.ogg` | 0.19 | |
| `trap-poison.ogg` | 0.20 | |
| `trap-slow.ogg` | 0.48 | |
