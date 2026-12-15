package com.example

import com.example.data.local.OrderStockStatus
import com.example.data.local.StockItemEntity
import com.example.data.local.StockMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StockMathTest {

    @Test
    fun `variantKey normalizes case and whitespace cleanly`() {
        val k1 = StockMath.buildVariantKey("  Paper   Cup ", " white ", " Small ", " pcs ")
        val k2 = StockMath.buildVariantKey("paper cup", "White", "small", "Pcs")
        assertEquals(k1, k2)
        assertEquals("paper cup|white|small|pcs", k1)
    }

    @Test
    fun `adding and deducting waste updates both waste and good stock balance`() {
        val initial = StockItemEntity(
            variantKey = "paper cup|white|small|pcs",
            productName = "Paper Cup",
            colour = "White",
            size = "Small",
            unit = "Pcs",
            receivedQty = 100.0,
            wasteQty = 0.0,
            unitPrice = 5.0
        )
        assertEquals(100.0, initial.availableQty, 0.001)

        // Add 12 waste
        val (wasteAfterAdd, deltaAdd) = StockMath.applyWasteDelta(initial.wasteQty, 12.0)
        assertEquals(12.0, wasteAfterAdd, 0.001)
        assertEquals(12.0, deltaAdd, 0.001)

        val afterAdd = initial.copy(wasteQty = wasteAfterAdd)
        assertEquals(88.0, afterAdd.availableQty, 0.001)
        assertEquals(440.0, afterAdd.availableValue, 0.001)
        assertEquals(60.0, afterAdd.wasteValue, 0.001)

        // Minus 5 waste (e.g. recovered/adjusted)
        val (wasteAfterMinus, deltaMinus) = StockMath.applyWasteDelta(afterAdd.wasteQty, -5.0)
        assertEquals(7.0, wasteAfterMinus, 0.001)
        assertEquals(-5.0, deltaMinus, 0.001)

        val afterMinus = afterAdd.copy(wasteQty = wasteAfterMinus)
        assertEquals(93.0, afterMinus.availableQty, 0.001)

        // Minus more than remaining waste clamps cleanly to 0
        val (wasteClamped, actualClampedDelta) = StockMath.applyWasteDelta(afterMinus.wasteQty, -20.0)
        assertEquals(0.0, wasteClamped, 0.001)
        assertEquals(-7.0, actualClampedDelta, 0.001)
    }

    @Test
    fun `weighted unit price and low stock threshold calculate accurately`() {
        val avg = StockMath.calculateWeightedUnitPrice(
            currentAvailableQty = 10.0,
            currentUnitPrice = 100.0,
            addedQty = 10.0,
            addedUnitPrice = 120.0
        )
        assertEquals(110.0, avg, 0.001)

        val lowItem = StockItemEntity(
            variantKey = "white sugar|white|1kg|bag",
            productName = "White Sugar",
            receivedQty = 15.0,
            wasteQty = 10.0,
            minStockAlert = 6.0
        )
        assertTrue(lowItem.isLowStock)

        val healthyItem = lowItem.copy(wasteQty = 5.0)
        assertFalse(healthyItem.isLowStock)
        assertEquals(OrderStockStatus.PENDING, OrderStockStatus.normalize(null))
        assertEquals(OrderStockStatus.RECEIVED, OrderStockStatus.normalize("received"))
    }

    @Test
    fun `parseMultiValueTokens splits commas semicolons pipes and deduplicates case insensitively`() {
        assertEquals(listOf("White", "brown", "BLACK"), StockMath.parseMultiValueTokens("White, brown; BLACK | white", "Standard"))
        assertEquals(listOf("N/A"), StockMath.parseMultiValueTokens("N/A", "Standard"))
        assertEquals(listOf("Standard"), StockMath.parseMultiValueTokens("  , ;  ", "Standard"))
    }

    @Test
    fun `buildColourSizeCombinations generates cartesian product and distinct variant keys`() {
        val combos = StockMath.buildColourSizeCombinations(
            colours = listOf("White", "Brown", "white"),
            sizes = listOf("Small", "Large")
        )
        assertEquals(
            listOf(
                "White" to "Small",
                "White" to "Large",
                "Brown" to "Small",
                "Brown" to "Large"
            ),
            combos
        )
        val keys = combos.map { (c, s) -> StockMath.buildVariantKey("Paper Cup", c, s, "Pcs") }.distinct()
        assertEquals(4, keys.size)
    }
}
