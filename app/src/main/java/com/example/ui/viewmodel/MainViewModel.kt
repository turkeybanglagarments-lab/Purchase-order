package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CompanyProfileEntity
import com.example.data.local.OrderStockStatus
import com.example.data.local.PaymentTermOptions
import com.example.data.local.PurchaseOrderEntity
import com.example.data.local.PurchaseOrderItemEntity
import com.example.data.local.PurchaseOrderWithItems
import com.example.data.local.StockItemEntity
import com.example.data.local.StockMovementEntity
import com.example.data.local.SupplierEntity
import com.example.data.local.UiLightSettings
import com.example.data.remote.WeatherRepository
import com.example.data.remote.WeatherUiState
import com.example.data.repository.PurchaseOrderRepository
import com.example.util.CalendarFormatter
import com.example.util.DecodedPoSummary
import com.example.util.QuantityUnitHelper
import com.example.util.StackedDateInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class AppScreen {
    WORKSPACE,
    OFFICIAL_PAD,
    STOCK,
    HISTORY
}

enum class OfficialPadMode {
    PURCHASE_ORDER,
    MONEY_RECEIPT
}

data class DraftPoItem(
    val localId: String = UUID.randomUUID().toString(),
    val productName: String,
    val supplierId: Long? = null,
    val supplierName: String,
    val colour: String,
    val size: String,
    val quantity: Double,
    val unit: String,
    val unitPrice: Double
) {
    val lineTotal: Double get() = quantity * unitPrice
}

data class DraftPurchaseOrderState(
    val editingPoId: Long = 0L,
    val poNumber: String = generateDefaultPoNumber("TB-PO-"),
    val orderDateMillis: Long = System.currentTimeMillis(),
    val deliveryDateText: String = "",
    val paymentTerm: String = "Bank",
    val notes: String = "",
    val discountText: String = "",
    val vatPercentText: String = "",
    val stockStatus: String = OrderStockStatus.PENDING,
    val receivedAtMillis: Long? = null,
    val items: List<DraftPoItem> = emptyList()
) {
    val subtotal: Double get() = items.sumOf { it.lineTotal }
    val discountAmount: Double get() = discountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val vatPercent: Double get() = vatPercentText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val afterDiscount: Double get() = (subtotal - discountAmount).coerceAtLeast(0.0)
    val vatAmount: Double get() = afterDiscount * (vatPercent / 100.0)
    val grandTotal: Double get() = afterDiscount + vatAmount
}

private fun generateDefaultPoNumber(prefix: String): String {
    val datePart = SimpleDateFormat("yyMMdd-HHmm", Locale.ENGLISH).format(Date())
    return "${prefix.ifBlank { "TB-PO-" }}$datePart"
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PurchaseOrderRepository(application)
    private val weatherRepository = WeatherRepository(application)

    val isDarkMode: StateFlow<Boolean> = repository.isDarkMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val uiLightSettings: StateFlow<UiLightSettings> = repository.uiLightSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiLightSettings())

    val companyProfile: StateFlow<CompanyProfileEntity> = repository.companyProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CompanyProfileEntity())

    val suppliers: StateFlow<List<SupplierEntity>> = repository.suppliers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val productCatalog: StateFlow<List<String>> = repository.allProductCatalog
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), repository.builtInProducts)

    val savedOrders: StateFlow<List<PurchaseOrderWithItems>> = repository.savedOrders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stockItems: StateFlow<List<StockItemEntity>> = repository.stockItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stockMovements: StateFlow<List<StockMovementEntity>> = repository.stockMovements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _liveDateInfo = MutableStateFlow(CalendarFormatter.formatStackedDates())
    val liveDateInfo: StateFlow<StackedDateInfo> = _liveDateInfo.asStateFlow()

    private val _weatherState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val weatherState: StateFlow<WeatherUiState> = _weatherState.asStateFlow()

    private val _activeScreen = MutableStateFlow(AppScreen.WORKSPACE)
    val activeScreen: StateFlow<AppScreen> = _activeScreen.asStateFlow()

    private val _officialPadMode = MutableStateFlow(OfficialPadMode.PURCHASE_ORDER)
    val officialPadMode: StateFlow<OfficialPadMode> = _officialPadMode.asStateFlow()

    private val _showSettingsSheet = MutableStateFlow(false)
    val showSettingsSheet: StateFlow<Boolean> = _showSettingsSheet.asStateFlow()

    private val _showSuppliersSheet = MutableStateFlow(false)
    val showSuppliersSheet: StateFlow<Boolean> = _showSuppliersSheet.asStateFlow()

    private val _draftOrder = MutableStateFlow(DraftPurchaseOrderState())
    val draftOrder: StateFlow<DraftPurchaseOrderState> = _draftOrder.asStateFlow()

    private val _editingItem = MutableStateFlow<DraftPoItem?>(null)
    val editingItem: StateFlow<DraftPoItem?> = _editingItem.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>()
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private var liveLocationJob: Job? = null

    init {
        startLiveClock()
        startLiveLocationTracking(showLoading = true)
        syncInitialPoPrefix()
    }

    private fun startLiveClock() {
        viewModelScope.launch {
            while (true) {
                _liveDateInfo.value = CalendarFormatter.formatStackedDates(System.currentTimeMillis())
                delay(1000L)
            }
        }
    }

    private fun syncInitialPoPrefix() {
        viewModelScope.launch {
            val profile = repository.companyProfile.first()
            if (profile.poPrefix.isNotBlank() && _draftOrder.value.items.isEmpty() && _draftOrder.value.editingPoId == 0L) {
                _draftOrder.update {
                    it.copy(poNumber = generateDefaultPoNumber(profile.poPrefix))
                }
            }
        }
    }

    fun startLiveLocationTracking(showLoading: Boolean = false) {
        liveLocationJob?.cancel()
        liveLocationJob = viewModelScope.launch {
            if (showLoading || _weatherState.value !is WeatherUiState.Success) {
                _weatherState.value = WeatherUiState.Loading
            }
            weatherRepository.observeLiveWeatherAndLocation().collect { state ->
                _weatherState.value = state
            }
        }
    }

    fun refreshWeather() {
        startLiveLocationTracking(showLoading = true)
    }

    fun hasLocationPermission(): Boolean = weatherRepository.hasLocationPermission()

    fun isDeviceLocationEnabled(): Boolean = weatherRepository.isDeviceLocationEnabled()

    fun toggleDarkMode() {
        viewModelScope.launch {
            repository.setDarkMode(!isDarkMode.value)
        }
    }

    fun updateUiLightSettings(settings: UiLightSettings) {
        viewModelScope.launch {
            repository.saveUiLightSettings(settings)
        }
    }

    fun resetUiLightSettings() {
        viewModelScope.launch {
            repository.saveUiLightSettings(UiLightSettings())
        }
    }

    fun navigateTo(screen: AppScreen) {
        _activeScreen.value = screen
    }

    fun setOfficialPadMode(mode: OfficialPadMode) {
        _officialPadMode.value = mode
    }

    fun openMoneyReceipt() {
        _officialPadMode.value = OfficialPadMode.MONEY_RECEIPT
        _activeScreen.value = AppScreen.OFFICIAL_PAD
    }

    fun setSettingsSheetVisible(visible: Boolean) {
        _showSettingsSheet.value = visible
    }

    fun setSuppliersSheetVisible(visible: Boolean) {
        _showSuppliersSheet.value = visible
    }

    fun updateDraftMetadata(
        poNumber: String? = null,
        deliveryDateText: String? = null,
        notes: String? = null,
        discountText: String? = null,
        vatPercentText: String? = null,
        paymentTerm: String? = null
    ) {
        _draftOrder.update { current ->
            current.copy(
                poNumber = poNumber ?: current.poNumber,
                deliveryDateText = deliveryDateText ?: current.deliveryDateText,
                notes = notes ?: current.notes,
                discountText = discountText ?: current.discountText,
                vatPercentText = vatPercentText ?: current.vatPercentText,
                paymentTerm = paymentTerm?.let {
                    PaymentTermOptions.normalize(it).ifBlank { "Bank" }
                } ?: current.paymentTerm
            )
        }
    }

    fun updatePaymentTerm(term: String) {
        val normalized = PaymentTermOptions.normalize(term).ifBlank { "Bank" }
        _draftOrder.update { it.copy(paymentTerm = normalized) }
    }

    fun addOrUpdateDraftItem(
        productName: String,
        supplierId: Long?,
        supplierName: String,
        colour: String,
        size: String,
        quantity: Double,
        unit: String,
        unitPrice: Double
    ) {
        val cleanProduct = productName.trim()
        if (cleanProduct.isBlank()) return

        viewModelScope.launch {
            repository.registerCustomProduct(cleanProduct, unit)
        }

        val editing = _editingItem.value
        _draftOrder.update { current ->
            val updatedItems = if (editing != null) {
                current.items.map { item ->
                    if (item.localId == editing.localId) {
                        item.copy(
                            productName = cleanProduct,
                            supplierId = supplierId,
                            supplierName = supplierName.trim(),
                            colour = colour.trim().ifBlank { "Standard" },
                            size = size.trim().ifBlank { "Standard" },
                            quantity = quantity,
                            unit = unit.trim().ifBlank { "Pcs" },
                            unitPrice = unitPrice
                        )
                    } else item
                }
            } else {
                current.items + DraftPoItem(
                    productName = cleanProduct,
                    supplierId = supplierId,
                    supplierName = supplierName.trim(),
                    colour = colour.trim().ifBlank { "Standard" },
                    size = size.trim().ifBlank { "Standard" },
                    quantity = quantity,
                    unit = unit.trim().ifBlank { "Pcs" },
                    unitPrice = unitPrice
                )
            }
            current.copy(items = updatedItems)
        }
        _editingItem.value = null
    }

    fun addMultipleDraftItems(itemsToAdd: List<DraftPoItem>) {
        if (itemsToAdd.isEmpty()) return
        val first = itemsToAdd.first()
        viewModelScope.launch {
            repository.registerCustomProduct(first.productName.trim(), first.unit)
        }
        val normalizedList = itemsToAdd.mapNotNull { item ->
            val cleanProduct = item.productName.trim()
            if (cleanProduct.isBlank() || item.quantity <= 0.0) return@mapNotNull null
            item.copy(
                productName = cleanProduct,
                supplierName = item.supplierName.trim(),
                colour = item.colour.trim().ifBlank { "Standard" },
                size = item.size.trim().ifBlank { "Standard" },
                unit = item.unit.trim().ifBlank { "Pcs" }
            )
        }
        if (normalizedList.isEmpty()) return
        _editingItem.value = null
        _draftOrder.update { current ->
            current.copy(items = current.items + normalizedList)
        }
        emitMessage("Added ${normalizedList.size} colour/size variant(s) of '${first.productName.trim()}'")
    }

    fun startEditingItem(item: DraftPoItem) {
        _editingItem.value = item
    }

    fun cancelEditingItem() {
        _editingItem.value = null
    }

    fun removeDraftItem(localId: String) {
        _draftOrder.update { current ->
            current.copy(items = current.items.filterNot { it.localId == localId })
        }
        if (_editingItem.value?.localId == localId) {
            _editingItem.value = null
        }
    }

    fun startNewOrder() {
        val prefix = companyProfile.value.poPrefix
        _editingItem.value = null
        _draftOrder.value = DraftPurchaseOrderState(
            poNumber = generateDefaultPoNumber(prefix),
            orderDateMillis = System.currentTimeMillis()
        )
        _activeScreen.value = AppScreen.WORKSPACE
    }

    fun openOfficialPad() {
        _officialPadMode.value = OfficialPadMode.PURCHASE_ORDER
        val draft = _draftOrder.value
        if (draft.items.isNotEmpty()) {
            saveCurrentOrder(openPadAfterSave = true, silent = true)
        } else {
            _activeScreen.value = AppScreen.OFFICIAL_PAD
        }
    }

    fun saveCurrentOrder(openPadAfterSave: Boolean = false, silent: Boolean = false) {
        val draft = _draftOrder.value
        if (draft.items.isEmpty()) {
            if (!silent) {
                emitMessage("Please add at least one product item before saving.")
            }
            return
        }
        viewModelScope.launch {
            val orderEntity = PurchaseOrderEntity(
                id = draft.editingPoId,
                poNumber = draft.poNumber.ifBlank { generateDefaultPoNumber(companyProfile.value.poPrefix) },
                orderDateMillis = draft.orderDateMillis,
                deliveryDateText = draft.deliveryDateText,
                paymentTerm = PaymentTermOptions.normalize(draft.paymentTerm).ifBlank { "Bank" },
                notes = draft.notes,
                discountAmount = draft.discountAmount,
                vatPercent = draft.vatPercent,
                stockStatus = draft.stockStatus,
                receivedAtMillis = draft.receivedAtMillis
            )
            val itemEntities = draft.items.map {
                PurchaseOrderItemEntity(
                    poId = draft.editingPoId,
                    productName = it.productName,
                    supplierId = it.supplierId,
                    supplierName = it.supplierName,
                    colour = it.colour,
                    size = it.size,
                    quantity = it.quantity,
                    unit = it.unit,
                    unitPrice = it.unitPrice
                )
            }
            val savedId = repository.savePurchaseOrder(orderEntity, itemEntities)
            _draftOrder.update { it.copy(editingPoId = savedId) }
            if (!silent) {
                val statusHint = if (OrderStockStatus.normalize(draft.stockStatus) == OrderStockStatus.PENDING) {
                    "Saved as Pending — tap Received when goods arrive to add to Stock"
                } else {
                    "Purchase Order ${orderEntity.poNumber} updated"
                }
                emitMessage(statusHint)
            }
            if (openPadAfterSave) {
                _officialPadMode.value = OfficialPadMode.PURCHASE_ORDER
                _activeScreen.value = AppScreen.OFFICIAL_PAD
            }
        }
    }

    fun loadOrderForEditing(orderWithItems: PurchaseOrderWithItems, goToPad: Boolean = false) {
        val order = orderWithItems.order
        _editingItem.value = null
        _draftOrder.value = DraftPurchaseOrderState(
            editingPoId = order.id,
            poNumber = order.poNumber,
            orderDateMillis = order.orderDateMillis,
            deliveryDateText = order.deliveryDateText,
            paymentTerm = PaymentTermOptions.normalize(order.paymentTerm).ifBlank { "Bank" },
            notes = order.notes,
            discountText = if (order.discountAmount > 0) order.discountAmount.toString() else "",
            vatPercentText = if (order.vatPercent > 0) order.vatPercent.toString() else "",
            stockStatus = OrderStockStatus.normalize(order.stockStatus),
            receivedAtMillis = order.receivedAtMillis,
            items = orderWithItems.items.map { item ->
                DraftPoItem(
                    productName = item.productName,
                    supplierId = item.supplierId,
                    supplierName = item.supplierName,
                    colour = item.colour,
                    size = item.size,
                    quantity = item.quantity,
                    unit = item.unit,
                    unitPrice = item.unitPrice
                )
            }
        )
        if (goToPad) {
            _officialPadMode.value = OfficialPadMode.PURCHASE_ORDER
            _activeScreen.value = AppScreen.OFFICIAL_PAD
        } else {
            _activeScreen.value = AppScreen.WORKSPACE
        }
    }

    fun openScannedSummaryOnOfficialPad(summary: DecodedPoSummary) {
        _editingItem.value = null
        _draftOrder.value = summary.toDraftState()
        _officialPadMode.value = OfficialPadMode.PURCHASE_ORDER
        _activeScreen.value = AppScreen.OFFICIAL_PAD
    }

    fun deleteSavedOrder(poId: Long) {
        viewModelScope.launch {
            repository.deletePurchaseOrder(poId)
            if (_draftOrder.value.editingPoId == poId) {
                _draftOrder.update { it.copy(editingPoId = 0L) }
            }
            emitMessage("Purchase order deleted")
        }
    }

    fun markOrderAsReceived(poId: Long) {
        viewModelScope.launch {
            val outcome = repository.receiveOrderIntoStock(poId)
            if (outcome == null) {
                emitMessage("Purchase order not found")
            } else if (!outcome.received) {
                emitMessage("PO #${outcome.poNumber} is already received in Stock")
            } else {
                if (_draftOrder.value.editingPoId == poId) {
                    _draftOrder.update {
                        it.copy(
                            stockStatus = OrderStockStatus.RECEIVED,
                            receivedAtMillis = System.currentTimeMillis()
                        )
                    }
                }
                emitMessage("PO #${outcome.poNumber} received — ${outcome.itemCount} item(s) added to Stock")
            }
        }
    }

    fun adjustWasteQty(stockItemId: Long, delta: Double, reason: String = "") {
        viewModelScope.launch {
            val nextWaste = repository.adjustWasteQty(stockItemId, delta, reason)
            if (nextWaste != null) {
                val action = if (delta >= 0) "added to" else "deducted from"
                emitMessage("Waste $action balance (now ${formatQtyShort(nextWaste)})")
            }
        }
    }

    fun addOrIncrementWasteItem(
        productName: String,
        supplierName: String,
        colour: String,
        size: String,
        unit: String,
        wasteDelta: Double,
        unitPrice: Double,
        reason: String
    ) {
        if (productName.isBlank() || wasteDelta <= 0.0) {
            emitMessage("Enter product name and a valid waste quantity")
            return
        }
        viewModelScope.launch {
            repository.addOrIncrementWasteItem(
                productName = productName,
                supplierName = supplierName,
                colour = colour,
                size = size,
                unit = unit,
                wasteDelta = wasteDelta,
                unitPrice = unitPrice,
                reason = reason
            )
            emitMessage("Added ${formatQtyShort(wasteDelta)} ${unit.ifBlank { "Pcs" }} to Waste Stock")
        }
    }

    fun saveProductStockDetails(item: StockItemEntity, note: String = "Product details updated") {
        if (item.productName.isBlank()) {
            emitMessage("Product name is required")
            return
        }
        viewModelScope.launch {
            repository.saveProductStockDetails(item, note)
            emitMessage("Saved stock details for '${item.productName.trim()}'")
        }
    }

    fun saveMultipleProductStockVariants(
        items: List<StockItemEntity>,
        note: String = "Multi colour/size stock added"
    ) {
        val valid = items.filter { it.productName.isNotBlank() }
        if (valid.isEmpty()) {
            emitMessage("Product name is required")
            return
        }
        viewModelScope.launch {
            val count = repository.saveMultipleProductStockVariants(valid, note)
            emitMessage("Saved $count colour/size variant(s) of '${valid.first().productName.trim()}' to Stock")
        }
    }

    fun deleteStockItem(stockItemId: Long) {
        viewModelScope.launch {
            repository.deleteStockItem(stockItemId)
            emitMessage("Product removed from stock")
        }
    }

    private fun formatQtyShort(v: Double): String {
        return QuantityUnitHelper.formatExact(v)
    }

    fun saveCompanyProfile(profile: CompanyProfileEntity) {
        viewModelScope.launch {
            repository.saveCompanyProfile(profile)
            emitMessage("Company details saved permanently")
        }
    }

    fun updateCompanyLogo(uri: Uri) {
        viewModelScope.launch {
            val savedPath = repository.saveCompanyLogoFromUri(uri)
            if (savedPath != null) {
                val updated = companyProfile.value.copy(logoPath = savedPath)
                repository.saveCompanyProfile(updated)
                emitMessage("Company logo updated for watermark & header")
            } else {
                emitMessage("Failed to import logo image")
            }
        }
    }

    fun removeCompanyLogo() {
        viewModelScope.launch {
            val current = companyProfile.value
            repository.removeSavedLogo(current.logoPath)
            repository.saveCompanyProfile(current.copy(logoPath = ""))
            emitMessage("Reset to default emblem")
        }
    }

    fun updateSignature(uri: Uri) {
        viewModelScope.launch {
            val savedPath = repository.saveCompanyAssetFromUri(uri, "auth_signature_")
            if (savedPath != null) {
                repository.saveCompanyProfile(companyProfile.value.copy(signaturePath = savedPath))
                emitMessage("Authorized signature saved permanently")
            } else {
                emitMessage("Failed to import signature image")
            }
        }
    }

    fun removeSignature() {
        viewModelScope.launch {
            val current = companyProfile.value
            repository.removeSavedAsset(current.signaturePath)
            repository.saveCompanyProfile(current.copy(signaturePath = ""))
            emitMessage("Authorized signature removed")
        }
    }

    fun updatePersonStamp(uri: Uri) {
        viewModelScope.launch {
            val savedPath = repository.saveCompanyAssetFromUri(uri, "person_stamp_")
            if (savedPath != null) {
                repository.saveCompanyProfile(companyProfile.value.copy(personStampPath = savedPath))
                emitMessage("Authorized person stamp saved permanently")
            } else {
                emitMessage("Failed to import authorized person stamp")
            }
        }
    }

    fun removePersonStamp() {
        viewModelScope.launch {
            val current = companyProfile.value
            repository.removeSavedAsset(current.personStampPath)
            repository.saveCompanyProfile(current.copy(personStampPath = ""))
            emitMessage("Authorized person stamp removed")
        }
    }

    fun updateOfficeStamp(uri: Uri) {
        viewModelScope.launch {
            val savedPath = repository.saveCompanyAssetFromUri(uri, "office_stamp_")
            if (savedPath != null) {
                repository.saveCompanyProfile(companyProfile.value.copy(officeStampPath = savedPath))
                emitMessage("Office stamp saved permanently")
            } else {
                emitMessage("Failed to import office stamp")
            }
        }
    }

    fun removeOfficeStamp() {
        viewModelScope.launch {
            val current = companyProfile.value
            repository.removeSavedAsset(current.officeStampPath)
            repository.saveCompanyProfile(current.copy(officeStampPath = ""))
            emitMessage("Office stamp removed")
        }
    }

    fun saveSupplier(supplier: SupplierEntity, onSaved: ((Long, String) -> Unit)? = null) {
        if (supplier.name.isBlank()) {
            emitMessage("Supplier name is required")
            return
        }
        viewModelScope.launch {
            val id = if (supplier.id == 0L) {
                val newId = repository.addSupplier(supplier)
                emitMessage("Supplier '${supplier.name}' saved permanently")
                newId
            } else {
                repository.updateSupplier(supplier)
                emitMessage("Supplier '${supplier.name}' updated")
                supplier.id
            }
            onSaved?.invoke(id, supplier.name.trim())
        }
    }

    fun deleteSupplier(id: Long) {
        viewModelScope.launch {
            repository.deleteSupplier(id)
            emitMessage("Supplier removed")
        }
    }

    fun emitMessage(msg: String) {
        viewModelScope.launch {
            _snackbarEvents.emit(msg)
        }
    }
}
