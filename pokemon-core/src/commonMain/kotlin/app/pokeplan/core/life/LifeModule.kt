package app.pokeplan.core.life

import app.pokeplan.core.dex.Region
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.core.reward.BaseKind
import app.pokeplan.core.reward.CareKind
import app.pokeplan.core.reward.HealKind
import app.pokeplan.core.reward.KeptModule
import app.pokeplan.core.reward.LinkMoment
import app.pokeplan.core.reward.MintKind

/**
 * The six life modules, equal to each other (owner, 22 December 2026; `POKEMON_ECOSYSTEM.md` 10.1A). Everything the game knows
 * about a module is its row here, so no rule needs to name PLAN to work. GEAR pays no Pokémon and WORLD is the game itself.
 */
enum class LifeModule(val id: String, val label: String, val partyId: String, val region: Region) {
    PLAN("plan", "Plan", PartyIds.PLAN, Region.PLAN),
    CARE("care", "Care", PartyIds.CARE, Region.CARE),
    HEAL("heal", "Heal", PartyIds.HEAL, Region.HEAL),
    MINT("mint", "Mint", PartyIds.MINT, Region.MINT),
    BASE("home", "Base", PartyIds.BASE, Region.BASE),
    LINK("link", "Link", PartyIds.LINK, Region.LINK),
    ;

    companion object {
        fun of(id: String): LifeModule? = entries.firstOrNull { it.id == id }

        fun of(module: KeptModule): LifeModule? = when (module) {
            KeptModule.CARE -> CARE
            KeptModule.HEAL -> HEAL
            KeptModule.MINT -> MINT
            KeptModule.BASE -> BASE
            KeptModule.LINK -> LINK
            KeptModule.PLAN -> PLAN
            KeptModule.GEAR -> null
        }
    }
}

/** How big a thing was, the same scale in every module: a quick record, something done, something rare. [points] are trainer points outside PLAN's ranks. */
enum class LifeWeight(val id: String, val points: Int) {
    QUICK("quick", 2), DONE("done", 4), RARE("rare", 6);

    companion object {
        fun of(kind: CareKind): LifeWeight = when (kind) {
            CareKind.ROUTINE, CareKind.PLAY -> QUICK
            CareKind.CALM_BREAK, CareKind.SKILL -> DONE
            CareKind.WEEKLY_RHYTHM -> RARE
        }

        fun of(kind: HealKind): LifeWeight = when (kind) {
            HealKind.ACTIVITY -> DONE
            HealKind.PARTICIPATION, HealKind.STEPS, HealKind.IMPORT -> QUICK
        }

        fun of(kind: MintKind): LifeWeight = when (kind) {
            MintKind.LOGGED -> QUICK
            MintKind.RECONCILED, MintKind.REVIEW -> RARE
        }

        fun of(kind: BaseKind): LifeWeight = when (kind) {
            BaseKind.CHORE -> DONE
            BaseKind.MAINTENANCE -> RARE
        }

        @Suppress("UNUSED_PARAMETER")
        fun of(kind: LinkMoment): LifeWeight = DONE

        /** A PLAN task by its rank tier: E and D are quick, C is done, B and A are rare. */
        fun ofTask(tier: Int): LifeWeight = when {
            tier >= 4 -> RARE
            tier == 3 -> DONE
            else -> QUICK
        }
    }
}
