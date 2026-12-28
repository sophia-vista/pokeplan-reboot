package app.pokeplan.ui

import kotlin.math.pow

object Loudness {
    private val cries: String =
        "ahggihjihjfffhhhjhhhihhgidfhihhiihieiiiiifhdhhdfggafihijjiiifghihhiihhhiihhhihiiiihjhiiikjgefdiigihigigghiiihiihihiighih" +
        "ghhhhhghhijgihihhhhhiiijgiijjiifiiihhighihhkifcghhhgfjihhijghiiihijgiihhhfiiijiihhhgijijihhihfihiihhgiiighihjijiiiijhiih" +
        "ikiijhgiiiihdfigfhcchhhiigehehghhfhihiikcigffhihhggffeijjiejjigefiiijgighifijjgijjijkihhjhhhhgiggggiifhgihigjhjghghfgjdj" +
        "hfhhijgijiijjieiijiiijfjighjhhgiiihighjifehighgfgigihhiehhhiigjihhkigfiefbfeghgheijiijijhhidefhhghhijdghhihijgikgighgghi" +
        "eggiihhhiifjdfdhfifgihcifihijfhhegfeihiffhghbfefiffgggggfiikgidghijfbaccihhigbhdghikijjhgiihikiiagijgjcbedjhiifhejkeefif" +
        "hidjjijggbhijhjdghhhfiihcdkjieijgagighhhhijjejgijgkiheiiigijjiihdgfiihefghfjjghdhidhecgjghgifgfhihfidhgbggiajigifhahhhhg" +
        "dihghfgjhcgghfegfgibefbegcabecebcedigcdjhjegddcdeficghbajgfdidedcdcdedfhegeecgegefcadfdabdacaabcaaaaafdcccceadbcedbdhbgf" +
        "aecadcagacacabaebbbbadbcbccbaccacbddabbcbaccabdbeddcecccbabceddabbgaaaacbacaaaaababeaabdabadaabacaabceaaabadadacacafaaae" +
        "abaaaacgeaaaaaccaaaacadaeddecdccdcccaabaaecdadbgaddbaaccdaeadcdcca"

    private val effects = mapOf(
        "applause" to 2,
        "back" to 3,
        "battle-lost" to 6,
        "blown-away" to 9,
        "bought" to 7,
        "calm-start" to 1,
        "confirm" to 4,
        "confused" to 4,
        "confusion-status" to 4,
        "contest-lost" to 1,
        "curious" to 5,
        "cursor" to 5,
        "damage" to 5,
        "drawer-close" to 6,
        "drawer-open" to 5,
        "egg-shake" to 9,
        "error" to 4,
        "evolution" to 1,
        "faint" to 2,
        "fell-asleep" to 2,
        "focus-end" to 2,
        "focus-lock" to 1,
        "focus-start" to 4,
        "good-mark" to 2,
        "heal" to 2,
        "hide" to 1,
        "hit-strong" to 5,
        "hit-weak" to 7,
        "hit" to 3,
        "jingle-decent-sentry-duty" to 4,
        "jingle-mission-success" to 5,
        "jingle-team-charm-jingle" to 3,
        "jump" to 1,
        "level-up" to 2,
        "logged" to 8,
        "long-press" to 6,
        "mad" to 2,
        "next-stage" to 3,
        "pin" to 6,
        "poison-status" to 1,
        "pokemon-center" to 3,
        "quick-escape" to 4,
        "rank-up" to 2,
        "recruit" to 1,
        "region-open" to 1,
        "reminder" to 2,
        "shiny" to 1,
        "shock" to 5,
        "sleep-status" to 3,
        "speed-down" to 9,
        "stairs-down" to 2,
        "story-electricity" to 3,
        "story-fire" to 3,
        "story-flood" to 4,
        "story-humming" to 4,
        "story-ominous" to 2,
        "story-ringing" to 4,
        "story-rumble-loud" to 4,
        "story-rumble" to 3,
        "story-team-charm" to 4,
        "story-temporal" to 3,
        "story-wind-high" to 2,
        "story-wind" to 3,
        "surprise" to 6,
        "timer-done" to 2,
        "to-pc" to 9,
        "trap-gust" to 2,
        "trap-poison" to 3,
        "trap-slow" to 4,
        "trap-slumber" to 1,
        "trap-spin" to 1,
        "treasure" to 8,
        "uninstall-warn" to 7,
        "unpin" to 2,
        "warp-rise" to 8,
    )

    private fun gain(decibels: Int): Float = 10f.pow(-decibels / 20f)

    fun cry(speciesId: Int): Float = gain(cries.getOrNull(speciesId)?.let { it - 'a' } ?: 0)

    fun effect(sound: Sfx): Float = gain(effects[sound.file] ?: 0)
}
