package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BillEntity
import com.example.data.BillItemEntity
import com.example.data.CustomerEntity
import com.example.data.FurnitureItemEntity
import com.example.data.PaymentEntity
import com.example.data.ShopProfile
import com.example.ui.components.ConfirmActionDialog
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
import com.example.ui.theme.WarmCream
import com.example.util.ExportUtils
import com.example.util.Formatters
import com.example.util.LocalAppStrings
import com.example.viewmodel.BillingDraft

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillingScreen(
    shop: ShopProfile,
    inventory: List<FurnitureItemEntity>,
    customers: List<CustomerEntity>,
    draft: BillingDraft,
    onAddItemToCart: (FurnitureItemEntity) -> Unit,
    onUpdateQty: (Long, Int) -> Unit,
    onUpdatePrice: (Long, Double) -> Unit,
    onUpdateDetails: (
        customerName: String?,
        customerPhone: String?,
        discountAmount: Double?,
        paidAmount: Double?,
        paymentMode: String?,
        useAutoPaid: Boolean
    ) -> Unit,
    onClearDraft: () -> Unit,
    onPreviewBill: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var showItemPicker by remember { mutableStateOf(false) }
    var discountText by remember(draft.discountAmount) {
        mutableStateOf(if (draft.discountAmount > 0) draft.discountAmount.toInt().toString() else "")
    }
    var paidText by remember(draft.paidAmount) {
        mutableStateOf(draft.paidAmount?.toInt()?.toString() ?: "")
    }

    val grandTotal = draft.grandTotal(shop.defaultGstPercent, shop.enableGst)
    val gstAmount = draft.gstAmount(shop.defaultGstPercent, shop.enableGst)
    val effectivePaid = if (draft.paymentMode == "Credit" && draft.paidAmount == null) {
        0.0
    } else {
        (draft.paidAmount ?: grandTotal).coerceIn(0.0, grandTotal)
    }
    val balanceDue = (grandTotal - effectivePaid).coerceAtLeast(0.0)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(strings.billingTitle, style = MaterialTheme.typography.headlineMedium, color = ForestGreen)
                Text(shop.shopName, style = MaterialTheme.typography.labelSmall, color = AntiqueGold)
            }
            if (draft.lines.isNotEmpty()) {
                TextButton(onClick = onClearDraft) {
                    Text(strings.cancel, color = StockOutRed)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Select Furniture Button
            item {
                Button(
                    onClick = { showItemPicker = true },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("billing_select_items_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("${strings.selectItems} (${draft.lines.size})", style = MaterialTheme.typography.titleMedium)
                }
            }

            // Empty cart guidance
            if (draft.lines.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.ReceiptLong,
                        title = strings.billingTitle,
                        subtitle = strings.emptyCartTip,
                        actionLabel = strings.selectItems,
                        onAction = { showItemPicker = true }
                    )
                }
            } else {
                // Selected line items
                items(draft.lines, key = { it.item.id }) { line ->
                    var priceText by remember(line.item.id, line.customUnitPrice) {
                        mutableStateOf(line.customUnitPrice.toInt().toString())
                    }
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FurnitureImage(
                                    uri = line.item.primaryImageUri,
                                    contentDescription = line.item.name,
                                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(line.item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "Stock: ${line.item.availableQty} ${strings.pieces}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onUpdateQty(line.item.id, 0) }) {
                                    Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = StockOutRed, modifier = Modifier.size(18.dp))
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Stepper
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        onClick = { onUpdateQty(line.item.id, line.quantity - 1) },
                                        color = ForestGreenLight,
                                        shape = CircleShape,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = ForestGreen, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Text(
                                        text = "${line.quantity}",
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    )
                                    Surface(
                                        onClick = { onUpdateQty(line.item.id, line.quantity + 1) },
                                        color = ForestGreen,
                                        shape = CircleShape,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Add, contentDescription = "Increase", tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }

                                // Editable rate
                                OutlinedTextField(
                                    value = priceText,
                                    onValueChange = { raw ->
                                        val clean = raw.filter { c -> c.isDigit() || c == '.' }
                                        priceText = clean
                                        clean.toDoubleOrNull()?.let { onUpdatePrice(line.item.id, it) }
                                    },
                                    label = { Text("Rate ₹") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.width(120.dp)
                                )

                                Text(
                                    text = Formatters.formatRupee(line.lineTotal),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ForestGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Minimal Customer Details Card
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(strings.customerName, style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                            if (customers.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(customers.take(6)) { cust ->
                                        ShowroomChip(
                                            label = cust.name,
                                            selected = draft.customerPhone == cust.phone && cust.phone.isNotBlank(),
                                            onClick = {
                                                onUpdateDetails(cust.name, cust.phone, null, null, null, false)
                                            }
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = draft.customerName,
                                onValueChange = { onUpdateDetails(it, null, null, null, null, false) },
                                label = { Text(strings.customerName) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("billing_customer_name")
                            )
                            OutlinedTextField(
                                value = draft.customerPhone,
                                onValueChange = { onUpdateDetails(null, it, null, null, null, false) },
                                label = { Text(strings.customerMobile) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("billing_customer_phone")
                            )
                        }
                    }
                }

                // Payment & Totals Card
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(strings.paymentMode, style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                            val modes = listOf("Cash", "UPI", "Card", "Credit")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(modes) { mode ->
                                    ShowroomChip(
                                        label = if (mode == "Credit") "Credit / उधार" else mode,
                                        selected = draft.paymentMode == mode,
                                        onClick = {
                                            val autoPaid = mode != "Credit"
                                            onUpdateDetails(null, null, null, if (autoPaid) null else 0.0, mode, autoPaid)
                                            if (autoPaid) paidText = "" else paidText = "0"
                                        }
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = discountText,
                                    onValueChange = { raw ->
                                        val clean = raw.filter { c -> c.isDigit() || c == '.' }
                                        discountText = clean
                                        onUpdateDetails(null, null, clean.toDoubleOrNull() ?: 0.0, null, null, false)
                                    },
                                    label = { Text("${strings.discount} ₹") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = paidText,
                                    onValueChange = { raw ->
                                        val clean = raw.filter { c -> c.isDigit() || c == '.' }
                                        paidText = clean
                                        if (clean.isBlank()) {
                                            onUpdateDetails(null, null, null, null, null, true)
                                        } else {
                                            onUpdateDetails(null, null, null, clean.toDoubleOrNull() ?: 0.0, null, false)
                                        }
                                    },
                                    label = { Text("${strings.paidAmount} ₹") },
                                    placeholder = { Text(grandTotal.toInt().toString()) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            HorizontalDivider()
                            BillTotalLine(strings.subtotal, Formatters.formatRupee(draft.subtotal))
                            if (draft.discountAmount > 0) {
                                BillTotalLine(strings.discount, "- ${Formatters.formatRupee(draft.discountAmount)}")
                            }
                            if (shop.enableGst && gstAmount > 0) {
                                BillTotalLine("${strings.gstLabel} (${shop.defaultGstPercent.toInt()}%)", Formatters.formatRupee(gstAmount))
                            }
                            BillTotalLine(strings.grandTotal, Formatters.formatRupee(grandTotal), bold = true, valueColor = ForestGreen)
                            if (balanceDue > 0) {
                                BillTotalLine(strings.balanceDue, Formatters.formatRupee(balanceDue), bold = true, valueColor = StockOutRed)
                            }

                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = onPreviewBill,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = Color(0xFF13291D)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("billing_preview_btn")
                            ) {
                                Icon(Icons.Default.ReceiptLong, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.previewBill, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showItemPicker) {
        var search by remember { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = { showItemPicker = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(strings.selectItems, style = MaterialTheme.typography.titleLarge, color = ForestGreen)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text(strings.search) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                val available = remember(inventory, search) {
                    inventory.filter {
                        it.availableQty > 0 && (
                            search.isBlank() ||
                                it.name.contains(search, true) ||
                                it.modelCode.contains(search, true)
                            )
                    }
                }
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(available, key = { it.id }) { item ->
                        Surface(
                            onClick = {
                                onAddItemToCart(item)
                                showItemPicker = false
                            },
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FurnitureImage(
                                    uri = item.primaryImageUri,
                                    contentDescription = item.name,
                                    modifier = Modifier.size(52.dp).clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${item.modelCode} · ${item.availableQty} ${strings.pieces}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(Formatters.formatRupee(item.sellingPrice), style = MaterialTheme.typography.titleMedium, color = ForestGreen, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BillTotalLine(
    label: String,
    value: String,
    bold: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            label,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (bold) valueColor else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = if (bold) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}

/** Preview bill BEFORE committing atomic sale & stock deduction. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DraftBillPreviewScreen(
    shop: ShopProfile,
    draft: BillingDraft,
    onBack: () -> Unit,
    onConfirmAndSave: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val gstAmount = draft.gstAmount(shop.defaultGstPercent, shop.enableGst)
    val grandTotal = draft.grandTotal(shop.defaultGstPercent, shop.enableGst)
    val paid = if (draft.paymentMode == "Credit" && draft.paidAmount == null) 0.0 else (draft.paidAmount ?: grandTotal).coerceIn(0.0, grandTotal)
    val balance = (grandTotal - paid).coerceAtLeast(0.0)

    val previewBill = BillEntity(
        billNumber = "PREVIEW",
        customerName = draft.customerName.ifBlank { "Walk-in Customer" },
        customerPhone = draft.customerPhone,
        subtotal = draft.subtotal,
        discountAmount = draft.discountAmount,
        gstAmount = gstAmount,
        totalAmount = grandTotal,
        paidAmount = paid,
        remainingBalance = balance,
        paymentMode = draft.paymentMode,
        paymentStatus = when {
            balance <= 0.01 -> "Paid"
            paid <= 0.01 -> "Pending"
            else -> "Partially Paid"
        }
    )
    val previewItems = draft.lines.map {
        BillItemEntity(
            billId = 0L,
            itemId = it.item.id,
            itemName = it.item.name,
            categoryName = it.categoryName,
            imageUri = it.item.primaryImageUri,
            quantity = it.quantity,
            unitSellingPrice = it.customUnitPrice,
            unitPurchaseCost = it.item.purchasePrice,
            lineTotal = it.lineTotal
        )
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
                title = { Text(strings.previewBill) }
            )
        },
        bottomBar = {
            Surface(shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surface, modifier = Modifier.navigationBarsPadding()) {
                Button(
                    onClick = onConfirmAndSave,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(54.dp)
                        .testTag("confirm_save_bill_btn")
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.confirmAndSaveBill, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            InvoicePaperCard(shop = shop, bill = previewBill, items = previewItems)
        }
    }
}

/** View saved bill with PDF, Print, WhatsApp Share, Collect Udhar Payment, and Cancel/Restore Stock. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedBillDetailScreen(
    shop: ShopProfile,
    bill: BillEntity,
    items: List<BillItemEntity>,
    payments: List<PaymentEntity>,
    onBack: () -> Unit,
    onCollectPayment: (Double, String) -> Unit,
    onCancelBill: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var showPayDialog by remember { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }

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
                title = { Text(bill.billNumber) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InvoicePaperCard(shop = shop, bill = bill, items = items)

            // Action Grid: PDF, Print, WhatsApp
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val file = ExportUtils.generateBillPdf(context, shop, bill, items)
                        ExportUtils.shareFile(context, file, "application/pdf", "Bill ${bill.billNumber}")
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PDF", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        val file = ExportUtils.generateBillPdf(context, shop, bill, items)
                        ExportUtils.printPdf(context, file, "Bill ${bill.billNumber}")
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.print, maxLines = 1)
                }
                Button(
                    onClick = {
                        val file = ExportUtils.generateBillPdf(context, shop, bill, items)
                        ExportUtils.shareFile(context, file, "application/pdf", "Bill ${bill.billNumber}", "com.whatsapp")
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1F8E57)),
                    modifier = Modifier.weight(1.3f).height(48.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("WhatsApp", maxLines = 1)
                }
            }

            if (!bill.isCancelled && bill.remainingBalance > 0) {
                Button(
                    onClick = { showPayDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = Color(0xFF13291D)),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Default.Payments, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("${strings.collectPayment} (${Formatters.formatRupee(bill.remainingBalance)})")
                }
            }

            if (payments.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Payment Log", style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                        payments.forEach { p ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${Formatters.formatDate(p.createdAt)} · ${p.mode}", style = MaterialTheme.typography.bodySmall)
                                Text(Formatters.formatRupee(p.amount), style = MaterialTheme.typography.bodyMedium, color = StockAvailableGreen, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (!bill.isCancelled) {
                OutlinedButton(
                    onClick = { showCancelDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, StockOutRed),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StockOutRed),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.cancelBill)
                }
            }
        }
    }

    if (showPayDialog) {
        var amountText by remember { mutableStateOf(bill.remainingBalance.toInt().toString()) }
        var mode by remember { mutableStateOf("Cash") }
        AlertDialog(
            onDismissRequest = { showPayDialog = false },
            title = { Text(strings.collectPayment) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Amount ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Cash", "UPI", "Card").forEach { m ->
                            ShowroomChip(m, mode == m, { mode = m })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        if (amt > 0) {
                            onCollectPayment(amt, mode)
                            showPayDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showPayDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showCancelDialog) {
        ConfirmActionDialog(
            title = strings.cancelBill,
            body = strings.cancelBillConfirm,
            confirmLabel = strings.confirm,
            cancelLabel = strings.no,
            isDestructive = true,
            onConfirm = { onCancelBill("Cancelled by shop owner") },
            onDismiss = { showCancelDialog = false }
        )
    }
}

@Composable
private fun InvoicePaperCard(
    shop: ShopProfile,
    bill: BillEntity,
    items: List<BillItemEntity>
) {
    val strings = LocalAppStrings.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            // Forest green & gold top band
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ForestGreen)
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = shop.shopName.ifBlank { "Krishna Furniture" },
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Text(
                            text = "${shop.address}${if (shop.city.isNotBlank()) ", ${shop.city}" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmCream.copy(alpha = 0.85f)
                        )
                        Text(
                            text = "Mob: ${shop.phone} · ${shop.ownerName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmCream.copy(alpha = 0.85f)
                        )
                        if (shop.enableGst && shop.gstNumber.isNotBlank()) {
                            Text("GSTIN: ${shop.gstNumber}", style = MaterialTheme.typography.labelSmall, color = AntiqueGold)
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = bill.billNumber,
                            style = MaterialTheme.typography.labelLarge,
                            color = AntiqueGold,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = Formatters.formatDateTime(bill.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmCream.copy(alpha = 0.8f)
                        )
                    }
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(4.dp).background(AntiqueGold))

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Customer row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Customer / ग्राहक", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                        Text(bill.customerName, style = MaterialTheme.typography.titleMedium)
                        if (bill.customerPhone.isNotBlank()) {
                            Text(bill.customerPhone, style = MaterialTheme.typography.bodySmall, color = Color.DarkGray)
                        }
                    }
                    val (bg, fg) = when {
                        bill.isCancelled -> StockOutBg to StockOutRed
                        bill.remainingBalance <= 0.01 -> StockAvailableBg to StockAvailableGreen
                        else -> StockLowBg to StockLowAmber
                    }
                    Surface(color = bg, shape = RoundedCornerShape(50)) {
                        Text(
                            text = "${bill.paymentMode} · ${if (bill.isCancelled) strings.cancelledBadge else bill.paymentStatus}",
                            style = MaterialTheme.typography.labelSmall,
                            color = fg,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                HorizontalDivider()

                // Item header
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text("Item", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.8f))
                    Text("Qty", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.5f))
                    Text("Rate", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
                    Text("Amt", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                }
                items.forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1.8f)) {
                            Text(item.itemName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            if (item.categoryName.isNotBlank()) {
                                Text(item.categoryName, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                            }
                        }
                        Text("${item.quantity}", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.weight(0.5f))
                        Text(Formatters.formatRupee(item.unitSellingPrice), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
                        Text(Formatters.formatRupee(item.lineTotal), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                    }
                }

                HorizontalDivider()
                BillTotalLine(strings.subtotal, Formatters.formatRupee(bill.subtotal))
                if (bill.discountAmount > 0) BillTotalLine(strings.discount, "- ${Formatters.formatRupee(bill.discountAmount)}")
                if (bill.gstAmount > 0) BillTotalLine(strings.gstLabel, Formatters.formatRupee(bill.gstAmount))
                BillTotalLine(strings.grandTotal, Formatters.formatRupee(bill.totalAmount), bold = true, valueColor = ForestGreen)
                BillTotalLine(strings.paidAmount, Formatters.formatRupee(bill.paidAmount))
                if (bill.remainingBalance > 0) {
                    BillTotalLine(strings.balanceDue, Formatters.formatRupee(bill.remainingBalance), bold = true, valueColor = StockOutRed)
                }

                HorizontalDivider()
                Text(
                    text = strings.billThankYou,
                    style = MaterialTheme.typography.titleSmall,
                    color = ForestGreen,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                )
            }
        }
    }
}
