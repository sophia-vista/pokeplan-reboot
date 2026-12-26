package app.pokeplan.core.pokemon

enum class ApricornBall(val item: String, val apricorn: String, private val stat: Stat? = null) {
    LEVEL("level-ball", "red-apricorn", Stat.ATTACK),
    LURE("lure-ball", "blue-apricorn", Stat.SP_DEFENSE),
    MOON("moon-ball", "yellow-apricorn", Stat.SP_ATTACK),
    FRIEND("friend-ball", "green-apricorn"),
    LOVE("love-ball", "pink-apricorn", Stat.HP),
    FAST("fast-ball", "white-apricorn", Stat.SPEED),
    HEAVY("heavy-ball", "black-apricorn", Stat.DEFENSE);

    val label: String get() = Items.name(item)

    val gives: String get() = stat?.let { "$EVS ${it.label} EVs" } ?: "$FRIENDSHIP friendship"

    fun caught(p: OwnedPokemon): OwnedPokemon = (stat?.let { p.gainEv(it, EVS) } ?: p.copy(friendship = (p.friendship + FRIENDSHIP).coerceAtMost(FriendshipRules.MAX))).copy(ball = item)

    companion object {
        const val EVS = 10
        const val FRIENDSHIP = 30

        val apricorns: List<String> = entries.map { it.apricorn }

        fun of(item: String?): ApricornBall? = entries.firstOrNull { it.item == item }
    }
}
