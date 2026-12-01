package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.entity.OrderStatus
import com.example.data.local.entity.PaymentMethod
import com.example.ui.components.DashmeMonogramLogo
import com.example.ui.components.DashmeTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CormorantGaramondFamily
import com.example.ui.theme.CoutureGold
import com.example.ui.theme.CoutureGoldSoft
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusCrimsonBg
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusEmeraldBg
import com.example.ui.viewmodel.DashmeViewModel
import com.example.util.BackupOutcome
import com.example.util.Formatters
import com.example.util.PdfAndCsvExporter
import com.example.util.RestorePreviewResult
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File

private data class MoreMenuEntry(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun MoreHubScreen(
    viewModel: DashmeViewModel,
    onOpenMeasurements: () -> Unit,
    onOpenStaff: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenAppointments: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val secPrefs by viewModel.securityPrefs.collectAsStateWithLifecycle()

    val entries = remember(
        onOpenMeasurements, onOpenStaff, onOpenInventory, onOpenAppointments,
        onOpenReports, onOpenExpenses, onOpenSettings, onOpenBackup, onOpenAbout
    ) {
        listOf(
            MoreMenuEntry("Measurements", "Male & female digital measurement book", Icons.Default.Straighten, "more_measurements", onOpenMeasurements),
            MoreMenuEntry("Apprentices and Staff", "Team, attendance, tasks & training", Icons.Default.Badge, "more_staff", onOpenStaff),
            MoreMenuEntry("Inventory", "Fabrics, accessories & stock alerts", Icons.Default.Inventory2, "more_inventory", onOpenInventory),
            MoreMenuEntry("Appointments", "Fittings, consultations & reminders", Icons.Default.Event, "more_appointments", onOpenAppointments),
            MoreMenuEntry("Reports", "PDF & CSV business analytics", Icons.Default.Assessment, "more_reports", onOpenReports),
            MoreMenuEntry("Business Expenses", "Daily, weekly & monthly studio costs", Icons.AutoMirrored.Filled.ReceiptLong, "more_expenses", onOpenExpenses),
            MoreMenuEntry("Settings", "Business identity, numbering & PIN lock", Icons.Default.Settings, "more_settings", onOpenSettings),
            MoreMenuEntry("Backup and Restore", "Offline JSON backup, encryption & CSV", Icons.Default.Backup, "more_backup", onOpenBackup),
            MoreMenuEntry("About Dashme Couture", "Brand story & offline guarantee", Icons.Default.Info, "more_about", onOpenAbout)
        )
    }

    Scaffold(
        topBar = {
            DashmeTopBar(
                title = "More & Studio Tools",
                subtitle = settings.businessName.ifBlank { "Dashme Couture" },
                actions = {
                    if (secPrefs.pinEnabled && secPrefs.hasPinConfigured) {
                        TextButton(onClick = { viewModel.lockSession() }) {
                            Icon(Icons.Default.Lock, contentDescription = "Lock App", tint = CoutureGold, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Lock", color = CoutureGold)
                        }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag("more_hub_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(entries, key = { it.title }) { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = item.onClick)
                        .testTag(item.testTag),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(item.icon, contentDescription = null, tint = DeepPurple, modifier = Modifier.size(24.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                            Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = RoyalPurple)
                    }
                }
            }
        }
    }
}

@Composable
fun BackupAndRestoreScreen(
    viewModel: DashmeViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val history by viewModel.backupHistory.collectAsStateWithLifecycle()
    val secPrefs by viewModel.securityPrefs.collectAsStateWithLifecycle()
    val customers by viewModel.allCustomers.collectAsStateWithLifecycle()
    val orders by viewModel.allOrders.collectAsStateWithLifecycle()
    val payments by viewModel.allPayments.collectAsStateWithLifecycle()
    val expenses by viewModel.allExpenses.collectAsStateWithLifecycle()
    val inventory by viewModel.inventoryItems.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sym = settings.currencySymbol.ifBlank { "₦" }

    var usePassword by remember { mutableStateOf(false) }
    var backupPassword by remember { mutableStateOf("") }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var showRestorePasswordPrompt by remember { mutableStateOf(false) }
    var restorePasswordInput by remember { mutableStateOf("") }
    var restoreConfirmData by remember { mutableStateOf<RestorePreviewResult.Ready?>(null) }

    val createBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val pwd = if (usePassword && backupPassword.isNotBlank()) backupPassword else null
            viewModel.exportJsonBackup(uri, "Local Backup File", pwd) { outcome ->
                when (outcome) {
                    is BackupOutcome.Success -> Toast.makeText(
                        context,
                        "Backup saved (${outcome.recordCount} records${if (outcome.encrypted) ", encrypted" else ""})",
                        Toast.LENGTH_LONG
                    ).show()
                    is BackupOutcome.Error -> Toast.makeText(
                        context,
                        "Backup failed: ${outcome.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    val openRestoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingRestoreUri = uri
            viewModel.inspectBackup(uri, null) { result ->
                when (result) {
                    is RestorePreviewResult.Ready -> restoreConfirmData = result
                    RestorePreviewResult.PasswordRequired -> {
                        restorePasswordInput = ""
                        showRestorePasswordPrompt = true
                    }
                    is RestorePreviewResult.Error -> Toast.makeText(context, result.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    var pendingCsvType by remember { mutableStateOf<String?>(null) }
    val createCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val kind = pendingCsvType
        if (uri != null && kind != null) {
            scope.launch {
                val (headers, rows) = when (kind) {
                    "CUSTOMERS" -> listOf("Code", "Name", "Phone", "WhatsApp", "Address", "Gender", "Registered") to
                        customers.map { listOf(it.customerNumber, it.fullName, it.phoneNumber, it.whatsappNumber, it.address, it.gender, Formatters.formatDate(it.dateRegistered)) }
                    "ORDERS" -> listOf("OrderNo", "Customer", "Category", "Style", "Status", "AgreedPrice", "Paid", "Balance", "DeliveryDate") to
                        orders.map { listOf(it.order.orderNumber, it.customer.fullName, it.order.garmentCategory, it.order.garmentStyleName, OrderStatus.displayLabel(it.order.status), it.order.agreedPrice.toString(), it.totalPaid.toString(), it.outstandingBalance.toString(), Formatters.formatDate(it.order.deliveryDate)) }
                    "PAYMENTS" -> listOf("ReceiptNo", "OrderNo", "Customer", "Amount", "Method", "Date") to
                        payments.map { listOf(it.receipt?.receiptNumber ?: "", it.order?.orderNumber ?: "", it.customer?.fullName ?: "", it.payment.amount.toString(), PaymentMethod.displayLabel(it.payment.paymentMethod), Formatters.formatDate(it.payment.paymentDate)) }
                    "EXPENSES" -> listOf("Date", "Category", "Description", "Amount") to
                        expenses.map { listOf(Formatters.formatDate(it.expenseDate), it.category, it.description, it.amount.toString()) }
                    else -> listOf("Item", "Category", "Qty", "Unit", "MinLevel", "Cost") to
                        inventory.map { listOf(it.item.itemName, it.item.category, it.item.quantity.toString(), it.item.unit, it.item.minimumStockLevel.toString(), it.item.purchasePrice.toString()) }
                }
                val ok = PdfAndCsvExporter.writeCsvToUri(context, uri, headers, rows)
                if (ok) viewModel.logExportHistory("CSV_EXPORT", "$kind CSV", rows.size)
                Toast.makeText(context, if (ok) "$kind CSV exported" else "CSV export failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Scaffold(
        topBar = {
            DashmeTopBar(
                title = "Backup & Restore",
                subtitle = "Offline data protection",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DeepPurple, contentColor = PureWhite),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Backup Status", style = MaterialTheme.typography.titleMedium.copy(color = CoutureGold, fontWeight = FontWeight.Bold))
                        Text(
                            if (secPrefs.lastBackupAt > 0L) "Last successful backup: ${Formatters.formatDateTime(secPrefs.lastBackupAt)}"
                            else "No completed backup recorded yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PureWhite
                        )
                        Text(
                            "All records stay offline on your device. Save JSON backups to Downloads, Drive, or external storage regularly.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            item {
                Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Create Full Database Backup (JSON)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = usePassword, onCheckedChange = { usePassword = it })
                            Text("Encrypt backup with password (AES-256)", style = MaterialTheme.typography.bodySmall)
                        }
                        if (usePassword) {
                            OutlinedTextField(
                                value = backupPassword,
                                onValueChange = { backupPassword = it },
                                label = { Text("Backup Password") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Button(
                            onClick = {
                                if (usePassword && backupPassword.length < 4) {
                                    Toast.makeText(context, "Enter a password (min 4 characters)", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                createBackupLauncher.launch("DashmeCouture_Backup_${Formatters.fileTimestamp()}.json")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DeepPurple),
                            modifier = Modifier.fillMaxWidth().testTag("create_backup_button")
                        ) {
                            Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export Full JSON Backup")
                        }
                    }
                }
            }

            item {
                Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Restore From Backup File", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "Restoring replaces current business records with the backup file after confirmation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { openRestoreLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.fillMaxWidth().testTag("restore_backup_button")
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Select Backup File to Restore")
                        }
                    }
                }
            }

            item { SectionHeader("Individual CSV Record Exports") }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                pendingCsvType = "CUSTOMERS"
                                createCsvLauncher.launch("Dashme_Customers_${Formatters.fileTimestamp()}.csv")
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Customers CSV") }
                        OutlinedButton(
                            onClick = {
                                pendingCsvType = "ORDERS"
                                createCsvLauncher.launch("Dashme_Orders_${Formatters.fileTimestamp()}.csv")
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Orders CSV") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                pendingCsvType = "PAYMENTS"
                                createCsvLauncher.launch("Dashme_Payments_${Formatters.fileTimestamp()}.csv")
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Payments CSV") }
                        OutlinedButton(
                            onClick = {
                                pendingCsvType = "EXPENSES"
                                createCsvLauncher.launch("Dashme_Expenses_${Formatters.fileTimestamp()}.csv")
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Expenses CSV") }
                    }
                    OutlinedButton(
                        onClick = {
                            pendingCsvType = "INVENTORY"
                            createCsvLauncher.launch("Dashme_Inventory_${Formatters.fileTimestamp()}.csv")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Inventory Stock CSV") }
                }
            }

            item { SectionHeader("Backup & Export Log (${history.size})") }
            if (history.isEmpty()) {
                item {
                    Text(
                        "No backup or export operations recorded yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(history, key = { it.id }) { h ->
                    Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${h.backupType} • ${h.destinationLabel}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${Formatters.formatDateTime(h.createdAt)} • ${h.notes}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                h.status,
                                if (h.status == "SUCCESS") StatusEmeraldBg else StatusCrimsonBg,
                                if (h.status == "SUCCESS") StatusEmerald else StatusCrimson
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRestorePasswordPrompt && pendingRestoreUri != null) {
        AlertDialog(
            onDismissRequest = { showRestorePasswordPrompt = false },
            title = { Text("Enter Backup Password") },
            text = {
                OutlinedTextField(
                    value = restorePasswordInput,
                    onValueChange = { restorePasswordInput = it },
                    label = { Text("Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.inspectBackup(pendingRestoreUri!!, restorePasswordInput) { res ->
                            showRestorePasswordPrompt = false
                            when (res) {
                                is RestorePreviewResult.Ready -> restoreConfirmData = res
                                is RestorePreviewResult.Error -> Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                                RestorePreviewResult.PasswordRequired -> Toast.makeText(context, "Password required", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurple)
                ) { Text("Unlock") }
            },
            dismissButton = { TextButton(onClick = { showRestorePasswordPrompt = false }) { Text("Cancel") } }
        )
    }

    if (restoreConfirmData != null) {
        val data = restoreConfirmData!!
        AlertDialog(
            onDismissRequest = { restoreConfirmData = null },
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = StatusCrimson) },
            title = { Text("Overwrite Current Records?") },
            text = {
                Text(
                    "Backup exported on ${Formatters.formatDateTime(data.exportedAt)} contains ${data.customerCount} customers, ${data.orderCount} orders (${data.totalRecords} total records).\n\nRestoring will permanently replace all existing data in this app. Continue?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.restoreFromPreview(data.rawJson, "Restored JSON Backup") { res ->
                            restoreConfirmData = null
                            res.onSuccess { count ->
                                Toast.makeText(context, "Restored $count core records", Toast.LENGTH_LONG).show()
                            }.onFailure { err ->
                                Toast.makeText(context, "Restore failed: ${err.message}", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusCrimson)
                ) { Text("Overwrite & Restore") }
            },
            dismissButton = { TextButton(onClick = { restoreConfirmData = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun SettingsScreen(
    viewModel: DashmeViewModel,
    onBack: () -> Unit,
    onOpenBackup: () -> Unit
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val secPrefs by viewModel.securityPrefs.collectAsStateWithLifecycle()

    var businessName by remember(settings) { mutableStateOf(settings.businessName) }
    var tagline by remember(settings) { mutableStateOf(settings.tagline) }
    var logoUri by remember(settings) { mutableStateOf(settings.logoUri) }
    var phone by remember(settings) { mutableStateOf(settings.phoneNumber) }
    var whatsapp by remember(settings) { mutableStateOf(settings.whatsappNumber) }
    var address by remember(settings) { mutableStateOf(settings.address) }
    var currencySymbol by remember(settings) { mutableStateOf(settings.currencySymbol) }
    var defaultUnit by remember(settings) { mutableStateOf(settings.defaultMeasurementUnit) }
    var customerPrefix by remember(settings) { mutableStateOf(settings.customerPrefix) }
    var orderPrefix by remember(settings) { mutableStateOf(settings.orderPrefix) }
    var receiptPrefix by remember(settings) { mutableStateOf(settings.receiptPrefix) }
    var deliveryDays by remember(settings) { mutableStateOf(settings.defaultDeliveryDays.toString()) }
    var openHour by remember(settings) { mutableStateOf(settings.shopOpeningHour.toString()) }
    var graceHour by remember(settings) { mutableStateOf(settings.latenessGraceHour.toString()) }
    var lateFine by remember(settings) { mutableStateOf(Formatters.formatMeasurementValue(settings.defaultLateFineAmount)) }
    var latePolicy by remember(settings) { mutableStateOf(settings.latePolicyDescription) }

    var showPinSetupDialog by remember { mutableStateOf(false) }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            viewModel.importPickedPhoto(uri, "brand") { path ->
                if (path != null) logoUri = path
            }
        }
    }

    Scaffold(
        topBar = {
            DashmeTopBar(
                title = "Atelier Settings",
                subtitle = settings.businessName,
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { SectionHeader("Business Identity") }
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (logoUri.isNotBlank() && File(logoUri).exists()) {
                        AsyncImage(
                            model = File(logoUri),
                            contentDescription = "Business Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(60.dp).clip(CircleShape)
                        )
                    } else {
                        DashmeMonogramLogo(size = 60.dp)
                    }
                    OutlinedButton(onClick = {
                        logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Custom Business Logo")
                    }
                }
            }
            item {
                OutlinedTextField(value = businessName, onValueChange = { businessName = it }, label = { Text("Business Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            item {
                OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text("Tagline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Business Phone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = whatsapp, onValueChange = { whatsapp = it }, label = { Text("WhatsApp") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.weight(1f))
                }
            }
            item {
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Studio Address") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
            }

            item { SectionHeader("Currency, Units & Numbering") }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = currencySymbol, onValueChange = { currencySymbol = it }, label = { Text("Currency Symbol") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = deliveryDays, onValueChange = { deliveryDays = it.filter { c -> c.isDigit() } }, label = { Text("Default Delivery (Days)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
            }
            item {
                Text("Default Measurement Unit", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(4.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("INCHES" to "Inches", "CM" to "Centimetres").forEachIndexed { idx, (u, lbl) ->
                        SegmentedButton(
                            selected = defaultUnit == u,
                            onClick = { defaultUnit = u },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2)
                        ) { Text(lbl) }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = customerPrefix, onValueChange = { customerPrefix = it }, label = { Text("Customer Prefix") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = orderPrefix, onValueChange = { orderPrefix = it }, label = { Text("Order Prefix") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = receiptPrefix, onValueChange = { receiptPrefix = it }, label = { Text("Receipt Prefix") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }

            item { SectionHeader("Shop Hours & Attendance Rules") }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = openHour, onValueChange = { openHour = it.filter { c -> c.isDigit() } }, label = { Text("Open Hour (0-23)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = graceHour, onValueChange = { graceHour = it.filter { c -> c.isDigit() } }, label = { Text("Grace Hour (0-23)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = lateFine, onValueChange = { lateFine = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Default Fine") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
            }
            item {
                OutlinedTextField(value = latePolicy, onValueChange = { latePolicy = it }, label = { Text("Late Arrival Policy") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
            }

            item { SectionHeader("Security, Theme & Notifications") }
            item {
                Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Owner PIN Lock", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (secPrefs.hasPinConfigured) "4-digit PIN configured" else "Protect workspace with a 4-digit PIN",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = secPrefs.pinEnabled,
                                onCheckedChange = { wantEnable ->
                                    if (wantEnable && !secPrefs.hasPinConfigured) {
                                        showPinSetupDialog = true
                                    } else {
                                        viewModel.setPinEnabled(wantEnable)
                                    }
                                }
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { showPinSetupDialog = true }) {
                                Text(if (secPrefs.hasPinConfigured) "Change PIN" else "Set 4-Digit PIN")
                            }
                            if (secPrefs.hasPinConfigured) {
                                TextButton(onClick = { viewModel.clearPin() }) {
                                    Text("Remove PIN", color = StatusCrimson)
                                }
                            }
                        }
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Appointment Notifications", style = MaterialTheme.typography.titleSmall)
                        Text("Local alerts before scheduled fittings", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = settings.notificationsEnabled,
                        onCheckedChange = { viewModel.setNotificationsEnabled(it) }
                    )
                }
            }
            item {
                Text("App Theme", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(4.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("SYSTEM" to "System", "LIGHT" to "Light", "DARK" to "Dark").forEachIndexed { idx, (mode, lbl) ->
                        SegmentedButton(
                            selected = secPrefs.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3)
                        ) { Text(lbl) }
                    }
                }
            }

            item {
                OutlinedButton(onClick = onOpenBackup, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Backup & Data Management")
                }
            }

            item {
                Button(
                    onClick = {
                        viewModel.saveSettings(
                            settings.copy(
                                businessName = businessName.ifBlank { "Dashme Couture" }.trim(),
                                tagline = tagline.ifBlank { "Create. Manage. Deliver." }.trim(),
                                logoUri = logoUri,
                                phoneNumber = phone.trim(),
                                whatsappNumber = whatsapp.trim(),
                                address = address.trim(),
                                currencySymbol = currencySymbol.ifBlank { "₦" }.trim(),
                                defaultMeasurementUnit = defaultUnit,
                                customerPrefix = customerPrefix.ifBlank { "DC-CUS" }.trim(),
                                orderPrefix = orderPrefix.ifBlank { "DC-ORD" }.trim(),
                                receiptPrefix = receiptPrefix.ifBlank { "DC-RCT" }.trim(),
                                defaultDeliveryDays = deliveryDays.toIntOrNull()?.coerceIn(1, 365) ?: 14,
                                shopOpeningHour = openHour.toIntOrNull()?.coerceIn(0, 23) ?: 9,
                                latenessGraceHour = graceHour.toIntOrNull()?.coerceIn(0, 23) ?: 10,
                                defaultLateFineAmount = lateFine.toDoubleOrNull() ?: 1000.0,
                                latePolicyDescription = latePolicy.trim()
                            )
                        ) {
                            Toast.makeText(context, "Settings saved", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurple, contentColor = PureWhite),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_settings_button")
                ) {
                    Text("Save Settings")
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showPinSetupDialog) {
        var pinInput by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinSetupDialog = false },
            title = { Text("Configure 4-Digit Owner PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("Enter 4 digits") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { confirmPin = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("Confirm 4 digits") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pinInput.length != 4 || pinInput != confirmPin) {
                            Toast.makeText(context, "PINs must be 4 matching digits", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        viewModel.configurePin(pinInput) {
                            showPinSetupDialog = false
                            Toast.makeText(context, "PIN Lock enabled", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurple)
                ) { Text("Save PIN") }
            },
            dismissButton = { TextButton(onClick = { showPinSetupDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AboutDashmeScreen(
    viewModel: DashmeViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    Scaffold(
        topBar = { DashmeTopBar(title = "About Dashme Couture", onBack = onBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = DeepPurple, contentColor = PureWhite)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        DashmeMonogramLogo(size = 86.dp)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            settings.businessName.ifBlank { "Dashme Couture" },
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontFamily = CormorantGaramondFamily,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            "MANAGER • ${settings.tagline}",
                            style = MaterialTheme.typography.labelLarge,
                            color = CoutureGold
                        )
                    }
                }
            }
            item {
                Image(
                    painter = painterResource(id = R.drawable.img_atelier_banner),
                    contentDescription = "Dashme Couture Atelier",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(18.dp))
                )
            }
            item {
                Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CloudOff, contentDescription = null, tint = DeepPurple, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("100% Offline-First Studio Workspace", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(
                                "Built for Nigerian fashion designers and tailoring houses. All customer records, bespoke measurements, garment orders, Naira payments, receipts, staff logs, and inventory remain securely stored on your device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
