package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.ui.components.Futuristic3dBackground
import com.example.ui.components.FuturisticHeader
import com.example.ui.components.NeonBottomDock
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.OfficialPadScreen
import com.example.ui.screens.PoQrCodeDialog
import com.example.ui.screens.QrScannerDialog
import com.example.ui.screens.ScannedOrderSummaryDialog
import com.example.ui.screens.SettingsSheet
import com.example.ui.screens.StockManagementScreen
import com.example.ui.screens.SupplierSheet
import com.example.ui.screens.WorkspaceScreen
import com.example.ui.theme.LocalFuturisticPalette
import com.example.ui.theme.TbPurchaseOrderTheme
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.MainViewModel
import com.example.util.DecodedPoSummary
import com.example.util.PdfGenerator
import com.example.util.QrCodeUtils

private data class QrDialogState(
    val poNumber: String,
    val companyName: String,
    val totalOrderCost: Double,
    val itemCount: Int,
    val payload: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        setContent {
            TbPurchaseOrderApp()
        }
    }
}

@Composable
fun TbPurchaseOrderApp(viewModel: MainViewModel = viewModel()) {
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val uiLightSettings by viewModel.uiLightSettings.collectAsStateWithLifecycle()
    val companyProfile by viewModel.companyProfile.collectAsStateWithLifecycle()
    val suppliers by viewModel.suppliers.collectAsStateWithLifecycle()
    val productCatalog by viewModel.productCatalog.collectAsStateWithLifecycle()
    val savedOrders by viewModel.savedOrders.collectAsStateWithLifecycle()
    val stockItems by viewModel.stockItems.collectAsStateWithLifecycle()
    val stockMovements by viewModel.stockMovements.collectAsStateWithLifecycle()
    val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()
    val activeScreen by viewModel.activeScreen.collectAsStateWithLifecycle()
    val officialPadMode by viewModel.officialPadMode.collectAsStateWithLifecycle()
    val showSettingsSheet by viewModel.showSettingsSheet.collectAsStateWithLifecycle()
    val showSuppliersSheet by viewModel.showSuppliersSheet.collectAsStateWithLifecycle()
    val draftOrder by viewModel.draftOrder.collectAsStateWithLifecycle()
    val editingItem by viewModel.editingItem.collectAsStateWithLifecycle()

    var showQrScanner by remember { mutableStateOf(false) }
    var activeQrDialog by remember { mutableStateOf<QrDialogState?>(null) }
    var scannedSummary by remember { mutableStateOf<DecodedPoSummary?>(null) }

    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(isDarkMode) {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDarkMode
            controller.isAppearanceLightNavigationBars = !isDarkMode
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun promptEnableGpsIfOff() {
        if (!viewModel.isDeviceLocationEnabled()) {
            coroutineScope.launch {
                val res = snackbarHostState.showSnackbar(
                    message = "Device GPS is turned off — enable Location for exact live tracking",
                    actionLabel = "Enable GPS",
                    duration = SnackbarDuration.Long
                )
                if (res == SnackbarResult.ActionPerformed) {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                    }
                }
            }
        }
    }

    val exportWorkspacePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
        onResult = { destinationUri: Uri? ->
            if (destinationUri != null) {
                coroutineScope.launch {
                    runCatching {
                        withContext(Dispatchers.IO) {
                            val pdfFile = PdfGenerator.exportDraftPurchaseOrderPdf(
                                context = context,
                                company = companyProfile,
                                draftOrder = draftOrder,
                                suppliers = suppliers
                            )
                            PdfGenerator.writePdfToUri(context, pdfFile, destinationUri)
                        }
                    }.onSuccess { ok ->
                        if (ok) {
                            viewModel.emitMessage("Official Purchase Order PDF exported")
                        } else {
                            viewModel.emitMessage("Failed to write PDF file")
                        }
                    }.onFailure {
                        viewModel.emitMessage("Export PDF failed: ${it.localizedMessage}")
                    }
                }
            }
        }
    )

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { permissions ->
            val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
            val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            when {
                fineGranted -> {
                    viewModel.startLiveLocationTracking(showLoading = true)
                    promptEnableGpsIfOff()
                }
                coarseGranted -> {
                    viewModel.emitMessage("Approximate location granted — enable Precise for street-level live GPS")
                    viewModel.startLiveLocationTracking(showLoading = true)
                    promptEnableGpsIfOff()
                }
                else -> {
                    coroutineScope.launch {
                        val res = snackbarHostState.showSnackbar(
                            message = "Location permission needed for exact live GPS",
                            actionLabel = "Allow in Settings",
                            duration = SnackbarDuration.Long
                        )
                        if (res == SnackbarResult.ActionPerformed) {
                            runCatching {
                                val intent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                )
                                context.startActivity(intent)
                            }
                        }
                    }
                    viewModel.startLiveLocationTracking(showLoading = false)
                }
            }
        }
    )

    // Defer initial permission prompt slightly so MainActivity completes its initial SurfaceSyncGroup frame cleanly
    LaunchedEffect(Unit) {
        delay(600L)
        if (!viewModel.hasLocationPermission()) {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        } else {
            promptEnableGpsIfOff()
        }
    }

    // Re-sync live GPS immediately when user returns from Location Settings or background
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && viewModel.hasLocationPermission()) {
                viewModel.startLiveLocationTracking(showLoading = false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    TbPurchaseOrderTheme(darkTheme = isDarkMode, lightSettings = uiLightSettings) {
        val palette = LocalFuturisticPalette.current

        Futuristic3dBackground {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    FuturisticHeader(
                        companyProfile = companyProfile,
                        supplierCount = suppliers.size,
                        isDarkMode = isDarkMode,
                        onToggleTheme = { viewModel.toggleDarkMode() },
                        onOpenSuppliers = { viewModel.setSuppliersSheetVisible(true) },
                        onOpenSettings = { viewModel.setSettingsSheetVisible(true) }
                    )
                },
                bottomBar = {
                    if (activeScreen != AppScreen.OFFICIAL_PAD) {
                        NeonBottomDock(
                            activeScreen = activeScreen,
                            officialPadMode = officialPadMode,
                            showQrScanner = showQrScanner,
                            stockCount = stockItems.size,
                            historyCount = savedOrders.size,
                            onSelectWorkspace = { viewModel.navigateTo(AppScreen.WORKSPACE) },
                            onSelectOfficialPad = { viewModel.openOfficialPad() },
                            onSelectMoneyReceipt = { viewModel.openMoneyReceipt() },
                            onSelectStock = { viewModel.navigateTo(AppScreen.STOCK) },
                            onSelectHistory = { viewModel.navigateTo(AppScreen.HISTORY) },
                            onSelectScanQr = { showQrScanner = true }
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                    ) {
                        AnimatedContent(
                            targetState = activeScreen,
                            transitionSpec = {
                                (fadeIn(tween(280)) + scaleIn(initialScale = 0.96f, animationSpec = tween(280)))
                                    .togetherWith(fadeOut(tween(200)) + scaleOut(targetScale = 1.03f, animationSpec = tween(200)))
                            },
                            label = "screen3dTransition",
                            modifier = Modifier.fillMaxSize()
                        ) { screen ->
                            when (screen) {
                                AppScreen.WORKSPACE -> {
                                    WorkspaceScreen(
                                        draftOrder = draftOrder,
                                        editingItem = editingItem,
                                        suppliers = suppliers,
                                        productCatalog = productCatalog,
                                        liveDateInfoFlow = viewModel.liveDateInfo,
                                        weatherState = weatherState,
                                        onRefreshWeather = { viewModel.refreshWeather() },
                                        onRequestLocation = {
                                            if (viewModel.hasLocationPermission()) {
                                                viewModel.startLiveLocationTracking(showLoading = true)
                                                promptEnableGpsIfOff()
                                            } else {
                                                locationPermissionLauncher.launch(
                                                    arrayOf(
                                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                                    )
                                                )
                                            }
                                        },
                                        onUpdateMetadata = { po, del, notes, disc, vat ->
                                            viewModel.updateDraftMetadata(po, del, notes, disc, vat)
                                        },
                                        onSelectPaymentTerm = { term ->
                                            viewModel.updatePaymentTerm(term)
                                        },
                                        onAddOrUpdateItem = { prod, supId, supName, col, sz, qty, unit, price ->
                                            viewModel.addOrUpdateDraftItem(
                                                prod, supId, supName, col, sz, qty, unit, price
                                            )
                                        },
                                        onAddMultipleItems = { itemsToAdd ->
                                            viewModel.addMultipleDraftItems(itemsToAdd)
                                        },
                                        onEditItem = { viewModel.startEditingItem(it) },
                                        onCancelEditItem = { viewModel.cancelEditingItem() },
                                        onRemoveItem = { viewModel.removeDraftItem(it) },
                                        onQuickAddSupplier = { sup, onSaved ->
                                            viewModel.saveSupplier(sup, onSaved)
                                        },
                                        onSaveOrder = { openPad -> viewModel.saveCurrentOrder(openPad) },
                                        onOpenOfficialPad = { viewModel.openOfficialPad() },
                                        onOpenMoneyReceipt = { viewModel.openMoneyReceipt() },
                                        onExportPdf = {
                                            val safePo = draftOrder.poNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
                                            exportWorkspacePdfLauncher.launch("TB_PO_$safePo.pdf")
                                        },
                                        onStartNewOrder = { viewModel.startNewOrder() },
                                        onShowMessage = { viewModel.emitMessage(it) }
                                    )
                                }

                                AppScreen.OFFICIAL_PAD -> {
                                    OfficialPadScreen(
                                        companyProfile = companyProfile,
                                        draftOrder = draftOrder,
                                        suppliers = suppliers,
                                        savedOrders = savedOrders,
                                        padMode = officialPadMode,
                                        onSelectPadMode = { mode -> viewModel.setOfficialPadMode(mode) },
                                        onSelectPaymentTerm = { term -> viewModel.updatePaymentTerm(term) },
                                        onBackToWorkspace = { viewModel.navigateTo(AppScreen.WORKSPACE) },
                                        onSaveOrder = { viewModel.saveCurrentOrder(openPadAfterSave = false) },
                                        onOpenQrCode = {
                                            activeQrDialog = QrDialogState(
                                                poNumber = draftOrder.poNumber,
                                                companyName = companyProfile.companyName,
                                                totalOrderCost = draftOrder.grandTotal,
                                                itemCount = draftOrder.items.size,
                                                payload = QrCodeUtils.encodeFromDraft(companyProfile, draftOrder)
                                            )
                                        },
                                        onOpenQrScanner = { showQrScanner = true },
                                        onShowMessage = { viewModel.emitMessage(it) }
                                    )
                                }

                                AppScreen.STOCK -> {
                                    StockManagementScreen(
                                        stockItems = stockItems,
                                        stockMovements = stockMovements,
                                        savedOrders = savedOrders,
                                        suppliers = suppliers,
                                        productCatalog = productCatalog,
                                        onBackToWorkspace = { viewModel.navigateTo(AppScreen.WORKSPACE) },
                                        onMarkOrderReceived = { viewModel.markOrderAsReceived(it) },
                                        onOpenOrderPad = { viewModel.loadOrderForEditing(it, goToPad = true) },
                                        onSaveProductDetails = { viewModel.saveProductStockDetails(it) },
                                        onSaveMultipleVariants = { viewModel.saveMultipleProductStockVariants(it) },
                                        onAdjustWaste = { id, delta, reason ->
                                            viewModel.adjustWasteQty(id, delta, reason)
                                        },
                                        onAddNewWasteItem = { prod, sup, col, sz, unit, qty, price, reason ->
                                            viewModel.addOrIncrementWasteItem(
                                                productName = prod,
                                                supplierName = sup,
                                                colour = col,
                                                size = sz,
                                                unit = unit,
                                                wasteDelta = qty,
                                                unitPrice = price,
                                                reason = reason
                                            )
                                        },
                                        onDeleteStockItem = { viewModel.deleteStockItem(it) }
                                    )
                                }

                                AppScreen.HISTORY -> {
                                    HistoryScreen(
                                        companyProfile = companyProfile,
                                        suppliers = suppliers,
                                        savedOrders = savedOrders,
                                        onBackToWorkspace = { viewModel.navigateTo(AppScreen.WORKSPACE) },
                                        onEditOrder = { viewModel.loadOrderForEditing(it, goToPad = false) },
                                        onOpenPad = { viewModel.loadOrderForEditing(it, goToPad = true) },
                                        onOpenQrCode = { po ->
                                            val subtotal = po.items.sumOf { it.lineTotal }
                                            val afterDisc = (subtotal - po.order.discountAmount).coerceAtLeast(0.0)
                                            val grandTotal = afterDisc + afterDisc * (po.order.vatPercent / 100.0)
                                            activeQrDialog = QrDialogState(
                                                poNumber = po.order.poNumber,
                                                companyName = companyProfile.companyName,
                                                totalOrderCost = grandTotal,
                                                itemCount = po.items.size,
                                                payload = QrCodeUtils.encodeFromOrderWithItems(companyProfile, po)
                                            )
                                        },
                                        onOpenQrScanner = { showQrScanner = true },
                                        onMarkOrderReceived = { viewModel.markOrderAsReceived(it) },
                                        onDeleteOrder = { viewModel.deleteSavedOrder(it) },
                                        onShowMessage = { viewModel.emitMessage(it) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showSettingsSheet) {
            SettingsSheet(
                companyProfile = companyProfile,
                isDarkMode = isDarkMode,
                uiLightSettings = uiLightSettings,
                onToggleDarkMode = { viewModel.toggleDarkMode() },
                onUpdateUiLightSettings = { viewModel.updateUiLightSettings(it) },
                onResetUiLightSettings = { viewModel.resetUiLightSettings() },
                onDismiss = { viewModel.setSettingsSheetVisible(false) },
                onSaveProfile = { viewModel.saveCompanyProfile(it) },
                onPickLogoUri = { viewModel.updateCompanyLogo(it) },
                onResetLogo = { viewModel.removeCompanyLogo() },
                onPickSignatureUri = { viewModel.updateSignature(it) },
                onRemoveSignature = { viewModel.removeSignature() },
                onPickPersonStampUri = { viewModel.updatePersonStamp(it) },
                onRemovePersonStamp = { viewModel.removePersonStamp() },
                onPickOfficeStampUri = { viewModel.updateOfficeStamp(it) },
                onRemoveOfficeStamp = { viewModel.removeOfficeStamp() }
            )
        }

        if (showSuppliersSheet) {
            SupplierSheet(
                suppliers = suppliers,
                onDismiss = { viewModel.setSuppliersSheetVisible(false) },
                onSaveSupplier = { viewModel.saveSupplier(it) },
                onDeleteSupplier = { viewModel.deleteSupplier(it) }
            )
        }

        activeQrDialog?.let { qrState ->
            PoQrCodeDialog(
                poNumber = qrState.poNumber,
                companyName = qrState.companyName,
                totalOrderCost = qrState.totalOrderCost,
                itemCount = qrState.itemCount,
                qrPayload = qrState.payload,
                onDismiss = { activeQrDialog = null },
                onInspectSummary = { decodedRaw ->
                    val summary = QrCodeUtils.decodePayload(decodedRaw, savedOrders)
                    activeQrDialog = null
                    if (summary != null) {
                        scannedSummary = summary
                    } else {
                        viewModel.emitMessage("Could not decode PO summary from QR")
                    }
                },
                onShowMessage = { viewModel.emitMessage(it) }
            )
        }

        if (showQrScanner) {
            QrScannerDialog(
                savedOrders = savedOrders,
                onDismiss = { showQrScanner = false },
                onOrderDecoded = { summary ->
                    showQrScanner = false
                    scannedSummary = summary
                },
                onShowMessage = { viewModel.emitMessage(it) }
            )
        }

        scannedSummary?.let { summary ->
            ScannedOrderSummaryDialog(
                summary = summary,
                onDismiss = { scannedSummary = null },
                onOpenOfficialPad = { selected ->
                    scannedSummary = null
                    viewModel.openScannedSummaryOnOfficialPad(selected)
                }
            )
        }
    }
}
