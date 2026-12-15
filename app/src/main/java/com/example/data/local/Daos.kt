package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CompanyDao {
    @Query("SELECT * FROM company_profile WHERE id = 1")
    fun observeCompanyProfile(): Flow<CompanyProfileEntity?>

    @Query("SELECT * FROM company_profile WHERE id = 1")
    suspend fun getCompanyProfile(): CompanyProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompanyProfile(profile: CompanyProfileEntity)
}

@Dao
interface SupplierDao {
    @Query("SELECT * FROM suppliers ORDER BY name ASC")
    fun observeAllSuppliers(): Flow<List<SupplierEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupplier(supplier: SupplierEntity): Long

    @Update
    suspend fun updateSupplier(supplier: SupplierEntity)

    @Query("DELETE FROM suppliers WHERE id = :id")
    suspend fun deleteSupplierById(id: Long)
}

@Dao
interface CustomProductDao {
    @Query("SELECT * FROM custom_products ORDER BY name ASC")
    fun observeCustomProducts(): Flow<List<CustomProductEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCustomProduct(product: CustomProductEntity)
}

@Dao
interface PurchaseOrderDao {
    @Transaction
    @Query("SELECT * FROM purchase_orders ORDER BY updatedAt DESC")
    fun observeAllOrdersWithItems(): Flow<List<PurchaseOrderWithItems>>

    @Transaction
    @Query("SELECT * FROM purchase_orders WHERE id = :poId LIMIT 1")
    suspend fun getOrderWithItemsById(poId: Long): PurchaseOrderWithItems?

    @Query("SELECT * FROM purchase_orders WHERE id = :poId LIMIT 1")
    suspend fun getOrderById(poId: Long): PurchaseOrderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: PurchaseOrderEntity): Long

    @Update
    suspend fun updateOrder(order: PurchaseOrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<PurchaseOrderItemEntity>)

    @Query("DELETE FROM purchase_order_items WHERE poId = :poId")
    suspend fun deleteItemsByPoId(poId: Long)

    @Query("DELETE FROM purchase_orders WHERE id = :poId")
    suspend fun deleteOrderById(poId: Long)

    @Transaction
    suspend fun saveOrderWithItems(
        order: PurchaseOrderEntity,
        items: List<PurchaseOrderItemEntity>
    ): Long {
        val now = System.currentTimeMillis()
        val poId = if (order.id == 0L) {
            insertOrder(
                order.copy(
                    stockStatus = OrderStockStatus.PENDING,
                    receivedAtMillis = null,
                    createdAt = now,
                    updatedAt = now
                )
            )
        } else {
            val existing = getOrderById(order.id)
            updateOrder(
                order.copy(
                    stockStatus = existing?.stockStatus ?: order.stockStatus,
                    receivedAtMillis = existing?.receivedAtMillis ?: order.receivedAtMillis,
                    updatedAt = now
                )
            )
            deleteItemsByPoId(order.id)
            order.id
        }
        val itemsWithFk = items.map { it.copy(id = 0, poId = poId) }
        if (itemsWithFk.isNotEmpty()) {
            insertItems(itemsWithFk)
        }
        return poId
    }
}

data class ReceiveOrderOutcome(
    val received: Boolean,
    val poNumber: String,
    val itemCount: Int
)

@Dao
interface StockDao {
    @Query("SELECT * FROM stock_items ORDER BY updatedAt DESC, productName ASC")
    fun observeAllStockItems(): Flow<List<StockItemEntity>>

    @Query("SELECT * FROM stock_movements ORDER BY createdAt DESC LIMIT 200")
    fun observeRecentMovements(): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM stock_items WHERE variantKey = :variantKey LIMIT 1")
    suspend fun getStockItemByVariantKey(variantKey: String): StockItemEntity?

    @Query("SELECT * FROM stock_items WHERE id = :id LIMIT 1")
    suspend fun getStockItemById(id: Long): StockItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStockItem(item: StockItemEntity): Long

    @Update
    suspend fun updateStockItem(item: StockItemEntity)

    @Query("DELETE FROM stock_items WHERE id = :id")
    suspend fun deleteStockItemById(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMovement(movement: StockMovementEntity): Long

    @Query("DELETE FROM stock_movements WHERE stockItemId = :stockItemId")
    suspend fun deleteMovementsForItem(stockItemId: Long)

    @Transaction
    @Query("SELECT * FROM purchase_orders WHERE id = :poId LIMIT 1")
    suspend fun getOrderWithItemsById(poId: Long): PurchaseOrderWithItems?

    @Query("UPDATE purchase_orders SET stockStatus = :status, receivedAtMillis = :receivedAt, updatedAt = :updatedAt WHERE id = :poId")
    suspend fun updateOrderStockStatus(poId: Long, status: String, receivedAt: Long, updatedAt: Long)

    @Transaction
    suspend fun receiveOrderIntoStock(poId: Long): ReceiveOrderOutcome? {
        val poWithItems = getOrderWithItemsById(poId) ?: return null
        val order = poWithItems.order
        if (OrderStockStatus.normalize(order.stockStatus) == OrderStockStatus.RECEIVED) {
            return ReceiveOrderOutcome(received = false, poNumber = order.poNumber, itemCount = 0)
        }
        val now = System.currentTimeMillis()
        for (item in poWithItems.items) {
            val cleanColour = item.colour.trim().ifBlank { "Standard" }
            val cleanSize = item.size.trim().ifBlank { "Standard" }
            val cleanUnit = item.unit.trim().ifBlank { "Pcs" }
            val key = StockMath.buildVariantKey(item.productName, cleanColour, cleanSize, cleanUnit)
            val existing = getStockItemByVariantKey(key)
            val stockId = if (existing == null) {
                insertStockItem(
                    StockItemEntity(
                        variantKey = key,
                        productName = item.productName.trim(),
                        supplierName = item.supplierName.trim(),
                        colour = cleanColour,
                        size = cleanSize,
                        unit = cleanUnit,
                        receivedQty = item.quantity.coerceAtLeast(0.0),
                        wasteQty = 0.0,
                        unitPrice = item.unitPrice.coerceAtLeast(0.0),
                        lastPoNumber = order.poNumber,
                        lastReceivedAtMillis = now,
                        updatedAt = now
                    )
                )
            } else {
                val nextUnitPrice = StockMath.calculateWeightedUnitPrice(
                    currentAvailableQty = existing.availableQty,
                    currentUnitPrice = existing.unitPrice,
                    addedQty = item.quantity,
                    addedUnitPrice = item.unitPrice
                )
                updateStockItem(
                    existing.copy(
                        supplierName = item.supplierName.trim().ifBlank { existing.supplierName },
                        receivedQty = existing.receivedQty + item.quantity.coerceAtLeast(0.0),
                        unitPrice = nextUnitPrice,
                        lastPoNumber = order.poNumber,
                        lastReceivedAtMillis = now,
                        updatedAt = now
                    )
                )
                existing.id
            }
            insertMovement(
                StockMovementEntity(
                    stockItemId = stockId,
                    productName = item.productName.trim(),
                    variantLabel = "$cleanColour • $cleanSize • $cleanUnit",
                    movementType = StockMovementType.PO_RECEIVED,
                    quantityDelta = item.quantity.coerceAtLeast(0.0),
                    unit = cleanUnit,
                    referencePoNumber = order.poNumber,
                    reason = "Order marked Received",
                    createdAt = now
                )
            )
        }
        updateOrderStockStatus(
            poId = poId,
            status = OrderStockStatus.RECEIVED,
            receivedAt = now,
            updatedAt = now
        )
        return ReceiveOrderOutcome(
            received = true,
            poNumber = order.poNumber,
            itemCount = poWithItems.items.size
        )
    }

    @Transaction
    suspend fun adjustWaste(
        stockItemId: Long,
        delta: Double,
        reason: String
    ): Double? {
        val existing = getStockItemById(stockItemId) ?: return null
        val (nextWaste, actualDelta) = StockMath.applyWasteDelta(existing.wasteQty, delta)
        if (actualDelta == 0.0) return existing.wasteQty
        val now = System.currentTimeMillis()
        updateStockItem(existing.copy(wasteQty = nextWaste, updatedAt = now))
        insertMovement(
            StockMovementEntity(
                stockItemId = existing.id,
                productName = existing.productName,
                variantLabel = "${existing.colour} • ${existing.size} • ${existing.unit}",
                movementType = if (actualDelta > 0.0) StockMovementType.WASTE_ADD else StockMovementType.WASTE_MINUS,
                quantityDelta = actualDelta,
                unit = existing.unit,
                referencePoNumber = existing.lastPoNumber,
                reason = reason.trim().ifBlank {
                    if (actualDelta > 0.0) "Waste added" else "Waste deducted"
                },
                createdAt = now
            )
        )
        return nextWaste
    }

    @Transaction
    suspend fun addOrIncrementWasteItem(
        productName: String,
        supplierName: String,
        colour: String,
        size: String,
        unit: String,
        wasteDelta: Double,
        unitPrice: Double,
        reason: String
    ) {
        if (wasteDelta <= 0.0) return
        val cleanProduct = productName.trim()
        if (cleanProduct.isBlank()) return
        val cleanColour = colour.trim().ifBlank { "Standard" }
        val cleanSize = size.trim().ifBlank { "Standard" }
        val cleanUnit = unit.trim().ifBlank { "Pcs" }
        val key = StockMath.buildVariantKey(cleanProduct, cleanColour, cleanSize, cleanUnit)
        val now = System.currentTimeMillis()
        val existing = getStockItemByVariantKey(key)
        val stockId = if (existing == null) {
            insertStockItem(
                StockItemEntity(
                    variantKey = key,
                    productName = cleanProduct,
                    supplierName = supplierName.trim(),
                    colour = cleanColour,
                    size = cleanSize,
                    unit = cleanUnit,
                    receivedQty = 0.0,
                    wasteQty = wasteDelta,
                    unitPrice = unitPrice.coerceAtLeast(0.0),
                    updatedAt = now
                )
            )
        } else {
            updateStockItem(
                existing.copy(
                    wasteQty = existing.wasteQty + wasteDelta,
                    supplierName = existing.supplierName.ifBlank { supplierName.trim() },
                    unitPrice = if (existing.unitPrice <= 0.0 && unitPrice > 0.0) unitPrice else existing.unitPrice,
                    updatedAt = now
                )
            )
            existing.id
        }
        insertMovement(
            StockMovementEntity(
                stockItemId = stockId,
                productName = cleanProduct,
                variantLabel = "$cleanColour • $cleanSize • $cleanUnit",
                movementType = StockMovementType.WASTE_ADD,
                quantityDelta = wasteDelta,
                unit = cleanUnit,
                reason = reason.trim().ifBlank { "Waste item logged" },
                createdAt = now
            )
        )
    }

    @Transaction
    suspend fun upsertProductStockDetails(
        item: StockItemEntity,
        movementNote: String = "Product details saved"
    ): Long {
        val now = System.currentTimeMillis()
        val cleanColour = item.colour.trim().ifBlank { "Standard" }
        val cleanSize = item.size.trim().ifBlank { "Standard" }
        val cleanUnit = item.unit.trim().ifBlank { "Pcs" }
        val key = StockMath.buildVariantKey(item.productName, cleanColour, cleanSize, cleanUnit)
        val normalized = item.copy(
            variantKey = key,
            productName = item.productName.trim(),
            colour = cleanColour,
            size = cleanSize,
            unit = cleanUnit,
            receivedQty = item.receivedQty.coerceAtLeast(0.0),
            wasteQty = item.wasteQty.coerceAtLeast(0.0),
            unitPrice = item.unitPrice.coerceAtLeast(0.0),
            minStockAlert = item.minStockAlert.coerceAtLeast(0.0),
            updatedAt = now
        )
        val stockId = if (normalized.id == 0L) {
            val existingByKey = getStockItemByVariantKey(key)
            if (existingByKey != null) {
                val merged = normalized.copy(
                    id = existingByKey.id,
                    receivedQty = existingByKey.receivedQty + normalized.receivedQty,
                    wasteQty = existingByKey.wasteQty + normalized.wasteQty
                )
                updateStockItem(merged)
                existingByKey.id
            } else {
                insertStockItem(normalized)
            }
        } else {
            val existingByKey = getStockItemByVariantKey(key)
            if (existingByKey != null && existingByKey.id != normalized.id) {
                val merged = normalized.copy(
                    id = existingByKey.id,
                    receivedQty = existingByKey.receivedQty + normalized.receivedQty,
                    wasteQty = existingByKey.wasteQty + normalized.wasteQty
                )
                updateStockItem(merged)
                deleteMovementsForItem(normalized.id)
                deleteStockItemById(normalized.id)
                existingByKey.id
            } else {
                updateStockItem(normalized)
                normalized.id
            }
        }
        insertMovement(
            StockMovementEntity(
                stockItemId = stockId,
                productName = normalized.productName,
                variantLabel = "$cleanColour • $cleanSize • $cleanUnit",
                movementType = StockMovementType.DETAILS_UPDATE,
                quantityDelta = normalized.availableQty,
                unit = cleanUnit,
                referencePoNumber = normalized.lastPoNumber,
                reason = movementNote,
                createdAt = now
            )
        )
        return stockId
    }

    @Transaction
    suspend fun upsertMultipleProductStockDetails(
        items: List<StockItemEntity>,
        movementNote: String = "Multi-variant stock added"
    ): Int {
        var count = 0
        for (item in items) {
            if (item.productName.isNotBlank()) {
                upsertProductStockDetails(item.copy(id = 0L), movementNote)
                count++
            }
        }
        return count
    }

    @Transaction
    suspend fun deleteStockItem(stockItemId: Long) {
        deleteMovementsForItem(stockItemId)
        deleteStockItemById(stockItemId)
    }
}
