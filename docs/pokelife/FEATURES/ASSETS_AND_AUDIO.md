# Assets and audio

## Purpose

The policy for art and sound in every module, WORLD and the launcher: which art goes where, what to show when a picture or sound is missing, how pixels and sound are treated, and what the licences allow.

Not here: where each file comes from and how to regenerate it (`docs/assets.md`), components, spacing and motion (`FEATURES/DESIGN_SYSTEM.md`), which species and forms exist (`FEATURES/POKEMON_ECOSYSTEM.md`), notification sounds (`ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md`), and when a module or the launcher shows something (that module's file).

## Rules

### Real assets only

- Every Pokémon, item, place and sound is a real game asset with a recorded source. Never hand-draw, generate or procedurally draw pixel art. Never build a missing pose, face or form by deforming another picture.
- Interface chrome (boxes, borders, bars) is drawn in code and owned by the Design System. Modules do not add their own image borders or panel skins. A bitmap frame, if one is ever used, is a neutral, licence-cleared part, cut in nine so its corners never stretch.
- An asset being available is not a reason to use it.

### Which art goes where (owner)

These three win over any other line about art.

1. **Pokémon sprites and portraits are Mystery Dungeon (PMD SpriteCollab) first, everywhere.** The fallback is a mainline sprite in the Generation 5 (Black/White) style.
2. **A life module may show scenes, backgrounds, effects and concepts from any real Pokémon game,** Mystery Dungeon included. Use what fits the moment best.
3. **Everything else in a module (rooms, furniture, items, icons)** uses whichever real game asset fits the 2D pixel look. No 3D-era art.

### Icons

- Mainline item icons identify tools, items and menus in the modules. Mystery Dungeon item icons may be used where they fit better.
- Pixelarticons are for simple controls only (add, edit, close, arrows, copy, play). They never stand in for a Pokémon, an item or decoration. Do not mix in another icon family.
- A picture keeps its own identity: do not use one item's icon for a different mechanic.
- With no fitting asset, use a text label or a standard icon, never an unrelated Pokémon.

### Identity

Look art up by the Pokémon's own species and form ids, whether it is shiny, and the pose or face wanted. Never by display name, translated name or regional number. The asset layer keeps no second list of species.

### When something is missing

| Missing | Show |
|---|---|
| PMD sprite of the form | The mainline still of the same species and form. Another form of the species only where the difference would not mislead, decided form by form |
| Any sprite | A still frame of the same Pokémon if one exists, else name and label. Never another species |
| Walk direction | The nearest direction if it does not look like walking backwards, else a still |
| Sleep, hop, eat or another action | A still or no action. Never fake movement by flipping, scaling or bending a still |
| Battle move animation | A still or portrait with the standard effects. Do not suggest the move was animated |
| Shiny | The normal colours only where the screen does not promise a shiny |
| Portrait face | The mapped near face of the same form, then another face of it, then the compatible base form, then no portrait. The dialogue box stays laid out correctly |
| Cry | Silence. Never another species' cry |
| Sound effect | Silence. The action still works |

- Do not claim full coverage. Coverage differs by pose, face, form and generation.
- The face map is one shared table and matches by meaning. An angry or tearful moment is never given a cheerful face. Never recolour or redraw a portrait to make an emotion.
- A static scene is always an acceptable fallback. Movement and effects are optional.

### Drawing pixels

- Keep the source's pixels, frame sizes, transparent padding and frame times. No smoothing, blur, glow or antialiasing; nearest-neighbour sampling only.
- Prefer whole-number scales and whole-pixel positions. Frames share one foot line, so a Pokémon does not jump between poses.
- Mirroring a right-facing sheet for left is allowed.
- Frame times come from the source. No single delay for everything.
- Animate only what can be seen. Pause off screen and in the background, and respect Reduce motion and battery saver.
- The bitmap dialogue font is for short text it can draw, never long utility text. A missing character must stay readable.
- Animation never changes game state or grants a reward.

### Sound

- Sound is optional and never carries information alone. Every sound has a visible, accessible equivalent, and nothing timed depends on hearing.
- Each sound needs a named trigger and a reason it helps. If a clip does not suit its event, change the clip, not the event.
- Sound effects and Pokémon cries have separate volumes. Ambience and music, if added, each get their own control. There is a way to mute everything.
- A muted player stays muted, with no nagging. Sound and Reduce motion are independent.
- One action makes one sound. No repeated or continuous cries, no stacked reward jingles, no sound from scrolling, polling, redrawing or every touch in a gesture. A cry is not a general tap sound.
- Important and dialogue sounds come before ambience. Low-priority repeats are dropped.
- Respect audio focus, ringer and Do Not Disturb, and the system media volume. Never play because the app opened, the screen unlocked or a notification arrived.
- Looping or ambient sound stops when its screen is hidden, in the background or off.
- A reminder's sound belongs to its Android notification channel. Never play the same alert in the app as well.
- Keep clips short and avoid sudden loud peaks.
- Never swap a clip ripped from the game for a rendered one without listening to both.

### Per area

| Area | Limit |
|---|---|
| PLAN | Nothing that slows task capture or Focus |
| CARE | A reaction only after a deliberate action. Diary content never chooses art or sound and never leaves CARE |
| HEAL | Records and readings stay readable and are never conveyed by sound or animation alone |
| MINT | Minimal helper and icon use. No noisy rewards around balances, transactions or alerts |
| BASE | No decoration on household records |
| LINK | Pokémon art never suggests another person's status or intent |
| GEAR | A helper Pokémon is looks only. The tool works, and has a normal icon, without one |
| WORLD | The richest use of art and sound. The story engine owns timing |
| Launcher | Movement and ambient cries stop when hidden and follow the player's settings |

### Licences

- **The app is private. No public release is planned.** Nothing here is cleared for publishing or for earning money.
- PMD SpriteCollab art is **CC BY-NC 4.0**: non-commercial use only, and the artists are credited by name, not only as "SpriteCollab".
- Other game art, audio and fonts belong to Nintendo, Game Freak, Chunsoft and their partners: private use only. A repository's licence, such as MIT or GPL, covers its package, not the game art inside.
- Every asset has a source, creators and terms in `docs/assets.md` or the table beside it. Art with unknown or pending permission stays out of `assets/`.
- Do not publish a pack of the raw sprites or game rips.
- Before any public release: check the rights of every bundled asset at its source, get permission, or remove it.

### Getting and packaging assets

- Assets come from scripts in `tools/` pinned to a fixed commit, or from the owner's own ROMs and sheets. The ROMs are never in the repository.
- An update is a visible change: check what changed, including credits and licence, and never overwrite silently. It must not change a Pokémon's identity or a saved Pokémon.
- Nothing is downloaded while the app runs. All art and sound works offline.
- Pictures are lossless. Sound is OGG, mono where that suits it.
- Bundle only what the app uses. Source sheets and rips stay out of the app. No copies per module.
- Load only what the current and next screen need, with bounded caches. Never decode a whole library.

## As built

Checked in the code at 0.525.0, not on a phone.

**Pokémon art**

- PMD sprites cover 983 of 1,025 species and 115 other forms. 13 of the 42 uncovered species show Black/White animated sheets; the others show the still from PokeAPI.
- Actions: idle, sleep, eat, hop, walk in eight directions, hurt, turn, wake, pose and deep breath. Eat, wake, pose and deep breath exist for about a fifth of forms. Most actions without art play the hop instead.
- Portraits have up to fourteen faces: Normal, Happy, Joyous, Inspired, Determined, Surprised, Sad, Angry, Worried, Teary-Eyed, Pain, Sigh, Dizzy, Stunned. A missing face uses the shared near-face map, then the strip's first face. A form with no portrait shows its sprite.
- 293 forms without a real shiny in SpriteCollab have one recoloured from the real regular and shiny stills of the same form. No pixel is drawn, and a real shiny replaces it on the next fetch. If neither exists, the normal colours show.
- A cosmetic variant (an Unown letter, a Vivillon pattern) is a still. Variants without art show the species' sprite.
- Black/White sheets are fitted to the box, PMD sheets to a shared scale, so the two look different in size and style side by side.

**Mystery Dungeon art outside WORLD and the launcher**

- Page backgrounds the player picks in Settings: dungeons, Friend Areas and Explorers of Sky places.
- The sleeping Zz and the buddy's reaction marks.

**Sound**

- A **Sound** switch mutes everything. Two sliders, **Sound effects** and **Pokémon cries**, 0 to 100, and a **Town calls** switch for the Pokémon on Home. No ambience or music channel.
- Clips are levelled as they play: a louder clip is turned down towards the rest (`tools/sprites/measure_loudness.py` makes the table), and the files are never changed.
- Silent in a call, on silent or vibrate, and in Do Not Disturb, in the app, on Home and in widgets.
- Android only; the desktop build is silent. At most two cries at once and three short effects, and the same effect does not repeat within 120 ms. A cry and an effect do not cut each other off. A missing file is silent.
- The app does not request audio focus.
- Cries are per species; regional forms and Megas use the base cry. Pitch and speed vary slightly per Pokémon and with its mood.
- Town Pokémon call out quietly every 30 to 90 seconds, but not while the phone is hushed, the screen is off, other audio is playing, Town calls is off or cries are at 0.
- The Mystery Dungeon clips rendered from the ROMs are approximate and have not been listened to. `assets/sfx/provenance.tsv` says where each clip comes from. Clips chosen by length and pitch were all turned down by ear, so a new sound is offered to the owner as three clips the games play at a like moment.

**What sounds when**

The owner picked these by ear on 28 December 2026, from two or three clips for each moment.

| Moment | Sound | Game |
|---|---|---|
| A goal or savings target is reached | A win at the slots, in place of the item sound | Emerald |
| A meal, weight or dose is logged | An item is used | Emerald |
| Something is bought or sold, a bill is paid | The Poké Mart | Emerald |
| Ripe berries are picked | Picking Berries | Emerald |
| An Egg shakes, a shiny appears | The game's own for each | Emerald |
| A region opens | A Gym's barrier opens | Emerald |
| A Pokémon faints in a battle | A Pokémon faints | Emerald |
| A Pokémon grows a level | A level grown | Red Rescue Team |
| A Pokémon is caught | A Pokémon joins the team | Red Rescue Team |
| An evolution is done | An evolution in a dungeon | Red Rescue Team |
| A normal, strong or weak hit: Guild Expedition, Ace Tournament, Stadium League, Battle Maison duel | The game's own for each | Red Rescue Team |
| A battle is won | A dungeon is cleared | Red Rescue Team |
| A battle or an expedition is lost | A dungeon run fails | Red Rescue Team |
| Treasure on an expedition | An item is picked up | Red Rescue Team |
| A job is done or a run is won | A job pays its reward | Red Rescue Team |
| An exploring team comes back | The Pelipper Post's news | Red Rescue Team |
| Finished research is collected | An important item is received | Red Rescue Team |
| Rescue Base's next stage, on its Battle page | The stairs up | Red Rescue Team |

- A battle turn makes one sound, for its biggest news: the end, then a faint, then the hit. On an expedition each hit is heard as it lands, and the news of the turn after it.
- Hits and Rescue Base's stages play at 60%, so they stay under the results. A stage is heard at most once in 3 seconds.
- Silent on purpose: typing, editing, undo and delete, moving between pages, Rescue Base's constant hits, and anything that happens while the app is closed.

**Credits and checks**

- A Pokédex entry names its sprite and portrait artists. **Credits** in Settings lists the sources.
- Tests check that every sound has a file, PMD sheets, portraits and head points match their tables, named item icons and story backgrounds exist, and the launcher's floor, trap and emote art is whole.

## Decided, not built

| Item | Backlog |
|---|---|
| The rest of the asset list (`assets-manifest.tsv`): frame and crop data, how each file was made, its fallback and review status. Known rights for the last 33 files: 12 status icons, 11 battle backdrops, 10 app icon files | REP-015 |
| The rest of its checks: coverage by form (exact, fallback, missing) and app size by family. A missing optional animation warns; a missing required asset or unknown rights in a release fails the build | REP-015 |
| Audio focus, lower-priority sounds giving way, and separate controls for ambience and music if they are added | REP-260 |

## Ideas

- Should the 13 Black/White species be scaled to match their PMD neighbours? More open questions of this kind: `docs/ASSETS/OPEN_ITEMS.md`.
- Check the weather's timing against the game.
- The PokeAPI stills are Black/White style only up to species 649. Newer species without a Mystery Dungeon sprite are to use Showdown's pixel sprites, after a check of quality, licence and credits (REP-174).
- Pokémon Ranger sprites as a second fallback, if a source with clear credit and rights is found. This would bend the rule that the fallback is Generation 5 style.
- A viewer in the Pokédex to step through a Pokémon's faces and animations.
- A new feature could bend the per-area limits or add a sound channel. The licence terms come from the sources, so an idea cannot bend them.
