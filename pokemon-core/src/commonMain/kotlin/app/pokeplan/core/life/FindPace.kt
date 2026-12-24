package app.pokeplan.core.life

object FindPace {
    data class Ratio(val times: Int, val per: Int = 1)

    data class Paced(val points: Int, val carry: Int)

    fun of(module: LifeModule): Ratio = when (module) {
        LifeModule.PLAN -> Ratio(5, 3)
        LifeModule.CARE -> Ratio(4)
        LifeModule.HEAL -> Ratio(5, 2)
        LifeModule.MINT -> Ratio(6)
        LifeModule.BASE -> Ratio(9)
        LifeModule.LINK -> Ratio(9)
    }

    fun scale(module: LifeModule, points: Int, carry: Int): Paced {
        val pace = of(module)
        val total = points * pace.times + carry
        return Paced(total / pace.per, total % pace.per)
    }
}
