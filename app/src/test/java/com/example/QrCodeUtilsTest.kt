package com.example

import com.example.data.local.CompanyProfileEntity
import com.example.data.local.PurchaseOrderEntity
import com.example.data.local.PurchaseOrderItemEntity
import com.example.data.local.PurchaseOrderWithItems
import com.example.ui.viewmodel.DraftPoItem
import com.example.ui.viewmodel.DraftPurchaseOrderState
import com.example.util.QrCodeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrCodeUtilsTest {

    @Test
    fun encodeAndDecodeDraftRoundTripPreservesOrderSummary() {
        val company = CompanyProfileEntity(companyName = "TB Trading Ltd")
        val draft = DraftPurchaseOrderState(
            poNumber = "TB-PO-261115-0930",
            orderDateMillis = 1763199000000L,
            deliveryDateText = "20 Nov 2026",
            notes = "Urgent batch",
            discountText = "100",
            vatPercentText = "5",
            items = listOf(
                DraftPoItem(
                    productName = "White Sugar",
                    supplierName = "Meghna Foods",
                    colour = "Crystal White",
                    size = "50 Kg",
                    quantity = 10.0,
                    unit = "Bag",
                    unitPrice = 620.0
                ),
                DraftPoItem(
                    productName = "Paper Straw",
                    supplierName = "Eco Pack BD",
                    colour = "Kraft",
                    size = "6x210mm",
                    quantity = 5.0,
                    unit = "Box",
                    unitPrice = 300.0
                )
            )
        )

        val encoded = QrCodeUtils.encodeFromDraft(company, draft)
        assertTrue(encoded.contains("\"app\":\"TB_PO\""))

        val matrix = QrCodeUtils.encodeMatrix(encoded, 256)
        assertEquals(256, matrix.width)
        assertEquals(256, matrix.height)

        val decoded = QrCodeUtils.decodePayload(encoded)
        assertNotNull(decoded)
        assertEquals("TB-PO-261115-0930", decoded!!.poNumber)
        assertEquals("TB Trading Ltd", decoded.companyName)
        assertEquals(2, decoded.totalItemCount)
        assertEquals(2, decoded.items.size)
        assertEquals(7700.0, decoded.subtotal, 0.01)
        assertEquals(100.0, decoded.discountAmount, 0.01)
        assertEquals(5.0, decoded.vatPercent, 0.01)
        assertEquals(7980.0, decoded.grandTotal, 0.01)
        assertFalse(decoded.isTruncated)
    }

    @Test
    fun largePurchaseOrderStaysWithinQrCapacityAndResolvesLocalMatch() {
        val company = CompanyProfileEntity(companyName = "TB Beverage Corp")
        val items = (1..45).map { idx ->
            PurchaseOrderItemEntity(
                id = idx.toLong(),
                poId = 7L,
                productName = "Product Item $idx",
                supplierName = "Supplier Alpha",
                colour = "White",
                size = "Large",
                quantity = 2.0,
                unit = "Box",
                unitPrice = 100.0
            )
        }
        val orderWithItems = PurchaseOrderWithItems(
            order = PurchaseOrderEntity(
                id = 7L,
                poNumber = "TB-PO-LARGE-45",
                orderDateMillis = 1763199000000L
            ),
            items = items
        )

        val encoded = QrCodeUtils.encodeFromOrderWithItems(company, orderWithItems)
        assertTrue("Encoded QR length should be <= 1350, got ${encoded.length}", encoded.length <= 1350)

        val decodedWithLocalHistory = QrCodeUtils.decodePayload(encoded, listOf(orderWithItems))
        assertNotNull(decodedWithLocalHistory)
        assertEquals(45, decodedWithLocalHistory!!.totalItemCount)
        assertEquals(45, decodedWithLocalHistory.items.size)
        assertFalse(decodedWithLocalHistory.isTruncated)

        val refDecoded = QrCodeUtils.decodePayload("TB_PO_REF:TB-PO-LARGE-45", listOf(orderWithItems))
        assertNotNull(refDecoded)
        assertEquals("TB-PO-LARGE-45", refDecoded!!.poNumber)
        assertEquals(9000.0, refDecoded.grandTotal, 0.01)
    }
}
