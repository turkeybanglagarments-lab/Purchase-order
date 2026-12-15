package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.StockItemEntity
import com.example.data.local.StockMath
import com.example.data.local.StockMovementEntity
import com.example.data.local.StockMovementType
import com.example.data.local.SupplierEntity
import com.example.ui.components.ConfigureFullBrightnessDialogWindow
import com.example.ui.components.Futuristic3dCard
import com.example.ui.components.NeonGlassOrbButton
import com.example.ui.components.NeonGlossyPillButton
import com.example.ui.components.NeonSettingsCapsuleField
import com.example.ui.theme.LocalFuturisticPalette
import com.example.ui.theme.OrbitronFontFamily
import com.example.util.CalendarFormatter
import com.example.util.QuantityUnitHelper
import java.util.Locale

internal fun formatStockQty(value: Double): String {
    return QuantityUnitHelper.formatExact(value)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductStockDetailsDialog(
    initialItem: StockItemEntity?,
    prefillTemplate: StockItemEntity? = null,
    pendingIncomingQty: Double,
    movements: List<StockMovementEntity>,
    suppliers: List<SupplierEntity>,
    productCatalog: List<String>,
    onDismiss: () -> Unit,
    onSaveDetails: (StockItemEntity) -> Unit,
    onSaveMultipleVariants: (List<StockItemEntity>) -> Unit = { items -> items.forEach(onSaveDetails) },
    onAdjustWaste: (stockItemId: Long, delta: Double, reason: String) -> Unit,
    onDeleteItem: (Long) -> Unit
) {
    val palette = LocalFuturisticPalette.current
    val isNewItem = initialItem == null
    val seed = initialItem ?: prefillTemplate

    var productName by remember(initialItem, prefillTemplate) { mutableStateOf(seed?.productName ?: "") }
    var productMenuExpanded by remember { mutableStateOf(false) }
    var skuCode by remember(initialItem, prefillTemplate) { mutableStateOf(seed?.skuCode ?: "") }
    var category by remember(initialItem, prefillTemplate) { mutableStateOf(seed?.category ?: "") }
    var supplierName by remember(initialItem, prefillTemplate) { mutableStateOf(seed?.supplierName ?: "") }
    var supplierMenuExpanded by remember { mutableStateOf(false) }

    var colour by remember(initialItem, prefillTemplate) {
        mutableStateOf(initialItem?.colour ?: prefillTemplate?.colour ?: "Standard")
    }
    var size by remember(initialItem, prefillTemplate) {
        mutableStateOf(initialItem?.size ?: prefillTemplate?.size ?: "Standard")
    }
    var addedVariants by remember(initialItem, prefillTemplate) {
        mutableStateOf<List<Pair<String, String>>>(emptyList())
    }

    var unit by remember(initialItem, prefillTemplate) { mutableStateOf(seed?.unit ?: "Pcs") }
    var unitMenuExpanded by remember { mutableStateOf(false) }
    var receivedQtyText by remember(initialItem, prefillTemplate) {
        mutableStateOf(if (initialItem != null) formatStockQty(initialItem.receivedQty) else "0")
    }
    var wasteQtyText by remember(initialItem, prefillTemplate) {
        mutableStateOf(if (initialItem != null) formatStockQty(initialItem.wasteQty) else "0")
    }
    var unitPriceText by remember(initialItem, prefillTemplate) {
        mutableStateOf(
            if (seed != null && seed.unitPrice > 0.0) {
                formatStockQty(seed.unitPrice)
            } else ""
        )
    }
    var minAlertText by remember(initialItem, prefillTemplate) {
        mutableStateOf(
            if (seed != null && seed.minStockAlert > 0.0) {
                formatStockQty(seed.minStockAlert)
            } else ""
        )
    }
    var storageLocation by remember(initialItem, prefillTemplate) { mutableStateOf(seed?.storageLocation ?: "") }
    var detailsNotes by remember(initialItem, prefillTemplate) { mutableStateOf(seed?.detailsNotes ?: "") }
    var confirmDelete by remember { mutableStateOf(false) }

    val colourPresets = remember { listOf("White", "Brown", "Black", "Clear", "Natural", "Kraft", "Gold", "N/A") }
    val sizePresets = remember { listOf("Standard", "Small", "Medium", "Large", "5g", "250ml", "1kg") }

    val parsedReceived = QuantityUnitHelper.parseFlexibleQuantity(receivedQtyText, unit)?.coerceAtLeast(0.0) ?: 0.0
    val parsedWaste = QuantityUnitHelper.parseFlexibleQuantity(wasteQtyText, unit)?.coerceAtLeast(0.0) ?: 0.0
    val parsedPrice = unitPriceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val previewAvailable = StockMath.calculateAvailableQty(parsedReceived, parsedWaste)
    val unitOptions = remember { QuantityUnitHelper.STANDARD_UNITS }
    val categoryPresets = remember { listOf("Beverage", "Dry Goods", "Packaging", "Utensils", "Dairy", "Raw Material") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ConfigureFullBrightnessDialogWindow(isDarkMode = palette.isDark)
        Futuristic3dCard(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 18.dp),
            glowAccent = palette.glowPrimary,
            secondaryAccent = palette.glowSecondary,
            cornerRadius = 24.dp,
            contentPadding = PaddingValues(14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                !isNewItem -> "PRODUCT FULL DETAILS"
                                prefillTemplate != null -> "ADD MORE COLOUR / SIZE"
                                else -> "ADD STOCK PRODUCT DETAILS"
                            },
                            fontFamily = OrbitronFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = palette.glowPrimary
                        )
                        Text(
                            text = when {
                                !isNewItem -> "${initialItem?.productName} • ${initialItem?.colour} • ${initialItem?.size}"
                                prefillTemplate != null -> "Add new colour & size variants to ${prefillTemplate.productName}"
                                else -> "Enter complete product specifications & balance"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = palette.glowPrimary)
                    }
                }

                // Live Balance Readout Strip
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = palette.recessedWell,
                    border = BorderStroke(1.dp, palette.glowPrimary.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DetailBalanceTile(
                                label = "Received",
                                value = QuantityUnitHelper.formatWithCompound(parsedReceived, unit),
                                accent = palette.glowPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            DetailBalanceTile(
                                label = "Waste",
                                value = QuantityUnitHelper.formatWithCompound(parsedWaste, unit),
                                accent = Color(0xFFFB7185),
                                modifier = Modifier.weight(1f)
                            )
                            DetailBalanceTile(
                                label = "Good Stock",
                                value = QuantityUnitHelper.formatWithCompound(previewAvailable, unit),
                                accent = palette.success,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Stock Value: ${CalendarFormatter.formatCurrency(previewAvailable * parsedPrice)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentGold,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Waste Value: ${CalendarFormatter.formatCurrency(parsedWaste * parsedPrice)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFB7185),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (pendingIncomingQty > 0.0 || (initialItem?.lastPoNumber?.isNotBlank() == true)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (pendingIncomingQty > 0.0) {
                                    Text(
                                        text = "Pending PO Incoming: +${formatStockQty(pendingIncomingQty)} $unit",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accentGold,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (initialItem?.lastPoNumber?.isNotBlank() == true) {
                                    Text(
                                        text = "Last PO: ${initialItem.lastPoNumber}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.subtleText
                                    )
                                }
                            }
                        }
                    }
                }

                // Product Name with catalog quick-pick
                ExposedDropdownMenuBox(
                    expanded = productMenuExpanded,
                    onExpandedChange = { productMenuExpanded = it }
                ) {
                    NeonSettingsCapsuleField(
                        label = "Product Name *",
                        value = productName,
                        onValueChange = { productName = it },
                        icon = Icons.Rounded.ShoppingBag,
                        iconTint = palette.glowPrimary,
                        placeholder = "e.g., Paper Cup, White Sugar...",
                        compact = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = productMenuExpanded,
                        onDismissRequest = { productMenuExpanded = false },
                        containerColor = palette.glassSurface.copy(alpha = 1f),
                        shadowElevation = 0.dp
                    ) {
                        productCatalog.filterNot { it.equals("Others", ignoreCase = true) }.forEach { prod ->
                            DropdownMenuItem(
                                text = { Text(prod) },
                                onClick = {
                                    productName = prod
                                    productMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonSettingsCapsuleField(
                        label = "SKU / Code",
                        value = skuCode,
                        onValueChange = { skuCode = it },
                        icon = Icons.Rounded.QrCode,
                        iconTint = palette.glowSecondary,
                        placeholder = "SKU-001",
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                    NeonSettingsCapsuleField(
                        label = "Category",
                        value = category,
                        onValueChange = { category = it },
                        icon = Icons.Rounded.Category,
                        iconTint = palette.accentGold,
                        placeholder = "Packaging, Beverage...",
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    categoryPresets.forEach { preset ->
                        FilterChip(
                            selected = category.equals(preset, ignoreCase = true),
                            onClick = { category = preset },
                            label = { Text(preset, fontSize = 11.sp) }
                        )
                    }
                }

                fun addStockPair(clearColourAfter: Boolean, clearSizeAfter: Boolean) {
                    val colTokens = StockMath.parseMultiValueTokens(colour, "").filter { it.isNotBlank() }
                    val sizeTokens = StockMath.parseMultiValueTokens(size, "").filter { it.isNotBlank() }
                    val resolvedCols = colTokens.ifEmpty { listOf("Standard") }
                    val resolvedSizes = sizeTokens.ifEmpty { listOf("Standard") }
                    val newPairs = StockMath.buildColourSizeCombinations(resolvedCols, resolvedSizes)
                    addedVariants = (addedVariants + newPairs).distinctBy { (c, s) ->
                        "${c.lowercase()}|${s.lowercase()}"
                    }
                    if (clearColourAfter) colour = ""
                    if (clearSizeAfter) size = ""
                }

                // Colour Row with circular '+' orb button beside field
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NeonSettingsCapsuleField(
                        label = "Colour",
                        value = colour,
                        onValueChange = { colour = it },
                        icon = Icons.Rounded.Palette,
                        iconTint = palette.glowMagenta,
                        placeholder = if (isNewItem) "e.g. White, Brown, Black" else "",
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (isNewItem) {
                        NeonGlassOrbButton(
                            icon = Icons.Rounded.Add,
                            contentDescription = "Add Colour",
                            accentColor = palette.glowMagenta,
                            orbFillColor = palette.glowSecondary,
                            orbSize = 40.dp,
                            iconSize = 22.dp,
                            onClick = { addStockPair(clearColourAfter = true, clearSizeAfter = false) },
                            modifier = Modifier.testTag("stock_add_colour_button")
                        )
                    }
                }

                if (isNewItem) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        colourPresets.forEach { preset ->
                            FilterChip(
                                selected = colour.equals(preset, ignoreCase = true),
                                onClick = { colour = preset },
                                label = { Text(preset, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                // Size Row with circular '+' orb button beside field
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NeonSettingsCapsuleField(
                        label = "Size",
                        value = size,
                        onValueChange = { size = it },
                        icon = Icons.Rounded.Straighten,
                        iconTint = palette.glowPrimary,
                        placeholder = if (isNewItem) "e.g. Small, Large, 5g" else "",
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (isNewItem) {
                        NeonGlassOrbButton(
                            icon = Icons.Rounded.Add,
                            contentDescription = "Add Size",
                            accentColor = palette.glowPrimary,
                            orbFillColor = palette.glowBlue,
                            orbSize = 40.dp,
                            iconSize = 22.dp,
                            onClick = { addStockPair(clearColourAfter = false, clearSizeAfter = true) },
                            modifier = Modifier.testTag("stock_add_size_button")
                        )
                    }
                }

                if (isNewItem) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        sizePresets.forEach { preset ->
                            FilterChip(
                                selected = size.equals(preset, ignoreCase = true),
                                onClick = { size = preset },
                                label = { Text(preset, fontSize = 11.sp) }
                            )
                        }
                    }

                    if (addedVariants.isNotEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = palette.recessedWell,
                            border = BorderStroke(0.8.dp, palette.glowPrimary.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                val activeStockUnit = unit.trim().ifBlank { "Pcs" }
                                Text(
                                    text = "Added Variants (${addedVariants.size}) • ${formatStockQty(parsedReceived)} $activeStockUnit:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.glowPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    addedVariants.forEach { (c, s) ->
                                        FilterChip(
                                            selected = true,
                                            onClick = {
                                                addedVariants = addedVariants.filterNot { (ec, es) ->
                                                    ec.equals(c, true) && es.equals(s, true)
                                                }
                                            },
                                            label = { Text("$c • $s (${formatStockQty(parsedReceived)} $activeStockUnit) ×", fontSize = 11.sp) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExposedDropdownMenuBox(
                        expanded = supplierMenuExpanded,
                        onExpandedChange = { supplierMenuExpanded = it },
                        modifier = Modifier.weight(1.25f)
                    ) {
                        NeonSettingsCapsuleField(
                            label = "Supplier",
                            value = supplierName,
                            onValueChange = { supplierName = it },
                            icon = Icons.Rounded.Storefront,
                            iconTint = palette.glowSecondary,
                            placeholder = "Select or type supplier",
                            compact = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryEditable)
                        )
                        if (suppliers.isNotEmpty()) {
                            ExposedDropdownMenu(
                                expanded = supplierMenuExpanded,
                                onDismissRequest = { supplierMenuExpanded = false },
                                containerColor = palette.glassSurface.copy(alpha = 1f),
                                shadowElevation = 0.dp
                            ) {
                                suppliers.forEach { sup ->
                                    DropdownMenuItem(
                                        text = { Text(sup.name) },
                                        onClick = {
                                            supplierName = sup.name
                                            supplierMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = unitMenuExpanded,
                        onExpandedChange = { unitMenuExpanded = it },
                        modifier = Modifier.weight(0.75f)
                    ) {
                        NeonSettingsCapsuleField(
                            label = "Unit",
                            value = unit,
                            onValueChange = { unit = it },
                            icon = Icons.Rounded.Inventory2,
                            iconTint = palette.accentGold,
                            compact = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = unitMenuExpanded,
                            onDismissRequest = { unitMenuExpanded = false },
                            containerColor = palette.glassSurface.copy(alpha = 1f),
                            shadowElevation = 0.dp
                        ) {
                            unitOptions.forEach { u ->
                                DropdownMenuItem(
                                    text = { Text(u) },
                                    onClick = {
                                        unit = u
                                        unitMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonSettingsCapsuleField(
                        label = "Received Qty",
                        value = receivedQtyText,
                        onValueChange = { receivedQtyText = it },
                        icon = Icons.Rounded.Inventory2,
                        iconTint = palette.glowPrimary,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                    NeonSettingsCapsuleField(
                        label = "Waste Qty",
                        value = wasteQtyText,
                        onValueChange = { wasteQtyText = it },
                        icon = Icons.Rounded.RestoreFromTrash,
                        iconTint = Color(0xFFFB7185),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonSettingsCapsuleField(
                        label = "Unit Price (৳)",
                        value = unitPriceText,
                        onValueChange = { unitPriceText = it },
                        icon = Icons.Rounded.Payments,
                        iconTint = palette.accentGold,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                    NeonSettingsCapsuleField(
                        label = "Min Alert Qty",
                        value = minAlertText,
                        onValueChange = { minAlertText = it },
                        icon = Icons.Rounded.NotificationsActive,
                        iconTint = palette.glowMagenta,
                        placeholder = "e.g., 10",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                NeonSettingsCapsuleField(
                    label = "Shelf / Storage Location",
                    value = storageLocation,
                    onValueChange = { storageLocation = it },
                    icon = Icons.Rounded.LocationOn,
                    iconTint = palette.success,
                    placeholder = "e.g., Store Room A • Rack 3",
                    compact = true
                )

                NeonSettingsCapsuleField(
                    label = "Product Specifications & Notes",
                    value = detailsNotes,
                    onValueChange = { detailsNotes = it },
                    icon = Icons.Rounded.Notes,
                    iconTint = palette.glowSecondary,
                    placeholder = "Brand, grade, packaging details, batch notes...",
                    singleLine = false,
                    maxLines = 3,
                    compact = true
                )

                // Quick Waste Stepper directly inside Details for existing items
                if (initialItem != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = palette.glassSurface,
                        border = BorderStroke(1.dp, Color(0xFFFB7185).copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Quick Waste Balance Stepper",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFB7185)
                                )
                                Text(
                                    text = "Current waste: ${formatStockQty(initialItem.wasteQty)} ${initialItem.unit}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.subtleText
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        onAdjustWaste(initialItem.id, -1.0, "Quick waste minus (-1)")
                                        val next = (parsedWaste - 1.0).coerceAtLeast(0.0)
                                        wasteQtyText = formatStockQty(next)
                                    },
                                    enabled = initialItem.wasteQty > 0.0,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Minus Waste", modifier = Modifier.size(16.dp))
                                    Text("1", fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = {
                                        onAdjustWaste(initialItem.id, 1.0, "Quick waste add (+1)")
                                        wasteQtyText = formatStockQty(parsedWaste + 1.0)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFE11D48),
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Add Waste", modifier = Modifier.size(16.dp))
                                    Text("1", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Product Stock & Waste Movement Log
                if (movements.isNotEmpty()) {
                    Text(
                        text = "RECENT STOCK & WASTE LOG (${movements.size})",
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = palette.glowPrimary
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = palette.recessedWell,
                        border = BorderStroke(0.8.dp, palette.borderStroke)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            movements.take(8).forEach { move ->
                                val badgeColor = when (move.movementType) {
                                    StockMovementType.PO_RECEIVED, StockMovementType.MANUAL_RESTOCK -> palette.success
                                    StockMovementType.WASTE_ADD -> Color(0xFFFB7185)
                                    StockMovementType.WASTE_MINUS -> palette.accentGold
                                    else -> palette.glowPrimary
                                }
                                val signPrefix = when (move.movementType) {
                                    StockMovementType.PO_RECEIVED, StockMovementType.MANUAL_RESTOCK -> "+"
                                    StockMovementType.WASTE_ADD -> "+Waste "
                                    StockMovementType.WASTE_MINUS -> "Waste "
                                    else -> ""
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = move.reason.ifBlank { move.movementType },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append(CalendarFormatter.formatShortDate(move.createdAt))
                                                if (move.referencePoNumber.isNotBlank()) {
                                                    append(" • PO #${move.referencePoNumber}")
                                                }
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.subtleText,
                                            fontSize = 10.sp
                                        )
                                    }
                                    Text(
                                        text = "$signPrefix${formatStockQty(move.quantityDelta)} ${move.unit}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeColor
                                    )
                                }
                            }
                        }
                    }
                }

                // Save / Delete Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (initialItem != null) {
                        IconButton(
                            onClick = { confirmDelete = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete Stock Item",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    val resolvedNewCombinations = remember(
                        isNewItem,
                        addedVariants,
                        colour,
                        size
                    ) {
                        if (!isNewItem) {
                            listOf(colour.trim().ifBlank { "Standard" } to size.trim().ifBlank { "Standard" })
                        } else if (addedVariants.isNotEmpty()) {
                            val extra = if (colour.isNotBlank() && size.isNotBlank()) {
                                StockMath.buildColourSizeCombinations(
                                    StockMath.parseMultiValueTokens(colour, "Standard"),
                                    StockMath.parseMultiValueTokens(size, "Standard")
                                )
                            } else {
                                emptyList()
                            }
                            (addedVariants + extra).distinctBy { (c, s) -> "${c.lowercase()}|${s.lowercase()}" }
                        } else {
                            StockMath.buildColourSizeCombinations(
                                StockMath.parseMultiValueTokens(colour, "Standard"),
                                StockMath.parseMultiValueTokens(size, "Standard")
                            )
                        }
                    }
                    NeonGlossyPillButton(
                        text = when {
                            !isNewItem -> "Update Details"
                            resolvedNewCombinations.size > 1 -> "Save ${resolvedNewCombinations.size} Variants"
                            else -> "Save Product"
                        },
                        icon = Icons.Rounded.Save,
                        startColor = palette.glowPrimary,
                        endColor = palette.glowSecondary,
                        enabled = productName.isNotBlank(),
                        onClick = {
                            val cleanUnit = unit.trim().ifBlank { "Pcs" }
                            val minAlertVal = minAlertText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                            if (!isNewItem || resolvedNewCombinations.size <= 1) {
                                val singleCol = resolvedNewCombinations.firstOrNull()?.first ?: colour.trim().ifBlank { "Standard" }
                                val singleSize = resolvedNewCombinations.firstOrNull()?.second ?: size.trim().ifBlank { "Standard" }
                                val updated = (initialItem ?: StockItemEntity(
                                    variantKey = StockMath.buildVariantKey(productName, singleCol, singleSize, cleanUnit),
                                    productName = productName.trim()
                                )).copy(
                                    productName = productName.trim(),
                                    skuCode = skuCode.trim(),
                                    category = category.trim(),
                                    supplierName = supplierName.trim(),
                                    colour = singleCol,
                                    size = singleSize,
                                    unit = cleanUnit,
                                    receivedQty = parsedReceived,
                                    wasteQty = parsedWaste,
                                    unitPrice = parsedPrice,
                                    minStockAlert = minAlertVal,
                                    storageLocation = storageLocation.trim(),
                                    detailsNotes = detailsNotes.trim()
                                )
                                onSaveDetails(updated)
                            } else {
                                val entities = resolvedNewCombinations.map { (vCol, vSize) ->
                                    StockItemEntity(
                                        variantKey = StockMath.buildVariantKey(productName, vCol, vSize, cleanUnit),
                                        productName = productName.trim(),
                                        skuCode = skuCode.trim(),
                                        category = category.trim(),
                                        supplierName = supplierName.trim(),
                                        colour = vCol,
                                        size = vSize,
                                        unit = cleanUnit,
                                        receivedQty = parsedReceived,
                                        wasteQty = parsedWaste,
                                        unitPrice = parsedPrice,
                                        minStockAlert = minAlertVal,
                                        storageLocation = storageLocation.trim(),
                                        detailsNotes = detailsNotes.trim()
                                    )
                                }
                                onSaveMultipleVariants(entities)
                            }
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_product_details_button")
                    )
                }
            }
        }
    }

    if (confirmDelete && initialItem != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            icon = { Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Remove Product from Stock?") },
            text = { Text("Remove '${initialItem.productName} (${initialItem.colour}, ${initialItem.size})' and its stock logs?") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteItem(initialItem.id)
                    confirmDelete = false
                    onDismiss()
                }) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DetailBalanceTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalFuturisticPalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = palette.glassSurface,
        border = BorderStroke(0.9.dp, accent.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.subtleText, fontSize = 10.sp)
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddOrAdjustWasteDialog(
    targetStockItem: StockItemEntity?,
    existingStockItems: List<StockItemEntity>,
    suppliers: List<SupplierEntity>,
    productCatalog: List<String>,
    onDismiss: () -> Unit,
    onAdjustExistingWaste: (stockItemId: Long, delta: Double, reason: String) -> Unit,
    onAddNewWasteItem: (
        productName: String,
        supplierName: String,
        colour: String,
        size: String,
        unit: String,
        wasteQty: Double,
        unitPrice: Double,
        reason: String
    ) -> Unit
) {
    val palette = LocalFuturisticPalette.current
    var isAddMode by remember(targetStockItem) { mutableStateOf(true) }
    var selectedExisting by remember(targetStockItem) { mutableStateOf(targetStockItem) }
    var productName by remember(targetStockItem) { mutableStateOf(targetStockItem?.productName ?: "") }
    var productMenuExpanded by remember { mutableStateOf(false) }
    var supplierName by remember(targetStockItem) { mutableStateOf(targetStockItem?.supplierName ?: "") }
    var colour by remember(targetStockItem) { mutableStateOf(targetStockItem?.colour ?: "Standard") }
    var size by remember(targetStockItem) { mutableStateOf(targetStockItem?.size ?: "Standard") }
    var unit by remember(targetStockItem) { mutableStateOf(targetStockItem?.unit ?: "Pcs") }
    var unitPriceText by remember(targetStockItem) {
        mutableStateOf(if (targetStockItem != null && targetStockItem.unitPrice > 0.0) formatStockQty(targetStockItem.unitPrice) else "")
    }
    var qtyText by remember { mutableStateOf("1") }
    var subQtyText by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("Damaged / Spoiled") }

    val reasonPresets = remember(isAddMode) {
        if (isAddMode) {
            listOf("Damaged / Torn", "Expired", "Spilled / Spoiled", "Quality Reject")
        } else {
            listOf("Recovered to Good Stock", "Disposed / Cleared", "Count Correction")
        }
    }
    val quickAmounts = remember { listOf(0.25, 0.5, 1.0, 2.0, 5.0, 10.0) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ConfigureFullBrightnessDialogWindow(isDarkMode = palette.isDark)
        Futuristic3dCard(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 18.dp),
            glowAccent = Color(0xFFFB7185),
            secondaryAccent = palette.accentGold,
            cornerRadius = 24.dp,
            contentPadding = PaddingValues(14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 640.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (selectedExisting != null) "WASTE ADD / MINUS" else "ADD WASTE ITEM",
                            fontFamily = OrbitronFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = Color(0xFFFB7185)
                        )
                        Text(
                            text = selectedExisting?.let {
                                "${it.productName} (${it.colour}, ${it.size}) • Current Waste: ${formatStockQty(it.wasteQty)} ${it.unit}"
                            } ?: "Pick a stocked item or enter a custom waste item",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.subtleText
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = palette.glowPrimary)
                    }
                }

                // Quick pick from existing Stock items if opened globally
                if (targetStockItem == null && existingStockItems.isNotEmpty()) {
                    Text(
                        text = "Select Existing Stock Product (Optional)",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.glowPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = selectedExisting == null,
                            onClick = {
                                selectedExisting = null
                                productName = ""
                            },
                            label = { Text("Custom New Item", fontSize = 11.sp) }
                        )
                        existingStockItems.take(10).forEach { stock ->
                            FilterChip(
                                selected = selectedExisting?.id == stock.id,
                                onClick = {
                                    selectedExisting = stock
                                    productName = stock.productName
                                    supplierName = stock.supplierName
                                    colour = stock.colour
                                    size = stock.size
                                    unit = stock.unit
                                    unitPriceText = if (stock.unitPrice > 0.0) formatStockQty(stock.unitPrice) else ""
                                },
                                label = { Text("${stock.productName} (${stock.colour})", fontSize = 11.sp) }
                            )
                        }
                    }
                }

                // Add (+) vs Minus (-) toggle when targeting an existing stock item
                if (selectedExisting != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                isAddMode = true
                                reason = "Damaged / Torn"
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isAddMode) Color(0xFFE11D48) else palette.recessedWell,
                                contentColor = if (isAddMode) Color.White else MaterialTheme.colorScheme.onSurface
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("waste_mode_add_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Waste (+)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Button(
                            onClick = {
                                isAddMode = false
                                reason = "Recovered / Cleared"
                            },
                            enabled = (selectedExisting?.wasteQty ?: 0.0) > 0.0,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!isAddMode) palette.accentGold else palette.recessedWell,
                                contentColor = if (!isAddMode) Color.Black else MaterialTheme.colorScheme.onSurface
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("waste_mode_minus_button")
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Minus Waste (-)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }

                if (selectedExisting == null) {
                    ExposedDropdownMenuBox(
                        expanded = productMenuExpanded,
                        onExpandedChange = { productMenuExpanded = it }
                    ) {
                        NeonSettingsCapsuleField(
                            label = "Waste Product Name *",
                            value = productName,
                            onValueChange = { productName = it },
                            icon = Icons.Rounded.ShoppingBag,
                            iconTint = Color(0xFFFB7185),
                            placeholder = "Enter or select product",
                            compact = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = productMenuExpanded,
                            onDismissRequest = { productMenuExpanded = false },
                            containerColor = palette.glassSurface.copy(alpha = 1f),
                            shadowElevation = 0.dp
                        ) {
                            productCatalog.filterNot { it.equals("Others", ignoreCase = true) }.forEach { prod ->
                                DropdownMenuItem(
                                    text = { Text(prod) },
                                    onClick = {
                                        productName = prod
                                        productMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeonSettingsCapsuleField(
                            label = "Colour",
                            value = colour,
                            onValueChange = { colour = it },
                            icon = Icons.Rounded.Palette,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                        NeonSettingsCapsuleField(
                            label = "Size",
                            value = size,
                            onValueChange = { size = it },
                            icon = Icons.Rounded.Straighten,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeonSettingsCapsuleField(
                            label = "Unit",
                            value = unit,
                            onValueChange = { unit = it },
                            icon = Icons.Rounded.Inventory2,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                        NeonSettingsCapsuleField(
                            label = "Unit Price (৳)",
                            value = unitPriceText,
                            onValueChange = { unitPriceText = it },
                            icon = Icons.Rounded.Payments,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (suppliers.isNotEmpty() || supplierName.isNotBlank()) {
                        NeonSettingsCapsuleField(
                            label = "Supplier (Optional)",
                            value = supplierName,
                            onValueChange = { supplierName = it },
                            icon = Icons.Rounded.Storefront,
                            compact = true
                        )
                    }
                }

                val wasteSubSpec = remember(unit) { QuantityUnitHelper.subUnitFor(unit) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    NeonSettingsCapsuleField(
                        label = if (isAddMode) {
                            if (wasteSubSpec != null) "Add (${wasteSubSpec.parentUnit})" else "Waste Qty to Add (+)"
                        } else {
                            if (wasteSubSpec != null) "Minus (${wasteSubSpec.parentUnit})" else "Waste Qty to Minus (-)"
                        },
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        icon = if (isAddMode) Icons.Rounded.Add else Icons.Rounded.Remove,
                        iconTint = if (isAddMode) Color(0xFFFB7185) else palette.accentGold,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        compact = true,
                        inputModifier = Modifier.testTag("waste_qty_input"),
                        modifier = Modifier.weight(1f)
                    )
                    if (wasteSubSpec != null) {
                        NeonSettingsCapsuleField(
                            label = "+ ${wasteSubSpec.subUnitLabel}",
                            value = subQtyText,
                            onValueChange = { subQtyText = it },
                            icon = if (isAddMode) Icons.Rounded.Add else Icons.Rounded.Remove,
                            iconTint = palette.glowPrimary,
                            placeholder = "0 ${wasteSubSpec.subUnitShort}",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            compact = true,
                            modifier = Modifier.weight(0.95f)
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (wasteSubSpec != null && wasteSubSpec.factorPerParent == 1000.0) {
                        listOf("250 ${wasteSubSpec.subUnitShort}" to "250", "500 ${wasteSubSpec.subUnitShort}" to "500", "750 ${wasteSubSpec.subUnitShort}" to "750").forEach { (lbl, subVal) ->
                            FilterChip(
                                selected = subQtyText.trim() == subVal,
                                onClick = {
                                    if (qtyText.isBlank()) qtyText = "0"
                                    subQtyText = subVal
                                },
                                label = { Text("${if (isAddMode) "+" else "-"}$lbl", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                            )
                        }
                    }
                    quickAmounts.forEach { amt ->
                        FilterChip(
                            selected = qtyText.toDoubleOrNull() == amt && subQtyText.isBlank(),
                            onClick = {
                                qtyText = formatStockQty(amt)
                                subQtyText = ""
                            },
                            label = {
                                Text(
                                    text = "${if (isAddMode) "+" else "-"}${formatStockQty(amt)}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }
                        )
                    }
                }

                NeonSettingsCapsuleField(
                    label = "Reason / Note",
                    value = reason,
                    onValueChange = { reason = it },
                    icon = Icons.Rounded.Notes,
                    iconTint = palette.glowPrimary,
                    compact = true
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    reasonPresets.forEach { preset ->
                        FilterChip(
                            selected = reason.equals(preset, ignoreCase = true),
                            onClick = { reason = preset },
                            label = { Text(preset, fontSize = 11.sp) }
                        )
                    }
                }

                val parsedQty = (QuantityUnitHelper.combineMainAndSub(qtyText, subQtyText, unit) ?: 0.0).coerceAtLeast(0.0)
                val currentItem = selectedExisting
                val projectedWaste = if (currentItem != null) {
                    val delta = if (isAddMode) parsedQty else -parsedQty
                    StockMath.applyWasteDelta(currentItem.wasteQty, delta).first
                } else {
                    parsedQty
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = palette.recessedWell,
                    border = BorderStroke(0.8.dp, Color(0xFFFB7185).copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "New Waste Stock Balance:",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.subtleText
                        )
                        Text(
                            text = QuantityUnitHelper.formatWithCompound(projectedWaste, unit),
                            fontFamily = OrbitronFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = Color(0xFFFB7185)
                        )
                    }
                }

                NeonGlossyPillButton(
                    text = if (isAddMode) "Confirm Add Waste (+)" else "Confirm Minus Waste (-)",
                    icon = if (isAddMode) Icons.Rounded.Add else Icons.Rounded.Remove,
                    startColor = if (isAddMode) Color(0xFFE11D48) else palette.accentGold,
                    endColor = if (isAddMode) Color(0xFFBE123C) else palette.glowPrimary,
                    enabled = parsedQty > 0.0 && (selectedExisting != null || productName.isNotBlank()),
                    onClick = {
                        val existing = selectedExisting
                        if (existing != null) {
                            val delta = if (isAddMode) parsedQty else -parsedQty
                            onAdjustExistingWaste(existing.id, delta, reason)
                        } else {
                            onAddNewWasteItem(
                                productName,
                                supplierName,
                                colour,
                                size,
                                unit,
                                parsedQty,
                                unitPriceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                                reason
                            )
                        }
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_waste_adjust_button")
                )
            }
        }
    }
}
