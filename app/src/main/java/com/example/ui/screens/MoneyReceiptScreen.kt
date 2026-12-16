package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CompanyProfileEntity
import com.example.data.local.PurchaseOrderWithItems
import com.example.data.local.SupplierEntity
import com.example.ui.components.Futuristic3dCard
import com.example.ui.theme.LocalFuturisticPalette
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.ReceiptHandwritingFontFamily
import com.example.ui.viewmodel.DraftPurchaseOrderState
import com.example.util.CalendarFormatter
import com.example.util.MoneyReceiptData
import com.example.util.MoneyReceiptRenderer
import com.example.util.QuantityUnitHelper
import com.example.util.TakaWordsConverter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ReceiptGenerationMode {
    FILL_DATA,
    BLANK_PRINT
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoneyReceiptPrintView(
    companyProfile: CompanyProfileEntity,
    draftOrder: DraftPurchaseOrderState = DraftPurchaseOrderState(),
    savedOrders: List<PurchaseOrderWithItems> = emptyList(),
    suppliers: List<SupplierEntity> = emptyList(),
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalFuturisticPalette.current
    val coroutineScope = rememberCoroutineScope()

    var generationMode by remember { mutableStateOf(ReceiptGenerationMode.FILL_DATA) }
    var formExpanded by remember { mutableStateOf(true) }
    var receiptData by remember { mutableStateOf(MoneyReceiptData()) }
    var wordsManuallyEdited by remember { mutableStateOf(false) }

    var showSavedPoMenu by remember { mutableStateOf(false) }
    var showSupplierMenu by remember { mutableStateOf(false) }

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffsetX by remember { mutableFloatStateOf(0f) }
    var panOffsetY by remember { mutableFloatStateOf(0f) }
    var isExporting by remember { mutableStateOf(false) }

    val activeRenderData: MoneyReceiptData? = remember(generationMode, receiptData) {
        if (generationMode == ReceiptGenerationMode.BLANK_PRINT) null else receiptData
    }

    val previewBitmap by produceState<Bitmap?>(
        initialValue = null,
        companyProfile.logoPath,
        companyProfile.signaturePath,
        companyProfile.officeStampPath,
        activeRenderData
    ) {
        value = withContext(Dispatchers.Default) {
            MoneyReceiptRenderer.renderPreviewBitmap(
                context = context,
                customLogoPath = companyProfile.logoPath,
                data = activeRenderData,
                signaturePath = companyProfile.signaturePath,
                officeStampPath = companyProfile.officeStampPath
            )
        }
    }

    fun generateAutoReceiptNumber(): String {
        val stamp = SimpleDateFormat("yyMMdd-HHmm", Locale.ENGLISH).format(Date())
        return "EB-MR-$stamp"
    }

    fun getTodayShortDate(): String {
        return SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date())
    }

    fun applyFromDraftOrder() {
        val distinctSupplier = draftOrder.items.map { it.supplierName }.firstOrNull { it.isNotBlank() }.orEmpty()
        val firstSupplierId = draftOrder.items.firstOrNull { it.supplierId != null }?.supplierId
        val matchedSup = firstSupplierId?.let { id -> suppliers.find { it.id == id } }
            ?: distinctSupplier.takeIf { it.isNotBlank() }?.let { n ->
                suppliers.find { it.name.equals(n, ignoreCase = true) }
            }
        val grandTotal = draftOrder.grandTotal
        val amtString = if (grandTotal > 0.0) QuantityUnitHelper.formatExact(grandTotal) else ""
        val purposeSummary = if (draftOrder.items.isNotEmpty()) {
            val previewItems = draftOrder.items.take(2).joinToString(", ") { it.productName }
            val extra = if (draftOrder.items.size > 2) " +${draftOrder.items.size - 2} more" else ""
            "Payment for PO #${draftOrder.poNumber} ($previewItems$extra)"
        } else {
            "Payment against PO #${draftOrder.poNumber}"
        }
        wordsManuallyEdited = false
        receiptData = receiptData.copy(
            receiptNo = receiptData.receiptNo.ifBlank { generateAutoReceiptNumber() },
            date = getTodayShortDate(),
            receivedFrom = matchedSup?.name ?: distinctSupplier,
            address = matchedSup?.address.orEmpty(),
            amountText = amtString,
            amountInWords = TakaWordsConverter.toTakaWords(amtString),
            paymentMethod = TakaWordsConverter.mapPaymentTermToReceiptMethod(draftOrder.paymentTerm),
            purpose = purposeSummary,
            referenceNo = draftOrder.poNumber
        )
        onShowMessage("Loaded details from Current PO #${draftOrder.poNumber}")
    }

    fun applyFromSavedOrder(po: PurchaseOrderWithItems) {
        val subtotal = po.items.sumOf { it.lineTotal }
        val afterDisc = (subtotal - po.order.discountAmount).coerceAtLeast(0.0)
        val grandTotal = afterDisc + afterDisc * (po.order.vatPercent / 100.0)
        val distinctSupplier = po.items.map { it.supplierName }.firstOrNull { it.isNotBlank() }.orEmpty()
        val firstSupplierId = po.items.firstOrNull { it.supplierId != null }?.supplierId
        val matchedSup = firstSupplierId?.let { id -> suppliers.find { it.id == id } }
            ?: distinctSupplier.takeIf { it.isNotBlank() }?.let { n ->
                suppliers.find { it.name.equals(n, ignoreCase = true) }
            }
        val amtString = if (grandTotal > 0.0) QuantityUnitHelper.formatExact(grandTotal) else ""
        val previewItems = po.items.take(2).joinToString(", ") { it.productName }
        val extra = if (po.items.size > 2) " +${po.items.size - 2} more" else ""
        wordsManuallyEdited = false
        receiptData = receiptData.copy(
            receiptNo = receiptData.receiptNo.ifBlank { generateAutoReceiptNumber() },
            date = getTodayShortDate(),
            receivedFrom = matchedSup?.name ?: distinctSupplier,
            address = matchedSup?.address.orEmpty(),
            amountText = amtString,
            amountInWords = TakaWordsConverter.toTakaWords(amtString),
            paymentMethod = TakaWordsConverter.mapPaymentTermToReceiptMethod(po.order.paymentTerm),
            purpose = if (previewItems.isNotBlank()) "Payment for PO #${po.order.poNumber} ($previewItems$extra)" else "Payment for PO #${po.order.poNumber}",
            referenceNo = po.order.poNumber
        )
        onShowMessage("Loaded details from Saved PO #${po.order.poNumber}")
    }

    fun applyFromSupplier(supplier: SupplierEntity) {
        receiptData = receiptData.copy(
            receiptNo = receiptData.receiptNo.ifBlank { generateAutoReceiptNumber() },
            date = receiptData.date.ifBlank { getTodayShortDate() },
            receivedFrom = supplier.name,
            address = supplier.address,
            paymentMethod = TakaWordsConverter.mapPaymentTermToReceiptMethod(supplier.paymentTerm).ifBlank { receiptData.paymentMethod }
        )
        onShowMessage("Loaded '${supplier.name}' into Money Receipt")
    }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
        onResult = { destinationUri: Uri? ->
            if (destinationUri != null) {
                coroutineScope.launch {
                    isExporting = true
                    runCatching {
                        withContext(Dispatchers.IO) {
                            val pdfFile = MoneyReceiptRenderer.exportPdf(
                                context = context,
                                customLogoPath = companyProfile.logoPath,
                                data = activeRenderData,
                                signaturePath = companyProfile.signaturePath,
                                officeStampPath = companyProfile.officeStampPath
                            )
                            MoneyReceiptRenderer.writeFileToUri(context, pdfFile, destinationUri)
                        }
                    }.onSuccess { ok ->
                        isExporting = false
                        onShowMessage(
                            if (ok) "300 DPI Vector Money Receipt PDF exported"
                            else "Failed to export Money Receipt PDF"
                        )
                    }.onFailure {
                        isExporting = false
                        onShowMessage("PDF export failed: ${it.localizedMessage}")
                    }
                }
            }
        }
    )

    val exportPngLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png"),
        onResult = { destinationUri: Uri? ->
            if (destinationUri != null) {
                coroutineScope.launch {
                    isExporting = true
                    runCatching {
                        withContext(Dispatchers.IO) {
                            val pngFile = MoneyReceiptRenderer.exportPng300Dpi(
                                context = context,
                                customLogoPath = companyProfile.logoPath,
                                data = activeRenderData,
                                signaturePath = companyProfile.signaturePath,
                                officeStampPath = companyProfile.officeStampPath
                            )
                            MoneyReceiptRenderer.writeFileToUri(context, pngFile, destinationUri)
                        }
                    }.onSuccess { ok ->
                        isExporting = false
                        onShowMessage(
                            if (ok) "300 DPI PNG (3508×1795) exported successfully"
                            else "Failed to export 300 DPI PNG"
                        )
                    }.onFailure {
                        isExporting = false
                        onShowMessage("PNG export failed: ${it.localizedMessage}")
                    }
                }
            }
        }
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Mode Switcher (Fill & Generate vs Blank Print) + Export/Print Controls
        Futuristic3dCard(
            modifier = Modifier.fillMaxWidth(),
            glowAccent = palette.accentGold,
            secondaryAccent = palette.glowPrimary,
            cornerRadius = 18.dp,
            contentPadding = PaddingValues(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "EURO BANGLA MONEY RECEIPT",
                            fontFamily = OrbitronFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = palette.accentGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (generationMode == ReceiptGenerationMode.BLANK_PRINT) {
                                "Blank Print Mode • 100% Empty 300 DPI Template"
                            } else {
                                "Fill & Generate Mode • Live Sync to Receipt Preview"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.subtleText,
                            fontSize = 10.5.sp
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            if (zoomScale > 1.05f) {
                                zoomScale = 1f
                                panOffsetX = 0f
                                panOffsetY = 0f
                            } else {
                                zoomScale = 2.1f
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("money_receipt_zoom_button")
                    ) {
                        Icon(
                            imageVector = if (zoomScale > 1.05f) Icons.Rounded.ZoomOutMap else Icons.Rounded.ZoomIn,
                            contentDescription = "Toggle Zoom",
                            tint = palette.glowPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (zoomScale > 1.05f) "Reset" else "2x Zoom",
                            fontSize = 11.sp,
                            color = palette.glowPrimary
                        )
                    }
                }

                // Blank Print vs Fill & Generate Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val isFillMode = generationMode == ReceiptGenerationMode.FILL_DATA
                    val isBlankMode = generationMode == ReceiptGenerationMode.BLANK_PRINT

                    Surface(
                        onClick = { generationMode = ReceiptGenerationMode.FILL_DATA },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isFillMode) palette.glowPrimary.copy(alpha = 0.22f) else Color.Transparent,
                        border = BorderStroke(
                            1.2.dp,
                            if (isFillMode) palette.glowPrimary else palette.subtleText.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("receipt_mode_fill_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = null,
                                tint = if (isFillMode) palette.glowPrimary else palette.subtleText,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Fill Data",
                                fontSize = 11.5.sp,
                                fontWeight = if (isFillMode) FontWeight.Bold else FontWeight.Medium,
                                color = if (isFillMode) palette.glowPrimary else palette.subtleText
                            )
                        }
                    }

                    Surface(
                        onClick = { generationMode = ReceiptGenerationMode.BLANK_PRINT },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isBlankMode) palette.accentGold.copy(alpha = 0.22f) else Color.Transparent,
                        border = BorderStroke(
                            1.2.dp,
                            if (isBlankMode) palette.accentGold else palette.subtleText.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("receipt_mode_blank_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = if (isBlankMode) palette.accentGold else palette.subtleText,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Blank Print",
                                fontSize = 11.5.sp,
                                fontWeight = if (isBlankMode) FontWeight.Bold else FontWeight.Medium,
                                color = if (isBlankMode) palette.accentGold else palette.subtleText
                            )
                        }
                    }
                }

                // Export / Print / Share Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = {
                            val suffix = if (activeRenderData?.receiptNo?.isNotBlank() == true) {
                                "_" + activeRenderData.receiptNo.replace(Regex("[^A-Za-z0-9_-]"), "_")
                            } else ""
                            exportPdfLauncher.launch("Euro_Bangla_Money_Receipt$suffix.pdf")
                        },
                        enabled = !isExporting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.glowPrimary,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("money_receipt_export_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("300 DPI PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    Button(
                        onClick = {
                            val suffix = if (activeRenderData?.receiptNo?.isNotBlank() == true) {
                                "_" + activeRenderData.receiptNo.replace(Regex("[^A-Za-z0-9_-]"), "_")
                            } else ""
                            exportPngLauncher.launch("Euro_Bangla_Money_Receipt_300DPI$suffix.png")
                        },
                        enabled = !isExporting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.glowSecondary,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("money_receipt_export_png_button")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("300 DPI PNG", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                isExporting = true
                                runCatching {
                                    withContext(Dispatchers.IO) {
                                        MoneyReceiptRenderer.exportPdf(
                                            context = context,
                                            customLogoPath = companyProfile.logoPath,
                                            data = activeRenderData,
                                            signaturePath = companyProfile.signaturePath,
                                            officeStampPath = companyProfile.officeStampPath
                                        )
                                    }
                                }.onSuccess { pdfFile ->
                                    isExporting = false
                                    MoneyReceiptRenderer.printReceiptPdf(context, pdfFile)
                                }.onFailure {
                                    isExporting = false
                                    onShowMessage("Print failed: ${it.localizedMessage}")
                                }
                            }
                        },
                        enabled = !isExporting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentGold,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("money_receipt_print_button")
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Print Landscape", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch {
                                isExporting = true
                                runCatching {
                                    withContext(Dispatchers.IO) {
                                        MoneyReceiptRenderer.exportPdf(
                                            context = context,
                                            customLogoPath = companyProfile.logoPath,
                                            data = activeRenderData,
                                            signaturePath = companyProfile.signaturePath,
                                            officeStampPath = companyProfile.officeStampPath
                                        )
                                    }
                                }.onSuccess { pdfFile ->
                                    isExporting = false
                                    MoneyReceiptRenderer.shareReceiptFile(context, pdfFile, "application/pdf")
                                        .onFailure { onShowMessage("Share failed: ${it.localizedMessage}") }
                                }.onFailure {
                                    isExporting = false
                                    onShowMessage("Share failed: ${it.localizedMessage}")
                                }
                            }
                        },
                        enabled = !isExporting,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("money_receipt_share_pdf_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = palette.glowPrimary, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share PDF", fontSize = 11.sp, color = palette.glowPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch {
                                isExporting = true
                                runCatching {
                                    withContext(Dispatchers.IO) {
                                        MoneyReceiptRenderer.exportPng300Dpi(
                                            context = context,
                                            customLogoPath = companyProfile.logoPath,
                                            data = activeRenderData,
                                            signaturePath = companyProfile.signaturePath,
                                            officeStampPath = companyProfile.officeStampPath
                                        )
                                    }
                                }.onSuccess { pngFile ->
                                    isExporting = false
                                    MoneyReceiptRenderer.shareReceiptFile(context, pngFile, "image/png")
                                        .onFailure { onShowMessage("Share PNG failed: ${it.localizedMessage}") }
                                }.onFailure {
                                    isExporting = false
                                    onShowMessage("Share PNG failed: ${it.localizedMessage}")
                                }
                            }
                        },
                        enabled = !isExporting,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("money_receipt_share_png_button")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, tint = palette.accentGold, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share PNG", fontSize = 11.sp, color = palette.accentGold, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
        }

        // 2. Interactive Landscape Sheet Preview (Always visible near top so changes reflect live!)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(MoneyReceiptRenderer.LOGICAL_WIDTH / MoneyReceiptRenderer.LOGICAL_HEIGHT)
                .clip(RoundedCornerShape(14.dp))
                .clipToBounds()
                .testTag("money_receipt_preview_sheet"),
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            shadowElevation = 6.dp,
            border = BorderStroke(1.2.dp, palette.glowPrimary.copy(alpha = 0.6f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (zoomScale > 1.05f) {
                                    zoomScale = 1f
                                    panOffsetX = 0f
                                    panOffsetY = 0f
                                } else {
                                    zoomScale = 2.2f
                                }
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (zoomScale * zoom).coerceIn(1f, 4f)
                            zoomScale = nextScale
                            if (nextScale <= 1.01f) {
                                panOffsetX = 0f
                                panOffsetY = 0f
                            } else {
                                panOffsetX += pan.x
                                panOffsetY += pan.y
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                val bmp = previewBitmap
                if (bmp == null) {
                    CircularProgressIndicator(color = Color(0xFF0B4DB8))
                } else {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Euro Bangla Consumer and Packaging Landscape Money Receipt",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoomScale
                                scaleY = zoomScale
                                translationX = panOffsetX
                                translationY = panOffsetY
                            }
                    )
                }
            }
        }

        // 3. Interactive Receipt Data-Entry Form & PO Auto-Fill (in Fill Data mode)
        AnimatedVisibility(visible = generationMode == ReceiptGenerationMode.FILL_DATA) {
            Futuristic3dCard(
                modifier = Modifier.fillMaxWidth(),
                glowAccent = palette.glowPrimary,
                secondaryAccent = palette.glowSecondary,
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = null,
                                tint = palette.glowPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "RECEIPT DATA ENTRY",
                                fontFamily = OrbitronFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                color = palette.glowPrimary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (receiptData.hasAnyContent()) {
                                TextButton(
                                    onClick = {
                                        wordsManuallyEdited = false
                                        receiptData = MoneyReceiptData()
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                    modifier = Modifier.testTag("receipt_clear_all_button")
                                ) {
                                    Icon(Icons.Rounded.ClearAll, contentDescription = null, tint = Color(0xFFFF6B6B), modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Clear", color = Color(0xFFFF6B6B), fontSize = 11.sp)
                                }
                            }
                            TextButton(
                                onClick = { formExpanded = !formExpanded },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(if (formExpanded) "Hide Form" else "Show Form", fontSize = 11.sp, color = palette.accentGold)
                                Icon(
                                    imageVector = if (formExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = palette.accentGold,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // Quick Auto-Fill Chips (Current PO, Saved POs, Suppliers, Auto Receipt No, Today)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (draftOrder.items.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { applyFromDraftOrder() },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("receipt_load_draft_po_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.accentGold, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Load Draft PO", fontSize = 11.sp, color = palette.accentGold)
                            }
                        }

                        if (savedOrders.isNotEmpty()) {
                            Box {
                                OutlinedButton(
                                    onClick = { showSavedPoMenu = true },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("receipt_load_saved_po_button")
                                ) {
                                    Icon(Icons.Rounded.Description, contentDescription = null, tint = palette.glowPrimary, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("From Saved PO", fontSize = 11.sp, color = palette.glowPrimary)
                                }
                                DropdownMenu(
                                    expanded = showSavedPoMenu,
                                    onDismissRequest = { showSavedPoMenu = false }
                                ) {
                                    savedOrders.take(12).forEach { po ->
                                        val subtotal = po.items.sumOf { it.lineTotal }
                                        val afterDisc = (subtotal - po.order.discountAmount).coerceAtLeast(0.0)
                                        val grand = afterDisc + afterDisc * (po.order.vatPercent / 100.0)
                                        val sup = po.items.firstOrNull()?.supplierName?.takeIf { it.isNotBlank() } ?: "Order"
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "${po.order.poNumber} • $sup (${CalendarFormatter.formatCurrency(grand)})",
                                                    fontSize = 12.sp
                                                )
                                            },
                                            onClick = {
                                                showSavedPoMenu = false
                                                applyFromSavedOrder(po)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (suppliers.isNotEmpty()) {
                            Box {
                                OutlinedButton(
                                    onClick = { showSupplierMenu = true },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("receipt_load_supplier_button")
                                ) {
                                    Icon(Icons.Rounded.Person, contentDescription = null, tint = palette.glowSecondary, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Supplier", fontSize = 11.sp, color = palette.glowSecondary)
                                }
                                DropdownMenu(
                                    expanded = showSupplierMenu,
                                    onDismissRequest = { showSupplierMenu = false }
                                ) {
                                    suppliers.forEach { sup ->
                                        DropdownMenuItem(
                                            text = { Text(sup.name, fontSize = 12.sp) },
                                            onClick = {
                                                showSupplierMenu = false
                                                applyFromSupplier(sup)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                receiptData = receiptData.copy(receiptNo = generateAutoReceiptNumber())
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("receipt_auto_no_button")
                        ) {
                            Icon(Icons.Rounded.Tag, contentDescription = null, tint = palette.glowPrimary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Auto No.", fontSize = 11.sp, color = palette.glowPrimary)
                        }

                        OutlinedButton(
                            onClick = {
                                receiptData = receiptData.copy(date = getTodayShortDate())
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("receipt_today_date_button")
                        ) {
                            Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = palette.glowPrimary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Today", fontSize = 11.sp, color = palette.glowPrimary)
                        }
                    }

                    AnimatedVisibility(visible = formExpanded) {
                        val fieldColors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.glowPrimary,
                            unfocusedBorderColor = palette.subtleText.copy(alpha = 0.45f),
                            focusedLabelColor = palette.glowPrimary,
                            unfocusedLabelColor = palette.subtleText
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = receiptData.receiptNo,
                                    onValueChange = { receiptData = receiptData.copy(receiptNo = it) },
                                    label = { Text("Receipt No.", fontSize = 11.5.sp) },
                                    placeholder = { Text("e.g. EB-MR-1001", fontSize = 11.5.sp) },
                                    singleLine = true,
                                    colors = fieldColors,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("receipt_input_no")
                                )
                                OutlinedTextField(
                                    value = receiptData.date,
                                    onValueChange = { receiptData = receiptData.copy(date = it) },
                                    label = { Text("Date", fontSize = 11.5.sp) },
                                    placeholder = { Text("e.g. 15 Dec 2026", fontSize = 11.5.sp) },
                                    singleLine = true,
                                    colors = fieldColors,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("receipt_input_date")
                                )
                            }

                            OutlinedTextField(
                                value = receiptData.receivedFrom,
                                onValueChange = { receiptData = receiptData.copy(receivedFrom = it) },
                                label = { Text("Received From / Customer Name", fontSize = 11.5.sp) },
                                placeholder = { Text("Syncs to both Office Copy & Main Receipt", fontSize = 11.5.sp) },
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("receipt_input_received_from")
                            )

                            OutlinedTextField(
                                value = receiptData.address,
                                onValueChange = { receiptData = receiptData.copy(address = it) },
                                label = { Text("Address", fontSize = 11.5.sp) },
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("receipt_input_address")
                            )

                            OutlinedTextField(
                                value = receiptData.amountText,
                                onValueChange = { nextAmt ->
                                    val autoWords = if (!wordsManuallyEdited) {
                                        TakaWordsConverter.toTakaWords(nextAmt)
                                    } else {
                                        receiptData.amountInWords
                                    }
                                    receiptData = receiptData.copy(
                                        amountText = nextAmt,
                                        amountInWords = autoWords
                                    )
                                },
                                label = { Text("Amount Received (BDT ৳)", fontSize = 11.5.sp) },
                                placeholder = { Text("e.g. 25500", fontSize = 11.5.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = fieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("receipt_input_amount")
                            )

                            OutlinedTextField(
                                value = receiptData.amountInWords,
                                onValueChange = {
                                    wordsManuallyEdited = it.isNotBlank()
                                    receiptData = receiptData.copy(amountInWords = it)
                                },
                                label = { Text("The Sum of Taka (In Words)", fontSize = 11.5.sp) },
                                placeholder = { Text("Auto-filled when you enter Amount", fontSize = 11.5.sp) },
                                textStyle = LocalTextStyle.current.copy(
                                    fontFamily = ReceiptHandwritingFontFamily,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 18.sp
                                ),
                                trailingIcon = {
                                    if (wordsManuallyEdited && receiptData.amountText.isNotBlank()) {
                                        TextButton(
                                            onClick = {
                                                wordsManuallyEdited = false
                                                receiptData = receiptData.copy(
                                                    amountInWords = TakaWordsConverter.toTakaWords(receiptData.amountText)
                                                )
                                            }
                                        ) {
                                            Text("Auto", fontSize = 11.sp, color = palette.glowPrimary)
                                        }
                                    }
                                },
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("receipt_input_words")
                            )

                            // Payment Method Selector Chips (syncs directly with 2x3 checkboxes on receipt)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Payment Method",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.subtleText,
                                    fontWeight = FontWeight.SemiBold
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    TakaWordsConverter.PAYMENT_METHODS.forEach { method ->
                                        val selected = receiptData.paymentMethod.equals(method, ignoreCase = true)
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                receiptData = receiptData.copy(
                                                    paymentMethod = if (selected) "" else method
                                                )
                                            },
                                            label = { Text(method, fontSize = 11.5.sp) },
                                            leadingIcon = if (selected) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            } else null,
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = palette.glowPrimary.copy(alpha = 0.24f),
                                                selectedLabelColor = palette.glowPrimary,
                                                selectedLeadingIconColor = palette.glowPrimary
                                            ),
                                            modifier = Modifier.testTag("receipt_method_chip_${method.lowercase()}")
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = receiptData.purpose,
                                onValueChange = { receiptData = receiptData.copy(purpose = it) },
                                label = { Text("Purpose / Particulars", fontSize = 11.5.sp) },
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("receipt_input_purpose")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = receiptData.referenceNo,
                                    onValueChange = { receiptData = receiptData.copy(referenceNo = it) },
                                    label = { Text("Reference / Invoice No.", fontSize = 11.5.sp) },
                                    singleLine = true,
                                    colors = fieldColors,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1.1f)
                                        .testTag("receipt_input_reference")
                                )
                                OutlinedTextField(
                                    value = receiptData.receivedBy,
                                    onValueChange = { receiptData = receiptData.copy(receivedBy = it) },
                                    label = { Text("Received By (Optional)", fontSize = 11.5.sp) },
                                    singleLine = true,
                                    colors = fieldColors,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(0.9f)
                                        .testTag("receipt_input_received_by")
                                )
                            }

                            if (companyProfile.signaturePath.isNotBlank() || companyProfile.officeStampPath.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Include Digital Authorized Signature & Office Seal",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = receiptData.includeSignatureAndSeal,
                                        onCheckedChange = { checked ->
                                            receiptData = receiptData.copy(includeSignatureAndSeal = checked)
                                        },
                                        modifier = Modifier.testTag("receipt_toggle_signature_seal")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Text(
            text = "Tip: Pinch or double-tap the receipt above to inspect details. Use 'Fill Data' to generate a filled receipt or 'Blank Print' for a 100% empty 300 DPI print sheet.",
            style = MaterialTheme.typography.labelSmall,
            color = palette.subtleText,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}
