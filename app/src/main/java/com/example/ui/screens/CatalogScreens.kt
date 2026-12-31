package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BillEntity
import com.example.data.CategoryEntity
import com.example.data.FurnitureItemEntity
import com.example.data.ItemImageEntity
import com.example.data.StockMovementEntity
import com.example.data.StockStatus
import com.example.data.stockStatus
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FurnitureImage
import com.example.ui.components.ShowroomChip
import com.example.ui.components.StockStatusPill
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestGreenLight
import com.example.ui.theme.SoftGoldWash
import com.example.ui.theme.StockAvailableGreen
import com.example.ui.theme.StockLowAmber
import com.example.ui.theme.StockLowBg
import com.example.ui.theme.StockOutBg
import com.example.ui.theme.StockOutRed
import com.example.util.AppLanguage
import com.example.util.ExportUtils
import com.example.util.Formatters
import com.example.util.LocalAppStrings
import com.example.viewmodel.PrefillItemDraft

private enum class ItemSortOption { LATEST, PRICE_LOW, PRICE_HIGH, STOCK, NAME }
private enum class StockFilterOption { ALL, IN_STOCK, LOW, OUT }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryItemsScreen(
    category: CategoryEntity,
    items: List<FurnitureItemEntity>,
    onBack: () -> Unit,
    onItemClick: (FurnitureItemEntity) -> Unit,
    onAddItemInCategory: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val isHindi = strings.language == AppLanguage.HINDI

    var sort by remember { mutableStateOf(ItemSortOption.LATEST) }
    var filter by remember { mutableStateOf(StockFilterOption.ALL) }
    var query by remember { mutableStateOf("") }

    val filtered = remember(items, sort, filter, query) {
        items
            .filter {
                val matchesQuery = query.isBlank() ||
                    it.name.contains(query, true) ||
                    it.modelCode.contains(query, true) ||
                    it.color.contains(query, true)
                val matchesStock = when (filter) {
                    StockFilterOption.ALL -> true
                    StockFilterOption.IN_STOCK -> it.stockStatus() == StockStatus.IN_STOCK
                    StockFilterOption.LOW -> it.stockStatus() == StockStatus.LOW_STOCK
                    StockFilterOption.OUT -> it.stockStatus() == StockStatus.OUT_OF_STOCK
                }
                matchesQuery && matchesStock
            }
            .let { list ->
                when (sort) {
                    ItemSortOption.LATEST -> list.sortedByDescending { it.createdAt }
                    ItemSortOption.PRICE_LOW -> list.sortedBy { it.sellingPrice }
                    ItemSortOption.PRICE_HIGH -> list.sortedByDescending { it.sellingPrice }
                    ItemSortOption.STOCK -> list.sortedByDescending { it.availableQty }
                    ItemSortOption.NAME -> list.sortedBy { it.name.lowercase() }
                }
            }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (isHindi) category.nameHi else category.nameEn,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${items.size} ${strings.items} · ${items.sumOf { it.availableQty }} ${strings.pieces}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddItemInCategory,
                containerColor = ForestGreen,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(strings.addItem) },
                modifier = Modifier.testTag("category_add_item_fab")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings.search) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )

            // Stock Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { ShowroomChip(strings.all, filter == StockFilterOption.ALL, { filter = StockFilterOption.ALL }) }
                item { ShowroomChip(strings.inStock, filter == StockFilterOption.IN_STOCK, { filter = StockFilterOption.IN_STOCK }) }
                item { ShowroomChip(strings.lowStock, filter == StockFilterOption.LOW, { filter = StockFilterOption.LOW }) }
                item { ShowroomChip(strings.outOfStock, filter == StockFilterOption.OUT, { filter = StockFilterOption.OUT }) }
            }

            // Sort Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { ShowroomChip(strings.sortLatest, sort == ItemSortOption.LATEST, { sort = ItemSortOption.LATEST }) }
                item { ShowroomChip(strings.sortPriceLow, sort == ItemSortOption.PRICE_LOW, { sort = ItemSortOption.PRICE_LOW }) }
                item { ShowroomChip(strings.sortPriceHigh, sort == ItemSortOption.PRICE_HIGH, { sort = ItemSortOption.PRICE_HIGH }) }
                item { ShowroomChip(strings.sortStock, sort == ItemSortOption.STOCK, { sort = ItemSortOption.STOCK }) }
                item { ShowroomChip(strings.sortName, sort == ItemSortOption.NAME, { sort = ItemSortOption.NAME }) }
            }

            if (filtered.isEmpty()) {
                EmptyStateView(
                    title = "No items found",
                    subtitle = "Tap + ${strings.addItem} to add furniture to this category.",
                    actionLabel = strings.addItem,
                    onAction = onAddItemInCategory,
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        FurnitureItemRowCard(item = item, onClick = { onItemClick(item) })
                    }
                }
            }
        }
    }
}

@Composable
fun FurnitureItemRowCard(
    item: FurnitureItemEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("item_card_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FurnitureImage(
                uri = item.primaryImageUri,
                contentDescription = item.name,
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(
                        item.modelCode.takeIf { it.isNotBlank() },
                        item.qualityMaterial.takeIf { it.isNotBlank() }
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = Formatters.formatRupee(item.sellingPrice),
                        style = MaterialTheme.typography.titleLarge,
                        color = ForestGreen,
                        fontWeight = FontWeight.Bold
                    )
                    StockStatusPill(status = item.stockStatus(), quantity = item.availableQty)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailsScreen(
    item: FurnitureItemEntity,
    categoryName: String,
    images: List<ItemImageEntity>,
    movements: List<StockMovementEntity>,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onSellItem: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAdjustStock: (Int, String) -> Unit,
    onDelete: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val gallery = remember(item, images) {
        (listOf(item.primaryImageUri) + images.map { it.imageUri }).distinct().ifEmpty { listOf("res:img_hero_showroom") }
    }
    val pagerState = rememberPagerState(pageCount = { gallery.size })

    var showStockDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                modifier = Modifier.navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showStockDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("details_add_stock_btn")
                    ) {
                        Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.addStock, maxLines = 1)
                    }
                    Button(
                        onClick = onSellItem,
                        enabled = item.availableQty > 0,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(50.dp)
                            .testTag("details_sell_btn")
                    ) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.sellItem, maxLines = 1)
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Gallery Header
            item {
                Box(modifier = Modifier.fillMaxWidth().height(310.dp)) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        FurnitureImage(
                            uri = gallery[page],
                            contentDescription = item.name,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Overlay top buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            onClick = onBack,
                            color = Color.White.copy(alpha = 0.9f),
                            shape = CircleShape
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.back,
                                tint = ForestGreen,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                onClick = onToggleFavorite,
                                color = Color.White.copy(alpha = 0.9f),
                                shape = CircleShape
                            ) {
                                Icon(
                                    imageVector = if (item.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "Favorite",
                                    tint = if (item.isFavorite) StockOutRed else ForestGreen,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                            Surface(
                                onClick = onEdit,
                                color = Color.White.copy(alpha = 0.9f),
                                shape = CircleShape
                            ) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = strings.edit,
                                    tint = ForestGreen,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                            Surface(
                                onClick = { showDeleteDialog = true },
                                color = Color.White.copy(alpha = 0.9f),
                                shape = CircleShape
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = strings.delete,
                                    tint = StockOutRed,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }

                    if (gallery.size > 1) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            repeat(gallery.size) { idx ->
                                Box(
                                    modifier = Modifier
                                        .size(if (pagerState.currentPage == idx) 10.dp else 7.dp)
                                        .clip(CircleShape)
                                        .background(if (pagerState.currentPage == idx) AntiqueGold else Color.White.copy(alpha = 0.7f))
                                )
                            }
                        }
                    }
                }
            }

            // Core Details Card
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(color = SoftGoldWash, shape = RoundedCornerShape(50)) {
                            Text(
                                text = categoryName,
                                style = MaterialTheme.typography.labelMedium,
                                color = ForestGreen,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                        StockStatusPill(status = item.stockStatus(), quantity = item.availableQty)
                    }

                    Text(text = item.name, style = MaterialTheme.typography.headlineMedium)

                    Text(
                        text = Formatters.formatRupee(item.sellingPrice),
                        style = MaterialTheme.typography.displaySmall,
                        color = ForestGreen
                    )

                    // Private owner purchase cost card
                    Surface(
                        color = SoftGoldWash,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = strings.purchasePriceOwner,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = Formatters.formatRupee(item.purchasePrice),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Margin / Unit",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val margin = item.sellingPrice - item.purchasePrice
                                Text(
                                    text = Formatters.formatRupee(margin),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (margin >= 0) StockAvailableGreen else StockOutRed,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Specifications Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Specifications", style = MaterialTheme.typography.titleMedium, color = ForestGreen)
                        SpecRow(strings.modelCodeLabel, item.modelCode)
                        if (item.qualityMaterial.isNotBlank()) SpecRow(strings.materialQuality, item.qualityMaterial)
                        if (item.color.isNotBlank()) SpecRow(strings.colorLabel, item.color)
                        if (item.dimensions.isNotBlank()) SpecRow(strings.dimensionsLabel, item.dimensions)
                        if (item.brand.isNotBlank()) SpecRow(strings.brandLabel, item.brand)
                        if (item.supplier.isNotBlank()) SpecRow(strings.supplierLabel, item.supplier)
                        SpecRow(strings.minStockAlert, "${item.minStockAlert} ${strings.pieces}")
                        if (item.description.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(strings.descriptionLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(item.description, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            // Stock Movement Log
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.stockMovements, style = MaterialTheme.typography.titleMedium, color = ForestGreen)
                    if (movements.isEmpty()) {
                        Text("No stock changes yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        movements.take(10).forEach { mv ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = if (mv.deltaQty >= 0) ForestGreenLight else StockOutBg,
                                        shape = CircleShape,
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = if (mv.deltaQty >= 0) "+${mv.deltaQty}" else "${mv.deltaQty}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (mv.deltaQty >= 0) StockAvailableGreen else StockOutRed,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(mv.reason, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text(
                                            "${Formatters.formatDateTime(mv.createdAt)} · ${mv.previousQty} → ${mv.newQty}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Delete Action so user can easily remove the model while scrolling details
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    OutlinedButton(
                        onClick = { showDeleteDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, StockOutRed.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StockOutRed),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("details_bottom_delete_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = strings.delete,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (strings.language == AppLanguage.HINDI) "${strings.delete} (यह मॉडल हटाएं)" else "${strings.delete} This Model",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    if (showStockDialog) {
        AddStockDialog(
            currentQty = item.availableQty,
            itemName = item.name,
            onDismiss = { showStockDialog = false },
            onApply = { delta, reason ->
                onAdjustStock(delta, reason)
                showStockDialog = false
            }
        )
    }

    if (showDeleteDialog) {
        ConfirmActionDialog(
            title = strings.deleteItemConfirmTitle,
            body = strings.deleteItemConfirmBody,
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            isDestructive = true,
            onConfirm = onDelete,
            onDismiss = { showDeleteDialog = false }
        )
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AddStockDialog(
    currentQty: Int,
    itemName: String,
    onDismiss: () -> Unit,
    onApply: (Int, String) -> Unit
) {
    val strings = LocalAppStrings.current
    var qtyText by remember { mutableStateOf("5") }
    var isAdd by remember { mutableStateOf(true) }
    var reason by remember { mutableStateOf("New purchase received") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.addStock} — $itemName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Current Stock: $currentQty ${strings.pieces}", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShowroomChip("+ Add", isAdd, { isAdd = true; reason = "New purchase received" }, Modifier.weight(1f))
                    ShowroomChip("- Reduce", !isAdd, { isAdd = false; reason = "Damaged / Adjustment" }, Modifier.weight(1f))
                }
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter { c -> c.isDigit() } },
                    label = { Text("Quantity") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qty = qtyText.toIntOrNull() ?: 0
                    if (qty > 0) {
                        val delta = if (isAdd) qty else -qty
                        onApply(delta, reason.ifBlank { if (isAdd) "Stock Added" else "Stock Reduced" })
                    }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditItemScreen(
    categories: List<CategoryEntity>,
    editingItem: FurnitureItemEntity?,
    initialCategoryId: Long?,
    prefill: PrefillItemDraft?,
    onBack: () -> Unit,
    onSaveNew: (FurnitureItemEntity, List<String>) -> Unit,
    onSaveEdit: (FurnitureItemEntity, List<String>) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val isHindi = strings.language == AppLanguage.HINDI

    val matchedPrefillCatId = remember(prefill, categories) {
        if (prefill != null && prefill.categoryName.isNotBlank()) {
            categories.firstOrNull {
                prefill.categoryName.contains(it.nameEn, true) || it.nameEn.contains(prefill.categoryName, true)
            }?.id
        } else null
    }

    var selectedCatId by remember(editingItem, initialCategoryId, matchedPrefillCatId, categories) {
        mutableStateOf(
            editingItem?.categoryId
                ?: initialCategoryId
                ?: matchedPrefillCatId
                ?: categories.firstOrNull()?.id
                ?: 1L
        )
    }
    var catMenuExpanded by remember { mutableStateOf(false) }

    var name by remember { mutableStateOf(editingItem?.name ?: prefill?.name.orEmpty()) }
    var modelCode by remember { mutableStateOf(editingItem?.modelCode.orEmpty()) }
    var qty by remember { mutableStateOf(editingItem?.availableQty?.toString() ?: "") }
    var purchasePrice by remember { mutableStateOf(editingItem?.purchasePrice?.takeIf { it > 0 }?.toInt()?.toString() ?: "") }
    var sellingPrice by remember { mutableStateOf(editingItem?.sellingPrice?.takeIf { it > 0 }?.toInt()?.toString() ?: "") }
    var minSellingPrice by remember { mutableStateOf(editingItem?.minSellingPrice?.takeIf { it > 0 }?.toInt()?.toString() ?: "") }
    var material by remember { mutableStateOf(editingItem?.qualityMaterial ?: prefill?.material.orEmpty()) }
    var color by remember { mutableStateOf(editingItem?.color ?: prefill?.color.orEmpty()) }
    var dimensions by remember { mutableStateOf(editingItem?.dimensions ?: prefill?.dimensions.orEmpty()) }
    var brand by remember { mutableStateOf(editingItem?.brand.orEmpty()) }
    var supplier by remember { mutableStateOf(editingItem?.supplier.orEmpty()) }
    var description by remember { mutableStateOf(editingItem?.description ?: prefill?.description.orEmpty()) }
    var minStockAlert by remember { mutableStateOf((editingItem?.minStockAlert ?: 2).toString()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val pickedImages = remember {
        mutableStateListOf<String>().apply {
            when {
                editingItem != null -> add(editingItem.primaryImageUri)
                prefill != null -> add(prefill.imageUri)
            }
        }
    }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(5)
    ) { uris: List<Uri> ->
        uris.forEach { uri ->
            ExportUtils.saveImageUriLocally(context, uri)?.let { path ->
                pickedImages.add(path)
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            ExportUtils.saveBitmapLocally(context, bitmap, "furniture")?.let { path ->
                pickedImages.add(path)
            }
        }
    }

    val currentCategory = categories.firstOrNull { it.id == selectedCatId }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                title = {
                    Text(if (editingItem == null) strings.addItem else strings.edit)
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Prefill notice from AI Design
            if (prefill != null && editingItem == null) {
                Surface(
                    color = SoftGoldWash,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.aiNoPriceNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = ForestGreen,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Photos row
            Text("Photos (Camera / Gallery)", style = MaterialTheme.typography.titleSmall, color = ForestGreen)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Surface(
                        onClick = {
                            multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        color = ForestGreenLight,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(84.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = strings.addPhotoGallery, tint = ForestGreen)
                            Text("Gallery", style = MaterialTheme.typography.labelSmall, color = ForestGreen)
                        }
                    }
                }
                item {
                    Surface(
                        onClick = { cameraLauncher.launch(null) },
                        color = SoftGoldWash,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(84.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = strings.addPhotoCamera, tint = ForestGreen)
                            Text("Camera", style = MaterialTheme.typography.labelSmall, color = ForestGreen)
                        }
                    }
                }
                items(pickedImages) { uri ->
                    Box(modifier = Modifier.size(84.dp)) {
                        FurnitureImage(
                            uri = uri,
                            contentDescription = "Selected photo",
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
                        )
                        Surface(
                            onClick = { pickedImages.remove(uri) },
                            color = Color.Black.copy(alpha = 0.65f),
                            shape = CircleShape,
                            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(22.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.padding(3.dp))
                        }
                    }
                }
            }

            // Category Dropdown
            ExposedDropdownMenuBox(
                expanded = catMenuExpanded,
                onExpandedChange = { catMenuExpanded = it }
            ) {
                OutlinedTextField(
                    value = currentCategory?.let { if (isHindi) "${it.nameHi} (${it.nameEn})" else it.nameEn }.orEmpty(),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.categoryLabel) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catMenuExpanded) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = catMenuExpanded,
                    onDismissRequest = { catMenuExpanded = false }
                ) {
                    categories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(if (isHindi) "${cat.nameHi} (${cat.nameEn})" else cat.nameEn) },
                            onClick = {
                                selectedCatId = cat.id
                                catMenuExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; errorMsg = null },
                label = { Text("${strings.itemNameLabel} *") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("item_name_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = modelCode,
                    onValueChange = { modelCode = it },
                    label = { Text(strings.modelCodeLabel) },
                    placeholder = { Text("Auto ID") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = qty,
                    onValueChange = { qty = it.filter { c -> c.isDigit() } },
                    label = { Text("${strings.availableQty} *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("item_qty_input")
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = purchasePrice,
                    onValueChange = { purchasePrice = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Purchase ₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("item_purchase_input")
                )
                OutlinedTextField(
                    value = sellingPrice,
                    onValueChange = { sellingPrice = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Selling ₹ *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("item_selling_input")
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = minSellingPrice,
                    onValueChange = { minSellingPrice = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Min Rate ₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = minStockAlert,
                    onValueChange = { minStockAlert = it.filter { c -> c.isDigit() } },
                    label = { Text(strings.minStockAlert) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = material,
                onValueChange = { material = it },
                label = { Text(strings.materialQuality) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = color,
                    onValueChange = { color = it },
                    label = { Text(strings.colorLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dimensions,
                    onValueChange = { dimensions = it },
                    label = { Text(strings.dimensionsLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text(strings.brandLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = supplier,
                    onValueChange = { supplier = it },
                    label = { Text(strings.supplierLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(strings.descriptionLabel) },
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg != null) {
                Text(errorMsg.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(6.dp))

            Button(
                onClick = {
                    val sellVal = Formatters.parseDoubleOrNull(sellingPrice)
                    if (name.isBlank()) {
                        errorMsg = "Please enter furniture name"
                        return@Button
                    }
                    if (sellVal == null || sellVal <= 0.0) {
                        errorMsg = "Please enter a valid selling price"
                        return@Button
                    }
                    val primaryUri = pickedImages.firstOrNull()
                        ?: currentCategory?.imageKey
                        ?: "res:img_hero_showroom"
                    val extra = pickedImages.drop(1)
                    val built = FurnitureItemEntity(
                        id = editingItem?.id ?: 0L,
                        categoryId = selectedCatId,
                        name = name.trim(),
                        modelCode = modelCode.trim(),
                        qualityMaterial = material.trim(),
                        color = color.trim(),
                        dimensions = dimensions.trim(),
                        brand = brand.trim(),
                        supplier = supplier.trim(),
                        description = description.trim(),
                        availableQty = qty.toIntOrNull() ?: 0,
                        purchasePrice = Formatters.parseDoubleOrNull(purchasePrice) ?: 0.0,
                        sellingPrice = sellVal,
                        minSellingPrice = Formatters.parseDoubleOrNull(minSellingPrice) ?: 0.0,
                        minStockAlert = minStockAlert.toIntOrNull() ?: 2,
                        primaryImageUri = primaryUri,
                        isFavorite = editingItem?.isFavorite ?: false,
                        createdAt = editingItem?.createdAt ?: System.currentTimeMillis()
                    )
                    if (editingItem == null) {
                        onSaveNew(built, extra)
                    } else {
                        onSaveEdit(built, pickedImages.ifEmpty { listOf(primaryUri) })
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("item_save_button")
            ) {
                Text(strings.save, style = MaterialTheme.typography.titleMedium)
            }

            Spacer(Modifier.height(28.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LowStockAlertsScreen(
    lowItems: List<FurnitureItemEntity>,
    outItems: List<FurnitureItemEntity>,
    onBack: () -> Unit,
    onItemClick: (FurnitureItemEntity) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                title = { Text("${strings.lowStock} & ${strings.outOfStock}") }
            )
        }
    ) { innerPadding ->
        if (lowItems.isEmpty() && outItems.isEmpty()) {
            EmptyStateView(
                title = "All stock levels healthy!",
                subtitle = "No low-stock or out-of-stock alerts right now.",
                modifier = Modifier.fillMaxSize().padding(innerPadding)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (outItems.isNotEmpty()) {
                    item {
                        Text(
                            "${strings.outOfStock} (${outItems.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = StockOutRed
                        )
                    }
                    items(outItems, key = { "out_${it.id}" }) { item ->
                        FurnitureItemRowCard(item = item, onClick = { onItemClick(item) })
                    }
                }
                if (lowItems.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${strings.lowStock} (${lowItems.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = StockLowAmber
                        )
                    }
                    items(lowItems, key = { "low_${it.id}" }) { item ->
                        FurnitureItemRowCard(item = item, onClick = { onItemClick(item) })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchScreen(
    items: List<FurnitureItemEntity>,
    categories: List<CategoryEntity>,
    bills: List<BillEntity>,
    onBack: () -> Unit,
    onItemClick: (FurnitureItemEntity) -> Unit,
    onBillClick: (BillEntity) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    val catMap = remember(categories) { categories.associateBy { it.id } }

    val matchingItems = remember(items, query, catMap) {
        if (query.isBlank()) items.take(8)
        else items.filter { it ->
            val cat = catMap[it.categoryId]
            it.name.contains(query, true) ||
                it.modelCode.contains(query, true) ||
                it.color.contains(query, true) ||
                it.qualityMaterial.contains(query, true) ||
                (cat?.nameEn?.contains(query, true) == true) ||
                (cat?.nameHi?.contains(query, true) == true)
        }
    }
    val matchingBills = remember(bills, query) {
        if (query.isBlank()) emptyList()
        else bills.filter {
            it.billNumber.contains(query, true) ||
                it.customerName.contains(query, true) ||
                it.customerPhone.contains(query, true)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(strings.searchPlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    modifier = Modifier.weight(1f).padding(end = 8.dp).testTag("global_search_input")
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (matchingItems.isNotEmpty()) {
                item {
                    Text("${strings.items} (${matchingItems.size})", style = MaterialTheme.typography.titleMedium, color = ForestGreen)
                }
                items(matchingItems, key = { "si_${it.id}" }) { item ->
                    FurnitureItemRowCard(item = item, onClick = { onItemClick(item) })
                }
            }
            if (matchingBills.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Text("${strings.billsHistory} (${matchingBills.size})", style = MaterialTheme.typography.titleMedium, color = ForestGreen)
                }
                items(matchingBills, key = { "sb_${it.id}" }) { bill ->
                    Surface(
                        onClick = { onBillClick(bill) },
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(bill.customerName, style = MaterialTheme.typography.titleSmall)
                                Text("${bill.billNumber} · ${bill.customerPhone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(Formatters.formatRupee(bill.totalAmount), style = MaterialTheme.typography.titleMedium, color = ForestGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            if (matchingItems.isEmpty() && matchingBills.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.Search,
                        title = "No matching records",
                        subtitle = "Try searching by name, model code, colour, customer, or bill number."
                    )
                }
            }
        }
    }
}
