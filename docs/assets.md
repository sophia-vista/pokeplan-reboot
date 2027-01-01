# Where the art and sound come from

## Purpose

For each folder in `assets/`: what it holds, its source, its terms and the command that makes it. What may be used where, and what to show when art is missing, is policy: `docs/pokelife/FEATURES/ASSETS_AND_AUDIO.md`.

## Rules

- Real game assets only, never hand-drawn or generated. The app is private: check each source's terms before any public release.
- **CC BY-NC 4.0** applies to `assets/pmd/`: non-commercial use, with credit to the artists.
- **All other game art, audio, text and fonts are for private use only.** They belong to Nintendo, Game Freak, Chunsoft and Procyon. Where a package below is MIT or GPL-3, that covers the package, not the game art in it.
- Keep licence files, credit tables and receipts next to the files they cover.
- A new folder or source gets its row here in the same change.
- The owner's ROMs are never in the repository. Each script checks the ROM it is given:
  - Red Rescue Team (USA): SHA-1 `9f4cfc5b5f4859d17169a485462e977c7aac2b89`
  - Explorers of Sky (USA): SHA-1 `5fa96ca8d8dd6405d6cd2bad73ed68bc73a9d152`

## Sources

Commits are the ones pinned in the scripts.

| Short name | Source | Commit |
|---|---|---|
| PokeAPI sprites | [PokeAPI/sprites](https://github.com/PokeAPI/sprites) | `7a7d66b` |
| PokeAPI cries | [PokeAPI/cries](https://github.com/PokeAPI/cries) | `b3a9044` |
| SpriteCollab | [PMDCollab/SpriteCollab](https://github.com/PMDCollab/SpriteCollab) | `cf6c95f`; 23 newer forms from `709f2e3`; head points and 13 redrawn forms from `6ecdf17` |
| Emerald | [pret/pokeemerald](https://github.com/pret/pokeemerald) | `9103e52`; Hoenn map `731ad5b` |
| HeartGold and SoulSilver | [pret/pokeheartgold](https://github.com/pret/pokeheartgold) | `8b64f1e` |
| FireRed | [pret/pokefirered](https://github.com/pret/pokefirered) | `ce6406d` |
| Crystal | [pret/pokecrystal](https://github.com/pret/pokecrystal) | `3c813b0` |
| Platinum | [pret/pokeplatinum](https://github.com/pret/pokeplatinum) | `c668969` |
| Rescue Team code | [pret/pmd-red](https://github.com/pret/pmd-red) | `013475a` |
| Showdown client | [smogon/pokemon-showdown-client](https://github.com/smogon/pokemon-showdown-client) | `ab4b77b` |
| Showdown sprites | `play.pokemonshowdown.com/sprites/gen5` | Not pinned: a live site |
| pokemon-assets | [hexparrot/pokemon-assets](https://github.com/hexparrot/pokemon-assets), a fork of itsjavi/pokemon-assets (MIT package) | `2386d43` |
| PKHeX | [kwsch/PKHeX](https://github.com/kwsch/PKHeX) (GPL-3) | `bfe89c7` |
| PokeSprite | [msikma/pokesprite](https://github.com/msikma/pokesprite), `misc/ribbon` (images © Nintendo, Creatures, Game Freak) | master, 23 December 2026: `assets/ribbons/`, the Gen 4 contest ribbons, four marks and the lifetime mark ribbons |
| Pixelarticons | [halfmage/pixelarticons](https://github.com/halfmage/pixelarticons) (MIT) | `c9ecc2d` |

## As built

Checked at 0.525.0. "Not in the app" means the files are in the repository but not bundled. Scripts are in `tools/sprites/` unless a path says otherwise.

### Pokémon

| Folder | What | Source and script |
|---|---|---|
| `pmd/` | Preferred sprites: 983 species and 115 other forms, 1,096 with a shiny | SpriteCollab: official Chunsoft sprites and community sprites in the same style. `fetch_pmd.py` |
| `pmd/portraits/` | Faces for 1,211 forms, up to fourteen each, one strip per form | SpriteCollab, `fetch_pmd.py faces` |
| `sprites/` | Front and shiny stills, 96 x 96 | PokeAPI sprites, `fetch.py` |
| `cosmetic/` | 186 of 226 cosmetic variants, front and shiny. The other 40 (Scatterbug and Spewpa patterns, Mothim cloaks) have no art | PokeAPI sprites, `fetch_cosmetic.py` |
| `animated/` | Black/White animated sprites, generations 1 to 5, as sheets. Only the 13 species without a PMD sprite are in the app | PokeAPI sprites, `fetch_animated.py` |
| `showdown/` | Generation 5 front sprites, species 1 to 649, for WORLD's Who's That Pokémon? | Showdown sprites, `fetch_showdown.py` |
| `cries/` | Latest cry of species 1 to 1025 | PokeAPI cries, `fetch_cries.py` |

**Inside `pmd/`.** Each action is a folder of sheets with its own table (frames, size, frame times, shiny).

| Folders | Forms | Fetched by |
|---|---|---|
| The folder itself: idle, facing front (walk where there is no idle) | 1,098 | `fetch_pmd.py` |
| `attack`, facing front, for contest shows | 1,075 | `fetch_pmd.py attack` |
| `sleep`, `hop`, `eat` | 1,087, 1,081, 243 | `fetch_pmd.py` |
| `walk-down`, `walk-side`, `walk-up` | 1,089 | `fetch_pmd.py`, or `walk` alone |
| `walk-diag-down`, `walk-diag-up` | 1,078 | `fetch_pmd.py diag` |
| `hurt`, `hurt-side` (no away-facing row; the front one stands in) | 1,075 | `fetch_pmd.py hurt` |
| `idle-side`, `idle-up`, `rotate` | 1,078 | `fetch_pmd.py extra` |
| `wake`, `pose`, `deep-breath` | 232, 241, 229 | `fetch_pmd.py extra` |

- Side and diagonal sheets face right; the app mirrors them for left.
- `credits.tsv` names each sprite's artists and `portraits/portraits.tsv` each portrait's. The Pokédex entry shows both.
- `heads.tsv` holds the head centre of 1,096 forms for the front, side and away views: `id dx2 up dx2 up dx2 up`, where `dx2` is twice the distance right of the sheet's centre, `up` the distance above its bottom, and `-` a missing sheet. From SpriteCollab's offset images, `fetch_heads.py`. Bubbles and status icons use it.
- `ground.tsv` holds where all 1,319 forms and looks touch the ground in every sheet, and which of the three shadows they have (8 x 4, 14 x 6 or 22 x 8 pixels). From SpriteCollab's shadow images, `fetch_ground.py`, whose first lines give the format. Every shadow and every pose is placed by it.
- `derived-shiny.tsv` lists the 293 forms with a derived shiny. `derive_shiny.py` gives each colour of the form's own sheets the change of hue, saturation and value between its real regular and shiny stills. No pixel is drawn.
- Species still missing, where their art may come from and what waits for permission: `docs/ASSETS/OPEN_ITEMS.md`.

### Items, badges, types and interface

| Folder | What | Source and script |
|---|---|---|
| `items/` | Item icons for the Bag, menus and tools. Also all 74 Berry and 31 Mail icons, which are not in the app except Tropic Mail. Some icons are copied here from `items-all/` when a feature needs them | PokeAPI sprites, `fetch_items.py` (`extras` for Berries, Mail and badges) |
| `items-all/` | 2,028 more item icons, 20 MB. Not in the app: copy one into `items/` to use it | PokeAPI sprites, `fetch_items.py all` |
| `badges/` | 77 Gym and Contest badges. 1 to 40 are in the app, for PLAN's goals | PokeAPI sprites, `fetch_items.py extras` |
| `types/` | 18 type name plates, Sword and Shield style | PokeAPI sprites, `fetch_items.py` |
| `pmd-items/` | 214 Mystery Dungeon item pictures, `pmd2-001` to `-214`, cut from a sheet by Null, ripped by redblueyellow ("no credit needed, but it's appreciated"). WORLD's rank badges (197 to 201 and 211), coin (072) and Wonder Boxes (065 to 067), and icon choices in the launcher | Owner's sheet; `manifest.tsv` gives each one's place |
| `pixelarticons/` | White 24 px glyphs for simple controls, tinted in the app | Pixelarticons, `fetch_pixelarticons.py` |
| `fonts/pokemon_dp*.ttf` | Display font, regular and bold: a recreation of the games' font. `tools/fonts/patch_zero.py` added the barred zero and the peso sign, `centre_metrics.py` centred the letters, `fix_degree.py` repaired the bold degree sign | pokemon-assets |
| `fonts/pmd-dialogue.*` | Dialogue bitmap font: Latin letters with accents, digits and marks. The rows below the credit line, `( ) / % & ₱ = * # – —`, are not from the game: they were drawn by hand to match (owner). The É is the game's E with the accent from its squashed É set above it (owner) | Ripped by John2k4; drawn marks and measurements by `tools/fonts/cut_pmd_font.py` |
| `fonts/fusion_pixel_12px.ttf` | Chinese characters and kana, used by the launcher's pixel text when a string has them. SIL Open Font License 1.1 (`LICENSE-fusion-pixel.txt`) | Fusion Pixel Font 12px Proportional SC by TakWolf, the `@fontsource` npm package converted from WOFF with fonttools |

### Places and scenes

| Folder | What | Source and script |
|---|---|---|
| `scenes/` | Eleven battle backdrops: city (PLAN), meadow (CARE), forest, route, mountain, volcano cave, beach, desert, thunder plains, ice cave, damp cave | Showdown client (by the Showdown artists), `fetch_scenes.py` |
| `scenes/spring.png` | CARE's hot spring: whole tiles of Lavaridge Town, rearranged | Emerald, `compose_hot_spring.py` |
| `backgrounds/` | Black/White PC box wallpapers 01, 07, 08, 11, 12 and 15, drawn tiled and mirrored at a whole-number scale | PKHeX (licence file beside them), no script |
| `contest-fx/blender*.png`, `contest-fx/pokeblock-*.png`, `contest-fx/kind-*.png` | The Berry Blender, the five Pokéblocks and the five contest kind plates | Emerald, `compose_contest_halls.py` |
| `scenes/contest-*.png` | The five contest stages (Cool, Beauty, Cute, Smart, Tough), drawn from the game's own tiles and maps | Emerald, `compose_contest_halls.py` |
| `athlon/` | Pokéathlon courts (hurdle track, relay loop, jumping wall, stage, snow court) and `prop-*` art: snowball, slabs, lamps, team rings, dust, stars, SWITCH and LAPS | HeartGold, `fetch_athlon.py` |
| `paldea/league.png`, `court.png` | The Ace Tournament's League building and the Artazon Gym court, each cropped. Nintendo art, private use only | Scarlet and Violet images from Bulbagarden Archives, supplied with the approved mock, no script |
| `paldea/showdown.js` | The Pokémon Showdown simulator for the Ace Tournament, 6.3 MB (1.0 MB compressed). MIT, licence in `LICENSE-pokemon-showdown.txt` | `@pkmn/sim` 0.11.3, `npm install` then `npm run build` in `tools/paldea` |
| `maison/lobby.png`, `room.png`, `stage.png` | The Battle Maison's lobby and battle hall, flattened from the game's 3D maps. Nintendo art, private use only | X and Y maps supplied by the owner (not in the repo), `compose_maison_xy.py` |
| `galar/stadium.png`, `field.png`, `badge-1..8.png` | The Stadium League's Turffield Stadium, Hammerlocke battlefield and the eight badges. Nintendo art, private use only | Sword and Shield images from Bulbagarden Archives, scaled down, no script |
| `pelago/*.png` | The five Poké Pelago isles (Training has a grown stage) and the Poké Bean. Nintendo art, private use only | Sun and Moon screenshots from Bulbagarden Archives, the games' own marks painted out by hand |
| `hisui/village.png` | Jubilife Village's south road, for Hisui's Village Defence. Nintendo art, private use only | Legends: Arceus map from Bulbagarden Archives, cropped to 480 x 480 from (240, 440) |
| `maison/banner.png`, `person_*.png` | Trophy banner and people | Emerald, `compose_maison.py` |
| `hoenn/` | Secret Base tilesets, 24 room maps, 43 decorations and 32 Berry tree sheets. For places in the life modules | Emerald, `fetch_pret.py` |
| `hoenn/room/` | Six finished rooms and 42 see-through decorations, for BASE. In the app | `compose_secret_base.py` |
| `hoenn/plots/` | Five Berry trees (Cheri, Aspear, Pecha, Chesto, Rawst), dirt pile and sprout, for BASE. In the app | `prepare_berry_trees.py` |
| `world/` town, guild room, summit, cave, café, `map-1` to `map-8` | WORLD pictures and the Mystery Dungeon map in eight stages. `map-9` has the game's own dots and is not used | Owner's rips from Explorers of Sky and Rescue Team by redblueyellow ("no credit needed"); committed crops, no script |
| `world/fx/` | Four attack effects: hit, welcome, steam, sparkle | The Spriters Resource, Explorers of Sky attack effects |
| `world/map-kanto`, `-johto`, `-hoenn`, `-sinnoh` | Region maps built from the games' own tiles. Sinnoh's is brightened, cropped and halved, with its cursor tile repainted as route | FireRed, Crystal, Emerald, Platinum; `fetch_<region>_map.py` |

In `hoenn/`, except `room/` and `plots/`: pictures are indexed and palette colour 0 (green) means transparent. Room `tiles.png` holds grey indices to draw with `palettes/NN.pal`. Only `room/` and `plots/` are in the app.

### Mystery Dungeon maps and tiles

For WORLD, the launcher and the page backgrounds. Each map or tileset shows its first palette and first animation frame.

| Files | What | Source and script |
|---|---|---|
| `rescue-maps/` | All 245 Red Rescue Team ground maps. `maps.tsv` describes them, `sources.tsv` is the receipt | Rescue Team code, `fetch_rescue_maps.py`. No ROM needed |
| `sky-maps/` | 440 Explorers of Sky ground maps, without the warning and ratings screens | Sky ROM, `extract_sky_maps.py` |
| `contest-fx/` | One move effect per type for contest shows, with frame times | Sky ROM rip (`rip/sky/effects`), `pick_contest_effects.py`, copied as they are |
| `water/ripple.png` | The hot spring's ripple, three frames of 64 x 40 (effect 001-16, 200 ms each) | Sky ROM, `extract_sky_effects.py`, copied as it is |
| `rescue-maps/collision/`, `sky-maps/collision/` | Where Pokémon can walk, one mark per 8 px tile: Pokémon Square, Treasure Town south (`T00P01`) and north (`T01P01A`, `T01P02A`). Treasure Town east has no usable collision in the game | The games' own data, `extract_map_collision.py` (`--sky ROM` for Sky) |
| `tiles/rr-NN.png` | 64 Rescue Team dungeon tilesets. `rr-tilesets.tsv` names their dungeons; 44 have no known name | Rescue ROM, `tools/tiles/extract_rescue_tiles.py` |
| `tiles/ex-NNN.png` | 144 Explorers of Sky tilesets. `ex-tilesets.tsv` names their dungeons where known | Sky ROM, `tools/tiles/extract_sky_tiles.py` |
| `tiles/rr-NN-auto.png`, `ex-NNN-auto.png` | Each tileset's full edge set: 47 neighbour shapes by six rows (three wall variants, three water) | The same two scripts. `--auto-only` for Rescue Team leaves the rest alone |
| `tiles/<dungeon>.png` | 26 older Explorers of Sky tilesets by dungeon name, for WORLD's expeditions and the town | Sheets by SilverDeoxys563 on The Spriters Resource (credit appreciated), kept in `tiles/sheets/`; `tools/tiles/cut_tiles.py` |
| `tiles/floor-traps.png`, `floor-items.png` | The launcher floor's traps and stairs (35) and item pictures | Sky ROM, `tools/tiles/extract_sky_floor.py` |
| `tiles/trap-*.png`, `trap-fx.tsv` | Spin, Gust, Slow and Poison trap effects with anchors and timing | Rescue ROM and code, `cut_rescue_effects.py` |

A tileset atlas is 6 x 4 tiles of 24 x 24: wall block, water block, ground and two alternates. All sources share this layout. Sheets whose walls rely on colour cycling, or that have no walls or water, are not used.

Only some maps are bundled: the Friend Areas, team bases, town places, the maps stories use and the collision files. The build file lists them.

### Status and weather

| Files | What | Source and script |
|---|---|---|
| `status/` | Status and stat icons and the Confused ducks, from the owner's `sheet.png` and `sheet2.png` | `cut_status.py` |
| `status/sky-*.png`, `emotes.tsv` | Eight emotes with their own frame times | Sky ROM through `rip/sky/effects`, `cut_sky_emotes.py` |
| `status/rr-poison.png` | The 16-frame Poison skull. It uses the game's Badly Poisoned purple on purpose; plain Poisoned is white | Rescue ROM and code, `cut_rescue_status.py` |
| `weather/` | Rain, snow, blizzard, sand and cloud shadows, from the owner's Rescue Team sheets in `source/` | `cut_weather.py` |
| `weather/ramps.tsv` | The dungeon's colour table for each weather | Rescue Team code, `tools/weather/extract_ramps.py` |

Weather sheets, for anyone re-cutting them:

| Picture | Frame | Frames | The game's layer |
|---|---|---|---|
| Snow | 64 x 32 | 16 | W03P01, rip frame f is animation frame f + 2 |
| Snow in a dungeon | 32 x 32 | 16 | A window of W03P01, same frame |
| Blizzard | 32 x 32 | 16 | W03P03, frame f + 9 |
| Clouds | 720 x 408 | 1 | W01 |
| Sand 1 and 2 | 120 x 32 | 1 each | Dungeon effect 239 |
| Rain | 240 x 160 | 61 | Dungeon effect 16 |

Cut the sand at rows 608 to 639 of `misc.png`: higher rows include the sheet's caption. Colours are the game's 5-bit values at `v * 255 / 31`. `tools/weather/inspect_sheets.py` reports the frames and `match_sheets.py` compares them with the game's layers. How weather plays is in `docs/pokelife/FEATURES/LAUNCHER.md`.

### Sound

| Folder | What | Source and script |
|---|---|---|
| `sfx/` select, jump, heal, escape, `evolution` (first 6.5 seconds), `door-enter`, `pokemon-center` | Mainline effects | pokemon-assets, `fetch_sfx.py` |
| `sfx/` interface, launcher and emote sounds | Red Rescue Team clips. `provenance.tsv` gives each one's game sound id and whether the owner named or picked it, the game's code shows it, or it is a guess | A sound dump not in the repository, `convert_pmd_sfx.py` |
| `sfx/` twenty-one sounds the owner picked by ear: Focus starts, back to Focus, an Egg after Focus, a calm break, long press, pin, move and uninstall an app, to the PC, a good mark (Berry Blender hit, combo), applause, a star, Contest lost, a goal reached, a meal or weight or dose logged, buying and paying, picking berries, an Egg shaking, a shiny, a region opened, a faint | Emerald's own songs, played from the game's data by its sound engine's rules | Emerald, `render_emerald_sfx.py` |
| `sfx/` thirteen Mystery Dungeon sounds the owner picked by ear: a level, three hits, treasure, a job done or a run won (`job-done`), a team back (`news`), research, Rescue Base's next stage, a catch, an evolution done, a battle won, a battle or expedition lost | Red Rescue Team's own songs, played from the game's data by its sound engine's rules | pret/pmd-red, `render_rescue_sfx.py` |
| `sfx/` `recruit`, `stairs-down`, `learn` | Copied from `pmd-sfx/` for the events the game uses them for | `pick_pmd_sfx.py` |
| `sfx/` trap and trap status sounds | Copied from `pmd-sfx/`, ids traced in the game's code | `rescue_trap_sfx.py` |
| `sfx/story-*` | Twelve cutscene sounds: at most 4.5 seconds, faded, levelled to -15 dB and limited at -1 dB | Cut from Explorers of Sky renders, `convert_story_sfx.py` |
| `pmd-sfx/` | All 496 Rescue Team effects. `NNN` is the game's own sound id; `triggers.tsv` says what plays it (310 known, 110 leads, 76 unknown). Not in the app | Rescue ROM, `extract_rescue_audio.py`, then `build_sfx_catalog.py` |
| `sky-sfx/` | 52 Explorers of Sky sounds: 11 system sounds, 14 jingles, 27 short music files. Three are packed for the alarm tunes, and no other moment plays them: `jingle-mission-success`, `jingle-decent-sentry-duty`, `jingle-team-charm-jingle` | Sky ROM, `extract_sky_audio.py` |

- **The ROM renders are approximate and have not been listened to.** Vibrato, reverb and pan are ignored, and some channels are plain synthesis. This covers `pmd-sfx/`, `sky-sfx/` and everything cut from them. The method and an audit of the guesses are in `assets/pmd-sfx/README.md`; the sheet to fill in while listening is in `docs/ASSETS/OPEN_ITEMS.md`.
- Not committed: the music of either game, and Explorers of Sky's 41 event sound files, whose sound bank is not identified.
- `pokemon-center`, `drawer-open`, `drawer-close`, `reminder` and `timer-done` are not bundled as app sounds. Android's notification sound is its own file, `pokelife_notify.ogg`.

### Reference only

- `rip/sky/`: the decoded Explorers of Sky text, scripts, tables, portraits, backgrounds, textures and 1,020 effect animations. Its README says what is where. Made by `tools/rip/rip_sky.py` and `extract_sky_effects.py`. The app does not bundle it, but some of its lines are used for shopkeepers, rescue notices and recruits, and a test checks them against the rip.
- `assets/npc/`: `kecleon-purple.png`, the Kecleon Shop's second keeper (SpriteCollab 0352 "Purple", Chunsoft and Top_Kec, CC BY-NC 4.0; `tools/sprites/cut_keepers.py`). A real `oak.png` placed there would show in the intro.

## Regenerating

**Before you start**

- Run the fetch scripts as `python3 -I <script>`. Run them only when assets must change: they download a lot and most skip files that exist.
- `fetch.py` and `fetch_items.py` need the species cache first: `python3 -I tools/species/generate.py` (PokeAPI data, commit `6fd69df`, cached in the git-ignored `tools/species/cache`). `fetch_items.py extras` does not.
- `fetch_pmd.py` needs `assets/sprites/manifest.tsv`.
- Pillow is needed for anything that cuts or converts pictures, numpy for rendering sound, ffmpeg for writing it, fonttools for the font scripts.
- The Explorers of Sky picture scripts need `pip install ndspy skytemple-files "pillow<11"` in a virtual environment. Newer Pillow breaks SkyTemple's palettes. `extract_map_collision.py` needs SkyTemple too. The Sky sound script needs only ndspy and numpy.
- Our own decoders follow published format notes: pret's code for Rescue Team maps, ppmdu's notes for Explorers of Sky sound. The pmd-agents importer (proprietary licence) was read only to confirm a layout; none of its code is used.
- Scripts that read a game's code need a checkout of that pret repository, cloned with git.

**Mystery Dungeon sprites**

1. A plain `fetch_pmd.py` run takes about 25 minutes and rewrites `pmd.tsv` and `credits.tsv` from the pinned commit. That drops the 23 newer forms.
2. Put them back with `fetch_pmd_new.py`. It exists because SpriteCollab's `tracker.json` is behind its folders; it adds named forms without touching the rest.
3. `refresh_pmd.py --commit <sha>` fetches again the forms SpriteCollab has redrawn. `--dry-run` only lists them.
4. Fetch the other rows with `diag`, `hurt`, `extra` and `faces` as needed.
5. After a full fetch, delete `derived-shiny.tsv` and run `derive_shiny.py`, then `fetch_heads.py`. After any fetch that adds or changes a sheet, run `fetch_ground.py`; `SpriteGroundTest` fails until you do. After `refresh_pmd.py --commit <sha>`, give it the same `--commit`. Last, run `tools/assets/manifest.py`.
6. Compare the form counts with the table above and check that every new form has its artists in `credits.tsv`.

`pmd_audit.py --cache DIR --write` lists which species have a sprite in SpriteCollab or its forks, in `docs/ASSETS/PMD_SPRITE_MANIFEST.json`. Fork sprites without permission stay out of `assets/`.

**Sound**

- `extract_rescue_audio.py ROM OUT --ogg`, with `--songs` for a range of ids.
- `extract_sky_audio.py ROM OUT --ogg --kinds se,me`; `bgm` and `traps` are the other kinds.

**After a change**

`assets-manifest.tsv` lists every packaged asset with its source, creators, licence and checksum, and `jvmTest` fails when it is out of date. Run `python3 -I tools/assets/manifest.py` after adding or changing an asset, update the row here, keep the receipt table beside the files, and run the asset tests in `composeApp` (sounds, PMD sheets, item icons, story maps, launcher art).

## Ideas

- The pokemon-assets package also has GBC, GBA and DS fonts, menu sprites, ribbons, marks, type badges, more effects and music.
- Region maps for Unova, Kalos, Alola, Galar, Paldea and Hisui: `docs/ASSETS/OPEN_ITEMS.md`, "Region maps we could use".
