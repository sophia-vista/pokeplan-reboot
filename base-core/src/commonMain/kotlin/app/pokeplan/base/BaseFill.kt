package app.pokeplan.base

import app.pokeplan.kit.FillCard
import app.pokeplan.kit.FillChoice
import app.pokeplan.kit.FillEntry

object BaseFill {
    const val MAX_CARDS = 30

    fun cards(data: BaseData): List<FillCard> {
        val supplies = data.supplies.filter { !it.archived && it.name.isNotBlank() }.sortedByDescending { it.updatedMillis }
        val areas = data.areas.filter { !it.archived }.map { FillChoice(it.id, it.name) }
        val amounts = supplies.filter { it.quantityMilli == null }.map { s ->
            FillCard(
                id = "BASE:${s.id}:quantity", module = "BASE", title = s.name,
                detail = s.category,
                question = if (s.unit.isBlank()) "How many are there?" else "How many ${s.unit} are there?",
                entry = FillEntry.NUMBER, maxText = 12,
            )
        }
        val places = if (areas.isEmpty()) emptyList() else supplies.filter { it.areaId == null }.map { s ->
            FillCard(
                id = "BASE:${s.id}:area", module = "BASE", title = s.name,
                detail = s.category, question = "Where is it kept?",
                entry = FillEntry.PICK, choices = areas,
            )
        }
        return (amounts + places).take(MAX_CARDS)
    }
}
