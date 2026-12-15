package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Approval
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.CompanyProfileEntity
import com.example.data.local.PaymentTermOptions
import com.example.data.local.PurchaseOrderWithItems
import com.example.data.local.SupplierEntity
import com.example.ui.components.Futuristic3dCard
import com.example.ui.theme.BengaliFontFamily
import com.example.ui.theme.LocalFuturisticPalette
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.viewmodel.DraftPurchaseOrderState
import com.example.ui.viewmodel.OfficialPadMode
import com.example.util.CalendarFormatter
import com.example.util.PdfGenerator
import com.example.util.QrCodeUtils
import com.example.util.QuantityUnitHelper
import java.io.File
import java.util.Locale

private val PadDeepNavy = Color(0xFF00216B)
private val PadRoyalBlue = Color(0xFF0848B5)
private val PadElectricBlue = Color(0xFF0D7BFF)
private val PadCyanRim = Color(0xFF66C8FF)
private val PadCardIceBg = Color(0xFFF3F9FF)
private val PadCardIceBorder = Color(0xFF88C8FA)
private val PadFieldBorder = Color(0xFF8DBBE8)
private val PadLabelNavy = Color(0xFF00246E)
private val PadCrimson = Color(0xFFC40018)
private val PadBrightRed = Color(0xFFFF1A2A)
private val PadGreenCheck = Color(0xFF1DB935)

private val DefaultPadInstructions = listOf(
    "Please confirm the order before dispatch.",
    "Maintain required quality and size specifications.",
    "Delivery should be made within the mentioned date.",
    "Any excess or shortage must be informed immediately.",
    "Keep the products in clean and food-safe condition.",
    "Use company branded packing as per standard."
)

@Composable
fun OfficialPadScreen(
    companyProfile: CompanyProfileEntity,
    draftOrder: DraftPurchaseOrderState,
    suppliers: List<SupplierEntity>,
    savedOrders: List<PurchaseOrderWithItems> = emptyList(),
    padMode: OfficialPadMode = OfficialPadMode.PURCHASE_ORDER,
    onSelectPadMode: (OfficialPadMode) -> Unit = {},
    onSelectPaymentTerm: (String) -> Unit,
    onBackToWorkspace: () -> Unit,
    onSaveOrder: () -> Unit,
    onOpenQrCode: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler { onBackToWorkspace() }

    val context = LocalContext.current
    val palette = LocalFuturisticPalette.current
    val coroutineScope = rememberCoroutineScope()
    val orderDateInfo = remember(draftOrder.orderDateMillis) {
        CalendarFormatter.formatStackedDates(draftOrder.orderDateMillis)
    }
    val itemsCostSum = draftOrder.items.sumOf { it.quantity * it.unitPrice }
    val afterDiscount = (itemsCostSum - draftOrder.discountAmount).coerceAtLeast(0.0)
    val vatAmount = afterDiscount * (draftOrder.vatPercent / 100.0)
    val totalOrderCost = afterDiscount + vatAmount

    val customLogoFile = remember(companyProfile.logoPath) {
        companyProfile.logoPath.takeIf { it.isNotBlank() }?.let { File(it) }
    }
    val hasCustomLogo = customLogoFile != null && customLogoFile.exists()

    val distinctSuppliers = remember(draftOrder.items) {
        draftOrder.items.map { it.supplierName }.filter { it.isNotBlank() }.distinct()
    }
    val firstSupplierId = draftOrder.items.firstOrNull { it.supplierId != null }?.supplierId
    val primarySupplier = remember(firstSupplierId, distinctSuppliers, suppliers) {
        firstSupplierId?.let { id ->
            suppliers.find { it.id == id }
        } ?: distinctSuppliers.firstOrNull()?.let { name ->
            suppliers.find { it.name.equals(name, ignoreCase = true) }
        }
    }

    val selectedPaymentTerm = PaymentTermOptions.normalize(draftOrder.paymentTerm).ifBlank { "Bank" }
    val paymentOptionsLeft = PaymentTermOptions.LEFT_COLUMN
    val paymentOptionsRight = PaymentTermOptions.RIGHT_COLUMN
    val qrPayload = remember(companyProfile.companyName, draftOrder) {
        QrCodeUtils.encodeFromDraft(companyProfile, draftOrder)
    }
    val qrBitmap by produceState<Bitmap?>(initialValue = null, qrPayload) {
        value = withContext(Dispatchers.Default) {
            QrCodeUtils.generateQrBitmap(qrPayload, sizePx = 220)
        }
    }

    // Strictly use location saved in Company Settings (no live GPS location on Official Pad)
    val configuredCompanyAddress = companyProfile.address.trim()

    suspend fun generatePdfFileAsync(): File = withContext(Dispatchers.IO) {
        PdfGenerator.exportDraftPurchaseOrderPdf(
            context = context,
            company = companyProfile,
            draftOrder = draftOrder,
            suppliers = suppliers,
            paymentTerm = selectedPaymentTerm
        )
    }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
        onResult = { destinationUri: Uri? ->
            if (destinationUri != null) {
                coroutineScope.launch {
                    runCatching {
                        withContext(Dispatchers.IO) {
                            val file = PdfGenerator.exportDraftPurchaseOrderPdf(
                                context = context,
                                company = companyProfile,
                                draftOrder = draftOrder,
                                suppliers = suppliers,
                                paymentTerm = selectedPaymentTerm
                            )
                            PdfGenerator.writePdfToUri(context, file, destinationUri)
                        }
                    }.onSuccess { ok ->
                        if (ok) {
                            onShowMessage("Official Purchase Order PDF exported successfully")
                        } else {
                            onShowMessage("Failed to write PDF file")
                        }
                    }.onFailure {
                        onShowMessage("Export PDF failed: ${it.localizedMessage}")
                    }
                }
            }
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp)
    ) {
        // Glossy Neon 3D Control Strip above the Official Pad
        Futuristic3dCard(
            modifier = Modifier.fillMaxWidth(),
            glowAccent = palette.glowPrimary,
            secondaryAccent = palette.glowSecondary,
            cornerRadius = 18.dp,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBackToWorkspace,
                            modifier = Modifier.testTag("pad_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to Workspace",
                                tint = palette.glowPrimary
                            )
                        }
                        Text(
                            text = if (padMode == OfficialPadMode.MONEY_RECEIPT) "MONEY RECEIPT" else "OFFICIAL PAD",
                            fontFamily = OrbitronFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = if (padMode == OfficialPadMode.MONEY_RECEIPT) palette.accentGold else palette.glowPrimary
                        )
                    }

                    if (padMode == OfficialPadMode.PURCHASE_ORDER) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onOpenQrScanner,
                                modifier = Modifier
                                    .size(42.dp)
                                    .testTag("pad_scan_qr_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCodeScanner,
                                    contentDescription = "Scan PO QR Code",
                                    tint = palette.glowSecondary
                                )
                            }
                            IconButton(
                                onClick = {
                                    val safePo = draftOrder.poNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
                                    exportPdfLauncher.launch("TB_PO_$safePo.pdf")
                                },
                                modifier = Modifier
                                    .size(42.dp)
                                    .testTag("pad_export_pdf_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PictureAsPdf,
                                    contentDescription = "Export Official Letterhead PDF",
                                    tint = palette.accentGold
                                )
                            }
                            OutlinedButton(
                                onClick = onSaveOrder,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("pad_save_button")
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Save", fontSize = 11.5.sp)
                            }
                            Button(
                                onClick = {
                                    coroutineScope.launch {
                                        runCatching {
                                            generatePdfFileAsync()
                                        }.onSuccess { file ->
                                            PdfGenerator.printPdf(context, file, draftOrder.poNumber)
                                        }.onFailure {
                                            onShowMessage("Print failed: ${it.localizedMessage}")
                                        }
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.glowPrimary),
                                modifier = Modifier.testTag("pad_print_button")
                            ) {
                                Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Print", fontSize = 11.5.sp)
                            }
                        }
                    }
                }

                // Document Mode Toggle: Purchase Order Pad | Euro Bangla Money Receipt
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val isPoMode = padMode == OfficialPadMode.PURCHASE_ORDER
                    val isMrMode = padMode == OfficialPadMode.MONEY_RECEIPT

                    Surface(
                        onClick = { onSelectPadMode(OfficialPadMode.PURCHASE_ORDER) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isPoMode) palette.glowPrimary.copy(alpha = 0.22f) else Color.Transparent,
                        border = BorderStroke(
                            1.2.dp,
                            if (isPoMode) palette.glowPrimary else palette.subtleText.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pad_mode_po_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 7.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = null,
                                tint = if (isPoMode) palette.glowPrimary else palette.subtleText,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Purchase Order Pad",
                                fontSize = 11.5.sp,
                                fontWeight = if (isPoMode) FontWeight.Bold else FontWeight.Medium,
                                color = if (isPoMode) palette.glowPrimary else palette.subtleText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        onClick = { onSelectPadMode(OfficialPadMode.MONEY_RECEIPT) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isMrMode) palette.accentGold.copy(alpha = 0.22f) else Color.Transparent,
                        border = BorderStroke(
                            1.2.dp,
                            if (isMrMode) palette.accentGold else palette.subtleText.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pad_mode_money_receipt_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 7.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Payments,
                                contentDescription = null,
                                tint = if (isMrMode) palette.accentGold else palette.subtleText,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Money Receipt",
                                fontSize = 11.5.sp,
                                fontWeight = if (isMrMode) FontWeight.Bold else FontWeight.Medium,
                                color = if (isMrMode) palette.accentGold else palette.subtleText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (padMode == OfficialPadMode.PURCHASE_ORDER) {
                    // Direct Email PDF, WhatsApp PDF, QR & Share PDF Actions
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    runCatching {
                                        generatePdfFileAsync()
                                    }.onSuccess { file ->
                                        PdfGenerator.sendPdfViaEmail(
                                            context = context,
                                            pdfFile = file,
                                            poNumber = draftOrder.poNumber,
                                            companyName = companyProfile.companyName,
                                            recipientEmail = primarySupplier?.email,
                                            grandTotalText = CalendarFormatter.formatCurrency(draftOrder.grandTotal),
                                            onStatusMessage = onShowMessage
                                        )
                                    }.onFailure {
                                        onShowMessage("Email failed: ${it.localizedMessage}")
                                    }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.glowSecondary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pad_email_button")
                        ) {
                            Icon(Icons.Rounded.Email, contentDescription = "Send PDF via Email", modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Email PDF", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    runCatching {
                                        generatePdfFileAsync()
                                    }.onSuccess { file ->
                                        PdfGenerator.sendPdfViaWhatsApp(
                                            context = context,
                                            pdfFile = file,
                                            poNumber = draftOrder.poNumber,
                                            companyName = companyProfile.companyName,
                                            supplierPhone = primarySupplier?.phone,
                                            grandTotalText = CalendarFormatter.formatCurrency(draftOrder.grandTotal),
                                            onStatusMessage = onShowMessage
                                        )
                                    }.onFailure {
                                        onShowMessage("WhatsApp failed: ${it.localizedMessage}")
                                    }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF16A34A),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1.1f)
                                .testTag("pad_whatsapp_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send PDF via WhatsApp", modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("WhatsApp PDF", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }

                        OutlinedButton(
                            onClick = onOpenQrCode,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("pad_qr_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = "Generate PO QR Code",
                                tint = palette.glowPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                coroutineScope.launch {
                                    runCatching {
                                        generatePdfFileAsync()
                                    }.onSuccess { file ->
                                        PdfGenerator.sharePdf(context, file, draftOrder.poNumber)
                                    }.onFailure {
                                        onShowMessage("Share failed: ${it.localizedMessage}")
                                    }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("pad_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share PDF",
                                tint = palette.accentGold,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (padMode == OfficialPadMode.MONEY_RECEIPT) {
            MoneyReceiptPrintView(
                companyProfile = companyProfile,
                draftOrder = draftOrder,
                savedOrders = savedOrders,
                suppliers = suppliers,
                onShowMessage = onShowMessage,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        } else {
            // EXACT OFFICIAL PAD DOCUMENT REPLICA
            Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            shadowElevation = 14.dp,
            border = BorderStroke(2.dp, PadRoyalBlue)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFFE7F4FF),
                                Color(0xFFFAFDFF),
                                Color(0xFFE8F4FF)
                            )
                        )
                    )
                    .verticalScroll(rememberScrollState())
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    // 1. CORPORATE SHOWCASE HERO BANNER + METALLIC BLUE PURCHASE ORDER HEADER STRIP
                    Column(modifier = Modifier.fillMaxWidth()) {
                        val displayCompanyName = companyProfile.companyName.trim()
                        val displayTagline = companyProfile.tagline.trim()

                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1024f / 370f)
                        ) {
                            val bannerW = maxWidth
                            val bannerH = maxHeight

                            Image(
                                painter = painterResource(id = R.drawable.official_pad_banner),
                                contentDescription = "Official Pad Banner",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )

                            // Top-Left Dynamic Company Brand: only shown when configured in Company Settings
                            if (hasCustomLogo || displayCompanyName.isNotBlank() || displayTagline.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = bannerW * 0.03f, y = bannerH * 0.05f)
                                        .size(width = bannerW * 0.31f, height = bannerH * 0.83f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        if (hasCustomLogo) {
                                            val logoHeight = (bannerH * 0.44f).coerceAtLeast(18.dp)
                                            AsyncImage(
                                                model = customLogoFile,
                                                contentDescription = "Company Logo",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxWidth(0.70f)
                                                    .height(logoHeight)
                                                    .testTag("pad_company_logo_image")
                                            )
                                            Spacer(modifier = Modifier.height(1.dp))
                                        }
                                        if (displayCompanyName.isNotBlank()) {
                                            val mainNameSize = when {
                                                displayCompanyName.length > 26 -> (bannerW.value * 0.025f).coerceIn(7.5f, 12.5f).sp
                                                displayCompanyName.length > 16 -> (bannerW.value * 0.029f).coerceIn(8.5f, 14f).sp
                                                else -> (bannerW.value * 0.034f).coerceIn(9.5f, 16f).sp
                                            }
                                            Text(
                                                text = displayCompanyName,
                                                style = TextStyle(
                                                    color = PadDeepNavy,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = mainNameSize,
                                                    lineHeight = mainNameSize * 1.05f,
                                                    shadow = Shadow(
                                                        color = Color.White.copy(alpha = 0.95f),
                                                        offset = Offset(0f, 0f),
                                                        blurRadius = 6f
                                                    )
                                                ),
                                                textAlign = TextAlign.Center,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.testTag("pad_header_company_name")
                                            )
                                        }
                                        if (displayTagline.isNotBlank()) {
                                            val mainTagSize = (bannerW.value * 0.0175f).coerceIn(5.2f, 9f).sp
                                            Text(
                                                text = displayTagline,
                                                style = TextStyle(
                                                    color = PadCrimson,
                                                    fontWeight = FontWeight.Bold,
                                                    fontStyle = FontStyle.Italic,
                                                    fontSize = mainTagSize,
                                                    lineHeight = mainTagSize * 1.1f,
                                                    shadow = Shadow(
                                                        color = Color.White.copy(alpha = 0.92f),
                                                        offset = Offset(0f, 0f),
                                                        blurRadius = 4f
                                                    )
                                                ),
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            // 5 Product Packaging Imprints (Logo + NORMAL-weight Company Name + Tagline)
                            // 1. White Sachet
                            BannerPackagingItemImprint(
                                bannerWidth = bannerW,
                                bannerHeight = bannerH,
                                x0 = 0.380f, y0 = 0.54f, x1 = 0.462f, y1 = 0.82f,
                                customLogoFile = if (hasCustomLogo) customLogoFile else null,
                                companyName = displayCompanyName,
                                tagline = displayTagline,
                                inkColor = PadDeepNavy
                            )
                            // 2. Brown Sachet
                            BannerPackagingItemImprint(
                                bannerWidth = bannerW,
                                bannerHeight = bannerH,
                                x0 = 0.468f, y0 = 0.54f, x1 = 0.556f, y1 = 0.82f,
                                customLogoFile = if (hasCustomLogo) customLogoFile else null,
                                companyName = displayCompanyName,
                                tagline = displayTagline,
                                inkColor = Color(0xFF1E1106)
                            )
                            // 3. White Paper Cup
                            BannerPackagingItemImprint(
                                bannerWidth = bannerW,
                                bannerHeight = bannerH,
                                x0 = 0.558f, y0 = 0.58f, x1 = 0.632f, y1 = 0.88f,
                                customLogoFile = if (hasCustomLogo) customLogoFile else null,
                                companyName = displayCompanyName,
                                tagline = displayTagline,
                                inkColor = PadDeepNavy
                            )
                            // 4. Clear Plastic Cup
                            BannerPackagingItemImprint(
                                bannerWidth = bannerW,
                                bannerHeight = bannerH,
                                x0 = 0.648f, y0 = 0.61f, x1 = 0.740f, y1 = 0.89f,
                                customLogoFile = if (hasCustomLogo) customLogoFile else null,
                                companyName = displayCompanyName,
                                tagline = displayTagline,
                                inkColor = Color(0xFF0A2458),
                                softBacking = true
                            )
                            // 5. Kraft Box
                            BannerPackagingItemImprint(
                                bannerWidth = bannerW,
                                bannerHeight = bannerH,
                                x0 = 0.866f, y0 = 0.50f, x1 = 0.966f, y1 = 0.79f,
                                customLogoFile = if (hasCustomLogo) customLogoFile else null,
                                companyName = displayCompanyName,
                                tagline = displayTagline,
                                inkColor = Color(0xFF1E1106)
                            )
                        }

                        // Sleek glowing blue metallic wave ribbon housing PURCHASE ORDER pill + PO No / Order Date / Branch card
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color(0xFF001C5E),
                                            Color(0xFF0754D4),
                                            Color(0xFF9AD9FF),
                                            Color(0xFF0B5AD9),
                                            Color(0xFF001C5E)
                                        )
                                    )
                                )
                                .padding(horizontal = 5.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Left: Glossy PURCHASE ORDER pill with glowing cart orb
                            Box(
                                modifier = Modifier
                                    .weight(0.54f)
                                    .shadow(8.dp, RoundedCornerShape(28.dp))
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(PadDeepNavy, PadRoyalBlue, PadDeepNavy)
                                        )
                                    )
                                    .border(
                                        1.6.dp,
                                        Brush.linearGradient(listOf(PadCyanRim, Color.White, PadCyanRim)),
                                        RoundedCornerShape(28.dp)
                                    )
                                    .padding(horizontal = 5.dp, vertical = 5.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.radialGradient(
                                                    listOf(PadElectricBlue, PadDeepNavy)
                                                )
                                            )
                                            .border(1.4.dp, PadCyanRim, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ShoppingCart,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(
                                            text = "PURCHASE ORDER",
                                            color = Color.White,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 12.sp,
                                            letterSpacing = 0.2.sp,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "ক্রয় আদেশ | Purchase Order",
                                            fontFamily = BengaliFontFamily,
                                            color = Color(0xFFD6EEFF),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 8.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            // Right: Glossy PO No / Order Date / Branch Box
                            Column(
                                modifier = Modifier
                                    .weight(0.42f)
                                    .shadow(8.dp, RoundedCornerShape(10.dp))
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0xFF001C5E), Color(0xFF05338F), Color(0xFF001C5E))
                                        )
                                    )
                                    .border(1.5.dp, PadCyanRim, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                HeaderMetaWhitePillRow(
                                    label = "PO No",
                                    value = draftOrder.poNumber
                                )
                                HeaderMetaWhitePillRow(
                                    label = "Order Date",
                                    value = orderDateInfo.englishDate,
                                    leadingIcon = Icons.Rounded.CalendarToday
                                )
                                HeaderMetaWhitePillRow(
                                    label = "Branch",
                                    value = configuredCompanyAddress,
                                    leadingIcon = Icons.Rounded.LocationOn
                                )
                            }
                        }
                    }

                    // Stacked Bangla & Hijri Dates compactly below header ribbon
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = "${orderDateInfo.banglaDate}  •  ${orderDateInfo.hijriDateBangla}",
                            fontFamily = BengaliFontFamily,
                            color = PadLabelNavy,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // 2. SIDE-BY-SIDE SUPPLIER INFORMATION & DELIVERY & PAYMENT DETAILS
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            // Left: SUPPLIER INFORMATION
                            PadSectionCard(
                                title = "SUPPLIER INFORMATION",
                                icon = Icons.Rounded.PersonSearch,
                                modifier = Modifier.weight(1f)
                            ) {
                                val supName = if (distinctSuppliers.size > 1) {
                                    distinctSuppliers.joinToString(", ")
                                } else {
                                    primarySupplier?.name ?: distinctSuppliers.firstOrNull().orEmpty()
                                }
                                PadKeyValuePillRow("Supplier Name", supName)
                                PadKeyValuePillRow("Contact Person", primarySupplier?.contactPerson.orEmpty())
                                PadKeyValuePillRow("Phone", primarySupplier?.phone.orEmpty(), Icons.Rounded.Phone)
                                PadKeyValuePillRow("Email", primarySupplier?.email.orEmpty(), Icons.Rounded.Email)
                                PadKeyValuePillRow("Address", primarySupplier?.address.orEmpty(), Icons.Rounded.Home)
                            }

                            // Right: DELIVERY & PAYMENT DETAILS
                            PadSectionCard(
                                title = "DELIVERY & PAYMENT DETAILS",
                                icon = Icons.Rounded.LocalShipping,
                                modifier = Modifier.weight(1f)
                            ) {
                                PadKeyValuePillRow("Delivery Location", configuredCompanyAddress, Icons.Rounded.LocationOn)
                                PadKeyValuePillRow("Expected Delivery", draftOrder.deliveryDateText, Icons.Rounded.CalendarToday)
                                PadKeyValuePillRow("Payment Terms", selectedPaymentTerm, Icons.Rounded.AccountBalanceWallet)
                                PadKeyValuePillRow("Currency", "BDT (৳)", Icons.Rounded.CurrencyExchange)
                            }
                        }

                        // 3. MAIN ITEMIZED PURCHASE ORDER TABLE (Exact 8-Column Glossy Blue Header + 8+ Grid Rows)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White)
                                .border(1.2.dp, PadRoyalBlue, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                // Royal Blue Glossy Header
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(PadRoyalBlue, PadDeepNavy)
                                            )
                                        )
                                        .padding(vertical = 5.dp, horizontal = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TableHeaderText("SL", 0.36f, TextAlign.Center)
                                    TableHeaderText("Product / Description", 1.55f)
                                    TableHeaderText("Image", 0.56f, TextAlign.Center)
                                    TableHeaderText("Size / Color", 1.05f, TextAlign.Center)
                                    TableHeaderText("Qty", 0.55f, TextAlign.Center)
                                    TableHeaderText("Unit", 0.52f, TextAlign.Center)
                                    TableHeaderText("Unit Price\n(BDT)", 0.90f, TextAlign.End)
                                    TableHeaderText("Total Price\n(BDT)", 0.95f, TextAlign.End)
                                }

                                val totalDisplayRows = maxOf(8, draftOrder.items.size)
                                for (rowIdx in 0 until totalDisplayRows) {
                                    val item = draftOrder.items.getOrNull(rowIdx)
                                    val rowBg = if (rowIdx % 2 == 1) Color(0xFFF3F9FF) else Color.White
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(21.dp)
                                            .background(rowBg)
                                            .border(0.4.dp, PadFieldBorder.copy(alpha = 0.7f)),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TableBodyCell("${rowIdx + 1}", 0.36f, TextAlign.Center, bold = true, color = PadLabelNavy)
                                        TableVerticalGridLine()
                                        val compoundHint = if (item != null) {
                                            QuantityUnitHelper.compoundHintOrNull(item.quantity, item.unit)
                                        } else null
                                        TableBodyCell(
                                            text = if (item != null) {
                                                val baseName = if (compoundHint != null) {
                                                    "${item.productName} [$compoundHint]"
                                                } else item.productName
                                                if (distinctSuppliers.size > 1 && item.supplierName.isNotBlank()) {
                                                    "$baseName (${item.supplierName})"
                                                } else {
                                                    baseName
                                                }
                                            } else "",
                                            weight = 1.55f,
                                            bold = item != null
                                        )
                                        TableVerticalGridLine()
                                        Box(
                                            modifier = Modifier
                                                .weight(0.56f)
                                                .fillMaxHeight(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (item != null) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ShoppingBag,
                                                    contentDescription = null,
                                                    tint = PadRoyalBlue,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                            }
                                        }
                                        TableVerticalGridLine()
                                        TableBodyCell(
                                            text = if (item != null) "${item.size} / ${item.colour}" else "",
                                            weight = 1.05f,
                                            align = TextAlign.Center
                                        )
                                        TableVerticalGridLine()
                                        val qtyText = if (item == null) "" else QuantityUnitHelper.formatExact(item.quantity)
                                        TableBodyCell(qtyText, 0.55f, TextAlign.Center)
                                        TableVerticalGridLine()
                                        TableBodyCell(item?.unit.orEmpty(), 0.52f, TextAlign.Center)
                                        TableVerticalGridLine()
                                        TableBodyCell(
                                            text = if (item != null) String.format(Locale.ENGLISH, "%,.2f", item.unitPrice) else "",
                                            weight = 0.90f,
                                            align = TextAlign.End
                                        )
                                        TableVerticalGridLine()
                                        TableBodyCell(
                                            text = if (item != null) String.format(Locale.ENGLISH, "%,.2f", item.lineTotal) else "",
                                            weight = 0.95f,
                                            align = TextAlign.End,
                                            bold = true
                                        )
                                    }
                                }
                            }

                            // Soft Company Table Watermark (only rendered when user sets Logo/Name/Tagline in Settings)
                            val watermarkName = companyProfile.companyName.trim()
                            val watermarkTagline = companyProfile.tagline.trim()
                            if (hasCustomLogo || watermarkName.isNotBlank() || watermarkTagline.isNotBlank()) {
                                Column(
                                    modifier = Modifier
                                        .padding(top = 18.dp)
                                        .alpha(0.20f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    if (hasCustomLogo) {
                                        AsyncImage(
                                            model = customLogoFile,
                                            contentDescription = null,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(56.dp)
                                        )
                                    }
                                    if (watermarkName.isNotBlank()) {
                                        Text(
                                            text = watermarkName,
                                            color = PadRoyalBlue,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 15.sp,
                                            maxLines = 1
                                        )
                                    }
                                    if (watermarkTagline.isNotBlank()) {
                                        Text(
                                            text = watermarkTagline,
                                            color = PadCrimson,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        // 4. PAYMENT TERMS CARD (LEFT) + GLOSSY BLUE/RED TOTALS CALCULATOR PANEL (RIGHT)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            // Left: PAYMENT TERMS Interactive Radio Card
                            PadSectionCard(
                                title = "PAYMENT TERMS",
                                icon = Icons.Rounded.AccountBalanceWallet,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        paymentOptionsLeft.forEach { term ->
                                            PaymentTermPill(
                                                label = term,
                                                selected = selectedPaymentTerm == term,
                                                onClick = { onSelectPaymentTerm(term) }
                                            )
                                        }
                                    }
                                    // Vertical Dotted Divider matching picture
                                    Canvas(
                                        modifier = Modifier
                                            .width(10.dp)
                                            .height(66.dp)
                                    ) {
                                        drawLine(
                                            color = PadElectricBlue.copy(alpha = 0.5f),
                                            start = Offset(size.width / 2f, 2f),
                                            end = Offset(size.width / 2f, size.height - 2f),
                                            strokeWidth = 2f,
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        paymentOptionsRight.forEach { term ->
                                            PaymentTermPill(
                                                label = term,
                                                selected = selectedPaymentTerm == term,
                                                onClick = { onSelectPaymentTerm(term) }
                                            )
                                        }
                                    }
                                }
                            }

                            // Right: Glossy Blue & Red Calculator + Subtotal / Discount / VAT / Grand Total Panel
                            Column(
                                modifier = Modifier
                                    .weight(1.06f)
                                    .shadow(6.dp, RoundedCornerShape(10.dp))
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(PadRoyalBlue, PadDeepNavy)
                                        )
                                    )
                                    .border(1.4.dp, PadCyanRim, RoundedCornerShape(10.dp))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 4.dp, end = 6.dp, top = 5.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.official_pad_calc),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .width(46.dp)
                                            .height(58.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        TotalAmountPillRow(
                                            label = "Subtotal",
                                            value = String.format(Locale.ENGLISH, "৳ %,.2f", itemsCostSum)
                                        )
                                        TotalAmountPillRow(
                                            label = "Discount",
                                            value = if (draftOrder.discountAmount > 0.0) {
                                                String.format(Locale.ENGLISH, "-৳ %,.2f", draftOrder.discountAmount)
                                            } else "৳ 0.00"
                                        )
                                        val vatLabel = if (draftOrder.vatPercent > 0.0) {
                                            val v = if (draftOrder.vatPercent % 1.0 == 0.0) "${draftOrder.vatPercent.toInt()}" else "${draftOrder.vatPercent}"
                                            "VAT / Tax ($v%)"
                                        } else "VAT / Tax (0%)"
                                        TotalAmountPillRow(
                                            label = vatLabel,
                                            value = String.format(Locale.ENGLISH, "৳ %,.2f", vatAmount)
                                        )
                                    }
                                }

                                // Crimson Red Glossy Grand Total Ribbon
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(PadCrimson, PadBrightRed, PadCrimson)
                                            )
                                        )
                                        .border(1.dp, Color(0xFFFF99A8), RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp))
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Grand Total",
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.5.sp
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(86.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.White)
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Text(
                                            text = String.format(Locale.ENGLISH, "৳ %,.2f", totalOrderCost),
                                            color = PadCrimson,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 9.5.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        // 5. SPECIAL INSTRUCTIONS / NOTES (6 Lines) + 100% SECURE PURCHASE ORDER BADGE
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PadSectionCard(
                                title = "SPECIAL INSTRUCTIONS / NOTES",
                                icon = Icons.Rounded.EditNote,
                                modifier = Modifier.weight(1.58f)
                            ) {
                                val noteLines = remember(draftOrder.notes) {
                                    val custom = draftOrder.notes
                                        .split(Regex("[\n;]+"))
                                        .map { it.trim() }
                                        .filter { it.isNotBlank() }
                                    (custom + DefaultPadInstructions).distinct().take(6)
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                                    noteLines.forEach { line ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(PadGreenCheck),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(7.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = line,
                                                    color = PadLabelNavy,
                                                    fontSize = 7.2.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(0.5.dp)
                                                        .background(PadFieldBorder.copy(alpha = 0.55f))
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 100% SECURE PURCHASE ORDER Blue Shield Badge matching height
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .padding(top = 8.dp)
                                    .shadow(6.dp, RoundedCornerShape(12.dp))
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(PadRoyalBlue, PadDeepNavy)
                                        )
                                    )
                                    .border(1.4.dp, PadCyanRim, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 7.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shield,
                                        contentDescription = null,
                                        tint = PadGreenCheck,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 3.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "100% SECURE",
                                        color = Color.White,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.5.sp,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "PURCHASE ORDER",
                                        color = Color(0xFFD6EEFF),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 7.sp,
                                        maxLines = 1
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // 6. PREPARED BY (LEFT) + TOGETHER WE GROW (CENTER) + AUTHORIZED SIGNATURE (RIGHT)
                        val signatureFile = companyProfile.signaturePath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                        val personStampFile = companyProfile.personStampPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                        val officeStampFile = companyProfile.officeStampPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            PadSectionCard(
                                title = "Prepared By",
                                icon = Icons.Rounded.Edit,
                                modifier = Modifier.weight(1.1f)
                            ) {
                                PadKeyValuePillRow("Name", "")
                                PadKeyValuePillRow("Designation", "")
                                PadKeyValuePillRow("Date", orderDateInfo.englishDate)
                            }

                            Column(
                                modifier = Modifier
                                    .weight(0.75f)
                                    .padding(bottom = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (officeStampFile != null) {
                                    AsyncImage(
                                        model = officeStampFile,
                                        contentDescription = "Official Office Stamp",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("pad_office_stamp_image")
                                    )
                                }
                                Image(
                                    painter = painterResource(id = R.drawable.official_pad_together),
                                    contentDescription = "Together We Grow",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                )
                            }

                            PadSectionCard(
                                title = "Authorized Signature",
                                icon = Icons.Rounded.Approval,
                                modifier = Modifier.weight(1.1f)
                            ) {
                                if (signatureFile != null || personStampFile != null) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 30.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (signatureFile != null) {
                                            AsyncImage(
                                                model = signatureFile,
                                                contentDescription = "Authorized Signature",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .height(26.dp)
                                                    .weight(1f)
                                                    .testTag("pad_signature_image")
                                            )
                                        }
                                        if (personStampFile != null) {
                                            AsyncImage(
                                                model = personStampFile,
                                                contentDescription = "Authorized Person Stamp",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .testTag("pad_person_stamp_image")
                                            )
                                        }
                                    }
                                }
                                PadKeyValuePillRow("Name", companyProfile.signatoryName)
                                PadKeyValuePillRow("Designation", companyProfile.signatoryTitle)
                                PadKeyValuePillRow("Date", orderDateInfo.englishDate)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // 7. DEEP ROYAL-BLUE CORPORATE TRUST FOOTER BAR + SCANNABLE QR CODE
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(PadDeepNavy, PadRoyalBlue, PadDeepNavy)
                                )
                            )
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TrustBadgeItem(Icons.Rounded.Checkroom, "Premium\nProducts", Color(0xFF80D8FF))
                        FooterVerticalDivider()
                        TrustBadgeItem(Icons.Rounded.Verified, "Best\nQuality", Color(0xFFFF4D6D))
                        FooterVerticalDivider()
                        TrustBadgeItem(Icons.Rounded.Handshake, "Trusted\nPartner", Color.White)
                        FooterVerticalDivider()
                        TrustBadgeItem(Icons.Rounded.LocalShipping, "On-Time\nDelivery", Color(0xFFFFC837))
                        FooterVerticalDivider()

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1.45f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 4.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                val footerCompany = companyProfile.companyName.trim()
                                val footerWebsite = companyProfile.website.trim()
                                if (footerCompany.isNotBlank()) {
                                    Text(
                                        text = footerCompany,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 6.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (footerWebsite.isNotBlank()) {
                                    Text(
                                        text = footerWebsite,
                                        color = Color(0xFFD6EEFF),
                                        fontSize = 6.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            val currentQrBitmap = qrBitmap
                            if (currentQrBitmap != null) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.White)
                                        .clickable { onOpenQrCode() }
                                        .padding(2.dp)
                                        .testTag("pad_qr_code")
                                ) {
                                    Image(
                                        bitmap = currentQrBitmap.asImageBitmap(),
                                        contentDescription = "Purchase Order QR Code",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(5.dp))

                    // 8. GLOSSY CYAN/BLUE FOOTER WAVE WITH FRESH LEAVES
                    Image(
                        painter = painterResource(id = R.drawable.official_pad_footer_wave),
                        contentDescription = "Official Pad Bottom Decorative Wave",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1024f / 180f)
                            .clip(RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp))
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Pinned Glossy Gold-Rimmed Total Order Cost Output Summary Bar
        Futuristic3dCard(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 8.dp)
                .testTag("pad_total_order_cost_bar"),
            glowAccent = palette.accentGold,
            secondaryAccent = palette.accentGoldDeep,
            cornerRadius = 18.dp,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "TOTAL ORDER COST",
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        color = palette.glowPrimary
                    )
                    Text(
                        text = "${draftOrder.items.size} items summed • Subtotal: ${CalendarFormatter.formatCurrency(itemsCostSum)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.subtleText
                    )
                }
                Text(
                    text = CalendarFormatter.formatCurrency(totalOrderCost),
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                    color = palette.accentGold,
                    modifier = Modifier.testTag("pad_total_order_cost_value")
                )
            }
        }
        }
    }
}

@Composable
private fun HeaderMetaWhitePillRow(
    label: String,
    value: String,
    leadingIcon: ImageVector? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 7.5.sp,
            modifier = Modifier.width(42.dp),
            maxLines = 1
        )
        Text(
            text = ":",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 7.5.sp,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(5.dp))
                .background(Color.White)
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = PadRoyalBlue,
                    modifier = Modifier.size(9.dp)
                )
                Spacer(modifier = Modifier.width(2.dp))
            }
            Text(
                text = value,
                color = PadLabelNavy,
                fontWeight = FontWeight.Bold,
                fontSize = 6.8.sp,
                lineHeight = 8.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PadSectionCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(PadCardIceBg)
                .border(1.2.dp, PadCardIceBorder, RoundedCornerShape(10.dp))
                .padding(start = 6.dp, end = 6.dp, top = 16.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            content()
        }

        // Overlapping Royal-Blue Glossy Header Pill
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomEnd = 14.dp, bottomStart = 4.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(PadDeepNavy, PadRoyalBlue)
                    )
                )
                .border(1.dp, PadCyanRim, RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomEnd = 14.dp, bottomStart = 4.dp))
                .padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(11.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 7.8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PadKeyValuePillRow(
    label: String,
    value: String,
    icon: ImageVector? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = PadLabelNavy,
            fontWeight = FontWeight.Bold,
            fontSize = 7.sp,
            modifier = Modifier.width(56.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = ":",
            color = PadLabelNavy,
            fontWeight = FontWeight.Bold,
            fontSize = 7.sp,
            modifier = Modifier.padding(horizontal = 1.5.dp)
        )
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PadLabelNavy,
                modifier = Modifier.size(9.dp)
            )
            Spacer(modifier = Modifier.width(2.dp))
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 14.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White)
                .border(0.6.dp, PadFieldBorder, RoundedCornerShape(4.dp))
                .padding(horizontal = 4.dp, vertical = 1.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = value,
                color = PadLabelNavy,
                fontWeight = FontWeight.SemiBold,
                fontSize = 6.6.sp,
                lineHeight = 8.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RowScope.TableHeaderText(
    text: String,
    weight: Float,
    align: TextAlign = TextAlign.Start
) {
    Text(
        text = text,
        color = Color.White,
        fontWeight = FontWeight.Bold,
        fontSize = 7.sp,
        lineHeight = 8.5.sp,
        textAlign = align,
        modifier = Modifier
            .weight(weight)
            .padding(horizontal = 2.dp)
    )
}

@Composable
private fun RowScope.TableBodyCell(
    text: String,
    weight: Float,
    align: TextAlign = TextAlign.Start,
    bold: Boolean = false,
    color: Color = Color(0xFF0F172A)
) {
    Text(
        text = text,
        color = color,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
        fontSize = 7.sp,
        textAlign = align,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .weight(weight)
            .padding(horizontal = 2.dp)
    )
}

@Composable
private fun TableVerticalGridLine() {
    Box(
        modifier = Modifier
            .width(0.5.dp)
            .fillMaxHeight()
            .background(PadFieldBorder.copy(alpha = 0.7f))
    )
}

@Composable
private fun PaymentTermPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) {
                    Brush.horizontalGradient(listOf(PadRoyalBlue, PadElectricBlue))
                } else {
                    Brush.horizontalGradient(listOf(Color.White, Color(0xFFF0F7FF)))
                }
            )
            .border(
                width = 0.8.dp,
                color = if (selected) PadCyanRim else PadFieldBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 5.dp, vertical = 3.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(CircleShape)
                .background(if (selected) Color.White else Color(0xFFE2E8F0))
                .border(0.7.dp, if (selected) PadElectricBlue else PadFieldBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = PadRoyalBlue,
                    modifier = Modifier.size(8.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = if (selected) Color.White else PadLabelNavy,
            fontWeight = FontWeight.Bold,
            fontSize = 6.8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TotalAmountPillRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = 7.2.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .width(66.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White)
                .padding(horizontal = 4.dp, vertical = 1.5.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = value,
                color = PadLabelNavy,
                fontWeight = FontWeight.Bold,
                fontSize = 7.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RowScope.TrustBadgeItem(
    icon: ImageVector,
    label: String,
    tint: Color
) {
    Row(
        modifier = Modifier
            .weight(0.72f)
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(2.dp))
        Text(
            text = label,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = 6.sp,
            lineHeight = 7.sp
        )
    }
}

@Composable
private fun FooterVerticalDivider() {
    Box(
        modifier = Modifier
            .width(0.6.dp)
            .height(20.dp)
            .background(Color.White.copy(alpha = 0.35f))
    )
}

@Composable
private fun BannerPackagingItemImprint(
    bannerWidth: androidx.compose.ui.unit.Dp,
    bannerHeight: androidx.compose.ui.unit.Dp,
    x0: Float,
    y0: Float,
    x1: Float,
    y1: Float,
    customLogoFile: File?,
    companyName: String,
    tagline: String,
    inkColor: Color,
    softBacking: Boolean = false
) {
    if (customLogoFile == null && companyName.isBlank() && tagline.isBlank()) return

    val slotW = bannerWidth * (x1 - x0)
    val slotH = bannerHeight * (y1 - y0)
    val boxModifier = Modifier
        .offset(x = bannerWidth * x0, y = bannerHeight * y0)
        .size(width = slotW, height = slotH)
        .let { base ->
            if (softBacking) {
                base
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.White.copy(alpha = 0.28f))
            } else {
                base
            }
        }
        .padding(horizontal = 1.dp, vertical = 1.dp)

    Column(
        modifier = boxModifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (customLogoFile != null) {
            val logoH = (slotH * 0.34f).coerceAtLeast(6.dp)
            AsyncImage(
                model = customLogoFile,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(logoH)
            )
        }
        if (companyName.isNotBlank()) {
            val nameFontSize = (slotW.value * 0.145f).coerceIn(3.5f, 6.2f).sp
            Text(
                text = companyName,
                color = inkColor,
                fontWeight = FontWeight.Normal,
                fontSize = nameFontSize,
                lineHeight = nameFontSize * 1.08f,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (tagline.isNotBlank()) {
            val tagFontSize = (slotW.value * 0.115f).coerceIn(3.0f, 5.0f).sp
            Text(
                text = tagline,
                color = inkColor.copy(alpha = 0.85f),
                fontWeight = FontWeight.Normal,
                fontSize = tagFontSize,
                lineHeight = tagFontSize * 1.08f,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

