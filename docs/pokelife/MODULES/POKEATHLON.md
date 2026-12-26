# Pokéathlon (WORLD, Johto)

The Johto region game (owner, 26 December 2026), after HeartGold and SoulSilver. Opened from the map. This file wins over the Pokéathlon rows in `REGION_GAMES.md` and `WORLD.md`. Numbers are *(tune)*. Built in slices: festival screens with the five first events (built), five more events, the campaign, the long goal. Screens approved by picture: `../DRAWINGS/pokeathlon.png`; courts are the HeartGold ones.

## Festival (a session, 3 to 5 minutes)

- Pick a course and a team of three, then play the course's three events back to back. One festival runs at a time. It is saved between events and can be left and resumed. A festival whose athlete has left the collection ends with no pay.
- **Energy:** the athlete playing spends it; all three get back a quarter after each event.
- **Stars:** one to five for each Pokémon from the course's stat. A berry eaten at the start adds one for the festival and is spent.
- **Score:** each athlete scores each event from stars, level and how well it was played. The team's festival score is the average of its three event totals; an athlete's is the average of its own.
- **Medals and pay:** an athlete earns bronze, silver or gold at 200, 300 and 380. The team's first 600, 900 and 1,140 on a course pay 400, 800 and 1,600. Medals earned before festivals existed stay.
- **Let them do it** scores every event from stats and level alone, so the games are never required.
- **Practice** plays one event: no pay, no berry, no medal, no record.

## Courses and events

| Course (stat) | Full line-up | Until the new events open |
|---|---|---|
| Speed (Speed) | Hurdle Dash, Pennant Capture, Relay Run | Hurdle Dash, Lamp Jump, Relay Run |
| Power (Attack) | Block Smash, Circle Push, Goal Roll | Block Smash, Relay Run, Hurdle Dash |
| Skill (Special Attack) | Snow Throw, Goal Roll, Pennant Capture | Snow Throw, Lamp Jump, Hurdle Dash |
| Stamina (HP) | Ring Drop, Relay Run, Block Smash | Snow Throw, Relay Run, Block Smash |
| Jump (Special Defense) | Lamp Jump, Disc Catch, Hurdle Dash | Lamp Jump, Snow Throw, Hurdle Dash |

Every event starts with 3, 2, 1, lasts 30 to 40 seconds, gets harder as it goes, asks for one real choice and shows the rivals and your place. A tired athlete plays worse. Rules in `world-core` `AthlonGames.kt`.

| Event | How it plays | The choice |
|---|---|---|
| Hurdle Dash (32 s) | Jump just before each hurdle; a trip slows you | Sprint reaches more hurdles and costs energy; who runs |
| Relay Run (36 s) | The runner tires while the others rest | Pass inside the marked stretch for a burst, outside it you stumble; who is next |
| Block Smash (30 s) | A steady beat raises the multiplier to 3; every eighth block is gold and counts double | Who holds the hammer |
| Snow Throw (32 s) | Tap a rival to throw; the ball takes a moment to land | Step aside from incoming snowballs: a hit dazes and takes a point |
| Lamp Jump (30 s) | Hold to crouch, let go to jump to one of three heights | Which lamps to take; two lit at one height score four |

## Rivals

Six teams with fixed line-ups and a fixed strength on each course; three meet you in a festival. A score moves by up to 40 either way in each event.

| Team | Speed | Power | Skill | Stamina | Jump |
|---|---:|---:|---:|---:|---:|
| Persian | 860 | 640 | 760 | 580 | 720 |
| Pidgeot | 780 | 600 | 660 | 700 | 880 |
| Azumarill | 560 | 870 | 620 | 800 | 640 |
| Ledian | 660 | 560 | 850 | 620 | 780 |
| Furret | 740 | 700 | 720 | 720 | 700 |
| Raticate | 700 | 780 | 560 | 860 | 580 |

## Records

The last team is remembered and a strongest team can be picked in one tap. The best score is kept for every course and event.

## Campaign (later slice)

- The five new events open one at a time as team medals are earned.
- **Aprijuice:** apricorns from the Bag raise one Pokémon's stars on one course: 4 for a star, 2 stars at most, kept for good.
- One weather or crowd rule per festival.

## Long goal (later slice)

A species medal book with one-time Poké at 10, 25 and 50 species. The Champion's relay opens with gold on all five courses; winning it brings Celebi, once, as a second way to meet it.
