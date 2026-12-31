package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ShopProfile
import com.example.ui.components.PinLockScreen
import com.example.ui.screens.AddEditItemScreen
import com.example.ui.screens.AiDesignsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BillingScreen
import com.example.ui.screens.CategoryItemsScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DraftBillPreviewScreen
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.HistoryReportsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LowStockAlertsScreen
import com.example.ui.screens.ProductDetailsScreen
import com.example.ui.screens.SavedBillDetailScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShopSetupScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.screens.signOutFromCloud
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestGreenLight
import com.example.ui.theme.KrishnaFurnitureTheme
import com.example.util.AppLanguage
import com.example.util.ExportUtils
import com.example.util.LocalAppStrings
import com.example.util.configureAppCheck
import com.example.util.stringsFor
import com.example.viewmodel.ShopViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed interface AppOverlay {
    data object None : AppOverlay
    data class CategoryList(val categoryId: Long) : AppOverlay
    data class ProductDetail(val itemId: Long, val returnToCategoryId: Long? = null) : AppOverlay
    data class AddEditItem(val itemId: Long?, val categoryId: Long?) : AppOverlay
    data object DraftBillPreview : AppOverlay
    data class BillDetail(val billId: Long) : AppOverlay
    data object LowStockAlerts : AppOverlay
    data object GlobalSearch : AppOverlay
    data object Customers : AppOverlay
    data object Settings : AppOverlay
}

private enum class OnboardingStage { SPLASH, WELCOME, SETUP, DONE }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI or ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val isFirebaseReady = remember {
                runCatching { FirebaseApp.getApps(this@MainActivity).isNotEmpty() }.getOrDefault(false)
            }
            val auth = remember(isFirebaseReady) {
                if (isFirebaseReady) runCatching { Firebase.auth }.getOrNull() else null
            }
            var currentUser by remember(auth) { mutableStateOf(auth?.currentUser) }
            var splashDone by rememberSaveable { mutableStateOf(false) }
            var authLanguage by rememberSaveable { mutableStateOf(AppLanguage.HINDI.code) }

            DisposableEffect(auth) {
                if (auth == null) {
                    onDispose { }
                } else {
                    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                        currentUser = firebaseAuth.currentUser
                    }
                    auth.addAuthStateListener(listener)
                    onDispose { auth.removeAuthStateListener(listener) }
                }
            }

            if (!splashDone) {
                val lang = AppLanguage.fromCode(authLanguage)
                CompositionLocalProvider(LocalAppStrings provides stringsFor(lang)) {
                    KrishnaFurnitureTheme(isHindi = lang == AppLanguage.HINDI) {
                        SplashScreen(onFinished = { splashDone = true })
                    }
                }
            } else if (auth == null) {
                // Standalone APK without google-services.json: run cleanly in offline Room mode.
                val shopViewModel: ShopViewModel = viewModel()
                KrishnaFurnitureApp(
                    vm = shopViewModel,
                    userEmail = "",
                    isCloudConfigured = false,
                    onSignOut = {}
                )
            } else {
                val user = currentUser
                if (user == null) {
                    val lang = AppLanguage.fromCode(authLanguage)
                    CompositionLocalProvider(LocalAppStrings provides stringsFor(lang)) {
                        KrishnaFurnitureTheme(isHindi = lang == AppLanguage.HINDI) {
                            AuthScreen(
                                language = lang,
                                onLanguageChange = { authLanguage = it.code },
                                onSignedIn = { currentUser = auth.currentUser }
                            )
                        }
                    }
                } else {
                    val context = LocalContext.current
                    val scope = rememberCoroutineScope()
                    key(user.uid) {
                        val shopViewModel: ShopViewModel = viewModel(key = user.uid)
                        KrishnaFurnitureApp(
                            vm = shopViewModel,
                            userEmail = user.email.orEmpty(),
                            isCloudConfigured = true,
                            onSignOut = {
                                scope.launch {
                                    signOutFromCloud(context)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KrishnaFurnitureApp(
    vm: ShopViewModel,
    userEmail: String,
    isCloudConfigured: Boolean,
    onSignOut: () -> Unit
) {
    val shopProfile by vm.shopProfile.collectAsStateWithLifecycle()
    val shop = shopProfile ?: ShopProfile()
    val language = AppLanguage.fromCode(shop.languageCode)
    val strings = remember(language) { stringsFor(language) }
    val cloudSyncState by vm.cloudSyncState.collectAsStateWithLifecycle()
    val lastCloudSyncAt by vm.lastCloudSyncAt.collectAsStateWithLifecycle()

    val categories by vm.categories.collectAsStateWithLifecycle()
    val allItems by vm.allItems.collectAsStateWithLifecycle()
    val lowStockItems by vm.lowStockItems.collectAsStateWithLifecycle()
    val outOfStockItems by vm.outOfStockItems.collectAsStateWithLifecycle()
    val bills by vm.bills.collectAsStateWithLifecycle()
    val salesHistory by vm.salesHistory.collectAsStateWithLifecycle()
    val customers by vm.customers.collectAsStateWithLifecycle()
    val savedDesigns by vm.savedDesigns.collectAsStateWithLifecycle()
    val billingDraft by vm.billingDraft.collectAsStateWithLifecycle()
    val prefillItem by vm.prefillItem.collectAsStateWithLifecycle()
    val selectedPeriod by vm.selectedPeriod.collectAsStateWithLifecycle()
    val customRange by vm.customRange.collectAsStateWithLifecycle()
    val reportSummary by vm.reportSummary.collectAsStateWithLifecycle()
    val aiDiscoveryState by vm.aiDiscoveryState.collectAsStateWithLifecycle()
    val aiImageState by vm.aiImageState.collectAsStateWithLifecycle()
    val isUnlocked by vm.isUnlocked.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()

    var stage by remember {
        mutableStateOf(
            if (shopProfile?.isOnboardingDone == true) OnboardingStage.DONE
            else OnboardingStage.SPLASH
        )
    }
    var currentTab by rememberSaveable { mutableIntStateOf(0) }
    var overlay by remember { mutableStateOf<AppOverlay>(AppOverlay.None) }

    LaunchedEffect(shopProfile?.isOnboardingDone) {
        if (shopProfile?.isOnboardingDone == true && stage == OnboardingStage.SPLASH) {
            stage = OnboardingStage.DONE
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        vm.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    CompositionLocalProvider(LocalAppStrings provides strings) {
        KrishnaFurnitureTheme(isHindi = language == AppLanguage.HINDI) {
            when {
                stage == OnboardingStage.SPLASH -> {
                    LaunchedEffect(shopProfile) {
                        if (shopProfile != null) {
                            stage = if (shopProfile?.isOnboardingDone == true) {
                                OnboardingStage.DONE
                            } else {
                                OnboardingStage.WELCOME
                            }
                        }
                    }
                    SplashScreen(
                        onFinished = {
                            stage = if (shopProfile?.isOnboardingDone == true) {
                                OnboardingStage.DONE
                            } else {
                                OnboardingStage.WELCOME
                            }
                        }
                    )
                }

                stage == OnboardingStage.WELCOME -> {
                    WelcomeScreen(
                        language = language,
                        onLanguageChange = { vm.setLanguage(it) },
                        onGetStarted = { stage = OnboardingStage.SETUP }
                    )
                }

                stage == OnboardingStage.SETUP -> {
                    ShopSetupScreen(
                        initialProfile = shop,
                        onSave = { updated ->
                            vm.completeOnboarding(updated) {
                                stage = OnboardingStage.DONE
                            }
                        }
                    )
                }

                !isUnlocked -> {
                    PinLockScreen(
                        shopName = shop.shopName,
                        onVerifyPin = { vm.unlockWithPin(it) }
                    )
                }

                else -> {
                    // Overlay full-screen routes
                    when (val active = overlay) {
                        is AppOverlay.CategoryList -> {
                            val cat = categories.firstOrNull { it.id == active.categoryId }
                            if (cat != null) {
                                val catItems = remember(allItems, cat.id) { allItems.filter { it.categoryId == cat.id } }
                                CategoryItemsScreen(
                                    category = cat,
                                    items = catItems,
                                    onBack = { overlay = AppOverlay.None },
                                    onItemClick = { overlay = AppOverlay.ProductDetail(it.id, returnToCategoryId = cat.id) },
                                    onAddItemInCategory = { overlay = AppOverlay.AddEditItem(null, cat.id) }
                                )
                            } else {
                                OverlayLoadingOrMissing(
                                    isLoading = categories.isEmpty(),
                                    notFoundMessage = if (language == AppLanguage.HINDI) "कैटेगरी नहीं मिली" else "Category not found",
                                    backLabel = strings.back,
                                    onBack = { overlay = AppOverlay.None }
                                )
                            }
                        }

                        is AppOverlay.ProductDetail -> {
                            val backTarget = active.returnToCategoryId?.let { AppOverlay.CategoryList(it) } ?: AppOverlay.None
                            val initialItem = remember(active.itemId) { allItems.firstOrNull { it.id == active.itemId } }
                            val item by vm.observeItem(active.itemId).collectAsStateWithLifecycle(initialValue = initialItem)
                            val images by vm.observeItemImages(active.itemId).collectAsStateWithLifecycle(emptyList())
                            val movements by vm.observeItemMovements(active.itemId).collectAsStateWithLifecycle(emptyList())
                            val found = item
                            if (found != null) {
                                val catName = categories.firstOrNull { it.id == found.categoryId }?.let {
                                    if (language == AppLanguage.HINDI) "${it.nameHi} (${it.nameEn})" else it.nameEn
                                } ?: "Furniture"
                                ProductDetailsScreen(
                                    item = found,
                                    categoryName = catName,
                                    images = images,
                                    movements = movements,
                                    onBack = { overlay = backTarget },
                                    onEdit = { overlay = AppOverlay.AddEditItem(found.id, found.categoryId) },
                                    onSellItem = {
                                        vm.startBillWithItem(found)
                                        overlay = AppOverlay.None
                                        currentTab = 3
                                    },
                                    onToggleFavorite = { vm.toggleItemFavorite(found) },
                                    onAdjustStock = { delta, reason -> vm.adjustStock(found.id, delta, reason) },
                                    onDelete = {
                                        vm.deleteItem(found.id) { overlay = backTarget }
                                    }
                                )
                            } else {
                                var timedOut by remember(active.itemId) { mutableStateOf(false) }
                                LaunchedEffect(active.itemId) {
                                    kotlinx.coroutines.delay(900)
                                    timedOut = true
                                }
                                OverlayLoadingOrMissing(
                                    isLoading = !timedOut,
                                    notFoundMessage = if (language == AppLanguage.HINDI) "मॉडल नहीं मिला" else "Model not found",
                                    backLabel = strings.back,
                                    onBack = { overlay = backTarget }
                                )
                            }
                        }

                        is AppOverlay.AddEditItem -> {
                            val editingItem = active.itemId?.let { id -> allItems.firstOrNull { it.id == id } }
                            AddEditItemScreen(
                                categories = categories,
                                editingItem = editingItem,
                                initialCategoryId = active.categoryId,
                                prefill = if (editingItem == null) prefillItem else null,
                                onBack = {
                                    vm.setPrefillFromDesign(null)
                                    overlay = AppOverlay.None
                                },
                                onSaveNew = { item, extraImages ->
                                    vm.saveNewItem(item, extraImages) { newId ->
                                        overlay = AppOverlay.ProductDetail(newId)
                                    }
                                },
                                onSaveEdit = { item, allImgs ->
                                    vm.updateItem(item, allImgs) {
                                        overlay = AppOverlay.ProductDetail(item.id)
                                    }
                                }
                            )
                        }

                        is AppOverlay.DraftBillPreview -> {
                            DraftBillPreviewScreen(
                                shop = shop,
                                draft = billingDraft,
                                onBack = { overlay = AppOverlay.None },
                                onConfirmAndSave = {
                                    vm.finalizeBill { billId ->
                                        overlay = AppOverlay.BillDetail(billId)
                                    }
                                }
                            )
                        }

                        is AppOverlay.BillDetail -> {
                            val initialBill = remember(active.billId) { bills.firstOrNull { it.id == active.billId } }
                            val bill by vm.observeBill(active.billId).collectAsStateWithLifecycle(initialValue = initialBill)
                            val bItems by vm.observeBillItems(active.billId).collectAsStateWithLifecycle(emptyList())
                            val bPayments by vm.observeBillPayments(active.billId).collectAsStateWithLifecycle(emptyList())
                            val found = bill
                            if (found != null) {
                                SavedBillDetailScreen(
                                    shop = shop,
                                    bill = found,
                                    items = bItems,
                                    payments = bPayments,
                                    onBack = { overlay = AppOverlay.None },
                                    onCollectPayment = { amt, mode -> vm.collectPayment(found.id, amt, mode) },
                                    onCancelBill = { reason -> vm.cancelBill(found.id, reason) }
                                )
                            } else {
                                var timedOut by remember(active.billId) { mutableStateOf(false) }
                                LaunchedEffect(active.billId) {
                                    kotlinx.coroutines.delay(900)
                                    timedOut = true
                                }
                                OverlayLoadingOrMissing(
                                    isLoading = !timedOut,
                                    notFoundMessage = if (language == AppLanguage.HINDI) "बिल नहीं मिला" else "Bill not found",
                                    backLabel = strings.back,
                                    onBack = { overlay = AppOverlay.None }
                                )
                            }
                        }

                        is AppOverlay.LowStockAlerts -> {
                            LowStockAlertsScreen(
                                lowItems = lowStockItems,
                                outItems = outOfStockItems,
                                onBack = { overlay = AppOverlay.None },
                                onItemClick = { overlay = AppOverlay.ProductDetail(it.id) }
                            )
                        }

                        is AppOverlay.GlobalSearch -> {
                            GlobalSearchScreen(
                                items = allItems,
                                categories = categories,
                                bills = bills,
                                onBack = { overlay = AppOverlay.None },
                                onItemClick = { overlay = AppOverlay.ProductDetail(it.id) },
                                onBillClick = { overlay = AppOverlay.BillDetail(it.id) }
                            )
                        }

                        is AppOverlay.Customers -> {
                            CustomersScreen(
                                customers = customers,
                                bills = bills,
                                onBack = { overlay = AppOverlay.None },
                                onOpenBill = { overlay = AppOverlay.BillDetail(it) }
                            )
                        }

                        is AppOverlay.Settings -> {
                            SettingsScreen(
                                shop = shop,
                                userEmail = userEmail,
                                isCloudConfigured = isCloudConfigured,
                                cloudSyncState = cloudSyncState,
                                lastCloudSyncAt = lastCloudSyncAt,
                                onBack = { overlay = AppOverlay.None },
                                onSaveProfile = { vm.updateShopProfile(it) },
                                onLockNow = {
                                    overlay = AppOverlay.None
                                    vm.lockApp()
                                },
                                onCloudBackupNow = { vm.syncNow() },
                                onCloudRestoreNow = { vm.restoreFromCloud() },
                                onSignOut = {
                                    overlay = AppOverlay.None
                                    onSignOut()
                                },
                                onExportBackup = { onReady -> vm.exportBackup(onReady) },
                                onImportBackup = { uri -> vm.importBackup(uri) }
                            )
                        }

                        AppOverlay.None -> {
                            Scaffold(
                                containerColor = MaterialTheme.colorScheme.background,
                                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                                snackbarHost = { SnackbarHost(snackbarHostState) },
                                floatingActionButton = {
                                    if (currentTab == 0) {
                                        ExtendedFloatingActionButton(
                                            onClick = { overlay = AppOverlay.AddEditItem(null, null) },
                                            containerColor = ForestGreen,
                                            contentColor = Color.White,
                                            icon = { Icon(Icons.Default.Add, contentDescription = null) },
                                            text = { Text(strings.addItem) },
                                            modifier = Modifier.testTag("home_add_item_fab")
                                        )
                                    }
                                },
                                bottomBar = {
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        tonalElevation = 4.dp,
                                        windowInsets = WindowInsets.navigationBars
                                    ) {
                                        val navColors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = ForestGreen,
                                            selectedTextColor = ForestGreen,
                                            indicatorColor = ForestGreenLight,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        NavigationBarItem(
                                            selected = currentTab == 0,
                                            onClick = { currentTab = 0 },
                                            icon = {
                                                Icon(
                                                    if (currentTab == 0) Icons.Filled.Storefront else Icons.Outlined.Storefront,
                                                    contentDescription = strings.navCatalog
                                                )
                                            },
                                            label = { Text(strings.navCatalog, maxLines = 1) },
                                            colors = navColors,
                                            modifier = Modifier.testTag("nav_catalog")
                                        )
                                        NavigationBarItem(
                                            selected = currentTab == 1,
                                            onClick = {
                                                currentTab = 1
                                                vm.refreshReport()
                                            },
                                            icon = {
                                                Icon(
                                                    if (currentTab == 1) Icons.Filled.History else Icons.Outlined.History,
                                                    contentDescription = strings.navHistory
                                                )
                                            },
                                            label = { Text(strings.navHistory, maxLines = 1) },
                                            colors = navColors,
                                            modifier = Modifier.testTag("nav_history")
                                        )
                                        NavigationBarItem(
                                            selected = currentTab == 2,
                                            onClick = {
                                                currentTab = 2
                                                vm.checkConnectivity()
                                            },
                                            icon = {
                                                Icon(
                                                    if (currentTab == 2) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome,
                                                    contentDescription = strings.navAiDesigns,
                                                    tint = if (currentTab == 2) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            },
                                            label = { Text(strings.navAiDesigns, maxLines = 1) },
                                            colors = navColors,
                                            modifier = Modifier.testTag("nav_ai_designs")
                                        )
                                        NavigationBarItem(
                                            selected = currentTab == 3,
                                            onClick = { currentTab = 3 },
                                            icon = {
                                                Icon(
                                                    if (currentTab == 3) Icons.Filled.ReceiptLong else Icons.Outlined.ReceiptLong,
                                                    contentDescription = strings.navBilling
                                                )
                                            },
                                            label = { Text(strings.navBilling, maxLines = 1) },
                                            colors = navColors,
                                            modifier = Modifier.testTag("nav_billing")
                                        )
                                    }
                                }
                            ) { innerPadding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                ) {
                                    Crossfade(targetState = currentTab, label = "main_tab_fade") { tab ->
                                        when (tab) {
                                            0 -> HomeScreen(
                                                shop = shop,
                                                categories = categories,
                                                items = allItems,
                                                lowStockCount = lowStockItems.size,
                                                outOfStockCount = outOfStockItems.size,
                                                isOnline = isOnline,
                                                onToggleLanguage = {
                                                    val next = if (language == AppLanguage.HINDI) AppLanguage.ENGLISH else AppLanguage.HINDI
                                                    vm.setLanguage(next)
                                                },
                                                onOpenSearch = { overlay = AppOverlay.GlobalSearch },
                                                onOpenAlerts = { overlay = AppOverlay.LowStockAlerts },
                                                onOpenSettings = { overlay = AppOverlay.Settings },
                                                onOpenCustomers = { overlay = AppOverlay.Customers },
                                                onOpenCategory = { overlay = AppOverlay.CategoryList(it.id) },
                                                onOpenItem = { overlay = AppOverlay.ProductDetail(it.id) },
                                                onToggleFavorite = { vm.toggleItemFavorite(it) },
                                                onAddItemClick = { overlay = AppOverlay.AddEditItem(null, null) },
                                                onQuickBillClick = { currentTab = 3 },
                                                onAddCategory = { en, hi, key -> vm.addCategory(en, hi, key) },
                                                onUpdateCategory = { vm.updateCategory(it) },
                                                onDeleteCategory = { vm.deleteCategory(it) },
                                                onNotify = { vm.notify(it) }
                                            )

                                            1 -> {
                                                val ctx = LocalContext.current
                                                val shareScope = rememberCoroutineScope()
                                                HistoryReportsScreen(
                                                    shop = shop,
                                                    salesHistory = salesHistory,
                                                    bills = bills,
                                                    selectedPeriod = selectedPeriod,
                                                    customRange = customRange,
                                                    reportSummary = reportSummary,
                                                    onSelectPeriod = { vm.selectReportPeriod(it) },
                                                    onSelectCustomRange = { s, e -> vm.setCustomReportRange(s, e) },
                                                    onOpenBill = { overlay = AppOverlay.BillDetail(it) },
                                                    onShareBillWhatsApp = { bill ->
                                                        shareScope.launch {
                                                            runCatching {
                                                                val billItems = withContext(Dispatchers.IO) {
                                                                    vm.getBillItemsOnce(bill.id)
                                                                }
                                                                val pdf = withContext(Dispatchers.IO) {
                                                                    ExportUtils.generateBillPdf(ctx, shop, bill, billItems)
                                                                }
                                                                ExportUtils.shareBillPdfDirectToWhatsApp(ctx, shop, bill, billItems, pdf)
                                                            }.onFailure { err ->
                                                                val msg = "Bill share error: ${err.localizedMessage ?: "Error"}"
                                                                Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
                                                                vm.notify(msg)
                                                            }
                                                        }
                                                    }
                                                )
                                            }

                                            2 -> AiDesignsScreen(
                                                savedDesigns = savedDesigns,
                                                discoveryState = aiDiscoveryState,
                                                imageState = aiImageState,
                                                isOnline = isOnline,
                                                onDiscover = { q, cat -> vm.discoverAiDesigns(q, cat) },
                                                onGenerateVisual = { vm.generateAiDesignVisual(it) },
                                                onClearImageState = { vm.clearAiImageState() },
                                                onSaveIdea = { vm.saveAiIdeaToCollection(it) },
                                                onToggleFavorite = { vm.toggleSavedDesignFavorite(it) },
                                                onAddToCatalog = { prefill ->
                                                    vm.setPrefillFromDesign(prefill)
                                                    overlay = AppOverlay.AddEditItem(null, null)
                                                }
                                            )

                                            3 -> BillingScreen(
                                                shop = shop,
                                                inventory = allItems,
                                                customers = customers,
                                                draft = billingDraft,
                                                onAddItemToCart = { vm.addItemToCart(it) },
                                                onUpdateQty = { id, q -> vm.updateCartLineQty(id, q) },
                                                onUpdatePrice = { id, p -> vm.updateCartLinePrice(id, p) },
                                                onUpdateDetails = { name, phone, disc, paid, mode, autoPaid ->
                                                    vm.updateBillingDetails(name, phone, disc, paid, mode, autoPaid)
                                                },
                                                onClearDraft = { vm.clearBillingDraft() },
                                                onPreviewBill = { overlay = AppOverlay.DraftBillPreview }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverlayLoadingOrMissing(
    isLoading: Boolean,
    notFoundMessage: String,
    backLabel: String,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(color = ForestGreen)
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = notFoundMessage,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Button(onClick = onBack) {
                    Text(backLabel)
                }
            }
        }
    }
}
