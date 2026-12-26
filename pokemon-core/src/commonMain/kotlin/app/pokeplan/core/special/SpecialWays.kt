package app.pokeplan.core.special

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.life.LifeModule

enum class SpecialWay(val label: String) {
    WORLD("WORLD quest"),
    ROAMER("Roaming"),
    RUINS("Sealed ruins"),
    SET("Complete the set"),
    LAIR("Max Lair"),
    KEY_ITEM("Key item"),
    INVITATION("WORLD invitation"),
    WORMHOLE("Ultra Wormhole"),
    PAST("From the past"),
    FUTURE("From the future"),
    GIFT("Mystery Gift"),
    CONTEST("Master contest ribbon"),
    MILESTONE("Big milestone"),
    EVOLUTION("Evolution"),
    AREA_ZERO("Area Zero"),
}

data class KeyItem(val id: String, val name: String, val speciesId: Int, val module: LifeModule)

data class Ruin(val id: String, val name: String, val speciesIds: List<Int>)

data class SpecialSet(val speciesId: Int, val members: List<Int>)

object SpecialWays {
    const val ROAM_FINDS = 10
    const val ROAM_SIGHTINGS = 4
    const val SEALS = 6
    const val SEAL_FINDS = 30
    const val KEY_ITEM_FINDS = 160
    const val WORMHOLE_FINDS = 250
    const val PAST_POINTS = 4
    const val FUTURE_POINTS = 4
    const val GIFT_EVERY = 8
    const val MILESTONE_PERCENT = 75
    const val MILESTONE_FINDS = 150
    const val CHOICES = 3
    const val LAIR_POWER = 300
    const val LAIR_RETURN_DAYS = 7
    const val INVITATION_DAYS = 7
    const val WORLD_AGAIN_CLEARS = 5
    const val PLACE_CLEARS = 10

    private fun ids(vararg names: String): List<Int> = names.map { name -> Dex.species.first { it.identifier == name }.id }

    private fun id(name: String): Int = ids(name).single()

    val roamers: List<Int> by lazy { ids("raikou", "entei", "suicune", "latias", "latios", "cresselia", "tornadus", "thundurus") }

    val ruins: List<Ruin> by lazy {
        listOf(
            Ruin("regi", "Regi chamber", ids("regirock", "regice", "registeel", "regieleki", "regidrago")),
            Ruin("tapu", "Ruins of the Tapu", ids("tapu-koko", "tapu-lele", "tapu-bulu", "tapu-fini")),
            Ruin("ruin", "Shrines of Ruin", ids("wo-chien", "chien-pao", "ting-lu", "chi-yu")),
        )
    }

    val sets: List<SpecialSet> by lazy {
        listOf(
            SpecialSet(id("regigigas"), ids("regirock", "regice", "registeel")),
            SpecialSet(id("landorus"), ids("tornadus", "thundurus")),
            SpecialSet(id("enamorus"), ids("tornadus", "thundurus", "landorus")),
            SpecialSet(id("keldeo"), ids("cobalion", "terrakion", "virizion")),
            SpecialSet(id("calyrex"), ids("glastrier", "spectrier")),
            SpecialSet(id("phione"), ids("manaphy", "ditto")),
            SpecialSet(id("pecharunt"), ids("okidogi", "munkidori", "fezandipiti")),
        )
    }

    val lair: List<Int> by lazy { ids("uxie", "mesprit", "azelf", "cobalion", "terrakion", "virizion", "okidogi", "munkidori", "fezandipiti") }

    val keyItems: List<KeyItem> by lazy {
        listOf(
            KeyItem("magma-stone", "Magma Stone", id("heatran"), LifeModule.BASE),
            KeyItem("teal-mask", "Teal Mask", id("ogerpon"), LifeModule.BASE),
            KeyItem("auroraticket", "Aurora Ticket", id("deoxys"), LifeModule.PLAN),
            KeyItem("mystery-egg", "Mystery Egg", id("manaphy"), LifeModule.LINK),
            KeyItem("plasma-card", "Plasma Card", id("genesect"), LifeModule.MINT),
            KeyItem("carbink-jewel", "Carbink Jewel", id("diancie"), LifeModule.MINT),
            KeyItem("iceroot-carrot", "Iceroot Carrot", id("glastrier"), LifeModule.HEAL),
            KeyItem("shaderoot-carrot", "Shaderoot Carrot", id("spectrier"), LifeModule.HEAL),
        )
    }

    val invitations: List<Int> by lazy { ids("hoopa", "victini", "celebi", "jirachi", "marshadow", "shaymin", "darkrai") }

    val wormholes: List<Int> by lazy {
        ids("nihilego", "buzzwole", "pheromosa", "xurkitree", "celesteela", "kartana", "guzzlord", "poipole", "stakataka", "blacephalon")
    }

    val past: List<Int> by lazy {
        ids("great-tusk", "scream-tail", "brute-bonnet", "flutter-mane", "slither-wing", "sandy-shocks", "roaring-moon", "walking-wake", "gouging-fire", "raging-bolt")
    }

    val future: List<Int> by lazy {
        ids("iron-treads", "iron-bundle", "iron-hands", "iron-jugulis", "iron-moth", "iron-thorns", "iron-valiant", "iron-leaves", "iron-boulder", "iron-crown")
    }

    val gifts: List<Int> by lazy { ids("volcanion", "magearna", "zeraora", "zarude", "meltan") }

    val contest: Int by lazy { id("meloetta") }

    val milestones: Map<LifeModule, Int> by lazy {
        mapOf(LifeModule.CARE to id("cosmog"), LifeModule.MINT to id("type-null"), LifeModule.HEAL to id("kubfu"))
    }

    val evolutions: List<Int> by lazy { ids("cosmoem", "silvally", "urshifu", "naganadel", "melmetal") }

    val world: List<Int> by lazy {
        ids(
            "articuno", "zapdos", "moltres", "mewtwo", "mew", "lugia", "ho-oh", "kyogre", "groudon", "rayquaza", "dialga", "palkia", "giratina", "arceus",
            "reshiram", "zekrom", "kyurem", "xerneas", "yveltal", "zygarde", "solgaleo", "lunala", "necrozma", "zacian", "zamazenta", "eternatus",
            "koraidon", "miraidon", "terapagos",
        )
    }

    val table: Map<SpecialWay, List<Int>> by lazy {
        mapOf(
            SpecialWay.WORLD to world,
            SpecialWay.ROAMER to roamers,
            SpecialWay.RUINS to ruins.flatMap { it.speciesIds },
            SpecialWay.SET to sets.map { it.speciesId },
            SpecialWay.LAIR to lair,
            SpecialWay.KEY_ITEM to keyItems.map { it.speciesId },
            SpecialWay.INVITATION to invitations,
            SpecialWay.WORMHOLE to wormholes,
            SpecialWay.PAST to past,
            SpecialWay.FUTURE to future,
            SpecialWay.GIFT to gifts,
            SpecialWay.CONTEST to listOf(contest),
            SpecialWay.MILESTONE to milestones.values.toList(),
            SpecialWay.EVOLUTION to evolutions,
        )
    }

    private val bySpecies: Map<Int, SpecialWay> by lazy { table.flatMap { (way, all) -> all.map { it to way } }.toMap() }

    fun wayOf(speciesId: Int): SpecialWay? = bySpecies[speciesId]

    fun keyItem(speciesId: Int): KeyItem? = keyItems.firstOrNull { it.speciesId == speciesId }

    fun ruin(id: String): Ruin = ruins.firstOrNull { it.id == id } ?: ruins.first()

    fun sealShare(modules: Int): Int = (SEALS * SEAL_FINDS + modules.coerceAtLeast(1) - 1) / modules.coerceAtLeast(1)
}
