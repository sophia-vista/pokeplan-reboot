# GEAR: practical tools

## Purpose

GEAR is PokéLife's set of phone tools: calculators, converters, clocks, picture and video tools, sensors and a camera. Each tool should stand up to a good free app that does the same job, open fast, and be honest about its limits.

GEAR is not a life module. It has no trainer rank, no party and no records of a person's life. It never replaces PLAN, MINT, HEAL, BASE, LINK or CARE.

## Rules

### The tools

"None" under permission means the phone asks for nothing. Every tool works offline unless its row says otherwise.

| Tool | What it does | Permission | Limits that must hold |
|---|---|---|---|
| **Calculator** | Editable sums with brackets and percent, scientific keys, memory, optional history | None | Steps are not rounded silently. Degrees or radians is always visible. Errors are explained |
| **Everyday sums** | Tip and split, percent, sale and tax, loan, savings, trip cost | None | Results are estimates, never quotes. Rates and assumptions stay beside the result. MINT owns real money |
| **Currency** | A board of up to 12 currencies; typing in any row changes the rest. A section works out what a purchase really costs with fees | None. Network only to fetch rates | See "Currency" below |
| **Units** | Converts 16 kinds of measure, with search and starred pairs | None | Bits and bytes, and decimal and binary sizes, are kept apart. No volume to weight without a named ingredient and its density |
| **Image converter** | Up to 20 pictures to PNG, JPEG or WebP, with quality and a smaller size | None (system picker) | Longest side at most 4096 px. Never enlarges. Location and camera details are always left out. Size and any flattening are shown before saving |
| **GIF maker** | 2 to 60 pictures, or a 1 to 10 second video clip (at most 120 frames), to a looping GIF | None (system picker) | Says GIF has only 256 colours. Over the size cap it offers a smaller width. The preview starts paused under Reduce motion |
| **Video and audio** | Converts, trims, shrinks, turns, mutes or changes the speed of a file; takes the sound out; makes a GIF | None (system picker) | See "Video and audio" below |
| **Photo details** | Shows what a photo says about itself; removes its location or all details; corrects date, description, camera and orientation | None (system picker) | HEIC is read only. The saved copy is read back to say what is left |
| **Locket photo dater** (temporary) | Copies the owner's Locket photos with the date and time they were taken | Accessibility service for Locket only, and photo access | See "Locket" below |
| **PDF to text** | Takes the words out of a typed PDF, to search, copy, save as a text file or send to Notes | None (system picker) | A scanned page has no text, and the page says so. At most 30 MB and 500 pages. A PDF with a password is refused. The file is not kept |
| **Alarm** | Up to 20 alarms, each with a time, days, name, sound and the Pokémon that wakes you | Notifications, and alarms over the lock screen | See "Clock" below |
| **Timer** | Up to 8 named timers, 1 second to 99 hours, that ring with the app closed | Notifications | Says so when the phone cannot promise an exact ring. The shared reminders engine delivers the ring |
| **Stopwatch** | Laps, fastest and slowest, copy the laps | None | Time must survive the app closing |
| **World clock** | Time and date in chosen places, a time converted, date sums | None | Daylight saving comes from the phone's time zone data |
| **Flashlight** | Torch, SOS signal, and a screen light in white, warm, red or amber | None | SOS warns about flashing, stops after 5 minutes, and is off under Reduce motion. Screen brightness is not the phone's own brightness. No brightness control where the torch has none |
| **Picker** | Picks from a list with weights and "skip last"; its second chip tosses a coin and rolls dice (up to 20 dice of 2 to 1000 sides) | None | For fun and choices, not a secure or certified random source |
| **Compass** | Rose and heading | None | Magnetic north. Never shows an invented heading. True north only with location and a real correction |
| **Level** | Bubble, forward and sideways tilt, "call this flat" | None | Approximate: depends on the phone's sensor and how it lies |
| **Waypoints** | Saves the current place with its accuracy; distance and direction back; copies a map link | Location, when a place is captured | One fix on request. No tracking, route history or geofence |
| **Sound meter** | Estimated loudness (lowest, average, highest), bars and pitch, with an offset | Microphone, on start | An estimate from a phone microphone, **not a certified meter**. An offset does not make it one. No sound is stored or sent |
| **QR codes** | Makes a code from text or a link; scans a code or barcode | None for making. Scanning uses Google's own scanner screen | A scan is shown and warned about, never opened, joined or run |
| **Network check** | Connection type, metered or not, and how quickly the internet answers | None. Network when tapped | A reply time, **not a speed test**. A VPN, captive portal or firewall can change it. Nothing runs in the background |
| **Composition camera** | Takes photos with composition guides over the view | Camera, when opened. Coarse location only if **Add location** is on | See "Composition camera" below |

### Rules for every tool

1. **It works without Pokémon.** No helper, reward or game state changes a result, a permission or what is available.
2. **Common action first.** Extra options sit behind a tap. Titles, values and units stay readable, and dialogue boxes never replace keypads, boards or readings.
3. **Honest numbers.** Show the unit, source, age and precision where they change the meaning. An estimate is called an estimate.
4. **Ask at the moment of use.** A permission is asked when the tool needs it, in one plain sentence, and never in a loop. If it is refused, or the phone lacks the part, the tool says so and offers what still works.
5. **Stop on leaving.** Sensors, microphone, camera, torch and conversions stop when the tool or app is left. A running timer or stopwatch keeps counting. The Locket copy is the only other exception.
6. **On the phone only.** No account, telemetry or upload. Lists, places, codes, labels, readings and pictures leave the phone only when the player exports or shares them.
7. **Originals are never changed.** Picture and media tools save a new file to the gallery. Temporary files are deleted on finish, cancel or error. File names are not remembered.
8. **Long work** shows progress and **Cancel**, runs off the main thread, and refuses with a plain reason when something is too big.
9. **No duplicate records.** GEAR works things out; the module that owns a record keeps it. A GEAR timer is not a focus session or a workout.
10. **No pressure.** No streaks, expiry or attendance.
11. **Accessible.** Every gesture has a visible alternative, results are read aloud by TalkBack, and Reduce motion is respected.
12. **No filler.** A tool is added only for a real use. GEAR gets no weather, habit, health, expense or task tool, and no background tracking.

### How the pages look

- The first page shows every tool at once: search, favourites, then groups, each tool with the portrait of a Pokémon that suits it (Porygon for the calculator, Meowth for currency) and its name. It replaces the seven shelves.
- A tool fills the screen without a box around it. Its keys are large, and a row has one main key.
- **Calculator:** the sum and its answer above keys that fill the width. History is a key in the header, and scientific keys are behind **More functions**.
- **Timer:** each timer is a line with its time and one key. A tap on a length starts a new timer at once.
- **Clock** is one page with four tabs: Alarm, Timer, Stopwatch and World. Each keeps its own place in the list and opens the page on its tab.
- All tools stay. The player may remove any of them from the list and add it back: **Remove from Gear** is in the tool's Menu, and **Removed tools** at the foot of the list has **Add**. A removed tool leaves the list, search, favourites and recents. Nothing of it is deleted.
- Removing Locket also turns its accessibility service off. Adding it back means allowing it again in Android settings.

### Finding a tool

- Search works offline, forgives a small typo, and finds every tool by name, shelf or everyday word. A visible **Search tools** key opens it.
- Favourites and recent tools are separate. Favourites stay until changed; recents can be cleared.
- **Units** and **Currency** are always the top two keys.
- The whole list is always one clear step away.

### Clock

- **Own app icon:** PokéLife Clock opens the Alarm tab.
- **The list** shows each alarm's time, name, days and Pokémon, with a switch, and how long until the next one rings. An alarm without days rings once, then turns itself off.
- **Skip next** leaves out one time only. The row says which day it skips.
- **The Pokémon** is the buddy, or one the player owns. Choosing it moves it nowhere. If it is let go, the buddy takes over.
- **Sound:** its cry, one of four Mystery Dungeon tunes, or the phone's own alarm sound, at alarm volume, also when the phone is silent. It gets louder at once, or over 15, 30 or 60 seconds.
- **Snooze** is off, or 5 to 20 minutes, up to 5 times. A notification says until when, with **Stop**.
- **Ringing** fills the screen, also when the phone is locked, with only Stop and Snooze. Nothing private shows. After 10 minutes it stops and a notification says so.
- A restart, an update or a new time zone keeps every alarm at its time on the clock. It rings before the first unlock after a restart too.
- While an alarm is on, the page says when the phone may ring late, blocks notifications or the locked screen, or has its alarm volume off, with the setting to open.
- No reward, no streak and no puzzle to stop it.

### Currency

- All rows are equal and editable. The top row is the home currency (PHP at first). Choosing a currency already on the board swaps the two rows. No drawn flags. No crypto, metals or points.
- Rates are daily reference rates. They are never called live, and the app never claims to know what a bank will charge.
- Show the source, date and age of rates. The last good rates stay for offline use; a failed refresh never erases or invents one.
- A rate the player types is marked as theirs.
- Each row is worked out from the typed amount, unrounded, so rounding does not build up.
- No bank details, codes or passwords are ever asked for. No constant polling.

### Video and audio

- Writes MP4, MKV, MOV, AVI, GIF, M4A, WAV and FLAC, and reads almost any common file. It has no MP3, Opus, Vorbis, VP9 or WebM encoder, and the screen says so.
- "Copy, don't re-encode" is fast and lossless. If the file does not fit the new container, it offers to convert.
- Never enlarges. Shows the source's details and an estimated size first. A failure gives the reason and a message that can be copied.
- Runs only while the screen is open.
- Commands are built from fixed options, never from typed text or a file name.
- FFmpeg is LGPL-3.0: About credits it with licence and source, and its libraries stay separate, replaceable files. A phone the build does not cover is told the tool is unavailable.

### Locket

- Reads and taps only in Locket, and only after the player starts it. It taps only share, Download and Cancel, and swipes only across the photo.
- Never reads password fields. What it reads stays in memory and goes to no log, save or backup.
- Copies go to `Pictures/Locket-dated`, named by date and time. The same photo is not copied twice. A photo it cannot copy is skipped and listed with the reason.
- **Stop** is always there. It stops itself after 3 failures in a row, when Locket is not on screen, when a swipe moves nothing, or after 3 hours.

### Composition camera

This is meant to be the owner's main photo app.

**How it looks**

- Flash, shape, level and settings in one row above the view. Below it a strip of guides, then the last photo, the shutter and the camera switch. The shutter and the guides are always in reach.
- **All guides** are pulled up from the foot: scenes in one row, guides in a grid, the chosen one's tip and its heart. The shutter stays.
- **Camera settings** are one line each with a switch, below a smaller view. All of today's settings stay.

**Taking the photo**

- What is seen is what is saved: the view is cropped to the chosen shape (4:3, 16:9 or 1:1). The guide is never drawn into the photo.
- A photo is saved upright for how the phone is held. The guide, labels and level line turn with it.
- Zoom, flash, exposure and **Enhance** (HDR, Night) offer only what the phone reports. Quality comes before speed.
- Tap to focus, with a sun slider for brightness. The level line shows level within 1 degree, and not by colour alone.
- **Feedback** gives haptics and a short blink (no blink under Reduce motion). **Shutter sound** follows silent mode, except where the phone says the sound must play; there is no "always off".
- Photos go to `Pictures/PokéLife`. The last one shows beside the shutter and opens in the gallery.
- **Add location** is off by default. It uses the phone's last known place and never asks for a new fix.

**Guides**

- 28 guides in three groups: Grids, Points, and Lines and space. Seven scenes (Food, Portrait, Street, Landscape, Architecture, Pets, Selfie) each show a short set.
- Guides are drawn in code. The picture is never analysed: no face or subject detection, scoring, filters or beauty effects.
- A guide may suggest a zoom, with a switch to turn that off. A zoom the player sets afterwards is left alone.

**Opening it**

- It has its own icon, a quick tile, a **Selfie** shortcut, and it can be chosen as a camera by the phone. It shows the view before the save has opened.
- **Over the lock screen** it opens no save, calendar, sealed data or gallery. It shows only photos from that session, cannot open them or any other part of the app, and ignores the location switch.
- It is not a gallery or an editor.

### Pokémon in GEAR

- A **helper** is decoration. A Pokémon helps one tool and is then in no other place; choosing it moves it from where it was. Nothing picks a helper for the player.
- A tool with no helper shows its normal icon, never an empty space. The sprite never covers a name, a control or a result, and reacts only to a real action.
- **Opening a tool pays the small "record kept" reward once per tool per day.** No reading, figure or result is ever part of a reward. GEAR gives nothing else: no Pokémon, eggs, items or rank of its own.
- What holds in every module: `../FEATURES/POKEMON_ECOSYSTEM.md`, "What every module promises".

### What is stored

GEAR keeps only its own settings, lists, histories, timers and saved places, in the player's save on the phone. Calculator, Picker and dice history are off until switched on. Photos are ordinary gallery files and are in no backup.

## As built

Checked line by line at 0.389.0, and corrected where the code had moved on at 0.525.0.

- **Timer:** 1 minute more, also on the notification beside Stop. **Units:** number of decimals. **Picker:** shuffle an order, keep the last picks and rolls.
- **Currency:** a rate someone offers can be typed in to compare.
- **GIF maker:** play forward then back, smoother colours. **Locket:** show and fix the dates of copies already saved.

Nothing here is a claim about how a tool behaves on a real phone.

- 22 tools. **Gear** is a key in the Modules header.
- The first page shows search, favourites (Units and Currency first), then Time and sums, Pictures and sound, and Around you, each tool with a portrait. Recent tools are under Menu and cannot be cleared yet; a favourite's order is the order it was starred. The camera fills the screen with no header.
- A helper can only be one of the few species that suit the tool. Its portrait shows inside the tool.
- **Everyday sums** has six sums. Date sums live in World clock.
- **Timer** and **Stopwatch** use the phone's clock on purpose, so changing the phone's time changes them.
- **World clock** has 28 fixed places.
- **Compass** is magnetic only and shows no accuracy or calibration advice.
- **QR codes** cannot scan from a saved picture or save the code as an image.
- **Network check** makes 3 requests to a Cloudflare page. Rates come from `api.frankfurter.dev`.
- Saving pictures and media needs Android 10 or newer. Older phones are told so.
- "Export my data" includes GEAR's data, but not the fetched rates.

## Decided, not built

| What | Backlog |
|---|---|
| GEAR opens from a row at the top of the Modules list, set apart from the life modules | REP-163 |
| Unit price, ratio, recipe scaling, tax-inclusive prices and custom shares in Everyday sums; saved timer presets; World clock search; quick tiles for flashlight and timer | REP-042 |
| QR codes for Wi-Fi and contacts; true north and calibration for Compass; torque and density units; a helper's sprite as the tool's menu icon; notes and typed coordinates for Waypoints; clearing recents and ordering favourites; currency rate history and `pokelife://gear/<tool>` links | REP-274 |
| **Gallery:** the phone's photos and videos, with its own app icon, good enough to replace the phone's gallery (owner, 25 December 2026) | REP-310 |
| **Document scanner:** paper to PDF and text, into MINT receipts and HEAL records (owner, 25 December 2026) | REP-312 |
| A fuller video engine, installed only when needed and removable (owner, 24 December 2026) | REP-111 |

## Ideas

- **More tools:** ruler, magnifier, tally counter, colour picker, metronome, password generator, pictures to PDF and back.
- **Follow-ons:** interval rounds in Timer, rate alerts, sharing from the converters, a delay per GIF frame, a sound spectrum.
- **Camera:** video, self-timer, burst, RAW, a strip of last photos, checking a gallery photo against a guide, guides the player makes.
- **Capture minigame:** Ranger-style loops drawn round moving Pokémon, for fun only, with no reward and nothing locked behind it.
- **Open question:** are the shelf chips still needed, with search, favourites and recents in place?
- An extension most often bends "no filler", "stop on leaving" or "the picture is never analysed". Say which.
