package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.OrderStatus
import com.example.data.local.entity.PaymentMethod
import com.example.data.repository.CustomerDeleteOutcome
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.CustomerAvatar
import com.example.ui.components.DashmeTopBar
import com.example.ui.components.DropdownSelector
import com.example.ui.components.EmptyStateView
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoutureGold
import com.example.ui.theme.CoutureGoldSoft
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusCrimsonBg
import com.example.ui.theme.StatusEmerald
import com.example.ui.viewmodel.DashmeViewModel
import com.example.util.ExternalIntents
import com.example.util.Formatters
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.io.File

@Composable
fun CustomersListScreen(
    viewModel: DashmeViewModel,
    onAddCustomer: () -> Unit,
    onCustomerClick: (Long) -> Unit
) {
    val allCustomers by viewModel.allCustomers.collectAsStateWithLifecycle()
    val allOrders by viewModel.allOrders.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sym = settings.currencySymbol.ifBlank { "₦" }

    var query by remember { mutableStateOf("") }
    var sortAlpha by remember { mutableStateOf(true) }
    var showArchived by remember { mutableStateOf(false) }

    val filtered = remember(allCustomers, query, sortAlpha, showArchived) {
        val base = allCustomers.filter { showArchived || !it.isArchived }
            .filter { c ->
                val q = query.trim().lowercase()
                q.isBlank() ||
                    c.fullName.lowercase().contains(q) ||
                    c.customerNumber.lowercase().contains(q) ||
                    c.phoneNumber.lowercase().contains(q)
            }
        if (sortAlpha) base.sortedBy { it.fullName.lowercase() }
        else base.sortedByDescending { it.dateRegistered }
    }

    val balanceMap = remember(allOrders) {
        allOrders
            .filter { it.order.status != OrderStatus.CANCELLED }
            .groupBy { it.order.customerId }
            .mapValues { (_, list) -> list.sumOf { it.outstandingBalance } }
    }

    Scaffold(
        topBar = {
            DashmeTopBar(
                title = "Customers",
                subtitle = "${allCustomers.count { !it.isArchived }} active clients",
                actions = {
                    IconButton(
                        onClick = { sortAlpha = !sortAlpha },
                        modifier = Modifier.testTag("toggle_customer_sort")
                    ) {
                        Icon(
                            Icons.Default.SortByAlpha,
                            contentDescription = if (sortAlpha) "Sort by date" else "Sort A-Z"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddCustomer,
                containerColor = DeepPurple,
                contentColor = CoutureGold,
                modifier = Modifier.testTag("add_customer_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Customer")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search name, customer no., or phone...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("customer_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = sortAlpha,
                    onClick = { sortAlpha = true },
                    label = { Text("A - Z") }
                )
                FilterChip(
                    selected = !sortAlpha,
                    onClick = { sortAlpha = false },
                    label = { Text("Newest") }
                )
                FilterChip(
                    selected = showArchived,
                    onClick = { showArchived = !showArchived },
                    label = { Text("Archived") }
                )
            }

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.People,
                    title = if (query.isBlank()) "No customers yet" else "No matching customers",
                    message = if (query.isBlank()) {
                        "Register your tailoring clients to manage their measurements, orders, and payments."
                    } else {
                        "Try another name, customer number, or phone number."
                    },
                    actionLabel = if (query.isBlank()) "Add Customer" else null,
                    onAction = if (query.isBlank()) onAddCustomer else null
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { customer ->
                        val bal = balanceMap[customer.id] ?: 0.0
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onCustomerClick(customer.id) }
                                .testTag("customer_card_${customer.id}"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CustomerAvatar(
                                    name = customer.fullName,
                                    photoUri = customer.photoUri,
                                    size = 50.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = customer.fullName,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        if (customer.isArchived) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            StatusPill("Archived", StatusAmberBg, StatusAmber)
                                        }
                                    }
                                    Text(
                                        text = "${customer.customerNumber} • ${customer.phoneNumber}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (bal > 0.0) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Balance: ${Formatters.currency(bal, sym)}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = StatusCrimson,
                                                fontWeight = FontWeight.SemiBold
                                            )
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

@Composable
fun CustomerFormScreen(
    customerId: Long,
    viewModel: DashmeViewModel,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val allCustomers by viewModel.allCustomers.collectAsStateWithLifecycle()
    val existing = remember(allCustomers, customerId) {
        allCustomers.firstOrNull { it.id == customerId }
    }

    var fullName by remember(existing) { mutableStateOf(existing?.fullName ?: "") }
    var phone by remember(existing) { mutableStateOf(existing?.phoneNumber ?: "") }
    var whatsapp by remember(existing) { mutableStateOf(existing?.whatsappNumber ?: "") }
    var address by remember(existing) { mutableStateOf(existing?.address ?: "") }
    var gender by remember(existing) { mutableStateOf(existing?.gender ?: "") }
    var photoUri by remember(existing) { mutableStateOf(existing?.photoUri ?: "") }
    var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }
    var duplicateMatch by remember { mutableStateOf<CustomerEntity?>(null) }
    var showDuplicateWarning by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importPickedPhoto(uri, "customers") { localPath ->
                if (localPath != null) photoUri = localPath
            }
        }
    }

    fun performSave() {
        viewModel.saveCustomer(
            id = customerId,
            fullName = fullName,
            phoneNumber = phone,
            whatsappNumber = whatsapp.ifBlank { phone },
            address = address,
            gender = gender,
            photoUri = photoUri,
            notes = notes,
            onSaved = { savedId ->
                Toast.makeText(context, "Customer saved", Toast.LENGTH_SHORT).show()
                onSaved(savedId)
            }
        )
    }

    Scaffold(
        topBar = {
            DashmeTopBar(
                title = if (customerId == 0L) "New Customer" else "Edit Customer",
                subtitle = existing?.customerNumber,
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CustomerAvatar(
                    name = fullName.ifBlank { "D" },
                    photoUri = photoUri,
                    size = 76.dp
                )
                Column {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (photoUri.isBlank()) "Add Photo" else "Change Photo")
                    }
                    if (photoUri.isNotBlank()) {
                        TextButton(onClick = { photoUri = "" }) {
                            Text("Remove Photo", color = StatusCrimson)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("Full Name *") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("customer_name_input")
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone Number *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("customer_phone_input")
            )

            OutlinedTextField(
                value = whatsapp,
                onValueChange = { whatsapp = it },
                label = { Text("WhatsApp Number (defaults to phone)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            DropdownSelector(
                label = "Gender (Optional)",
                selectedLabel = gender.ifBlank { "Unspecified" },
                options = listOf(
                    "" to "Unspecified",
                    "Female" to "Female",
                    "Male" to "Male",
                    "Other" to "Other"
                ),
                onSelected = { gender = it }
            )

            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Address") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Customer Style / Fit Notes") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = {
                    if (fullName.isBlank() || phone.isBlank()) {
                        Toast.makeText(context, "Full name and phone number are required", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    scope.launch {
                        val dup = viewModel.findDuplicatePhoneCustomer(phone, customerId)
                        if (dup != null) {
                            duplicateMatch = dup
                            showDuplicateWarning = true
                        } else {
                            performSave()
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurple, contentColor = PureWhite),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_customer_button")
            ) {
                Text(if (customerId == 0L) "Save Customer" else "Update Customer")
            }
        }
    }

    if (showDuplicateWarning && duplicateMatch != null) {
        AlertDialog(
            onDismissRequest = { showDuplicateWarning = false },
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = StatusAmber) },
            title = { Text("Duplicate Phone Number") },
            text = {
                Text(
                    "Phone number ${phone.trim()} is already registered to ${duplicateMatch!!.fullName} (${duplicateMatch!!.customerNumber}). Do you still want to save this record?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDuplicateWarning = false
                        performSave()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurple)
                ) {
                    Text("Save Anyway")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDuplicateWarning = false }) {
                    Text("Review")
                }
            }
        )
    }
}

@Composable
fun CustomerDetailScreen(
    customerId: Long,
    viewModel: DashmeViewModel,
    onBack: () -> Unit,
    onEditCustomer: (Long) -> Unit,
    onAddMeasurement: (Long) -> Unit,
    onEditMeasurement: (Long, Long) -> Unit,
    onCopyMeasurement: (Long, Long) -> Unit,
    onCreateOrder: (Long) -> Unit,
    onOpenOrderDetail: (Long) -> Unit,
    onOpenReceipt: (Long) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val allCustomers by viewModel.allCustomers.collectAsStateWithLifecycle()
    val allMeasurements by viewModel.allMeasurements.collectAsStateWithLifecycle()
    val allOrders by viewModel.allOrders.collectAsStateWithLifecycle()
    val allPayments by viewModel.allPayments.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sym = settings.currencySymbol.ifBlank { "₦" }

    val customer = remember(allCustomers, customerId) {
        allCustomers.firstOrNull { it.id == customerId }
    }
    val measurements = remember(allMeasurements, customerId) {
        allMeasurements.filter { it.measurement.customerId == customerId }
    }
    val orders = remember(allOrders, customerId) {
        allOrders.filter { it.order.customerId == customerId }
    }
    val payments = remember(allPayments, customerId) {
        allPayments.filter { it.payment.customerId == customerId }
    }

    val garmentPhotos = remember(orders) {
        orders.flatMap { orderDetails ->
            runCatching {
                val arr = JSONArray(orderDetails.order.referenceImagesJson)
                (0 until arr.length()).map { arr.getString(it) to orderDetails.order.garmentStyleName }
            }.getOrDefault(emptyList())
        }
    }

    val totalOutstanding = remember(orders) {
        orders.filter { it.order.status != OrderStatus.CANCELLED }.sumOf { it.outstandingBalance }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var hasFinancialHistory by remember { mutableStateOf(false) }

    LaunchedEffect(customerId, orders.size, payments.size) {
        hasFinancialHistory = viewModel.repository.hasCustomerFinancialOrOrderHistory(customerId)
    }

    if (customer == null) {
        Scaffold(topBar = { DashmeTopBar(title = "Customer", onBack = onBack) }) { p ->
            Box(Modifier.fillMaxSize().padding(p), contentAlignment = Alignment.Center) {
                Text("Customer not found.")
            }
        }
        return
    }

    Scaffold(
        topBar = {
            DashmeTopBar(
                title = customer.fullName,
                subtitle = customer.customerNumber,
                onBack = onBack,
                actions = {
                    IconButton(onClick = { onEditCustomer(customerId) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Customer")
                    }
                    if (customer.isArchived) {
                        IconButton(onClick = { viewModel.unarchiveCustomer(customerId) }) {
                            Icon(Icons.Default.Unarchive, contentDescription = "Restore Customer")
                        }
                    } else {
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(
                                if (hasFinancialHistory) Icons.Default.Archive else Icons.Default.Delete,
                                contentDescription = if (hasFinancialHistory) "Archive Customer" else "Delete Customer"
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Header Profile Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = DeepPurple, contentColor = PureWhite)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CustomerAvatar(name = customer.fullName, photoUri = customer.photoUri, size = 60.dp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                customer.fullName,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, color = PureWhite)
                            )
                            Text(
                                "${customer.customerNumber} • Reg: ${Formatters.formatDate(customer.dateRegistered)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CoutureGoldSoft
                            )
                            if (customer.address.isNotBlank()) {
                                Text(
                                    customer.address,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PureWhite.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { ExternalIntents.dialPhone(context, customer.phoneNumber) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                            border = BorderStroke(1.dp, CoutureGold.copy(alpha = 0.6f))
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Call")
                        }
                        OutlinedButton(
                            onClick = {
                                ExternalIntents.openWhatsApp(
                                    context,
                                    customer.whatsappNumber.ifBlank { customer.phoneNumber },
                                    "Hello ${customer.fullName}, greeting from ${settings.businessName}."
                                )
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CoutureGold),
                            border = BorderStroke(1.dp, CoutureGold)
                        ) {
                            Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("WhatsApp")
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Balance", style = MaterialTheme.typography.labelSmall, color = CoutureGoldSoft)
                            Text(
                                Formatters.currency(totalOutstanding, sym),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = if (totalOutstanding > 0.0) CoutureGold else PureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                    if (customer.notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Notes: ${customer.notes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Measures (${measurements.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Orders (${orders.size})") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Payments (${payments.size})") })
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Photos (${garmentPhotos.size})") })
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Button(
                                onClick = { onAddMeasurement(customerId) },
                                colors = ButtonDefaults.buttonColors(containerColor = DeepPurple),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("add_measurement_button")
                            ) {
                                Icon(Icons.Default.Straighten, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Record New Measurements")
                            }
                        }
                        if (measurements.isEmpty()) {
                            item {
                                EmptyStateView(
                                    icon = Icons.Default.Straighten,
                                    title = "No Measurements Recorded",
                                    message = "Save male or female garment measurements in inches or centimetres."
                                )
                            }
                        } else {
                            items(measurements, key = { it.measurement.id }) { m ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    "${m.measurement.profileGender} • ${m.measurement.garmentCategoryName}",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                                )
                                                Text(
                                                    "${Formatters.formatDate(m.measurement.recordedAt)} • Unit: ${m.measurement.unit}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Row {
                                                IconButton(
                                                    onClick = { onCopyMeasurement(customerId, m.measurement.id) },
                                                    modifier = Modifier.testTag("copy_measurement_${m.measurement.id}")
                                                ) {
                                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy to New Record", tint = RoyalPurple)
                                                }
                                                IconButton(onClick = { onEditMeasurement(customerId, m.measurement.id) }) {
                                                    Icon(Icons.Default.Edit, contentDescription = "Edit Measurement", tint = DeepPurple)
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        val nonZero = m.fields.filter { it.value > 0.0 }
                                        val unitLabel = if (m.measurement.unit == "CM") "cm" else "in"
                                        Text(
                                            text = if (nonZero.isEmpty()) "No values entered yet"
                                            else nonZero.joinToString("  •  ") {
                                                "${it.fieldName}: ${Formatters.formatMeasurementValue(it.value)} $unitLabel"
                                            },
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        if (m.measurement.fittingNotes.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                "Fit notes: ${m.measurement.fittingNotes}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = RoyalPurple
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Button(
                                onClick = { onCreateOrder(customerId) },
                                colors = ButtonDefaults.buttonColors(containerColor = DeepPurple),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Create Order for ${customer.fullName}")
                            }
                        }
                        items(orders, key = { it.order.id }) { o ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenOrderDetail(o.order.id) },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(o.order.garmentStyleName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        OrderStatusPill(o.order.status)
                                    }
                                    Text(
                                        "${o.order.orderNumber} • Due ${Formatters.formatDate(o.order.deliveryDate)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "Price: ${Formatters.currency(o.order.agreedPrice, sym)}  |  Paid: ${Formatters.currency(o.totalPaid, sym)}  |  Bal: ${Formatters.currency(o.outstandingBalance, sym)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DeepPurple
                                    )
                                }
                            }
                        }
                    }
                }
                2 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (payments.isEmpty()) {
                            item {
                                Text(
                                    "No payments recorded for this customer yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(payments, key = { it.payment.id }) { p ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { p.receipt?.id?.let(onOpenReceipt) },
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                p.receipt?.receiptNumber ?: "Payment",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                "${p.order?.orderNumber ?: ""} • ${PaymentMethod.displayLabel(p.payment.paymentMethod)} • ${Formatters.formatDate(p.payment.paymentDate)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            Formatters.currency(p.payment.amount, sym),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                color = StatusEmerald,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    if (garmentPhotos.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Default.CameraAlt,
                            title = "No Garment Photos",
                            message = "Reference images added to this customer's orders will appear here."
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(garmentPhotos.chunked(2)) { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    pair.forEach { (path, title) ->
                                        Card(modifier = Modifier.weight(1f)) {
                                            Column {
                                                AsyncImage(
                                                    model = if (path.startsWith("content://")) path else File(path),
                                                    contentDescription = title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(140.dp)
                                                )
                                                Text(
                                                    title,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(8.dp),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        ConfirmDialog(
            title = if (hasFinancialHistory) "Archive Customer?" else "Delete Customer?",
            message = if (hasFinancialHistory) {
                "${customer.fullName} has existing orders or financial receipts. Archiving hides them from active lists while safely preserving all historical financial and measurement records."
            } else {
                "Are you sure you want to permanently delete ${customer.fullName}? This cannot be undone."
            },
            confirmLabel = if (hasFinancialHistory) "Archive" else "Delete",
            isDestructive = !hasFinancialHistory,
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteOrArchiveCustomer(customerId) { outcome ->
                    val msg = when (outcome) {
                        CustomerDeleteOutcome.ArchivedDueToHistory -> "Customer archived (history preserved)"
                        CustomerDeleteOutcome.Deleted -> "Customer deleted"
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    onBack()
                }
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}
