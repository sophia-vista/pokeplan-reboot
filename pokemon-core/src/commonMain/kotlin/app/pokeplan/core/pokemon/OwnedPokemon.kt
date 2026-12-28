package app.pokeplan.core.pokemon

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.FormInfo
import app.pokeplan.core.dex.Gender
import app.pokeplan.core.dex.MoveInfo
import app.pokeplan.core.dex.SpeciesInfo
import app.pokeplan.core.dex.PokemonType
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@Serializable
data class PastEvolution(val fromSpeciesId: Int, val toSpeciesId: Int, val atMillis: Long)

@Serializable
data class OwnedPokemon(
    val id: String,
    val speciesId: Int,
    val formIdentifier: String,
    val nickname: String,
    val nature: Nature,
    val ability: String,
    val gender: Gender?,
    val ivs: StatSpread,
    val evs: StatSpread = StatSpread.ZERO,
    val level: Int = 1,
    val candyProgress: Int = 0,
    val totalCandies: Int = 0,
    @OptIn(ExperimentalSerializationApi::class) @EncodeDefault(EncodeDefault.Mode.NEVER) val xp: Int = 0,
    val friendship: Int = FriendshipRules.START,
    val isShiny: Boolean = false,
    val heldItem: String? = null,
    @OptIn(ExperimentalSerializationApi::class) @EncodeDefault(EncodeDefault.Mode.NEVER) val moves: List<String> = emptyList(),
    val teraType: PokemonType? = null,
    val cosmeticForm: String? = null,
    val personality: Int = 0,
    val inParty: Boolean,
    val caughtAtMillis: Long,
    val partyId: String = PartyIds.PLAN,
    @OptIn(ExperimentalSerializationApi::class) @EncodeDefault(EncodeDefault.Mode.NEVER) val originalNature: Nature? = null,
    @OptIn(ExperimentalSerializationApi::class) @EncodeDefault(EncodeDefault.Mode.NEVER) val evolutions: List<PastEvolution> = emptyList(),
    @OptIn(ExperimentalSerializationApi::class) @EncodeDefault(EncodeDefault.Mode.NEVER) val ball: String? = null,
) {
    init {
        require(level in 1..CandyRules.MAX_LEVEL) { "level $level" }
        require(ivs.values.all { it in 0..StatCalculator.MAX_IV }) { "IVs $ivs" }
        require(evs.values.all { it in 0..StatCalculator.MAX_EV_PER_STAT } && evs.total <= StatCalculator.MAX_EV_TOTAL) { "EVs $evs" }
        require(friendship in 0..FriendshipRules.MAX) { "friendship $friendship" }
    }

    val species: SpeciesInfo get() = Dex.species(speciesId)

    val form: FormInfo get() = checkNotNull(Dex.form(formIdentifier)) { "unknown form $formIdentifier" }

    val shownForm: FormInfo get() = FormRoutes.shownForm(this)

    val stats: StatSpread get() = StatCalculator.compute(form.stats, ivs, evs, level, nature)

    val activeMoves: List<MoveInfo> get() = Moveset.active(this)

    val perkTypes: List<PokemonType> get() = teraType?.let { listOf(it) } ?: form.types

    val bondStyle: BondStyle get() = nature.bondStyle

    val canFeed: Boolean get() = level < CandyRules.MAX_LEVEL

    fun candiesNeeded(partnerLevel: Int = level): Int = CandyRules.candiesNeeded(level, partnerLevel, species.growthPercent)

    fun raisedOneLevel(): OwnedPokemon {
        check(canFeed) { "$nickname is already level ${CandyRules.MAX_LEVEL}" }
        val max = level + 1 == CandyRules.MAX_LEVEL
        return copy(level = level + 1, candyProgress = if (max) 0 else candyProgress, xp = if (max) 0 else xp)
            .gainFriendship(FriendshipRules.Source.LEVEL_UP)
    }

    fun feedRareCandy(partnerLevel: Int = level): OwnedPokemon {
        check(canFeed) { "$nickname is already level ${CandyRules.MAX_LEVEL}" }
        val progress = candyProgress + 1
        val fed = copy(totalCandies = totalCandies + 1)
        return if (progress >= candiesNeeded(partnerLevel)) {
            fed.copy(level = level + 1, candyProgress = 0)
                .gainFriendship(FriendshipRules.Source.LEVEL_UP)
        } else {
            fed.copy(candyProgress = progress)
        }
    }

    fun candiesTo(target: Int, partnerLevel: Int = level): Int {
        val growth = species.growthPercent
        return (level until target.coerceAtMost(CandyRules.MAX_LEVEL)).sumOf { at ->
            val full = CandyRules.candiesNeeded(at, partnerLevel, growth)
            if (at == level) maxOf(1, full - candyProgress) else full
        }
    }

    fun raisedTo(target: Int, partnerLevel: Int = level): OwnedPokemon {
        val to = target.coerceAtMost(CandyRules.MAX_LEVEL)
        if (to <= level) return this
        val grown = friendship + (to - level) * FriendshipRules.amount(FriendshipRules.Source.LEVEL_UP, bondStyle)
        return copy(level = to, candyProgress = 0, totalCandies = totalCandies + candiesTo(to, partnerLevel), friendship = grown.coerceAtMost(FriendshipRules.MAX))
    }

    fun gainXp(points: Int, partnerLevel: Int = level): OwnedPokemon {
        if (points <= 0 || !canFeed) return this
        var p = this
        var pending = xp + points
        while (pending >= CandyRules.XP_PER_CANDY && p.canFeed) {
            pending -= CandyRules.XP_PER_CANDY
            val progress = p.candyProgress + 1
            p = if (progress >= p.candiesNeeded(partnerLevel)) p.copy(level = p.level + 1, candyProgress = 0).gainFriendship(FriendshipRules.Source.LEVEL_UP)
            else p.copy(candyProgress = progress)
        }
        return p.copy(xp = if (p.canFeed) pending else 0)
    }

    fun gainFriendship(source: FriendshipRules.Source): OwnedPokemon =
        copy(friendship = (friendship + FriendshipRules.amount(source, bondStyle)).coerceAtMost(FriendshipRules.MAX))

    fun gainEv(stat: Stat, points: Int): OwnedPokemon {
        val room = minOf(StatCalculator.MAX_EV_PER_STAT - evs[stat], StatCalculator.MAX_EV_TOTAL - evs.total)
        return copy(evs = evs.with(stat, evs[stat] + points.coerceIn(0, maxOf(room, 0))))
    }

    fun withNickname(name: String): OwnedPokemon = copy(nickname = name.trim().ifEmpty { species.name })

    fun withHeldItem(item: String?): OwnedPokemon = copy(heldItem = item)

    fun withMoves(identifiers: List<String>): OwnedPokemon = copy(moves = identifiers)

    fun withNature(nature: Nature): OwnedPokemon = copy(nature = nature)

    fun withAbility(ability: String): OwnedPokemon = copy(ability = ability)

    fun withIv(stat: Stat, value: Int): OwnedPokemon = copy(ivs = ivs.with(stat, value))

    fun withTeraType(type: PokemonType?): OwnedPokemon = copy(teraType = type)

    fun evolvedInto(speciesId: Int, formIdentifier: String): OwnedPokemon {
        val old = form
        val next = checkNotNull(Dex.form(formIdentifier)) { "unknown form $formIdentifier" }
        val slot = old.abilities.indexOf(ability)
        val newAbility = when {
            slot in next.abilities.indices -> next.abilities[slot]
            ability in next.abilities -> ability
            ability == old.hiddenAbility && next.hiddenAbility != null -> next.hiddenAbility
            else -> next.abilities.firstOrNull() ?: next.hiddenAbility ?: ability
        }
        val oldName = Dex.species(this.speciesId).name
        return copy(
            speciesId = speciesId,
            formIdentifier = formIdentifier,
            nickname = if (nickname == oldName) Dex.species(speciesId).name else nickname,
            ability = newAbility,
            cosmeticForm = CosmeticForms.carryOver(cosmeticForm, speciesId),
        )
    }

    companion object {
        const val PARTY_SIZE = 6
    }
}

object PartyIds {
    const val PLAN = "plan"
    const val CARE = "care"
    const val HEAL = "heal"
    const val MINT = "mint"
    const val BASE = "home"
    const val LINK = "link"
    private const val PERSON = "person:"

    fun person(personId: String): String = PERSON + personId

    fun isPerson(partyId: String?): Boolean = partyId?.startsWith(PERSON) == true

}
