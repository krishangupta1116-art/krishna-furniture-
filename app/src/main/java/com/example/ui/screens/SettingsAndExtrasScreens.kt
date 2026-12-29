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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.data.BillEntity
import com.example.data.CloudSyncState
import com.example.data.CustomerEntity
import com.example.data.ShopProfile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FurnitureImage
import com.example.ui.components.ShowroomChip
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestGreenLight
import com.example.ui.theme.SoftGoldWash
import com.example.ui.theme.StockAvailableGreen
import com.example.ui.theme.StockOutBg
import com.example.ui.theme.StockOutRed
import com.example.util.AppLanguage
import com.example.util.ExportUtils
import com.example.util.Formatters
import com.example.util.LocalAppStrings
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomersScreen(
    customers: List<CustomerEntity>,
    bills: List<BillEntity>,
    onBack: () -> Unit,
    onOpenBill: (Long) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }

    val filtered = remember(customers, search) {
        if (search.isBlank()) customers
        else customers.filter {
            it.name.contains(search, true) || it.phone.contains(search, true)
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
                title = { Text("${strings.customerRecordsTitle} (${customers.size})") }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(strings.search) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            )
            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.Group,
                    title = "No customer records yet",
                    subtitle = "Customers are added automatically when you create a bill."
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { cust ->
                        val custBills = remember(bills, cust.phone) {
                            bills.filter { it.customerPhone.isNotBlank() && it.customerPhone == cust.phone }
                        }
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Box(
                                            modifier = Modifier.size(42.dp).clip(CircleShape).background(ForestGreenLight),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                cust.name.take(1).uppercase(),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = ForestGreen,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text(cust.name, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${cust.phone.ifBlank { "-" }} · ${cust.totalPurchases} bills",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            Formatters.formatRupee(cust.totalSpent),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = ForestGreen,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (cust.outstandingBalance > 0) {
                                            Text(
                                                "Due: ${Formatters.formatRupee(cust.outstandingBalance)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = StockOutRed,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                if (custBills.isNotEmpty() || cust.outstandingBalance > 0) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        custBills.firstOrNull()?.let { latest ->
                                            OutlinedButton(
                                                onClick = { onOpenBill(latest.id) },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.height(38.dp)
                                            ) {
                                                Text("Latest Bill", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        if (cust.outstandingBalance > 0) {
                                            OutlinedButton(
                                                onClick = {
                                                    ExportUtils.shareTextWhatsApp(
                                                        context,
                                                        "Namaste ${cust.name}, friendly reminder from Krishna Furniture regarding pending balance of ${Formatters.formatRupee(cust.outstandingBalance)}. Thank you!",
                                                        "Send Reminder"
                                                    )
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.height(38.dp)
                                            ) {
                                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Remind", style = MaterialTheme.typography.labelSmall)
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    shop: ShopProfile,
    userEmail: String,
    isCloudConfigured: Boolean = true,
    cloudSyncState: CloudSyncState,
    lastCloudSyncAt: Long?,
    onBack: () -> Unit,
    onSaveProfile: (ShopProfile) -> Unit,
    onLockNow: () -> Unit,
    onCloudBackupNow: () -> Unit,
    onCloudRestoreNow: () -> Unit,
    onSignOut: () -> Unit,
    onExportBackup: (onReady: (File) -> Unit) -> Unit,
    onImportBackup: (Uri) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var shopName by remember(shop) { mutableStateOf(shop.shopName) }
    var ownerName by remember(shop) { mutableStateOf(shop.ownerName) }
    var phone by remember(shop) { mutableStateOf(shop.phone) }
    var address by remember(shop) { mutableStateOf(shop.address) }
    var city by remember(shop) { mutableStateOf(shop.city) }
    var logoUri by remember(shop) { mutableStateOf(shop.logoUri) }
    var enableGst by remember(shop) { mutableStateOf(shop.enableGst) }
    var gstNumber by remember(shop) { mutableStateOf(shop.gstNumber) }
    var pinEnabled by remember(shop) { mutableStateOf(shop.pinEnabled) }
    var pinCode by remember(shop) { mutableStateOf(shop.pinCode) }
    var languageCode by remember(shop) { mutableStateOf(shop.languageCode) }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            ExportUtils.saveImageUriLocally(context, uri)?.let { logoUri = it }
        }
    }

    val restorePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportBackup(uri)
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
                title = { Text(strings.settings) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Cloud Account & Auto Backup Card (or clear offline notice if built without google-services.json)
            if (!isCloudConfigured) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = ForestGreenLight),
                    border = BorderStroke(1.dp, ForestGreen.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            strings.cloudBackupTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = ForestGreen,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Offline mode active (this APK was built without google-services.json). All bills, stock, and customers are safely saved on your phone. Use Local JSON Backup below to keep backups.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
            val isSyncing = cloudSyncState is CloudSyncState.Syncing
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ForestGreenLight),
                border = BorderStroke(1.dp, ForestGreen.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Default.CloudDone,
                                contentDescription = null,
                                tint = ForestGreen,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    strings.cloudBackupTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ForestGreen,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    userEmail.ifBlank { strings.cloudConnectedLabel },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = onSignOut,
                            enabled = !isSyncing,
                            modifier = Modifier.testTag("settings_sign_out_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Logout,
                                contentDescription = strings.signOut,
                                tint = StockOutRed
                            )
                        }
                    }

                    if (lastCloudSyncAt != null && lastCloudSyncAt > 0L) {
                        Text(
                            "Last cloud sync: ${Formatters.formatDateTime(lastCloudSyncAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StockAvailableGreen
                        )
                    }

                    when (cloudSyncState) {
                        is CloudSyncState.Syncing -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = ForestGreen,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    strings.cloudSyncing,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ForestGreen
                                )
                            }
                        }

                        is CloudSyncState.Success -> {
                            Text(
                                cloudSyncState.message,
                                style = MaterialTheme.typography.labelSmall,
                                color = StockAvailableGreen
                            )
                        }

                        is CloudSyncState.Error -> {
                            Surface(
                                color = StockOutBg,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    cloudSyncState.message,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StockOutRed,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }

                        CloudSyncState.Idle -> Unit
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onCloudBackupNow,
                            enabled = !isSyncing,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                            modifier = Modifier.weight(1f).testTag("cloud_backup_now_button")
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.cloudBackupNow, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onCloudRestoreNow,
                            enabled = !isSyncing,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("cloud_restore_now_button")
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.cloudRestoreNow, maxLines = 1)
                        }
                    }

                    OutlinedButton(
                        onClick = onSignOut,
                        enabled = !isSyncing,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StockOutRed.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StockOutRed),
                        modifier = Modifier.fillMaxWidth().testTag("settings_sign_out_outline_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.signOut)
                    }
                }
            }
            }

            // Language Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.languageLabel, style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            ShowroomChip(
                                label = lang.label,
                                selected = languageCode == lang.code,
                                onClick = {
                                    languageCode = lang.code
                                    onSaveProfile(shop.copy(languageCode = lang.code))
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Shop Profile Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.shopSetupTitle, style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(52.dp).clip(CircleShape).background(ForestGreen),
                            contentAlignment = Alignment.Center
                        ) {
                            FurnitureImage(
                                uri = if (logoUri.isNotBlank()) logoUri else "res:ic_kf_logo_fg",
                                contentDescription = "Shop Logo",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        OutlinedButton(
                            onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.pickLogo)
                        }
                    }
                    OutlinedTextField(shopName, { shopName = it }, label = { Text(strings.shopNameLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(ownerName, { ownerName = it }, label = { Text(strings.ownerNameLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(phone, { phone = it }, label = { Text(strings.mobileLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(address, { address = it }, label = { Text(strings.addressLabel) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(city, { city = it }, label = { Text(strings.cityLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }

            // Optional GST Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.gstSettingsTitle, style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                            Text(strings.enableGstOnBills, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = enableGst,
                            onCheckedChange = { enableGst = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = ForestGreen)
                        )
                    }
                    if (enableGst) {
                        OutlinedTextField(
                            value = gstNumber,
                            onValueChange = { gstNumber = it.uppercase() },
                            label = { Text(strings.gstNumberLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Security PIN Lock Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.securityPinTitle, style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                            Text(strings.enablePinLock, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = pinEnabled,
                            onCheckedChange = { pinEnabled = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = ForestGreen)
                        )
                    }
                    if (pinEnabled) {
                        OutlinedTextField(
                            value = pinCode,
                            onValueChange = { if (it.length <= 4) pinCode = it.filter { c -> c.isDigit() } },
                            label = { Text(strings.enterPin) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (shop.pinEnabled && shop.pinCode.length == 4) {
                            OutlinedButton(onClick = onLockNow, shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Lock App Now")
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val safePinEnabled = pinEnabled && pinCode.length == 4
                    onSaveProfile(
                        shop.copy(
                            shopName = shopName.trim().ifBlank { "Krishna Furniture" },
                            ownerName = ownerName.trim(),
                            phone = phone.trim(),
                            address = address.trim(),
                            city = city.trim(),
                            logoUri = logoUri,
                            enableGst = enableGst,
                            gstNumber = gstNumber.trim(),
                            pinEnabled = safePinEnabled,
                            pinCode = if (safePinEnabled) pinCode else "",
                            languageCode = languageCode
                        )
                    )
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(strings.save, style = MaterialTheme.typography.titleMedium)
            }

            // Backup & Restore Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SoftGoldWash),
                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.localJsonBackupTitle, style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                    if (shop.lastBackupAt > 0L) {
                        Text(
                            "Last backup: ${Formatters.formatDateTime(shop.lastBackupAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                onExportBackup { file ->
                                    ExportUtils.shareFile(context, file, "application/json", "Krishna Furniture Backup")
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.exportBackup, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { restorePicker.launch(arrayOf("application/json", "*/*")) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.importBackup, maxLines = 1)
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
