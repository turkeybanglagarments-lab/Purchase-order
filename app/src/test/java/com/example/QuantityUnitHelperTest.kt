package com.example

import com.example.util.QuantityUnitHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuantityUnitHelperTest {

    @Test
    fun `combines and formats 1 Kg 500 Gram accurately`() {
        val qty = QuantityUnitHelper.combineMainAndSub("1", "500", "Kg")
        assertEquals(1.5, qty!!, 0.0001)
        assertEquals("1.5", QuantityUnitHelper.formatExact(qty))
        assertEquals("1 Kg 500 Gram", QuantityUnitHelper.formatWithCompound(qty, "Kg"))
        assertEquals("1 Kg 500g", QuantityUnitHelper.compoundHintOrNull(qty, "Kg"))

        val (mainStr, subStr) = QuantityUnitHelper.splitToMainAndSub(1.5, "Kg")
        assertEquals("1", mainStr)
        assertEquals("500", subStr)
    }

    @Test
    fun `parses fractional expressions and compound text`() {
        assertEquals(1.5, QuantityUnitHelper.parseFlexibleQuantity("1 kg 500 gram", "Kg")!!, 0.0001)
        assertEquals(0.5, QuantityUnitHelper.parseFlexibleQuantity("500 gram", "Kg")!!, 0.0001)
        assertEquals(1.25, QuantityUnitHelper.parseFlexibleQuantity("1 litre 250 ml", "Litre")!!, 0.0001)
        assertEquals(1.5, QuantityUnitHelper.parseFlexibleQuantity("1 dozen 6 pcs", "Dozen")!!, 0.0001)
        assertEquals(0.5, QuantityUnitHelper.parseFlexibleQuantity("1/2")!!, 0.0001)
        assertEquals(1.5, QuantityUnitHelper.parseFlexibleQuantity("1 1/2")!!, 0.0001)
        assertEquals(1.125, QuantityUnitHelper.parseFlexibleQuantity("1.125")!!, 0.0001)
    }

    @Test
    fun `formats 3-decimal weights and sub-kilogram grams properly`() {
        assertEquals("1.125", QuantityUnitHelper.formatExact(1.125))
        assertEquals("1 Kg 125 Gram", QuantityUnitHelper.formatWithCompound(1.125, "Kg"))
        assertEquals("500 Gram", QuantityUnitHelper.formatWithCompound(0.5, "Kg"))
        assertEquals("1 Litre 250 ml", QuantityUnitHelper.formatWithCompound(1.25, "Litre"))
        assertEquals("1 Dozen 6 Pcs", QuantityUnitHelper.formatWithCompound(1.5, "Dozen"))
        assertNull(QuantityUnitHelper.compoundHintOrNull(2.0, "Kg"))
    }
}
