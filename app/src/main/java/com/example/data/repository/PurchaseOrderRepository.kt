package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import com.example.data.local.AppDatabase
import com.example.data.local.CompanyProfileEntity
import com.example.data.local.CustomProductEntity
import com.example.data.local.PurchaseOrderEntity
import com.example.data.local.PurchaseOrderItemEntity
import com.example.data.local.PurchaseOrderWithItems
import com.example.data.local.ReceiveOrderOutcome
import com.example.data.local.StockItemEntity
import com.example.data.local.StockMovementEntity
import com.example.data.local.SupplierEntity
import com.example.data.local.ThemePreferences
import com.example.data.local.UiLightSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class PurchaseOrderRepository(private val context: Context) {

    private val db = AppDatabase.getInstance(context)
    private val companyDao = db.companyDao()
    private val supplierDao = db.supplierDao()
    private val customProductDao = db.customProductDao()
    private val purchaseOrderDao = db.purchaseOrderDao()
    private val stockDao = db.stockDao()
    private val themePreferences = ThemePreferences(context)

    val builtInProducts: List<String> = listOf(
        "White Sugar",
        "Brown Sugar",
        "Coffee",
        "Creamer",
        "Milk",
        "Paper Straw",
        "Plastic Straw",
        "Stirrer",
        "Wooden Spoon",
        "Wooden Fork",
        "Wooden Knife",
        "Magic Straw",
        "Paper Cup",
        "Cup Lid",
        "Napkin Tissue",
        "Others"
    )

    val isDarkMode: Flow<Boolean> = themePreferences.isDarkModeFlow
    val uiLightSettings: Flow<UiLightSettings> = themePreferences.uiLightSettingsFlow

    suspend fun setDarkMode(isDark: Boolean) {
        themePreferences.setDarkMode(isDark)
    }

    suspend fun saveUiLightSettings(settings: UiLightSettings) {
        themePreferences.saveUiLightSettings(settings)
    }

    val companyProfile: Flow<CompanyProfileEntity> = companyDao.observeCompanyProfile()
        .map { it ?: CompanyProfileEntity() }

    suspend fun saveCompanyProfile(profile: CompanyProfileEntity) {
        companyDao.upsertCompanyProfile(
            profile.copy(id = 1, updatedAt = System.currentTimeMillis())
        )
    }

    suspend fun saveCompanyLogoFromUri(uri: Uri): String? =
        saveCompanyAssetFromUri(uri, "company_logo_")

    suspend fun saveCompanyAssetFromUri(uri: Uri, prefix: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val destFile = File(context.filesDir, "${prefix}${System.currentTimeMillis()}.png")
            context.filesDir.listFiles()?.forEach { file ->
                if (file.name.startsWith(prefix) && file.name != destFile.name) {
                    file.delete()
                }
            }
            val decodedBitmap = decodeScaledSoftwareBitmap(uri, maxEdgePx = 1024)
            if (decodedBitmap != null) {
                FileOutputStream(destFile).use { output ->
                    decodedBitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
                }
                decodedBitmap.recycle()
            } else {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                }
            }
            destFile.takeIf { it.exists() && it.length() > 0L }?.absolutePath
        }.getOrNull()
    }

    private fun decodeScaledSoftwareBitmap(uri: Uri, maxEdgePx: Int): Bitmap? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                if (w > maxEdgePx || h > maxEdgePx) {
                    val scale = maxEdgePx.toFloat() / maxOf(w, h).toFloat()
                    decoder.setTargetSize(
                        (w * scale).toInt().coerceAtLeast(1),
                        (h * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                ?: return@runCatching null
            val maxDim = maxOf(raw.width, raw.height)
            if (maxDim > maxEdgePx) {
                val scale = maxEdgePx.toFloat() / maxDim.toFloat()
                val scaled = Bitmap.createScaledBitmap(
                    raw,
                    (raw.width * scale).toInt().coerceAtLeast(1),
                    (raw.height * scale).toInt().coerceAtLeast(1),
                    true
                )
                if (scaled !== raw) raw.recycle()
                scaled
            } else {
                raw
            }
        }
    }.getOrNull()

    suspend fun removeSavedLogo(currentPath: String) = removeSavedAsset(currentPath)

    suspend fun removeSavedAsset(currentPath: String) = withContext(Dispatchers.IO) {
        if (currentPath.isNotBlank()) {
            runCatching { File(currentPath).delete() }
        }
    }

    val suppliers: Flow<List<SupplierEntity>> = supplierDao.observeAllSuppliers()

    suspend fun addSupplier(supplier: SupplierEntity): Long {
        val now = System.currentTimeMillis()
        return supplierDao.insertSupplier(supplier.copy(createdAt = now, updatedAt = now))
    }

    suspend fun updateSupplier(supplier: SupplierEntity) {
        supplierDao.updateSupplier(supplier.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteSupplier(id: Long) {
        supplierDao.deleteSupplierById(id)
    }

    val allProductCatalog: Flow<List<String>> = customProductDao.observeCustomProducts()
        .map { customList ->
            val baseWithoutOthers = builtInProducts.filterNot { it.equals("Others", ignoreCase = true) }
            val merged = (baseWithoutOthers + customList.map { it.name })
                .distinctBy { it.trim().lowercase() }
            merged + "Others"
        }

    suspend fun registerCustomProduct(name: String, unit: String = "Pcs") {
        val trimmed = name.trim()
        if (trimmed.isNotBlank() && builtInProducts.none { it.equals(trimmed, ignoreCase = true) }) {
            customProductDao.insertCustomProduct(CustomProductEntity(name = trimmed, defaultUnit = unit))
        }
    }

    val savedOrders: Flow<List<PurchaseOrderWithItems>> = purchaseOrderDao.observeAllOrdersWithItems()

    suspend fun savePurchaseOrder(
        order: PurchaseOrderEntity,
        items: List<PurchaseOrderItemEntity>
    ): Long {
        return purchaseOrderDao.saveOrderWithItems(order, items)
    }

    suspend fun deletePurchaseOrder(poId: Long) {
        purchaseOrderDao.deleteOrderById(poId)
    }

    val stockItems: Flow<List<StockItemEntity>> = stockDao.observeAllStockItems()
    val stockMovements: Flow<List<StockMovementEntity>> = stockDao.observeRecentMovements()

    suspend fun receiveOrderIntoStock(poId: Long): ReceiveOrderOutcome? {
        return stockDao.receiveOrderIntoStock(poId)
    }

    suspend fun adjustWasteQty(stockItemId: Long, delta: Double, reason: String): Double? {
        return stockDao.adjustWaste(stockItemId, delta, reason)
    }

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
        stockDao.addOrIncrementWasteItem(
            productName = productName,
            supplierName = supplierName,
            colour = colour,
            size = size,
            unit = unit,
            wasteDelta = wasteDelta,
            unitPrice = unitPrice,
            reason = reason
        )
    }

    suspend fun saveProductStockDetails(item: StockItemEntity, note: String = "Product details saved"): Long {
        registerCustomProduct(item.productName, item.unit)
        return stockDao.upsertProductStockDetails(item, note)
    }

    suspend fun saveMultipleProductStockVariants(
        items: List<StockItemEntity>,
        note: String = "Multi-variant stock added"
    ): Int {
        items.firstOrNull()?.let {
            registerCustomProduct(it.productName, it.unit)
        }
        return stockDao.upsertMultipleProductStockDetails(items, note)
    }

    suspend fun deleteStockItem(stockItemId: Long) {
        stockDao.deleteStockItem(stockItemId)
    }
}
