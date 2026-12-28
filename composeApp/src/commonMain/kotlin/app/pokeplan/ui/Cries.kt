package app.pokeplan.ui

fun interface CryPlayer {
    fun play(speciesId: Int, volume: Float)

    fun playVoiced(speciesId: Int, volume: Float, pitch: Float, speed: Float) = play(speciesId, volume)

    fun effect(sound: Sfx, volume: Float) {}
}

enum class SfxPart { MENU, TOUCH, RESULT }

enum class Sfx(val file: String, val streams: Boolean = false, val part: SfxPart = SfxPart.RESULT) {
    SELECT("select", part = SfxPart.TOUCH),

    JUMP("jump"),

    HEAL("heal"),

    ESCAPE("escape"),

    EVOLUTION("evolution", streams = true),

    RECRUIT("recruit"),

    STAIRS_DOWN("stairs-down"),

    LEARN("learn"),

    DOOR_ENTER("door-enter", part = SfxPart.TOUCH),

    CURSOR("cursor", part = SfxPart.MENU),
    CONFIRM("confirm", part = SfxPart.MENU),
    BACK("back", part = SfxPart.TOUCH),
    ERROR("error", part = SfxPart.TOUCH),

    LONG_PRESS("long-press", part = SfxPart.TOUCH),
    PIN("pin", part = SfxPart.TOUCH),
    UNPIN("unpin", part = SfxPart.TOUCH),
    HIDE("hide", part = SfxPart.TOUCH),
    MOVE_PICKUP("move-pickup", part = SfxPart.TOUCH),
    MOVE_DROP("move-drop", part = SfxPart.TOUCH),
    UNINSTALL_WARN("uninstall-warn", part = SfxPart.TOUCH),

    FOCUS_LOCK("focus-lock"),

    FOCUS_START("focus-start"),
    FOCUS_END("focus-end"),
    EGG_GET("egg-get"),
    LEVEL_UP("level-up"),
    RANK_UP("rank-up"),
    CANDY("candy"),
    ITEM_GET("item-get"),

    UNLOCK("unlock"),
    CALM_BREAK_START("calm-start"),
    CALM_BREAK_END("calm-end"),

    MISSION_SUCCESS("jingle-mission-success"),
    CONTEST_LOST("jingle-failed-sentry-duty"),
    APPLAUSE("applause"),
    ALL_EYES("all-eyes"),
    POWER_UP("power-up"),
    PICK_UP("pick-up"),

    TEAM_RECALLED("jingle-decent-sentry-duty"),
    RESEARCH_DONE("jingle-team-charm-jingle"),

    STORY_RUMBLE("story-rumble"),
    STORY_RUMBLE_LOUD("story-rumble-loud"),
    STORY_WIND("story-wind"),
    STORY_WIND_HIGH("story-wind-high"),
    STORY_FLOOD("story-flood"),
    STORY_ELECTRICITY("story-electricity"),
    STORY_FIRE("story-fire"),
    STORY_OMINOUS("story-ominous"),
    STORY_RINGING("story-ringing"),
    STORY_TEMPORAL("story-temporal"),
    STORY_HUMMING("story-humming"),
    STORY_TEAM_CHARM("story-team-charm"),
    DAMAGE("damage"),
    SURPRISE("surprise"),
    CONFUSION_STATUS("confusion-status"),
    QUICK_ESCAPE("quick-escape"),
    SHOCK("shock"),
    CURIOUS("curious"),
    CONFUSED("confused"),
    SAD("sad"),
    MAD("mad"),
    EATING("eating"),

    TRAP_SPRING("trap-spring"),
    TRAP_GUST("trap-gust"),
    TRAP_SPIN("trap-spin"),
    TRAP_SLUMBER("trap-slumber"),
    TRAP_POISON("trap-poison"),
    TRAP_SLOW("trap-slow"),
    BLOWN_AWAY("blown-away"),
    FELL_ASLEEP("fell-asleep"),
    SLEEP_STATUS("sleep-status"),
    POISON_STATUS("poison-status"),
    SPEED_DOWN("speed-down"),
    WARP_RISE("warp-rise");

    fun gain(tap: Boolean): Float = if (part == SfxPart.MENU || (tap && part == SfxPart.TOUCH)) TAP_GAIN else 1f
}
