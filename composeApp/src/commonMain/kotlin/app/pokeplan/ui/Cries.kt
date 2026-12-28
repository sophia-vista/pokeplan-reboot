package app.pokeplan.ui

fun interface CryPlayer {
    fun play(speciesId: Int, volume: Float)

    fun playVoiced(speciesId: Int, volume: Float, pitch: Float, speed: Float) = play(speciesId, volume)

    fun effect(sound: Sfx, volume: Float) {}
}

enum class SfxPart { MENU, TOUCH, BLOW, RESULT }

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
    MOVE_APP("move-app", part = SfxPart.TOUCH),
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

    TO_PC("to-pc"),
    GOOD_MARK("good-mark"),
    APPLAUSE("applause"),
    STAR("star"),
    CONTEST_LOST("contest-lost"),

    GOAL("goal"),
    LOGGED("logged"),
    BOUGHT("bought"),
    BERRIES("berries"),
    CAUGHT("caught"),
    EGG_SHAKE("egg-shake"),
    EVOLVED("evolved"),
    SHINY("shiny"),
    REGION_OPEN("region-open"),

    HIT("hit", part = SfxPart.BLOW),
    HIT_STRONG("hit-strong", part = SfxPart.BLOW),
    HIT_WEAK("hit-weak", part = SfxPart.BLOW),
    FAINT("faint"),
    BATTLE_WON("battle-won"),
    BATTLE_LOST("battle-lost"),

    BACKED_UP("backed-up"),

    CARD("card", part = SfxPart.BLOW),
    WRONG("wrong"),
    VOLTORB("voltorb"),
    BALLS_MERGED("pin", part = SfxPart.BLOW),

    CONTEST_WON("contest-won"),

    COUNT("pin"),
    GO("focus-lock"),

    DIG("dig", part = SfxPart.BLOW),

    WAVE("wave"),
    GATE_HIT("gate-hit"),

    MISSION_SUCCESS("job-done"),

    TREASURE("treasure"),

    NEXT_STAGE("next-stage", part = SfxPart.BLOW),

    TEAM_RECALLED("news"),
    RESEARCH_DONE("research"),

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

    fun gain(tap: Boolean): Float = when {
        part == SfxPart.MENU || (tap && part == SfxPart.TOUCH) -> TAP_GAIN
        part == SfxPart.BLOW -> BLOW_GAIN
        else -> 1f
    }
}
