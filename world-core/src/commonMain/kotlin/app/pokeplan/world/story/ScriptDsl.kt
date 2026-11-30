package app.pokeplan.world.story

internal class Script {
    val events = mutableListOf<SceneEvent>()

    fun show(who: String, x: Float, y: Float, facing: Facing = Facing.RIGHT) { events += SceneEvent.Show(who, x, y, facing) }
    fun hide(who: String) { events += SceneEvent.Hide(who) }
    fun say(who: String, text: String, e: Expression? = null) { events += SceneEvent.Say(who, text, e) }
    fun think(who: String, text: String, e: Expression? = null) { events += SceneEvent.Say(who, text, e, Voice.THINK) }
    fun shout(who: String, text: String, e: Expression? = null) { events += SceneEvent.Say(who, text, e, Voice.SHOUT) }
    fun whisper(who: String, text: String, e: Expression? = null) { events += SceneEvent.Say(who, text, e, Voice.WHISPER) }
    fun narr(text: String) { events += SceneEvent.Say(null, text) }
    fun walk(who: String, vararg cells: Pair<Float, Float>) { events += SceneEvent.Move(who, cells.toList()) }
    fun face(who: String, facing: Facing) { events += SceneEvent.Face(who, facing) }
    fun emote(who: String, mark: String = "!") { events += SceneEvent.Emote(who, mark) }
    fun wait(millis: Int = 600) { events += SceneEvent.Wait(millis) }
    fun fade(toBlack: Boolean, millis: Int = 500) { events += SceneEvent.Fade(toBlack, millis) }
    fun shake(millis: Int = 450) { events += SceneEvent.Shake(millis) }
    fun flash() { events += SceneEvent.Flash() }
    fun cry(who: String) { events += SceneEvent.Cry(who) }
    fun sound(name: String) { events += SceneEvent.Sound(name) }
    fun flag(name: String) { events += SceneEvent.Flag(name) }
    fun item(itemId: String, x: Float, y: Float) { events += SceneEvent.Item(itemId, x, y) }
    fun take(itemId: String) { events += SceneEvent.TakeItem(itemId) }

    fun enter(who: String, x: Float, y: Float = 3.0f, fromLeft: Boolean = true) {
        show(who, if (fromLeft) -1f else 11f, y, if (fromLeft) Facing.RIGHT else Facing.LEFT)
        walk(who, x to y)
    }

    fun exit(who: String, y: Float = 3.0f, toRight: Boolean = true) { walk(who, (if (toRight) 11f else -1f) to y); hide(who) }

    fun sleep(who: String) { events += SceneEvent.Pose(who, Pose.SLEEP) }
    fun wake(who: String) { events += SceneEvent.Pose(who, Pose.STAND) }
    fun hop(who: String) { events += SceneEvent.Act(who, Act.HOP) }
    fun spin(who: String) { events += SceneEvent.Act(who, Act.SPIN) }
    fun nod(who: String) { events += SceneEvent.Act(who, Act.NOD) }
    fun shakeHead(who: String) { events += SceneEvent.Act(who, Act.SHAKE) }
    fun breathe(who: String) { events += SceneEvent.Act(who, Act.BREATHE) }
    fun pose(who: String) { events += SceneEvent.Act(who, Act.POSE) }
    /** The camera goes to a cell of a ground map (cells as in [walk]). */
    fun camera(x: Float, y: Float, millis: Int = 600) { events += SceneEvent.Camera(x, y, millis) }
    /** The camera goes back to following the characters. */
    fun cameraAuto(millis: Int = 600) { events += SceneEvent.Camera(null, null, millis) }
    fun tone(tint: Tint, millis: Int = 600) { events += SceneEvent.Tone(tint, millis) }

    /** What is written inside happens at the same time: `together { walk(a, ...); walk(b, ...); camera(...) }`. It ends when the longest part has. */
    fun together(build: Script.() -> Unit) { events += SceneEvent.Together(Script().apply(build).events) }

    fun choice(prompt: String?, vararg options: Pair<String, String>) { events += SceneEvent.Choice(prompt, options.map { StoryChoice(it.first, it.second) }) }

    fun branch(flag: String, build: Script.() -> Unit) { events += SceneEvent.Branch(flag, Script().apply(build).events) }
}

internal fun buddyCharacter() = StoryCharacter(BUDDY, "{buddy}")
internal fun npc(id: String, name: String, species: Int) = StoryCharacter(id, name, species)

internal fun dialogue(id: String, title: String, background: String, cast: List<StoryCharacter>, build: Script.() -> Unit): StoryScene {
    val s = Script()
    cast.take(2).forEachIndexed { i, c -> s.show(c.id, 0f, 0f, if (i == 0) Facing.RIGHT else Facing.LEFT) }
    s.build()
    s.events += SceneEvent.End
    return StoryScene(id, title, SceneType.DIALOGUE, background, cast, s.events)
}

internal fun stage(id: String, title: String, background: String, cast: List<StoryCharacter>, build: Script.() -> Unit): StoryScene {
    val s = Script().apply(build)
    s.events += SceneEvent.End
    return StoryScene(id, title, SceneType.STAGE, background, cast, s.events)
}

internal fun dungeon(id: String, title: String, dungeonId: String, cast: List<StoryCharacter>, build: Script.() -> Unit): StoryScene {
    val s = Script().apply(build)
    s.events += SceneEvent.End
    return StoryScene(id, title, SceneType.DUNGEON, dungeonId, cast, s.events, dungeonId = dungeonId)
}

internal fun cinematic(id: String, title: String, background: String, cast: List<StoryCharacter>, dungeonId: String? = null, build: Script.() -> Unit): StoryScene {
    val s = Script()
    s.events += SceneEvent.Letterbox(true)
    s.build()
    s.events += SceneEvent.Letterbox(false)
    s.events += SceneEvent.End
    return StoryScene(id, title, SceneType.CINEMATIC, background, cast, s.events, dungeonId = dungeonId)
}
