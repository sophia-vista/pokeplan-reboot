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

    @Test fun noUnitAsksPlainly() {
        assertEquals("How many are there?", BaseFill.cards(BaseData(supplies = listOf(Supply("s", "Eggs")))).single().question)
    }
}
