package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.AppointmentEntity
import com.example.data.local.entity.AppointmentStatus
import com.example.data.local.entity.AppointmentType
import com.example.data.local.entity.InventoryCategory
import com.example.data.local.entity.InventoryItemEntity
import com.example.data.local.model.InventoryWithTransactions
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.DashmeTopBar
import com.example.ui.components.DatePickerField
import com.example.ui.components.DropdownSelector
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.components.TimePickerField
import com.example.ui.theme.CoutureGold
import com.example.ui.theme.CoutureGoldSoft
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusCrimsonBg
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusEmeraldBg
import com.example.ui.viewmodel.DashmeViewModel
import com.example.util.Formatters
import java.util.Calendar

@Composable
fun InventoryScreen(
    viewModel: DashmeViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val items by viewModel.inventoryItems.collectAsStateWithLifecycle()
    val allOrders by viewModel.allOrders.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sym = settings.currencySymbol.ifBlank { "₦" }

    var search by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf("ALL") }
    var lowStockOnly by remember { mutableStateOf(false) }

    var showAddDialog by remember { mutableStateOf(false) }
    var editItem by remember { mutableStateOf<InventoryItemEntity?>(null) }
    var movementTarget by remember { mutableStateOf<Pair<InventoryWithTransactions, String>?>(null) }
    var historyTarget by remember { mutableStateOf<InventoryWithTransactions?>(null) }

    val filtered = remember(items, search, categoryFilter, lowStockOnly) {
        items.filter { inv ->
            val q = search.trim().lowercase()
            val matchesQ = q.isBlank() ||
                inv.item.itemName.lowercase().contains(q) ||
                inv.item.supplier.lowercase().contains(q)
            val matchesCat = categoryFilter == "ALL" || inv.item.category == categoryFilter
            val matchesLow = !lowStockOnly || inv.isLowStock
            matchesQ && matchesCat && matchesLow
        }
    }

    val lowStockCount = remember(items) { items.count { it.isLowStock } }

    Scaffold(
        topBar = {
            DashmeTopBar(
                title = "Inventory & Fabrics",
                subtitle = "${items.size} tracked items • $lowStockCount low stock",
                onBack = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editItem = null
                    showAddDialog = true
                },
                containerColor = DeepPurple,
                contentColor = CoutureGold,
                modifier = Modifier.testTag("add_inventory_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Stock Item")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search fabric, accessory, or supplier...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = lowStockOnly,
                        onClick = { lowStockOnly = !lowStockOnly },
                        label = { Text("Low Stock ($lowStockCount)") }
                    )
                }
                item {
                    FilterChip(
                        selected = categoryFilter == "ALL",
                        onClick = { categoryFilter = "ALL" },
                        label = { Text("All") }
                    )
                }
                items(InventoryCategory.all) { cat ->
                    FilterChip(
                        selected = categoryFilter == cat,
                        onClick = { categoryFilter = if (categoryFilter == cat) "ALL" else cat },
                        label = { Text(InventoryCategory.displayLabel(cat)) }
                    )
                }
            }

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.Inventory2,
                    title = "No Inventory Items",
                    message = "Track Ankara, lace, satin, lining, zips, threads, and packaging with full stock movement history.",
                    actionLabel = "Add Inventory Item",
                    onAction = {
                        editItem = null
                        showAddDialog = true
                    }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.item.id }) { inv ->
                        val item = inv.item
                        Card(
                            border = BorderStroke(
                                1.dp,
                                if (inv.isLowStock) StatusCrimson.copy(alpha = 0.5f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.itemName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                        Text(
                                            "${InventoryCategory.displayLabel(item.category)} • ${item.supplier.ifBlank { "No supplier" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (inv.isLowStock) {
                                        StatusPill("LOW STOCK", StatusCrimsonBg, StatusCrimson)
                                    } else {
                                        StatusPill(
                                            "${Formatters.formatMeasurementValue(item.quantity)} ${item.unit}",
                                            StatusEmeraldBg,
                                            StatusEmerald
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    "Qty: ${Formatters.formatMeasurementValue(item.quantity)} ${item.unit}  •  Min: ${Formatters.formatMeasurementValue(item.minimumStockLevel)}  •  Unit Cost: ${Formatters.currency(item.purchasePrice, sym)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeepPurple
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = { movementTarget = inv to "PURCHASE" },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Purchase")
                                    }
                                    OutlinedButton(
                                        onClick = { movementTarget = inv to "USAGE" },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.RemoveCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Use")
                                    }
                                    IconButton(onClick = { historyTarget = inv }) {
                                        Icon(Icons.Default.History, contentDescription = "Stock History", tint = RoyalPurple)
                                    }
                                    IconButton(onClick = {
                                        editItem = item
                                        showAddDialog = true
                                    }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Item")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        InventoryItemDialog(
            existing = editItem,
            currencySymbol = sym,
            onDismiss = { showAddDialog = false },
            onSave = { item ->
                if (editItem == null) {
                    viewModel.addInventoryItem(item, "Initial stock recorded") {
                        showAddDialog = false
                        Toast.makeText(context, "Inventory item added", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    viewModel.updateInventoryMetadata(item) {
                        showAddDialog = false
                        Toast.makeText(context, "Inventory item updated", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }

    if (movementTarget != null) {
        val (inv, txType) = movementTarget!!
        StockMovementDialog(
            item = inv.item,
            transactionType = txType,
            orders = allOrders.map { it.order.id to "${it.order.orderNumber} - ${it.customer.fullName}" },
            currencySymbol = sym,
            onDismiss = { movementTarget = null },
            onSave = { qty, cost, orderId, notes ->
                viewModel.recordInventoryMovement(
                    inventoryItemId = inv.item.id,
                    transactionType = txType,
                    quantityAmount = qty,
                    unitCost = cost,
                    orderId = orderId,
                    notes = notes
                ) {
                    movementTarget = null
                    Toast.makeText(context, "Stock movement recorded", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    if (historyTarget != null) {
        val inv = historyTarget!!
        AlertDialog(
            onDismissRequest = { historyTarget = null },
            title = { Text("Stock History • ${inv.item.itemName}") },
            text = {
                if (inv.transactions.isEmpty()) {
                    Text("No stock movements recorded yet.")
                } else {
                    LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(inv.transactions.sortedByDescending { it.createdAt }) { tx ->
                            val sign = if (tx.quantityDelta >= 0) "+" else ""
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(tx.transactionType, style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        "$sign${Formatters.formatMeasurementValue(tx.quantityDelta)} ${inv.item.unit}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (tx.quantityDelta >= 0) StatusEmerald else StatusCrimson
                                    )
                                }
                                Text(
                                    "After: ${Formatters.formatMeasurementValue(tx.quantityAfter)} ${inv.item.unit} • ${Formatters.formatDateTime(tx.createdAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (tx.notes.isNotBlank()) {
                                    Text(tx.notes, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { historyTarget = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun InventoryItemDialog(
    existing: InventoryItemEntity?,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (InventoryItemEntity) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(existing?.itemName ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: InventoryCategory.ANKARA) }
    var quantity by remember { mutableStateOf(existing?.let { Formatters.formatMeasurementValue(it.quantity) } ?: "0") }
    var unit by remember { mutableStateOf(existing?.unit ?: "Yards") }
    var price by remember { mutableStateOf(existing?.let { Formatters.formatMeasurementValue(it.purchasePrice) } ?: "0") }
    var supplier by remember { mutableStateOf(existing?.supplier ?: "") }
    var minLevel by remember { mutableStateOf(existing?.let { Formatters.formatMeasurementValue(it.minimumStockLevel) } ?: "5") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Inventory Item" else "Edit Item Details") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Item Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("inventory_name_input")
                )
                DropdownSelector(
                    label = "Category",
                    selectedLabel = InventoryCategory.displayLabel(category),
                    options = InventoryCategory.all.map { it to InventoryCategory.displayLabel(it) },
                    onSelected = { category = it }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (existing == null) {
                        OutlinedTextField(
                            value = quantity,
                            onValueChange = { quantity = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Opening Qty") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    DropdownSelector(
                        label = "Unit",
                        selectedLabel = unit,
                        options = listOf("Yards", "Metres", "Pieces", "Spools", "Rolls", "Packs").map { it to it },
                        onSelected = { unit = it },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Purchase Price ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minLevel,
                        onValueChange = { minLevel = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Min Alert Level") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = supplier,
                    onValueChange = { supplier = it },
                    label = { Text("Supplier") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        Toast.makeText(context, "Item name required", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    onSave(
                        (existing ?: InventoryItemEntity(itemName = name)).copy(
                            itemName = name.trim(),
                            category = category,
                            quantity = if (existing == null) (quantity.toDoubleOrNull() ?: 0.0) else existing.quantity,
                            unit = unit,
                            purchasePrice = price.toDoubleOrNull() ?: 0.0,
                            supplier = supplier.trim(),
                            minimumStockLevel = minLevel.toDoubleOrNull() ?: 5.0,
                            notes = notes.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurple)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun StockMovementDialog(
    item: InventoryItemEntity,
    transactionType: String,
    orders: List<Pair<Long, String>>,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (qty: Double, unitCost: Double, orderId: Long?, notes: String) -> Unit
) {
    val context = LocalContext.current
    var qtyText by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf(Formatters.formatMeasurementValue(item.purchasePrice)) }
    var orderId by remember { mutableStateOf<Long?>(null) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (transactionType == "PURCHASE") "Record Purchase • ${item.itemName}"
                else "Record Stock Usage • ${item.itemName}"
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Current Stock: ${Formatters.formatMeasurementValue(item.quantity)} ${item.unit}",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Quantity (${item.unit}) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (transactionType == "PURCHASE") {
                    OutlinedTextField(
                        value = costText,
                        onValueChange = { costText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Unit Purchase Price ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (orders.isNotEmpty()) {
                    val orderOpts = listOf<Pair<Long?, String>>(null to "General Studio Use") + orders
                    val lbl = orderOpts.firstOrNull { it.first == orderId }?.second ?: "General Studio Use"
                    DropdownSelector(
                        label = "Assign Usage to Order (Optional)",
                        selectedLabel = lbl,
                        options = orderOpts,
                        onSelected = { orderId = it }
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes / Reason") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val q = qtyText.toDoubleOrNull() ?: 0.0
                    if (q <= 0.0) {
                        Toast.makeText(context, "Enter a positive quantity", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    onSave(q, costText.toDoubleOrNull() ?: 0.0, orderId, notes)
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurple)
            ) { Text("Record Movement") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AppointmentsScreen(
    viewModel: DashmeViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val appointments by viewModel.allAppointments.collectAsStateWithLifecycle()
    val customers by viewModel.activeCustomers.collectAsStateWithLifecycle()
    val orders by viewModel.allOrders.collectAsStateWithLifecycle()

    var filterMode by remember { mutableStateOf("UPCOMING") }
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<AppointmentEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<AppointmentEntity?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(context, "Notification permission denied; appointment saved without alert", Toast.LENGTH_LONG).show()
        }
    }

    val filtered = remember(appointments, filterMode) {
        val now = System.currentTimeMillis()
        val dayStart = Formatters.startOfDayMillis(now)
        val dayEnd = Formatters.endOfDayMillis(now)
        when (filterMode) {
            "TODAY" -> appointments.filter { it.appointment.scheduledAt in dayStart..dayEnd }
            "UPCOMING" -> appointments.filter {
                it.appointment.scheduledAt >= dayStart &&
                    it.appointment.status == AppointmentStatus.SCHEDULED
            }
            else -> appointments
        }
    }

    Scaffold(
        topBar = {
            DashmeTopBar(
                title = "Appointments & Fittings",
                subtitle = "${appointments.count { it.appointment.status == AppointmentStatus.SCHEDULED }} scheduled",
                onBack = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (customers.isEmpty()) {
                        Toast.makeText(context, "Add a customer first before scheduling an appointment", Toast.LENGTH_LONG).show()
                    } else {
                        editing = null
                        showForm = true
                    }
                },
                containerColor = DeepPurple,
                contentColor = CoutureGold,
                modifier = Modifier.testTag("add_appointment_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Schedule Appointment")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("TODAY" to "Today", "UPCOMING" to "Upcoming", "ALL" to "All").forEach { (k, lbl) ->
                    FilterChip(
                        selected = filterMode == k,
                        onClick = { filterMode = k },
                        label = { Text(lbl) }
                    )
                }
            }

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.Event,
                    title = "No Appointments",
                    message = "Schedule fittings, alterations, consultations, and collection appointments with reminder alerts.",
                    actionLabel = if (customers.isNotEmpty()) "Schedule Appointment" else null,
                    onAction = {
                        editing = null
                        showForm = true
                    }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.appointment.id }) { item ->
                        val a = item.appointment
                        Card(
                            modifier = Modifier.clickable {
                                editing = a
                                showForm = true
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        AppointmentType.displayLabel(a.appointmentType),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    val (bg, fg) = when (a.status) {
                                        AppointmentStatus.COMPLETED -> StatusEmeraldBg to StatusEmerald
                                        AppointmentStatus.CANCELLED, AppointmentStatus.NO_SHOW -> StatusCrimsonBg to StatusCrimson
                                        else -> CoutureGoldSoft to DeepPurple
                                    }
                                    StatusPill(AppointmentStatus.displayLabel(a.status), bg, fg)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "${item.customer?.fullName ?: "Customer"} • ${Formatters.formatDateTime(a.scheduledAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RoyalPurple
                                )
                                if (item.order != null) {
                                    Text(
                                        "Order: ${item.order.orderNumber} (${item.order.garmentStyleName})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (a.notes.isNotBlank()) {
                                    Text(a.notes, style = MaterialTheme.typography.bodySmall)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (a.reminderEnabled) {
                                        Icon(
                                            Icons.Default.NotificationsActive,
                                            contentDescription = "Reminder Active",
                                            tint = RoyalPurple,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    IconButton(onClick = { deleteTarget = a }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete Appointment", tint = StatusCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        AppointmentFormDialog(
            existing = editing,
            customers = customers.map { it.id to "${it.fullName} (${it.customerNumber})" },
            orders = orders.map { Triple(it.order.id, it.order.customerId, "${it.order.orderNumber} - ${it.order.garmentStyleName}") },
            onDismiss = { showForm = false },
            onSave = { appt, custName ->
                if (appt.reminderEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                    if (!hasPerm) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                viewModel.saveAppointment(appt, custName) {
                    showForm = false
                    Toast.makeText(context, "Appointment saved", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    if (deleteTarget != null) {
        ConfirmDialog(
            title = "Delete Appointment?",
            message = "Remove this scheduled appointment?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteAppointment(deleteTarget!!.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun AppointmentFormDialog(
    existing: AppointmentEntity?,
    customers: List<Pair<Long, String>>,
    orders: List<Triple<Long, Long, String>>,
    onDismiss: () -> Unit,
    onSave: (AppointmentEntity, String) -> Unit
) {
    var customerId by remember { mutableStateOf(existing?.customerId ?: customers.firstOrNull()?.first ?: 0L) }
    var orderId by remember { mutableStateOf(existing?.orderId) }
    var type by remember { mutableStateOf(existing?.appointmentType ?: AppointmentType.FIRST_FITTING) }
    var status by remember { mutableStateOf(existing?.status ?: AppointmentStatus.SCHEDULED) }
    var scheduledAt by remember { mutableStateOf(existing?.scheduledAt ?: (System.currentTimeMillis() + 86_400_000L)) }
    var reminderEnabled by remember { mutableStateOf(existing?.reminderEnabled ?: true) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    val customerOrders = remember(orders, customerId) {
        listOf<Pair<Long?, String>>(null to "No linked order") +
            orders.filter { it.second == customerId }.map { it.first to it.third }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Schedule Appointment" else "Update Appointment") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val custLabel = customers.firstOrNull { it.first == customerId }?.second ?: "Select Customer"
                DropdownSelector(
                    label = "Customer *",
                    selectedLabel = custLabel,
                    options = customers,
                    onSelected = {
                        customerId = it
                        orderId = null
                    }
                )
                val orderLabel = customerOrders.firstOrNull { it.first == orderId }?.second ?: "No linked order"
                DropdownSelector(
                    label = "Related Order (Optional)",
                    selectedLabel = orderLabel,
                    options = customerOrders,
                    onSelected = { orderId = it }
                )
                DropdownSelector(
                    label = "Appointment Type",
                    selectedLabel = AppointmentType.displayLabel(type),
                    options = AppointmentType.all.map { it to AppointmentType.displayLabel(it) },
                    onSelected = { type = it }
                )
                DatePickerField(
                    label = "Date",
                    dateMillis = scheduledAt,
                    onDateSelected = { scheduledAt = it }
                )
                TimePickerField(
                    label = "Time",
                    dateTimeMillis = scheduledAt,
                    onTimeSelected = { h, m ->
                        val cal = Calendar.getInstance().apply {
                            timeInMillis = scheduledAt
                            set(Calendar.HOUR_OF_DAY, h)
                            set(Calendar.MINUTE, m)
                            set(Calendar.SECOND, 0)
                        }
                        scheduledAt = cal.timeInMillis
                    }
                )
                if (existing != null) {
                    DropdownSelector(
                        label = "Status",
                        selectedLabel = AppointmentStatus.displayLabel(status),
                        options = AppointmentStatus.all.map { it to AppointmentStatus.displayLabel(it) },
                        onSelected = { status = it }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Local Reminder Alert (1 hr before)", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    maxLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val custName = customers.firstOrNull { it.first == customerId }?.second ?: "Customer"
                    onSave(
                        (existing ?: AppointmentEntity(customerId = customerId)).copy(
                            customerId = customerId,
                            orderId = orderId,
                            appointmentType = type,
                            scheduledAt = scheduledAt,
                            status = status,
                            reminderEnabled = reminderEnabled,
                            notes = notes.trim()
                        ),
                        custName
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurple)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
