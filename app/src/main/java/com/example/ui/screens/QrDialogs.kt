package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.PurchaseOrderWithItems
import com.example.ui.components.Futuristic3dCard
import com.example.ui.components.NeonGlossyPillButton
import com.example.ui.theme.BengaliFontFamily
import com.example.ui.theme.LocalFuturisticPalette
import com.example.ui.theme.OrbitronFontFamily
import com.example.util.CalendarFormatter
import com.example.util.DecodedPoSummary
import com.example.util.QrCodeUtils
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun PoQrCodeDialog(
    poNumber: String,
    companyName: String,
    totalOrderCost: Double,
    itemCount: Int,
    qrPayload: String,
    onDismiss: () -> Unit,
    onInspectSummary: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    val palette = LocalFuturisticPalette.current
    val qrBitmap by produceState<Bitmap?>(initialValue = null, qrPayload) {
        value = withContext(Dispatchers.Default) {
            QrCodeUtils.generateQrBitmap(qrPayload, sizePx = 640)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Futuristic3dCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            glowAccent = palette.glowPrimary,
            secondaryAccent = palette.glowSecondary,
            cornerRadius = 24.dp,
            contentPadding = PaddingValues(18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = null,
                            tint = palette.glowPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "PURCHASE ORDER QR",
                                fontFamily = OrbitronFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = palette.glowPrimary
                            )
                            Text(
                                text = "PO #$poNumber",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.accentGold,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close QR Dialog")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // High-contrast crisp QR Frame
                Surface(
                    modifier = Modifier
                        .size(240.dp)
                        .testTag("po_qr_bitmap_container"),
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    shadowElevation = 8.dp,
                    border = BorderStroke(2.dp, palette.accentGold.copy(alpha = 0.8f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val currentQr = qrBitmap
                        if (currentQr != null) {
                            Image(
                                bitmap = currentQr.asImageBitmap(),
                                contentDescription = "QR Code for Purchase Order $poNumber",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = "Unable to generate QR code",
                                color = Color.DarkGray,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = companyName.ifBlank { "Purchase Order" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$itemCount items • Total: ${CalendarFormatter.formatCurrency(totalOrderCost)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accentGold,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Scan this QR code inside Purchase Order to view the complete order summary.",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.subtleText,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                NeonGlossyPillButton(
                    text = "Simulate Scan & View Summary",
                    icon = Icons.Rounded.QrCodeScanner,
                    startColor = palette.glowPrimary,
                    endColor = palette.glowBlue,
                    cornerRadius = 16.dp,
                    onClick = {
                        val decodedText = qrBitmap?.let { QrCodeUtils.decodeQrFromBitmap(it) } ?: qrPayload
                        onInspectSummary(decodedText)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qr_preview_summary_button")
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val currentQr = qrBitmap
                            if (currentQr != null) {
                                runCatching {
                                    QrCodeUtils.shareQrImage(context, currentQr, poNumber)
                                }.onFailure {
                                    onShowMessage("Failed to share QR: ${it.localizedMessage}")
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("qr_share_image_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share QR", fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("PO_QR_$poNumber", qrPayload))
                            onShowMessage("QR payload copied for PO #$poNumber")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("qr_copy_payload_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy Data", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun QrScannerDialog(
    savedOrders: List<PurchaseOrderWithItems>,
    onDismiss: () -> Unit,
    onOrderDecoded: (DecodedPoSummary) -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    val palette = LocalFuturisticPalette.current
    val coroutineScope = rememberCoroutineScope()
    var selectedMode by remember { mutableIntStateOf(0) } // 0 = Camera, 1 = Gallery, 2 = Paste / PO#
    var manualInput by remember { mutableStateOf("") }
    var scannerError by remember { mutableStateOf<String?>(null) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            hasCameraPermission = granted
            if (!granted) {
                scannerError = "Camera permission denied. You can scan from Gallery or Paste QR data."
            } else {
                scannerError = null
            }
        }
    )

    fun processDecodedRaw(rawText: String, sourceLabel: String) {
        val summary = QrCodeUtils.decodePayload(rawText, savedOrders)
        if (summary != null) {
            onOrderDecoded(summary)
        } else {
            scannerError = "$sourceLabel QR is not a valid Purchase Order code."
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri: Uri? ->
            if (uri != null) {
                coroutineScope.launch {
                    val decoded = withContext(Dispatchers.IO) {
                        val bmp = decodeBitmapFromUri(context, uri) ?: return@withContext null to false
                        QrCodeUtils.decodeQrFromBitmap(bmp) to true
                    }
                    val (text, opened) = decoded
                    if (!opened) {
                        scannerError = "Could not open selected image."
                    } else if (text.isNullOrBlank()) {
                        scannerError = "No QR code detected in the selected image."
                    } else {
                        processDecodedRaw(text, "Gallery")
                    }
                }
            }
        }
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Futuristic3dCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            glowAccent = palette.glowPrimary,
            secondaryAccent = palette.glowMagenta,
            cornerRadius = 24.dp,
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.QrCodeScanner,
                            contentDescription = null,
                            tint = palette.glowPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "SCAN PO QR CODE",
                                fontFamily = OrbitronFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = palette.glowPrimary
                            )
                            Text(
                                text = "Instant In-App Order Summary",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.subtleText
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close Scanner")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val modes = listOf(
                        Triple(0, "Camera", Icons.Rounded.CameraAlt),
                        Triple(1, "Gallery", Icons.Rounded.PhotoLibrary),
                        Triple(2, "Lookup", Icons.Rounded.TextFields)
                    )
                    modes.forEachIndexed { index, (modeId, label, icon) ->
                        SegmentedButton(
                            selected = selectedMode == modeId,
                            onClick = {
                                selectedMode = modeId
                                scannerError = null
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                            icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(label, fontSize = 12.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                when (selectedMode) {
                    0 -> {
                        if (hasCameraPermission) {
                            CameraQrPreviewBox(
                                onQrScanned = { raw -> processDecodedRaw(raw, "Camera") },
                                onCameraError = { msg -> scannerError = msg }
                            )
                        } else {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(230.dp),
                                shape = RoundedCornerShape(18.dp),
                                color = palette.glassCard,
                                border = BorderStroke(1.dp, palette.borderStroke)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CameraAlt,
                                        contentDescription = null,
                                        tint = palette.glowPrimary,
                                        modifier = Modifier.size(42.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Camera Access Needed",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Grant camera permission to scan a Purchase Order QR code live, or switch to Gallery / Lookup.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.subtleText,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = { cameraPermLauncher.launch(Manifest.permission.CAMERA) },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("grant_camera_qr_button")
                                    ) {
                                        Text("Enable Camera Scanner")
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = palette.glassCard,
                            border = BorderStroke(1.dp, palette.glowSecondary.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    tint = palette.glowSecondary,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Scan QR Image from Gallery",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Select any saved or received Purchase Order QR image to decode its summary.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.subtleText,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        galleryLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.glowSecondary),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("pick_qr_gallery_button")
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Choose QR Image")
                                }
                            }
                        }
                    }

                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = manualInput,
                                onValueChange = {
                                    manualInput = it
                                    scannerError = null
                                },
                                label = { Text("Paste QR Code Data or Enter PO #") },
                                placeholder = { Text("e.g. TB-PO-261115-1030 or {\"app\":\"TB_PO\"...}") },
                                maxLines = 4,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("manual_qr_input")
                            )
                            Button(
                                onClick = {
                                    if (manualInput.isBlank()) {
                                        onShowMessage("Enter PO number or paste QR payload first")
                                    } else {
                                        processDecodedRaw(manualInput, "Input")
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("decode_manual_qr_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Decode Order Summary")
                            }
                        }
                    }
                }

                if (!scannerError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = scannerError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraQrPreviewBox(
    onQrScanned: (String) -> Unit,
    onCameraError: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val palette = LocalFuturisticPalette.current
    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val hasDelivered = remember { AtomicBoolean(false) }

    val infinite = rememberInfiniteTransition(label = "qrLaser")
    val laserProgress by infinite.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laserY"
    )

    DisposableEffect(lifecycleOwner) {
        val executor = Executors.newSingleThreadExecutor()
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val listener = Runnable {
            runCatching {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { imageAnalysis ->
                        imageAnalysis.setAnalyzer(executor) { imageProxy ->
                            if (!hasDelivered.get()) {
                                val decoded = decodeImageProxy(imageProxy)
                                if (!decoded.isNullOrBlank() && hasDelivered.compareAndSet(false, true)) {
                                    ContextCompat.getMainExecutor(context).execute {
                                        onQrScanned(decoded)
                                    }
                                }
                            }
                            imageProxy.close()
                        }
                    }

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis
                )
            }.onFailure { err ->
                onCameraError("Camera unavailable on this device (${err.localizedMessage ?: "no camera"}). Use Gallery or Lookup tab.")
            }
        }
        cameraProviderFuture.addListener(listener, ContextCompat.getMainExecutor(context))

        onDispose {
            runCatching { cameraProviderFuture.get().unbindAll() }
            executor.shutdown()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(1.5.dp, palette.glowPrimary.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
    ) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        // Holographic Scanner Reticle & Moving Laser Beam
        Canvas(modifier = Modifier.fillMaxSize()) {
            val boxW = size.width * 0.62f
            val boxH = size.height * 0.68f
            val left = (size.width - boxW) / 2f
            val top = (size.height - boxH) / 2f
            val right = left + boxW
            val bottom = top + boxH
            val corner = 24f
            val stroke = 4f

            val cornerColor = palette.glowPrimary
            // Top-left
            drawLine(cornerColor, Offset(left, top), Offset(left + corner, top), stroke)
            drawLine(cornerColor, Offset(left, top), Offset(left, top + corner), stroke)
            // Top-right
            drawLine(cornerColor, Offset(right, top), Offset(right - corner, top), stroke)
            drawLine(cornerColor, Offset(right, top), Offset(right, top + corner), stroke)
            // Bottom-left
            drawLine(cornerColor, Offset(left, bottom), Offset(left + corner, bottom), stroke)
            drawLine(cornerColor, Offset(left, bottom), Offset(left, bottom - corner), stroke)
            // Bottom-right
            drawLine(cornerColor, Offset(right, bottom), Offset(right - corner, bottom), stroke)
            drawLine(cornerColor, Offset(right, bottom), Offset(right, bottom - corner), stroke)

            val beamY = size.height * laserProgress
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, palette.accentGold, palette.glowPrimary, Color.Transparent)
                ),
                start = Offset(left + 8f, beamY),
                end = Offset(right - 8f, beamY),
                strokeWidth = 3.5f
            )
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp),
            shape = RoundedCornerShape(999.dp),
            color = Color.Black.copy(alpha = 0.6f)
        ) {
            Text(
                text = "Align PO QR code inside frame",
                color = Color.White,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}

private fun decodeImageProxy(imageProxy: ImageProxy): String? {
    val plane = imageProxy.planes.firstOrNull() ?: return null
    val width = imageProxy.width
    val height = imageProxy.height
    val rowStride = plane.rowStride
    val buffer = plane.buffer
    buffer.rewind()

    val yBytes = if (rowStride == width) {
        ByteArray(buffer.remaining()).also { buffer.get(it) }
    } else {
        ByteArray(width * height).also { out ->
            val row = ByteArray(rowStride)
            for (r in 0 until height) {
                val toRead = minOf(rowStride, buffer.remaining())
                if (toRead <= 0) break
                buffer.get(row, 0, toRead)
                System.arraycopy(row, 0, out, r * width, minOf(width, toRead))
            }
        }
    }
    return QrCodeUtils.decodeQrFromYuv(yBytes, width, height)
}

private fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap? {
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = true
            }
        } else {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }
    }.getOrNull()
}

@Composable
fun ScannedOrderSummaryDialog(
    summary: DecodedPoSummary,
    onDismiss: () -> Unit,
    onOpenOfficialPad: (DecodedPoSummary) -> Unit
) {
    BackHandler { onDismiss() }

    val palette = LocalFuturisticPalette.current
    val dateInfo = remember(summary.orderDateMillis) {
        CalendarFormatter.formatStackedDates(summary.orderDateMillis)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Futuristic3dCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp),
            glowAccent = palette.success,
            secondaryAccent = palette.glowPrimary,
            cornerRadius = 24.dp,
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Verified QR",
                            tint = palette.success,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "SCANNED ORDER SUMMARY",
                                fontFamily = OrbitronFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = palette.glowPrimary
                            )
                            Text(
                                text = "PO #${summary.poNumber}",
                                fontWeight = FontWeight.Bold,
                                color = palette.accentGold,
                                fontSize = 13.sp,
                                modifier = Modifier.testTag("scanned_summary_po_number")
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close Order Summary")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 430.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Order & Date Telemetry Card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = palette.glassCard,
                        border = BorderStroke(1.dp, palette.borderStroke)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = summary.companyName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = dateInfo.englishDate,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = dateInfo.banglaDate,
                                fontFamily = BengaliFontFamily,
                                fontSize = 12.sp,
                                color = palette.accentGold
                            )
                            Text(
                                text = dateInfo.hijriDateBangla,
                                fontFamily = BengaliFontFamily,
                                fontSize = 12.sp,
                                color = palette.glowSecondary
                            )
                            if (summary.suppliers.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Suppliers: ${summary.suppliers.joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.glowPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (summary.deliveryDateText.isNotBlank()) {
                                Text(
                                    text = "Delivery: ${summary.deliveryDateText}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.subtleText
                                )
                            }
                            if (summary.notes.isNotBlank()) {
                                Text(
                                    text = "Notes: ${summary.notes}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.subtleText
                                )
                            }
                        }
                    }

                    // Items List
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = palette.glassCard,
                        border = BorderStroke(1.dp, palette.borderStroke)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "ORDER ITEMS (${summary.totalItemCount})",
                                fontFamily = OrbitronFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                color = palette.glowPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            if (summary.items.isEmpty()) {
                                Text(
                                    text = "Summary totals encoded (large PO list compressed for QR).",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.subtleText
                                )
                            } else {
                                summary.items.forEachIndexed { idx, item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 5.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${idx + 1}. ${item.p}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val qtyStr = if (item.q % 1.0 == 0.0) {
                                                "${item.q.toInt()} ${item.u}"
                                            } else {
                                                String.format(Locale.ENGLISH, "%.1f %s", item.q, item.u)
                                            }
                                            Text(
                                                text = buildString {
                                                    if (item.s.isNotBlank()) append("${item.s} • ")
                                                    append("${item.c} / ${item.z} • $qtyStr @ ${String.format(Locale.ENGLISH, "%.2f", item.r)}")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.subtleText
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = CalendarFormatter.formatCurrency(item.lineTotal),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.accentGold
                                        )
                                    }
                                    if (idx < summary.items.lastIndex) {
                                        HorizontalDivider(thickness = 0.5.dp, color = palette.borderStroke)
                                    }
                                }
                            }
                            if (summary.isTruncated) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Note: Showing ${summary.items.size} of ${summary.totalItemCount} items to keep QR scannable.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accentGold
                                )
                            }
                        }
                    }

                    // Cost Breakdown Card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = palette.glassCard,
                        border = BorderStroke(1.2.dp, palette.accentGold.copy(alpha = 0.65f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Items Subtotal", style = MaterialTheme.typography.labelMedium, color = palette.subtleText)
                                Text(CalendarFormatter.formatCurrency(summary.subtotal), style = MaterialTheme.typography.labelMedium)
                            }
                            if (summary.discountAmount > 0.0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Discount", style = MaterialTheme.typography.labelMedium, color = palette.subtleText)
                                    Text("- ${CalendarFormatter.formatCurrency(summary.discountAmount)}", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            if (summary.vatPercent > 0.0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("VAT (${summary.vatPercent}%)", style = MaterialTheme.typography.labelMedium, color = palette.subtleText)
                                    Text("+ ${CalendarFormatter.formatCurrency(summary.vatAmount)}", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = palette.borderStroke)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "TOTAL ORDER COST",
                                    fontFamily = OrbitronFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = palette.glowPrimary
                                )
                                Text(
                                    text = CalendarFormatter.formatCurrency(summary.grandTotal),
                                    fontFamily = OrbitronFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    color = palette.accentGold,
                                    modifier = Modifier.testTag("scanned_summary_total_cost")
                                )
                            }
                            Text(
                                text = CalendarFormatter.amountInWords(summary.grandTotal),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.subtleText
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(0.7f)
                            .height(48.dp)
                    ) {
                        Text("Close")
                    }
                    NeonGlossyPillButton(
                        text = "Open Official Pad",
                        icon = Icons.Rounded.Description,
                        startColor = palette.accentGold,
                        endColor = palette.accentGoldDeep,
                        contentColor = Color(0xFF1A0F00),
                        cornerRadius = 16.dp,
                        onClick = { onOpenOfficialPad(summary) },
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("scanned_summary_open_pad_button")
                    )
                }
            }
        }
    }
}
