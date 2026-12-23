package app.pokeplan.world.story

import app.pokeplan.world.WorldLayer
import app.pokeplan.world.story.Expression.*

internal object SinnohChapters {
    private val buddy = buddyCharacter()
    private val pip = npc("pip", "Pip", 393)
    private val stunky = npc("stunky", "Stunky", 434)
    private val skuntank = npc("skuntank", "Skuntank", 435)
    private val gible = npc("gible", "Gible", 443)
    private val shinx = npc("shinx", "Shinx", 403)
    private val uxie = npc("uxie", "Uxie", 480)
    private val mesprit = npc("mesprit", "Mesprit", 481)
    private val azelf = npc("azelf", "Azelf", 482)
    private val dialga = npc("big_dialga", "Dialga", 483)
    private val palkia = npc("big_palkia", "Palkia", 484)
    private val giratina = npc("big_giratina", "Giratina", 487)

    fun all(): List<StoryEpisode> = listOf(c1(), c2(), c3(), c4(), c5())

    private fun c1() = StoryEpisode(WorldLayer.SINNOH, 1, "Twinleaf Town", listOf(
        dialogue("sinnoh-1-twinleaf", "Twinleaf Town", "meadow", listOf(buddy, pip)) {
            narr("Snow slides off the roofs of Twinleaf Town in long, noisy drips. The forests and mines are quiet, and the sky feels strange.")
            say("pip", "I am Pip! Official guide. I know the way to Eterna Forest and the Oreburgh Mine.", HAPPY)
            say(BUDDY, "Official? Who made you official?", SURPRISED)
            say("pip", "I did. With a sign. The sign is in my bag. It is slightly wet.", NORMAL)
            narr("Pip stands very straight in the slush. The tip of its beak is turning blue, and it would sooner melt than mention it.")
            say(BUDDY, "Are you cold?", WORRIED)
            say("pip", "I am dignified. It looks similar.", NORMAL)
            say("pip", "Rule one of guiding: always know the way. Rule two: never say when you do not.", NORMAL)
            say(BUDDY, "...Do you know the way?", NORMAL)
            say("pip", "Rule two.", HAPPY)
            hop("pip")
            say("pip", "Have you noticed the clouds? They hang still, like paint.", WORRIED)
            narr("{buddy} looks up, and then at {player}. Nothing up there has moved since they arrived. Not a single edge.")
            say(BUDDY, "Clouds do not stand still. Not even on a good day.", WORRIED)
            say("pip", "Here. Winter berry. I only brought one. I will hold the other half. It is the half I already bit.", HAPPY)
            say(BUDDY, "I will eat it on the way. Show me where the clouds stopped.", DETERMINED)
        },
        dungeon("sinnoh-1-forest", "Eterna Forest", "eterna-forest", listOf(buddy, pip, shinx)) {
            enter(BUDDY, 3.5f, 2.8f)
            enter("pip", 2.0f, 3.2f)
            narr("Eterna Forest is quiet. Even the Kricketot have stopped. The leaves hesitate to fall. One hangs a flipper's width above the ground, as if it has forgotten how.")
            say("pip", "I have never heard it so silent. Usually there are Kricketot sawing away in the dark. It sounds like a Kricketune with a cold. I miss it.", WORRIED)
            narr("Pip pokes the hanging leaf with a flipper. It drifts down, slowly, the way a thought comes back.")
            say("pip", "...I did not like that. I want that written down. I did not like that.", SURPRISED)
            say(BUDDY, "Noted.", HAPPY)
            show("shinx", 8.8f, 2.6f, Facing.LEFT)
            say("shinx", "I ran this path yesterday. It was half this long.", WORRIED)
            say("shinx", "And the pond moved. I know it did. It was on my left, and I like it on my left.", WORRIED)
            say(BUDDY, "Maybe the forest is changing.", NORMAL)
            say("shinx", "Forests don't move. {pause}Do they?", SURPRISED)
            exit("shinx", 2.6f)
            emote(BUDDY, "?")
            say(BUDDY, "Tracks. Deep, heavy ones, in a perfectly straight line. Wild Pokémon do not walk in straight lines.", SURPRISED)
            say("pip", "Rule three of guiding: never follow a line that is too neat.", NORMAL)
            say(BUDDY, "We are following it anyway, aren't we.", NORMAL)
            say("pip", "...Rule four is that rule three has exceptions.", NORMAL)
            narr("Far off, something hums. Low and steady, like a kettle that never boils.")
        },
    ))

    private fun c2() = StoryEpisode(WorldLayer.SINNOH, 2, "Whispers of Creation", listOf(
        dungeon("sinnoh-2-cave", "Wayward Cave", "wayward-cave", listOf(buddy, pip, gible)) {
            enter(BUDDY, 3.0f, 2.8f)
            enter("pip", 1.8f, 3.2f)
            narr("In Wayward Cave, old carvings of three great figures cover the walls. The air smells of cold stone and, faintly, of somebody's lunch.")
            show("gible", 9.0f, 2.8f, Facing.LEFT)
            say("gible", "Rawr! Oh, hello. Sorry. I am only a little Gible.", HAPPY)
            say(BUDDY, "Are you eating the wall?", SURPRISED)
            say("gible", "I am licking it. For minerals. Grandma says it is good for fins.", HAPPY)
            hop("gible")
            say("pip", "These carvings show three creators: time, space and a shadow behind them.", NORMAL)
            say(BUDDY, "Three creators who made the world.", SURPRISED)
            say("gible", "Grandma says the third one hides where nobody can see.", NORMAL)
            say("gible", "Grandma also says never go near the cold spots in the cave. She means the thin winds. I think.", WORRIED)
            narr("Pip glances at a cold spot near its feet, edges away from it, and pretends it was always going that way.")
            say("pip", "I am not afraid of cold spots. I am keeping a respectful distance.", NORMAL)
            say("gible", "That is what Grandma says too!", JOYOUS)
            say("gible", "If you meet a big Gabite, that is her. Please do not tell her I was talking to strangers.", WORRIED)
            hide("gible")
        },
        dialogue("sinnoh-2-story", "The old tale", "dampcave", listOf(buddy, pip)) {
            narr("They rest in a hollow out of the wind. Pip has drawn three circles in the dust with a flipper, and is plainly enjoying being asked.")
            say("pip", "Time made the days. Space made the places. And the third kept everything in balance.", NORMAL)
            say(BUDDY, "What was the third one like?", NORMAL)
            say("pip", "...I do not like the third part. At home, I skip it. Nobody notices.", SAD)
            say(BUDDY, "Why skip it?", WORRIED)
            say("pip", "Because of the shadow. The tale goes quiet there, and quiet is not the same as safe.", WORRIED)
            say(BUDDY, "And if one of them is disturbed?", WORRIED)
            say("pip", "Then the world frays at its edges.", WORRIED)
            narr("The circles in the dust do not look so friendly now. A thin wind slides through the hollow and ruffles Pip's crest.")
            say("pip", "...Hiding is not the same as being bad, though. I hide in my flipper when I am embarrassed. I am not bad.", NORMAL)
            say(BUDDY, "You are the least bad guide I have ever had.", HAPPY)
            say("pip", "I am the only guide you have ever had.", HAPPY)
            say(BUDDY, "And the best.", HAPPY)
            nod("pip")
        },
    ))

    private fun c3() = StoryEpisode(WorldLayer.SINNOH, 3, "Team Galactic", listOf(
        dungeon("sinnoh-3-chateau", "Old Chateau", "old-chateau", listOf(buddy, pip, stunky)) {
            enter(BUDDY, 3.0f, 2.8f)
            enter("pip", 1.8f, 3.2f)
            narr("The Old Chateau is all dust and tall silence. Teacups sit on a table set for guests who never came.")
            narr("In the hall, a Pokémon in a bright blue uniform peers into a glowing machine.")
            show("stunky", 10.0f, 2.5f, Facing.LEFT)
            walk("stunky", 7.5f to 2.5f)
            say("stunky", "Stop! Do not come closer! The machine is delicate. Also I am wearing perfume.", SURPRISED)
            say("pip", "That is not perfume.", NORMAL)
            say("stunky", "It is called Cosmic Blue. Everyone says I smell, and I say I smell like a new world.", ANGRY)
            say("stunky", "Team Galactic is making a new world, one without spirit or feeling!", ANGRY)
            say("pip", "Without feeling? That sounds terrible.", WORRIED)
            say("stunky", "That is the point. Nobody gets hurt if nobody feels. The boss said.", NORMAL)
            narr("Stunky stops, and its nose twitches as if it has just thought of something.")
            say("stunky", "...I would miss lunch, though. Is lunch a feeling?", WORRIED)
            say(BUDDY, "Lunch is a very big feeling.", HAPPY)
            say("stunky", "I do not have time for this. The old creators will be our tools. Step aside.", NORMAL)
            say(BUDDY, "Do you feel nothing right now? Truly nothing?", WORRIED)
            say("stunky", "...My paws are cold. Does that count?", SAD)
            say("pip", "Cold paws count.", NORMAL)
            exit("stunky", 2.5f)
        },
        dungeon("sinnoh-3-island", "Iron Island", "iron-island", listOf(buddy, pip, skuntank)) {
            enter(BUDDY, 3.0f, 2.8f)
            enter("pip", 1.8f, 3.2f)
            narr("Iron Island rings with the clang of machines, steady as a heartbeat nobody asked for. A commander waits on the landing, tail plume brushed into a perfect curve.")
            show("skuntank", 9.5f, 2.6f, Facing.LEFT)
            say("skuntank", "Visitors. Good. Please wipe your feet. This is a clean operation.", NORMAL)
            say("pip", "Clean? Your whole team smells like a bog!", ANGRY)
            say("skuntank", "A fragrance. Regulation.", NORMAL)
            say("skuntank", "The machines are ready. Even three creators will not stop us.", NORMAL)
            say(BUDDY, "We will, Commander.", DETERMINED)
            narr("Skuntank is quiet a moment. The clang of the machines keeps its rhythm, and the plume does not so much as shake.")
            say("skuntank", "Feelings are noise, little ones. I used to hear all of them, all of the time. It was exhausting.", SAD)
            say("skuntank", "A quiet world would be a kindness.", NORMAL)
            say(BUDDY, "Quiet and empty are not the same thing.", NORMAL)
            say("skuntank", "...Perhaps. Do tell the creators it was nothing personal.", NORMAL)
            hide("skuntank")
        },
        cinematic("sinnoh-3-lakes", "The three lakes", "spring", listOf(buddy, azelf, mesprit, uxie)) {
            show(BUDDY, 5.0f, 5.2f)
            narr("On the way back they pass a lake that is far too still. A blue light rises from the middle of it, then a pink one, then a gold one.")
            show("azelf", 3.0f, 3.2f, Facing.RIGHT); flash(); cry("azelf")
            show("mesprit", 5.0f, 2.4f, Facing.DOWN); cry("mesprit")
            show("uxie", 7.0f, 3.2f, Facing.LEFT); cry("uxie")
            say("azelf", "You should not be here.", ANGRY)
            say(BUDDY, "Team Galactic is trying to reach you.", WORRIED)
            say("uxie", "They seek knowledge without understanding.", NORMAL)
            say("mesprit", "They seek power without feeling.", SAD)
            say("azelf", "And they will not stop.", ANGRY)
            say(BUDDY, "Then neither will we.", DETERMINED)
            say("azelf", "...Good. Climb, then. The mountain is where this goes.", NORMAL)
            flash(); shake(500)
            narr("The three lights flare and are gone. The lake trembles long after.")
        },
        dialogue("sinnoh-3-rest", "Cold paws", "beach", listOf(buddy, pip)) {
            narr("On the ferry home from Iron Island the wind is cold and clean, and the sea slaps the hull in a slow beat. Pip has been silent for an unusually long time.")
            say("pip", "That Skuntank said feelings are noise.", NORMAL)
            say(BUDDY, "I heard.", NORMAL)
            say("pip", "I have a lot of feelings. Mostly I keep them in my flippers. It gets crowded.", SAD)
            say(BUDDY, "Then we are a loud team.", HAPPY)
            say("pip", "...I think I like loud.", HAPPY)
            narr("Pip leans against {buddy}'s side, in a perfectly dignified way, and does not shiver. It vibrates. With dignity.")
        },
    ))

    private fun c4() = StoryEpisode(WorldLayer.SINNOH, 4, "The Peak of Mt. Coronet", listOf(
        dungeon("sinnoh-4-climb", "Up Mt. Coronet", "mt-coronet", listOf(buddy, pip)) {
            enter(BUDDY, 3.5f, 2.8f)
            enter("pip", 2.0f, 3.2f)
            narr("The slopes of Mt. Coronet are steeper than anything so far. Clouds crowd the peak.")
            narr("Ahead of them, Pip's own footprints are filling with snow that has not fallen yet.")
            say("pip", "My ears pop. And everything looks bent, like through water.", SURPRISED)
            say("pip", "My ears pop. And everything looks bent... did I just say that?", SURPRISED)
            shake(500)
            say(BUDDY, "Twice. Time and space tremble up there. We are close.", DETERMINED)
            narr("The wind is bitter. {buddy} quietly steps upwind of Pip. Pip pretends not to notice, and edges closer.")
            say("pip", "I am not sheltering. I am walking at an angle.", NORMAL)
            say(BUDDY, "Of course.", HAPPY)
        },
        dialogue("sinnoh-4-camp", "A ledge in the wind", "mountain", listOf(buddy, pip)) {
            narr("They stop on a ledge out of the worst of the wind. Below, the clouds roll like slow water, and the light has gone the colour of weak tea.")
            say("pip", "I have to confess something. Please do not tell anyone.", WORRIED)
            say(BUDDY, "We are the only ones for a mile.", NORMAL)
            say("pip", "I am breaking rule two. I do not know the way up. Nobody does. I just kept saying I did.", SAD)
            say(BUDDY, "I know.", HAPPY)
            say("pip", "...You knew?", SURPRISED)
            say(BUDDY, "You walked the whole way with your map upside down.", HAPPY)
            say("pip", "I was testing you.", NORMAL)
            say(BUDDY, "We will learn it together. That is how everyone learns a mountain.", NORMAL)
            narr("Pip says nothing. It turns the map the right way up, very slowly, as if it had been planned. Then it holds out the half-berry from Twinleaf.")
            say("pip", "Half is yours. I have decided I do not mind about the bite.", HAPPY)
            choice("What do you say?", "Thank you, guide." to "sinnoh-thanks", "Which half has the bite?" to "sinnoh-bite")
            branch("sinnoh-thanks") {
                say("pip", "Guide. ...You may call me that. Officially. Soon. I am writing it on the sign.", JOYOUS)
            }
            branch("sinnoh-bite") {
                say("pip", "The half in your paw. ...Do not eat the edge. It is a very proud edge.", HAPPY)
            }
        },
        cinematic("sinnoh-4-dialga", "Time itself", "mountain", listOf(buddy, dialga), dungeonId = "mt-coronet") {
            show(BUDDY, 2.0f, 4.8f)
            narr("At the summit, the air shimmers. Snowflakes drift upward and a breath you let out comes back to you a moment before you made it.")
            show("big_dialga", 7.0f, 4.8f, Facing.LEFT); flash(); shake(700); cry("big_dialga"); sound("STORY_TEMPORAL")
            say("big_dialga", "Those who bend time will find it bends back.", NORMAL)
            say("big_dialga", "I have been hurried by many. It never helps.", NORMAL)
            say(BUDDY, "We want to stop them, not to command you.", DETERMINED)
            wait(800)
            say("big_dialga", "...Few have said it that way round.", NORMAL)
            say("big_dialga", "Then go to the Spear Pillar, small ones, and do not be late.", NORMAL)
            say(BUDDY, "How late is late?", WORRIED)
            say("big_dialga", "For me, never. For you, soon.", NORMAL)
            say("big_dialga", "I have seen you arrive. That is all I will say. Do not make me a liar.", HAPPY)
        },
    ))

    private fun c5() = StoryEpisode(WorldLayer.SINNOH, 5, "The Distortion World", listOf(
        cinematic("sinnoh-5-pillar", "The Spear Pillar", "mountain", listOf(buddy, dialga, palkia), dungeonId = "spear-pillar") {
            show(BUDDY, 5.0f, 5.2f)
            narr("At the Spear Pillar the air smells of hot metal. Time and space are bound and caught in Team Galactic's machine.")
            show("big_dialga", 2.2f, 4.0f, Facing.RIGHT); shake(600); cry("big_dialga")
            show("big_palkia", 7.8f, 4.0f, Facing.LEFT); flash(); cry("big_palkia")
            say("big_dialga", "You are late.", NORMAL)
            say("big_palkia", "You are loud. I do not like being flat, and this cord is making me flat.", ANGRY)
            say(BUDDY, "Free them! The machine is tearing them apart!", SURPRISED)
            walk(BUDDY, 4.8f to 4.8f)
            say("big_palkia", "Small one. Left of the crystal. The cord.", WORRIED)
            say("big_dialga", "Hurry. Time is only a little late. It is not yet very late.", WORRIED)
            flash(); shake(800)
            narr("With a roar, both creators break free and the sky splits open.")
            say("big_dialga", "...Thank you. For being on time.", HAPPY)
            say("big_palkia", "The mountain is breaking. The edge of the world is coming open.", WORRIED)
        },
        cinematic("sinnoh-5-giratina", "The other side", "volcanocave", listOf(buddy, giratina), dungeonId = "distortion-world") {
            show(BUDDY, 2.0f, 4.8f)
            narr("Beyond the break lies a world turned inside out, where floors hang in the air and rivers run upward.")
            narr("A stone drifts past and bumps {buddy} on the head, politely.")
            show("big_giratina", 7.0f, 4.6f, Facing.LEFT); flash(); shake(700); cry("big_giratina")
            say("big_giratina", "Who steps into the world behind the world?", ANGRY)
            say(BUDDY, "Someone who wants to put it back. We did not mean to come here.", DETERMINED)
            say("big_giratina", "Few do. Do not touch that. It bites.", NORMAL)
            say(BUDDY, "...The stone?", SURPRISED)
            say("big_giratina", "The river.", NORMAL)
            narr("{buddy} looks at the river that runs upward. It is, in its own strange way, rather pretty.")
            say(BUDDY, "It is beautiful. In a way. All of it, turned over.", HAPPY)
            wait(800)
            say("big_giratina", "...Pretty. Hm. I will think about that for a few centuries.", NORMAL)
            say("big_giratina", "I was sent here. I did not choose the quiet. Do not mistake this for an invitation to wander.", SAD)
            say(BUDDY, "We will not. Cross our hearts.", NORMAL)
            say("big_giratina", "Then walk through it with me, and I will send you home.", HAPPY)
            flash()
            narr("Giratina's blessing stays with your team: Sinnoh's expeditions find treasure a little more often.")
        },
        dialogue("sinnoh-5-home", "Moving clouds", "meadow", listOf(buddy, pip)) {
            narr("Twinleaf Town again, and the snow has gone to bright puddles. Far above, a single cloud slides slowly across the sky, as clouds do.")
            say("pip", "It is moving. {buddy}, look, it is moving!", JOYOUS)
            say(BUDDY, "Everything is moving.", HAPPY)
            say("pip", "I have so many things I could say right now, and none of them is a rule.", HAPPY)
            branch("sinnoh-thanks") {
                say("pip", "You called me guide first, on the ledge. I have kept it. It is in the sign.", HAPPY)
            }
            branch("sinnoh-bite") {
                say("pip", "I still say the bite was in the left half. You may argue. I will win.", HAPPY)
            }
            say("pip", "Rule three of guiding: bring the one who says 'we will learn it together'.", NORMAL)
            say(BUDDY, "I thought rule three was about neat lines.", NORMAL)
            say("pip", "I have changed it. I am the guide. I get to.", HAPPY)
            hop("pip")
            narr("The sign in Pip's bag has dried at last. It reads OFFICIAL GUIDE, in careful letters, a little crooked at the end.")
        },
    ))
}
