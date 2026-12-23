package app.pokeplan.base

import app.pokeplan.kit.FillEntry
import kotlin.test.Test
import kotlin.test.assertEquals

class BaseFillTest {
    @Test fun aSupplyWithoutAnAmountGetsANumberCard() {
        val data = BaseData(supplies = listOf(Supply("s1", "Rice", unit = "kg"), Supply("s2", "Soap", quantityMilli = 2000), Supply("s3", "Old", archived = true)))
        val card = BaseFill.cards(data).single()
        assertEquals("BASE:s1:quantity", card.id)
        assertEquals(FillEntry.NUMBER, card.entry)
        assertEquals("How many kg are there?", card.question)
    }

    @Test fun aSupplyWithoutAnAreaGetsAPickCard() {
        val data = BaseData(areas = listOf(BaseArea("a1", "Kitchen"), BaseArea("a2", "Attic", archived = true)), supplies = listOf(Supply("s1", "Rice", quantityMilli = 1000), Supply("s2", "Soap", quantityMilli = 1000, areaId = "a1")))
        val card = BaseFill.cards(data).single()
        assertEquals("BASE:s1:area", card.id)
        assertEquals(FillEntry.PICK, card.entry)
        assertEquals(listOf("Kitchen"), card.choices.map { it.label })
    }

    @Test fun noUnitAsksPlainly() {
        assertEquals("How many are there?", BaseFill.cards(BaseData(supplies = listOf(Supply("s", "Eggs")))).single().question)
    }
}
