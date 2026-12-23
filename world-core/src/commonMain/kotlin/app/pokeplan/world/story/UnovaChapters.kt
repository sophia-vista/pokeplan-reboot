package app.pokeplan.world.story

import app.pokeplan.world.WorldLayer
import app.pokeplan.world.story.Expression.*

internal object UnovaChapters {
    private val buddy = buddyCharacter()
    private val osh = npc("osh", "Osh", 501)
    private val n = npc("n", "N", 571)
    private val sewaddle = npc("sewaddle", "Sewaddle", 540)
    private val yamask = npc("yamask", "Yamask", 562)
    private val purrloin = npc("purrloin", "Purrloin", 509)
    private val liepard = npc("liepard", "Liepard", 510)
    private val reshiram = npc("big_reshiram", "Reshiram", 643)
    private val zekrom = npc("big_zekrom", "Zekrom", 644)
    private val kyurem = npc("big_kyurem", "Kyurem", 646)

    fun all(): List<StoryEpisode> = listOf(c1(), c2(), c3(), c4(), c5())

    private fun c1() = StoryEpisode(WorldLayer.UNOVA, 1, "Nuvema Town", listOf(
        dialogue("unova-1-nuvema", "Nuvema Town", "meadow", listOf(buddy, osh)) {
            narr("Wind turns the little windmills along the bridges of Nuvema Town. The square smells of river water and fresh paint, and grey posters flutter on every railing.")
            narr("FREE YOURSELF, they say. Under each one a small crowd is arguing, and nobody is buying bread.")
            say("osh", "Greetings! I am Osh! Osh of Nuvema, third bridge from the bakery, scalchop polished daily!", HAPPY)
            hop("osh")
            say("osh", "I know every path through Pinwheel Forest and Wellspring Cave. There are, ah... {pause}seven. Or eight. The bridges move.", NORMAL)
            say(BUDDY, "You counted on your paws. Twice.", HAPPY)
            say("osh", "I like to be sure. It is a quality in a guide.", NORMAL)
            narr("A poster comes loose and blows across the grass. Osh catches it, reads it, and frowns.")
            say("osh", "'No teams, no bosses, no promises.' Last week the baker's Patrat stopped sharing a cart with her sister. A grey knight called sharing a chain.", WORRIED)
            say("osh", "I think a bond can be heavy. {pause}But nothing else has ever lifted me, either.", NORMAL)
            say("osh", "Something is making the forest Pokémon go quiet. I want to know what, before somebody else decides for them.", WORRIED)
            say(BUDDY, "Then we will see for ourselves.", DETERMINED)
            narr("Osh breaks his bread roll in two, studies both halves for a long time, and gives you the one with more crust.")
            say("osh", "Take it. A guide who walks hungry shortens the wrong path.", HAPPY)
        },
        dungeon("unova-1-forest", "Pinwheel Forest", "pinwheel-forest", listOf(buddy, osh, sewaddle)) {
            enter(BUDDY, 3.5f, 2.8f)
            enter("osh", 2.0f, 3.2f)
            narr("Pinwheel Forest is rope bridges and rustling leaves. Every plank creaks hello, but no Pokémon does.")
            shakeHead("osh")
            say("osh", "Strange. They usually come to say hello. By now a Sewaddle should have dropped on my head.", WORRIED)
            emote(BUDDY, "?")
            narr("A small green shape hangs from a leaf, very still, the way a Pokémon is still when it hopes you have not noticed.")
            show("sewaddle", 8.5f, 2.4f, Facing.LEFT)
            hop("sewaddle")
            whisper("sewaddle", "Are they gone? The grey ones?", WORRIED)
            say("osh", "Only us. We are very ordinary.", NORMAL)
            say("sewaddle", "They told me I am free. They said it so loudly. Free to do what? I was already sewing leaves. I like sewing leaves.", SAD)
            say(BUDDY, "Sewing sounds like a good thing to be free for.", HAPPY)
            together { walk("osh", 4.4f to 3.2f); walk(BUDDY, 5.6f to 2.8f) }
            say("sewaddle", "I chose it before they came! {pause}Does it still count?", WORRIED)
            say(BUDDY, "It counts most.", HAPPY)
            say("sewaddle", "They all marched deeper in, in a line, and nobody laughed. Even the Woobat stopped. Woobat always laughs.", SAD)
            hide("sewaddle")
            walk(BUDDY, 8.0f to 2.6f)
            narr("The leaf folds around the Sewaddle again, gently, like a door shut by someone not sure it is safe to ask you in.")
            say(BUDDY, "Tracks. Small, neat, all the same size, all pointing deeper in.", SURPRISED)
            say("osh", "And a grey thread on that branch. Too clean to be bark.", SURPRISED)
        },
        stage("unova-1-rest", "Bridge at dusk", "meadow", listOf(buddy, osh)) {
            show(BUDDY, 3.6f, 3.4f)
            show("osh", 6.4f, 3.4f, Facing.LEFT)
            tone(Tint.DUSK)
            narr("They stop on a wide rope bridge as the light goes gold. Osh takes his scalchop off and polishes it with great ceremony.")
            pose("osh")
            say("osh", "This is Scal. We have been through a great deal together.", HAPPY)
            say(BUDDY, "You named your shell.", SURPRISED)
            say("osh", "Everyone names something. I talk to it every night. It has heard all my worst ideas and kept every one of them.", NORMAL)
            say("osh", "And it has never once told me to be free of it.", NORMAL)
            narr("The bridge sways. From somewhere below the leaves comes a small, off-key hum. Someone has gone back to sewing, and nobody mentions it.")
            together { walk("osh", 5.4f to 3.4f); walk(BUDDY, 4.2f to 3.4f) }
        },
    ))

    private fun c2() = StoryEpisode(WorldLayer.UNOVA, 2, "Truth and Ideals", listOf(
        dungeon("unova-2-castle", "Relic Castle", "relic-castle", listOf(buddy, osh, yamask)) {
            enter(BUDDY, 3.0f, 2.8f)
            enter("osh", 1.8f, 3.2f)
            narr("Sand pours through the halls of Relic Castle like water that forgot how to be wet. Murals of two great dragons peel from the walls.")
            tone(Tint.DUSK)
            say("osh", "I do not like this place. The quiet is gritty.", WORRIED)
            narr("Osh walks very close behind {buddy}. He says he is guarding the rear.")
            walk("osh", 2.4f to 2.9f)
            say(BUDDY, "You can walk next to me, you know.", HAPPY)
            say("osh", "I am guarding the rear. From the middle. It is a tactic.", NORMAL)
            show("yamask", 9.0f, 2.8f, Facing.LEFT)
            say("yamask", "Oh. Visitors. I would offer tea, but I cannot remember where I put the cup. Or if there was a cup.", NORMAL)
            emote("osh", "!")
            hop("osh")
            say("osh", "You were behind that mural the whole time!", SURPRISED)
            say("yamask", "Most of the time. The rest of the time, I forget.", NORMAL)
            tone(Tint.DREAM)
            say("yamask", "I remember the face on my mask. It belonged to someone who loved a dragon.", SAD)
            say("yamask", "I cannot remember their name. {pause}I keep the mask anyway. It would be rude to put it down.", SAD)
            say("osh", "These murals show one dragon of truth and one of ideals. The white one burns, and the black one thunders.", NORMAL)
            say(BUDDY, "A dragon for each kind of hero.", SURPRISED)
            say("yamask", "In the picture they are back to back. Close enough to touch. Not touching. I have always thought that was the sad part.", SAD)
            say("yamask", "If you find a cup upstairs, it is mine. Probably.", NORMAL)
            hide("yamask")
            tone(Tint.NONE)
        },
        dialogue("unova-2-wheel", "The wheel in Nimbasa", "city", listOf(buddy, n)) {
            narr("Nimbasa is all bright signs and noise. Osh has run off after a cone stall, and above the square a big wheel turns very slowly.")
            say("n", "You came. I counted. Everyone else walks past the wheel and looks at their paws. You looked up.", HAPPY)
            say("n", "I am N. I hear what Pokémon feel under their words. Yours is... busy. {pause}Warm, and busy, and a little afraid.", NORMAL)
            emote(BUDDY, "!")
            say(BUDDY, "You can hear that?", SURPRISED)
            say("n", "Anyone can, if they stop talking. Nobody stops talking.", NORMAL)
            say("n", "I like the wheel. It goes round, everyone gets the same view, and it brings you back to where you started. I like things that come back.", HAPPY)
            say(BUDDY, "The ones in grey say Pokémon should be free of every bond. They say it in your name.", WORRIED)
            say("n", "I gave them the words. {pause}I heard so many Pokémon crying in places where one gives orders and the smallest obeys. I wanted nobody to obey.", SAD)
            say(BUDDY, "Not every team is like that.", DETERMINED)
            say("n", "No. {pause}I would like to believe that. Show me. The white dragon will not answer me, and I keep asking.", NORMAL)
            say("n", "Goodbye, loud heart. The wheel is turning again. It is the longest I can stay near anyone.", HAPPY)
        },
        dialogue("unova-2-story", "The old legend", "dampcave", listOf(buddy, osh)) {
            narr("Osh comes back with two cones and a guilty look. One of them has clearly been negotiated with.")
            say("osh", "My grandmother told it this way. Long ago one dragon split in two, because two brothers could not agree.", NORMAL)
            say(BUDDY, "And when the brothers agreed?", WORRIED)
            say("osh", "Then the dragon was whole again. The legend does not say what came after.", WORRIED)
            say(BUDDY, "I met someone at the wheel, Osh. He listens like you do.", SURPRISED)
            say("osh", "The King? They say he never speaks to anyone.", SURPRISED)
            say(BUDDY, "He spoke for a whole turn of the wheel.", HAPPY)
            narr("Osh looks at his scalchop for a while. Then he swaps the dripping cone for the dry one without a word.")
            say("osh", "Then you have been spoken to by more than the whole grey army. Eat before it melts.", HAPPY)
        },
    ))

    private fun c3() = StoryEpisode(WorldLayer.UNOVA, 3, "Team Plasma", listOf(
        dungeon("unova-3-cave", "Chargestone Cave", "chargestone-cave", listOf(buddy, osh, purrloin)) {
            enter(BUDDY, 3.0f, 2.8f)
            enter("osh", 1.8f, 3.2f)
            narr("Floating stones hum with charge in Chargestone Cave, and every whisker stands on end. A small knight in a grey robe waits in the way. The robe is far too long.")
            show("purrloin", 10.0f, 2.5f, Facing.LEFT)
            walk("purrloin", 7.5f to 2.5f)
            emote("osh", "?")
            narr("She steps on her own hem, and recovers with great dignity.")
            say("purrloin", "Halt! Team Plasma sets Pokémon free from every boss and every order!", ANGRY)
            walk("osh", 4.4f to 2.7f)
            say("osh", "Free? Nobody here is being kept against their will. Would you like a cone? You have walked a long way in that robe.", WORRIED)
            say("purrloin", "Team Plasma does not accept gifts. Gifts are bonds. Bonds are... {pause}What flavour?", NORMAL)
            say("osh", "Pecha.", HAPPY)
            say("purrloin", "...I will hold it. Only hold it. To free it from you.", NORMAL)
            say(BUDDY, "Careful. You're holding it. That is a bond.", HAPPY)
            nod(BUDDY)
            hop("purrloin")
            shout("purrloin", "It is a TEMPORARY hold!", ANGRY)
            say("purrloin", "Pokémon belong to themselves. Step aside.", NORMAL)
            whisper("purrloin", "...Nobody ever handed me one before. I always had to take them.", SAD)
            exit("purrloin", 2.5f)
        },
        stage("unova-3-camp", "Foot of the mountain", "mountain", listOf(buddy, osh)) {
            show(BUDDY, 3.6f, 3.4f)
            show("osh", 6.4f, 3.4f, Facing.LEFT)
            tone(Tint.NIGHT)
            narr("Night comes early at the foot of Twist Mountain. They share a small fire, and Osh holds his paws to it for far longer than they need.")
            say("osh", "I did not tell you something. My first expedition team broke up when I was small. Nobody quarrelled. They just went their own ways, one by one.", NORMAL)
            say(BUDDY, "That sounds lonely.", SAD)
            say("osh", "It was quiet. Sometimes I think the grey knights have a point. If nobody is tied to anyone, nobody can be left.", WORRIED)
            say(BUDDY, "And other times?", NORMAL)
            say("osh", "Other times I think I would have liked to be tied. Just a little. Loosely. With a bow.", HAPPY)
            narr("{buddy} shuffles a little closer to the fire, which happens to be a little closer to Osh.")
            walk(BUDDY, 5.2f to 3.4f)
            say("osh", "...That is a very good bow.", JOYOUS)
            choice("What do you say?", "Tie it tight." to "unova-tight", "Keep it loose." to "unova-loose")
            branch("unova-tight") {
                say("osh", "Tight. Yes. I will practise my knots. Scal will hold the end.", JOYOUS)
                hop("osh")
            }
            branch("unova-loose") {
                say("osh", "Loose. So either of us can breathe. That is a sensible bow.", HAPPY)
                nod("osh")
            }
        },
        dungeon("unova-3-mountain", "Twist Mountain", "twist-mountain", listOf(buddy, osh, liepard)) {
            enter(BUDDY, 3.0f, 2.8f)
            enter("osh", 1.8f, 3.2f)
            narr("Twist Mountain is cold and dark, its tunnels twisted like a dropped ribbon. A sage in a long robe watches from a ledge, grooming one paw very slowly.")
            show("liepard", 9.5f, 2.6f, Facing.LEFT)
            walk("liepard", 8.2f to 2.6f)
            say("liepard", "Welcome, dears. Mind the ice. It is the only thing here that is not on my side.", NORMAL)
            say("liepard", "Our king will open the way to a new Unova. A Unova where no one carries anyone else. Doesn't that sound restful?", NORMAL)
            say("osh", "It sounds like a very large, empty room.", WORRIED)
            say("liepard", "Quiet rooms are so easy to keep, little otter. A king who hears every heart is a precious thing. Very useful. I look after him.", NORMAL)
            walk(BUDDY, 5.0f to 2.8f)
            say(BUDDY, "Does he know you call him useful?", DETERMINED)
            narr("The paw stops grooming. Only for a moment.")
            say("liepard", "He knows everything he needs to.", NORMAL)
            say(BUDDY, "A world where nobody chooses a friend is no world at all.", DETERMINED)
            hide("liepard")
            narr("Her purr lingers in the tunnel after she has gone. It sounds very pleased with itself.")
        },
    ))

    private fun c4() = StoryEpisode(WorldLayer.UNOVA, 4, "The Dragonspiral Tower", listOf(
        dungeon("unova-4-climb", "Up the Dragonspiral Tower", "dragonspiral-tower", listOf(buddy, osh)) {
            enter(BUDDY, 3.5f, 2.8f)
            enter("osh", 2.0f, 3.2f)
            narr("The Dragonspiral Tower winds up into the clouds. Every step shakes dust from the old stone, and the wind hums through the cracks.")
            say("osh", "My fur stands on end. Something big is waking up. Also, I have lost count of the stairs. Again.", SURPRISED)
            breathe("osh")
            say(BUDDY, "Four hundred and twelve.", HAPPY)
            say("osh", "You counted?", SURPRISED)
            say(BUDDY, "No. You looked so worried that I wanted to say a number.", HAPPY)
            say("osh", "...Four hundred and twelve. Yes. I felt that too.", JOYOUS)
            say(BUDDY, "The white dragon of truth. It is up there.", DETERMINED)
            shake(500)
            narr("Near the top, the old carvings say only one may climb the last flight at a time.")
            say("osh", "Then I will sit on the bottom step and keep it warm for you.", NORMAL)
            walk("osh", 1.0f to 3.4f)
            say(BUDDY, "Keep a cone for me.", HAPPY)
        },
        dialogue("unova-4-vigil", "The last landing", "mountain", listOf(buddy, n)) {
            narr("On the last landing the wind is so loud it feels like silence. A Zoroark sits on the top step with his paws tucked under him.")
            say("n", "I climb up here every year, on the day I was found. I ask the white one whether I am right.", NORMAL)
            say("n", "It never answers. I think I hold the question the wrong way round.", SAD)
            say(BUDDY, "Maybe it only answers when you are not sure yet.", NORMAL)
            say("n", "I am never sure. {pause}That is the thing I cannot say to the grey ones. They need me to be sure.", SAD)
            say(BUDDY, "I'm not sure either. I brought my knees anyway.", HAPPY)
            say("n", "...That is a very strange sentence. I will keep it.", HAPPY)
            say("n", "Go in first. Tell me what it says. I will be at the castle. I will count the clouds until you come.", NORMAL)
        },
        cinematic("unova-4-reshiram", "The dragon of truth", "mountain", listOf(buddy, reshiram), dungeonId = "dragonspiral-tower") {
            show(BUDDY, 2.0f, 4.8f)
            narr("At the top, the air burns white. The roof of the tower opens to the sky, and it smells of warm stone and singed pine.")
            show("big_reshiram", 7.0f, 4.8f, Facing.LEFT); flash(); shake(700); cry("big_reshiram")
            say("big_reshiram", "Truth is a flame. It warms those who tend it and burns those who hide it.", NORMAL)
            say(BUDDY, "We came to see the truth, not to hide it.", DETERMINED)
            say("big_reshiram", "Then say one true thing. And do not make it a pretty one.", NORMAL)
            walk(BUDDY, 3.6f to 4.8f); tone(Tint.DAWN)
            say(BUDDY, "I am scared. I climbed up anyway. {pause}And my knees are doing something I would rather not describe.", WORRIED)
            narr("The great white head tilts. A very small, very hot puff of air comes out of its nose. It might be a laugh.")
            say("big_reshiram", "Good. That one did not burn you.", HAPPY)
            say("big_reshiram", "The one in the castle was told a great deal in a very kind voice. Be gentle with him. He has not been asked a real question in years.", NORMAL)
            narr("Far below, a small otter on the bottom step is sitting very straight, keeping it warm.")
        },
    ))

    private fun c5() = StoryEpisode(WorldLayer.UNOVA, 5, "The Giant Chasm", listOf(
        dialogue("unova-5-king", "The king's hall", "dampcave", listOf(buddy, n)) {
            narr("N's Castle is all stairs and echoes. In the great hall, a Zoroark stands in front of a wall of old carvings, and he does not turn round.")
            say("n", "The white one would not answer me. It answered you.", SAD)
            say("n", "I can hear every Pokémon in this castle. All of them ask to be free. All of them stay. Why would anyone stay?", WORRIED)
            say(BUDDY, "Because there is a snack on the table and a friend in the next room?", HAPPY)
            emote("n", "?")
            say("n", "A friend in the next room. {pause}I did not think of that. I did not have one.", SAD)
            say(BUDDY, "You have one loud heart on your side now. That is a start.", HAPPY)
            say("n", "Liepard says the two dragons will pick a side, and whoever they pick decides for everyone.", NORMAL)
            say(BUDDY, "Does it have to be a fight?", NORMAL)
            narr("N turns round at last. His eyes are very wide and very tired.")
            say("n", "Nobody has ever asked me that.", SURPRISED)
        },
        cinematic("unova-5-castle", "N's Castle", "mountain", listOf(buddy, zekrom), dungeonId = "n-castle") {
            show(BUDDY, 5.0f, 5.2f)
            narr("In N's Castle, a black dragon rises from the floor, crackling with lightning, and the walls of the castle fall away.")
            tone(Tint.STORM)
            show("big_zekrom", 7.8f, 4.0f, Facing.LEFT); flash(); shake(800); cry("big_zekrom")
            say("big_zekrom", "Hm. Another one. Everyone brings me a dream, and every dream arrives out of breath.", NORMAL)
            say("big_zekrom", "Ideals are a storm. They strike where the sky is clearest.", NORMAL)
            say(BUDDY, "Then strike with us, not against us!", DETERMINED)
            say("big_zekrom", "...With. {pause}That is new. I will try it. Stand back. I do not know my own strength.", SURPRISED)
            say("big_zekrom", "...No, I do know it. I like it.", HAPPY)
            flash(); shake(600)
            narr("The storm bows to your team, and the sky above Unova clears.")
            tone(Tint.NONE)
            narr("Behind the broken wall a Zoroark is laughing, very quietly, for the first time in years. A grey-robed Liepard leaves by a window, tail high, still grooming.")
        },
        cinematic("unova-5-kyurem", "The frozen chasm", "icecave", listOf(buddy, osh, kyurem), dungeonId = "giant-chasm") {
            show(BUDDY, 2.6f, 4.8f); show("osh", 1.2f, 5.0f)
            narr("Past the castle lies the Giant Chasm, a crater of ice where the third dragon was left behind. Osh's teeth are chattering in time with the wind.")
            tone(Tint.NIGHT)
            show("big_kyurem", 7.0f, 4.6f, Facing.LEFT); flash(); shake(700); cry("big_kyurem")
            say("big_kyurem", "Nobody came for the empty part of the dragon. Why do you?", SAD)
            walk(BUDDY, 4.0f to 4.8f)
            say(BUDDY, "Because nobody should be left in the cold.", DETERMINED)
            walk("osh", 3.0f to 5.0f)
            say("osh", "I know what it is to be the one left. It is very quiet. The quiet is mostly your own thinking.", SAD)
            say("big_kyurem", "You are shivering, small warm thing.", NORMAL)
            say("osh", "I am. It is cold. I am here anyway.", DETERMINED)
            say("big_kyurem", "Then take my cold with you, and let it guard your road. It is the only gift I have. It is not warm. It is very faithful.", HAPPY)
            flash()
            narr("Kyurem's blessing stays with your team: Unova's expeditions find treasure a little more often.")
            narr("On the ice where Osh stood, a Pecha cone is left in case a dragon wants one. It will not melt. That is the thing about ice.")
        },
        dialogue("unova-5-end", "Morning in Nuvema", "meadow", listOf(buddy, osh)) {
            narr("Morning in Nuvema Town. The grey posters are gone, and a Purrloin in a robe that finally fits is handing out cones on the third bridge.")
            narr("'Free cones,' she says firmly. Nobody argues.")
            say("osh", "Her robe fits. And she is giving things away. I think she is... a baker now.", JOYOUS)
            say(BUDDY, "She'll call it liberating the cones.", HAPPY)
            narr("On the far hill, a Zoroark sits on a bench, talking to the clouds. He waves once, then pretends he was only scratching his ear.")
            say("osh", "The bridges will need recounting. I think there are nine.", NORMAL)
            say(BUDDY, "Eight and a half.", HAPPY)
            say("osh", "...Eight and a half. Yes. I will tell Scal. It will be thrilled.", JOYOUS)
            branch("unova-tight") {
                say("osh", "Our bow is still tied. I checked it this morning. Twice.", HAPPY)
            }
            branch("unova-loose") {
                say("osh", "Our bow is still loose. Still there. I checked it this morning.", HAPPY)
            }
        },
    ))
}
