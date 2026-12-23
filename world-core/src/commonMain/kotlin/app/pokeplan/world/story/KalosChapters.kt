package app.pokeplan.world.story

import app.pokeplan.world.WorldLayer
import app.pokeplan.world.story.Expression.*

internal object KalosChapters {
    private val buddy = buddyCharacter()
    private val fenn = npc("fenn", "Fenn", 653)
    private val scatterbug = npc("scatterbug", "Scatterbug", 664)
    private val pancham = npc("pancham", "Pancham", 674)
    private val goomy = npc("goomy", "Goomy", 704)
    private val houndour = npc("houndour", "Houndour", 228)
    private val houndoom = npc("houndoom", "Houndoom", 229)
    private val xerneas = npc("big_xerneas", "Xerneas", 716)
    private val yveltal = npc("big_yveltal", "Yveltal", 717)
    private val zygarde = npc("big_zygarde", "Zygarde", 718)

    fun all(): List<StoryEpisode> = listOf(c1(), c2(), c3(), c4(), c5())

    private fun c1() = StoryEpisode(WorldLayer.KALOS, 1, "Vaniville Town", listOf(
        dialogue("kalos-1-vaniville", "Vaniville Town", "meadow", listOf(buddy, fenn)) {
            narr("Petals drift over Vaniville Town. A bakery is cooling galettes on its sill, and the whole lane smells of butter.")
            narr("In the far north, a tall tower on the horizon glows red, like a coal somebody forgot to put out.")
            say("fenn", "I am Fenn! I know the way to Santalune Forest and Connecting Cave. I can smell a bakery from three towns away.", HAPPY)
            say("fenn", "That one is two doors down. {pause}Sorry. Galette. Give me a moment.", NORMAL)
            say(BUDDY, "Your tail is pointing at it too.", HAPPY)
            say("fenn", "My tail has no discipline. This twig is for thinking, by the way. It is not a snack. Mostly not a snack.", NORMAL)
            say("fenn", "Have you seen the tower in the north? It was never red before. The old Delcatty at the bakery says it looks like a sunset that won't finish.", NORMAL)
            narr("Fenn's tail gives a small, embarrassed spark. A petal beside it curls up and goes brown, and she stamps it out in a hurry.")
            say("fenn", "Oops. It is always the pretty ones.", SAD)
            say(BUDDY, "Bring the galette. We will look at that tower.", DETERMINED)
            say("fenn", "Good. I would hate to eat galettes under a sad sky.", HAPPY)
        },
        dungeon("kalos-1-forest", "Santalune Forest", "santalune-forest", listOf(buddy, fenn, scatterbug)) {
            enter(BUDDY, 3.5f, 2.8f)
            enter("fenn", 2.0f, 3.2f)
            narr("Santalune Forest is bright, green and the wrong kind of quiet: every bug in it has flown away at once.")
            shakeHead("fenn")
            say("fenn", "Something frightened them. I smell smoke, but not from a campfire.", WORRIED)
            emote(BUDDY, "?")
            say(BUDDY, "Scorch marks on the trunks. Someone was testing a machine.", SURPRISED)
            show("scatterbug", 8.5f, 3.0f, Facing.LEFT)
            walk("fenn", 6.8f to 3.2f)
            narr("Under a leaf, one very small caterpillar is trembling. It is the only bug left.")
            say("scatterbug", "Everyone flew. I cannot fly yet. So I stayed. {pause}It was extremely brave. I would like it noted.", WORRIED)
            narr("Fenn scratches in the dirt with her twig, very seriously, as if writing it down.")
            say("scatterbug", "The machine went bang and made a smell. It burned the bark, and the bark had done nothing to deserve it.", SAD)
            say("fenn", "Sorry about my tail. It sparks when I am nervous.", WORRIED)
            say("scatterbug", "It is all right. You are warm. I like warm.", HAPPY)
            hide("scatterbug")
            narr("The Scatterbug climbs, very slowly, onto Fenn's head and falls asleep.")
            pose("fenn")
            say("fenn", "I am a bed now. Nobody move. Nobody breathe loudly.", SURPRISED)
            say(BUDDY, "You are going to carry a caterpillar all the way to Lumiose?", HAPPY)
            say("fenn", "I am going to carry it to the edge of the forest. {pause}After its nap. Not mine.", NORMAL)
        },
        dialogue("kalos-1-dusk", "The edge of the forest", "meadow", listOf(buddy, fenn)) {
            narr("They sit at the forest edge as the sky goes peach. Fenn unwraps two galettes from a leaf. She says they were saved for an emergency. This is the emergency.")
            say("fenn", "Nobody leaves Vaniville. Everyone says there is nothing past the forest but trouble.", NORMAL)
            say("fenn", "I want to see that tower up close. Even when it is red. Especially when it is red.", DETERMINED)
            say(BUDDY, "You are not scared?", NORMAL)
            say("fenn", "Terrified. But I like galettes better than I like being scared.", HAPPY)
            narr("Far to the north the tower pulses once, slow, like a heartbeat that has forgotten its rhythm.")
            say("fenn", "If something that big is hurting, I would rather it was not alone.", WORRIED)
        },
    ))

    private fun c2() = StoryEpisode(WorldLayer.KALOS, 2, "The Mega Evolution", listOf(
        dungeon("kalos-2-cave", "Glittering Cave", "glittering-cave", listOf(buddy, fenn, pancham)) {
            enter(BUDDY, 3.0f, 2.8f)
            enter("fenn", 1.8f, 3.2f)
            narr("Glittering Cave is a hall of crystal, and every wall holds a hundred small lights. The light seems to come from inside the stones.")
            show("pancham", 9.0f, 2.8f, Facing.LEFT)
            pose("pancham")
            narr("A round, black-and-white Pokémon is glaring at the crystals with a leaf clamped in his mouth. The leaf is pointing straight up. Menacingly.")
            say("pancham", "Hmph. I am a tough Pancham. Who is coming into my cave?", ANGRY)
            say("fenn", "We just want to look at the crystals.", NORMAL)
            say("pancham", "A likely story. {pause}Also the crystals are mine. I found them first.", NORMAL)
            narr("Pancham turns and meets a very tough-looking Pokémon glaring back from the wall. It is himself. He nods at it, approving.")
            say("pancham", "Very intimidating. Good work, me.", HAPPY)
            hop("pancham")
            say("pancham", "They sing to stones like the one on your ribbon. Very strange.", HAPPY)
            emote("fenn", "?")
            narr("Fenn's little stone, which she found in a puddle, begins to hum. Every crystal in the cave answers, softly, like a hall of tiny bells.")
            together { walk("fenn", 4.0f to 3.0f); walk(BUDDY, 5.2f to 2.8f) }
            say("fenn", "It has never done that before. It usually just sits there. Being a rock.", SURPRISED)
            say("pancham", "It is not a rock. It is a key. Do not insult keys.", ANGRY)
            say(BUDDY, "You are kind of cute when you lecture.", HAPPY)
            hop("pancham")
            shout("pancham", "I am NOT cute!", ANGRY)
            say("pancham", "...I will show you where the loudest crystals are. Not because I like you. Because I like being the one who knows.", NORMAL)
            hide("pancham")
        },
        stage("kalos-2-story", "The old stones", "dampcave", listOf(buddy, fenn)) {
            show(BUDDY, 3.6f, 3.4f)
            show("fenn", 6.4f, 3.4f, Facing.LEFT)
            tone(Tint.DREAM)
            narr("They make camp in the crystal glow. Fenn has taken the stone off her ribbon and set it between them, where it sits, doing nothing, very hard.")
            narr("Fenn glares at the stone for a full minute. It glows exactly as much as before, which is not at all.")
            say("fenn", "It is shy.", WORRIED)
            say(BUDDY, "It is a rock.", NORMAL)
            say("fenn", "It is a KEY. Do not insult keys.", ANGRY)
            say("fenn", "The old Delcatty told me this. A bond between two friends can shine so brightly that one of them changes.", NORMAL)
            say(BUDDY, "Only for a moment?", SURPRISED)
            say("fenn", "Yes. Then it settles, like a bubble, and everyone is a bit sleepy and very hungry.", HAPPY)
            say("fenn", "But somebody wants to make it last forever.", WORRIED)
            say(BUDDY, "Why would anyone want it to stay?", NORMAL)
            say("fenn", "Because it is beautiful. I would want it to stay. {pause}I am not saying he is right.", SAD)
            say("fenn", "I am saying I understand it, and I do not like that I do.", SAD)
            say("fenn", "If it ever hums for you, will you tell me? So I know it is not only me being silly about stones.", WORRIED)
            say(BUDDY, "It is not only you.", HAPPY)
            choice("What do you say?", "I will tell you first." to "kalos-first", "If you share the galette." to "kalos-galette")
            branch("kalos-first") {
                say("fenn", "First. Before {player} even. ...No. At the same time is fine.", HAPPY)
                nod("fenn")
            }
            branch("kalos-galette") {
                say("fenn", "That is a very hard bargain. {pause}Agreed.", DETERMINED)
                hop("fenn")
            }
            walk(BUDDY, 5.2f to 3.4f)
            narr("{buddy} leans against her. The stone hums a little louder, and somewhere far off a crystal hums back.")
        },
    ))

    private fun c3() = StoryEpisode(WorldLayer.KALOS, 3, "Team Flare", listOf(
        dungeon("kalos-3-way", "Grande Vallée Way", "grande-vallee-way", listOf(buddy, fenn, goomy, houndour)) {
            enter(BUDDY, 3.0f, 2.8f)
            enter("fenn", 1.8f, 3.2f)
            narr("Rain falls steadily on Grande Vallée Way, and the reeds bow in rows. A small, slimy Pokémon peers out of the wet.")
            tone(Tint.STORM)
            show("goomy", 8.5f, 3.0f, Facing.LEFT)
            say("goomy", "Hello, wet friends. I am wetter than you. It is my main skill.", HAPPY)
            say("goomy", "The ones in the red scarves scared my pond.", SAD)
            say("fenn", "Your pond?", NORMAL)
            say("goomy", "It is a very small pond. I have named all the Poliwag. They brought a machine, and it hums, and the Poliwag hid under my belly.", SAD)
            show("houndour", 11.0f, 2.5f, Facing.LEFT)
            walk("houndour", 7.0f to 2.5f)
            say("houndour", "Team Flare needs a quiet marsh to hide a machine. Step aside, little one.", ANGRY)
            whisper("houndour", "Was that right? I practised it. The Commander says it better.", WORRIED)
            walk(BUDDY, 5.4f to 2.8f)
            say(BUDDY, "You scared a pond for that?", DETERMINED)
            say("houndour", "...Nobody asked me about the Poliwag either. {pause}I am going to bark now. Brace yourselves.", NORMAL)
            exit("houndour", 2.5f)
            narr("Goomy leans against Fenn for comfort. Fenn steams gently.")
            say("goomy", "You are a warm friend. You are also evaporating me a little. Please continue.", HAPPY)
            hide("goomy")
        },
        stage("kalos-3-night", "A night in the rain", "dampcave", listOf(buddy, fenn)) {
            show(BUDDY, 3.6f, 3.4f)
            show("fenn", 6.4f, 3.4f, Facing.LEFT)
            tone(Tint.NIGHT)
            narr("They shelter under a rock ledge while the rain drums on it. Fenn cannot sleep, and she is doing the thing with the twig again.")
            say("fenn", "I scorched one petal yesterday and felt awful the whole day. {pause}Imagine caring about something ending so much that you built a machine.", SAD)
            say(BUDDY, "Imagine caring so much you forgot everything else.", NORMAL)
            say("fenn", "It is the same feeling. Just pointed the wrong way.", WORRIED)
            narr("The rain thins. The twig, forgotten, stops moving. Fenn's tail curls round {buddy}'s paws and glows, small and steady.")
            walk("fenn", 5.0f to 3.4f)
        },
        dungeon("kalos-3-village", "Pokémon Village", "pokemon-village", listOf(buddy, fenn, houndoom)) {
            enter(BUDDY, 3.0f, 2.8f)
            enter("fenn", 1.8f, 3.2f)
            narr("The Pokémon Village is hidden behind a veil of mist. Red scarves hang along its gate like drying flames, and a commander of Team Flare waits there.")
            tone(Tint.DUSK)
            show("houndoom", 9.5f, 2.6f, Facing.LEFT)
            say("houndoom", "You walked all this way in the rain to stand at my gate. I admire that. Truly.", NORMAL)
            say("houndoom", "A world made for the beautiful is a world that will not end. Even a little beauty is worth saving.", NORMAL)
            say("fenn", "That sounds almost nice.", WORRIED)
            say("houndoom", "It is nice. That is the cruelty of it.", SAD)
            say(BUDDY, "Not if everyone else is thrown away.", DETERMINED)
            say("houndoom", "Everything ends. I have watched meadows go brown in a week. I only want to keep what is lovely.", SAD)
            walk(BUDDY, 6.0f to 2.8f)
            say(BUDDY, "A flower you keep still has stopped being a flower.", DETERMINED)
            narr("For a moment only the mist moves.")
            say("houndoom", "We shall see. I will be beneath Lumiose when you have finished being right.", NORMAL)
            hide("houndoom")
        },
    ))

    private fun c4() = StoryEpisode(WorldLayer.KALOS, 4, "The Frost Cavern", listOf(
        dungeon("kalos-4-climb", "Through the Frost Cavern", "frost-cavern", listOf(buddy, fenn)) {
            enter(BUDDY, 3.5f, 2.8f)
            enter("fenn", 2.0f, 3.2f)
            narr("The Frost Cavern is bluer than the sea. Every breath hangs in the air like a small cloud.")
            breathe("fenn")
            say("fenn", "My twig has frozen. It is now only a stick. I did not know I could feel this betrayed.", SAD)
            say("fenn", "I would give a galette for one of Pancham's glares. That is how bad it is. A whole galette.", SAD)
            say(BUDDY, "You would give up a galette?", SURPRISED)
            say("fenn", "...Half a galette.", NORMAL)
            say(BUDDY, "The tree of life. We are close.", DETERMINED)
            walk(BUDDY, 6.0f to 2.8f)
            shake(500)
        },
        dialogue("kalos-4-warm", "Ice that sings", "icecave", listOf(buddy, fenn)) {
            narr("The ice sings under their feet. Fenn tries to light her tail and manages only a thin, shy glow.")
            say("fenn", "Fire does not like it here. It is sulking.", WORRIED)
            say(BUDDY, "I am freezing. I wanted to say that bravely.", SAD)
            say("fenn", "Come here. I have a great deal of warm and it is not being used.", HAPPY)
            narr("{buddy} tucks in against her side, and the glow of her tail grows a little braver.")
            say("fenn", "Do not mention this to Pancham. He would say I had gone soft.", NORMAL)
            narr("Far ahead something thumps up through the ice, slow, huge and kind.")
            say(BUDDY, "Can you feel that?", SURPRISED)
            say("fenn", "In my teeth.", SURPRISED)
            narr("Ahead the tunnel brightens, and the ice goes from blue to the pale gold of a morning.")
        },
        cinematic("kalos-4-xerneas", "The life tree", "meadow", listOf(buddy, xerneas), dungeonId = "victory-road-kalos") {
            show(BUDDY, 2.0f, 4.8f)
            narr("Beyond Victory Road a tree of crystal stands in the rain, and its roots shine like a fountain.")
            show("big_xerneas", 7.0f, 4.8f, Facing.LEFT); flash(); shake(700); cry("big_xerneas")
            say("big_xerneas", "A thousand years I slept as a tree. I woke with a machine pulling at my roots like a loose thread.", SAD)
            say("big_xerneas", "I give life without asking. Why does someone try to take it back?", SAD)
            walk(BUDDY, 3.6f to 4.8f)
            say(BUDDY, "We want to stop him, not to take anything from you.", DETERMINED)
            say("big_xerneas", "Everyone who comes asks me for something. How strange. How restful.", NORMAL)
            say("big_xerneas", "Forgive the rain. It falls when I am sad. I never learned to stop it.", SAD)
            say(BUDDY, "It is a good rain.", HAPPY)
            say("big_xerneas", "...Then I will try to rain a little less on you.", HAPPY)
            say("big_xerneas", "Go down gently. The dark under Lumiose is only dark.", NORMAL)
            tone(Tint.DAWN)
            narr("The great antlers bend. The rain stops falling on {buddy} alone, a small circle of dry in the downpour.")
        },
    ))

    private fun c5() = StoryEpisode(WorldLayer.KALOS, 5, "The Ultimate Weapon", listOf(
        dialogue("kalos-5-commander", "The commander's choice", "volcanocave", listOf(buddy, houndoom)) {
            narr("Deep under Lumiose City, the lab hums like a very large kettle. The commander is waiting at the top of the stairs, with his scarf folded into a perfect square.")
            say("houndoom", "I thought you might come. Everyone who loves something comes, eventually.", NORMAL)
            say(BUDDY, "Stop the machine. It is draining everything.", DETERMINED)
            say("houndoom", "Only the leftovers. What is lovely will remain.", NORMAL)
            say(BUDDY, "Who decides what is left over?", NORMAL)
            say("houndoom", "Someone must. I volunteered. {pause}Nobody else would.", SAD)
            say(BUDDY, "Fenn would have helped you carry it. You never asked.", WORRIED)
            say("houndoom", "She would have said it was nice. Then she would have said no.", HAPPY)
            say("houndoom", "The weapon is already awake. I am sorry. I truly am.", SAD)
        },
        cinematic("kalos-5-labs", "Lysandre Labs", "volcanocave", listOf(buddy, yveltal), dungeonId = "lysandre-labs") {
            show(BUDDY, 5.0f, 5.2f)
            narr("The machine drains the life from the land to wake the weapon. The lights in the lab flicker on and off, like something breathing out.")
            tone(Tint.DREAD)
            show("big_yveltal", 7.8f, 4.0f, Facing.LEFT); shake(800); cry("big_yveltal"); flash()
            say(BUDDY, "Yveltal! You don't have to do this!", SURPRISED)
            say("big_yveltal", "Life ends, and I take it. That is all I was made to do.", NORMAL)
            say("big_yveltal", "I am the end of the day. I do not mind it. But they have made me work at noon.", SAD)
            say(BUDDY, "You do not have to take everything.", DETERMINED)
            say("big_yveltal", "I take what is ready. They are using me like a broom.", SAD)
            say(BUDDY, "Then rest. We will switch it off.", HAPPY)
            say("big_yveltal", "Rest. {pause}A strange word to hear in this room.", NORMAL)
            flash(); shake(800)
            tone(Tint.NONE)
            narr("With a roar the wings fold, and the lab goes dark. On the floor lies a red scarf, folded into a perfect square.")
        },
        cinematic("kalos-5-zygarde", "The order of the land", "dampcave", listOf(buddy, zygarde), dungeonId = "terminus-cave") {
            show(BUDDY, 2.0f, 4.8f)
            narr("In Terminus Cave, far below the roots of the land, countless small lights gather into one.")
            tone(Tint.DREAM)
            show("big_zygarde", 7.0f, 4.6f, Facing.LEFT); flash(); shake(700); cry("big_zygarde")
            say("big_zygarde", "I watch the balance between life and death. Many small lights, one question: why are you here?", NORMAL)
            walk(BUDDY, 3.6f to 4.8f)
            say(BUDDY, "We came to help put it back.", DETERMINED)
            say("big_zygarde", "The cell on the left says yes. The cell on the right says wait. We agree. Mostly.", HAPPY)
            say("big_zygarde", "Yveltal is not the enemy of Xerneas. They are the two ends of one breath. Someone had forgotten.", NORMAL)
            say("big_zygarde", "Walk with me. The cell on the left insists.", HAPPY)
            flash()
            narr("One small green cell has drifted off to follow {buddy}'s shadow. The rest wait politely, then decide to let it.")
            narr("Zygarde's blessing stays with your team: Kalos's expeditions find treasure a little more often.")
        },
        dialogue("kalos-5-end", "Morning in Lumiose", "city", listOf(buddy, fenn)) {
            narr("Morning in Lumiose City. The tower on the horizon has gone back to its old gold, and the whole street smells of butter.")
            say("fenn", "I ate the galette first. I want you to know I considered you. Briefly.", HAPPY)
            narr("On a far bench the commander sits with his scarf off. A very small, very wet Goomy has climbed up beside him.")
            narr("She is telling him, at length, about Froakie. He is pretending to mind.")
            say("fenn", "A petal landed on my tail a minute ago.", NORMAL)
            say("fenn", "I did not do anything. I just stood there and let it be a petal.", JOYOUS)
            branch("kalos-first") {
                say("fenn", "The stone hummed just now. I am telling you first, as agreed.", HAPPY)
            }
            branch("kalos-galette") {
                say("fenn", "Here. Your half of the galette. A deal is a deal. It is the smaller half.", HAPPY)
            }
            narr("Another petal lands on her tail. She holds very still, and it stays a petal.")
        },
    ))
}
