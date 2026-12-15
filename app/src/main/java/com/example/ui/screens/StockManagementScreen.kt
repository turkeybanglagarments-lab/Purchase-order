package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.OrderStockStatus
import com.example.data.local.PurchaseOrderWithItems
import com.example.data.local.StockItemEntity
import com.example.data.local.StockMath
import com.example.data.local.StockMovementEntity
import com.example.data.local.SupplierEntity
import com.example.ui.components.Futuristic3dCard
import com.example.ui.components.NeonGlossyPillButton
import com.example.ui.components.NeonSettingsCapsuleField
import com.example.ui.theme.LocalFuturisticPalette
import com.example.ui.theme.OrbitronFontFamily
import com.example.util.CalendarFormatter
import com.example.util.QuantityUnitHelper

private enum class StockTab {
    ALL_STOCK,
    PENDING_ORDERS,
    WASTE_ITEMS
}

private enum class StockFilterMode {
    ALL,
    IN_STOCK,
    LOW_STOCK
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StockManagementScreen(
    stockItems: List<StockItemEntity>,
    stockMovements: List<StockMovementEntity>,
    savedOrders: List<PurchaseOrderWithItems>,
    suppliers: List<SupplierEntity>,
    productCatalog: List<String>,
    onBackToWorkspace: () -> Unit,
    onMarkOrderReceived: (Long) -> Unit,
    onOpenOrderPad: (PurchaseOrderWithItems) -> Unit,
    onSaveProductDetails: (StockItemEntity) -> Unit,
    onSaveMultipleVariants: (List<StockItemEntity>) -> Unit = { items -> items.forEach(onSaveProductDetails) },
    onAdjustWaste: (stockItemId: Long, delta: Double, reason: String) -> Unit,
    onAddNewWasteItem: (
        productName: String,
        supplierName: String,
        colour: String,
        size: String,
        unit: String,
        wasteQty: Double,
        unitPrice: Double,
        reason: String
    ) -> Unit,
    onDeleteStockItem: (Long) -> Unit
) {
    BackHandler { onBackToWorkspace() }

    val palette = LocalFuturisticPalette.current
    var activeTab by remember { mutableStateOf(StockTab.ALL_STOCK) }
    var stockFilter by remember { mutableStateOf(StockFilterMode.ALL) }
    var wasteOnlyMode by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }

    var editingStockDetails by remember { mutableStateOf<StockItemEntity?>(null) }
    var prefillVariantTemplate by remember { mutableStateOf<StockItemEntity?>(null) }
    var showAddProductDetails by remember { mutableStateOf(false) }
    var wasteDialogTarget by remember { mutableStateOf<StockItemEntity?>(null) }
    var showGlobalWasteDialog by remember { mutableStateOf(false) }

    val pendingOrders = remember(savedOrders) {
        savedOrders.filter { OrderStockStatus.normalize(it.order.stockStatus) == OrderStockStatus.PENDING }
    }

    val pendingQtyByVariant = remember(pendingOrders) {
        val map = mutableMapOf<String, Double>()
        for (po in pendingOrders) {
            for (item in po.items) {
                val key = StockMath.buildVariantKey(item.productName, item.colour, item.size, item.unit)
                map[key] = (map[key] ?: 0.0) + item.quantity.coerceAtLeast(0.0)
            }
        }
        map
    }

    val summary = remember(stockItems, pendingOrders) {
        val totalGoodUnits = stockItems.sumOf { it.availableQty }
        val totalGoodValue = stockItems.sumOf { it.availableValue }
        val totalWasteUnits = stockItems.sumOf { it.wasteQty }
        val totalWasteValue = stockItems.sumOf { it.wasteValue }
        val lowStockCount = stockItems.count { it.isLowStock }
        val pendingIncomingUnits = pendingOrders.sumOf { po -> po.items.sumOf { it.quantity.coerceAtLeast(0.0) } }
        val wasteItemCount = stockItems.count { it.wasteQty > 0.0 }
        StockSummaryMetrics(
            productCount = stockItems.size,
            totalGoodUnits = totalGoodUnits,
            totalGoodValue = totalGoodValue,
            totalWasteUnits = totalWasteUnits,
            totalWasteValue = totalWasteValue,
            lowStockCount = lowStockCount,
            pendingOrderCount = pendingOrders.size,
            pendingIncomingUnits = pendingIncomingUnits,
            wasteItemCount = wasteItemCount
        )
    }

    val filteredStock = remember(stockItems, searchQuery, stockFilter) {
        val q = searchQuery.trim()
        stockItems.filter { item ->
            val matchesFilter = when (stockFilter) {
                StockFilterMode.ALL -> true
                StockFilterMode.IN_STOCK -> item.availableQty > 0.0
                StockFilterMode.LOW_STOCK -> item.isLowStock || (item.receivedQty > 0.0 && item.availableQty <= 0.0)
            }
            if (!matchesFilter) return@filter false
            if (q.isBlank()) return@filter true
            item.productName.contains(q, ignoreCase = true) ||
                item.skuCode.contains(q, ignoreCase = true) ||
                item.category.contains(q, ignoreCase = true) ||
                item.supplierName.contains(q, ignoreCase = true) ||
                item.colour.contains(q, ignoreCase = true) ||
                item.size.contains(q, ignoreCase = true) ||
                item.unit.contains(q, ignoreCase = true) ||
                item.storageLocation.contains(q, ignoreCase = true) ||
                item.lastPoNumber.contains(q, ignoreCase = true)
        }
    }

    val groupedStock = remember(filteredStock) {
        filteredStock
            .groupBy { it.productName.trim().lowercase() }
            .map { (key, list) ->
                GroupedStockProduct(
                    groupKey = key,
                    displayName = list.first().productName,
                    variants = list
                )
            }
    }

    val filteredPendingOrders = remember(pendingOrders, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) pendingOrders else pendingOrders.filter { po ->
            po.order.poNumber.contains(q, ignoreCase = true) ||
                po.order.notes.contains(q, ignoreCase = true) ||
                po.items.any {
                    it.productName.contains(q, ignoreCase = true) ||
                        it.supplierName.contains(q, ignoreCase = true) ||
                        it.colour.contains(q, ignoreCase = true) ||
                        it.size.contains(q, ignoreCase = true)
                }
        }
    }

    val filteredWasteItems = remember(stockItems, searchQuery, wasteOnlyMode) {
        val q = searchQuery.trim()
        stockItems.filter { item ->
            if (wasteOnlyMode && item.wasteQty <= 0.0) return@filter false
            if (q.isBlank()) return@filter true
            item.productName.contains(q, ignoreCase = true) ||
                item.supplierName.contains(q, ignoreCase = true) ||
                item.colour.contains(q, ignoreCase = true) ||
                item.size.contains(q, ignoreCase = true) ||
                item.skuCode.contains(q, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "STOCK MANAGEMENT",
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = palette.glowPrimary
                )
                Text(
                    text = "Received PO Inventory, Product Details & Waste Balance",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            NeonGlossyPillButton(
                text = "Add Product",
                icon = Icons.Rounded.Add,
                startColor = palette.glowPrimary,
                endColor = palette.glowBlue,
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                onClick = { showAddProductDetails = true },
                modifier = Modifier
                    .width(126.dp)
                    .testTag("stock_add_product_button")
            )
        }

        // Compact 4-tile KPI Summary Card
        Futuristic3dCard(
            glowAccent = palette.glowPrimary,
            secondaryAccent = palette.glowSecondary,
            cornerRadius = 18.dp,
            contentPadding = PaddingValues(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StockKpiPill(
                    title = "Good Stock",
                    primary = formatStockQty(summary.totalGoodUnits),
                    secondary = CalendarFormatter.formatCurrency(summary.totalGoodValue),
                    accent = palette.success,
                    modifier = Modifier.weight(1f)
                )
                StockKpiPill(
                    title = "Pending POs",
                    primary = "${summary.pendingOrderCount} PO",
                    secondary = "+${formatStockQty(summary.pendingIncomingUnits)} waiting",
                    accent = palette.accentGold,
                    onClick = { activeTab = StockTab.PENDING_ORDERS },
                    modifier = Modifier.weight(1f)
                )
                StockKpiPill(
                    title = "Waste Bal.",
                    primary = formatStockQty(summary.totalWasteUnits),
                    secondary = CalendarFormatter.formatCurrency(summary.totalWasteValue),
                    accent = Color(0xFFFB7185),
                    onClick = { activeTab = StockTab.WASTE_ITEMS },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Segment Tabs: All Stock | Pending POs | Waste Items
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StockSegmentTab(
                label = "Stock (${summary.productCount})",
                icon = Icons.Rounded.Inventory2,
                selected = activeTab == StockTab.ALL_STOCK,
                accent = palette.glowPrimary,
                onClick = { activeTab = StockTab.ALL_STOCK },
                modifier = Modifier
                    .weight(1f)
                    .testTag("stock_tab_all")
            )
            StockSegmentTab(
                label = "Pending (${summary.pendingOrderCount})",
                icon = Icons.Rounded.PendingActions,
                selected = activeTab == StockTab.PENDING_ORDERS,
                accent = palette.accentGold,
                onClick = { activeTab = StockTab.PENDING_ORDERS },
                modifier = Modifier
                    .weight(1f)
                    .testTag("stock_tab_pending")
            )
            StockSegmentTab(
                label = "Waste (${summary.wasteItemCount})",
                icon = Icons.Rounded.RestoreFromTrash,
                selected = activeTab == StockTab.WASTE_ITEMS,
                accent = Color(0xFFFB7185),
                onClick = { activeTab = StockTab.WASTE_ITEMS },
                modifier = Modifier
                    .weight(1f)
                    .testTag("stock_tab_waste")
            )
        }

        // Search Bar
        NeonSettingsCapsuleField(
            label = when (activeTab) {
                StockTab.ALL_STOCK -> "Search Stock Products"
                StockTab.PENDING_ORDERS -> "Search Pending Orders"
                StockTab.WASTE_ITEMS -> "Search Waste Items"
            },
            value = searchQuery,
            onValueChange = { searchQuery = it },
            icon = Icons.Rounded.Search,
            iconTint = palette.glowPrimary,
            placeholder = "Product, colour, size, supplier, SKU, PO #...",
            compact = true,
            trailingContent = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear Search",
                            tint = palette.glowPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            inputModifier = Modifier.testTag("stock_search_input"),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp)
        )

        when (activeTab) {
            StockTab.ALL_STOCK -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = stockFilter == StockFilterMode.ALL,
                        onClick = { stockFilter = StockFilterMode.ALL },
                        label = { Text("All (${stockItems.size})", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = stockFilter == StockFilterMode.IN_STOCK,
                        onClick = { stockFilter = StockFilterMode.IN_STOCK },
                        label = { Text("In Stock", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = stockFilter == StockFilterMode.LOW_STOCK,
                        onClick = { stockFilter = StockFilterMode.LOW_STOCK },
                        label = { Text("Low (${summary.lowStockCount})", fontSize = 11.sp) }
                    )
                }

                if (filteredStock.isEmpty()) {
                    EmptyStockStateCard(
                        title = if (stockItems.isEmpty()) "No Products in Stock Yet" else "No Matching Stock Items",
                        subtitle = if (stockItems.isEmpty()) {
                            "New Purchase Orders start as Pending. Tap 'Received' beside any order in Pending POs or History to move products into Stock, or tap 'Add Product'."
                        } else {
                            "Try clearing search or changing filter."
                        },
                        actionText = if (summary.pendingOrderCount > 0) "View Pending POs (${summary.pendingOrderCount})" else "Add Product Details",
                        onAction = {
                            if (summary.pendingOrderCount > 0) {
                                activeTab = StockTab.PENDING_ORDERS
                            } else {
                                showAddProductDetails = true
                            }
                        }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 98.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(groupedStock, key = { "group_${it.groupKey}" }) { group ->
                            GroupedStockProductCard(
                                group = group,
                                pendingQtyByVariant = pendingQtyByVariant,
                                onAddVariant = { template ->
                                    editingStockDetails = null
                                    prefillVariantTemplate = template
                                    showAddProductDetails = true
                                },
                                onOpenDetails = { item ->
                                    prefillVariantTemplate = null
                                    editingStockDetails = item
                                },
                                onMinusWaste = { item -> onAdjustWaste(item.id, -1.0, "Waste deducted (-1)") },
                                onPlusWaste = { item -> onAdjustWaste(item.id, 1.0, "Waste added (+1)") },
                                onOpenCustomWaste = { item -> wasteDialogTarget = item }
                            )
                        }
                    }
                }
            }

            StockTab.PENDING_ORDERS -> {
                if (filteredPendingOrders.isEmpty()) {
                    EmptyStockStateCard(
                        title = "No Pending Orders",
                        subtitle = "Every Purchase Order you create stays Pending here and in History until goods arrive and you tap Received.",
                        actionText = "Back to Stock",
                        onAction = { activeTab = StockTab.ALL_STOCK }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 98.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredPendingOrders, key = { it.order.id }) { po ->
                            PendingOrderReceiveCard(
                                po = po,
                                onMarkReceived = { onMarkOrderReceived(po.order.id) },
                                onOpenPad = { onOpenOrderPad(po) }
                            )
                        }
                    }
                }
            }

            StockTab.WASTE_ITEMS -> {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = palette.glassSurface,
                    border = BorderStroke(1.dp, Color(0xFFFB7185).copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "WASTE STOCK BALANCE",
                                    fontFamily = OrbitronFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = Color(0xFFFB7185)
                                )
                                Text(
                                    text = "Total Waste: ${formatStockQty(summary.totalWasteUnits)} units  •  Value: ${CalendarFormatter.formatCurrency(summary.totalWasteValue)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Button(
                                onClick = { showGlobalWasteDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFE11D48),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("stock_add_waste_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Waste", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = wasteOnlyMode,
                                onClick = { wasteOnlyMode = true },
                                label = { Text("Waste > 0 (${summary.wasteItemCount})", fontSize = 11.sp) }
                            )
                            FilterChip(
                                selected = !wasteOnlyMode,
                                onClick = { wasteOnlyMode = false },
                                label = { Text("All Stock Products (${stockItems.size})", fontSize = 11.sp) }
                            )
                        }
                    }
                }

                if (filteredWasteItems.isEmpty()) {
                    EmptyStockStateCard(
                        title = if (wasteOnlyMode) "No Waste Items Recorded" else "No Stock Products Found",
                        subtitle = "Tap '+ Add Waste' to record damaged/expired items, or switch to 'All Stock Products' and use + / - buttons to balance waste.",
                        actionText = "Add Waste Item",
                        onAction = { showGlobalWasteDialog = true }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 98.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredWasteItems, key = { "waste_${it.id}" }) { item ->
                            WasteBalanceCard(
                                item = item,
                                onMinusWaste = { onAdjustWaste(item.id, -1.0, "Waste deducted (-1)") },
                                onPlusWaste = { onAdjustWaste(item.id, 1.0, "Waste added (+1)") },
                                onOpenCustomAdjust = { wasteDialogTarget = item },
                                onOpenDetails = { editingStockDetails = item }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddProductDetails || editingStockDetails != null) {
        val target = editingStockDetails
        val pendingQty = target?.let { pendingQtyByVariant[it.variantKey] ?: 0.0 } ?: 0.0
        val itemMovements = remember(target?.id, stockMovements) {
            if (target == null) emptyList() else stockMovements.filter { it.stockItemId == target.id }
        }
        ProductStockDetailsDialog(
            initialItem = target,
            prefillTemplate = if (target == null) prefillVariantTemplate else null,
            pendingIncomingQty = pendingQty,
            movements = itemMovements,
            suppliers = suppliers,
            productCatalog = productCatalog,
            onDismiss = {
                showAddProductDetails = false
                editingStockDetails = null
                prefillVariantTemplate = null
            },
            onSaveDetails = { updated -> onSaveProductDetails(updated) },
            onSaveMultipleVariants = { variants -> onSaveMultipleVariants(variants) },
            onAdjustWaste = { id, delta, reason -> onAdjustWaste(id, delta, reason) },
            onDeleteItem = { id -> onDeleteStockItem(id) }
        )
    }

    if (showGlobalWasteDialog || wasteDialogTarget != null) {
        AddOrAdjustWasteDialog(
            targetStockItem = wasteDialogTarget,
            existingStockItems = stockItems,
            suppliers = suppliers,
            productCatalog = productCatalog,
            onDismiss = {
                showGlobalWasteDialog = false
                wasteDialogTarget = null
            },
            onAdjustExistingWaste = { id, delta, reason -> onAdjustWaste(id, delta, reason) },
            onAddNewWasteItem = { prod, sup, col, sz, unit, qty, price, reason ->
                onAddNewWasteItem(prod, sup, col, sz, unit, qty, price, reason)
            }
        )
    }
}

private data class StockSummaryMetrics(
    val productCount: Int,
    val totalGoodUnits: Double,
    val totalGoodValue: Double,
    val totalWasteUnits: Double,
    val totalWasteValue: Double,
    val lowStockCount: Int,
    val pendingOrderCount: Int,
    val pendingIncomingUnits: Double,
    val wasteItemCount: Int
)

@Composable
private fun StockKpiPill(
    title: String,
    primary: String,
    secondary: String,
    accent: Color,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalFuturisticPalette.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(12.dp),
        color = palette.recessedWell,
        border = BorderStroke(0.9.dp, accent.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = palette.subtleText,
                fontSize = 10.sp,
                maxLines = 1
            )
            Text(
                text = primary,
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = secondary,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 9.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StockSegmentTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFuturisticPalette.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = if (palette.isDark) 0.24f else 0.16f) else palette.glassSurface,
        border = BorderStroke(if (selected) 1.3.dp else 0.8.dp, if (selected) accent else palette.borderStroke)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else palette.subtleText,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class GroupedStockProduct(
    val groupKey: String,
    val displayName: String,
    val variants: List<StockItemEntity>
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupedStockProductCard(
    group: GroupedStockProduct,
    pendingQtyByVariant: Map<String, Double>,
    onAddVariant: (StockItemEntity) -> Unit,
    onOpenDetails: (StockItemEntity) -> Unit,
    onMinusWaste: (StockItemEntity) -> Unit,
    onPlusWaste: (StockItemEntity) -> Unit,
    onOpenCustomWaste: (StockItemEntity) -> Unit
) {
    val palette = LocalFuturisticPalette.current
    val first = group.variants.first()
    val hasMultipleVariants = group.variants.size > 1
    val anyLowStock = group.variants.any { it.isLowStock }
    val totalValue = group.variants.sumOf { it.availableValue }
    val distinctUnits = group.variants.map { it.unit.trim() }.distinctBy { it.lowercase() }
    val sharedUnit = if (distinctUnits.size == 1) distinctUnits.first() else null

    Futuristic3dCard(
        glowAccent = if (anyLowStock) Color(0xFFF59E0B) else palette.glowPrimary,
        secondaryAccent = palette.glowSecondary,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(12.dp),
        modifier = Modifier.testTag("stock_group_card_${group.groupKey}")
    ) {
        // Product Header + Total Value + + Colour/Size CTA
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = group.displayName,
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = palette.glowPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (hasMultipleVariants) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.glowSecondary.copy(alpha = 0.2f),
                            border = BorderStroke(0.8.dp, palette.glowSecondary)
                        ) {
                            Text(
                                text = "${group.variants.size} Variants",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.glowSecondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                val categories = group.variants.map { it.category }.filter { it.isNotBlank() }.distinct()
                val skus = group.variants.map { it.skuCode }.filter { it.isNotBlank() }.distinct()
                if (categories.isNotEmpty() || skus.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        categories.forEach { cat -> StockMetaTag(cat, palette.glowSecondary) }
                        skus.forEach { sku -> StockMetaTag("SKU: $sku", palette.subtleText) }
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = CalendarFormatter.formatCurrency(totalValue),
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = palette.accentGold
                )
                OutlinedButton(
                    onClick = { onAddVariant(first) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .testTag("stock_add_variant_button_${first.id}")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(13.dp), tint = palette.glowPrimary)
                    Spacer(modifier = Modifier.width(2.dp))
                    Text("Colour/Size", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.glowPrimary)
                }
            }
        }

        // Group Total Strip when multiple Colour/Size variants exist under this product
        if (hasMultipleVariants) {
            Spacer(modifier = Modifier.height(8.dp))
            val totalRec = group.variants.sumOf { it.receivedQty }
            val totalWaste = group.variants.sumOf { it.wasteQty }
            val totalGood = group.variants.sumOf { it.availableQty }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StockMiniMetricBox(
                    label = "Total Rec.",
                    value = if (sharedUnit != null) QuantityUnitHelper.formatWithCompound(totalRec, sharedUnit) else "${formatStockQty(totalRec)} units",
                    accent = palette.glowPrimary,
                    modifier = Modifier.weight(1f)
                )
                StockMiniMetricBox(
                    label = "Total Waste",
                    value = if (sharedUnit != null) QuantityUnitHelper.formatWithCompound(totalWaste, sharedUnit) else "${formatStockQty(totalWaste)} units",
                    accent = Color(0xFFFB7185),
                    modifier = Modifier.weight(1f)
                )
                StockMiniMetricBox(
                    label = "Total Good",
                    value = if (sharedUnit != null) QuantityUnitHelper.formatWithCompound(totalGood, sharedUnit) else "${formatStockQty(totalGood)} units",
                    accent = palette.success,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Individual Colour & Size Variant Blocks
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            group.variants.forEach { item ->
                val pendingIncomingQty = pendingQtyByVariant[item.variantKey] ?: 0.0
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stock_item_card_${item.id}"),
                    shape = RoundedCornerShape(14.dp),
                    color = palette.recessedWell.copy(alpha = if (hasMultipleVariants) 0.85f else 0.55f),
                    border = BorderStroke(
                        width = 0.85.dp,
                        color = if (item.isLowStock) Color(0xFFF59E0B).copy(alpha = 0.7f) else palette.borderStroke
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                StockMetaTag("Colour: ${item.colour}", palette.glowMagenta)
                                StockMetaTag("Size: ${item.size}", palette.glowPrimary)
                                StockMetaTag("Unit: ${item.unit}", palette.accentGold)
                                if (item.isLowStock) {
                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = Color(0xFFF59E0B).copy(alpha = 0.2f),
                                        border = BorderStroke(0.8.dp, Color(0xFFF59E0B))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(11.dp))
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text("LOW", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFF59E0B))
                                        }
                                    }
                                }
                            }

                            if (hasMultipleVariants || item.unitPrice > 0.0) {
                                Column(horizontalAlignment = Alignment.End) {
                                    if (hasMultipleVariants) {
                                        Text(
                                            text = CalendarFormatter.formatCurrency(item.availableValue),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.accentGold
                                        )
                                    }
                                    if (item.unitPrice > 0.0) {
                                        Text(
                                            text = "@ ${CalendarFormatter.formatCurrency(item.unitPrice)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.subtleText,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }

                        if (item.supplierName.isNotBlank() || item.storageLocation.isNotBlank() || item.lastPoNumber.isNotBlank() || pendingIncomingQty > 0.0) {
                            Text(
                                text = buildList {
                                    if (item.supplierName.isNotBlank()) add("Supplier: ${item.supplierName}")
                                    if (item.storageLocation.isNotBlank()) add("Shelf: ${item.storageLocation}")
                                    if (item.lastPoNumber.isNotBlank()) add("Last PO: ${item.lastPoNumber}")
                                    if (pendingIncomingQty > 0.0) add("Incoming Pending: +${formatStockQty(pendingIncomingQty)} ${item.unit}")
                                }.joinToString("  •  "),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.subtleText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StockMiniMetricBox(
                                label = "Received",
                                value = QuantityUnitHelper.formatWithCompound(item.receivedQty, item.unit),
                                accent = palette.glowPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            StockMiniMetricBox(
                                label = "Waste",
                                value = QuantityUnitHelper.formatWithCompound(item.wasteQty, item.unit),
                                accent = Color(0xFFFB7185),
                                modifier = Modifier.weight(1f)
                            )
                            StockMiniMetricBox(
                                label = "Good Stock",
                                value = QuantityUnitHelper.formatWithCompound(item.availableQty, item.unit),
                                accent = palette.success,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { onOpenDetails(item) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.glowPrimary, contentColor = Color.Black),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1.25f)
                                    .testTag("stock_details_button_${item.id}")
                            ) {
                                Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("All Details", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { onMinusWaste(item) },
                                enabled = item.wasteQty > 0.0,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.weight(0.55f)
                            ) {
                                Text("-W", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (item.wasteQty > 0.0) palette.accentGold else palette.subtleText)
                            }

                            OutlinedButton(
                                onClick = { onPlusWaste(item) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.weight(0.55f)
                            ) {
                                Text("+W", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFB7185))
                            }

                            IconButton(
                                onClick = { onOpenCustomWaste(item) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = "Custom Waste Balance", tint = Color(0xFFFB7185))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingOrderReceiveCard(
    po: PurchaseOrderWithItems,
    onMarkReceived: () -> Unit,
    onOpenPad: () -> Unit
) {
    val palette = LocalFuturisticPalette.current
    val totalFormatted = remember(po.order.id, po.items, po.order.discountAmount, po.order.vatPercent) {
        val subtotal = po.items.sumOf { it.lineTotal }
        val afterDisc = (subtotal - po.order.discountAmount).coerceAtLeast(0.0)
        val grandTotal = afterDisc + afterDisc * (po.order.vatPercent / 100.0)
        CalendarFormatter.formatCurrency(grandTotal)
    }
    val suppliersText = remember(po.items) {
        po.items.map { it.supplierName }.filter { it.isNotBlank() }.distinct().joinToString(", ")
    }

    Futuristic3dCard(
        glowAccent = palette.accentGold,
        secondaryAccent = palette.glowPrimary,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(12.dp),
        modifier = Modifier.testTag("stock_pending_card_${po.order.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "PO #${po.order.poNumber}",
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = palette.glowPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.accentGold.copy(alpha = 0.2f),
                        border = BorderStroke(0.8.dp, palette.accentGold)
                    ) {
                        Text(
                            text = "PENDING",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.accentGold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = CalendarFormatter.formatShortDate(po.order.orderDateMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.subtleText
                )
                if (suppliersText.isNotBlank()) {
                    Text(
                        text = "Supplier: $suppliersText",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = totalFormatted,
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = palette.accentGold
                )
                Text(
                    text = "${po.items.size} item(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.subtleText
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = palette.recessedWell,
            border = BorderStroke(0.8.dp, palette.borderStroke)
        ) {
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                po.items.forEach { item ->
                    Text(
                        text = "• ${item.productName} (${item.colour}, ${item.size}) — ${QuantityUnitHelper.formatWithCompound(item.quantity, item.unit)} @ ${CalendarFormatter.formatCurrency(item.unitPrice)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onOpenPad,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(0.9f)
                    .testTag("stock_pending_pad_button_${po.order.id}")
            ) {
                Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("View Pad", fontSize = 11.5.sp)
            }
            Button(
                onClick = onMarkReceived,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A), contentColor = Color.White),
                modifier = Modifier
                    .weight(1.3f)
                    .testTag("stock_pending_receive_button_${po.order.id}")
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Received", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun WasteBalanceCard(
    item: StockItemEntity,
    onMinusWaste: () -> Unit,
    onPlusWaste: () -> Unit,
    onOpenCustomAdjust: () -> Unit,
    onOpenDetails: () -> Unit
) {
    val palette = LocalFuturisticPalette.current
    Futuristic3dCard(
        glowAccent = Color(0xFFFB7185),
        secondaryAccent = palette.accentGold,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(12.dp),
        modifier = Modifier.testTag("waste_item_card_${item.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.productName,
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.colour} • ${item.size} • ${item.unit}" +
                        if (item.supplierName.isNotBlank()) " • ${item.supplierName}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "Waste: ${QuantityUnitHelper.formatWithCompound(item.wasteQty, item.unit)}",
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    color = Color(0xFFFB7185)
                )
                Text(
                    text = "Loss: ${CalendarFormatter.formatCurrency(item.wasteValue)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accentGold
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Received: ${QuantityUnitHelper.formatWithCompound(item.receivedQty, item.unit)}  •  Good Left: ${QuantityUnitHelper.formatWithCompound(item.availableQty, item.unit)}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.success,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Details",
                style = MaterialTheme.typography.labelSmall,
                color = palette.glowPrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenDetails)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onMinusWaste,
                enabled = item.wasteQty > 0.0,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("waste_minus_button_${item.id}")
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Minus Waste", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("Minus (-1)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = onPlusWaste,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE11D48), contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("waste_plus_button_${item.id}")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Waste", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("Add (+1)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onOpenCustomAdjust,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("waste_custom_adjust_button_${item.id}")
            ) {
                Icon(Icons.Rounded.Tune, contentDescription = "Custom +/-", modifier = Modifier.size(16.dp), tint = palette.glowPrimary)
            }
        }
    }
}

@Composable
private fun StockMetaTag(text: String, accent: Color) {
    val palette = LocalFuturisticPalette.current
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = palette.recessedWell,
        border = BorderStroke(0.7.dp, accent.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun StockMiniMetricBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalFuturisticPalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = palette.recessedWell,
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, fontSize = 9.5.sp, color = palette.subtleText)
            Text(
                text = value,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptyStockStateCard(
    title: String,
    subtitle: String,
    actionText: String,
    onAction: () -> Unit
) {
    val palette = LocalFuturisticPalette.current
    Futuristic3dCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 26.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.LocalShipping,
                contentDescription = null,
                tint = palette.glowPrimary,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.subtleText
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.glowPrimary, contentColor = Color.Black)
            ) {
                Text(actionText, fontWeight = FontWeight.Bold)
            }
        }
    }
}
