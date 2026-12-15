package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "company_profile")
data class CompanyProfileEntity(
    @PrimaryKey val id: Int = 1,
    val companyName: String = "",
    val tagline: String = "",
    val address: String = "",
    val phone: String = "",
    val email: String = "",
    val website: String = "",
    val poPrefix: String = "TB-PO-",
    val signatoryName: String = "",
    val signatoryTitle: String = "Authorized Signatory",
    val logoPath: String = "",
    val signaturePath: String = "",
    val personStampPath: String = "",
    val officeStampPath: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

object PaymentTermOptions {
    val ALL = listOf("Cash", "Bank", "Cheque", "Bkash", "Due", "Partial Payment")
    val LEFT_COLUMN = listOf("Cash", "Bank", "Cheque")
    val RIGHT_COLUMN = listOf("Bkash", "Due", "Partial Payment")

    fun normalize(raw: String?): String {
        val cleaned = raw?.trim().orEmpty()
        return when {
            cleaned.equals("Cash", ignoreCase = true) -> "Cash"
            cleaned.equals("Bank", ignoreCase = true) || cleaned.equals("Bank Transfer", ignoreCase = true) -> "Bank"
            cleaned.equals("Cheque", ignoreCase = true) -> "Cheque"
            cleaned.equals("Bkash", ignoreCase = true) || cleaned.equals("bKash", ignoreCase = true) -> "Bkash"
            cleaned.equals("Due", ignoreCase = true) || cleaned.equals("Credit / Due", ignoreCase = true) || cleaned.equals("Credit", ignoreCase = true) -> "Due"
            cleaned.equals("Partial Payment", ignoreCase = true) || cleaned.equals("Partial", ignoreCase = true) -> "Partial Payment"
            else -> cleaned
        }
    }
}

@Entity(tableName = "suppliers")
data class SupplierEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val contactPerson: String = "",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val category: String = "",
    val paymentTerm: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_products")
data class CustomProductEntity(
    @PrimaryKey val name: String,
    val defaultUnit: String = "Pcs",
    val createdAt: Long = System.currentTimeMillis()
)

object OrderStockStatus {
    const val PENDING = "PENDING"
    const val RECEIVED = "RECEIVED"

    fun normalize(raw: String?): String {
        return if (raw.equals(RECEIVED, ignoreCase = true)) RECEIVED else PENDING
    }
}

object StockMovementType {
    const val PO_RECEIVED = "PO_RECEIVED"
    const val WASTE_ADD = "WASTE_ADD"
    const val WASTE_MINUS = "WASTE_MINUS"
    const val MANUAL_RESTOCK = "MANUAL_RESTOCK"
    const val DETAILS_UPDATE = "DETAILS_UPDATE"
}

object StockMath {
    fun buildVariantKey(
        productName: String,
        colour: String,
        size: String,
        unit: String
    ): String {
        val cleanProduct = productName.trim().lowercase().replace(Regex("\\s+"), " ")
        val cleanColour = colour.trim().ifBlank { "Standard" }.lowercase().replace(Regex("\\s+"), " ")
        val cleanSize = size.trim().ifBlank { "Standard" }.lowercase().replace(Regex("\\s+"), " ")
        val cleanUnit = unit.trim().ifBlank { "Pcs" }.lowercase().replace(Regex("\\s+"), " ")
        return "$cleanProduct|$cleanColour|$cleanSize|$cleanUnit"
    }

    fun calculateAvailableQty(receivedQty: Double, wasteQty: Double): Double {
        return (receivedQty - wasteQty).coerceAtLeast(0.0)
    }

    fun calculateWeightedUnitPrice(
        currentAvailableQty: Double,
        currentUnitPrice: Double,
        addedQty: Double,
        addedUnitPrice: Double
    ): Double {
        if (addedUnitPrice <= 0.0) return currentUnitPrice
        val safeCurrentQty = currentAvailableQty.coerceAtLeast(0.0)
        if (safeCurrentQty <= 0.0 || currentUnitPrice <= 0.0) return addedUnitPrice
        val totalQty = safeCurrentQty + addedQty.coerceAtLeast(0.0)
        if (totalQty <= 0.0) return addedUnitPrice
        return ((safeCurrentQty * currentUnitPrice) + (addedQty.coerceAtLeast(0.0) * addedUnitPrice)) / totalQty
    }

    fun applyWasteDelta(currentWasteQty: Double, delta: Double): Pair<Double, Double> {
        if (delta == 0.0) return currentWasteQty.coerceAtLeast(0.0) to 0.0
        val safeCurrent = currentWasteQty.coerceAtLeast(0.0)
        return if (delta > 0.0) {
            val next = safeCurrent + delta
            next to delta
        } else {
            val dec = (-delta).coerceAtMost(safeCurrent)
            val next = (safeCurrent - dec).coerceAtLeast(0.0)
            next to -dec
        }
    }

    fun parseMultiValueTokens(raw: String, fallback: String): List<String> {
        val tokens = raw.split(Regex("[,;\\n|]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
        return if (tokens.isEmpty()) listOf(fallback) else tokens
    }

    fun buildColourSizeCombinations(
        colours: List<String>,
        sizes: List<String>
    ): List<Pair<String, String>> {
        val cleanColours = colours.map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .ifEmpty { listOf("Standard") }
        val cleanSizes = sizes.map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .ifEmpty { listOf("Standard") }
        val result = mutableListOf<Pair<String, String>>()
        for (c in cleanColours) {
            for (s in cleanSizes) {
                result.add(c to s)
            }
        }
        return result
    }
}

@Entity(tableName = "purchase_orders")
data class PurchaseOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val poNumber: String,
    val orderDateMillis: Long = System.currentTimeMillis(),
    val deliveryDateText: String = "",
    val paymentTerm: String = "Bank",
    val notes: String = "",
    val discountAmount: Double = 0.0,
    val vatPercent: Double = 0.0,
    val stockStatus: String = OrderStockStatus.PENDING,
    val receivedAtMillis: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "purchase_order_items",
    foreignKeys = [
        ForeignKey(
            entity = PurchaseOrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["poId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["poId"])]
)
data class PurchaseOrderItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val poId: Long,
    val productName: String,
    val supplierId: Long? = null,
    val supplierName: String,
    val colour: String,
    val size: String,
    val quantity: Double,
    val unit: String,
    val unitPrice: Double
) {
    val lineTotal: Double get() = quantity * unitPrice
}

data class PurchaseOrderWithItems(
    @Embedded val order: PurchaseOrderEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "poId"
    )
    val items: List<PurchaseOrderItemEntity>
)

@Entity(
    tableName = "stock_items",
    indices = [Index(value = ["variantKey"], unique = true)]
)
data class StockItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val variantKey: String,
    val productName: String,
    val skuCode: String = "",
    val category: String = "",
    val supplierName: String = "",
    val colour: String = "Standard",
    val size: String = "Standard",
    val unit: String = "Pcs",
    val receivedQty: Double = 0.0,
    val wasteQty: Double = 0.0,
    val unitPrice: Double = 0.0,
    val minStockAlert: Double = 0.0,
    val storageLocation: String = "",
    val detailsNotes: String = "",
    val lastPoNumber: String = "",
    val lastReceivedAtMillis: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val availableQty: Double get() = StockMath.calculateAvailableQty(receivedQty, wasteQty)
    val availableValue: Double get() = availableQty * unitPrice
    val wasteValue: Double get() = wasteQty * unitPrice
    val isLowStock: Boolean get() = minStockAlert > 0.0 && availableQty <= minStockAlert
}

@Entity(
    tableName = "stock_movements",
    indices = [Index(value = ["stockItemId"]), Index(value = ["createdAt"])]
)
data class StockMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val stockItemId: Long,
    val productName: String,
    val variantLabel: String,
    val movementType: String,
    val quantityDelta: Double,
    val unit: String,
    val referencePoNumber: String = "",
    val reason: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
