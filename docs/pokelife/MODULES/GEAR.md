# GEAR — Practical Utilities and Device Tools

**Version:** 1.0  
**Status:** Specified / approved  
**Product owner:** PokéLife  
**Canonical scope:** GEAR tool catalog, tool behavior, local state, device capability use

> This document defines the approved GEAR product requirements. It does not claim that the existing implementation already meets them. The Product Bible defines product-wide principles; the Implementation Guide tracks implementation status and delivery order; the shared design system and reminder feature own cross-module behavior.

## 1. Purpose and product boundaries

GEAR is PokéLife's practical utility suite: a fast, dependable collection of calculators, converters, time tools, device utilities, sensors and lightweight randomizers. Its standard is not simply to contain many tools. Each shipped tool should be credible for its intended job, easy to reach, accurate about its limitations and useful without Pokémon systems.

**Primary outcomes**
- Complete common utility tasks quickly, without opening several unrelated apps.
- Offer specialist depth when it materially improves the task, while keeping the default interface compact.
- Work offline wherever the function permits; clearly identify network-derived or stale information.
- Use Android hardware only when needed, with contextual permissions and graceful fallbacks.
- Provide consistent search, favorites, recents, input behavior, copy/share and lifecycle handling.

**Non-goals**
- GEAR is not a life-management module, financial ledger, health tracker, task manager, general note system or replacement for PLAN, MINT, HEAL, BASE or LINK.
- It does not own Pokémon acquisition, collection, friendship, leveling, rewards, items, currency or module progression.
- It does not require an account, cloud service, subscription, advertising, telemetry or network access for local tools.
- It must not inflate the catalog with redundant or low-value features merely to increase tool count.
- It must not imply professional accuracy for phone sensors or replace dedicated calibrated instruments.

## 2. Core principles

1. **Utility first.** A tool must remain fully usable when the helper sprite is hidden and when the user ignores every game system.
2. **Dedicated-app quality.** Each tool must be evaluated against a strong dedicated free app for the same task. Implement useful depth, not a superficial imitation.
3. **Fast by default, deep on demand.** Put the most common action first. Reveal advanced options through tabs, secondary screens, contextual menus or progressive disclosure.
4. **One source of truth.** Each tool owns only the records and settings necessary for its function. Shared services own global navigation, permissions, reminder delivery, backup and design primitives.
5. **Honest data.** Display units, assumptions, source, timestamp, freshness, precision and limitations where they affect interpretation.
6. **Offline-first.** Calculations, local lists, timers, saved preferences and cached data continue to work offline where technically possible.
7. **No punishment.** No streaks, expiry, attendance requirements, missed-day penalties or pressure to use a tool.
8. **Inspect before replacing.** Preserve proven behavior and data formats where they meet requirements. Refactor gaps; do not rewrite an existing tool without tracing UI, state, persistence, platform adapters, lifecycle and tests.

## 3. Information architecture

GEAR retains five broad catalog groups while allowing search and favorites to be the fastest entry points:

| Group | Tools |
|---|---|
| Calculate | Calculator; Everyday Calculators |
| Convert | Currency Converter; Unit Converter; Image Converter; GIF Maker; Media Converter; Photo EXIF Editor; Locket Photo Dater (temporary) |
| Time | Timer; Stopwatch; World Clock |
| Light | Flashlight / Screen Light |
| Choose & Measure | Picker (with Coin & Dice); Compass; Level; Waypoints; Sound Meter; QR; Network Check; Composition Camera |

The current baseline contains 20 tools: 15 after Barometer and Device check were removed and Coin and dice merged into Picker on 29 November 2026, plus the Image Converter, GIF Maker, Media Converter and Photo EXIF Editor added on 30 November 2026 and the temporary Locket Photo Dater added on 1 December 2026. The Composition Camera (5.24) added on 10 December 2026 makes 21. This specification preserves that coherent core and upgrades the tools before considering additions. Catalog taxonomy may be simplified in the UI, but search must find every tool regardless of group.

**As built:** the five spec groups are presented in the menu as seven one-word shelves (`ToolCategory` in `ToolCatalog.kt`): Everyday (everyday calculators), Numbers (calculator), Convert (unit converter, image converter, GIF maker, video and audio converter, photo details, Locket photo dater), Money (currency), Time (timer, stopwatch, world clock), Sensors (compass, level, sound meter) and Utilities (flashlight, picker with coin and dice, waypoints, QR, network). The shelf is only a reading order and a filter: every tool is still on exactly one shelf and search matches every tool by name, category name or keyword. The unit converter and the currency converter are pinned as a top row of two buttons, always shown while the search field is empty (no stored state). Favourites and recent tools have their own strips below it.

### 3.1 GEAR home

The landing screen prioritizes:
1. Search across tool names, aliases and relevant task terms.
2. Favorites, with user-controlled ordering.
3. Recently used tools.
4. A compact set of useful quick tools, informed by actual use rather than game rewards.
5. Categories and the complete searchable catalog.

Requirements:
- Search is local, fast, typo-tolerant where practical and available offline. A visible **Search tools** key opens it (the pull-down stays), with an example in the field (17 December 2026).
- Favorites and recents are distinct. Recents are chronological and can be cleared; favorites persist until changed.
- The complete catalog remains one clear action away.
- Avoid large promotional cards, redundant descriptions and a permanent helper carousel.
- Support compact grid and list presentation if both can be maintained without duplicated navigation state.
- Empty favorites, no search results and first-use states provide a concise next action.

## 4. Shared tool interaction contract

Every tool page follows the same interaction expectations:
- Clear title and primary task area; one obvious primary action.
- Inputs support keyboard, paste, selection, editing and locale-appropriate formatting.
- Results can be copied; share/export is available when it adds value.
- Back navigation preserves in-progress state when safe and expected.
- Destructive actions (clear history, delete saved lists, remove a configured item) are deliberate and recoverable where practical.
- Loading, empty, offline, stale, error, unavailable hardware, denied permission and interrupted states are explicit where applicable.
- Long-running work and sensor subscriptions stop when the tool is no longer active unless a documented user-started background behavior requires otherwise.
- Tool preferences and histories are local-only. They are included in user-controlled local backup/export according to the data policy, but never silently uploaded or synchronized.
- No utility action emits a Pokémon progression or reward event. **Changed 12 December 2026 (owner, review question 4A):** a tool used pays the flat record-kept reward once per tool per day (`FEATURES/POKEMON_ECOSYSTEM.md` 13.2A); no reading, figure or result is a reward input.

### 4.1 Shared platform behavior

- Request camera, microphone, location and other permissions only at the point of use. Explain the immediate purpose and provide a no-permission fallback when one exists.
- Keep Android APIs in platform-specific adapters. Common domain logic must not depend on Android classes.
- Handle app backgrounding, rotation, multi-window where applicable, process death, reboot and OS notification restrictions explicitly.
- Use monotonic time for elapsed-time measurement; wall-clock changes must not corrupt timer or stopwatch duration.
- Respect locale, time zone, 12/24-hour preference, currency minor units, decimal separators and digit grouping.
- Support TalkBack, visible focus, dynamic text scaling, reduced motion and minimum touch targets. Do not make gestures the only way to perform an action.
- Do not keep sensors, microphone, camera, torch or high-frequency location sampling active after the user leaves the relevant function.

## 5. Tool specifications

### 5.1 Calculator

**Purpose:** reliable expression calculator with a simple default surface and optional scientific depth.

**Core behavior**
- Parse editable mathematical expressions with precedence, parentheses, unary operators, percent semantics that are documented, constants and clear syntax errors.
- Support standard arithmetic, powers, roots, fractions, reciprocal, absolute value and sign operations.
- Scientific mode provides trigonometric and inverse-trigonometric functions, logarithms, exponentials and common constants. Degree/radian mode is visible and persistent.
- Support memory controls (MC, MR, M+, M−), expression/result history, copy result and reuse/edit previous expressions.
- Editing supports cursor placement, selection and correction without forcing the user to clear and re-enter the whole expression.
- Display precision consistently; avoid silently rounding intermediate calculations in ways that change the result.
- Provide understandable errors for division by zero, invalid domains, malformed expressions and overflow.

**Presentation:** simple keypad and expression/result view by default. Scientific controls and history are secondary, not a dense permanent scientific keyboard.

### 5.2 Everyday Calculators

A compact collection of task-oriented calculators with explicit assumptions and editable inputs:
- Percentage, percent change, reverse percentage and percentage-point difference.
- Discount, tax/VAT inclusive and exclusive, tip and bill split with custom shares.
- Unit price and package comparison with normalized units.
- Date difference, date arithmetic and time arithmetic.
- Ratio, proportion and recipe scaling.
- Fuel/trip cost and consumption estimates.
- Loan/installment and compound-savings estimates, with rate, period, compounding and fee assumptions visible.

Rules:
- Each calculator has a short, task-specific input flow and immediate result.
- Keep units and assumptions beside the result; do not present estimates as guaranteed quotes.
- Formula breakdown is optional and secondary.
- Inputs are editable after calculation; reset affects only the active calculator.
- Avoid duplicating MINT budgeting, transaction or bill-record ownership. GEAR calculates estimates; MINT owns actual finances.

### 5.3 Currency Converter — Currency Converter Pro direction

**Purpose:** a multi-currency workspace for quick conversion, travel comparison and reference-rate inspection. It is a flagship GEAR tool, not a basic two-field pair converter.

**Multi-row currency board**
- PHP is the initial home/reference currency. The user can change the home currency.
- Initial suggested watchlist: USD, EUR, JPY, CNY, KRW, SGD, HKD and GBP; all rows are editable and the list is customizable.
- Editing any currency row makes that row the active source amount and recalculates every other row immediately. The user is not restricted to editing a single designated base row.
- **Row layout (owner, 30 November 2026, from a reference screenshot):** all rows are equal and all are editable. Each row is one line: the currency code with a chevron on the left (tap it to change that row's currency through a search; choosing a currency already on the board swaps the two rows, so no code shows twice) and the amount, large and right-aligned, on the right. The row being typed in is highlighted. There is no separate home row: the top row is the home currency (used by the Travel section), and a Manage currencies list reorders, removes or adds rows (up to 12). Flags are not drawn (no hand-drawn art).
- A single active input currency/value is the calculation source of truth. Other rows are derived from normalized reference rates to avoid cumulative rounding drift.
- Add, remove, search, reorder, pin and favorite currencies. Search by currency name, ISO code, symbol, country and common alias.
- Support a broad maintained fiat-currency catalog and currency-specific minor-unit formatting. Do not mix cryptoassets, metals or loyalty points into the standard fiat list.
- Swap active and target currencies where a pair view is used; retain the multi-row board as the primary experience.
- Provide clear empty, unavailable-rate and unsupported-currency states.

**Rate integrity and data freshness**
- Distinguish daily reference rates, live/market quotes, manually entered rates and cached rates. Never label a daily reference rate as a live exchange quote.
- Display provider/source, rate date, retrieval time, rate type and freshness. Show a stale/offline indicator when appropriate.
- Cache the last valid rates for offline use. Offline calculations remain available using cached or manually entered rates, with the age of the rate visible.
- Failed refreshes must not erase the last valid rate set. A failed or missing provider response must never be replaced with a fabricated rate.
- Historical charts and date-specific lookup should support 1W, 1M, 3M, 6M, 1Y and 5Y ranges when the chosen provider has reliable data. If unavailable, omit or clearly disable the affected range rather than implying full history.
- Manual rate entry is supported for a user-provided quote. Store its source label and timestamp; distinguish it visually from provider rates.
- Preserve compatibility with the existing `GearRates` persisted format through an explicit adapter/migration. Do not discard existing cached rates or watchlist preferences.

**Calculation input**
- The amount field accepts arithmetic expressions (for example, `1200 / 3 + 50`) using the shared expression engine where feasible.
- Preserve the unrounded internal amount; apply display rounding according to the destination currency's minor units and user precision preference.
- Clearly distinguish rate precision from displayed amount precision.

**Travel and transaction costs**
- A collapsible Travel / actual-cost section supports manual money-changer quotes, card foreign-transaction fees, ATM fixed and percentage fees, transfer fees and spread/markup.
- Show the effective amount received or effective home-currency cost after entered fees, with assumptions itemized.
- Compare reference conversion with the user's entered quote without implying that PokéLife can see a bank's actual applied rate.
- Keep travel costs as temporary calculations or locally saved presets. MINT remains the owner of actual transactions and account balances.

**Personalization**
- Local favorites, watchlists, named presets and recent conversions are supported.
- Saved presets retain currencies, amounts and user-entered fee assumptions; refreshing a rate must not silently change the saved assumptions.
- Rate alerts are deferred until a reliable source, background policy and notification design are proven. No continuous polling or battery-heavy background service.

### 5.4 Unit Converter

**Purpose:** fast conversion across a broad, reliable catalog.

**Core behavior**
- Searchable categories for length, area, volume, mass, temperature, speed, time, pressure, energy, power, force, torque, data storage, data transfer rate, frequency, angle and density; extend only when a well-defined use case exists.
- Search by unit name, symbol, abbreviation and common alias.
- Fast source/target swap, favorites, recent conversions and user precision settings.
- Correct SI, US customary and Imperial distinctions; distinguish bits from bytes and decimal from binary storage units.
- Correctly handle affine conversions such as temperature and any nonlinear units that are included.
- Volume-to-mass conversion is not offered as a universal conversion. If ingredient-specific density is added later, it must require an explicit ingredient/density and label the assumption.
- Display the conversion formula or factor on demand, not permanently.

### 5.5 Timer

**Purpose:** reliable one-shot and multi-timer countdowns.

**Core behavior**
- Multiple simultaneous timers with custom labels, quick presets and recent durations.
- Start, pause, resume, reset, cancel and add-time actions.
- Persistent timer state survives app backgrounding and process death; after reboot, reconstruct remaining time from a stored deadline and a documented clock strategy.
- Use monotonic elapsed time while the process is alive; handle wall-clock and time-zone changes without producing negative or unexpectedly extended durations.
- Completion notification provides useful actions such as stop/dismiss and restart where Android supports them. Sound/vibration behavior is configurable and respects system settings.
- Explain notification/alarm permission limitations and provide a visible in-app fallback when exact background delivery cannot be guaranteed.
- Optional interval timer (work/rest rounds) may be included after the core timer is reliable. It must not become a separate workout or habit system.
- Shared notification delivery and scheduling must follow `../ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md#9-shared-reminder-and-notification-architecture`; GEAR owns timer duration, labels and timer state, not a parallel notification framework.

### 5.6 Stopwatch

**Core behavior**
- Accurate elapsed-time measurement using a monotonic clock.
- Start, pause, resume, reset and lap/split capture.
- Show current elapsed time and useful lap comparisons (best, worst, average and difference) without cluttering the default view.
- Preserve a running session through normal backgrounding and process death using a monotonic/wall-clock reconciliation strategy; document reboot behavior.
- Copy or share a lap table when useful. History is optional and locally controlled.
- Do not use wall-clock timestamps as the sole source for elapsed duration.

### 5.7 World Clock

**Core behavior**
- Search cities/time zones and pin a user-defined set of locations.
- Show local time, date, day-of-week and day difference clearly.
- Editing the time in one location converts it to all pinned locations, including date rollover.
- Support meeting-time comparison across selected cities and shareable time suggestions.
- Respect daylight-saving transitions and historical/future zone-rule changes through platform time-zone data.
- A day/night indicator is optional and must not replace readable date/time information.
- City search is offline after the time-zone database and saved city list are available; no location permission is needed for manually selected cities.

### 5.8 Flashlight / Screen Light

**Torch mode**
- Use the Android camera torch when supported and available. Show actual hardware capability and current torch state.
- Provide on/off and intensity control only where the hardware/API supports intensity. Never display a working brightness slider if only binary torch is available.
- Optional SOS/strobe modes require explicit user start, prominent stop control and automatic stop on exit, lifecycle loss or thermal warning.
- Handle camera contention, permission denial, unavailable flash, thermal restrictions and battery considerations honestly.

**Screen light mode**
- Full-screen light with white, warm, red and amber options, adjustable in-app brightness and simple presets.
- Clearly distinguish app-screen brightness from Android system brightness; do not claim to change system brightness unless a supported system action is actually performed.
- Provide an obvious tap/Back exit and prevent accidental lock-in.
- Restore prior screen/window settings on exit and stop any active pattern immediately.

### 5.9 Picker

**Core behavior**
- Create, rename, edit, reorder, duplicate and delete local lists.
- Support bulk entry, newline paste, duplicate detection and optional grouping.
- Optional weighted choices and draw-without-replacement mode, with weights and remaining-item count visible.
- Allow repeated picks, remove selected item, undo, reset and local history.
- Named saved lists are local-only and can be exported/imported by user action.
- Clear empty-list, one-item and all-items-removed behavior.
- Random selection is for convenience, not security or cryptographic use.
- Personal lists must remain local and never uploaded or synchronized. Preserve current local-only semantics and add regression tests around backup, restore and migration.

### 5.10 Coin & Dice (inside Picker)

Picker has a two-chip switch, "Pick" and "Coin and dice"; the second chip shows this tool. The dice history setting and its saved data are unchanged (merged 29 November 2026).

- Coin toss with configurable side labels where appropriate.
- Standard dice, multiple dice, common polyhedral dice and custom-sided dice.
- Random number generation with range, count and repeat options.
- Optional roll history, haptic feedback and restrained animation.
- Results must be announced accessibly; reduced-motion mode must not impair result clarity.
- This is a casual randomizer, not a certified or cryptographically secure random source.

### 5.11 Compass

- Show compass rose and numeric heading.
- Distinguish magnetic north from true north; only show true-north correction when location/declination data is available and permission is granted.
- Provide calibration guidance and a confidence/accuracy state. Explain magnetic interference and sensor limitations.
- Do not fabricate heading when sensor is absent or unreliable. Provide a clear unavailable state.
- Optional coordinates/altitude are secondary and require the appropriate location/sensor capability.

### 5.12 Level

- Bubble-level presentation for horizontal and vertical alignment.
- Numeric pitch/roll angle and a clear zero/calibrate action.
- Stable near-zero behavior with sensible filtering; calibration state is visible.
- Support portrait and landscape orientations and avoid unnecessary animation.
- Label phone-based measurement as approximate and dependent on device placement/sensor calibration.

### 5.13 Barometer

Removed 29 November 2026.

### 5.14 Device Check

Removed 29 November 2026; each sensor tool says in plain words what the phone lacks.

### 5.15 Waypoints

- Capture coordinates on demand with timestamp, accuracy and source metadata.
- Allow a user-defined name and optional note; organize, edit and delete saved waypoints.
- Display coordinates in a readable format and allow copy in common decimal/DMS formats.
- Open a waypoint in an external map/navigation app through an explicit user action.
- Optional export/import is local and user-controlled.
- No continuous background tracking, route history, geofencing or location collection when the tool is closed.
- Request location permission only when capturing a location; manual coordinate entry remains available.

### 5.16 Sound Meter

- Provide an estimated sound level from the microphone with live reading, min/max/average and a short history graph/peak hold where feasible.
- Label readings as phone-microphone estimates, not calibrated professional dB measurements.
- Allow a user calibration offset but explain that it does not replace a calibrated reference microphone.
- Optional frequency/spectrum display is deferred until measurement quality and device performance justify it.
- Show a clear microphone-active indicator and stop recording immediately when the user stops or leaves the tool.
- No background listening, recording archive or transmission of audio. Do not persist raw audio.

### 5.17 QR & Barcode

- Scan supported QR codes and common barcode formats using the camera; support scanning from an image when platform/library capability permits.
- Generate QR codes for plain text, URLs, Wi-Fi credentials, contact details and other common payloads with clear validation.
- Copy/share generated content and save generated images when requested.
- Provide a safe preview before opening links or acting on a payload. Never auto-open scanned URLs or automatically join Wi-Fi networks.
- Warn on suspicious schemes or potentially dangerous content; do not execute arbitrary intents or scripts from scanned data.
- Optional local scan history/favorites are user-controlled and can be disabled/cleared.
- Camera permission is requested only on scan; manual QR generation does not require it.

### 5.18 Network Check

- Distinguish Wi-Fi/mobile connection state, local network connection and actual internet reachability.
- Where supported, show latency, packet loss and DNS resolution results with target, timestamp and test method.
- Display IP/network details only when useful and safe; do not expose sensitive network information unnecessarily.
- Do not label a ping/reachability check as a speed test.
- Add throughput testing only if a reliable endpoint, data-use disclosure, cancellation, timeout and clear measurement methodology are available. Never run repeated high-volume tests in the background.
- Explain that captive portals, VPNs, firewalls and provider routing can affect results.

### 5.19 Image Converter

**Purpose:** change the format and size of a picture the user already has, on the phone, with nothing uploaded. Added 30 November 2026 at the owner's request (a tool idea, not from the interview).

- Input: one or more images chosen with the system photo picker (no storage permission). Read PNG, JPEG, WebP, GIF (first frame) and, where the platform decodes it, HEIC/HEIF.
- Output: PNG, JPEG or WebP. Quality slider for JPEG and lossy WebP; PNG is lossless and says so.
- Resize: keep the size (up to 4096 px on the longest side) or a longest-side preset (2048, 1080, 720, 480 px), aspect ratio always kept. Pictures are only ever made smaller, never enlarged; a custom width and height is not offered.
- Show the before and after size in bytes and the output dimensions before saving. A transparent source converted to JPEG shows the background colour it will be flattened onto (white by default) before it is saved.
- Location and camera metadata are always left out of the new file (a switch to keep it is a follow-on). Orientation is applied to the pixels, never lost (Android 9 and older do not read the orientation tag, so a sideways photo stays sideways there).
- Save through `MediaStore` into Pictures/PokéLife (Android 10 and newer, no permission; older phones are told saving is not available). Sharing is a follow-on. The original is never modified or deleted.
- Batch: up to 20 images per run, processed one at a time off the main thread with progress and a cancel button. Decode with a bounded sample size so a large photo cannot exhaust memory; refuse with a plain message above the cap rather than crash.
- No network, no account, no history of file names. Nothing here pays, and nothing reads the game save.

### 5.20 GIF Maker

**Purpose:** turn a few pictures into a looping animated GIF, offline.

- Input: 2 to 60 images from the system photo picker, in a reorderable strip (drag or move left/right buttons for accessibility). Duplicate and remove a frame.
- Settings: one delay for every frame (0.1 to 2 s; a per-frame delay is a follow-on), loop count (forever, once, 2, 3 or 5 times), output width from presets (240, 360, 480, 720 px; default 360) and shape (fill the frame and crop the edges, or fit the whole picture on white bars). The height follows the first picture, at most twice the width. Optional ping-pong (play forward then back, without repeating the end frames).
- Encoder: a small bundled pure Kotlin/Java GIF encoder with a 256-colour palette per frame, dithering switchable on. No native library and no network. The tool says plainly that GIF is limited to 256 colours.
- Limits: a hard cap on total pixels across frames and on the estimated file size, shown before encoding. Above the cap the tool offers a smaller width instead of failing. Encoding runs off the main thread with progress and cancel, and stops at once when the screen is left.
- Preview: play the result in the tool before saving, honouring Reduce motion (it starts paused and shows the first frame).
- Save to Pictures with `MediaStore` (no permission) or share. Show the final file size.
- **From a video** (added 30 November 2026): a second source beside pictures. One video from the system video picker; a start (slider), a clip length (1, 2, 3, 5, 8 or 10 s) and a smoothness (5, 8, 10, 12 or 15 pictures a second), at most 120 frames; the frames are taken with the phone's own `MediaMetadataRetriever` (no ffmpeg), at the final size where the phone allows, and go through the same palette, dithering, ping-pong, loop and size rules. The frame delay follows the rate in whole hundredths of a second. The ffmpeg Media Converter (5.22) can also make a GIF with a better palette. Animated WebP/APNG output stays out of scope. The encoder is written in Kotlin in `GifEncoder.kt` (median-cut palette per frame, optional Floyd-Steinberg dithering, GIF LZW) and is tested by reading its output back with a standard GIF reader.
- No network, no history of file names, nothing paid, nothing read from the game save.

### 5.21 Photo EXIF Editor (built 30 November 2026)

**Purpose:** see what a photo says about itself and remove or correct it before sharing. Added 30 November 2026 at the owner's request; built the same day (see section 15).

- Pick one photo. Edit a temporary copy; save the result as a new picture through `MediaStore`. The original is never modified (same rule as 5.19).
- Show: camera make and model, date taken, whether the photo carries a location (and say so in plain words), exposure details, orientation.
- Edit: date taken, description, camera make/model, orientation. Setting a new location is out of scope for v1.
- One-tap **Remove location** and **Remove all details**, each with a before/after list of what was removed.
- Formats: JPEG, PNG and WebP are read and written with `androidx.exifinterface`. HEIC is read-only in v1 (writing depends on the Android version); offer a converted JPEG copy instead.
- Open question to settle on a phone before building: whether the photo picker hides the location from the app. If it does, this tool uses the system file picker (`OpenDocument`), which returns the original file.
- When the date taken is changed, set the `MediaStore` date as well, or the gallery will not move the photo.
- No network, no permission beyond the system pickers, no file names remembered. Nothing pays and nothing reads the game save.

### 5.22 Media Converter (ffmpeg)

**Purpose:** convert and trim a video or an audio file on the phone, including AVI. Added 30 November 2026 at the owner's request ("bundle ffmpeg and maximize"). Decision D16 default applied: `dev.ffmpegkit-maintained:ffmpeg-kit-min` (LGPL-3.0).

**What the bundled build can and cannot do** (read from the AAR on 30 November 2026: configured `--enable-version3` with no `--enable-gpl`, no external codec libraries, MediaCodec enabled; minSdk 24; arm64-v8a and x86_64 only, about 7 MB of the APK per ABI):
- Writes these containers: MP4, MKV, MOV, AVI, GIF, M4A (AAC), WAV, FLAC. WebM and Ogg can only be copied into, not encoded for.
- Video encoders: H.264 and H.265 through the phone's own MediaCodec hardware encoder (a phone with no such encoder falls back to MPEG-4 Part 2), MPEG-4, MJPEG, GIF. Audio encoders: AAC, AC-3, MP2, FLAC, PCM. There is **no MP3, Opus, Vorbis or VP9 encoder** (they need external libraries, which are GPL or patent-encumbered); say so on the screen instead of hiding the choice. MP3, Opus and the rest still play as input.
- Reads almost any common input (AVI, MKV, MOV, MP4, WebM, 3GP, FLV, MPEG, MP3, AAC, FLAC, WAV, OGG).

**What the tool offers** (each is a setting on one screen, nothing is a separate mode to find):
- **Output:** MP4, MKV, MOV, AVI (MPEG-4 video with AC-3 audio, which older players accept), GIF, or audio only (M4A, WAV, FLAC).
- **Change the container without re-encoding** ("Copy, don't re-encode"): fast and lossless; if the streams cannot go into that container, say so and offer to convert.
- **Trim:** start and length. **Size:** keep, 1080, 720, 480 or 360 px high (never enlarged). **Frame rate:** keep, 30, 24, 15 or 10. **Quality:** high, medium or low, set from the picture size and frame rate. **Compress to a size:** a target size in MB that sets the video bit rate.
- **Mute**, **rotate** (90 degrees either way, 180) and **flip** (left-right, up-down), **speed** (0.5x to 4x, with the sound kept in time).
- **Video to GIF** here uses a made-for-the-clip palette (better colour than the GIF Maker's, which stays the picture and short-clip tool).
- **Extract the audio** of a video to M4A, WAV or FLAC.

**Behaviour:**
- Input from the system file picker (`OpenDocument` for video and audio, so AVI and other files the photo picker does not list can be chosen); ffmpeg reads it through the system file protocol, nothing is copied first.
- Shows the input's length, size, picture size, frame rate and codecs, read with ffprobe, before anything is converted, and an estimate of the output size.
- Progress from the encoder's own time counter, a Cancel button, and conversion stops the moment the screen is left. It does not run in the background and says to stay in the app.
- Output is written to the app's cache, then saved through `MediaStore` into Movies/PokéLife or Music/PokéLife (Android 10 and newer); the cache file is deleted on completion, cancel or error. The original is never changed.
- Failures show the reason in plain words (unsupported stream, no space, cancelled) with the last line of the encoder's own message kept for the person to copy; it is not sent anywhere or logged.
- The command is built from typed options as an argument list (never from text the person types), so a file name cannot add options.

**Licence and privacy:** FFmpeg is LGPL-3.0; the app credits it and the maintained FFmpegKit fork in About with the licence text and a link to the source, and keeps the libraries as separate shared files so a person can replace them. The library's jar also contains translation-service and speech classes that this app never calls; no network is used by this tool. No file name or path is remembered. On a phone whose architecture the build does not cover (32-bit ARM), the tool says it is not available instead of failing.

**Shared contract for 5.19 and 5.20:** both live in the Convert group, appear in search under their names and the keywords image, photo, picture, png, jpg, jpeg, webp, gif, animation, resize, convert, compress. Both work fully offline, ask for no runtime permission, keep user pictures out of the save, backups and logs, and delete any temporary file on completion, cancel or error.

### 5.23 Locket Photo Dater (temporary, added 1 December 2026)

**Purpose:** copy the owner's Locket photos with the date and time they were taken written into the file and the file name. Locket's own download (share, then download) saves the photo with the time of the download and no capture date, so the date is only on Locket's screen ("December 1st" above the photo, "9:58 PM" below it). Added at the owner's request (about 900 photos); a temporary Gear tool, to be removed when the owner's photos are done.

- **Stage 1, the probe (built 1 December 2026):** shows what the phone's accessibility service can read from Locket's screens, so stage 2 is built on what is really there. The person turns on screen reading, taps **Read the Locket screen**, which opens Locket and reads whichever Locket screen is showing 15 seconds later; each reading lists the visible texts and descriptions, the controls that can be tapped, and whether a date and a time were found. Up to four readings are kept so the viewer and the share menu can both be captured.
- **What the probe found on the owner's phone (1 December 2026):** the photo screen's year, "December 1st" and "9:58 PM" are readable text; the share button is an unlabelled tappable at the top right; tapping it opens a separate sheet whose buttons are described "Share", "Download" and "Cancel"; taps and swipes are allowed; the history has 924 photos.
- **Stage 2, the copy loop (built 1 December 2026, unverified on a phone):** started from the photo the person has open in Locket, with a count (5, 50 or all) and a swipe direction. For each photo it reads the date and time from the screen, taps the top-right share button, taps **Download**, takes the picture Android just saved (the newest `MediaStore` image added after the tap, outside `Pictures/Locket-dated`; this needs the photo permission, asked at point of use, **Allow all**), and copies it to `Pictures/Locket-dated` as `YYYY-MM-DD_HH-MM_locket.jpg` with `DateTimeOriginal`, the offset, the `MediaStore` date taken and the file's own modified time set (Samsung Gallery sorts by the file's dates, not the date taken inside the picture; an app cannot change the date a file was added, so a gallery that sorts by that still shows them by when they were added) (seconds are 00; the screen shows none). The copy's EXIF `ImageUniqueID` is the first 16 hex characters of the SHA-256 of the downloaded bytes: a second photo in the same minute gets `_2`, `_3`, and a photo that is already there with the same id is counted as a duplicate and not copied again. It then waits 1.5 seconds (Locket turns the share button into a check icon for a moment after a download), swipes to the next photo and waits for the screen to change. **Show the dates saved on the copies** lists, for the newest copies, what the picture, the gallery (taken, modified, added) and the file each say, so a gallery that still orders them wrongly can be traced to the date it uses; every date an app may set is tried (the gallery's added date is normally the system's and may be refused). **Fix the dates of copies already saved** re-reads the date taken in each copy in `Pictures/Locket-dated` and sets its file time to match. A photo it cannot copy (no year on the screen, no share button, no Download button, no new picture within 10 seconds, or a failed save) is **skipped**: the menu is closed (Cancel, then Back once), the photo's date, time and reason go on a skipped list shown on the tool, and the loop swipes on. It stops, with the reason, when 3 photos in a row fail (something is broken), when the photo screen does not come back, when the screen is not Locket, when the swipe is refused, or when a swipe moves nothing (the end); a Stop button is always on the tool's screen. Locket's own downloaded pictures are left where Locket put them. While it runs it keeps the screen on (a wake lock of at most 3 hours) and runs inside the screen-reading service, so it carries on while Locket is in front.
- **Screen reading rules:** reuses the Huawei Health service pattern (`../ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md`). The service is limited to the one app named by the tool (Locket, found by its label), reads and taps only while the person has started a reading or a run, taps only the share, Download and Cancel buttons and swipes only across the photo, never reads password fields, keeps what it read in memory only (cleared by **Clear**, by leaving the tool, or when the app closes), and writes nothing to the log, the save or a backup. It can be switched off from the tool or in the phone's Accessibility settings.
- Originals are never changed; the dated copy is a new picture. No network, no file names remembered, no reward or progression event.

### 5.24 Composition Camera (added 10 December 2026)

**Purpose:** take a photo with a composition guide drawn over the live view, so the person can line up a subject on a thirds point, a triangle, a spiral or a diagonal before pressing the shutter. Added at the owner's request from a cafe-photo example (10 December 2026: "can this be done in gear", then "go with the recommendations, research composition guidelines and add all"). Owner decisions: a new Gear tool that takes the photo itself (not a guide over the system camera); photos saved to the gallery in their own album; every researched guideline is a template, not a starter set.

**Camera**
- Live preview with a back and a front camera (flip button). Shutter takes a JPEG. The guide is only an overlay: it is never drawn into the saved picture.
- **What you see is what is saved:** the preview is cropped to the chosen picture shape, so the guide's frame is the saved frame. Shapes: 4:3 (default), 16:9, 1:1. The shape and the preview use one viewport; the guide is laid out on the visible frame, never on the full sensor.
- **Zoom chips** are built from what the phone really has: the ultra-wide (0.5x) and main lens (1x) when present, then 2x, 3x and further steps up to the camera's own maximum. A chip the phone cannot reach is not shown. Pinch zoom also works and moves the chips' highlight. Zoom never goes past the camera's reported range.
- **Flash:** off, auto, on, one button cycling them; hidden when the selected camera has no flash unit. **Tap to focus** puts a focus box where the finger lands and meters there; a sun slider beside it sets exposure compensation within the camera's own range; the box fades after 3 seconds. Focus and exposure reset when the camera is flipped.
- **Level line** (switch, off by default except in the Horizon template): a short line that tilts with the phone's roll and changes colour (not colour alone: it also gains a tick mark) when within 1 degree of level. It reads the same sensor feed as the Level tool (5.12), only while this tool is on screen.
- Photos are saved through `MediaStore` into Pictures/PokéLife (Android 10 and newer, no permission; older phones are told saving is not available, as in 5.19). No location unless the owner switches it on (5.24A.6; the tool otherwise asks for no location permission), orientation applied to the pixels, no file names remembered. A short "Saved" note with the thumbnail of the last photo opens it in the system gallery. The camera, torch, preview and sensor stop the moment the person leaves the tool or the app goes to the background.
- **Permission:** the camera permission is asked when the tool is opened, with one plain sentence saying what it is for. Denied: the tool shows that the camera is off, a button to ask again and a button to the phone's settings, and nothing else; nothing is retried in a loop. A phone with no camera says so.

**Templates (the guideline catalogue).** A template is pure data: a name, a group, a one-line tip, a list of shapes in 0..1 coordinates of the visible frame, and an optional suggested zoom. Shapes are dashed lines, circles (radius is a fraction of the shorter side), rectangles, a shaded area, a polyline or curve, and a small label. Everything is drawn in code on a canvas; there is no image asset and no hand-drawn art (the art rule). The strip below the preview shows each template as a small drawing of its own guide, not a photo. A **None** cell comes first (plain viewfinder). Choosing the selected template again cycles its **orientation** (a mirror, a flip, or the next placement, as listed); the last template and its orientation are remembered.

*Grids*
| Template | What is drawn | Orientations |
|---|---|---|
| Thirds | Lines at 1/3 and 2/3 across and down; the four crossings marked as power points | none |
| Phi grid | The same, at 0.382 and 0.618 of each side | none |
| Golden spiral | The golden-rectangle spiral stretched to the frame, with its eye marked | four (mirror, flip) |
| Golden triangle | The corner-to-corner diagonal and a perpendicular from each of the two other corners | two (mirror) |
| Diagonals | Both corner-to-corner diagonals | none |
| Centre | A cross through the middle and a centre circle | none |
| Symmetry | A mirror axis | vertical, horizontal, both |

*Points* (dashed circles say where a subject goes; the tip says what to put there)
| Template | What is drawn | Orientations |
|---|---|---|
| 1 point | One circle on a power point | the four power points |
| 2 point | A large and a small circle on a diagonal, joined by a dashed line | two (mirror) |
| Odds | Three circles of unequal size in a staggered row (the rule of odds: groups of three or five feel balanced) | two (mirror) |
| Triangle 1 | Three circles at the corners of a triangle with its edges dashed, apex up | two (apex up, apex down) |
| Triangle 2 | A skewed triangle: three circles of unequal size | two (mirror) |
| Flat lay | A large plate circle near the centre and three small circles around it, for a shot from straight above | two (mirror) |

*Lines and space*
| Template | What is drawn | Orientations |
|---|---|---|
| Leading lines | Lines converging from the edges to a vanishing point on a power point | four |
| S-curve | A smooth S running corner to corner | two (mirror) |
| Frame in frame | An inner rectangle about 12% in from each edge and a small circle inside | none |
| Negative space | The empty two thirds shaded, and the subject circle in the other third | two (mirror) |
| Fill the frame | A rectangle about 6% in from each edge with corner marks and a large centre circle: get closer | none |
| Horizon | A line on the lower third (more sky) or the upper third (more ground) with the level line on | two (lower, upper) |
| Layers | Two lines at 1/3 and 2/3 labelled Back, Middle, Front | none |

That is 20 templates. The **suggested zoom** is data, not a rule: 2x for 1 point, 2 point, Triangle 1, Triangle 2, Odds and Fill the frame; 1x for Flat lay; none for the rest. It is applied on choosing a template only if the **Suggest a zoom** switch is on (default on) and the phone has that zoom; a short note says "Applied the suggested zoom for <template>"; a zoom the person set afterwards is never undone by the tool.

**Strip, favourites and info**
- The strip scrolls sideways, shows the selected template with a check, and has a **group filter** (All, Favourites, Grids, Points, Lines and space). A **heart** on the preview marks the selected template a favourite; favourites come first in the strip and have their own filter. The **i** button opens a sheet with the template's tip, a plain-words description of the guide for screen readers ("three circles at the corners of a triangle, apex up"), and where the idea comes from.
- Tips are one sentence each and say what the guide is for, e.g. thirds: put the subject on a crossing, not in the middle; flat lay: shoot straight down, plates and flat food; odds: three items look more natural than two or four; negative space: leave the empty area empty.

**Saved state** (device-only, defaulted, in `GearData`): last template and orientation, favourites, picture shape, flash mode, the Level line and Suggest a zoom switches. Device-only like the rest of `gear` (left out of "Export my data", see 8); never uploaded. The photos themselves are ordinary gallery files and are not part of any backup.

**Rules**
- A utility. No reward, item or progression event; nothing reads the game save. No network, no account, no telemetry, no cloud. The photos never leave the phone unless the person shares them from the gallery.
- No face detection, scene recognition, AI scoring of the composition, filters, beauty effects or video; the guide is drawn, never measured from the picture.
- Quality bar: usable single-handed, shutter within thumb reach, all targets at least 48 dp, TalkBack names for every control, respects Reduce motion (the focus box and the "Saved" note do not animate).

**Where the ideas come from** (the guidelines are common photographic practice, not anyone's artwork; the overlays are drawn from their geometry): the rule of thirds, phi grid, golden ratio, golden spiral and golden triangle ([Adobe](https://www.adobe.com/creativecloud/photography/technique/composition), [Wikipedia "Golden triangle (composition)"](https://en.wikipedia.org/wiki/Golden_triangle_(composition)), [PHLEARN](https://phlearn.com/magazine/golden-ratio-fibonacci-sequence-photographers/), [Expert Photography](https://expertphotography.com/golden-ratio-photography)); diagonals, leading lines, S-curve, symmetry, frame in frame, negative space, fill the frame, odds and layers ([Adobe](https://www.adobe.com/creativecloud/photography/technique/composition), [Expert Photography](https://expertphotography.com/rules-of-composition), [TechRadar](https://www.techradar.com/how-to/photography-composition)); overhead, 45-degree and straight-on food shots, triangles and negative space in food ([Expert Photography](https://expertphotography.com/food-photography-composition)). The cafe-photo example that prompted the tool is a Korean camera-assistant app; the layout idea (preview, strip of guides, zoom chips) is borrowed, no art or text from it.

**Not in v1:** a picture-in-picture check of a photo from the gallery against a guide (the fallback when the camera permission is denied), video, a self-timer, burst, RAW, a grid-only mode that is not a template, dragging the circles, user-made templates, per-template zoom edited by the person.

### 5.24A The camera as the owner's main photo app (REP-139, 11 December 2026)

**Owner decisions (11 December 2026):** "i want this to be main photo app going forward"; "go with the recommendations"; and "3a" (the camera opens from the lock screen). The camera is the part of a photo app used all day, so this section is about reaching it fast, getting the photo the right way up, telling the person it worked, and image quality. It does **not** build a gallery or an editor: the system gallery stays the library; an in-app last-photos strip is a follow-on, and only if it works without a new permission. A photo app that is worse than the phone's own camera is not the main camera: the first thing to do with any build is a side-by-side shot against the phone's camera app (5.24A.7).

**5.24A.1 Orientation (a fix to 5.24).** Phones stay portrait (`MainActivity`), so the display never rotates; the camera follows how the phone is *held* instead.
- The held orientation is read from the orientation sensor and kept as clockwise quarter turns `q` (0 to 3) relative to the screen, with hysteresis (it changes only once the phone is 10 degrees past the 45-degree boundary, so a phone held near a boundary does not flip back and forth). It is read only while the tool is on screen and in front.
- The saved photo is turned upright for `q` (still capture target rotation = the held orientation); the preview window stays the same portrait rectangle, so a photo taken sideways is a landscape picture of exactly the region the sideways screen shows.
- **The guide is built for the frame of the saved photo and then turned onto the window:** the photo frame is landscape when `q` is odd, a template is built for that frame's shape (so Horizon is on the photo's lower third, not the screen's), and its 0..1 coordinates map to the window as `(u, v) -> (u, v)` for `q` = 0, `(v, 1-u)` for 1, `(1-u, 1-v)` for 2 and `(1-v, u)` for 3. Rings keep their size (the shorter side is the same). Labels, icons and zoom chips are turned in place so they read upright; the layout stays portrait.
- **Level line** is the world's horizon: it is drawn at `90 x (q mod 2)` degrees minus the roll, its length follows the window side it runs along, and its label is turned upright. Roll is still judged against the phone's own nearest horizon (within 1 degree is level).

**5.24A.2 Feedback on taking a photo (owner choice (b): capture confirmation plus alignment, no detection).** One switch **Feedback** (default on) covers the haptics and the blink; sound has its own.
- **Haptics:** a distinct shutter click when the photo is taken (a short sharp pulse, not the 25 ms UI tick), a softer double pulse when the photo is saved, a firm tick when the level line becomes level, and a failure pulse if the save fails. They are the phone's own haptic-feedback effects played on the camera view (so the phone's touch-vibration setting applies and no vibrate permission is needed); the shared UI `tick()` is not used. The app's own `Settings.haptics` switch is respected too.
- **Level tick with hysteresis:** one tick on entering level (at 1 degree or less), none until the roll has gone past 1.5 degrees and come back, so it never buzzes at the threshold. The level tick fires only when the level line is on.
- **Blink:** the preview dims for 120 ms on the shutter. Reduce motion (`Settings.reduceMotion`) replaces it with a still "Saved" note and no dimming.
- **Sound:** a shutter sound through `MediaActionSound`. The setting **Shutter sound** defaults to following the phone's silent and vibrate modes. Where the platform says the sound must always be played (`mustPlayShutterSound`; some regions require it) it plays regardless, and the setting says so. There is no "always off" choice.
- **Last photo:** a small thumbnail of the photo just taken, beside the shutter, which opens it in the gallery; locked (5.24A.4) the thumbnail is shown but opens nothing. No capture count, streak or reward.
- **No detection.** The guide is drawn, never measured from the picture (5.24 rule stands): no face or subject detection, no "your subject is on the guide" message. If the owner later wants that, it is a spec change with its own on-device model and a dependency decision.

**5.24A.3 Capture quality.**
- Still capture uses the quality-first mode (not the latency-first mode of v1), and not zero-shutter-lag, which trades some quality for speed (revisit after the side-by-side check, 5.24A.7). JPEG quality is the camera's own default.
- **Enhance** (Off, HDR, Night) is offered only when the phone's camera extensions report it as available for the selected camera, read at run time; the choice is hidden when none is. Nothing about it is promised in advance. Turning it on re-binds the camera; the preview may change character.
- A third-party app may not get the phone maker's own multi-frame processing; the side-by-side check (5.24A.7) decides whether the quality is good enough to be the main camera.

**5.24A.4 Getting to the camera fast, and from the lock screen.**
- **A separate camera screen** (its own activity, its own launcher icon "PokéLife Camera", a quick-settings tile, and a static "Selfie" shortcut on the camera's own icon that opens the front camera; the main icon's four shortcuts are unchanged). It shows the camera before the game's data has opened: it starts the preview with the last saved choices read from a small file, and never waits on the database, the module stores or the Keystore. The Gear tool's Composition Camera is the same screen in the Gear menu. First-preview time is measured and noted in the changelog.
- **Camera choice for other apps:** it handles the system's still-image camera actions (`STILL_IMAGE_CAMERA`, so it appears as a camera choice, and `IMAGE_CAPTURE` for apps that ask for a photo, returning the photo to the caller) in a later chunk; this chunk registers only `STILL_IMAGE_CAMERA`.
- **Lock screen (owner, "3a"):** the camera also registers `STILL_IMAGE_CAMERA_SECURE` and shows over the lock screen. When the phone is locked the camera screen is in **locked mode**: it opens **no** module store, save, calendar or Keystore, shows only the camera and the thumbnails of photos taken in this locked session (kept in memory, gone when the screen closes), never lists the gallery, and cannot open a photo, the Gear menu or any other part of the app; a button to open the app asks for the phone to be unlocked first. Photos still go to Pictures/PokéLife. The location switch is ignored while locked. Locked mode reads choices only from the small file in 5.24A.5.
- The side key's double press and the lock screen shortcut are the phone's own settings; the app does not promise they can target it. Say how to set them in the screen's help line only after they are checked on the owner's phone.

**5.24A.5 What it remembers.** `GearData.camera` stays the choices behind the Gear tool; the camera screen keeps a copy of the same `CameraPrefs` in a small private file so it can read them without opening the save, and writes both when the save is open. One source is chosen on every start (the file when the save is not open; once the save opens, the save wins and the file is refreshed from it). New fields, all defaulted: **Feedback** and **Shutter sound** switches (default on), **Enhance** (off), **Add location to photos** (off), the last scene.

**5.24A.6 Location tags (owner default).** An optional switch, off by default, the only place this tool uses location: turning it on asks for the location permission then and adds the phone's last known fix (never a new fix, nothing in the background) to the photo's details; turned off or refused, no location is written. Never in locked mode.

**5.24A.7 Side-by-side check.** The owner takes the same shot with the phone's camera app and this one and compares; also checks that the ultra-wide chip appears (if the smallest zoom is 1x the ultra-wide is not reachable through the one logical camera, and reaching it needs a lens-specific path, which is a separate, larger chunk), that the saved crop matches the preview, that the front camera is mirrored as expected, and that a photo taken sideways is a landscape picture of what the screen showed.

**5.24A.8 Scenes and more guides.**
- **Scenes** are presets that choose a few guides, a starting guide and a suggested zoom for a kind of picture. They are filter chips ahead of the group filters; choosing one shows only its guides (in its order) and selects its first. **Food:** Flat lay, Triangle 2, 2 point, Negative space, Diagonals. **Portrait:** Eye line, Thirds, Lead room, Centre, Negative space. **Street:** Golden triangle, Leading lines, Frame in frame, Layers, Lead room. **Landscape:** Horizon, Thirds, Layers, S-curve, Golden spiral, Vanishing point. **Architecture:** Symmetry, Vanishing point, Leading lines, Frame in frame, Diagonals, Centre. **Pets:** 1 point, Fill the frame, Odds, Lead room, Centre. **Selfie:** Thirds, Eye line, Centre, Fill the frame (chosen automatically with the front camera).
- **Eight more guides** (28 in all): *Grids* **Radial** (eight lines from the centre), **Golden rectangles** (the nested rectangles of the golden spiral without the curve), **Fifths** (lines at 1/5, 2/5, 3/5 and 4/5); *Points* **Eye line** (a line a third from the top and a head ring above the middle, for portraits: eyes on the line, a little headroom) and **Pattern** (a regular grid of small rings with one larger: repetition and the one that breaks it); *Lines and space* **Lead room** (the subject ring to one side with the shaded space it looks or moves into on the other; two orientations), **Vanishing point** (lines meeting at one point, the eye line through it) and **Z-path** (a Z-shaped path the eye follows across the frame; two orientations).

**5.24A.9 Not in this chunk.** Video, burst, self-timer, RAW, a gallery or editor, face or subject detection, `IMAGE_CAPTURE` returning a photo to another app (later chunk), anything on the owner's phone not yet checked (5.24A.7).

## 6. Helper Pokémon — visual-only policy

Helper Pokémon are an optional visual identity element, not a GEAR system of progression or capability.

- Helper Pokémon are the fourth Pokémon role (`FEATURES/POKEMON_ECOSYSTEM.md` section 2.2): aesthetics only. If a helper is selected/available for a tool, its compact sprite is used as the tool icon in the GEAR catalog and the GEAR menu, and may appear in the tool header when it fits.
- If no suitable helper sprite is available, use the normal tool/item icon. Never show an empty helper placeholder.
- The sprite must not displace the tool name, reduce touch targets, occupy the working area or obscure results.
- A helper is one of the Pokémon places (`FEATURES/POKEMON_ECOSYSTEM.md` section 2.2): a Pokémon helps **one** tool and is then in no party, not the buddy and not on a WORLD team; choosing it moves it from where it was. Nothing picks a helper automatically from the collection (that would take a Pokémon out of the PC unasked): a tool without a chosen helper shows its normal icon.
- Helper selection affects presentation only. It does not alter calculations, permissions, tool behavior, unlocks, availability or outcomes.
- No helper recruitment, acquisition, loans, eligibility challenge, friendship, levels, XP, rewards, collection records or helper-specific quests are part of GEAR; a helper is only a visual preference.
- Small reactions may occur after a real user action when an appropriate asset exists. Do not trigger reactions on recomposition, polling, every keystroke or routine screen redraw.
- Respect reduced motion and sound settings. Static sprite is the default fallback.

## 7. Optional Ranger-style capture minigame

**Not built.** The code has no capture minigame; this is an idea only. If it is ever made: short rounds of touch-drawn capture loops around moving Pokémon (finger and stylus, cancellation-safe, deterministic timing independent of frame rate, loop stopped when hidden), as pure entertainment.

**Strict boundaries**
- No Pokémon recruitment, collection additions, eggs, items, XP, friendship, levels, currency, unlocks, quests, achievements or module progression. No reward ledger events. No advantage in World or any life module.
- It can be played, ignored or removed without affecting GEAR or PokéLife utility workflows; difficulty never gates tools or content.

## 8. Data ownership and relationships

GEAR owns only utility-specific local state, including:
- Favorites, recents and catalog presentation preferences.
- Calculator history/memory preferences if history is enabled.
- Currency watchlist, home currency, rate cache, manual quotes, presets and conversion history.
- Unit favorites and precision preferences.
- Timer definitions/running timer state and optional local history.
- Stopwatch session/lap history when the user chooses to retain it.
- World clock city list.
- Picker lists and weights.
- Saved waypoints and notes.
- Optional local QR history/favorites and sensor preferences.

Ownership boundaries:
- MINT owns accounts, balances, transactions, budgets, bills and financial records. GEAR may calculate or display a conversion without writing MINT records.
- PLAN owns tasks, focus sessions and planning routines. GEAR timer may be opened from a PLAN action, but the owning workflow must preserve PLAN's session/reward semantics and must not create a competing timer record.
- HEAL owns workouts and health history. An optional GEAR interval timer is a generic utility and does not write HEAL workout records.
- BASE, LINK and CARE own their respective records; GEAR does not duplicate them.
- Shared reminders own notification scheduling/delivery policy. GEAR supplies timer identity, deadline, labels and completion action semantics according to `../ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md#9-shared-reminder-and-notification-architecture`.
- Android platform adapters own hardware API access; GEAR domain logic owns tool behavior and interprets capability results.
- Shared design system owns reusable UI components and tokens; GEAR defines only tool-specific layout adaptations.

All GEAR records and preferences are local-only. They must not be uploaded, synchronized, sent to telemetry or shared with social systems. Local backup/export behavior is user-controlled and documented. Preserve local-only state boundaries through migrations and test that nothing GEAR keeps can leak into a shared payload.

## 9. Privacy, permissions and offline behavior

| Capability | Permission / network policy | Offline behavior |
|---|---|---|
| Calculator, everyday calculators, unit converter, picker, coin/dice | No runtime permission; no network | Fully offline |
| Currency | Network only for rate refresh/history; no financial account access | Cached/manual rates and calculations; freshness visible |
| Timer/stopwatch | Notifications/alarms as required by Android version and user settings | Core timing local; background delivery may be OS-limited |
| World clock | No location permission for manually chosen cities | Saved city/time-zone data available offline |
| Flashlight | Torch capability/permission as required by platform; screen light needs no camera permission | Fully local |
| Compass/level | Sensor availability; location only for true-north correction or optional location fields | Sensor readings local; no network required for basic use |
| Waypoints | Location permission only on explicit capture; manual entry supported | Manual/saved waypoint use offline; new fix depends on location provider |
| Sound meter | Microphone permission on explicit start | Local estimate; no audio saved or transmitted |
| QR scan | Camera permission on explicit scan; generation requires none | Local scan/generation where libraries are bundled |
| Composition Camera | Camera permission when the tool is opened; saving through `MediaStore` needs none (Android 10+); coarse location only when the owner turns on "Add location" (last known place, never over the lock screen) | Fully local; camera, preview and level sensor stop on leaving the tool |
| Network check | Network state and test endpoints; disclose data use for throughput tests | Local connection details; internet checks unavailable offline |

Additional rules:
- No raw microphone audio is stored or transmitted.
- QR payloads, picker lists, waypoints, timer labels/history and conversion presets remain on device unless explicitly exported by the user.
- Do not collect location continuously or in the background.
- Network-dependent providers must be documented and replaceable; do not hard-code credentials in the client.
- No tool may silently upload user input, location, QR contents, lists or measurements.

## 10. Visual presentation

GEAR uses the **utility presentation** defined by `../FEATURES/DESIGN_SYSTEM.md` (from `MODULES/GEAR.md`). PMD dialogue-box framing is used selectively for prompts, concise status, result summaries and confirmations; it must not force calculator keypads, currency boards, sensor readings, charts or data tables into speech-bubble layouts.

- Use shared fields, buttons, rows, tabs, dialogs, sheets, feedback states and semantic tokens.
- Keep values, units and primary controls legible. Dense specialist tools use structured rows, charts and compact sections rather than giant cards.
- Use the helper-sprite rule in Section 6; tool icon fallback remains the normal tool/item icon.
- Pokémon art never blocks input, consumes the work area or competes with results.
- No continuous decorative motion. Animations are functional and respect reduced motion.
- Verify light/dark themes, enlarged text, TalkBack, keyboard behavior, focus, 48 dp targets and narrow/wide layouts.
- Preserve crisp nearest-neighbor pixel rendering and asset provenance for all helper sprites and item icons.

## 11. Implementation and migration requirements

**Reuse-first audit**
- Trace each of the 18 tools end-to-end: UI → state → persistence → common domain logic → platform adapter → permissions → lifecycle → tests.
- Preserve stable serialized names and existing `GearRates` compatibility. Add explicit migrations/adapters for schema changes.
- Review the current currency multi-row board and manual rate implementation before redesign. Extend it into the multi-row editable Currency Converter Pro workspace; do not throw away the existing board without evidence.
- Verify the `GameStore.DEVICE_ONLY` list (the cached rates, the Picker's list and what the tools remember stay on the device; the "Export my data" file leaves out the cached rates and the calendars shown). Current behavior must be proven by tests, not assumed.
- Do not rely on code presence as evidence of release readiness.

**Suggested delivery order**
- **P0 — correctness and privacy:** data ownership, local-only serialization, migrations, arithmetic correctness, currency rate integrity, timer lifecycle/notification policy, permission boundaries, sensor lifecycle and QR safety.
- **P1 — core tool quality:** GEAR home/catalog; calculator; Currency Converter Pro; unit converter; timer; stopwatch; flashlight; picker and coin/dice.
- **P2 — specialist tools:** everyday calculators; world clock; compass/level; waypoints; sound meter; QR; network check.
- **P3 — optional polish:** shortcuts/widgets, additional tool candidates only after the 18-tool core meets acceptance.

Do not start P3 additions while P0 data/privacy or P1 core-tool quality is failing.

## 12. Acceptance criteria and QA

GEAR is accepted only when all applicable criteria pass:

### Product and catalog
- Search, favorites, recents and categories work offline and remain consistent after restart.
- All 18 tools are discoverable, and the catalog contains no duplicate or abandoned entry.
- Each tool's primary task is understandable without helper Pokémon.
- No GEAR action awards Pokémon, items, currency, XP, friendship, rank or progression.

### Correctness and resilience
- Calculator and everyday-calculator functions have unit tests for normal values, edge cases, invalid input, precision, rounding and locale.
- Currency conversion tests cover all-row editing, active-source switching, rate normalization, missing/stale/manual rates, minor units, fee calculations, expression inputs, cache fallback and legacy `GearRates` migration.
- Unit conversion tests cover affine units, bits/bytes, SI/US/Imperial distinctions, precision and invalid dimensional conversions.
- Timer tests cover multiple timers, pause/resume, add time, process death, reboot, clock changes, notification denial and duplicate completion delivery.
- Stopwatch tests verify monotonic elapsed time and lap calculations across backgrounding and wall-clock changes.
- Sensor tests cover missing hardware, noisy readings, calibration, permission denial and lifecycle stop.
- Waypoint tests cover accuracy metadata, manual entry, permission denial and no background tracking.
- QR tests cover malformed and malicious payloads, safe preview and no automatic navigation.
- Composition Camera tests cover the guide geometry (every template's shapes inside 0..1, unique ids, thirds at 1/3 and phi at 0.382, orientation cycles that return to the start, the spiral eye inside the last rectangle), the viewport maths for 4:3, 16:9 and 1:1, the zoom chips built from a phone's real lens list, the suggested zoom clamped to the phone's range, the favourites order, and the level line's 1-degree threshold.
- Network tests distinguish reachability, latency, packet loss and throughput; no ping-as-speed-test labeling.

### Privacy and security
- Automated tests prove picker lists, waypoints, timer history, conversion presets, QR history and tool preferences are never uploaded or synchronized.
- Microphone audio is never persisted or transmitted; microphone capture stops on exit.
- Composition Camera photos carry no location unless the owner switched "Add location" on (never over the lock screen), are saved only to Pictures/PokéLife, and the camera and sensor stop on exit or backgrounding.
- Location is not collected in the background.
- QR payloads are previewed and never auto-executed.
- No banking credentials, OTPs or account tokens are requested by Currency Converter.

### Android lifecycle and accessibility
- Test permission grant/denial/revocation, app backgrounding, process death, reboot, low-memory conditions, orientation changes and multi-window where supported.
- Verify notifications and alarm behavior on supported Android versions and target Samsung hardware.
- Test on Galaxy S26 Ultra and smaller reference widths; verify light/dark, font scaling, TalkBack, keyboard, focus, touch targets and reduced motion.
- Profile sensor sampling, flashlight, camera scanning, sound meter, memory and battery. No continuous work while hidden.
- Capture screenshot/golden tests for representative tools and states; verify on-device rendering rather than relying on previews alone.

## 13. Explicit deferred candidates

These are not part of the approved 18-tool core. Consider only after the core passes its acceptance criteria and a real use case is demonstrated:
- Screen ruler/protractor, magnifier, tally counter, color picker, metronome, sensor dashboard, document scanner/OCR and secure password generator.
- Image-adjacent follow-ons to 5.19 and 5.20: images to PDF and PDF to images (built-in `PdfDocument` and `PdfRenderer`). Audio and video format conversion, including AVI, is specified in 5.22 (owner, 30 November 2026).
- Interval timer may be promoted within Timer if the base timer is reliable.

Do not add weather, habit tracking, health tracking, expense tracking or another task manager to GEAR. Do not introduce crypto/metals in the default fiat currency board. Do not add background tracking or invasive monitoring.

## 14. Source-of-truth references

- Product-wide principles and module boundary: `../PRODUCT_BIBLE.md`.
- Implementation status and delivery phases: `../IMPLEMENTATION_GUIDE.md`.
- Shared PMD utility visual language: `../FEATURES/DESIGN_SYSTEM.md`.
- Shared notification scheduling, delivery and recovery: `../ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md#9-shared-reminder-and-notification-architecture`.
- Shared local persistence, transaction, backup/restore and migration contracts: `../ARCHITECTURE/DATA_AND_MIGRATIONS.md`.
- Android permissions, provider integrations and privacy boundaries: relevant documents under `../ARCHITECTURE/`.

## 15. As built

*Compiled for Android and covered by JVM tests of the rules (calculator, Everyday sums, dice, light, QR payloads, sensor maths, timers); not run on a device, with no TalkBack or font-scale evidence.* Gear pays nothing and has no store of its own: the actions are extension functions on `GameStore` (`app/gear/GearActions.kt`, `GearTimers.kt`), the screens are in `ui/gear/`.

**The 19 tools** (`GearTool`, grouped by `ToolCatalog` into seven one-word shelves — Everyday, Numbers, Convert, Money, Time, Sensors, Utilities — with a tolerant local search over names, category names and keywords). The Gear menu (pull down at the top for search and the shelf keys) shows Favourites and Recent as their own strips, then every shelf under its short name, so each tool stays one visible tap away; the strips use the persisted `GearData.favorites`/`recents`, recents newest first without the favourites, and the shelf assignment is a pure `ToolCatalog.groups` function under JVM test. Each tool is built as section 5 describes, at the depth the known gaps below leave. Facts the spec does not give: **Currency** takes reference rates from `api.frankfurter.dev` (only the rates are fetched; Refresh asks); timers ring with the app closed through the shared alarm layer (`gear-timers`); **Network check** makes a few round trips to a Cloudflare trace endpoint; a scanned QR payload is classified and warned about, never opened.

**Sound meter threading:** the microphone is registered only while the tool is on screen and the app is in the foreground (`rememberInForeground`), and stops on leave or background. Audio frames are handed to a `LaunchedEffect` channel and the decibel, spectrum, pitch, peaks and bars are computed on `Dispatchers.Default` in `SoundMeter`; only the finished `SoundReading` is assigned to Compose state. The screen redraws at about 10 Hz (100 ms), and a frame that would not change the shown dB digit, pitch digit or bars writes no state at all. What the meter measures is unchanged (phone-microphone RMS estimate, loudest/quietest/average, 24 bars, pitch note).

**Saved state** (all in the one `save`, device-only, every field defaulted so older saves load): `AppData.gear` (`GearData`: favourites, recents, currency board and manual rates, calculator and dice history, timers, stopwatch, Picker weights and history, World clock zones, waypoints and the other per-tool settings; each history has its own on/off switch), `AppData.gearHelpers` (tool name to Pokémon id), `AppData.pickerOptions` and `AppData.gearRates` (the cached rates). No reward event, no record in the ledger.

**Image Converter and GIF Maker (30 November 2026):** `ui/gear/GearImages.kt` holds both screens; the pixel work is `PictureMath.kt` and the GIF writer is `GifEncoder.kt` (pure Kotlin, tested by reading its output back with a standard GIF reader). Pictures are picked as handles and decoded one at a time at the size asked for. The Android side is compile-checked only: the picker, upright orientation, the `MediaStore` save and how a gallery plays the GIF have not been run on a device. Not built from 5.19 and 5.20: sharing, keeping metadata, custom width and height, and a delay per frame.

**Video to GIF, Media Converter and Photo EXIF Editor (30 November 2026):** the GIF Maker's video source (`GearImages.kt`, frames from `MediaMetadataRetriever`), the Media Converter (`GearMedia.kt`; the typed argument builder `MediaPlan.kt` is pure and tested, `AndroidMediaWorkshop` runs `dev.ffmpegkit-maintained:ffmpeg-kit-min:8.1.9`; the bundled library adds about 7 MB to the APK per ABI and the app keeps arm64-v8a and x86_64) and the Photo EXIF Editor (`GearExif.kt`, `ExifFormat.kt`, `AndroidExifWorkshop`; "Remove every detail" clears the camera, date, owner, lens, setting, note and location details the editor knows of and then reads the copy back to say what is left, it does not re-encode the picture, so a built-in thumbnail may remain). None of it has been run on a device: the ffmpeg commands (hardware H.264 encoder, AVI, GIF palette, SAF input), the picker, MediaStore saves and the EXIF writes are compile-checked and the command builder and formatting rules are unit-tested only. The encoder list is read from the library at run time, and falls back to the software encoders found in the AAR if the listing cannot be read. Not built from 5.21 and 5.22: setting a new location, converting HEIC, Opus, MP3 and WebM output (no encoder in this build), background conversion.

**Composition Camera (10 December 2026, 5.24):** built in full except the items under "Not in v1". The catalogue and every rule that needs no camera are pure and under JVM test: `ui/gear/CompositionGuides.kt` (20 `GuideTemplate`s as data, orientation cycles, the spiral and golden-triangle geometry, `ZoomChips`, `CameraLevel`, `FrameFit`; test `CompositionGuidesTest`). The screen is `ui/gear/GearCamera.kt` (guides, level line and focus box drawn on a Compose canvas over the preview, tap to focus, pinch zoom, drag for exposure, the strip of guide pictures drawn in code); the phone seam is `CameraHost` in `CameraPlatform.kt` (passed to `App` as `camera`, not through `GearServices`, because the live view is a composable). Android: `AndroidCameraHost` in `androidApp/.../platform/` runs CameraX 1.4.2 (`camera-core`, `camera2`, `lifecycle`, `view`; Apache-2.0) with one `ViewPort` shared by the preview and the capture, and saves straight into `Pictures/PokéLife` through `MediaStore` (Android 10 and newer; no permission, no location). The `CAMERA` permission is asked when the tool opens; `uses-feature camera` is `required=false`. What it remembers is `GearData.camera` (`CameraPrefs`), device-only. Phones stay portrait (`MainActivity`), so the photo is always saved in the shape on screen; a tablet that rotates re-binds the camera when the frame turns, and a 90 to 270 degree turn without a portrait change is not handled. **Compile-checked and unit-tested only: not run on a device.** The viewport crop, the lens list behind the zoom chips (0.5x or 0.6x on a phone with an ultra-wide), the saved photo's orientation and the front camera's mirroring are the things to check on the phone first.
**Composition Camera as the main camera (11 December 2026, 5.24A, REP-139):** built, not yet run on a phone (the side-by-side check, 5.24A.7, is the owner's). `CompositionCamera` (`ui/gear/GearCamera.kt`) is now a model-free screen (`host`, `prefs`, a change callback, the sensor feed, the two switches) so the Gear tool (`CompositionCameraTool`) and the camera's own `CameraActivity` run the same code; `CameraPermission` is the shared permission gate. Orientation: the host's `OrientationEventListener` reports the held quarter turn (`DeviceTurns.fromDegrees`, 10 degrees of hysteresis) and sets the still's target rotation without rebinding; the guide is built for the saved photo's shape and laid onto the window with `DeviceTurns.onWindow`, the level line turns with `levelLineAngle`, and icons, chips, notes and labels turn in place. Feedback: haptics through the view's own feedback constants (shutter, saved, failed, level tick via `LevelWatch`), a 120 ms blink (not under Reduce motion), `MediaActionSound` for the click (forced on where the phone's `config_camera_sound_forced` says so), a last-photo thumbnail via `loadThumbnail` (not clickable when locked). Quality: quality-first capture; HDR and Night through CameraX Extensions only where `ExtensionsManager` reports them, with a fall-back to the plain camera if one will not bind. Scenes: seven filter chips (`GuideScene`) and eight more guides (28 in all). Entry: `CameraActivity` (own launcher icon, own task, `STILL_IMAGE_CAMERA` and `STILL_IMAGE_CAMERA_SECURE`, `showWhenLocked`), `CameraTile`, and a Selfie shortcut on its icon; it starts from `CameraPrefsFile` (SharedPreferences `camera_prefs`) and, only when unlocked, opens the save on a background thread and takes its copy. Locked mode opens no store and ignores the location switch. Location: an optional switch (off), coarse permission asked on turning it on, newest last-known fix written through `ImageCapture.Metadata`. Not built: the `IMAGE_CAPTURE` result, a last-photos strip, video, zero-shutter-lag.

**Currency rows (30 November 2026):** the board is one equal row per currency (`CurrencyRow` in `GearCurrency.kt`, board rules in `Currencies.change/move/remove/add`); the top row is the home currency.

**Helpers:** a Pokémon helps one tool and is then in no other place (`Places.GearHelper`); the choosers say where a Pokémon is now and leave out a team on an expedition. Visual only; a tool with no helper shows no empty strip.

**Android adapters** (`androidApp/.../platform/`): `AndroidTorch` (camera flash, no permission), `AndroidSensorFeed` (`SensorManager`), `AndroidCapabilities` (sensors and features read on demand, nothing started), `AndroidGearServices` (location fix on explicit capture, microphone on explicit start, network info, the Google code scanner), `AndroidMediaWorkshop` (FFmpegKit, file picker and MediaStore save), `AndroidExifWorkshop` (file picker, `androidx.exifinterface`, MediaStore save), `AndroidImageWorkshop` (the photo picker, `ImageDecoder`, `Bitmap.compress` and a `MediaStore` save into Pictures/PokéLife on Android 10 and newer, no permission), and the timers' alarm in `reminders/Alarms.kt`. Each asks its permission only when the tool is used.

**Known gaps** (REP-028 and REP-042 hold the owner's decisions): the tools still to drop or merge (Sound meter, Network check; Device check, Barometer and Coin and dice were dealt with on 29 November 2026); Everyday sums lack unit price, ratio, recipe scaling, VAT-inclusive and custom shares, and the date sums sit under World clock; no kept timer presets; the World clock has 28 fixed cities, no search, 24-hour only; timers and the stopwatch use the wall clock, not a monotonic source (a deliberate choice in `GearTimers`); a helper's sprite is not yet the tool's catalogue icon (the reaction fires on real actions only); every `changeGear` writes the whole save (REP-018) and the Stopwatch redraws its lap list continuously; QR codes for Wi-Fi and contacts, Currency history charts, true north and calibration for the Compass, and the document scanner with OCR are not built; the capture minigame (section 7) is not built.

## Shared Pokémon ecosystem contract

GEAR has **no Pokémon acquisition method, party, progression, XP, items or Poké rewards**. Helper Pokémon may appear as visual-only tool icons, headers or restrained reactions. The Ranger-style capture minigame (section 7, not built) would be entertainment only. See `../FEATURES/POKEMON_ECOSYSTEM.md`.

---

## Testing reference

GEAR domain calculations, unit conversion, input validation, provider/device failure paths, Compose semantics and complete user workflows must be covered under [`../ARCHITECTURE/TEST_STRATEGY.md`](../ARCHITECTURE/TEST_STRATEGY.md).
