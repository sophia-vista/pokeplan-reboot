package app.pokeplan.world.story

data class Actor(val id: String, val x: Float, val y: Float, val facing: Facing, val expression: Expression, val emote: String? = null, val pose: Pose = Pose.STAND)

data class Line(val who: String?, val text: String, val expression: Expression, val voice: Voice = Voice.SAY)

data class SceneState(
    val actors: Map<String, Actor> = emptyMap(),
    val items: Map<String, Pair<Float, Float>> = emptyMap(),
    val line: Line? = null,
    val background: String,
    val black: Boolean = false,
    val flags: Set<String> = emptySet(),
    val finished: Boolean = false,
    val letterbox: Boolean = false,
    val camera: Pair<Float, Float>? = null,
    val tint: Tint = Tint.NONE,
) {
    fun apply(event: SceneEvent): SceneState = when (event) {
        is SceneEvent.Show -> copy(actors = actors + (event.who to Actor(event.who, event.x, event.y, event.facing, event.expression)))
        is SceneEvent.Hide -> copy(actors = actors - event.who, line = line?.takeIf { it.who != event.who })
        is SceneEvent.Express -> actors[event.who]?.let { copy(actors = actors + (event.who to it.copy(expression = event.expression))) } ?: this
        is SceneEvent.Face -> actors[event.who]?.let { copy(actors = actors + (event.who to it.copy(facing = event.facing))) } ?: this
        is SceneEvent.Move -> actors[event.who]?.let { a ->
            val last = event.path.lastOrNull() ?: return@let this
            val facing = if (event.path.size >= 1) facingOf(event.path.getOrNull(event.path.size - 2) ?: (a.x to a.y), last, a.facing) else a.facing
            copy(actors = actors + (event.who to a.copy(x = last.first, y = last.second, facing = facing)))
        } ?: this
        is SceneEvent.Say -> {
            val face = event.expression ?: event.who?.let { actors[it]?.expression } ?: Expression.NORMAL
            val updated = if (event.who != null && event.expression != null) actors[event.who]?.let { actors + (event.who to it.copy(expression = event.expression)) } ?: actors else actors
            copy(line = Line(event.who, event.text, face, event.voice), actors = updated)
        }
        is SceneEvent.Wait -> this
        is SceneEvent.Fade -> copy(black = event.toBlack)
        is SceneEvent.Background -> copy(background = event.id)
        is SceneEvent.Item -> copy(items = items + (event.itemId to (event.x to event.y)))
        is SceneEvent.TakeItem -> copy(items = items - event.itemId)
        is SceneEvent.Emote -> actors[event.who]?.let { copy(actors = actors + (event.who to it.copy(emote = event.mark.takeIf { m -> m.isNotBlank() }))) } ?: this
        is SceneEvent.Flag -> copy(flags = flags + event.name)
        is SceneEvent.Letterbox -> copy(letterbox = event.on)
        is SceneEvent.Choice -> (event.options.firstOrNull { it.flag in flags } ?: event.options.firstOrNull())?.let { choose(event, it) } ?: this
        is SceneEvent.Branch -> if (event.flag in flags) event.events.fold(this) { s, e -> s.apply(e) } else this
        is SceneEvent.Pose -> actors[event.who]?.let { copy(actors = actors + (event.who to it.copy(pose = event.pose))) } ?: this
        is SceneEvent.Camera -> copy(camera = if (event.x != null && event.y != null) event.x to event.y else null)
        is SceneEvent.Tone -> copy(tint = event.tint)
        is SceneEvent.Together -> event.events.fold(this) { s, e -> s.apply(e) }
        is SceneEvent.Shake, is SceneEvent.Flash, is SceneEvent.Cry, is SceneEvent.Sound, is SceneEvent.Act -> this
        SceneEvent.End -> copy(finished = true, line = null)
    }

    fun choose(choice: SceneEvent.Choice, picked: StoryChoice): SceneState =
        copy(flags = flags - choice.options.map { it.flag }.toSet() + picked.flag)

    companion object {
        fun start(scene: StoryScene, flags: Set<String> = emptySet()) = SceneState(background = scene.background, flags = flags)

        fun facingOf(from: Pair<Float, Float>, to: Pair<Float, Float>, keep: Facing): Facing {
            val dx = to.first - from.first; val dy = to.second - from.second
            return when {
                dx == 0f && dy == 0f -> keep
                kotlin.math.abs(dx) >= kotlin.math.abs(dy) -> if (dx > 0) Facing.RIGHT else Facing.LEFT
                else -> if (dy > 0) Facing.DOWN else Facing.UP
            }
        }

        fun finalOf(scene: StoryScene, flags: Set<String> = emptySet()): SceneState = scene.events.fold(start(scene, flags)) { s, e -> s.apply(e) }.copy(line = null, black = false)
    }
}

fun StoryScene.problems(): List<String> = buildList {
    val ids = cast.map { it.id }
    if (ids.distinct().size != ids.size) add("$id: a character is listed twice")
    if (events.lastOrNull() != SceneEvent.End) add("$id: it does not end with End")
    if (events.count { it == SceneEvent.End } != 1) add("$id: End must appear once, at the end")
    if (type == SceneType.DUNGEON && dungeonId == null) add("$id: a DUNGEON scene needs a dungeonId")
    val shown = mutableSetOf<String>()
    fun check(list: List<SceneEvent>, at: String, inBranch: Boolean) {
        for ((i, e) in list.withIndex()) {
            val where = "$id #$at$i"
            fun known(who: String) { if (who !in ids) add("$where: $who is not in the cast") }
            fun onStage(who: String) { known(who); if (who !in shown) add("$where: $who is used before being shown") }
            when (e) {
                is SceneEvent.Show -> { known(e.who); shown += e.who }
                is SceneEvent.Hide -> { onStage(e.who); shown -= e.who }
                is SceneEvent.Express -> onStage(e.who)
                is SceneEvent.Face -> onStage(e.who)
                is SceneEvent.Move -> { onStage(e.who); if (e.path.isEmpty()) add("$where: a walk has no path") }
                is SceneEvent.Say -> {
                    e.who?.let { known(it) }
                    val said = StoryText.parse(e.text).text
                    if (said.isBlank()) add("$where: an empty line")
                    if (said.length > 160) add("$where: a line over 160 characters (keep lines short)")
                    Regex("\\{([a-z_]+)}").findAll(said).map { it.groupValues[1] }.filter { it != "buddy" && it != "player" }.forEach { add("$where: an unknown {$it} mark in a line") }
                    if (e.who == null && e.voice != Voice.SAY) add("$where: narration has no voice (${e.voice.name.lowercase()} needs a speaker)")
                    if (type != SceneType.STAGE && type != SceneType.DUNGEON && e.who != null && e.who !in shown) add("$where: ${e.who} speaks while not shown")
                }
                is SceneEvent.Emote -> onStage(e.who)
                is SceneEvent.Pose -> onStage(e.who)
                is SceneEvent.Act -> onStage(e.who)
                is SceneEvent.Camera -> if ((e.x == null) != (e.y == null)) add("$where: a camera move needs both cells, or neither to follow the characters again")
                is SceneEvent.Together -> {
                    if (inBranch) add("$where: a group of simultaneous events inside a branch")
                    val parts = e.events
                    if (parts.size < 2) add("$where: a group of simultaneous events needs at least two")
                    parts.filter { it is SceneEvent.Say || it is SceneEvent.Choice || it is SceneEvent.Branch || it is SceneEvent.End || it is SceneEvent.Together || it is SceneEvent.Background || it is SceneEvent.Letterbox }
                        .forEach { add("$where: ${it::class.simpleName} cannot happen at the same time as others") }
                    val who = parts.mapNotNull { p -> when (p) { is SceneEvent.Show -> p.who; is SceneEvent.Hide -> p.who; is SceneEvent.Express -> p.who; is SceneEvent.Face -> p.who; is SceneEvent.Move -> p.who; is SceneEvent.Emote -> p.who; is SceneEvent.Pose -> p.who; is SceneEvent.Act -> p.who; else -> null } }
                    who.groupBy { it }.filter { it.value.size > 1 }.keys.forEach { add("$where: $it is given two jobs at the same time") }
                    if (parts.count { it is SceneEvent.Camera } > 1) add("$where: two camera moves at the same time")
                    if (parts.count { it is SceneEvent.Tone } > 1) add("$where: two tints at the same time")
                    check(parts.filter { it !is SceneEvent.Say && it !is SceneEvent.Together }, "$at$i.", inBranch)
                }
                is SceneEvent.Cry -> known(e.who)
                is SceneEvent.Item -> if (e.itemId.isBlank()) add("$where: an item with no id")
                is SceneEvent.Choice -> {
                    if (inBranch) add("$where: a choice inside a branch")
                    if (e.options.size !in 2..3) add("$where: a choice needs two or three options")
                    if (e.options.any { it.label.length > 40 }) add("$where: a choice label over 40 characters")
                    if (e.options.any { it.flag.isBlank() }) add("$where: a choice option sets no flag")
                }
                is SceneEvent.Branch -> {
                    if (inBranch) add("$where: a branch inside a branch")
                    if (e.flag.isBlank()) add("$where: a branch with no flag")
                    val before = shown.toSet()
                    check(e.events, "$at$i.", true)
                    if (shown != before) { add("$where: a branch changes who is on stage (show and hide inside it must cancel out)"); shown.clear(); shown += before }
                    if (e.events.any { it == SceneEvent.End }) add("$where: End inside a branch")
                }
                else -> {}
            }
        }
    }
    check(events, "", false)
    if (type == SceneType.DIALOGUE) {
        val on = mutableSetOf<String>()
        var most = 0
        fun count(list: List<SceneEvent>) { for (e in list) when (e) { is SceneEvent.Show -> { on += e.who; most = maxOf(most, on.size) }; is SceneEvent.Hide -> on -= e.who; is SceneEvent.Branch -> count(e.events); else -> {} } }
        count(events)
        if (most > 2) add("$id: a dialogue scene shows $most characters at once (two at most; use a STAGE scene)")
    }
}
