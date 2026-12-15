package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.PaymentTermOptions
import com.example.data.local.StockMath
import com.example.data.local.SupplierEntity
import com.example.data.remote.WeatherUiState
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import com.example.ui.components.ConfigureFullBrightnessDialogWindow
import com.example.ui.components.Futuristic3dCard
import com.example.ui.components.IsometricCube3dIcon
import com.example.ui.components.LiveTelemetry3dPanel
import com.example.ui.components.NeonGlassOrbButton
import com.example.ui.components.NeonGlossyChip
import com.example.ui.components.NeonGlossyIconTile
import com.example.ui.components.NeonGlossyPillButton
import com.example.ui.components.NeonRecessedInputPill
import com.example.ui.components.NeonSettingsCapsuleField
import com.example.ui.components.SparkleCluster3dOrb
import com.example.ui.components.drawGaussianNeonCircle
import com.example.ui.components.drawMultiPassNeonGlow
import com.example.ui.theme.LocalFuturisticPalette
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.viewmodel.DraftPoItem
import com.example.ui.viewmodel.DraftPurchaseOrderState
import com.example.util.CalendarFormatter
import com.example.util.QuantityUnitHelper
import com.example.util.StackedDateInfo
import kotlinx.coroutines.flow.StateFlow

private data class QuickPresetPill(
    val label: String,
    val isColour: Boolean
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WorkspaceScreen(
    draftOrder: DraftPurchaseOrderState,
    editingItem: DraftPoItem?,
    suppliers: List<SupplierEntity>,
    productCatalog: List<String>,
    liveDateInfoFlow: StateFlow<StackedDateInfo>,
    weatherState: WeatherUiState,
    onRefreshWeather: () -> Unit,
    onRequestLocation: () -> Unit,
    onUpdateMetadata: (
        poNumber: String?,
        deliveryDateText: String?,
        notes: String?,
        discountText: String?,
        vatPercentText: String?
    ) -> Unit,
    onSelectPaymentTerm: (String) -> Unit,
    onAddOrUpdateItem: (
        productName: String,
        supplierId: Long?,
        supplierName: String,
        colour: String,
        size: String,
        quantity: Double,
        unit: String,
        unitPrice: Double
    ) -> Unit,
    onAddMultipleItems: (List<DraftPoItem>) -> Unit,
    onEditItem: (DraftPoItem) -> Unit,
    onCancelEditItem: () -> Unit,
    onRemoveItem: (String) -> Unit,
    onQuickAddSupplier: (SupplierEntity, onSaved: (Long, String) -> Unit) -> Unit,
    onSaveOrder: (openPadAfter: Boolean) -> Unit,
    onOpenOfficialPad: () -> Unit,
    onOpenMoneyReceipt: () -> Unit = {},
    onExportPdf: () -> Unit,
    onStartNewOrder: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val palette = LocalFuturisticPalette.current
    val focusManager = LocalFocusManager.current

    var selectedProduct by remember { mutableStateOf("White Sugar") }
    var customProductName by remember { mutableStateOf("") }
    var productMenuExpanded by remember { mutableStateOf(false) }

    var selectedSupplierId by remember { mutableStateOf<Long?>(null) }
    var selectedSupplierName by remember { mutableStateOf("") }
    var supplierMenuExpanded by remember { mutableStateOf(false) }

    var colour by remember { mutableStateOf("White") }
    var colourMenuExpanded by remember { mutableStateOf(false) }
    var size by remember { mutableStateOf("Standard") }
    var sizeMenuExpanded by remember { mutableStateOf(false) }

    var addedVariants by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var customVariantQtys by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var customVariantRates by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var customVariantUnits by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var activeRowUnitMenuKey by remember { mutableStateOf<String?>(null) }

    var quantityText by remember { mutableStateOf("1") }
    var subQuantityText by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("Pcs") }
    var unitMenuExpanded by remember { mutableStateOf(false) }
    var unitPriceText by remember { mutableStateOf("") }

    var showPoOptions by remember { mutableStateOf(false) }
    var showQuickSupplierDialog by remember { mutableStateOf(false) }

    // Populate form when editing an existing item
    LaunchedEffect(editingItem) {
        if (editingItem != null) {
            addedVariants = emptyList()
            customVariantQtys = emptyMap()
            customVariantRates = emptyMap()
            customVariantUnits = emptyMap()
            activeRowUnitMenuKey = null
            val isInCatalog = productCatalog.any {
                it.equals(editingItem.productName, ignoreCase = true) && !it.equals("Others", ignoreCase = true)
            }
            if (isInCatalog) {
                selectedProduct = editingItem.productName
                customProductName = ""
            } else {
                selectedProduct = "Others"
                customProductName = editingItem.productName
            }
            selectedSupplierId = editingItem.supplierId
            selectedSupplierName = editingItem.supplierName
            colour = editingItem.colour
            size = editingItem.size
            unit = editingItem.unit
            val (mainStr, subStr) = QuantityUnitHelper.splitToMainAndSub(editingItem.quantity, editingItem.unit)
            quantityText = mainStr
            subQuantityText = subStr
            unitPriceText = if (editingItem.unitPrice > 0.0) QuantityUnitHelper.formatExact(editingItem.unitPrice) else ""
        }
    }

    // Auto-select first saved supplier if user hasn't picked one yet
    LaunchedEffect(suppliers) {
        if (selectedSupplierName.isBlank() && suppliers.isNotEmpty()) {
            selectedSupplierId = suppliers.first().id
            selectedSupplierName = suppliers.first().name
        }
    }

    val colourPresets = remember { listOf("White", "Brown", "Black", "Clear", "Natural", "Kraft", "Gold", "N/A") }
    val sizePresets = remember { listOf("Standard", "Small", "Medium", "Large", "5g", "250ml", "1kg", "6\"", "8\"") }
    val combinedStripPresets = remember {
        listOf(
            QuickPresetPill("White", true),
            QuickPresetPill("Brown", true),
            QuickPresetPill("Black", true),
            QuickPresetPill("Small", false),
            QuickPresetPill("Medium", false),
            QuickPresetPill("Large", false),
            QuickPresetPill("Standard", false),
            QuickPresetPill("Clear", true),
            QuickPresetPill("Natural", true),
            QuickPresetPill("Kraft", true),
            QuickPresetPill("5g", false),
            QuickPresetPill("250ml", false),
            QuickPresetPill("1kg", false)
        )
    }
    val unitOptions = remember { QuantityUnitHelper.STANDARD_UNITS }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 2.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // 1. Live Time, Stacked Dates (Eng / Bangla / Bangla Hijri), City Skyline & Weather
        item(key = "live_telemetry_panel") {
            LiveTelemetry3dPanel(
                dateInfoFlow = liveDateInfoFlow,
                weatherState = weatherState,
                onRefreshWeather = onRefreshWeather,
                onRequestLocation = onRequestLocation
            )
        }

        // 1b. Quick-Launch Document Strip: Official Pad & Euro Bangla Money Receipt
        item(key = "quick_document_strip") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NeonGlossyPillButton(
                    text = "Official PO Pad",
                    icon = Icons.Rounded.Description,
                    startColor = palette.accentGold,
                    endColor = palette.accentGoldDeep,
                    contentColor = Color(0xFF1A0F00),
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                    onClick = onOpenOfficialPad,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("top_open_official_pad_button")
                )
                NeonGlossyPillButton(
                    text = "Money Receipt",
                    icon = Icons.Rounded.Payments,
                    startColor = palette.glowPrimary,
                    endColor = Color(0xFF062C7A),
                    contentColor = Color.White,
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                    onClick = onOpenMoneyReceipt,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("top_open_money_receipt_button")
                )
            }
        }

        // 2. Golden Metallic 3D Glass PO Header Banner
        item {
            GoldenPoMetadataBanner(
                draftOrder = draftOrder,
                expanded = showPoOptions,
                onToggleExpand = { showPoOptions = !showPoOptions },
                onStartNewOrder = onStartNewOrder,
                onUpdateMetadata = onUpdateMetadata
            )
        }

        // 3. ADD PRODUCT ITEM Glossy 3D Neon Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 9.dp)
            ) {
                Futuristic3dCard(
                    modifier = Modifier.fillMaxWidth(),
                    glowAccent = palette.glowPrimary,
                    secondaryAccent = palette.glowMagenta,
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    // Floating Purple-Magenta 3D Header Pill with SparkleCluster3dOrb docked at top-left
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, top = 4.dp, end = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(contentAlignment = Alignment.CenterStart) {
                            // Elongated purple-magenta glowing pill behind the orb
                            Row(
                                modifier = Modifier
                                    .padding(start = 12.dp)
                                    .drawBehind {
                                        if (palette.isDark) {
                                            drawMultiPassNeonGlow(
                                                primaryColor = palette.glowMagenta,
                                                secondaryColor = palette.glowSecondary,
                                                cornerRadiusPx = 22.dp.toPx(),
                                                intensity = 1.25f
                                            )
                                        }
                                    }
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color(0xFF5B21B6),
                                                palette.glowSecondary,
                                                Color(0xFF9333EA),
                                                Color(0xFF6B21A8)
                                            )
                                        )
                                    )
                                    .border(
                                        width = 1.6.dp,
                                        brush = Brush.linearGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.92f),
                                                palette.glowMagenta,
                                                palette.glowPrimary.copy(alpha = 0.85f),
                                                Color.White.copy(alpha = 0.78f)
                                            )
                                        ),
                                        shape = RoundedCornerShape(22.dp)
                                    )
                                    .drawWithContent {
                                        drawContent()
                                        drawRoundRect(
                                            brush = Brush.verticalGradient(
                                                listOf(Color.White.copy(alpha = 0.34f), Color.Transparent)
                                            ),
                                            topLeft = Offset(8.dp.toPx(), 1.5.dp.toPx()),
                                            size = Size(this.size.width - 16.dp.toPx(), this.size.height * 0.44f),
                                            cornerRadius = CornerRadius(18.dp.toPx())
                                        )
                                    }
                                    .padding(start = 38.dp, end = 22.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (editingItem == null) "ADD PRODUCT ITEM" else "EDIT PRODUCT ITEM",
                                    style = TextStyle(
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.5.sp,
                                        letterSpacing = 0.6.sp,
                                        shadow = Shadow(color = palette.glowMagenta, blurRadius = 10f)
                                    )
                                )
                            }

                            // Overlapping 3D Sparkle Orb at left edge
                            SparkleCluster3dOrb(size = 44.dp)
                        }

                        if (editingItem != null) {
                            TextButton(onClick = onCancelEditItem) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Cancel Edit",
                                    tint = palette.glowMagenta,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Cancel", color = palette.glowMagenta, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 11.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        // Quick Select Product Header (3D Isometric Cube) + Glossy Horizontal Pills
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IsometricCube3dIcon(size = 21.dp)
                                Spacer(modifier = Modifier.width(7.dp))
                                Text(
                                    text = "Quick Select Product",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(productCatalog, key = { it }) { productName ->
                                    val isSelected = selectedProduct.equals(productName, ignoreCase = true)
                                    NeonGlossyChip(
                                        label = productName,
                                        selected = isSelected,
                                        showCheckmark = true,
                                        cornerRadius = 13.dp,
                                        horizontalPadding = 13.dp,
                                        verticalPadding = 7.dp,
                                        fontSize = 13.sp,
                                        minHeight = 36.dp,
                                        onClick = { selectedProduct = productName }
                                    )
                                }
                            }
                        }

                        // Product Name (Auto List) with Glowing Blue Bag Tile
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            NeonGlossyIconTile(
                                icon = Icons.Rounded.ShoppingBag,
                                contentDescription = null,
                                accentColor = palette.glowBlue,
                                size = 46.dp,
                                iconSize = 25.dp
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Product Name (Auto List)",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                ExposedDropdownMenuBox(
                                    expanded = productMenuExpanded,
                                    onExpandedChange = { expanded ->
                                        if (expanded) focusManager.clearFocus(force = true)
                                        productMenuExpanded = expanded
                                    }
                                ) {
                                    NeonRecessedInputPill(
                                        value = selectedProduct,
                                        onValueChange = {},
                                        readOnly = true,
                                        showDropdownChevron = true,
                                        fontSize = 15.sp,
                                        minHeight = 42.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                            .testTag("product_dropdown")
                                    )
                                    ExposedDropdownMenu(
                                        expanded = productMenuExpanded,
                                        onDismissRequest = { productMenuExpanded = false },
                                        containerColor = palette.glassSurface.copy(alpha = 1f),
                                        shadowElevation = 0.dp
                                    ) {
                                        productCatalog.forEach { prod ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = prod,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        fontWeight = if (prod.equals(selectedProduct, true)) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                },
                                                onClick = {
                                                    selectedProduct = prod
                                                    productMenuExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Custom Product Input when "Others" is chosen
                        AnimatedVisibility(visible = selectedProduct.equals("Others", ignoreCase = true)) {
                            Column {
                                Text(
                                    text = "Custom Product Name *",
                                    color = palette.glowPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                NeonRecessedInputPill(
                                    value = customProductName,
                                    onValueChange = { customProductName = it },
                                    placeholder = "Enter custom product name...",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("custom_product_input")
                                )
                            }
                        }

                        // Supplier * Row with Glowing Purple Truck Tile + Blazing Magenta '+' Action Tile
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NeonGlossyIconTile(
                                icon = Icons.Rounded.LocalShipping,
                                contentDescription = null,
                                accentColor = palette.glowSecondary,
                                size = 46.dp,
                                iconSize = 25.dp
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Supplier *",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                ExposedDropdownMenuBox(
                                    expanded = supplierMenuExpanded,
                                    onExpandedChange = { supplierMenuExpanded = it }
                                ) {
                                    NeonRecessedInputPill(
                                        value = selectedSupplierName,
                                        onValueChange = {
                                            selectedSupplierName = it
                                            selectedSupplierId = suppliers.find { s ->
                                                s.name.equals(it, ignoreCase = true)
                                            }?.id
                                        },
                                        placeholder = "Select or type supplier",
                                        showDropdownChevron = true,
                                        fontSize = 15.sp,
                                        minHeight = 42.dp,
                                        accentColor = palette.glowPrimary,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor(MenuAnchorType.PrimaryEditable)
                                            .testTag("product_supplier_input")
                                    )
                                    ExposedDropdownMenu(
                                        expanded = supplierMenuExpanded,
                                        onDismissRequest = { supplierMenuExpanded = false },
                                        containerColor = palette.glassSurface.copy(alpha = 1f),
                                        shadowElevation = 0.dp
                                    ) {
                                        if (suppliers.isEmpty()) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = "+ Add New Supplier Permanently",
                                                        color = palette.glowPrimary,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                },
                                                onClick = {
                                                    supplierMenuExpanded = false
                                                    showQuickSupplierDialog = true
                                                }
                                            )
                                        } else {
                                            suppliers.forEach { sup ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Column {
                                                            Text(
                                                                text = sup.name,
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                fontWeight = FontWeight.SemiBold
                                                            )
                                                            if (sup.phone.isNotBlank()) {
                                                                Text(
                                                                    text = sup.phone,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = palette.subtleText
                                                                )
                                                            }
                                                        }
                                                    },
                                                    onClick = {
                                                        selectedSupplierId = sup.id
                                                        selectedSupplierName = sup.name
                                                        supplierMenuExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            NeonGlossyIconTile(
                                icon = Icons.Rounded.AddCircleOutline,
                                contentDescription = "Quick Add Supplier",
                                accentColor = palette.glowMagenta,
                                size = 48.dp,
                                iconSize = 27.dp,
                                filledNeonBody = true,
                                onClick = { showQuickSupplierDialog = true },
                                modifier = Modifier.testTag("quick_add_supplier_button")
                            )
                        }

                        fun addCurrentPairToVariants(clearColourAfter: Boolean, clearSizeAfter: Boolean) {
                            productMenuExpanded = false
                            supplierMenuExpanded = false
                            unitMenuExpanded = false
                            val colTokens = StockMath.parseMultiValueTokens(colour, "").filter { it.isNotBlank() }
                            val sizeTokens = StockMath.parseMultiValueTokens(size, "").filter { it.isNotBlank() }
                            if (clearColourAfter && colTokens.isEmpty()) {
                                sizeMenuExpanded = false
                                colourMenuExpanded = true
                                return
                            }
                            if (clearSizeAfter && sizeTokens.isEmpty()) {
                                colourMenuExpanded = false
                                sizeMenuExpanded = true
                                return
                            }
                            colourMenuExpanded = false
                            sizeMenuExpanded = false
                            val resolvedCols = colTokens.ifEmpty { listOf("Standard") }
                            val resolvedSizes = sizeTokens.ifEmpty { listOf("Standard") }
                            val newPairs = StockMath.buildColourSizeCombinations(resolvedCols, resolvedSizes)
                            addedVariants = (addedVariants + newPairs).distinctBy { (c, s) ->
                                "${c.lowercase()}|${s.lowercase()}"
                            }
                            if (clearColourAfter) colour = ""
                            if (clearSizeAfter) size = ""
                        }

                        // Colour Row with dedicated circular '+' orb button beside field
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NeonGlossyIconTile(
                                icon = Icons.Rounded.Palette,
                                contentDescription = null,
                                accentColor = palette.glowBlue,
                                size = 42.dp,
                                iconSize = 23.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Colour",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                ExposedDropdownMenuBox(
                                    expanded = colourMenuExpanded,
                                    onExpandedChange = { colourMenuExpanded = it }
                                ) {
                                    NeonRecessedInputPill(
                                        value = colour,
                                        onValueChange = { colour = it },
                                        placeholder = if (addedVariants.isNotEmpty() && editingItem == null) "Pick or type next colour" else "Select or type colour",
                                        showDropdownChevron = true,
                                        horizontalPadding = 10.dp,
                                        minHeight = 42.dp,
                                        fontSize = 14.sp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor(MenuAnchorType.PrimaryEditable)
                                            .testTag("item_colour_input")
                                    )
                                    ExposedDropdownMenu(
                                        expanded = colourMenuExpanded,
                                        onDismissRequest = { colourMenuExpanded = false },
                                        containerColor = palette.glassSurface.copy(alpha = 1f),
                                        shadowElevation = 0.dp
                                    ) {
                                        colourPresets.forEach { preset ->
                                            val isCurrent = colour.equals(preset, true)
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = preset,
                                                        color = if (isCurrent) palette.glowPrimary else MaterialTheme.colorScheme.onSurface,
                                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                },
                                                onClick = {
                                                    colour = preset
                                                    colourMenuExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            if (editingItem == null) {
                                NeonGlassOrbButton(
                                    icon = Icons.Rounded.Add,
                                    contentDescription = "Add Colour",
                                    accentColor = palette.glowPrimary,
                                    orbFillColor = palette.glowBlue,
                                    orbSize = 40.dp,
                                    iconSize = 22.dp,
                                    onClick = { addCurrentPairToVariants(clearColourAfter = true, clearSizeAfter = false) },
                                    modifier = Modifier.testTag("add_colour_button")
                                )
                            }
                        }

                        // Size Row with dedicated circular '+' orb button beside field
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NeonGlossyIconTile(
                                icon = Icons.Rounded.Straighten,
                                contentDescription = null,
                                accentColor = palette.glowSecondary,
                                size = 42.dp,
                                iconSize = 23.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Size",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                ExposedDropdownMenuBox(
                                    expanded = sizeMenuExpanded,
                                    onExpandedChange = { sizeMenuExpanded = it }
                                ) {
                                    NeonRecessedInputPill(
                                        value = size,
                                        onValueChange = { size = it },
                                        placeholder = if (addedVariants.isNotEmpty() && editingItem == null) "Pick or type next size" else "Select or type size",
                                        showDropdownChevron = true,
                                        horizontalPadding = 10.dp,
                                        minHeight = 42.dp,
                                        fontSize = 14.sp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor(MenuAnchorType.PrimaryEditable)
                                            .testTag("item_size_input")
                                    )
                                    ExposedDropdownMenu(
                                        expanded = sizeMenuExpanded,
                                        onDismissRequest = { sizeMenuExpanded = false },
                                        containerColor = palette.glassSurface.copy(alpha = 1f),
                                        shadowElevation = 0.dp
                                    ) {
                                        sizePresets.forEach { preset ->
                                            val isCurrent = size.equals(preset, true)
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = preset,
                                                        color = if (isCurrent) palette.glowSecondary else MaterialTheme.colorScheme.onSurface,
                                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                },
                                                onClick = {
                                                    size = preset
                                                    sizeMenuExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            if (editingItem == null) {
                                NeonGlassOrbButton(
                                    icon = Icons.Rounded.Add,
                                    contentDescription = "Add Size",
                                    accentColor = palette.glowMagenta,
                                    orbFillColor = palette.glowSecondary,
                                    orbSize = 40.dp,
                                    iconSize = 22.dp,
                                    onClick = { addCurrentPairToVariants(clearColourAfter = false, clearSizeAfter = true) },
                                    modifier = Modifier.testTag("add_size_button")
                                )
                            }
                        }

                        // Compact Single-Row Quick Preset Strip (White | Brown | Black | Small | Medium | Large all visible!)
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(
                                items = combinedStripPresets,
                                key = { "${it.isColour}_${it.label}" }
                            ) { pill ->
                                val isSelected = if (pill.isColour) {
                                    colour.equals(pill.label, ignoreCase = true)
                                } else {
                                    size.equals(pill.label, ignoreCase = true)
                                }
                                NeonGlossyChip(
                                    label = pill.label,
                                    selected = isSelected,
                                    cornerRadius = 18.dp,
                                    horizontalPadding = 9.5.dp,
                                    verticalPadding = 5.dp,
                                    fontSize = 11.5.sp,
                                    minHeight = 32.dp,
                                    onClick = {
                                        if (pill.isColour) colour = pill.label else size = pill.label
                                    }
                                )
                            }
                        }

                        // Qty (3D Isometric Cube) & Unit (Balance Scale) Row + Fractional Sub-Unit Input
                        val subUnitSpec = remember(unit) { QuantityUnitHelper.subUnitFor(unit) }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column(modifier = Modifier.weight(if (subUnitSpec != null) 0.85f else 1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IsometricCube3dIcon(size = 20.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (subUnitSpec != null) "Qty (${subUnitSpec.parentUnit})" else "Qty",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                NeonRecessedInputPill(
                                    value = quantityText,
                                    onValueChange = { quantityText = it },
                                    placeholder = "1 or 1.5",
                                    minHeight = 40.dp,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("item_qty_input")
                                )
                            }

                            if (subUnitSpec != null) {
                                Column(modifier = Modifier.weight(0.95f)) {
                                    Text(
                                        text = "+ ${subUnitSpec.subUnitLabel}",
                                        color = palette.glowPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    NeonRecessedInputPill(
                                        value = subQuantityText,
                                        onValueChange = { subQuantityText = it },
                                        placeholder = "0 (${subUnitSpec.subUnitShort})",
                                        minHeight = 40.dp,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        accentColor = palette.glowPrimary,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("item_sub_qty_input")
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(0.95f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Balance,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Unit",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                ExposedDropdownMenuBox(
                                    expanded = unitMenuExpanded,
                                    onExpandedChange = { unitMenuExpanded = it }
                                ) {
                                    NeonRecessedInputPill(
                                        value = unit,
                                        onValueChange = {
                                            unit = it
                                            if (QuantityUnitHelper.subUnitFor(it) == null) {
                                                subQuantityText = ""
                                            }
                                        },
                                        readOnly = false,
                                        showDropdownChevron = true,
                                        minHeight = 40.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor(MenuAnchorType.PrimaryEditable)
                                            .testTag("item_unit_input")
                                    )
                                    ExposedDropdownMenu(
                                        expanded = unitMenuExpanded,
                                        onDismissRequest = { unitMenuExpanded = false },
                                        containerColor = palette.glassSurface.copy(alpha = 1f),
                                        shadowElevation = 0.dp
                                    ) {
                                        unitOptions.forEach { u ->
                                            DropdownMenuItem(
                                                text = { Text(u, color = MaterialTheme.colorScheme.onSurface) },
                                                onClick = {
                                                    unit = u
                                                    if (QuantityUnitHelper.subUnitFor(u) == null) {
                                                        subQuantityText = ""
                                                    }
                                                    unitMenuExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Quick Fractional Presets + Live Total Preview (e.g. 1 Kg 500 Gram = 1.5 Kg)
                        val liveCombinedQty = remember(quantityText, subQuantityText, unit) {
                            QuantityUnitHelper.combineMainAndSub(quantityText, subQuantityText, unit)
                        }
                        val liveUnitPrice = unitPriceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val subPresets = when {
                                subUnitSpec != null && subUnitSpec.factorPerParent == 1000.0 -> listOf(
                                    "250 ${subUnitSpec.subUnitShort}" to "250",
                                    "500 ${subUnitSpec.subUnitShort}" to "500",
                                    "750 ${subUnitSpec.subUnitShort}" to "750",
                                    "Clear" to ""
                                )
                                subUnitSpec != null && subUnitSpec.factorPerParent == 12.0 -> listOf(
                                    "3 pcs (¼)" to "3",
                                    "6 pcs (½)" to "6",
                                    "9 pcs (¾)" to "9",
                                    "Clear" to ""
                                )
                                else -> listOf(
                                    "0.25" to "0.25",
                                    "0.5" to "0.5",
                                    "1.5" to "1.5",
                                    "2.5" to "2.5"
                                )
                            }
                            items(subPresets, key = { it.first }) { (chipLabel, chipVal) ->
                                val selectedChip = if (subUnitSpec != null) {
                                    subQuantityText.trim() == chipVal && chipVal.isNotEmpty()
                                } else {
                                    quantityText.trim() == chipVal
                                }
                                NeonGlossyChip(
                                    label = chipLabel,
                                    selected = selectedChip,
                                    cornerRadius = 15.dp,
                                    horizontalPadding = 8.dp,
                                    verticalPadding = 4.dp,
                                    fontSize = 10.5.sp,
                                    minHeight = 28.dp,
                                    onClick = {
                                        if (subUnitSpec != null) {
                                            subQuantityText = chipVal
                                        } else {
                                            quantityText = chipVal
                                        }
                                    }
                                )
                            }
                        }
                        if (liveCombinedQty != null && liveCombinedQty > 0.0) {
                            val compoundText = QuantityUnitHelper.formatWithCompound(liveCombinedQty, unit)
                            val exactText = "${QuantityUnitHelper.formatExact(liveCombinedQty)} ${unit.ifBlank { "Pcs" }}"
                            val lineTotalPreview = if (liveUnitPrice > 0.0) {
                                "  •  Total: ${CalendarFormatter.formatCurrency(liveCombinedQty * liveUnitPrice)}"
                            } else ""
                            Text(
                                text = if (compoundText != exactText) {
                                    "Qty: $compoundText ($exactText)$lineTotalPreview"
                                } else {
                                    "Qty: $exactText$lineTotalPreview"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.glowPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // Rate (৳) Input Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            NeonGlossyIconTile(
                                icon = Icons.Rounded.Payments,
                                contentDescription = null,
                                accentColor = palette.accentGold,
                                size = 42.dp,
                                iconSize = 22.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Rate (৳)",
                                    color = palette.accentGold,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                NeonRecessedInputPill(
                                    value = unitPriceText,
                                    onValueChange = { unitPriceText = it },
                                    placeholder = "Enter unit price in BDT (e.g. 120)",
                                    minHeight = 40.dp,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    accentColor = palette.accentGold,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("item_price_input")
                                )
                            }
                        }

                        // Explicit Variants Preview (shows ONLY exact colour & size pairs added via + or comma entry)
                        val commaCombos = remember(colour, size, editingItem) {
                            if (editingItem != null) {
                                emptyList()
                            } else {
                                val cols = StockMath.parseMultiValueTokens(colour, "").filter { it.isNotBlank() }
                                val szs = StockMath.parseMultiValueTokens(size, "").filter { it.isNotBlank() }
                                if (cols.size > 1 || szs.size > 1) {
                                    StockMath.buildColourSizeCombinations(
                                        cols.ifEmpty { listOf("Standard") },
                                        szs.ifEmpty { listOf("Standard") }
                                    )
                                } else {
                                    emptyList()
                                }
                            }
                        }
                        val displayedVariants = remember(addedVariants, commaCombos, editingItem) {
                            if (editingItem != null) {
                                emptyList()
                            } else if (addedVariants.isNotEmpty()) {
                                addedVariants
                            } else {
                                commaCombos
                            }
                        }

                        if (editingItem == null && displayedVariants.isNotEmpty()) {
                            val activeMainUnit = unit.trim().ifBlank { "Pcs" }
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = palette.recessedWell.copy(alpha = 0.78f),
                                border = BorderStroke(0.9.dp, palette.glowSecondary.copy(alpha = 0.45f))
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
                                        Text(
                                            text = "Added Variants (${displayedVariants.size}) • Unit: $activeMainUnit",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.glowPrimary
                                        )
                                        if (addedVariants.isNotEmpty()) {
                                            Text(
                                                text = "Clear",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.accentGold,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.clickable {
                                                    addedVariants = emptyList()
                                                    customVariantQtys = emptyMap()
                                                    customVariantRates = emptyMap()
                                                    customVariantUnits = emptyMap()
                                                    activeRowUnitMenuKey = null
                                                    if (colour.isBlank()) colour = "White"
                                                    if (size.isBlank()) size = "Standard"
                                                }
                                            )
                                        }
                                    }
                                    displayedVariants.forEach { (vCol, vSize) ->
                                        val vKey = "${vCol.lowercase()}|${vSize.lowercase()}"
                                        val rowUnit = customVariantUnits[vKey]?.trim()?.ifBlank { activeMainUnit } ?: activeMainUnit
                                        val customQText = customVariantQtys[vKey].orEmpty().trim()
                                        val effectiveRowQty = if (customQText.isNotEmpty()) {
                                            QuantityUnitHelper.parseFlexibleQuantity(customQText, rowUnit)
                                        } else {
                                            liveCombinedQty
                                        }
                                        val qtyWithUnitSummary = effectiveRowQty
                                            ?.takeIf { it > 0.0 }
                                            ?.let { QuantityUnitHelper.formatWithCompound(it, rowUnit) }
                                            ?: "Unit: $rowUnit"
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1.15f)) {
                                                Text(
                                                    text = "$vCol • $vSize",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Box {
                                                    Text(
                                                        text = "$qtyWithUnitSummary ▾",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = palette.glowPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .clickable {
                                                                focusManager.clearFocus(force = true)
                                                                activeRowUnitMenuKey = vKey
                                                            }
                                                            .padding(vertical = 1.dp)
                                                    )
                                                    DropdownMenu(
                                                        expanded = activeRowUnitMenuKey == vKey,
                                                        onDismissRequest = { activeRowUnitMenuKey = null },
                                                        containerColor = palette.glassSurface.copy(alpha = 1f),
                                                        shadowElevation = 0.dp
                                                    ) {
                                                        unitOptions.forEach { unitChoice ->
                                                            DropdownMenuItem(
                                                                text = {
                                                                    Text(
                                                                        text = unitChoice,
                                                                        color = if (unitChoice.equals(rowUnit, true)) palette.glowPrimary else MaterialTheme.colorScheme.onSurface,
                                                                        fontWeight = if (unitChoice.equals(rowUnit, true)) FontWeight.Bold else FontWeight.Normal
                                                                    )
                                                                },
                                                                onClick = {
                                                                    customVariantUnits = customVariantUnits + (vKey to unitChoice)
                                                                    activeRowUnitMenuKey = null
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            NeonRecessedInputPill(
                                                value = customVariantQtys[vKey] ?: "",
                                                onValueChange = { customVariantQtys = customVariantQtys + (vKey to it) },
                                                placeholder = liveCombinedQty?.let { "${QuantityUnitHelper.formatExact(it)} $rowUnit" } ?: "Qty ($rowUnit)",
                                                minHeight = 32.dp,
                                                horizontalPadding = 6.dp,
                                                fontSize = 11.sp,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                modifier = Modifier.weight(0.68f)
                                            )
                                            NeonRecessedInputPill(
                                                value = customVariantRates[vKey] ?: "",
                                                onValueChange = { customVariantRates = customVariantRates + (vKey to it) },
                                                placeholder = if (unitPriceText.isNotBlank()) "৳$unitPriceText" else "Rate",
                                                minHeight = 32.dp,
                                                horizontalPadding = 6.dp,
                                                fontSize = 11.sp,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                accentColor = palette.accentGold,
                                                modifier = Modifier.weight(0.62f)
                                            )
                                            if (addedVariants.isNotEmpty()) {
                                                IconButton(
                                                    onClick = {
                                                        addedVariants = addedVariants.filterNot { (c, s) ->
                                                            c.equals(vCol, true) && s.equals(vSize, true)
                                                        }
                                                        customVariantQtys = customVariantQtys - vKey
                                                        customVariantRates = customVariantRates - vKey
                                                        customVariantUnits = customVariantUnits - vKey
                                                    },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Close,
                                                        contentDescription = "Remove Variant",
                                                        tint = Color(0xFFFB7185),
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        // Final variants submitted when pressing Add button
                        val totalSubmitCount = remember(addedVariants, commaCombos, colour, size, editingItem) {
                            if (editingItem != null) {
                                1
                            } else if (addedVariants.isNotEmpty()) {
                                val extra = if (colour.isNotBlank() && size.isNotBlank()) {
                                    StockMath.buildColourSizeCombinations(
                                        StockMath.parseMultiValueTokens(colour, "Standard"),
                                        StockMath.parseMultiValueTokens(size, "Standard")
                                    )
                                } else {
                                    emptyList()
                                }
                                (addedVariants + extra).distinctBy { (c, s) -> "${c.lowercase()}|${s.lowercase()}" }.size
                            } else if (commaCombos.isNotEmpty()) {
                                commaCombos.size
                            } else {
                                1
                            }
                        }

                        // Glossy Add Item Action Pill
                        NeonGlossyPillButton(
                            text = when {
                                editingItem != null -> "Update Order Item"
                                totalSubmitCount > 1 -> "Add $totalSubmitCount Variants to PO"
                                else -> "Add Item to Purchase Order"
                            },
                            icon = if (editingItem == null) Icons.Rounded.Add else Icons.Rounded.Check,
                            startColor = palette.glowPrimary,
                            endColor = palette.glowBlue,
                            onClick = {
                                val finalProduct = if (selectedProduct.equals("Others", ignoreCase = true)) {
                                    customProductName.trim()
                                } else {
                                    selectedProduct
                                }
                                if (finalProduct.isBlank()) {
                                    onShowMessage("Please enter a product name")
                                    return@NeonGlossyPillButton
                                }
                                val baseQty = QuantityUnitHelper.combineMainAndSub(quantityText, subQuantityText, unit)
                                val basePrice = unitPriceText.toDoubleOrNull() ?: 0.0
                                if (selectedSupplierName.isBlank()) {
                                    onShowMessage("Please select or enter a supplier")
                                    return@NeonGlossyPillButton
                                }

                                val finalUnit = unit.trim().ifBlank { "Pcs" }
                                val extraPairIfFilled = if (addedVariants.isNotEmpty() && colour.isNotBlank() && size.isNotBlank()) {
                                    StockMath.buildColourSizeCombinations(
                                        StockMath.parseMultiValueTokens(colour, "Standard"),
                                        StockMath.parseMultiValueTokens(size, "Standard")
                                    )
                                } else {
                                    emptyList()
                                }
                                val finalVariantsToAdd = when {
                                    editingItem != null -> emptyList()
                                    addedVariants.isNotEmpty() -> (addedVariants + extraPairIfFilled).distinctBy { (c, s) ->
                                        "${c.lowercase()}|${s.lowercase()}"
                                    }
                                    commaCombos.isNotEmpty() -> commaCombos
                                    else -> emptyList()
                                }

                                if (editingItem != null || finalVariantsToAdd.size <= 1) {
                                    if (baseQty == null || baseQty <= 0.0) {
                                        onShowMessage("Enter a valid quantity (e.g. 1.5 or 1 Kg + 500 Gram)")
                                        return@NeonGlossyPillButton
                                    }
                                    val singleCol = finalVariantsToAdd.firstOrNull()?.first ?: colour.trim().ifBlank { "Standard" }
                                    val singleSize = finalVariantsToAdd.firstOrNull()?.second ?: size.trim().ifBlank { "Standard" }
                                    val vKey = "${singleCol.lowercase()}|${singleSize.lowercase()}"
                                    val rowUnit = customVariantUnits[vKey]?.trim()?.ifBlank { finalUnit } ?: finalUnit
                                    val overrideQty = customVariantQtys[vKey]?.trim()?.takeIf { it.isNotEmpty() }
                                        ?.let { QuantityUnitHelper.parseFlexibleQuantity(it, rowUnit) } ?: baseQty
                                    val overrideRate = customVariantRates[vKey]?.trim()?.takeIf { it.isNotEmpty() }
                                        ?.toDoubleOrNull() ?: basePrice
                                    onAddOrUpdateItem(
                                        finalProduct,
                                        selectedSupplierId,
                                        selectedSupplierName,
                                        singleCol,
                                        singleSize,
                                        overrideQty,
                                        rowUnit,
                                        overrideRate
                                    )
                                } else {
                                    val builtItems = mutableListOf<DraftPoItem>()
                                    for ((vCol, vSize) in finalVariantsToAdd) {
                                        val vKey = "${vCol.lowercase()}|${vSize.lowercase()}"
                                        val rowUnit = customVariantUnits[vKey]?.trim()?.ifBlank { finalUnit } ?: finalUnit
                                        val customQText = customVariantQtys[vKey].orEmpty().trim()
                                        val vQty = if (customQText.isNotEmpty()) {
                                            QuantityUnitHelper.parseFlexibleQuantity(customQText, rowUnit)
                                        } else {
                                            baseQty
                                        }
                                        if (vQty == null || vQty <= 0.0) {
                                            onShowMessage("Enter a valid quantity for $vCol • $vSize")
                                            return@NeonGlossyPillButton
                                        }
                                        val customRText = customVariantRates[vKey].orEmpty().trim()
                                        val vPrice = if (customRText.isNotEmpty()) {
                                            customRText.toDoubleOrNull() ?: basePrice
                                        } else {
                                            basePrice
                                        }
                                        builtItems.add(
                                            DraftPoItem(
                                                productName = finalProduct,
                                                supplierId = selectedSupplierId,
                                                supplierName = selectedSupplierName,
                                                colour = vCol,
                                                size = vSize,
                                                quantity = vQty,
                                                unit = rowUnit,
                                                unitPrice = vPrice
                                            )
                                        )
                                    }
                                    onAddMultipleItems(builtItems)
                                }
                                quantityText = "1"
                                subQuantityText = ""
                                unitPriceText = ""
                                addedVariants = emptyList()
                                customVariantQtys = emptyMap()
                                customVariantRates = emptyMap()
                                customVariantUnits = emptyMap()
                                activeRowUnitMenuKey = null
                                if (colour.isBlank()) colour = "White"
                                if (size.isBlank()) size = "Standard"
                                if (selectedProduct.equals("Others", ignoreCase = true)) {
                                    customProductName = ""
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_item_button")
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // Payment Term Selector (bottom of ADD PRODUCT ITEM section, synced with Official Pad & PDF)
                        val activePaymentTerm = PaymentTermOptions.normalize(draftOrder.paymentTerm).ifBlank { "Bank" }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.recessedWell.copy(alpha = 0.65f))
                                .border(
                                    width = 1.dp,
                                    color = palette.borderStroke.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Payments,
                                        contentDescription = null,
                                        tint = palette.glowPrimary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Payment Term",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = activePaymentTerm,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accentGold
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                PaymentTermOptions.ALL.forEach { termOption ->
                                    NeonGlossyChip(
                                        label = termOption,
                                        selected = activePaymentTerm.equals(termOption, ignoreCase = true),
                                        showCheckmark = true,
                                        cornerRadius = 15.dp,
                                        horizontalPadding = 10.dp,
                                        verticalPadding = 5.dp,
                                        fontSize = 11.5.sp,
                                        minHeight = 34.dp,
                                        onClick = { onSelectPaymentTerm(termOption) },
                                        modifier = Modifier.testTag(
                                            "workspace_payment_term_${termOption.lowercase().replace(" ", "_")}"
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Order Item List Section Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ORDER ITEM LIST (${draftOrder.items.size})",
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = palette.glowPrimary
                )
                if (draftOrder.items.isNotEmpty()) {
                    Text(
                        text = CalendarFormatter.formatCurrency(draftOrder.grandTotal),
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = palette.accentGold
                    )
                }
            }
        }

        if (draftOrder.items.isEmpty()) {
            item {
                Futuristic3dCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 9.dp),
                    glowAccent = palette.glowPrimary,
                    secondaryAccent = palette.glowSecondary
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        NeonGlossyIconTile(
                            icon = Icons.Rounded.ShoppingBag,
                            contentDescription = null,
                            accentColor = palette.glowPrimary,
                            size = 48.dp,
                            iconSize = 26.dp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No items added yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Pick a product above, assign Supplier, Colour & Size, then tap Add Item.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.subtleText
                        )
                    }
                }
            }
        } else {
            itemsIndexed(draftOrder.items, key = { _, item -> item.localId }) { idx, item ->
                Futuristic3dCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 9.dp),
                    glowAccent = if (idx % 2 == 0) palette.glowPrimary else palette.glowSecondary,
                    secondaryAccent = if (idx % 2 == 0) palette.glowBlue else palette.glowMagenta
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${idx + 1}. ${item.productName}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Supplier: ${item.supplierName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.glowPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                TagBadge(label = "Colour: ${item.colour}", color = palette.glowPrimary)
                                TagBadge(label = "Size: ${item.size}", color = palette.accentGold)
                                val qtyText = QuantityUnitHelper.formatWithCompound(item.quantity, item.unit)
                                TagBadge(
                                    label = "$qtyText × ৳${QuantityUnitHelper.formatExact(item.unitPrice)}",
                                    color = palette.success
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = CalendarFormatter.formatCurrency(item.lineTotal),
                                fontFamily = OrbitronFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = palette.accentGold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row {
                                IconButton(
                                    onClick = { onEditItem(item) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit Item",
                                        tint = palette.glowPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveItem(item.localId) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remove Item",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Grand Total & Glossy Save / Export PDF / Official Pad Actions
            item {
                Futuristic3dCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 9.dp),
                    glowAccent = palette.accentGold,
                    secondaryAccent = palette.accentGoldDeep
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Grand Total",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = CalendarFormatter.formatCurrency(draftOrder.grandTotal),
                            fontFamily = OrbitronFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp,
                            color = palette.accentGold
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeonGlossyPillButton(
                            text = "Save PO",
                            icon = Icons.Rounded.Save,
                            startColor = palette.glowBlue,
                            endColor = Color(0xFF0A2463),
                            cornerRadius = 16.dp,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            onClick = { onSaveOrder(false) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_po_button")
                        )

                        NeonGlossyPillButton(
                            text = "Export PDF",
                            icon = Icons.Rounded.PictureAsPdf,
                            startColor = palette.glowSecondary,
                            endColor = palette.glowMagenta,
                            cornerRadius = 16.dp,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            onClick = onExportPdf,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("workspace_export_pdf_button")
                        )

                        NeonGlossyPillButton(
                            text = "Official Pad",
                            icon = Icons.Rounded.Description,
                            startColor = palette.accentGold,
                            endColor = palette.accentGoldDeep,
                            contentColor = Color(0xFF1A0F00),
                            cornerRadius = 16.dp,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            onClick = onOpenOfficialPad,
                            modifier = Modifier
                                .weight(1.15f)
                                .testTag("open_official_pad_button")
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    NeonGlossyPillButton(
                        text = "Euro Bangla Money Receipt (300 DPI Landscape)",
                        icon = Icons.Rounded.Payments,
                        startColor = palette.glowPrimary,
                        endColor = Color(0xFF062C7A),
                        contentColor = Color.White,
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        onClick = onOpenMoneyReceipt,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_money_receipt_button")
                    )
                }
            }
        }
    }

    if (showQuickSupplierDialog) {
        QuickAddSupplierDialog(
            onDismiss = { showQuickSupplierDialog = false },
            onSave = { sup ->
                onQuickAddSupplier(sup) { savedId, savedName ->
                    selectedSupplierId = savedId
                    selectedSupplierName = savedName
                    showQuickSupplierDialog = false
                }
            }
        )
    }
}

@Composable
private fun GoldenPoMetadataBanner(
    draftOrder: DraftPurchaseOrderState,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onStartNewOrder: () -> Unit,
    onUpdateMetadata: (
        poNumber: String?,
        deliveryDateText: String?,
        notes: String?,
        discountText: String?,
        vatPercentText: String?
    ) -> Unit
) {
    val palette = LocalFuturisticPalette.current
    val shape = RoundedCornerShape(20.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 9.dp)
            .drawBehind {
                if (palette.isDark) {
                    drawMultiPassNeonGlow(
                        primaryColor = Color(0xFFFFE066),
                        secondaryColor = palette.accentGoldDeep,
                        cornerRadiusPx = 20.dp.toPx(),
                        intensity = 1.2f
                    )
                }
            }
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    if (palette.isDark) {
                        listOf(
                            Color(0xEB7A5610),
                            Color(0xF21E1303),
                            Color(0xEB523508)
                        )
                    } else {
                        listOf(Color(0xFFFFF8E1), Color(0xFFFFECB3))
                    }
                )
            )
            .border(
                width = 1.9.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color(0xFFFFF8C4),
                        palette.accentGold,
                        palette.accentGoldDeep,
                        Color(0xFFFFE57F)
                    )
                ),
                shape = shape
            )
            .drawWithContent {
                drawContent()
                val inset = 2.dp.toPx()
                drawRoundRect(
                    color = Color(0xFFFFF59D).copy(alpha = if (palette.isDark) 0.42f else 0.7f),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(18.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = if (palette.isDark) 0.28f else 0.55f), Color.Transparent)
                    ),
                    topLeft = Offset(8.dp.toPx(), 1.5.dp.toPx()),
                    size = Size(size.width - 16.dp.toPx(), 16.dp.toPx()),
                    cornerRadius = CornerRadius(18.dp.toPx())
                )
                if (palette.isDark) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(Color.Transparent, palette.accentGold, Color.White, palette.accentGold, Color.Transparent)
                        ),
                        start = Offset(size.width * 0.18f, size.height - 1.dp.toPx()),
                        end = Offset(size.width * 0.82f, size.height - 1.dp.toPx()),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }
            .padding(horizontal = 11.dp, vertical = 9.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onToggleExpand() }
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .drawBehind {
                                if (palette.isDark) {
                                    drawGaussianNeonCircle(
                                        color = palette.accentGold,
                                        radiusPx = size.minDimension * 0.44f,
                                        blurRadiusDp = 9.dp,
                                        alpha = 0.80f
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Assignment,
                            contentDescription = null,
                            tint = if (palette.isDark) palette.accentGold else Color(0xFFB45309),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "PO #${draftOrder.poNumber}",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp,
                            color = if (palette.isDark) Color.White else Color(0xFF1F1600),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (draftOrder.editingPoId > 0L) "Editing Saved Order" else "New Purchase Order",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (palette.isDark) palette.glowPrimary else Color(0xFF0369A1)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Glowing Electric Cyan Reset PO Icon
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                            .clickable { onStartNewOrder() },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .drawBehind {
                                    if (palette.isDark) {
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                listOf(
                                                    Color.White.copy(alpha = 0.55f),
                                                    palette.glowPrimary.copy(alpha = 0.75f),
                                                    Color.Transparent
                                                )
                                            ),
                                            radius = size.maxDimension * 0.80f
                                        )
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Autorenew,
                                contentDescription = "Reset New PO",
                                tint = Color(0xFF8CF8FF),
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    // Gold-Rimmed Dark Bronze Chevron Orb
                    NeonGlassOrbButton(
                        icon = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = "Expand PO Settings",
                        accentColor = palette.accentGold,
                        iconTint = palette.accentGold,
                        orbSize = 36.dp,
                        iconSize = 23.dp,
                        onClick = onToggleExpand
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeonSettingsCapsuleField(
                            label = "PO Number",
                            value = draftOrder.poNumber,
                            onValueChange = { onUpdateMetadata(it, null, null, null, null) },
                            icon = Icons.Rounded.Tag,
                            iconTint = palette.accentGold,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                        NeonSettingsCapsuleField(
                            label = "Delivery Date",
                            value = draftOrder.deliveryDateText,
                            onValueChange = { onUpdateMetadata(null, it, null, null, null) },
                            icon = Icons.Rounded.CalendarToday,
                            iconTint = palette.glowPrimary,
                            placeholder = "20 Nov 2026",
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeonSettingsCapsuleField(
                            label = "Discount (৳)",
                            value = draftOrder.discountText,
                            onValueChange = { onUpdateMetadata(null, null, null, it, null) },
                            icon = Icons.Rounded.Payments,
                            iconTint = palette.accentGold,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                        NeonSettingsCapsuleField(
                            label = "VAT (%)",
                            value = draftOrder.vatPercentText,
                            onValueChange = { onUpdateMetadata(null, null, null, null, it) },
                            icon = Icons.Rounded.Percent,
                            iconTint = palette.glowSecondary,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    NeonSettingsCapsuleField(
                        label = "Order Notes / Terms",
                        value = draftOrder.notes,
                        onValueChange = { onUpdateMetadata(null, null, it, null, null) },
                        icon = Icons.Rounded.Notes,
                        iconTint = palette.glowPrimary,
                        placeholder = "Delivery terms or special instructions",
                        compact = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun TagBadge(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(0.9.dp, color.copy(alpha = 0.55f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun QuickAddSupplierDialog(
    onDismiss: () -> Unit,
    onSave: (SupplierEntity) -> Unit
) {
    val palette = LocalFuturisticPalette.current
    var name by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ConfigureFullBrightnessDialogWindow(isDarkMode = palette.isDark)
        Futuristic3dCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            glowAccent = palette.glowMagenta,
            secondaryAccent = palette.glowPrimary,
            cornerRadius = 24.dp,
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NeonGlossyIconTile(
                        icon = Icons.Rounded.Storefront,
                        contentDescription = null,
                        accentColor = palette.glowMagenta,
                        size = 40.dp,
                        iconSize = 22.dp,
                        filledNeonBody = true
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Quick Add Supplier",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                NeonGlassOrbButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close",
                    accentColor = palette.glowPrimary,
                    orbSize = 36.dp,
                    iconSize = 18.dp,
                    onClick = onDismiss
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NeonSettingsCapsuleField(
                    label = "Supplier Name *",
                    value = name,
                    onValueChange = { name = it },
                    icon = Icons.Rounded.Storefront,
                    iconTint = palette.glowPrimary,
                    compact = true
                )
                NeonSettingsCapsuleField(
                    label = "Contact Person",
                    value = contact,
                    onValueChange = { contact = it },
                    icon = Icons.Rounded.Person,
                    iconTint = palette.glowSecondary,
                    compact = true
                )
                NeonSettingsCapsuleField(
                    label = "Phone",
                    value = phone,
                    onValueChange = { phone = it },
                    icon = Icons.Rounded.Phone,
                    iconTint = palette.glowPrimary,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    compact = true
                )
                NeonSettingsCapsuleField(
                    label = "Address",
                    value = address,
                    onValueChange = { address = it },
                    icon = Icons.Rounded.LocationOn,
                    iconTint = palette.glowMagenta,
                    compact = true
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeonGlossyPillButton(
                    text = "Cancel",
                    startColor = Color(0xFF1E293B),
                    endColor = Color(0xFF0F172A),
                    onClick = onDismiss,
                    modifier = Modifier.weight(0.8f)
                )
                NeonGlossyPillButton(
                    text = "Save & Select",
                    icon = Icons.Rounded.Save,
                    startColor = palette.glowSecondary,
                    endColor = palette.glowMagenta,
                    enabled = name.isNotBlank(),
                    onClick = {
                        if (name.isNotBlank()) {
                            onSave(
                                SupplierEntity(
                                    name = name.trim(),
                                    contactPerson = contact.trim(),
                                    phone = phone.trim(),
                                    address = address.trim()
                                )
                            )
                        }
                    },
                    modifier = Modifier.weight(1.2f)
                )
            }
        }
    }
}
