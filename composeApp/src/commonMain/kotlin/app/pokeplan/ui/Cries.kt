package app.pokeplan.ui

fun interface CryPlayer {
    fun play(speciesId: Int, volume: Float)

    fun playVoiced(speciesId: Int, volume: Float, pitch: Float, speed: Float) = play(speciesId, volume)

    fun effect(sound: Sfx, volume: Float) {}
}

enum class Sfx(val file: String, val streams: Boolean = false) {
    SELECT("select"),

    JUMP("jump"),

    HEAL("heal"),

    ESCAPE("escape"),

    EVOLUTION("evolution", streams = true),

    RECRUIT("recruit"),

    STAIRS_DOWN("stairs-down"),

    LEARN("learn"),

    DOOR_ENTER("door-enter"),

    CURSOR("cursor"),
    CONFIRM("confirm"),
    BACK("back"),
    ERROR("error"),

    LONG_PRESS("long-press"),
    PIN("pin"),
    UNPIN("unpin"),
    HIDE("hide"),
    MOVE_PICKUP("move-pickup"),
    MOVE_DROP("move-drop"),
    UNINSTALL_WARN("uninstall-warn"),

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

    /**
     * Red Rescue Team's trap sounds (`assets/sfx`, `tools/sprites/rescue_trap_sfx.py`), in the order the game plays them (docs/pokelife/FEATURES/LAUNCHER.md 4.5): song 348
     * when any trap springs (`TryTriggerTrap`); the trap animation's own (Gust 896, Spin 897, Slumber 898, Poison 899, Slow 852); then the status's (sleep 636 and 407,
     * poison 846, speed down 901, warp 884 as it rises, blown away 419, confusion 406).
     */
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
    WARP_RISE("warp-rise"),

}
