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
        "all-eyes" to 3,
        "applause" to 2,
        "back" to 3,
        "blown-away" to 9,
        "calm-start" to 1,
        "confirm" to 4,
        "confused" to 4,
        "confusion-status" to 4,
        "curious" to 5,
        "cursor" to 5,
        "damage" to 5,
        "drawer-close" to 6,
        "drawer-open" to 5,
        "egg-get" to 4,
        "error" to 4,
        "evolution" to 1,
        "fell-asleep" to 2,
        "focus-end" to 2,
        "focus-lock" to 5,
        "focus-start" to 1,
        "heal" to 2,
        "hide" to 1,
        "jingle-decent-sentry-duty" to 4,
        "jingle-failed-sentry-duty" to 2,
        "jingle-mission-success" to 5,
        "jingle-team-charm-jingle" to 3,
        "jump" to 1,
        "level-up" to 2,
        "long-press" to 5,
        "mad" to 2,
        "move-drop" to 3,
        "pick-up" to 9,
        "pin" to 4,
        "poison-status" to 1,
        "pokemon-center" to 3,
        "quick-escape" to 4,
        "rank-up" to 2,
        "recruit" to 1,
        "reminder" to 2,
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
        "trap-gust" to 2,
        "trap-poison" to 3,
        "trap-slow" to 4,
        "trap-slumber" to 1,
        "trap-spin" to 1,
        "uninstall-warn" to 6,
        "unpin" to 2,
        "warp-rise" to 8,
    )

    private fun gain(decibels: Int): Float = 10f.pow(-decibels / 20f)

    fun cry(speciesId: Int): Float = gain(cries.getOrNull(speciesId)?.let { it - 'a' } ?: 0)

    fun effect(sound: Sfx): Float = gain(effects[sound.file] ?: 0)
}
