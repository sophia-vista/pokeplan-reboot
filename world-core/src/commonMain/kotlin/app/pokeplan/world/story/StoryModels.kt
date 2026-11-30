package app.pokeplan.world.story

import app.pokeplan.world.WorldLayer

enum class SceneType { DIALOGUE, STAGE, DUNGEON, CINEMATIC }

enum class Expression { NORMAL, HAPPY, JOYOUS, INSPIRED, DETERMINED, SURPRISED, WORRIED, SAD, ANGRY, TEARY }

enum class Facing { UP, DOWN, LEFT, RIGHT }

const val BUDDY = "player_buddy"

/** How a line is said: the box, the speed of the typing and the colour of the text follow it. */
enum class Voice { SAY, THINK, SHOUT, WHISPER }

/** Where a character stands between lines: asleep stays asleep until a [SceneEvent.Pose] wakes it. */
enum class Pose { STAND, SLEEP }

/** A short thing a character does and then stops (a hop, a spin, a nod); [millis] is how long it takes. */
enum class Act(val millis: Int) { HOP(650), SPIN(1300), NOD(700), SHAKE(700), BREATHE(1400), POSE(900) }

/** A colour laid over the whole scene (dusk, night, a red dread); [NONE] takes it off. */
enum class Tint { NONE, DAWN, DUSK, NIGHT, DREAD, STORM, DREAM }

data class StoryCharacter(val id: String, val displayName: String, val speciesId: Int? = null) {
    val isBuddy: Boolean get() = id == BUDDY
}

sealed interface SceneEvent {
    data class Show(val who: String, val x: Float, val y: Float, val facing: Facing = Facing.RIGHT, val expression: Expression = Expression.NORMAL) : SceneEvent
    data class Hide(val who: String) : SceneEvent
    data class Express(val who: String, val expression: Expression) : SceneEvent
    data class Face(val who: String, val facing: Facing) : SceneEvent
    data class Move(val who: String, val path: List<Pair<Float, Float>>, val millisPerCell: Int = 420) : SceneEvent
    data class Say(val who: String?, val text: String, val expression: Expression? = null, val voice: Voice = Voice.SAY) : SceneEvent
    data class Wait(val millis: Int) : SceneEvent
    data class Fade(val toBlack: Boolean, val millis: Int = 500) : SceneEvent
    data class Background(val id: String) : SceneEvent
    data class Item(val itemId: String, val x: Float, val y: Float) : SceneEvent
    data class TakeItem(val itemId: String) : SceneEvent
    data class Emote(val who: String, val mark: String) : SceneEvent
    data class Flag(val name: String) : SceneEvent
    data class Shake(val millis: Int = 450) : SceneEvent
    data class Flash(val white: Boolean = true) : SceneEvent
    data class Letterbox(val on: Boolean) : SceneEvent
    data class Cry(val who: String) : SceneEvent
    data class Sound(val name: String) : SceneEvent
    data class Choice(val prompt: String?, val options: List<StoryChoice>) : SceneEvent
    data class Branch(val flag: String, val events: List<SceneEvent>) : SceneEvent
    data class Pose(val who: String, val pose: app.pokeplan.world.story.Pose) : SceneEvent
    data class Act(val who: String, val act: app.pokeplan.world.story.Act) : SceneEvent
    /** Moves the camera to a cell of a ground map; with no cell it goes back to following the characters. Other scenes ignore it. */
    data class Camera(val x: Float?, val y: Float?, val millis: Int = 600) : SceneEvent
    data class Tone(val tint: Tint, val millis: Int = 600) : SceneEvent
    /** Events that happen at the same time, as in the games (two walk while a third turns); it ends when the last one has. */
    data class Together(val events: List<SceneEvent>) : SceneEvent
    data object End : SceneEvent
}

/** The events with every [SceneEvent.Together] opened up, in order. */
fun List<SceneEvent>.flat(): List<SceneEvent> = flatMap { if (it is SceneEvent.Together) it.events.flat() else listOf(it) }

/** A line's text with the `{pause}` marks taken out: [pauses] are the places in [text] where the typing stops for a beat. */
data class StoryText(val text: String, val pauses: Set<Int>) {
    companion object {
        const val PAUSE = "{pause}"

        fun parse(raw: String): StoryText {
            val out = StringBuilder(); val at = mutableSetOf<Int>()
            raw.split(PAUSE).forEachIndexed { i, part -> if (i > 0 && out.isNotEmpty()) at += out.length; out.append(part) }
            return StoryText(out.toString(), at)
        }
    }
}

data class StoryChoice(val label: String, val flag: String)

data class StoryScene(
    val id: String,
    val title: String,
    val type: SceneType,
    val background: String,
    val cast: List<StoryCharacter>,
    val events: List<SceneEvent>,
    val dungeonId: String? = null,
)

data class StoryEpisode(val layer: WorldLayer?, val chapter: Int, val title: String, val scenes: List<StoryScene>, val summary: String = "") {
    val key: String get() = "${layer?.id ?: INTRO}:$chapter"

    val special: Boolean get() = layer != null && chapter >= SPECIAL_BASE
}

const val SPECIAL_BASE = 101

const val INTRO = "intro"
