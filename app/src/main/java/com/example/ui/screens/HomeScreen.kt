package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CategoryEntity
import com.example.data.FurnitureItemEntity
import com.example.data.ShopProfile
import com.example.data.StockStatus
import com.example.data.stockStatus
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.FurnitureImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.StockStatusPill
import com.example.ui.components.TopShopBar
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestGreenLight
import com.example.ui.theme.SoftGoldWash
import com.example.ui.theme.StockLowAmber
import com.example.ui.theme.StockLowBg
import com.example.ui.theme.StockOutBg
import com.example.ui.theme.StockOutRed
import com.example.ui.theme.WarmCream
import com.example.util.AppLanguage
import com.example.util.ExportUtils
import com.example.util.Formatters
import com.example.util.LocalAppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    shop: ShopProfile,
    categories: List<CategoryEntity>,
    items: List<FurnitureItemEntity>,
    lowStockCount: Int,
    outOfStockCount: Int,
    isOnline: Boolean,
    onToggleLanguage: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCustomers: () -> Unit,
    onOpenCategory: (CategoryEntity) -> Unit,
    onOpenItem: (FurnitureItemEntity) -> Unit,
    onToggleFavorite: (FurnitureItemEntity) -> Unit,
    onAddItemClick: () -> Unit,
    onQuickBillClick: () -> Unit,
    onAddCategory: (String, String, String) -> Unit,
    onUpdateCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (Long) -> Unit,
    onNotify: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isHindi = strings.language == AppLanguage.HINDI
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val totalPieces = remember(items) { items.sumOf { it.availableQty } }
    val recentlyAdded = remember(items) { items.sortedByDescending { it.createdAt }.take(8) }
    val itemsByCat = remember(items) { items.groupBy { it.categoryId } }

    var showCategoryDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var deletingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var actionCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var isSharingCatalog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopShopBar(
            shopName = shop.shopName,
            logoUri = shop.logoUri,
            lowStockCount = lowStockCount + outOfStockCount,
            language = strings.language,
            onSearchClick = onOpenSearch,
            onAlertsClick = onOpenAlerts,
            onSettingsClick = onOpenSettings,
            onToggleLanguage = onToggleLanguage
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Search bar pill
            item {
                Surface(
                    onClick = onOpenSearch,
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("home_search_bar")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = strings.searchPlaceholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (!isOnline) {
                            Surface(
                                color = SoftGoldWash,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = strings.offlineBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StockLowAmber,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Editorial Hero Banner + Live Stock KPIs
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Box(modifier = Modifier.height(198.dp)) {
                        FurnitureImage(
                            uri = "res:img_hero_showroom",
                            contentDescription = shop.shopName,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        0.0f to Color(0xFF0E261A).copy(alpha = 0.92f),
                                        0.55f to Color(0xFF183A29).copy(alpha = 0.72f),
                                        1.0f to Color.Transparent
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "${shop.address}, ${shop.city}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AntiqueGold,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "$totalPieces ${strings.pieces}",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = Color.White
                                )
                                Text(
                                    text = "${strings.totalStock} · ${items.size} ${strings.totalItems}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = WarmCream.copy(alpha = 0.9f)
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = onOpenAlerts,
                                    color = if (lowStockCount + outOfStockCount > 0) StockLowBg else ForestGreenLight,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Warning,
                                            contentDescription = null,
                                            tint = if (lowStockCount + outOfStockCount > 0) StockLowAmber else ForestGreen,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "$lowStockCount ${strings.lowStock} · $outOfStockCount ${strings.outOfStock}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (lowStockCount + outOfStockCount > 0) StockLowAmber else ForestGreen,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Actions Row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.Default.Add,
                        label = strings.addItem,
                        bgColor = ForestGreen,
                        contentColor = Color.White,
                        onClick = onAddItemClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_item_btn")
                    )
                    QuickActionTile(
                        icon = Icons.Default.ReceiptLong,
                        label = strings.newBill,
                        bgColor = SoftGoldWash,
                        contentColor = ForestGreen,
                        onClick = onQuickBillClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_bill_btn")
                    )
                    QuickActionTile(
                        icon = Icons.Default.Group,
                        label = strings.customers,
                        bgColor = MaterialTheme.colorScheme.surface,
                        contentColor = ForestGreen,
                        onClick = onOpenCustomers,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_customers_btn")
                    )
                }
            }

            // Recently Added Carousel
            if (recentlyAdded.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = strings.recentlyAdded,
                        subtitle = "${recentlyAdded.size} ${strings.items}"
                    )
                }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(recentlyAdded, key = { it.id }) { item ->
                            RecentlyAddedCard(
                                item = item,
                                onClick = { onOpenItem(item) },
                                onToggleFavorite = { onToggleFavorite(item) }
                            )
                        }
                    }
                }
            }

            // Vertical Categories Header
            item {
                SectionHeader(
                    title = strings.categoriesTitle,
                    subtitle = "${categories.size} ${strings.items}",
                    actionLabel = "+ ${strings.addCategory}",
                    onActionClick = {
                        editingCategory = null
                        showCategoryDialog = true
                    }
                )
            }

            // Vertical Furniture Category Cards with Photos & Stock Counts
            items(categories, key = { it.id }) { cat ->
                val catItems = itemsByCat[cat.id].orEmpty()
                val totalQty = catItems.sumOf { it.availableQty }
                val hasLow = catItems.any { it.stockStatus() != StockStatus.IN_STOCK }

                CategoryShowcaseCard(
                    category = cat,
                    isHindi = isHindi,
                    modelCount = catItems.size,
                    pieceCount = totalQty,
                    hasLowAlert = hasLow,
                    onClick = { onOpenCategory(cat) },
                    onLongClick = { actionCategory = cat },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }

    // Long-press / options sheet for any category: Edit, Share (customer-safe PDF), Delete
    actionCategory?.let { cat ->
        val catItems = itemsByCat[cat.id].orEmpty()
        val catLabel = if (isHindi) cat.nameHi else cat.nameEn
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { actionCategory = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FurnitureImage(
                        uri = cat.imageKey,
                        contentDescription = catLabel,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = catLabel,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${catItems.size} ${strings.items} · ${catItems.sumOf { it.availableQty }} ${strings.pieces}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                // 1. Edit Category
                CategorySheetActionRow(
                    icon = Icons.Default.Edit,
                    iconTint = ForestGreen,
                    iconBg = ForestGreenLight,
                    title = if (isHindi) "कैटेगरी एडिट करें" else "Edit Category",
                    subtitle = if (isHindi) "नाम या कवर फोटो बदलें" else "Change name or cover photo",
                    onClick = {
                        actionCategory = null
                        editingCategory = cat
                        showCategoryDialog = true
                    },
                    modifier = Modifier.testTag("category_sheet_edit_btn")
                )

                // 2. Delete Category (available for ALL categories)
                CategorySheetActionRow(
                    icon = Icons.Default.Delete,
                    iconTint = StockOutRed,
                    iconBg = StockOutBg,
                    title = if (isHindi) "कैटेगरी हटाएं" else "Delete Category",
                    subtitle = if (isHindi) "आइटम सुरक्षित रहेंगे, केवल कैटेगरी हटेगी" else "Items stay safe; only this category is removed",
                    titleColor = StockOutRed,
                    onClick = {
                        actionCategory = null
                        deletingCategory = cat
                    },
                    modifier = Modifier.testTag("category_sheet_delete_btn")
                )

                // 3. Share Customer-Safe Catalog PDF (ONLY photos + selling price)
                CategorySheetActionRow(
                    icon = Icons.Default.Share,
                    iconTint = ForestGreen,
                    iconBg = SoftGoldWash,
                    title = if (isHindi) "कस्टमर को शेयर करें (PDF)" else "Share with Customer (PDF)",
                    subtitle = if (isHindi) {
                        "केवल फोटो व कीमत — नाम, डिस्क्रिप्शन, खरीद रेट, मिनिमम रेट व स्टॉक छिपा रहेगा"
                    } else {
                        "Photos & selling prices only — hides name, description, cost, min rate & stock"
                    },
                    leadingBadgeIcon = Icons.Default.Lock,
                    onClick = {
                        val itemsSnapshot = catItems.toList()
                        val shopSnapshot = shop
                        val labelSnapshot = catLabel
                        val hindiSnapshot = isHindi
                        actionCategory = null
                        if (itemsSnapshot.isEmpty()) {
                            val msg = if (hindiSnapshot) {
                                "इस कैटेगरी में कोई मॉडल नहीं है — पहले मॉडल जोड़ें"
                            } else {
                                "No items in this category to share"
                            }
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            onNotify(msg)
                        } else if (!isSharingCatalog) {
                            isSharingCatalog = true
                            scope.launch {
                                try {
                                    // Let ModalBottomSheet finish dismissing before opening chooser
                                    delay(180)
                                    val pdfFile = withContext(Dispatchers.IO) {
                                        ExportUtils.generateCustomerCategoryCatalogPdf(
                                            context = context,
                                            shop = shopSnapshot,
                                            categoryTitle = labelSnapshot,
                                            items = itemsSnapshot,
                                            isHindi = hindiSnapshot
                                        )
                                    }
                                    isSharingCatalog = false
                                    ExportUtils.shareFile(
                                        context = context,
                                        file = pdfFile,
                                        mimeType = "application/pdf",
                                        title = if (hindiSnapshot) "$labelSnapshot कैटलॉग" else "$labelSnapshot Catalog"
                                    )
                                } catch (err: Throwable) {
                                    isSharingCatalog = false
                                    val msg = if (hindiSnapshot) {
                                        "PDF शेयर करने में समस्या: ${err.localizedMessage ?: "Error"}"
                                    } else {
                                        "Failed to share catalog PDF: ${err.localizedMessage ?: "Error"}"
                                    }
                                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                    onNotify(msg)
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("category_sheet_share_btn")
                )
            }
        }
    }

    if (isSharingCatalog) {
        AlertDialog(
            onDismissRequest = {},
            confirmButton = {},
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(vertical = 6.dp)
                ) {
                    CircularProgressIndicator(color = ForestGreen, modifier = Modifier.size(28.dp))
                    Text(
                        text = if (isHindi) "कस्टमर कैटलॉग PDF तैयार हो रही है..." else "Preparing customer catalog PDF...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        )
    }

    if (showCategoryDialog) {
        CategoryFormDialog(
            initial = editingCategory,
            onDismiss = { showCategoryDialog = false },
            onSave = { nameEn, nameHi, imageKey ->
                val cur = editingCategory
                if (cur == null) {
                    onAddCategory(nameEn, nameHi, imageKey)
                } else {
                    onUpdateCategory(cur.copy(nameEn = nameEn, nameHi = nameHi, imageKey = imageKey))
                }
                showCategoryDialog = false
            }
        )
    }

    deletingCategory?.let { cat ->
        ConfirmActionDialog(
            title = "${strings.delete} ${if (isHindi) cat.nameHi else cat.nameEn}?",
            body = if (isHindi) {
                "इस कैटेगरी के आइटम डिलीट नहीं होंगे, केवल कैटेगरी हटेगी।"
            } else {
                "Items inside this category will not be deleted, only the category will be removed."
            },
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            isDestructive = true,
            onConfirm = { onDeleteCategory(cat.id) },
            onDismiss = { deletingCategory = null }
        )
    }
}

@Composable
private fun CategorySheetActionRow(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    leadingBadgeIcon: ImageVector? = null
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = iconBg,
                shape = CircleShape,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = titleColor
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (leadingBadgeIcon != null) {
                        Icon(
                            imageVector = leadingBadgeIcon,
                            contentDescription = null,
                            tint = ForestGreen,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    bgColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = bgColor,
        shape = RoundedCornerShape(18.dp),
        border = if (bgColor == MaterialTheme.colorScheme.surface) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
        modifier = modifier.height(74.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RecentlyAddedCard(
    item: FurnitureItemEntity,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .width(172.dp)
            .testTag("recent_item_${item.id}")
    ) {
        Column {
            Box(modifier = Modifier.height(132.dp).fillMaxWidth()) {
                FurnitureImage(
                    uri = item.primaryImageUri,
                    contentDescription = item.name,
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.88f),
                        shape = CircleShape,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (item.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (item.isFavorite) StockOutRed else ForestGreen,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = Formatters.formatRupee(item.sellingPrice),
                    style = MaterialTheme.typography.titleMedium,
                    color = ForestGreen,
                    fontWeight = FontWeight.Bold
                )
                StockStatusPill(status = item.stockStatus(), quantity = item.availableQty)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CategoryShowcaseCard(
    category: CategoryEntity,
    isHindi: Boolean,
    modelCount: Int,
    pieceCount: Int,
    hasLowAlert: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
            .testTag("category_card_${category.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FurnitureImage(
                uri = category.imageKey,
                contentDescription = category.nameEn,
                modifier = Modifier
                    .size(width = 86.dp, height = 76.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = if (isHindi) category.nameHi else category.nameEn,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isHindi) category.nameEn else category.nameHi,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = ForestGreenLight,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "$modelCount ${strings.items} · $pieceCount ${strings.pieces}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ForestGreen,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (hasLowAlert) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(StockLowAmber)
                        )
                    }
                }
            }
            IconButton(
                onClick = onLongClick,
                modifier = Modifier.testTag("category_more_${category.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = if (isHindi) "विकल्प खोलें" else "Category options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun CategoryFormDialog(
    initial: CategoryEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    var nameEn by remember(initial) { mutableStateOf(initial?.nameEn.orEmpty()) }
    var nameHi by remember(initial) { mutableStateOf(initial?.nameHi.orEmpty()) }
    var selectedImage by remember(initial) { mutableStateOf(initial?.imageKey ?: "res:img_hero_showroom") }

    val presets = listOf(
        "res:img_cat_almirah" to "Almirah",
        "res:img_cat_sofa" to "Sofa",
        "res:img_cat_bed" to "Bed",
        "res:img_hero_showroom" to "Showroom"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.addCategory else "${strings.edit} Category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = nameEn,
                    onValueChange = { nameEn = it },
                    label = { Text("English Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nameHi,
                    onValueChange = { nameHi = it },
                    label = { Text("हिंदी नाम") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Cover Photo", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEach { (key, label) ->
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedImage = key }
                                .background(if (selectedImage == key) ForestGreen else Color.Transparent)
                                .padding(if (selectedImage == key) 3.dp else 0.dp)
                        ) {
                            FurnitureImage(
                                uri = key,
                                contentDescription = label,
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp))
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (nameEn.isNotBlank()) onSave(nameEn.trim(), nameHi.trim().ifBlank { nameEn.trim() }, selectedImage)
                },
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
