# Contests (Hoenn)

Each awarded rank or festival adds berries, a Nature Mint and a vitamin of choice at Kecleon's.

Opened from Hoenn on the WORLD map. The player's own Pokémon play in Cool, Beauty, Cute, Smart and Tough. This file wins over `REGION_GAMES.md`. Numbers are *(tune)*.

## Backstage

- Any Pokémon in the collection can enter. The picker is a grid of faces with how many moves suit. It opens with last time's Pokémon first, sorts by fit, level or name, and narrows by type or name.
- **Contest set:** up to four moves per Pokémon and contest, from the moves it can learn (`Moveset.learnable`). It never changes the moves used in battles. Without a set, its battle moves are used. **Best set** picks one.

## Pokéblocks and condition

- **Condition** is 0 to 5 per Pokémon and contest. It never drops.
- A **Pokéblock** takes 3 berries of the contest's flavour from the bag: spicy Cool, dry Beauty, sweet Cute, bitter Smart, sour Tough.
- **Blend it yourself** on Emerald's Berry Blender: tap as the wheel's point meets your arrow. Three hits in a row make a perfect block, 2 condition. A miss ends the blend with 1.
- **Let it blend** gives 1. With Reduce motion it is the only way.
- Leaving before the block is made costs no berries. At 5 no more can be made.

## The show

The rules are Emerald's, with the game's own move data. **Every move has a contest kind, hearts, a jam, an effect and its combos,** and none of these come from its battle type. **A Pokémon's level never counts:** it only decides which moves can be learned (owner's play test, 28 December 2026: contests were always lost and the choice of move did not matter).

- **Appeal round:** 1 heart each, plus the player's condition in that contest. A rival gets 0 to 4 for its own condition in the game.
- **Five turns.** All four appeal each turn, in the order of their hearts, the highest first. Ties are drawn by chance. The order is shown before the player picks.
- **Hearts:** the move's own hearts, plus 1 for each star.
- **Crowd, 0 to 5, shared by all four:** a move of the contest's kind adds 1 to the meter and 1 heart. The two kinds next to it do nothing, and the two others take 1 from the meter: Cool, Beauty, Cute, Smart and Tough stand in a ring. The move that fills the meter gets 6 hearts and empties it.
- **Combo:** a starter move, then one of its followers on the next turn, counts the follower's hearts twice. The starter works only if it was not jammed out of the judge's eye and not repeated.
- **Repeat:** the same move again loses 2 hearts, then 3, then 4, and the crowd gives nothing for it.
- **Jam:** some moves take hearts from those who appealed before them this turn, so a high place is a risk. Some moves protect their user.
- **Stars, up to 3:** some moves add one. A star stays for the show unless another Pokémon takes it.
- **Resting:** a few strong moves cost the next turn, or all later ones. Then the player only watches.
- **Nervous:** a few moves can stop those who come after them this turn.
- With no moves a Pokémon uses Struggle.

Before the pick each move shows its hearts and jam as they would count now, and a short note. Luck and what the others will do are not in that number.

**Move data:** Emerald's own table for its 354 moves, the later games' table for 386 newer ones, and for the 179 moves made after the last contests a rule by type, strength and effect. `docs/decisions/tools.md` has the sources and the rule.

## The stage

Each contest is played on its own stage from Emerald's five contest halls. The three rivals stand at the back and the player's Pokémon in front. After each pick the screen becomes Emerald's appeal screen: the performer large on the left, its scoreboard rows on the right and its message box below. The four act in the order of the turn: the attack animation, a move effect of the move's battle type and the hearts it earned. The box names the move and what it did, and the rows show a star or the hearts lost to a jam as they happen. A tap skips. With Reduce motion nothing moves and the totals change at once.

## Rivals

Three of Emerald's own 96 contest rivals, with the game's Pokémon, nicknames, trainers and four moves, from those the game enters at that rank and contest. No two of one species, and never the player's species if there is another.

A rival looks for its best move, or picks one of its four by chance. It picks by chance always at Normal, 85% of the time at Great, 70% at Ultra and 60% at Master.

The most hearts wins; a tie goes to the player.

| Wins at level 20, best set, no Pokéblocks | Normal | Great | Ultra | Master |
|---|---|---|---|---|
| Picks the best shown move | 76% | 69% | 60% | 46% |
| Picks by chance | 49% | 33% | 23% | 20% |
| Picks well, full condition | 88% | 84% | 68% | 71% |

Measured with 400 Pokémon. `ContestsTest` holds the order of these numbers, not their exact values.

## Saving

The show is saved after every turn and can be resumed or given up. Giving up costs nothing. Starting another show replaces it. A show saved under the older rules (before December 2026) cannot go on and is dropped; ribbons already won stay.

## Ribbons

Normal, Great, Ultra and Master in each contest, **won by each Pokémon** in order. A Pokémon's ribbon pays 100 Poké a rank. The player's first ribbon of each rank also pays 200, 400, 600 or 1,000 Poké, and Master a Rare Candy. A Master ribbon is the second way to meet Meloetta.

## Grand Festival

- Opens with the player's Master ribbon in three contests.
- One Pokémon plays three shows in a row in the season's three contests. Hearts add up, and the most wins. Season 1 is Cool, Beauty, Cute; each season starts one contest later.
- The rivals are Master rivals and play well: only one move in five is picked by chance. Each season after the first gives each of them 2 more hearts in each show, up to 10.
- The player starts each season. A season stays open until it is won.
- The first win of seasons 1 to 5 pays 600, 800, 1,000, 1,200 and 1,500 Poké. Later seasons are for the record.
- No ribbon is given.

## Ribbon case and hall of winners

The ribbon case shows all 20 ribbons, won or not, and each Pokémon's ribbons. The hall of winners keeps the last 40 won shows and festivals, with the Pokémon's name and look, even after it is transferred.

## Sounds

One sound for each act, the biggest news first. An act without news is the Pokémon's cry.

| Moment | Sound | Clip |
|---|---|---|
| Picking a move, starting | The quiet menu beep | - |
| The crowd meter is filled | Applause | Emerald's own for this moment, `se_m_encore2` |
| Combo | A good mark | What Emerald's judge gives a combo, `se_success` |
| It jams another | A hit | The default hit |
| It earns a star | A star | Emerald's own for this moment, `se_exp_max` |
| Repeated or too nervous | Puzzled | The buddy's puzzled mark |
| The crowd is bored | Sad | The buddy's sad mark |
| Won, lost | A jingle each | Sky's job done, Emerald's bored crowd `mus_too_bad` |
| Berry Blender: a hit | A good mark | Emerald's own for a good hit, `se_success` |
| Berry Blender: a perfect block, any other block | A fanfare, a short one | Rescue Team's level up and item clips |

The five Emerald ones were picked by the owner by ear on 28 December 2026, out of three for each moment.
