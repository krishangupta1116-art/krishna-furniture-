package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiDesignIdea
import com.example.data.AiDesignRepository
import com.example.data.AppDatabase
import com.example.data.BillEntity
import com.example.data.BillItemEntity
import com.example.data.CartLine
import com.example.data.CategoryEntity
import com.example.data.CloudSyncRepository
import com.example.data.CloudSyncState
import com.example.data.CustomerEntity
import com.example.data.FurnitureItemEntity
import com.example.data.FurnitureRepository
import com.example.data.ItemImageEntity
import com.example.data.PaymentEntity
import com.example.data.ReportSummary
import com.example.data.SaleHistoryRow
import com.example.data.SavedDesignEntity
import com.example.data.ShopProfile
import com.example.data.StockMovementEntity
import com.example.data.StockStatus
import com.example.data.stockStatus
import com.example.util.AppLanguage
import com.example.util.ExportUtils
import com.example.util.Formatters
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar

private const val TAG = "ShopViewModel"

sealed interface AiDiscoveryState {
    data object Idle : AiDiscoveryState
    data object Loading : AiDiscoveryState
    data class Success(val ideas: List<AiDesignIdea>, val queryUsed: String) : AiDiscoveryState
    data class Error(val message: String) : AiDiscoveryState
}

sealed interface AiImageState {
    data object Idle : AiImageState
    data object Loading : AiImageState
    data class Success(val bitmap: Bitmap, val localPath: String, val title: String) : AiImageState
    data class Error(val message: String) : AiImageState
}

enum class ReportPeriod(val days: Int?) {
    MONTH_1(30),
    MONTH_3(90),
    MONTH_6(180),
    MONTH_12(365),
    CUSTOM(null)
}

data class BillingDraft(
    val lines: List<CartLine> = emptyList(),
    val customerName: String = "",
    val customerPhone: String = "",
    val discountAmount: Double = 0.0,
    val paidAmount: Double? = null, // null means auto = grandTotal
    val paymentMode: String = "Cash" // Cash, UPI, Card, Credit
) {
    val subtotal: Double get() = lines.sumOf { it.lineTotal }
    fun grandTotal(gstPercent: Double, enableGst: Boolean): Double {
        val afterDiscount = (subtotal - discountAmount).coerceAtLeast(0.0)
        val gst = if (enableGst) afterDiscount * (gstPercent / 100.0) else 0.0
        return afterDiscount + gst
    }
    fun gstAmount(gstPercent: Double, enableGst: Boolean): Double {
        val afterDiscount = (subtotal - discountAmount).coerceAtLeast(0.0)
        return if (enableGst) afterDiscount * (gstPercent / 100.0) else 0.0
    }
}

data class PrefillItemDraft(
    val name: String = "",
    val categoryName: String = "",
    val material: String = "",
    val color: String = "",
    val dimensions: String = "",
    val description: String = "",
    val imageUri: String = "res:img_hero_showroom"
)

class ShopViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getInstance(application).furnitureDao()
    val repository = FurnitureRepository(dao)
    private val aiRepository = AiDesignRepository()
    private val isFirebaseReady: Boolean = runCatching {
        FirebaseApp.getApps(application).isNotEmpty()
    }.getOrDefault(false)
    private val cloudSync: CloudSyncRepository? = if (isFirebaseReady) {
        runCatching { CloudSyncRepository(application, dao) }.getOrNull()
    } else {
        null
    }
    private var cloudBackupJob: Job? = null

    private fun currentUid(): String? = if (isFirebaseReady) {
        runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
    } else {
        null
    }

    val shopProfile: StateFlow<ShopProfile?> = repository.shopProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val categories: StateFlow<List<CategoryEntity>> = repository.categories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allItems: StateFlow<List<FurnitureItemEntity>> = repository.allItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lowStockItems: StateFlow<List<FurnitureItemEntity>> = allItems
        .map { list -> list.filter { it.stockStatus() == StockStatus.LOW_STOCK } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val outOfStockItems: StateFlow<List<FurnitureItemEntity>> = allItems
        .map { list -> list.filter { it.stockStatus() == StockStatus.OUT_OF_STOCK } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bills: StateFlow<List<BillEntity>> = repository.bills
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val salesHistory: StateFlow<List<SaleHistoryRow>> = repository.salesHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customers: StateFlow<List<CustomerEntity>> = repository.customers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedDesigns: StateFlow<List<SavedDesignEntity>> = repository.savedDesigns
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isUnlocked = MutableStateFlow(true)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _isOnline = MutableStateFlow(Formatters.isOnline(application))
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>()
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    private val _billingDraft = MutableStateFlow(BillingDraft())
    val billingDraft: StateFlow<BillingDraft> = _billingDraft.asStateFlow()

    private val _prefillItem = MutableStateFlow<PrefillItemDraft?>(null)
    val prefillItem: StateFlow<PrefillItemDraft?> = _prefillItem.asStateFlow()

    private val _selectedPeriod = MutableStateFlow(ReportPeriod.MONTH_3)
    val selectedPeriod: StateFlow<ReportPeriod> = _selectedPeriod.asStateFlow()

    private val _customRange = MutableStateFlow(defaultCustomRange())
    val customRange: StateFlow<Pair<Long, Long>> = _customRange.asStateFlow()

    private val _reportSummary = MutableStateFlow(ReportSummary())
    val reportSummary: StateFlow<ReportSummary> = _reportSummary.asStateFlow()

    private val _aiDiscoveryState = MutableStateFlow<AiDiscoveryState>(AiDiscoveryState.Idle)
    val aiDiscoveryState: StateFlow<AiDiscoveryState> = _aiDiscoveryState.asStateFlow()

    private val _aiImageState = MutableStateFlow<AiImageState>(AiImageState.Idle)
    val aiImageState: StateFlow<AiImageState> = _aiImageState.asStateFlow()

    private val _hasCheckedInitialLock = MutableStateFlow(false)

    private val _cloudSyncState = MutableStateFlow<CloudSyncState>(CloudSyncState.Idle)
    val cloudSyncState: StateFlow<CloudSyncState> = _cloudSyncState.asStateFlow()

    private val _lastCloudSyncAt = MutableStateFlow<Long?>(null)
    val lastCloudSyncAt: StateFlow<Long?> = _lastCloudSyncAt.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            refreshReport()
            val uid = currentUid()
            val sync = cloudSync
            if (uid != null && sync != null && Formatters.isOnline(application)) {
                val localProfile = dao.getShopProfileOnce()
                if (localProfile?.isOnboardingDone != true) {
                    val hasCloud = sync.hasCloudProfile().getOrDefault(false)
                    if (hasCloud) {
                        sync.restoreAllFromCloud().onSuccess { msg ->
                            refreshReport()
                            _lastCloudSyncAt.value = System.currentTimeMillis()
                            notify(msg)
                        }
                    }
                }
            }
        }
        val initialUid = currentUid()
        val initialSync = cloudSync
        if (initialUid != null && initialSync != null) {
            viewModelScope.launch {
                initialSync.observeCloudLastUpdated(initialUid).collect { ts ->
                    if (ts != null) _lastCloudSyncAt.value = ts
                }
            }
        }
        viewModelScope.launch {
            shopProfile.collect { profile ->
                if (profile != null && !_hasCheckedInitialLock.value) {
                    _hasCheckedInitialLock.value = true
                    if (profile.pinEnabled && profile.pinCode.length == 4) {
                        _isUnlocked.value = false
                    }
                }
            }
        }
        viewModelScope.launch {
            bills.collect { refreshReport() }
        }
    }

    private fun scheduleCloudBackup() {
        val sync = cloudSync ?: return
        if (currentUid() == null) return
        cloudBackupJob?.cancel()
        cloudBackupJob = viewModelScope.launch {
            delay(1200)
            if (currentUid() == null || !Formatters.isOnline(getApplication())) return@launch
            sync.backupAllToCloud().onSuccess {
                _lastCloudSyncAt.value = System.currentTimeMillis()
            }
        }
    }

    fun syncNow() {
        checkConnectivity()
        val sync = cloudSync
        if (sync == null) {
            notify("Cloud backup unavailable in this offline build. Use local JSON backup below.")
            return
        }
        if (currentUid() == null) {
            notify("Please sign in with Google first.")
            return
        }
        viewModelScope.launch {
            _cloudSyncState.value = CloudSyncState.Syncing
            sync.backupAllToCloud()
                .onSuccess { msg ->
                    val now = System.currentTimeMillis()
                    _lastCloudSyncAt.value = now
                    _cloudSyncState.value = CloudSyncState.Success(msg, now)
                    notify(msg)
                }
                .onFailure { err ->
                    val msg = err.message ?: "Cloud backup failed."
                    _cloudSyncState.value = CloudSyncState.Error(msg)
                    notify(msg)
                }
        }
    }

    fun restoreFromCloud() {
        checkConnectivity()
        val sync = cloudSync
        if (sync == null) {
            notify("Cloud restore unavailable in this offline build. Use local JSON restore below.")
            return
        }
        if (currentUid() == null) {
            notify("Please sign in with Google first.")
            return
        }
        viewModelScope.launch {
            _cloudSyncState.value = CloudSyncState.Syncing
            sync.restoreAllFromCloud()
                .onSuccess { msg ->
                    val now = System.currentTimeMillis()
                    _lastCloudSyncAt.value = now
                    _cloudSyncState.value = CloudSyncState.Success(msg, now)
                    refreshReport()
                    notify(msg)
                }
                .onFailure { err ->
                    val msg = err.message ?: "Cloud restore failed."
                    _cloudSyncState.value = CloudSyncState.Error(msg)
                    notify(msg)
                }
        }
    }

    private fun defaultCustomRange(): Pair<Long, Long> {
        val end = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -30) }
        return cal.timeInMillis to end
    }

    fun checkConnectivity() {
        _isOnline.value = Formatters.isOnline(getApplication())
    }

    fun notify(message: String) {
        viewModelScope.launch { _snackbarEvents.emit(message) }
    }

    // --- Onboarding & Profile ---
    fun completeOnboarding(profile: ShopProfile, onDone: () -> Unit) {
        viewModelScope.launch {
            val saved = profile.copy(id = 1, isOnboardingDone = true)
            repository.saveShopProfile(saved)
            scheduleCloudBackup()
            onDone()
        }
    }

    fun updateShopProfile(profile: ShopProfile) {
        viewModelScope.launch {
            repository.saveShopProfile(profile)
            scheduleCloudBackup()
            notify("Settings saved")
        }
    }

    fun setLanguage(language: AppLanguage) {
        val current = shopProfile.value ?: ShopProfile()
        viewModelScope.launch {
            repository.saveShopProfile(current.copy(languageCode = language.code))
            scheduleCloudBackup()
        }
    }

    fun unlockWithPin(entered: String): Boolean {
        val actual = shopProfile.value?.pinCode.orEmpty()
        val ok = entered == actual
        if (ok) _isUnlocked.value = true
        return ok
    }

    fun lockApp() {
        if (shopProfile.value?.pinEnabled == true) {
            _isUnlocked.value = false
        }
    }

    // --- Categories ---
    fun addCategory(nameEn: String, nameHi: String, imageKey: String) {
        viewModelScope.launch {
            repository.addCategory(nameEn, nameHi, imageKey)
            scheduleCloudBackup()
            notify("Category added")
        }
    }

    fun updateCategory(category: CategoryEntity) {
        viewModelScope.launch {
            repository.updateCategory(category)
            scheduleCloudBackup()
            notify("Category updated")
        }
    }

    fun deleteCategory(categoryId: Long) {
        viewModelScope.launch {
            repository.deleteCategory(categoryId)
            cloudSync?.deleteCloudDocument("categories", "cat_$categoryId")
            notify("Category deleted")
        }
    }

    // --- Items & Stock ---
    fun observeItem(id: Long): Flow<FurnitureItemEntity?> = repository.observeItemById(id)
    fun observeItemsByCategory(catId: Long): Flow<List<FurnitureItemEntity>> = repository.observeItemsByCategory(catId)
    fun observeItemImages(itemId: Long): Flow<List<ItemImageEntity>> = repository.observeImagesForItem(itemId)
    fun observeItemMovements(itemId: Long): Flow<List<StockMovementEntity>> = repository.observeStockMovementsForItem(itemId)

    fun saveNewItem(
        item: FurnitureItemEntity,
        extraImageUris: List<String>,
        onSaved: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val id = repository.addFurnitureItem(item, extraImageUris)
            _prefillItem.value = null
            scheduleCloudBackup()
            notify("Item added to inventory")
            onSaved(id)
        }
    }

    fun updateItem(item: FurnitureItemEntity, allImages: List<String>?, onSaved: () -> Unit) {
        viewModelScope.launch {
            repository.updateFurnitureItem(item, allImages)
            scheduleCloudBackup()
            notify("Item updated")
            onSaved()
        }
    }

    fun toggleItemFavorite(item: FurnitureItemEntity) {
        viewModelScope.launch {
            repository.toggleItemFavorite(item)
            scheduleCloudBackup()
        }
    }

    fun deleteItem(itemId: Long, onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteItem(itemId)
            cloudSync?.deleteCloudDocument("items", "item_$itemId")
            notify("Item deleted")
            onDeleted()
        }
    }

    fun adjustStock(itemId: Long, deltaQty: Int, reason: String) {
        viewModelScope.launch {
            runCatching {
                repository.adjustStock(itemId, deltaQty, reason)
            }.onSuccess {
                scheduleCloudBackup()
                notify("Stock updated")
            }.onFailure {
                notify(it.message ?: "Could not update stock")
            }
        }
    }

    fun setPrefillFromDesign(design: PrefillItemDraft?) {
        _prefillItem.value = design
    }

    // --- Billing Draft & Atomic Save ---
    fun startBillWithItem(item: FurnitureItemEntity) {
        if (item.availableQty <= 0) {
            notify("Out of stock: ${item.name}")
            return
        }
        val catName = categories.value.firstOrNull { it.id == item.categoryId }?.nameEn.orEmpty()
        _billingDraft.value = BillingDraft(
            lines = listOf(CartLine(item, catName, 1, item.sellingPrice))
        )
    }

    fun addItemToCart(item: FurnitureItemEntity) {
        if (item.availableQty <= 0) {
            notify("Out of stock: ${item.name}")
            return
        }
        val current = _billingDraft.value
        val existingIdx = current.lines.indexOfFirst { it.item.id == item.id }
        val updatedLines = if (existingIdx >= 0) {
            val line = current.lines[existingIdx]
            if (line.quantity >= item.availableQty) {
                notify("Only ${item.availableQty} pcs available")
                return
            }
            current.lines.toMutableList().apply {
                this[existingIdx] = line.copy(quantity = line.quantity + 1)
            }
        } else {
            val catName = categories.value.firstOrNull { it.id == item.categoryId }?.nameEn.orEmpty()
            current.lines + CartLine(item, catName, 1, item.sellingPrice)
        }
        _billingDraft.value = current.copy(lines = updatedLines)
    }

    fun updateCartLineQty(itemId: Long, newQty: Int) {
        val current = _billingDraft.value
        val line = current.lines.firstOrNull { it.item.id == itemId } ?: return
        if (newQty <= 0) {
            _billingDraft.value = current.copy(lines = current.lines.filterNot { it.item.id == itemId })
            return
        }
        if (newQty > line.item.availableQty) {
            notify("Only ${line.item.availableQty} pcs available")
            return
        }
        _billingDraft.value = current.copy(
            lines = current.lines.map { if (it.item.id == itemId) it.copy(quantity = newQty) else it }
        )
    }

    fun updateCartLinePrice(itemId: Long, newPrice: Double) {
        val current = _billingDraft.value
        _billingDraft.value = current.copy(
            lines = current.lines.map {
                if (it.item.id == itemId) it.copy(customUnitPrice = newPrice.coerceAtLeast(0.0)) else it
            }
        )
    }

    fun updateBillingDetails(
        customerName: String? = null,
        customerPhone: String? = null,
        discountAmount: Double? = null,
        paidAmount: Double? = null,
        paymentMode: String? = null,
        useAutoPaid: Boolean = false
    ) {
        val cur = _billingDraft.value
        _billingDraft.value = cur.copy(
            customerName = customerName ?: cur.customerName,
            customerPhone = customerPhone ?: cur.customerPhone,
            discountAmount = (discountAmount ?: cur.discountAmount).coerceAtLeast(0.0),
            paidAmount = if (useAutoPaid) null else (paidAmount ?: cur.paidAmount),
            paymentMode = paymentMode ?: cur.paymentMode
        )
    }

    fun clearBillingDraft() {
        _billingDraft.value = BillingDraft()
    }

    fun finalizeBill(onCreated: (Long) -> Unit) {
        val draft = _billingDraft.value
        val profile = shopProfile.value ?: ShopProfile()
        if (draft.lines.isEmpty()) {
            notify("Select at least one item")
            return
        }
        val gstAmt = draft.gstAmount(profile.defaultGstPercent, profile.enableGst)
        val total = draft.grandTotal(profile.defaultGstPercent, profile.enableGst)
        val paid = if (draft.paymentMode == "Credit" && draft.paidAmount == null) {
            0.0
        } else {
            (draft.paidAmount ?: total).coerceIn(0.0, total)
        }

        viewModelScope.launch {
            runCatching {
                repository.createBill(
                    customerName = draft.customerName,
                    customerPhone = draft.customerPhone,
                    cartLines = draft.lines,
                    discountAmount = draft.discountAmount,
                    gstAmount = gstAmt,
                    paidAmount = paid,
                    paymentMode = draft.paymentMode
                )
            }.onSuccess { billId ->
                _billingDraft.value = BillingDraft()
                refreshReport()
                scheduleCloudBackup()
                notify("Bill saved & stock updated!")
                onCreated(billId)
            }.onFailure { err ->
                notify(err.message ?: "Failed to save bill")
            }
        }
    }

    // --- Bills, Returns, Payments ---
    fun observeBill(billId: Long): Flow<BillEntity?> = repository.observeBillById(billId)
    fun observeBillItems(billId: Long): Flow<List<BillItemEntity>> = repository.observeBillItems(billId)
    fun observeBillPayments(billId: Long): Flow<List<PaymentEntity>> = repository.observePaymentsForBill(billId)
    suspend fun getBillItemsOnce(billId: Long): List<BillItemEntity> = repository.getBillWithItems(billId).second

    fun cancelBill(billId: Long, reason: String) {
        viewModelScope.launch {
            repository.cancelBill(billId, reason)
            refreshReport()
            scheduleCloudBackup()
            notify("Bill cancelled & stock restored")
        }
    }

    fun collectPayment(billId: Long, amount: Double, mode: String) {
        viewModelScope.launch {
            repository.collectPayment(billId, amount, mode)
            refreshReport()
            scheduleCloudBackup()
            notify("Payment recorded")
        }
    }

    // --- Reports ---
    fun selectReportPeriod(period: ReportPeriod) {
        _selectedPeriod.value = period
        refreshReport()
    }

    fun setCustomReportRange(startMillis: Long, endMillis: Long) {
        _customRange.value = startMillis to endMillis
        _selectedPeriod.value = ReportPeriod.CUSTOM
        refreshReport()
    }

    fun refreshReport() {
        viewModelScope.launch {
            val (start, end) = when (val p = _selectedPeriod.value) {
                ReportPeriod.CUSTOM -> _customRange.value
                else -> {
                    val now = System.currentTimeMillis()
                    val days = p.days ?: 90
                    (now - days.toLong() * 86_400_000L) to now
                }
            }
            _reportSummary.value = repository.computeReport(start, end)
        }
    }

    // --- AI Furniture Design Discovery (Real Firebase AI Logic) ---
    fun discoverAiDesigns(query: String, category: String) {
        checkConnectivity()
        viewModelScope.launch {
            _aiDiscoveryState.value = AiDiscoveryState.Loading
            try {
                val ideas = aiRepository.discoverDesigns(query, category)
                _aiDiscoveryState.value = AiDiscoveryState.Success(
                    ideas = ideas,
                    queryUsed = query.ifBlank { category }
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI discovery timed out", e)
                _aiDiscoveryState.value = AiDiscoveryState.Error("Request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI design discovery failed", e)
                _aiDiscoveryState.value = AiDiscoveryState.Error(
                    e.localizedMessage ?: "Unable to fetch AI designs right now."
                )
            }
        }
    }

    fun generateAiDesignVisual(idea: AiDesignIdea) {
        checkConnectivity()
        viewModelScope.launch {
            _aiImageState.value = AiImageState.Loading
            try {
                val bitmap = aiRepository.generateConceptImage(
                    title = idea.title,
                    style = idea.style,
                    material = idea.materialNote
                )
                val savedPath = ExportUtils.saveBitmapLocally(getApplication(), bitmap, "ai_design").orEmpty()
                if (savedPath.isNotBlank()) {
                    repository.saveDesign(
                        SavedDesignEntity(
                            title = idea.title,
                            categoryTag = idea.categoryTag,
                            style = idea.style,
                            materialNote = idea.materialNote,
                            imageUri = savedPath,
                            sourceLabel = "AI Concept Visual",
                            isFavorite = false,
                            isAiGenerated = true,
                            aspectHeightRatio = 1.3f
                        )
                    )
                }
                _aiImageState.value = AiImageState.Success(bitmap, savedPath, idea.title)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI image gen timed out", e)
                _aiImageState.value = AiImageState.Error("Visual generation timed out after 60s.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI image gen failed", e)
                _aiImageState.value = AiImageState.Error(
                    e.localizedMessage ?: "Image generation unavailable (may require Blaze plan)."
                )
            }
        }
    }

    fun clearAiImageState() {
        _aiImageState.value = AiImageState.Idle
    }

    fun saveAiIdeaToCollection(idea: AiDesignIdea, markFavorite: Boolean = true) {
        viewModelScope.launch {
            repository.saveDesign(
                SavedDesignEntity(
                    title = idea.title,
                    categoryTag = idea.categoryTag,
                    style = idea.style,
                    materialNote = idea.materialNote,
                    imageUri = idea.localVisualKey,
                    sourceLabel = "AI Design Discovery",
                    isFavorite = markFavorite,
                    isAiGenerated = true,
                    aspectHeightRatio = idea.aspectHeightRatio
                )
            )
            notify("Saved to Designs collection")
            scheduleCloudBackup()
        }
    }

    fun toggleSavedDesignFavorite(design: SavedDesignEntity) {
        viewModelScope.launch {
            repository.toggleDesignFavorite(design)
            scheduleCloudBackup()
        }
    }

    fun deleteSavedDesign(id: Long) {
        viewModelScope.launch {
            repository.deleteSavedDesign(id)
            cloudSync?.deleteCloudDocument("saved_designs", "des_$id")
        }
    }

    // --- Backup & Restore ---
    fun exportBackup(onReady: (File) -> Unit) {
        viewModelScope.launch {
            runCatching {
                repository.exportBackupJson(getApplication())
            }.onSuccess { file ->
                notify("Backup file created")
                onReady(file)
            }.onFailure {
                notify("Backup failed: ${it.message}")
            }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            repository.restoreBackupJson(getApplication(), uri)
                .onSuccess { msg ->
                    refreshReport()
                    notify(msg)
                }
                .onFailure {
                    notify("Restore failed: ${it.message}")
                }
        }
    }
}
