package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.BillEntity
import com.example.data.CategoryReportEntry
import com.example.data.ReportSummary
import com.example.data.SaleHistoryRow
import com.example.data.ShopProfile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FurnitureImage
import com.example.ui.components.ShowroomChip
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestGreenLight
import com.example.ui.theme.SoftGoldWash
import com.example.ui.theme.StockAvailableBg
import com.example.ui.theme.StockAvailableGreen
import com.example.ui.theme.StockLowAmber
import com.example.ui.theme.StockLowBg
import com.example.ui.theme.StockOutBg
import com.example.ui.theme.StockOutRed
import com.example.util.ExportUtils
import com.example.util.Formatters
import com.example.util.LocalAppStrings
import com.example.viewmodel.ReportPeriod

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryReportsScreen(
    shop: ShopProfile,
    salesHistory: List<SaleHistoryRow>,
    bills: List<BillEntity>,
    selectedPeriod: ReportPeriod,
    customRange: Pair<Long, Long>,
    reportSummary: ReportSummary,
    onSelectPeriod: (ReportPeriod) -> Unit,
    onSelectCustomRange: (Long, Long) -> Unit,
    onOpenBill: (Long) -> Unit,
    onShareBillWhatsApp: (BillEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    val tabs = listOf(strings.salesHistory, strings.billsHistory, strings.reports)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text(strings.navHistory, style = MaterialTheme.typography.headlineMedium, color = ForestGreen)
            Text(shop.shopName, style = MaterialTheme.typography.labelSmall, color = AntiqueGold)
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = ForestGreen,
            indicator = { tabPositions ->
                SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = ForestGreen
                )
            }
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = {
                        Text(
                            title,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }

        if (selectedTab == 0 || selectedTab == 1) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(strings.search) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }

        when (selectedTab) {
            0 -> SalesHistoryTab(salesHistory, search, onOpenBill)
            1 -> BillsHistoryTab(bills, search, onOpenBill, onShareBillWhatsApp)
            2 -> ReportsTab(
                shop = shop,
                selectedPeriod = selectedPeriod,
                customRange = customRange,
                summary = reportSummary,
                onSelectPeriod = onSelectPeriod,
                onOpenCustomDatePicker = { showDatePicker = true }
            )
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = customRange.first,
            initialSelectedEndDateMillis = customRange.second
        )
        Dialog(onDismissRequest = { showDatePicker = false }) {
            Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(12.dp)) {
                    DateRangePicker(
                        state = pickerState,
                        modifier = Modifier.height(420.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showDatePicker = false }) { Text(strings.cancel) }
                        Button(
                            onClick = {
                                val s = pickerState.selectedStartDateMillis
                                val e = pickerState.selectedEndDateMillis
                                if (s != null && e != null) {
                                    onSelectCustomRange(s, e + 86_399_999L)
                                }
                                showDatePicker = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                        ) { Text(strings.confirm) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SalesHistoryTab(
    rows: List<SaleHistoryRow>,
    query: String,
    onOpenBill: (Long) -> Unit
) {
    val strings = LocalAppStrings.current
    val filtered = remember(rows, query) {
        if (query.isBlank()) rows
        else rows.filter {
            it.itemName.contains(query, true) ||
                it.categoryName.contains(query, true) ||
                it.customerName.contains(query, true) ||
                it.billNumber.contains(query, true)
        }
    }

    if (filtered.isEmpty()) {
        EmptyStateView(
            icon = Icons.Default.ReceiptLong,
            title = "No sales recorded yet",
            subtitle = "Completed bills will appear here automatically."
        )
    } else {
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 100.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered, key = { it.billItemId }) { row ->
                Card(
                    onClick = { onOpenBill(row.billId) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FurnitureImage(
                            uri = row.imageUri,
                            contentDescription = row.itemName,
                            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(row.itemName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${row.categoryName} · ${row.quantity} ${strings.pieces}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${row.customerName} · ${row.billNumber}", style = MaterialTheme.typography.labelSmall, color = AntiqueGold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                Formatters.formatRupee(row.lineTotal),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (row.isCancelled) StockOutRed else ForestGreen,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (row.isCancelled) strings.cancelledBadge else Formatters.formatDate(row.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (row.isCancelled) StockOutRed else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BillsHistoryTab(
    bills: List<BillEntity>,
    query: String,
    onOpenBill: (Long) -> Unit,
    onShareBillWhatsApp: (BillEntity) -> Unit
) {
    val strings = LocalAppStrings.current
    val isHindi = strings.language == com.example.util.AppLanguage.HINDI
    val filtered = remember(bills, query) {
        if (query.isBlank()) bills
        else bills.filter {
            it.billNumber.contains(query, true) ||
                it.customerName.contains(query, true) ||
                it.customerPhone.contains(query, true)
        }
    }

    if (filtered.isEmpty()) {
        EmptyStateView(
            icon = Icons.Default.ReceiptLong,
            title = "No bills found",
            subtitle = "Search by customer name, mobile number, or bill number."
        )
    } else {
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 100.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered, key = { it.id }) { bill ->
                val (bg, fg) = when {
                    bill.isCancelled -> StockOutBg to StockOutRed
                    bill.remainingBalance <= 0.01 -> StockAvailableBg to StockAvailableGreen
                    else -> StockLowBg to StockLowAmber
                }
                Card(
                    onClick = { onOpenBill(bill.id) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(bill.customerName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${bill.billNumber} · ${Formatters.formatDate(bill.createdAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (bill.customerPhone.isNotBlank()) {
                                    Text(bill.customerPhone, style = MaterialTheme.typography.labelSmall, color = AntiqueGold)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    Formatters.formatRupee(bill.totalAmount),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ForestGreen,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(color = bg, shape = RoundedCornerShape(50)) {
                                    Text(
                                        text = if (bill.isCancelled) strings.cancelledBadge else "${bill.paymentMode} · ${bill.paymentStatus}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = fg,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                if (!bill.isCancelled && bill.remainingBalance > 0) {
                                    Text(
                                        "Due: ${Formatters.formatRupee(bill.remainingBalance)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StockOutRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (bill.customerPhone.isNotBlank()) {
                                    if (isHindi) "नंबर: ${bill.customerPhone}" else "To: ${bill.customerPhone}"
                                } else {
                                    if (isHindi) "मोबाइल नंबर सेव नहीं है" else "No phone saved"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = { onShareBillWhatsApp(bill) },
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF1F8E57),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .testTag("bill_whatsapp_share_${bill.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "WhatsApp",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isHindi) "WhatsApp भेजें" else "WhatsApp",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportsTab(
    shop: ShopProfile,
    selectedPeriod: ReportPeriod,
    customRange: Pair<Long, Long>,
    summary: ReportSummary,
    onSelectPeriod: (ReportPeriod) -> Unit,
    onOpenCustomDatePicker: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val periodLabel = when (selectedPeriod) {
        ReportPeriod.MONTH_1 -> strings.last1Month
        ReportPeriod.MONTH_3 -> strings.last3Months
        ReportPeriod.MONTH_6 -> strings.last6Months
        ReportPeriod.MONTH_12 -> strings.last12Months
        ReportPeriod.CUSTOM -> "${Formatters.formatDate(customRange.first)} - ${Formatters.formatDate(customRange.second)}"
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Quick Period Filters
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { ShowroomChip(strings.last1Month, selectedPeriod == ReportPeriod.MONTH_1, { onSelectPeriod(ReportPeriod.MONTH_1) }) }
                item { ShowroomChip(strings.last3Months, selectedPeriod == ReportPeriod.MONTH_3, { onSelectPeriod(ReportPeriod.MONTH_3) }) }
                item { ShowroomChip(strings.last6Months, selectedPeriod == ReportPeriod.MONTH_6, { onSelectPeriod(ReportPeriod.MONTH_6) }) }
                item { ShowroomChip(strings.last12Months, selectedPeriod == ReportPeriod.MONTH_12, { onSelectPeriod(ReportPeriod.MONTH_12) }) }
                item { ShowroomChip(strings.customRange, selectedPeriod == ReportPeriod.CUSTOM, onOpenCustomDatePicker) }
            }
        }

        // Export buttons
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val file = ExportUtils.generateReportPdf(context, shop, periodLabel, summary)
                        ExportUtils.shareFile(context, file, "application/pdf", "Sales Report - $periodLabel")
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.exportPdf, maxLines = 1)
                }
                Button(
                    onClick = {
                        val file = ExportUtils.generateReportCsv(context, periodLabel, summary)
                        ExportUtils.shareFile(context, file, "text/csv", "Sales Report CSV - $periodLabel")
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.exportExcel, maxLines = 1)
                }
            }
        }

        // KPI Grid
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ReportStatCard(strings.totalSales, Formatters.formatRupee(summary.totalSales), ForestGreen, Color.White, Modifier.weight(1f))
                ReportStatCard(strings.grossProfitPrivate, Formatters.formatRupee(summary.grossProfit), SoftGoldWash, ForestGreen, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ReportStatCard(strings.totalBills, "${summary.totalBills}", MaterialTheme.colorScheme.surface, ForestGreen, Modifier.weight(1f))
                ReportStatCard(strings.totalSoldQty, "${summary.totalPiecesSold} ${strings.pieces}", MaterialTheme.colorScheme.surface, ForestGreen, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ReportStatCard(strings.purchaseCost, Formatters.formatRupee(summary.totalPurchaseCost), MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                ReportStatCard(strings.outstandingPayments, Formatters.formatRupee(summary.outstandingBalance), StockOutBg, StockOutRed, Modifier.weight(1f))
            }
        }

        // Category Bar Chart
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.BarChart, contentDescription = null, tint = ForestGreen)
                        Spacer(Modifier.width(8.dp))
                        Text("Category Sales ($periodLabel)", style = MaterialTheme.typography.titleMedium, color = ForestGreen)
                    }
                    if (summary.categoryBreakdown.isEmpty()) {
                        Text("No sales in this period yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        CategoryBarChart(entries = summary.categoryBreakdown.take(6))
                        summary.categoryBreakdown.forEach { cat ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(cat.categoryName, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${cat.piecesSold} ${strings.pieces} · ${Formatters.formatRupee(cat.salesAmount)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ForestGreen
                                )
                            }
                        }
                    }
                }
            }
        }

        // Highlights
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ForestGreenLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HighlightRow(strings.bestCategory, summary.bestCategory)
                    HighlightRow(strings.bestItem, summary.bestItem)
                    HighlightRow(strings.totalDiscount, Formatters.formatRupee(summary.totalDiscount))
                    HighlightRow(strings.remainingInventory, "${summary.remainingStockPieces} ${strings.pieces}")
                }
            }
        }

        // Item-wise breakdown
        if (summary.itemBreakdown.isNotEmpty()) {
            item {
                Text(strings.itemWiseSales, style = MaterialTheme.typography.titleMedium, color = ForestGreen)
            }
            items(summary.itemBreakdown, key = { it.itemId }) { entry ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.itemName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${entry.categoryName} · ${entry.quantitySold} ${strings.pieces}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(Formatters.formatRupee(entry.salesAmount), style = MaterialTheme.typography.titleSmall, color = ForestGreen, fontWeight = FontWeight.Bold)
                            Text("Profit: ${Formatters.formatRupee(entry.profitAmount)}", style = MaterialTheme.typography.labelSmall, color = StockAvailableGreen)
                        }
                    }
                }
            }
        }

        // Slow moving items
        if (summary.slowMovingItems.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(strings.slowMoving, style = MaterialTheme.typography.titleSmall, color = StockLowAmber)
                        summary.slowMovingItems.forEach { name ->
                            Text("• $name", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportStatCard(
    label: String,
    value: String,
    bgColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(18.dp),
        border = if (bgColor == MaterialTheme.colorScheme.surface) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)) else null,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                color = contentColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HighlightRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = ForestGreen)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = ForestGreen)
    }
}

@Composable
private fun CategoryBarChart(entries: List<CategoryReportEntry>) {
    val maxSales = (entries.maxOfOrNull { it.salesAmount } ?: 1.0).coerceAtLeast(1.0)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .padding(vertical = 8.dp)
        ) {
            val count = entries.size
            val slotW = size.width / count
            val barW = slotW * 0.56f
            entries.forEachIndexed { idx, e ->
                val ratio = (e.salesAmount / maxSales).toFloat().coerceIn(0.08f, 1f)
                val barH = size.height * ratio
                val left = idx * slotW + (slotW - barW) / 2f
                val color = if (idx == 0) AntiqueGold else ForestGreen
                drawRoundRect(
                    color = color,
                    topLeft = Offset(left, size.height - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(12f, 12f)
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            entries.forEach { e ->
                Text(
                    text = e.categoryName.split(" ").first(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}
