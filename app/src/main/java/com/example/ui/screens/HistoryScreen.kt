package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.local.CompanyProfileEntity
import com.example.data.local.OrderStockStatus
import com.example.data.local.PurchaseOrderWithItems
import com.example.data.local.SupplierEntity
import com.example.ui.components.Futuristic3dCard
import com.example.ui.components.NeonGlossyPillButton
import com.example.ui.components.NeonSettingsCapsuleField
import com.example.ui.theme.BengaliFontFamily
import com.example.ui.theme.LocalFuturisticPalette
import com.example.ui.theme.OrbitronFontFamily
import com.example.util.CalendarFormatter
import com.example.util.PdfGenerator
import com.example.util.VoiceCommandResult
import com.example.util.VoiceSearchCommandParser

private enum class HistoryStatusFilter {
    ALL,
    PENDING,
    RECEIVED
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    companyProfile: CompanyProfileEntity,
    suppliers: List<SupplierEntity>,
    savedOrders: List<PurchaseOrderWithItems>,
    onBackToWorkspace: () -> Unit,
    onEditOrder: (PurchaseOrderWithItems) -> Unit,
    onOpenPad: (PurchaseOrderWithItems) -> Unit,
    onOpenQrCode: (PurchaseOrderWithItems) -> Unit,
    onOpenQrScanner: () -> Unit,
    onMarkOrderReceived: (Long) -> Unit,
    onDeleteOrder: (Long) -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler { onBackToWorkspace() }

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val palette = LocalFuturisticPalette.current
    val coroutineScope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf(HistoryStatusFilter.ALL) }
    var isListeningVoice by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<PurchaseOrderWithItems?>(null) }

    fun applySpokenText(spoken: String) {
        when (val cmd = VoiceSearchCommandParser.parse(spoken)) {
            VoiceCommandResult.ClearSearch -> searchQuery = ""
            is VoiceCommandResult.ApplyQuery -> searchQuery = cmd.query
        }
    }

    val systemVoiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val top = matches?.firstOrNull().orEmpty()
            if (top.isNotBlank()) {
                applySpokenText(top)
            }
        }
    }

    val speechRecognizer = remember(context) {
        runCatching {
            if (SpeechRecognizer.isRecognitionAvailable(context)) {
                SpeechRecognizer.createSpeechRecognizer(context)
            } else null
        }.getOrNull()
    }

    fun launchSystemVoicePrompt() {
        runCatching {
            systemVoiceLauncher.launch(VoiceSearchCommandParser.createRecognizerIntent())
        }.onFailure {
            onShowMessage("Voice search is unavailable on this device")
        }
    }

    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isListeningVoice = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListeningVoice = false }
            override fun onError(error: Int) {
                isListeningVoice = false
                if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                    onShowMessage("No speech detected — tap mic and speak again")
                } else {
                    launchSystemVoicePrompt()
                }
            }
            override fun onResults(results: Bundle?) {
                isListeningVoice = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull().orEmpty()
                if (spoken.isNotBlank()) applySpokenText(spoken)
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val spoken = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull().orEmpty()
                if (spoken.isNotBlank()) applySpokenText(spoken)
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose {
            runCatching { speechRecognizer?.destroy() }
        }
    }

    fun startVoiceRecognition() {
        if (isListeningVoice) {
            runCatching { speechRecognizer?.stopListening() }
            isListeningVoice = false
            return
        }
        if (speechRecognizer != null) {
            runCatching {
                isListeningVoice = true
                speechRecognizer.startListening(VoiceSearchCommandParser.createRecognizerIntent())
            }.onFailure {
                isListeningVoice = false
                launchSystemVoicePrompt()
            }
        } else {
            launchSystemVoicePrompt()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceRecognition()
        } else {
            launchSystemVoicePrompt()
        }
    }

    fun onMicClicked() {
        val hasAudio = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasAudio) {
            startVoiceRecognition()
        } else if (speechRecognizer != null) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            launchSystemVoicePrompt()
        }
    }

    val pendingCount = remember(savedOrders) {
        savedOrders.count { OrderStockStatus.normalize(it.order.stockStatus) == OrderStockStatus.PENDING }
    }
    val receivedCount = remember(savedOrders) {
        savedOrders.count { OrderStockStatus.normalize(it.order.stockStatus) == OrderStockStatus.RECEIVED }
    }

    val filteredOrders = remember(savedOrders, suppliers, searchQuery, statusFilter) {
        val statusFiltered = when (statusFilter) {
            HistoryStatusFilter.ALL -> savedOrders
            HistoryStatusFilter.PENDING -> savedOrders.filter {
                OrderStockStatus.normalize(it.order.stockStatus) == OrderStockStatus.PENDING
            }
            HistoryStatusFilter.RECEIVED -> savedOrders.filter {
                OrderStockStatus.normalize(it.order.stockStatus) == OrderStockStatus.RECEIVED
            }
        }
        val q = searchQuery.trim()
        if (q.isBlank()) {
            statusFiltered
        } else {
            statusFiltered.filter { po ->
                val statusLabel = OrderStockStatus.normalize(po.order.stockStatus)
                if (po.order.poNumber.contains(q, ignoreCase = true) ||
                    po.order.paymentTerm.contains(q, ignoreCase = true) ||
                    po.order.deliveryDateText.contains(q, ignoreCase = true) ||
                    po.order.notes.contains(q, ignoreCase = true) ||
                    statusLabel.contains(q, ignoreCase = true) ||
                    po.items.any {
                        it.productName.contains(q, ignoreCase = true) ||
                            it.supplierName.contains(q, ignoreCase = true) ||
                            it.colour.contains(q, ignoreCase = true) ||
                            it.size.contains(q, ignoreCase = true) ||
                            it.unit.contains(q, ignoreCase = true)
                    }
                ) {
                    return@filter true
                }

                val itemSuppliers = po.items.mapNotNull { item ->
                    item.supplierId?.let { id -> suppliers.find { it.id == id } }
                        ?: suppliers.find { it.name.equals(item.supplierName, ignoreCase = true) }
                }
                if (itemSuppliers.any { sup ->
                        sup.name.contains(q, ignoreCase = true) ||
                            sup.contactPerson.contains(q, ignoreCase = true) ||
                            sup.phone.contains(q, ignoreCase = true) ||
                            sup.address.contains(q, ignoreCase = true)
                    }
                ) {
                    return@filter true
                }

                val dates = CalendarFormatter.formatStackedDates(po.order.orderDateMillis)
                val shortDate = CalendarFormatter.formatShortDate(po.order.orderDateMillis)
                val subtotal = po.items.sumOf { it.lineTotal }
                val afterDisc = (subtotal - po.order.discountAmount).coerceAtLeast(0.0)
                val total = afterDisc + afterDisc * (po.order.vatPercent / 100.0)
                val totalFormatted = CalendarFormatter.formatCurrency(total)

                dates.englishDate.contains(q, ignoreCase = true) ||
                    dates.banglaDate.contains(q, ignoreCase = true) ||
                    dates.hijriDateBangla.contains(q, ignoreCase = true) ||
                    shortDate.contains(q, ignoreCase = true) ||
                    totalFormatted.contains(q, ignoreCase = true)
            }
        }
    }

    fun generatePdfForOrder(po: PurchaseOrderWithItems) = PdfGenerator.createOfficialPadPdf(
        context = context,
        company = companyProfile,
        order = po.order,
        items = po.items,
        suppliers = suppliers,
        stackedDates = CalendarFormatter.formatStackedDates(po.order.orderDateMillis)
    )

    fun resendOrderViaEmail(po: PurchaseOrderWithItems) {
        val subtotal = po.items.sumOf { it.lineTotal }
        val afterDisc = (subtotal - po.order.discountAmount).coerceAtLeast(0.0)
        val total = afterDisc + afterDisc * (po.order.vatPercent / 100.0)
        val totalFormatted = CalendarFormatter.formatCurrency(total)
        val distinctSuppliers = po.items.map { it.supplierName }.filter { it.isNotBlank() }.distinct()
        val primarySupplier = distinctSuppliers.firstOrNull()?.let { name ->
            suppliers.find { it.name.equals(name, ignoreCase = true) }
        }
        coroutineScope.launch {
            runCatching {
                withContext(Dispatchers.IO) { generatePdfForOrder(po) }
            }.onSuccess { file ->
                PdfGenerator.sendPdfViaEmail(
                    context = context,
                    pdfFile = file,
                    poNumber = po.order.poNumber,
                    companyName = companyProfile.companyName,
                    recipientEmail = primarySupplier?.email,
                    grandTotalText = totalFormatted,
                    onStatusMessage = onShowMessage
                )
            }.onFailure {
                onShowMessage("Email failed: ${it.localizedMessage}")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "PO HISTORY (${savedOrders.size})",
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = palette.glowPrimary
                )
                Text(
                    text = "Local Permanent Archive",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.success,
                    fontWeight = FontWeight.SemiBold
                )
            }
            NeonGlossyPillButton(
                text = "Scan QR",
                icon = Icons.Rounded.QrCodeScanner,
                startColor = palette.glowPrimary,
                endColor = palette.glowBlue,
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                onClick = onOpenQrScanner,
                modifier = Modifier
                    .width(128.dp)
                    .testTag("history_scan_qr_button")
            )
        }

        // Always-visible Document Search Bar for searching saved Purchase Orders
        NeonSettingsCapsuleField(
            label = if (searchQuery.isBlank()) {
                "Search Documents"
            } else {
                "Search Documents (${filteredOrders.size} of ${savedOrders.size} found)"
            },
            value = searchQuery,
            onValueChange = { searchQuery = it },
            icon = Icons.Rounded.Search,
            iconTint = palette.glowPrimary,
            placeholder = "Search PO #, date, supplier, product, notes...",
            compact = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.testTag("history_search_clear")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear Search",
                                tint = palette.glowPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = { onMicClicked() },
                        modifier = Modifier.testTag("history_voice_search_button")
                    ) {
                        Icon(
                            imageVector = if (isListeningVoice) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                            contentDescription = if (isListeningVoice) "Stop Voice Search" else "Voice Command Search",
                            tint = if (isListeningVoice) Color(0xFFFF3B5C) else palette.glowPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            },
            inputModifier = Modifier.testTag("history_search_input"),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp)
        )

        AnimatedVisibility(visible = isListeningVoice) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                shape = RoundedCornerShape(12.dp),
                color = palette.glassSurface,
                border = BorderStroke(1.dp, Color(0xFFFF3B5C))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = Color(0xFFFF3B5C),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Listening... Say PO #, supplier, product, or \"Clear\"",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    TextButton(onClick = { startVoiceRecognition() }) {
                        Text("Stop", color = Color(0xFFFF3B5C), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (savedOrders.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = statusFilter == HistoryStatusFilter.ALL,
                    onClick = { statusFilter = HistoryStatusFilter.ALL },
                    label = { Text("All (${savedOrders.size})", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = statusFilter == HistoryStatusFilter.PENDING,
                    onClick = { statusFilter = HistoryStatusFilter.PENDING },
                    label = { Text("Pending ($pendingCount)", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = statusFilter == HistoryStatusFilter.RECEIVED,
                    onClick = { statusFilter = HistoryStatusFilter.RECEIVED },
                    label = { Text("Received ($receivedCount)", fontSize = 11.sp) }
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Swipe,
                    contentDescription = null,
                    tint = palette.subtleText,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Swipe right: Resend via Email  •  Swipe left: Delete",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.subtleText
                )
            }
        }

        if (filteredOrders.isEmpty()) {
            Futuristic3dCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = palette.subtleText,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (savedOrders.isEmpty()) "No Purchase Orders Yet" else "No Matching Documents Found",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (savedOrders.isEmpty()) {
                            "Generated or saved Purchase Orders appear here so you can search, re-view, or re-share them anytime."
                        } else {
                            "Try another PO number, date, supplier, product, or clear your search."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.subtleText
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredOrders, key = { it.order.id }) { po ->
                    val dates = remember(po.order.id, po.order.orderDateMillis) {
                        CalendarFormatter.formatStackedDates(po.order.orderDateMillis)
                    }
                    val totalFormatted = remember(po.order.id, po.order.discountAmount, po.order.vatPercent, po.items) {
                        val subtotal = po.items.sumOf { it.lineTotal }
                        val afterDisc = (subtotal - po.order.discountAmount).coerceAtLeast(0.0)
                        val total = afterDisc + afterDisc * (po.order.vatPercent / 100.0)
                        CalendarFormatter.formatCurrency(total)
                    }
                    val (suppliersText, primarySupplier, itemsPreview) = remember(po.order.id, po.items, suppliers) {
                        val distinctSuppliers = po.items.map { it.supplierName }.filter { it.isNotBlank() }.distinct()
                        val supText = distinctSuppliers.joinToString(", ")
                        val primSup = distinctSuppliers.firstOrNull()?.let { name ->
                            suppliers.find { it.name.equals(name, ignoreCase = true) }
                        }
                        val preview = po.items.joinToString(" • ") {
                            "${it.productName} (${it.colour}, ${it.size})"
                        }
                        Triple(supText, primSup, preview)
                    }

                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { targetValue ->
                            when (targetValue) {
                                SwipeToDismissBoxValue.StartToEnd -> {
                                    resendOrderViaEmail(po)
                                    false
                                }
                                SwipeToDismissBoxValue.EndToStart -> {
                                    pendingDelete = po
                                    false
                                }
                                SwipeToDismissBoxValue.Settled -> true
                            }
                        }
                    )

                    SwipeToDismissBox(
                        state = dismissState,
                        modifier = Modifier.testTag("history_swipe_box_${po.order.id}"),
                        backgroundContent = {
                            val direction = dismissState.dismissDirection
                            val isEmailSwipe = direction == SwipeToDismissBoxValue.StartToEnd
                            val isDeleteSwipe = direction == SwipeToDismissBoxValue.EndToStart

                            val bgBrush = when {
                                isEmailSwipe -> Brush.horizontalGradient(
                                    listOf(palette.glowSecondary.copy(alpha = 0.85f), palette.glowPrimary.copy(alpha = 0.3f))
                                )
                                isDeleteSwipe -> Brush.horizontalGradient(
                                    listOf(Color.Transparent, MaterialTheme.colorScheme.error.copy(alpha = 0.85f))
                                )
                                else -> Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(bgBrush)
                                    .padding(horizontal = 20.dp),
                                contentAlignment = if (isEmailSwipe) Alignment.CenterStart else Alignment.CenterEnd
                            ) {
                                if (isEmailSwipe) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.Email,
                                            contentDescription = "Resend via Email",
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Resend Email PDF",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else if (isDeleteSwipe) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Delete PO",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete Purchase Order",
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }
                    ) {
                        Futuristic3dCard(
                            glowAccent = palette.glowSecondary,
                            modifier = Modifier.testTag("history_card_${po.order.id}")
                        ) {
                            val isReceived = OrderStockStatus.normalize(po.order.stockStatus) == OrderStockStatus.RECEIVED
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
                                            text = "PO #${po.order.poNumber}",
                                            fontFamily = OrbitronFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = palette.glowPrimary
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isReceived) {
                                                Color(0xFF16A34A).copy(alpha = 0.2f)
                                            } else {
                                                palette.accentGold.copy(alpha = 0.2f)
                                            },
                                            border = BorderStroke(
                                                0.8.dp,
                                                if (isReceived) Color(0xFF22C55E) else palette.accentGold
                                            )
                                        ) {
                                            Text(
                                                text = if (isReceived) "RECEIVED" else "PENDING",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isReceived) Color(0xFF4ADE80) else palette.accentGold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = dates.englishDate,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = dates.banglaDate,
                                        fontFamily = BengaliFontFamily,
                                        fontSize = 11.sp,
                                        color = palette.accentGold
                                    )
                                    Text(
                                        text = dates.hijriDateBangla,
                                        fontFamily = BengaliFontFamily,
                                        fontSize = 11.sp,
                                        color = palette.glowSecondary
                                    )
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = totalFormatted,
                                        fontFamily = OrbitronFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = palette.accentGold
                                    )
                                    Text(
                                        text = "${po.items.size} items",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.subtleText
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    if (!isReceived) {
                                        Button(
                                            onClick = { onMarkOrderReceived(po.order.id) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF16A34A),
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier.testTag("history_receive_button_${po.order.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Received", fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                                        }
                                    } else {
                                        Text(
                                            text = po.order.receivedAtMillis?.let {
                                                "Stocked ${CalendarFormatter.formatShortDate(it)}"
                                            } ?: "In Stock ✓",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF4ADE80)
                                        )
                                    }
                                }
                            }

                            if (suppliersText.isNotBlank() || itemsPreview.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.glassSurface,
                                    border = BorderStroke(0.8.dp, palette.borderStroke)
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                        if (suppliersText.isNotBlank()) {
                                            Text(
                                                text = "Supplier: $suppliersText",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.glowPrimary,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (itemsPreview.isNotBlank()) {
                                            Text(
                                                text = itemsPreview,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.subtleText,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Row 1: Re-View Official Pad & Edit
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { onOpenPad(po) },
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .testTag("history_review_button_${po.order.id}"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accentGold, contentColor = Color.Black)
                                ) {
                                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Re-View Pad", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = { onEditOrder(po) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Edit", fontSize = 12.sp)
                                }
                                IconButton(
                                    onClick = { onOpenQrCode(po) },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("history_qr_button_${po.order.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.QrCode2,
                                        contentDescription = "Show PO QR Code",
                                        tint = palette.glowPrimary
                                    )
                                }
                                IconButton(
                                    onClick = { pendingDelete = po },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete Order",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Row 2: Direct Re-Share PDF Actions (Email / WhatsApp / Share)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { resendOrderViaEmail(po) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(14.dp), tint = palette.glowSecondary)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Email", fontSize = 11.sp)
                                }

                                OutlinedButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            runCatching {
                                                withContext(Dispatchers.IO) { generatePdfForOrder(po) }
                                            }.onSuccess { file ->
                                                PdfGenerator.sendPdfViaWhatsApp(
                                                    context = context,
                                                    pdfFile = file,
                                                    poNumber = po.order.poNumber,
                                                    companyName = companyProfile.companyName,
                                                    supplierPhone = primarySupplier?.phone,
                                                    grandTotalText = totalFormatted,
                                                    onStatusMessage = onShowMessage
                                                )
                                            }.onFailure {
                                                onShowMessage("WhatsApp failed: ${it.localizedMessage}")
                                            }
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1.1f)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color(0xFF16A34A))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("WhatsApp", fontSize = 11.sp)
                                }

                                OutlinedButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            runCatching {
                                                withContext(Dispatchers.IO) { generatePdfForOrder(po) }
                                            }.onSuccess { file ->
                                                PdfGenerator.sharePdf(context, file, po.order.poNumber)
                                            }.onFailure {
                                                onShowMessage("Share failed: ${it.localizedMessage}")
                                            }
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("history_reshare_button_${po.order.id}")
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(14.dp), tint = palette.glowPrimary)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Re-Share", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { po ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete Purchase Order?") },
            text = { Text("Permanently delete PO #${po.order.poNumber} from local history?") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteOrder(po.order.id)
                    pendingDelete = null
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
