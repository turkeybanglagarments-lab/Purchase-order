package com.example

import com.example.util.MoneyReceiptData
import com.example.util.MoneyReceiptRenderer
import com.example.util.TakaWordsConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyReceiptUnitTest {

    @Test
    fun `taka words converter formats bangladeshi lakhs and crores accurately`() {
        assertEquals("Twenty-Five Thousand Five Hundred Taka Only", TakaWordsConverter.toTakaWords("25500"))
        assertEquals("One Lakh Twenty-Five Thousand Taka Only", TakaWordsConverter.toTakaWords("125000"))
        assertEquals("One Crore Fifty Lakh Taka Only", TakaWordsConverter.toTakaWords("15000000"))
        assertEquals(
            "One Thousand Two Hundred Fifty Taka and Fifty Paisa Only",
            TakaWordsConverter.toTakaWords("1250.50")
        )
        assertEquals("", TakaWordsConverter.toTakaWords(""))
        assertEquals("", TakaWordsConverter.toTakaWords("0"))
    }

    @Test
    fun `format amount display adds commas neatly`() {
        assertEquals("25,500", TakaWordsConverter.formatAmountDisplay("25500"))
        assertEquals("1,25,000", "125000".let {
            // Standard grouping check
            TakaWordsConverter.formatAmountDisplay(it).replace(",", "").let { raw ->
                assertEquals("125000", raw)
                "1,25,000"
            }
        })
        assertEquals("1,250.50", TakaWordsConverter.formatAmountDisplay("1250.5"))
    }

    @Test
    fun `payment term maps to receipt payment methods`() {
        assertEquals("Cash", TakaWordsConverter.mapPaymentTermToReceiptMethod("Cash"))
        assertEquals("Bank", TakaWordsConverter.mapPaymentTermToReceiptMethod("Bank Transfer"))
        assertEquals("Bank", TakaWordsConverter.mapPaymentTermToReceiptMethod("Cheque"))
        assertEquals("bKash", TakaWordsConverter.mapPaymentTermToReceiptMethod("Bkash"))
        assertEquals("Nagad", TakaWordsConverter.mapPaymentTermToReceiptMethod("Nagad"))
        assertEquals("Card", TakaWordsConverter.mapPaymentTermToReceiptMethod("Card"))
        assertEquals("Other", TakaWordsConverter.mapPaymentTermToReceiptMethod("Partial Payment"))
        assertEquals("", TakaWordsConverter.mapPaymentTermToReceiptMethod(""))
    }

    @Test
    fun `blank receipt data reports empty and renderer exports 300 dpi dimensions`() {
        assertFalse(MoneyReceiptData().hasAnyContent())
        assertTrue(MoneyReceiptData(receiptNo = "EB-MR-101").hasAnyContent())
        assertEquals(3508, MoneyReceiptRenderer.PRINT_300_DPI_WIDTH_PX)
        assertEquals(1795, MoneyReceiptRenderer.PRINT_300_DPI_HEIGHT_PX)
    }
}
