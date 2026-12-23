package app.pokeplan.world.story

import app.pokeplan.world.WorldLayer
import app.pokeplan.world.story.Expression.*

internal object JohtoChapters {
    private val buddy = buddyCharacter()
    private val marin = npc("marin", "Marin", 183)
    private val amp = npc("amp", "Elder Amp", 181)
    private val xatu = npc("xatu", "Xatu", 178)
    private val slowpoke = npc("slowpoke", "Slowpoke", 79)
    private val unown = npc("unown", "Unown", 201)
    private val houndoom = npc("houndoom", "Houndoom", 229)
    private val lugia = npc("big_lugia", "Lugia", 249)
    private val hooh = npc("big_hooh", "Ho-Oh", 250)
    private val suicune = npc("big_suicune", "Suicune", 245)
    private val raikou = npc("big_raikou", "Raikou", 243)
    private val entei = npc("big_entei", "Entei", 244)
    private val slowking = npc("slowking", "Slowking", 199)

    fun all(): List<StoryEpisode> = listOf(c1(), c2(), c3(), c4(), c5())

    private fun c1() = StoryEpisode(WorldLayer.JOHTO, 1, "New Bark Town", listOf(
        dialogue("johto-1-bark", "New Bark Town", "meadow", listOf(buddy, marin)) {
            narr("The wind off New Bark Town smells of the sea and, more specifically, of somebody's breakfast.")
            say("marin", "Hello! Hello! I'm Marin! Welcome to New Bark! It's small, but everything in it is a little bit the best.", HAPPY)
            say(BUDDY, "We came in on the morning wind. It smelled of your breakfast, so we followed it.", NORMAL)
            say("marin", "Oh, good! Then you'll stay for the tales! Gran tells the best ones. The old tales say the sky and the sea keep each other in balance.", HAPPY)
            say("marin", "Pokémon forget those tales. But the towers remember.", NORMAL)
            say(BUDDY, "Towers can remember?", SURPRISED)
            say("marin", "Mine does. I tell it things. It never interrupts.", HAPPY)
            hop("marin")
            say(BUDDY, "Then we'll visit your towers. Starting with the one that doesn't interrupt.", DETERMINED)
            narr("Marin bounces ahead on her round tail. Every third bounce she remembers to say something about a rock.")
        },
        dungeon("johto-1-sprout", "Sprout Tower", "sprout-tower", listOf(buddy, marin, xatu)) {
            enter(BUDDY, 3.5f, 2.8f)
            enter("marin", 2.0f, 3.2f)
            narr("Sprout Tower sways gently on its great pillar, and so do the sages, row on row of Bellsprout nodding in time. It is very hard not to nod too.")
            nod(BUDDY)
            say("marin", "Listen. The tower hums in time with the wind.", HAPPY)
            say(BUDDY, "It feels alive.", SURPRISED)
            whisper("marin", "Don't say it so loud. It gets proud.", HAPPY)
            narr("At the hall's end, a tall green Pokémon stands before an old carving, absolutely still. It has not blinked since the team arrived. Possibly since last week.")
            show("xatu", 8.8f, 2.4f, Facing.LEFT)
            say(BUDDY, "Are you watching the carving?", NORMAL)
            say("xatu", "I am watching what it remembers.", NORMAL)
            say(BUDDY, "Can stone remember?", SURPRISED)
            say("xatu", "Stone remembers longer than we do. Pokémon simply forget.", NORMAL)
            say("marin", "That's what I said! Almost exactly!", HAPPY)
            say("xatu", "You said it yesterday. You will say it again tomorrow.{pause} I enjoy it every time.", HAPPY)
            say("xatu", "The old tower has begun to stir. Something that was buried is moving again.", WORRIED)
            say(BUDDY, "Buried where?", WORRIED)
            say("xatu", "Where a fire once fell. I cannot see more. Time is thin there, like cloth held up to a lamp.", NORMAL)
            say("marin", "Come on. Ilex Forest is next, and then Violet City's elder. He knows everything. He also naps a lot.", NORMAL)
            say("xatu", "Mind the third step on the way down. It is loose. You will find it.", NORMAL)
            narr("On the way down, {buddy} finds the loose third step exactly as promised, and says a word the sages pretend not to hear.")
        },
    ))

    private fun c2() = StoryEpisode(WorldLayer.JOHTO, 2, "Old Stories", listOf(
        dialogue("johto-2-elder", "The elder's tale", "city", listOf(buddy, amp)) {
            narr("In Violet City, the elder keeps a lamp lit through the night. He is the lamp. It is the tip of his tail, and it hums a little when he is thinking.")
            say("amp", "Little sparks! Come in, come in. Mind the tea. It is hot. It is always hot. I have never managed to make it any other way.", HAPPY)
            say(BUDDY, "Marin says you know the old stories.", NORMAL)
            say("amp", "I know the ends of a great many. The middles go missing.{pause} Age.", NORMAL)
            say("amp", "Long ago two towers stood: one for the sea, one for the sky. One of them burned.", NORMAL)
            say("amp", "A fire swept through and the sky tower fell. Three beasts rose from the ashes.", SURPRISED)
            say("amp", "Everyone remembers that fire differently. The Entei say it was a gift. The Raticate say it was a Tuesday.", HAPPY)
            say(BUDDY, "And the balance was lost?", WORRIED)
            say("amp", "Lost, but not broken. Someone must find it again.", HAPPY)
            say(BUDDY, "We are only visitors, Elder.", NORMAL)
            say("amp", "Visitors see the cracks the neighbours stopped noticing. That is all a mender is.", HAPPY)
            narr("He presses a biscuit into {player}'s paw. It is faintly warm, from the tail. 'For the dark,' he says. 'Take the road through Union Cave.'")
        },
        dungeon("johto-2-union", "Union Cave", "union-cave", listOf(buddy, marin)) {
            enter(BUDDY, 3.0f, 2.8f)
            enter("marin", 1.8f, 3.2f)
            narr("In Union Cave, drips echo like footsteps. Twice, {buddy} turns round to see who is behind them. Twice, nobody is. Once, it is a Zubat looking embarrassed.")
            say("marin", "The elder says the old paths pass through here. Hello! HELLO!", HAPPY)
            narr("The cave answers: hello... hello... hello... in a slightly smaller voice each time.")
            say("marin", "It's so polite.", JOYOUS)
            emote(BUDDY, "?")
            say(BUDDY, "Carvings on the wall. Wings and waves.", SURPRISED)
            say("marin", "Wings and waves... Oh. Oh! That's Gran's tale! It's on the WALL!", SURPRISED)
            say(BUDDY, "Somebody carved it before the sky tower fell.", NORMAL)
            say("marin", "Somebody who thought nobody could ever forget.", SAD)
            narr("Marin runs a paw along the waves, gently, the way you would touch something asleep.")
            say("marin", "So if the tale is right, the other tower is the tall one. At the end of everything.{pause} I'm not scared of heights, you know.", NORMAL)
            say("marin", "I just like to have a lot of floor.", WORRIED)
            say(BUDDY, "I'll be right behind you. Tail-touching close.", HAPPY)
            choice("What do you say?", "Stay close, Marin." to "johto-close", "Lead the way, Marin." to "johto-lead")
            branch("johto-close") {
                say("marin", "Tail-touching close. I'm writing it down. In my head. In ink, in my head.", HAPPY)
            }
            branch("johto-lead") {
                say("marin", "Me first? ...Me first. I'll go first. Slowly. With a great deal of floor.", HAPPY)
            }
        },
    ))

    private fun c3() = StoryEpisode(WorldLayer.JOHTO, 3, "Echoes of Alph", listOf(
        dungeon("johto-3-alph", "The Ruins of Alph", "ruins-of-alph", listOf(buddy, marin, unown)) {
            enter(BUDDY, 3.0f, 2.8f)
            enter("marin", 1.8f, 3.2f)
            narr("Carved stone fills the Ruins of Alph. Strange marks float in the air like letters that have lost their sentence.")
            say("marin", "Gran says you can read the whole wall if you stand on one foot.", HAPPY)
            say(BUDDY, "Is that true?", NORMAL)
            hop("marin")
            say("marin", "Not so far. ...Ow. Wall.", WORRIED)
            show("unown", 8.0f, 2.0f, Facing.LEFT)
            say("unown", "...!... ...?...", SURPRISED)
            narr("The marks drift into a cluster, rearrange into a different cluster, and wait. It is exactly like being asked a question by a very shy crossword.")
            say("marin", "The Unown. They have a message but I cannot read it. Is that a Q? Q for quiet? Quick? Quince?", WORRIED)
            narr("{player} tilts their head. The Unown tilt with them, delighted. For a moment there is a game going. Then they stop, all together, and point at the floor.")
            say(BUDDY, "They are pointing down. Toward the Slowpoke Well.", DETERMINED)
            say("marin", "Down? I was hoping for up. Up has sky.", WORRIED)
            say(BUDDY, "Marin.", NORMAL)
            say("marin", "I know. I know. Down.", NORMAL)
            narr("The Unown spell one last shape in the air, a single wavy line, and scatter like startled birds.")
        },
        dialogue("johto-3-well", "The Slowpoke Well", "dampcave", listOf(buddy, slowpoke)) {
            narr("The Slowpoke Well is damp and echoing and entirely without hurry. A single Slowpoke sits by the water, looking at it, possibly since the last full moon.")
            say("slowpoke", "...Oh... hello... it is raining... no... it is not...", NORMAL)
            say(BUDDY, "Are you all right?", WORRIED)
            narr("The answer arrives a full breath later, so closely tied to the question it is almost a conversation.")
            say("slowpoke", "...Yes... I think... that was a question... Oh. Yes.", HAPPY)
            say("slowpoke", "...Something is off... the water is moving... the wrong way...", SURPRISED)
            say(BUDDY, "The wrong way?", SURPRISED)
            say("slowpoke", "...Yesterday... or maybe a long time ago... it went... up. It was very rude... of the water.", NORMAL)
            narr("The ripples drift lazily across the pool. Then, against all sense, they climb the wall in a neat line and slide back down.")
            say(BUDDY, "...Okay. That is definitely not normal.", WORRIED)
            say("slowpoke", "...I told the others... they said 'Slowpoke, it's only Wednesday'... It was not Wednesday...", SAD)
            say(BUDDY, "Thank you. We'll find out why.", HAPPY)
            say("slowpoke", "...Oh... you're welcome... I'll remember that... in a bit.", HAPPY)
        },
        stage("johto-3-lake", "The quiet lake", "spring", listOf(buddy, slowking, suicune)) {
            show(BUDDY, 2.0f, 4.2f)
            show("slowking", 4.0f, 3.6f, Facing.RIGHT)
            narr("Above the well lies a lake with no wind on it. Ripples cross it anyway. A Slowking watches them, very much awake for a relative of Slowpoke.")
            say("slowking", "My cousin told you about the water. Slowly, I expect. It is right.", NORMAL)
            show("big_suicune", 8.4f, 4.4f, Facing.LEFT); flash(); cry("big_suicune")
            narr("Across the lake something blue and silver stands on the water, not in it.")
            say("big_suicune", "The water remembers the tower before it burned.", NORMAL)
            say(BUDDY, "Wait! Where do we go?", SURPRISED)
            say("big_suicune", "Where the fire was. Then follow the path beneath the waves.", NORMAL)
            hide("big_suicune")
            say("slowking", "Do not chase. The beasts are not angry with one another. They answer different wounds in the land.", NORMAL)
            say(BUDDY, "Can they be brought together?", WORRIED)
            say("slowking", "Perhaps. But not by running after them.", HAPPY)
        },
    ))

    private fun c4() = StoryEpisode(WorldLayer.JOHTO, 4, "The Burned Tower", listOf(
        dungeon("johto-4-burned", "The Burned Tower", "burned-tower", listOf(buddy, marin, houndoom)) {
            enter(BUDDY, 3.0f, 2.8f)
            enter("marin", 1.8f, 3.2f)
            narr("Charred beams, dark ash, and an uneasy heat. Marin is steaming, very slightly, and insists it is only her mood.")
            say("marin", "Everything's fine. I've decided I'm a very dry Marill today.", WORRIED)
            show("houndoom", 9.0f, 2.5f, Facing.LEFT)
            say("houndoom", "This place is mine. Turn back, small ones.", ANGRY)
            whisper("marin", "What a magnificent set of horns.", HAPPY)
            say("houndoom", "...I polish them.{pause} Daily. Turn back.", NORMAL)
            say(BUDDY, "We are only listening. The fire remembers something.", DETERMINED)
            narr("For a long moment the only sound is a beam ticking as it cools.")
            say("houndoom", "...Then listen. I was here the night it burned. Three of them stood up out of the ash. They did not look at me. They were not the same after.", NORMAL)
            say(BUDDY, "Raikou, Entei and Suicune?", SURPRISED)
            say("houndoom", "I do not say names. Names make things come back.{pause} Under the floor lies the old well of the beasts.", NORMAL)
            hide("houndoom")
            narr("Where Houndoom stood, three old sets of prints lead down into the ash. One path is wet. One is scorched. One still gives off sparks.")
            say(BUDDY, "Down again.", NORMAL)
            say("marin", "Everything wise is down. I'm starting to take it personally.", WORRIED)
        },
        cinematic("johto-4-beasts", "The three who returned", "volcanocave", listOf(buddy, raikou, entei, suicune), dungeonId = "burned-tower") {
            show(BUDDY, 5.0f, 5.2f)
            narr("Under the floor, ash shifts and smoke parts. Three shapes are standing where the prints end.")
            show("big_entei", 2.2f, 4.4f, Facing.RIGHT); shake(500); cry("big_entei")
            show("big_raikou", 7.8f, 4.4f, Facing.LEFT); flash(); cry("big_raikou")
            show("big_suicune", 5.0f, 2.8f, Facing.DOWN); cry("big_suicune")
            say("big_entei", "Do not come closer.", ANGRY)
            say("big_raikou", "The tower has not forgotten its fire.", ANGRY)
            say("big_suicune", "Nor has the world.", NORMAL)
            say(BUDDY, "We aren't here to disturb you.", WORRIED)
            say("big_suicune", "Then find out why the water runs warm and the wind carries ash.", NORMAL)
            narr("The three leap apart, one trail of sparks, one of embers, one of clear water. The wet one leads to the sea.")
        },
        cinematic("johto-4-lugia", "The guardian of the sea", "beach", listOf(buddy, lugia), dungeonId = "whirl-islands") {
            show(BUDDY, 2.0f, 4.6f)
            narr("In the deepest cave of the Whirl Islands, the water parts slowly, as if something very large were being careful not to splash.")
            show("big_lugia", 7.0f, 5.2f, Facing.LEFT); flash(); shake(600); cry("big_lugia"); sound("STORY_WIND_HIGH")
            think(BUDDY, "It's so big. Why does it feel so gentle?")
            say("big_lugia", "You have walked through fire and ash. The sea knows your name.", NORMAL)
            say(BUDDY, "Hello. Sorry. We didn't mean to wake you.", WORRIED)
            say("big_lugia", "I was not asleep. I was listening. It is mostly what I do now.", SAD)
            say(BUDDY, "The beasts say the land is wounded. The tower fell, and nothing has been the same.", WORRIED)
            say("big_lugia", "The sea and the sky do not command one another. They answer one another.", NORMAL)
            say("big_lugia", "A promise was broken when the tower fell. I have waited a long time for an answer.", SAD)
            say(BUDDY, "Then we'll carry it for you. Tell us what to say.", DETERMINED)
            say("big_lugia", "Then go to the Tin Tower. The one of the sky waits there.", NORMAL)
            say("big_lugia", "...You smell of the elder's biscuits. I have not had one in a hundred years. Do not tell anyone I mentioned it.", HAPPY)
            say(BUDDY, "Your secret's safe.", HAPPY)
        },
    ))

    private fun c5() = StoryEpisode(WorldLayer.JOHTO, 5, "The Rainbow Wings", listOf(
        dungeon("johto-5-ascent", "The Tin Tower", "tin-tower", listOf(buddy, marin)) {
            enter(BUDDY, 3.5f, 2.8f)
            enter("marin", 2.0f, 3.2f)
            narr("The Tin Tower rises in tier after tier of bells. Every one is silent. Every one looks as if it is thinking about it.")
            say("marin", "The elder said nobody has reached the top in ever so long.", WORRIED)
            say("marin", "Which is a very nice round number. And I'm fine. It's falling I mind. Heights are only the run-up.", WORRIED)
            say(BUDDY, "Then we'll be the first. And I'm right behind you. Tail-touching close.", DETERMINED)
            narr("The first bell rings by itself as {player} passes. Then a second. By the sixth floor it is a slow, round tune, and Marin has stopped looking down.")
            say("marin", "That's my bedtime song. The one Gran sings. How does it know?", SURPRISED)
            say(BUDDY, "Maybe it's the one tune everyone knows and nobody remembers learning.", HAPPY)
            shake(400)
            narr("The tower shivers once from top to bottom, like something stretching after a very long sleep.")
            say("marin", "That wasn't me. That was the tower. I was holding very still.", WORRIED)
            say(BUDDY, "It wasn't.", HAPPY)
            narr("Marin takes a breath, then another, and puts one paw on the next stair. And the next.")
            branch("johto-close") {
                say("marin", "Is the tail still touching?", WORRIED)
                say(BUDDY, "Touching.", HAPPY)
            }
            branch("johto-lead") {
                say("marin", "I'm going first. I said it in Union Cave, so it counts.", DETERMINED)
            }
        },
        cinematic("johto-5-hooh", "Rainbow Wings", "mountain", listOf(buddy, hooh, suicune), dungeonId = "tin-tower") {
            show(BUDDY, 2.0f, 4.6f)
            narr("At the top of the tower, the clouds part, and every bell rings at once, as though they had been holding it in.")
            show("big_hooh", 7.0f, 4.0f, Facing.LEFT); flash(); shake(600); cry("big_hooh"); sound("STORY_HUMMING")
            say("big_hooh", "Sea and sky, fire and ash, they have been apart too long.", NORMAL)
            say(BUDDY, "Lugia sent us. It listens every day. It is still waiting for you to answer.", WORRIED)
            narr("Ho-Oh does not move. Light slides slowly down each feather and does not settle.")
            say("big_hooh", "A promise cannot be repaired by pretending nothing was lost.", SAD)
            show("big_suicune", 4.2f, 5.2f, Facing.RIGHT); cry("big_suicune")
            say("big_suicune", "Then let the loss be remembered. And let the world go on.", NORMAL)
            say(BUDDY, "We brought what was lost. Marin's tale. The elder's biscuits. Lugia's message. It isn't much.", DETERMINED)
            say("big_hooh", "...It is more than I have been given in a hundred years.", NORMAL)
            tone(Tint.DAWN)
            say("big_hooh", "The sky will answer the sea again. Not as it was. As it can be.", HAPPY)
            say("big_hooh", "Then I will fly over the sea tomorrow. Tell it to look up.", HAPPY)
            narr("A rainbow, thin and then not thin, lays itself across Johto from the tower to the sea.")
            flash()
            tone(Tint.NONE)
        },
        dialogue("johto-5-home", "Back in New Bark", "meadow", listOf(buddy, marin)) {
            narr("New Bark Town, the next morning. Somebody has hung a bell on every windowsill, and they are all ringing very slightly, as if still deciding.")
            say("marin", "Gran heard the Tin Tower from here! She said, 'That's the sky saying sorry.' Then she made soup.", JOYOUS)
            say(BUDDY, "Was she right?", NORMAL)
            say("marin", "She's very rarely wrong about soup.{pause} And the sky. Mostly soup.", HAPPY)
            say("marin", "The elder sent biscuits. Warm ones. And a note that says 'well done' and then forty lines about tea.", HAPPY)
            say(BUDDY, "Do you think the sea would like one?", NORMAL)
            say("marin", "Who wouldn't?", JOYOUS)
            narr("At the shore, {buddy} sets a biscuit on a flat rock for the sea to find. It is gone before they have finished waving.")
        },
    ))
}
