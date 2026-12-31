package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.FormInfo
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.pokemon.FormRoutes
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.Moveset
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.pokemon.StatSpread
import kotlin.random.Random
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class AceStats(val hp: Int = 0, val atk: Int = 0, val def: Int = 0, val spa: Int = 0, val spd: Int = 0, val spe: Int = 0)

@Serializable
data class AceSet(
    val num: Int,
    val form: String,
    val name: String = "",
    val moves: List<String> = emptyList(),
    val ability: String = "",
    val nature: String = "",
    val level: Int = 50,
    val tera: String = "",
    val mega: String = "",
    val band: Boolean = false,
    val ivs: AceStats = AceStats(),
    val evs: AceStats = AceStats(),
)

@Serializable
data class AceMon(val set: AceSet, val owned: String = "", val shiny: Boolean = false) {
    val info: FormInfo get() = Dex.form(set.form) ?: Dex.defaultForm(set.num)
}

@Serializable
data class AceBattle(val foe: String, val seed: Int = 0, val team: List<AceMon> = emptyList(), val choices: List<String> = emptyList(), val won: Boolean? = null)

@Serializable
data class AceState(
    val seed: Long = 0,
    val draws: Int = 0,
    val foes: List<String> = emptyList(),
    val rounds: List<List<Int>> = emptyList(),
    val battle: AceBattle? = null,
    val titles: Int = 0,
    val prized: Boolean = false,
    val last: List<String> = emptyList(),
) {
    val champion: Boolean get() = rounds.size == AceTournament.ROUNDS && rounds.last() == listOf(AceTournament.YOU)
    val out: Boolean get() = rounds.isNotEmpty() && AceTournament.YOU !in rounds.last()
    val running: Boolean get() = foes.size == AceTournament.ENTRANTS - 1 && !champion && !out
    val round: Int get() = rounds.size
}

@Serializable
data class AceRequest(val key: String, val seed: Int, val slips: Int, val mine: List<AceSet>, val foe: List<AceSet>, val choices: List<String>)

@Serializable
data class AceSide(
    val slot: Int = 0,
    val hp: Int = 0,
    val maxhp: Int = 1,
    val fainted: Boolean = false,
    val active: Boolean = false,
    val status: String = "",
    val order: Int = 1,
    val tera: String = "",
    val changes: String = "",
    val details: List<String> = emptyList(),
    val types: String = "",
    val mega: Boolean = false,
    val maxed: Boolean = false,
    val teraType: String = "",
)

@Serializable
data class AceMoveInfo(val type: String = "", val match: String = "", val summary: String = "", val description: String = "")

@Serializable
data class AceMove(
    val name: String = "",
    val pp: Int = 0,
    val maxpp: Int = 0,
    val disabled: Boolean = false,
    val info: AceMoveInfo = AceMoveInfo(),
    val maxName: String = "",
    val maxDisabled: Boolean = false,
    val maxInfo: AceMoveInfo? = null,
) {
    fun shown(maxed: Boolean): AceMove = if (maxed && maxName.isNotEmpty()) {
        copy(name = maxName, disabled = maxDisabled, info = maxInfo ?: info)
    } else this
}

@Serializable
data class AceView(
    val turn: Int = 0,
    val told: List<String> = emptyList(),
    val mine: List<AceSide> = emptyList(),
    val foe: List<AceSide> = emptyList(),
    val moves: List<AceMove> = emptyList(),
    val field: List<String> = emptyList(),
    val history: List<String> = emptyList(),
    val canMax: Boolean = false,
    val canMega: Boolean = false,
    val canTera: Boolean = false,
    val trapped: Boolean = false,
    val mustSwitch: Boolean = false,
    val over: Boolean = false,
    val won: Boolean = false,
    val accepted: Boolean = false,
    val error: String? = null,
)

fun interface AceEngine {
    suspend fun run(request: String): String
}

object AceTournament {
    const val YOU = 0
    const val ENTRANTS = 8
    const val ROUNDS = 3
    const val TEAM = 3
    const val LEVEL = 50
    const val PRIZE = Items.ABILITY_PATCH
    private const val FULL_IV = 31
    private val FOE_IVS = listOf(12, 22, FULL_IV)
    private val SLIPS = listOf(30, 15, 0)

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun draw(state: AceState, now: Long): AceState {
        val seed = if (state.seed == 0L) now else state.seed
        val draws = state.draws + 1
        val foes = AceFoes.all.shuffled(Random(seed * 31 + draws)).take(ENTRANTS - 1).map { it.id }
        return state.copy(seed = seed, draws = draws, foes = foes, rounds = emptyList(), battle = null)
    }

    fun foe(state: AceState, slot: Int): AceFoe = AceFoes.get(state.foes[slot - 1])

    fun matches(state: AceState, round: Int = state.round.coerceAtMost(ROUNDS - 1)): List<List<Int>> =
        (if (round == 0) (0 until ENTRANTS).toList() else state.rounds[round - 1]).chunked(2)

    fun opponent(state: AceState): AceFoe? =
        if (!state.running) null else matches(state).firstOrNull { YOU in it }?.firstOrNull { it != YOU }?.let { foe(state, it) }

    fun type(foe: AceFoe): PokemonType? =
        foe.forms.flatMap { it.types }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.takeIf { it.value > 1 }?.key

    private fun plain(name: String): String = name.lowercase().filter { it.isLetterOrDigit() }

    private val typesByName: Map<String, PokemonType> by lazy { Dex.moves.associate { plain(it.name) to it.type } }

    fun type(mon: AceMon, move: AceMove): PokemonType? {
        PokemonType.entries.firstOrNull { it.name.equals(move.info.type, ignoreCase = true) }?.let { return it }
        val wanted = plain(move.name)
        return mon.set.moves.firstOrNull { plain(it) == wanted }?.let(Dex::move)?.type ?: typesByName[wanted]
    }

    private fun stats(spread: StatSpread): AceStats =
        AceStats(spread.hp, spread.attack, spread.defense, spread.spAttack, spread.spDefense, spread.speed)

    fun copy(p: OwnedPokemon): AceMon = AceMon(
        AceSet(
            num = p.speciesId, form = p.formIdentifier, name = Dex.species(p.speciesId).name,
            moves = Moveset.active(p.copy(level = maxOf(p.level, LEVEL))).map { it.identifier },
            ability = p.ability, nature = p.nature.name, level = LEVEL, tera = (p.teraType ?: p.form.types.first()).name,
            mega = FormRoutes.megaForm(p)?.identifier.orEmpty(), band = p.heldItem == Items.DYNAMAX_BAND,
            ivs = stats(p.ivs), evs = stats(p.evs),
        ),
        p.id, p.isShiny,
    )

    fun stock(form: FormInfo, iv: Int = FULL_IV): AceMon = AceMon(
        AceSet(
            num = form.speciesId, form = form.identifier, name = Dex.species(form.speciesId).name,
            moves = MaisonMoves.best(form).map { it.identifier }, ability = form.abilities.firstOrNull().orEmpty(),
            nature = "SERIOUS", level = LEVEL, tera = form.types.first().name,
            ivs = AceStats(iv, iv, iv, iv, iv, iv),
        ),
    )

    fun filled(own: List<AceMon>, seed: Int): List<AceMon> {
        val used = own.map { it.set.num }.toSet()
        val rentals = Maison.RENTALS.filter { it !in used }.shuffled(Random(seed)).take(TEAM - own.size.coerceAtMost(TEAM))
        return own.take(TEAM) + rentals.map { stock(Dex.defaultForm(it)) }
    }

    private fun battleSeed(state: AceState): Int = ((state.seed * 1_000_003 + state.draws * 8_191L + state.round) and 0x7fffffffL).toInt()

    fun start(state: AceState, own: List<AceMon>): AceState {
        val foe = opponent(state) ?: return state
        if (state.battle != null && state.battle.won == null) return state
        val seed = battleSeed(state)
        return state.copy(battle = AceBattle(foe.id, seed, filled(own, seed)), last = own.map { it.owned }.filter { it.isNotEmpty() })
    }

    fun request(state: AceState, choices: List<String>): AceRequest? {
        val battle = state.battle ?: return null
        val round = (if (battle.won == null) state.round else state.round - 1).coerceIn(0, ROUNDS - 1)
        val foes = AceFoes.get(battle.foe).forms.map { stock(it, FOE_IVS[round]).set }
        return AceRequest("${battle.seed}:${battle.foe}", battle.seed, SLIPS[round], battle.team.map { it.set }, foes, choices)
    }

    suspend fun run(engine: AceEngine, request: AceRequest): AceView =
        json.decodeFromString(AceView.serializer(), engine.run(json.encodeToString(AceRequest.serializer(), request)))

    fun record(state: AceState, choice: String, view: AceView): AceState {
        val battle = state.battle ?: return state
        if (battle.won != null || !view.accepted) return state
        val next = state.copy(battle = battle.copy(choices = battle.choices + choice))
        return if (view.over) settle(next, view.won) else next
    }

    fun settle(state: AceState, won: Boolean): AceState {
        val battle = state.battle ?: return state
        if (battle.won != null || !state.running) return state
        val random = Random(battleSeed(state) + 1)
        val winners = matches(state).map { pair ->
            if (YOU in pair) { if (won) YOU else pair.first { it != YOU } } else pair[random.nextInt(pair.size)]
        }
        val after = state.copy(rounds = state.rounds + listOf(winners), battle = battle.copy(won = won))
        return if (after.champion) after.copy(titles = after.titles + 1) else after
    }

    fun leave(state: AceState): AceState = state.copy(battle = null)
}
