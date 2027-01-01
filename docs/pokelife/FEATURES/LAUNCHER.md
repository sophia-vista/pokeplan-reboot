# Launcher, widgets and quick tiles

## Purpose

The launcher is an optional Android home screen: a small living Pokémon town with the phone's apps, widgets and PokéLife a tap away. It should feel like arriving in a place, and still work as a fast, dependable home screen.

This file also owns the home-screen widgets PokéLife offers to any launcher, the side panel, quick tiles and gestures.

The launcher is not a WORLD settlement, a second task list or finance screen, a background game, or a requirement for using PokéLife.

## Rules

### What always holds

1. **Phone first.** No walking, animation or Pokémon ever stands between the player and an app, a call or a setting.
2. **Optional.** The player picks the home app through Android and can go back at any time. PokéLife never sets itself as default and works fully without the launcher.
3. **It owns its layout and nothing else.** Tasks, money, health, Pokémon, party, buddy and reminders belong to their modules. An action goes through the owning module, which decides whether it pays.
4. **It works offline**, without an account.
5. **Quiet.** No needy pets, speech bubbles, scores or chores. The town never asks for a response.
6. **Private by default.** Diary text, health details and amounts of money are not shown unless the player asks for them. No private text in logs.
7. **It never plays with the save.** Resetting the launcher deletes no app, Pokémon or record.
8. **Nothing runs when it cannot be seen.** Animation and sound stop when the launcher is hidden or the screen is off. No background service for the town.
9. **Uncluttered.** No dock that cannot be removed, no dashboard of cards, no permanent labels on scenery.
10. **Other apps are equal.** PokéLife gives itself no advantage in the app list. One exception (owner, 1 January 2027): the PokéLife Suite section at the top of All apps, which the player can fold or turn off.

### The town

**Scene**

- Home pages form one continuous scene. Moving between pages moves along it.
- The player picks the scene: a whole picture, a Mystery Dungeon floor, or a real game town. A new launcher starts on the town square of the games (Pokémon Square). A launcher saved before this keeps its own scene.
- Night and weather are for looks. They never touch rewards, deadlines or progress. Weather can follow the forecast, follow the Guardian of the day, or be fixed.
- Real game art only, at whole-number scale, with no smoothing (`ASSETS_AND_AUDIO.md`).

**Who walks there**

- Only Pokémon the player owns, in this order: the buddy, one Guardian, favourites, then others. Hiding or rotating one changes nothing about it.
- One Guardian at a time, however many there are: the buddy if it is one, otherwise a new one each day. It stands more than it walks, stays out of meetings, and others are startled by it now and then.
- There is no "launcher party". Module parties and WORLD teams are not merged into one.
- At most 24 Pokémon. A new launcher starts with 8.

**How they behave**

- They walk, rest, sleep, graze, look about and meet, using only the games' own animations and emotes. What each does next is never scripted.
- Species matter: Water types swim, Flying types cross water, Ghosts sometimes pass through walls, some species are always asleep, rooted, slow, fast, timid, clumsy or in disguise.
- A tap gives a short reaction without words. A second action opens the profile or makes it the buddy.
- Now and then one chirps, quietly: only while Home is in sight, and never with Sound off, in a call, in Reduce motion or in battery saver.

**A dungeon floor**

- Rooms and corridors are laid out from the game's own tiles, across all pages as one floor. A new floor comes each day; **New floor layout** gives another.
- Floors are built as Red Rescue Team builds them: a grid of rooms and hallway points joined by a wandering path, extra hallways, merged and ragged rooms, water structures, rivers and lakes, and the game's floor shapes (standard, outer ring, crossroads, line, cross, beetle, outer rooms) where the floor is big enough. Every square of floor can be walked to.
- Each dungeon scene uses its own dungeon's settings from its game: rooms asked for, links, extra hallways, dead ends, shape, water and lakes. The day picks which of that dungeon's real floors is copied. A scene no dungeon uses takes the settings of the one that looks closest. Water in walls shows only on days whose real floor has it.
- Adapted for a screen: a Small or Medium floor is spread over all the pages, and extra hallways and lakes come in proportion to the floor's size; the grid follows the floor's size, islands keep a dry way in, and of a few floors the one that leaves most room clear of widgets is used. Tilesets without a full set of walls get no water in walls and no wall one square thick.
- Every dungeon view uses the same builder. Card strips and story scenes are one long room whose walking rows are always clear; Rescue Base fights are in one room.
- One Pokémon to a square. They walk round each other and swap places only when there is no other way. They do not see through walls, and nobody rests in a corridor or under a widget.
- Guardians arrive and leave by the stairs.
- **Traps are for show.** They follow the original game's timing, sound and pose. They stay hidden until stepped on, cost nothing, wear off by themselves, and do nothing under Reduce motion.

| Trap | What happens |
|---|---|
| Warp | Rises, and lands on another square |
| Spin | Body spin, then confused for 7 to 13 turns, walking any way |
| Slumber | Sleeps for 3 to 7 turns |
| Gust | Blown in a straight line, at most 10 squares, always towards an open square |
| Slow | Walks slowly for 7 to 9 turns |
| Trip | Falls over |
| Poison | Hurt pose and icon for 21 turns (the game's 127 is too long for a home screen) |
| Wonder Tile | A harmless twinkle. Always visible |

- **Finds:** three places a day, each with a 25% chance of a berry, a vitamin or a little Poké (`docs/economy.md`). A tap, or a Pokémon walking over it, picks it up. A new layout moves finds and never adds any. This is the only thing the launcher itself pays.

**A game town**

- Pokémon Square and three parts of Treasure Town. Pokémon walk only where the game's own map allows it.
- No stairs or traps. No parallax.
- **Finds:** the same three places a day as on a floor, shared between them, so the daily total is the same in every scene.
- If the map's walking data cannot be read, it stays a plain picture.

### How it looks

- The town fills the screen. The clock, date and next thing sit in a plain dark band at the top, and four apps in one at the bottom. The player can take either away.
- A widget is a plain dark band without a frame, flush with the screen edges. Look and feel can draw widgets as framed boxes instead, the earlier look; a launcher saved before the new look starts that way.
- No Pokémon stands under a band or a widget.
- **Launcher settings is a short menu of five pages:** Town; Home screen; Gestures; Weather and battery; All apps. Back on a page returns to the menu. Town and Home screen carry a live preview. Between them they hold: scene, number of Pokémon, movement (Still, Calm, Lively), weather, how dark the bands are or none, app names shown or not, icons normal or large, clock style (large, small, date only), and another scene by time of day (morning, afternoon, night). Town maps can have their own number of Pokémon (4, 8, 12 or 16).

### Home pages and widgets

- A grid of 4 columns, on 2 to 5 pages. Home and Today always stay. Pages can be added at either end; deleting one moves its widgets to the next page.
- Press and hold a widget to edit it: drag to move, corner to resize, X to remove (it asks first). Hold a widget at the edge to take it to the next page. Widgets in the way slide down and never jump pages.
- Every drag has buttons too: move, wider, narrower, taller, shorter. Under Reduce motion, moves snap.
- A widget is drawn for the space it really has: nothing clipped, no unexpected empty space.
- **The Calendar widget** sits in a dialogue box in Plan's orange. Arrows change the month, today is a white block and the picked day has an orange outline.
- **Dots in the Calendar widget** mark days with a timed event, a task, or an all-day entry that happens once. An all-day entry that repeats every day or week gives none; every weekday and every two weeks count as that too.
- **Widgets from other apps** keep their own look, their own size limits and their own setup screen. If its app goes away, the widget says so and can be removed; the rest of the layout stays.
- In edit mode, an Android widget that allows it has a **Set up** key that opens its own setup again. Leaving setup keeps the widget.
- A layout that is damaged in part loses only the damaged part.
- **Backups carry the launcher:** its town, apps, widgets, side panel and settings. A restore puts them back. A widget from another app comes back only if this phone still holds it.

### Finding and opening apps

- **All apps** is one page over the blurred town. Search and the categories stay at the top; below them come PokéLife Suite, Recently used and the installed apps. Search, categories, the Suite and Recently used sit on the same dark see-through panels as the side panel, in both palettes. The installed apps stand straight on the dimmed town.
- **List or grid:** the key beside "Installed apps" switches, and the choice is kept. List is the default, with letters to jump by in their own column spread down the right side of the installed apps. Touching them bends the letters around the finger and shows the picked one in a bubble; Reduce motion keeps the bubble and skips the bend. Grid shows the same letters and headings over tiles, four a row on a phone and up to seven on a wide screen. Search results are always a list.
- **PokéLife Suite** holds Notes, Calendar, Calculator, Currency and Camera with their own app icons. Tapping its heading folds it.
- **Recently used** shows up to four apps, newest first, counting only launches made from here. Hidden apps are left out.
- **Its settings** are Launcher settings, All apps, which the gear opens directly: each section on or off, and which apps the Suite shows. Turning on a hidden app there also unhides it.
- An app can be pinned, hidden, moved to another category, given a game icon, opened in App info, or uninstalled. There are no folders.
- Holding an app also lists up to 4 of its own shortcuts, while PokéLife is the home app.
- "Often used" counts only launches made from here. It uses no Android usage access.

### Side panel

A shelf that slides over the home page from the left. It holds shortcuts and small cards, and keeps no records except its own layout.

- **Opens** by a drag from the left edge, the small handle, or any gesture given that job. The handle can be hidden only while a gesture still opens the panel. **Closes** by a drag back, a tap outside, the close key or Back. It covers at most 82% of the width, up to 360 dp. The page behind never changes. No slide under Reduce motion.

| Part | Rule |
|---|---|
| Quick actions | Open the owning module on its form. They show no figures |
| Apps grid | One part holding up to 24 apps the player ticks, four a row. Its list is separate from the home screen pins |
| Apps | Any installed app. Maps, Translate, Browser and Wallet find the app of that kind, or show dimmed and say it is missing |
| Small tools | Use GEAR's own tools and saved rates. A timer started here is GEAR's timer |
| Cards | **MINT amounts and HEAL readings never appear.** "Today so far" counts tasks only |
| Module shortcuts | The app's locks still apply |
| Checklist | A PLAN list, shown only. Ticking happens in PLAN |
| Trip | A place, dates, currency, time zone and language the player types. No location, calendar or MINT data. Weather still follows the launcher's place |
| Link | Keeps only the link. **It never stores or reads the document** |
| Group | Up to 8 shortcuts |

- **Search** sits under the layout's name: typing shows matching apps in place of the parts. **Holding an app** opens the same options as in All apps, and from the grid also Remove from panel.
- **Parts to choose from.** Shortcuts: a quick action, an app, the apps grid, a module, favorite apps, often used apps, a group, a link. Tools: world clock (up to 4 places), currency, calculator, timer, stopwatch, dice and coin, units. Cards: date and time, next up, agenda, calendar, weather, today so far, checklist, buddy, battery, Focus now, trip.
- **The trip card** counts the days ("Starts in 3 days", "Day 2 of 10"). The currency and world clock parts can follow the trip.
- **Spacing:** each layout is Comfortable (the default) or Compact, set on the Layouts page. Compact only narrows the room above and below parts.
- Up to 8 layouts of up to 24 parts. Ready ones are copied, never edited in place. **Kept: Daily life (the default), Work, Travel, and an empty one.** Study and Gaming are dropped; a layout the player already made from them stays. The last layout cannot be deleted.
- A layout can be tied to weekdays and hours, past midnight too. A layout picked by hand holds until that window ends. Nothing switches by location, calendar or usage.
- A part shows always, only when it has something to say, or never. Removing one can be undone until the panel closes.
- The panel adds no permission, notification or background work.

**Look:** plain dark, no frames. The page behind stays visible beside it.

1. **The panel:** the layout's name and Edit at the top, then the search line. Then the quick actions as one row of icons, then each part as plain lines under a small heading.
2. **Edit:** one line for each part. Hold and drag to move it, tap it for its options. One key, Add a part.
3. **A part's options:** what it shows, when it shows, width, name, move up, move down, remove.
4. **Layouts:** a list with when each opens, Add a layout, and for the chosen one its name, schedule, copy and delete.

### Widgets on any home screen

These work with any launcher. They show what the module already knows, act through that module, and send the player to the right place.

- A widget never shows more than the player's privacy settings allow. The two MINT widgets follow **Hide amounts** and show only a line saying it is locked while MINT is locked.
- The **Today** widget lists what is due today as Home's agenda does: tasks, routines and chores. A locked or hidden module's records are left out.
- Ticking a task, a routine or a chore from a widget is the same as ticking it in the app.
- A module hidden under "Modules I use" keeps its widgets.

### Gestures

Any of these can be given any job, or none. A gesture must never be the only way to do something that matters.

| Gesture | Starts as |
|---|---|
| Swipe up | App list |
| Drag from the right edge | App list |
| Drag from the left edge | Side panel |
| Tap three times | Gather the Pokémon |
| Swipe down, double tap, two-finger swipes, press and hold | Nothing |

Jobs: app list, gather, PokéLife, Gear, launcher settings, widgets, side panel, edit the home screen, next page, pull down notifications. Swiping across moves between pages and can be switched off.

### Weather, battery and permissions

- **The forecast page** opens on the town under today's sky, with the temperature large, then the days as plain lines, when it was updated, and the place.
- The forecast uses a town the player types in, never the phone's location. It needs the network and falls back to the last forecast it had.
- Battery saver stands the Pokémon still, stops animation, and slows the clock (every 10 seconds) and forecast (every two hours). Automatic does this at 20% while not charging, or when Android's own saver is on.
- The launcher needs no runtime permission to work. A refused one never blocks it and is not asked for again and again.
- Reminders come only from the shared reminders engine (`../ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md`). The launcher never copies other apps' notifications. A now-playing widget, if the player grants it, may read only title and artist.

### When things go wrong

- **Safe mode:** a third crash within a minute opens a plain app list with **Copy crash log** and **Try again**. It opens no save and pays nothing. The log never holds names, amounts or module text.
- **The database cannot be opened:** the launcher shows a plain app list that says so, with **Try again**, and changes nothing. Reminders and widgets do nothing until it opens.
- No Pokémon or no buddy: the town stays, with a way to get one. Nothing is made up.
- A missing app, place or connection shows a plain line and keeps its spot.

### Accessibility

Everything can be done without gestures or the town. Controls have names and states for TalkBack, scenery does not. The text size setting, Reduce motion and touch targets of 48 dp hold here too. Sound is never the only signal.

## As built

Checked line by line at 0.389.0, and corrected where the code had moved on at 0.525.0.

Nothing here is a claim about how it runs on a real phone.

- **First home:** Pokémon Square, 8 Pokémon (or 16, 24), Calm movement, weather from the forecast, the clock band and the four-app band. A launcher saved before 0.416.0 keeps the Meadow or its own scene, its count and its widgets, with the two bands off.
- **The bands** are parts of the home page with an on and off switch each, not widgets on the grid.
- **Built-in widgets:** Date and time, Companion, Buddy, Shortcuts, Favorites, Often used, App buttons, Calendar, Agenda and tasks, Coming up, Forecast, and any Android widget.
- **Android widgets:** Today, Buddy, Focus, Care, Care mood, Countdown, Chores, World, Dates, Mint overview, Mint due. **Today** lists routines and chores beside tasks, ticked in place.
- **Quick tiles:** Add task, Focus, PokéLife Camera (`../MODULES/GEAR.md`). **App icon shortcuts,** which a Samsung routine can also open: add a task, a new note, start Focus, Care, party, check in, calm, add an expense, Heal.
- **Start Focus** starts a session at once with the last length, never Deep Focus, for no task. A session already running is left alone, nothing starts until the app is on screen, and reopening the app from Recents starts nothing. The quick tile only opens Focus. No shortcut records anything by itself.
- **Launcher settings** pages: Town, Home screen, Gestures, Weather and battery, All apps. Sound and the date and clock style are in the app's own settings.
- **Reset launcher settings** keeps pinned and hidden apps, categories, icons, launch counts, recent launches and the weather place. It resets the All apps layout and the side panel too.
- Battery saver has three choices: Off, Automatic, Always.
- On the **Buddy widget**, a tap pets the buddy; other keys give a berry or open its page.
- The old list layout is gone. A launcher saved with it opens on the grid with the same widgets.
- The forecast page names each day by its date and says when an old forecast was fetched.
- Android's "Remove animations" stills the launcher as Reduce motion does.
- Phones stay upright; tablets turn.
- Trap and weather details still borrowed or missing: Sky art for some effects, the sandstorm animation, a gradual change of weather, the hurt pose seen from behind.

## Decided, not built

| What | Backlog |
|---|---|
| One **Buddy** widget in place of Companion and Buddy | REP-313 |

## Ideas

- More towns (Sharpedo Bluff and others) and scenes.
- Pokémon playing together, following, hiding or gathering at landmarks.
- An extension most often bends "it owns its layout and nothing else", "private by default" or "traps are for show". Say which.
