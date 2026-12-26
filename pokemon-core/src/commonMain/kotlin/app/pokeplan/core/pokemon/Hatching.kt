package app.pokeplan.core.pokemon

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.Gender
import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.dex.HatchRules
import app.pokeplan.core.dex.Region
import app.pokeplan.core.dex.Egg
import app.pokeplan.core.dex.Rarity
import kotlin.random.Random

object Hatching {
    fun hatch(
        id: String,
        effortMinutes: Int,
        deepFocus: Boolean,
        region: Region,
        partySize: Int,
        nowMillis: Long,
        rng: Random = Random,
        shinyMultiplier: Double = 1.0,
        needs: CollectionNeeds? = null,
    ): OwnedPokemon {
        val rarity = Egg.rates(effortMinutes, deepFocus).roll(rng)
        return hatchAtRarity(id, rarity, region, partySize, nowMillis, effortMinutes, rng, shinyMultiplier, needs)
    }

    fun hatchAtRarity(
        id: String,
        rarity: Rarity,
        region: Region,
        partySize: Int,
        nowMillis: Long,
        sessionMinutes: Int,
        rng: Random = Random,
        shinyMultiplier: Double = 1.0,
        needs: CollectionNeeds? = null,
    ): OwnedPokemon = create(id, HatchRules.roll(region, rarity, rng, needs), partySize, nowMillis, sessionMinutes, rng, shinyMultiplier, needs)

    fun create(
        id: String,
        option: HatchOption,
        partySize: Int,
        nowMillis: Long,
        sessionMinutes: Int,
        rng: Random,
        shinyMultiplier: Double = 1.0,
        needs: CollectionNeeds? = null,
        shinyBoost: Double = 1.0,
    ): OwnedPokemon {
        val species = Dex.species(option.speciesId)
        val form = checkNotNull(Dex.form(option.formIdentifier)) { "unknown form ${option.formIdentifier}" }
        val abilities = form.abilities.ifEmpty { listOfNotNull(form.hiddenAbility) }
        val cosmetic = CosmeticForms.rolled(species.id).let { forms ->
            if (forms.isEmpty()) null else {
                val all = listOf<String?>(null) + forms
                val open = needs?.missingFirst(species.id, all) { listOf(CollectionSlots.key(species.id, form.identifier, it, false)) } ?: all
                open[rng.nextInt(open.size)]
            }
        }
        val nature = Nature.random(rng)
        return OwnedPokemon(
            id = id,
            speciesId = species.id,
            formIdentifier = form.identifier,
            nickname = species.name,
            nature = nature,
            originalNature = nature,
            ability = abilities[rng.nextInt(abilities.size)],
            gender = species.femaleEighths?.let { eighths ->
                val rolled = if (rng.nextInt(8) < eighths) Gender.FEMALE else Gender.MALE
                if (needs == null || !CollectionSlots.gendered(species.id)) rolled
                else needs.missingFirst(species.id, listOf(Gender.MALE, Gender.FEMALE)) { listOf(CollectionSlots.key(species.id, form.identifier, null, it == Gender.FEMALE)) }.singleOrNull() ?: rolled
            },
            ivs = StatSpread.random(StatCalculator.MAX_IV, rng),
            isShiny = Shiny.roll(rng, sessionMinutes, shinyMultiplier, needs?.growth(species.id) ?: 0.0, shinyBoost),
            friendship = species.baseFriendship,
            cosmeticForm = cosmetic,
            personality = rng.nextInt(PERSONALITY_RANGE),
            inParty = partySize < OwnedPokemon.PARTY_SIZE,
            caughtAtMillis = nowMillis,
        )
    }

    const val PERSONALITY_RANGE = 65536
}
