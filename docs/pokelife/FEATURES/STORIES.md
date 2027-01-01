# WORLD's stories

## Purpose

How WORLD's stories read, how a scene is written, and what is still to be told. When a chapter opens, who the player is and what stories may never do are in `../MODULES/WORLD.md`, "Story". The scripts themselves are code: `world-core/.../story/*Chapters.kt`. `./gradlew :world-core:storyScript` writes a readable copy of all of them to `docs/world-story-script.md`, which Git ignores.

## Rules

### The premise

**A handful of mischievous Mythical Pokémon take an interest in the player and the buddy.** They pull the pair into odd adventures, tests and detours. When one is satisfied with how the pair handled its adventure, it chooses to join.

- No prophecy, no chosen one, no universal catastrophe and no master plan. The pair is interesting because of how it reacts.
- The Mythical Pokémon are independent tricksters, each with its own motive. They may compete or cooperate. They are not a council, quest-givers or guardians of a mystery.
- Their tricks make situations to play, not only scenes to watch: a fake rescue that turns real, a rearranged dungeon, a race, a portal, a dream, a small problem one of them caused.
- WORLD's home is the Frontier: a settlement with residents, shops, other teams and wilderness. Introduce its places and Pokémon through jobs and adventures, never through a history lesson.
- Memory echoes, dreams, portals and strange places are premises for single episodes. Each episode works on its own and need not reveal a larger secret.

### Optional, always

- Ordinary exploration never waits for a story. Stories teach the systems that exist and never add a second version of one.
- No arc requires another, and none may assume another was finished. There is no shared timeline.
- Watching a scene again never pays twice.

### The opening teaches

Mew's trick starts the first adventure. Teach one or two things at the moment they are useful, never everything at once. Keep it short: after the first Mythical joins, the player has the normal WORLD.

### How lines should sound

Agreed on the opening, "A New Explorer", which is the model for the rest.

- Text boxes are short, mostly 4 to 15 words. One thought to a box.
- Simple sentences. Characters say what they feel.
- Each line answers the one before. Most lines are reactions, not jokes.
- Interjections and stutters are welcome: "Huh?", "Wh-what?!", "Um...".
- Gags come from repetition and a character's habit, not from a clever sentence in every box.
- Narration is rare: one short line for an action.
- An emotional turn gets plainer words and a pause.
- Not every line explains the plot. Characters also talk about food, work, weather or nothing much, and each has habits, pride, fears and blind spots.
- Portraits change only when the feeling does. Sprites carry the comedy: looking away, backing up, peeking round a corner.
- A choice shows temperament, compassion, curiosity, humour or trust. Never two wordings of the same answer.
- A legendary is not friendly by itself. How it answers follows its character and what happened.

### Who is in it

- **No humans in stories** and no human-run organisations. A human role in a story becomes a believable Pokémon one: Team Plasma is a band of Purrloin and Liepard. The separate exceptions for silent humans in region games are in `../MODULES/REGION_GAMES.md`.
- **The player** is the Witness, called by their own name (`{player}`). Do not give them long lines or a fixed personality.
- **The buddy** (`{buddy}`) is always a Pokémon, with no human past. It has opinions, humour, fears and reactions. It is never only a way to deliver lines.
- **Known stories keep their plots.** The original heroes keep what they achieved. The pair may watch, go along or do something beside them. Legendary and Mythical Pokémon keep their character.

### A Mythical joins

- Each has its own introduction and its own reason to join. The adventure tests something that suits it: curiosity, teamwork, cleverness, compassion, patience or trust.
- That it is satisfied shows in what it does and says, never in a hidden score.
- Joining is said plainly and shows in the collection at once. It keeps its quirks.
- Nobody needs to recruit them all to go on.

| Mythical | Character |
|---|---|
| Mew | Playful, curious, a master of disguise |
| Hoopa | Boastful; opens rings to places it insists are nearby |
| Celebi | Curious and kind; repeats a moment in time |
| Jirachi | Sleepy and sincere; asks what someone really wants |
| Victini | Energetic and competitive; loves a race |
| Marshadow | Quiet; hides in plain sight |
| Shaymin | Gentle and adventurous; restores and escorts |
| Darkrai | Unsettling and misunderstood; the threat has a personal cause |

### A region's story

Every region keeps its game's places, myths, characters and conflict, with real landmarks. Its box legendary is felt from the start, not only at the end: signs, then myth, then escalation, then the meeting. Finishing a story never needs a full Pokédex or every side activity.

Five parts, as a frame and not a fixed number of chapters:

1. **Arrival:** the region, its first settlement, its Pokémon and the question.
2. **Investigation:** nearby places, allies, clues, the threat.
3. **Awakening:** the legendary's influence shows, and landmarks open.
4. **Confrontation:** the great expedition and the meeting.
5. **Resolution:** balance returns and the legendary recognises the pair.

### Scene ids

- Never reuse an id that a save may hold as done for a different scene. Existing ids keep their prefix.
- A new Mythical episode uses `intro-<name>-*`.
- Never give a reward or a Mythical a second time.

## As built

- **The model** (`app.pokeplan.world.story`): `StoryEpisode` holds a chapter's `StoryScene`s. A scene is DIALOGUE, STAGE, DUNGEON or CINEMATIC, with a background or a dungeon whose own tiles it uses, a cast and a script of events.
- **`SceneState`** says what each event leaves behind. `finalOf` applies them all at once, which is where Skip lands, so a skipped scene is never half done.
- **The player** (`ui/world/StoryPlayer.kt`) shows a dialogue view, or a stage of ten by six cells that follows the speaker on a ground map.
- **Backgrounds** are scene pictures, a dungeon's own tiles, or a ground map as `map:<name>` from `StoryPlaces`. A character whose id starts with `big_` is drawn large in a cinematic scene. A face with no portrait falls back to the normal one.
- **What a script can do:**

| Part | Events |
|---|---|
| People | show, hide, face, express, walk a path of cells, hop, spin, pose, breathe, nod, shake the head, sleep, wake |
| Words | `say`, `think`, `shout`, `whisper`, narration without a speaker; `{pause}` holds the typing for a beat |
| Place | background, items on the floor, camera to a cell or back to following, tints (dawn, dusk, night, dread, storm, dream) |
| Effects | shake, flash, letterbox, fade, emotes, a Pokémon's cry, any sound of the app |
| Choices | `Choice` with two or three answers sets a flag, `Branch` reads it. Flags are for later lines only |
| Together | Several of these at once. A character gets one job in each group |

- **Kept in the save:** `scenesDone`, `episodesDone`, `storyFlags` and `storyResume` (the next scene of each episode).
- **Log, Auto and people you have met** are in the player and the Journal.
- **Written:** the opening (`IntroMewChapter`), the seven Mythical invitations (`MythicalChapters`), Rescue Team (6 chapters and 5 episodes after them), Explorers (8 and 6), and five chapters each for Kanto, Johto, Hoenn, Sinnoh, Unova, Kalos, Alola, Galar, Paldea and Hisui.

### Writing a chapter

1. Add a function to the layer's chapters object that returns a `StoryEpisode`, with the blocks of `ScriptDsl.kt` (`dialogue`, `stage`, `dungeon`, `cinematic`).
2. List it in `StoryCatalog`.
3. A line is at most 160 characters. Walks use cells: on a dungeon floor the row is about 2.6 to 3.4.
4. `StoryEngineTest` fails on an unsound script (a speaker not in the cast, someone used before being shown, no end) and on a chapter without an episode.

## Decided, not built

- More Mythical episodes, notices for story moments, and the regions below: REP-037.

## Ideas

- Music and ambience, once there is a licensed source. Weather particles and camera zoom. Recruiting inside a scene. Hints that point at the real screens.
- **Regions with no story yet.** These are adaptations for PokéLife, not claims about the games.

| Region | Story | Central Pokémon |
|---|---|---|
| Orre | **The Shadow Pokémon Crisis:** free corrupted Pokémon and find where the shadows began | Shadow Lugia, with the legendary birds |
| Fiore | **The Guardian's Calling:** protect the habitats and learn the old bond with the Rangers | The legendary beasts |
| Almia | **Shadows Over Almia:** someone controls Pokémon with machines and darkness | Darkrai |
| Oblivia | **The Sky Guardians:** gather the old symbols across the islands and stop the Pinchers | The legendary birds |
| Ransei | **The Legend of Ransei:** make allies in 17 kingdoms | Arceus |
| Ferrum | **The Synergy Awakening:** where the Synergy Stones come from | Mewtwo |
| Lental | **The Illumina Mystery:** bring a lost light back to the islands | Xerneas |
| Pasio | **The Masters Festival:** the strange energy of the Sync Stones | Several legendaries |
| Aeos Island | **The Aeos Energy Mystery:** what the energy is and does | Zacian and others |
