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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.entity.OrderItemEntity
import com.example.data.local.entity.OrderStatus
import com.example.data.local.entity.PaymentMethod
import com.example.data.local.entity.PaymentType
import com.example.data.repository.OrderCreationInput
import com.example.data.repository.OrderItemInput
import com.example.ui.components.DashmeTopBar
import com.example.ui.components.DatePickerField
import com.example.ui.components.DropdownSelector
import com.example.ui.components.EmptyStateView
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoutureGold
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusCrimsonBg
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusEmeraldBg
import com.example.ui.viewmodel.DashmeViewModel
import com.example.util.Formatters
import org.json.JSONArray
import java.io.File

@Composable
fun OrdersListScreen(
    viewModel: DashmeViewModel,
    onCreateOrder: () -> Unit,
    onOpenOrderDetail: (Long) -> Unit
) {
    val allOrders by viewModel.allOrders.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sym = settings.currencySymbol.ifBlank { "₦" }

    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var urgentOnly by remember { mutableStateOf(false) }
    var overdueOnly by remember { mutableStateOf(false) }

    val filtered = remember(allOrders, search, statusFilter, urgentOnly, overdueOnly) {
        val now = System.currentTimeMillis()
        allOrders.filter { od ->
            val q = search.trim().lowercase()
            val matchesQuery = q.isBlank() ||
                od.order.orderNumber.lowercase().contains(q) ||
                od.customer.fullName.lowercase().contains(q) ||
                od.order.garmentStyleName.lowercase().contains(q) ||
                od.order.garmentCategory.lowercase().contains(q)
            val matchesStatus = statusFilter == "ALL" || od.order.status == statusFilter
            val matchesUrgent = !urgentOnly || od.order.isUrgent
            val matchesOverdue = !overdueOnly || od.isOverdue(now)
            matchesQuery && matchesStatus && matchesUrgent && matchesOverdue
        }
    }

    Scaffold(
        topBar = {
            DashmeTopBar(
                title = "Orders",
                subtitle = "${allOrders.size} total orders"
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateOrder,
                containerColor = DeepPurple,
                contentColor = CoutureGold,
                modifier = Modifier.testTag("add_order_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create Order")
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
                placeholder = { Text("Search order no., customer, style, category...") },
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
                        selected = urgentOnly,
                        onClick = { urgentOnly = !urgentOnly },
                        label = { Text("Urgent") }
                    )
                }
                item {
                    FilterChip(
                        selected = overdueOnly,
                        onClick = { overdueOnly = !overdueOnly },
                        label = { Text("Overdue") }
                    )
                }
                item {
                    FilterChip(
                        selected = statusFilter == "ALL",
                        onClick = { statusFilter = "ALL" },
                        label = { Text("All Statuses") }
                    )
                }
                items(OrderStatus.allStatuses) { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = if (statusFilter == st) "ALL" else st },
                        label = { Text(OrderStatus.displayLabel(st)) }
                    )
                }
            }

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.Checkroom,
                    title = "No Garment Orders",
                    message = "Create a tailored order linked to a customer to track fabric, fittings, and payments.",
                    actionLabel = "Create Order",
                    onAction = onCreateOrder
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.order.id }) { od ->
                        val isOverdue = od.isOverdue()
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenOrderDetail(od.order.id) }
                                .testTag("order_card_${od.order.id}"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                1.dp,
                                if (isOverdue) StatusCrimson.copy(alpha = 0.5f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Text(
                                            od.order.garmentStyleName.ifBlank { od.order.garmentCategory },
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (od.order.isUrgent) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                Icons.Default.PriorityHigh,
                                                contentDescription = "Urgent",
                                                tint = StatusCrimson,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    OrderStatusPill(od.order.status)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "${od.customer.fullName} • ${od.order.orderNumber} • ${od.order.garmentCategory}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            "Due ${Formatters.formatDate(od.order.deliveryDate)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isOverdue) StatusCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (isOverdue) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            StatusPill("OVERDUE", StatusCrimsonBg, StatusCrimson)
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            "Total: ${Formatters.currency(od.order.agreedPrice, sym)}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            "Bal: ${Formatters.currency(od.outstandingBalance, sym)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (od.outstandingBalance > 0.0) StatusCrimson else StatusEmerald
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

private data class DraftOrderItem(
    val itemName: String,
    val category: String,
    val quantity: String,
    val unitPrice: String,
    val fabricDetails: String
)

@Composable
fun OrderFormScreen(
    initialCustomerId: Long,
    orderId: Long,
    viewModel: DashmeViewModel,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit
) {
    val context = LocalContext.current
    val customers by viewModel.activeCustomers.collectAsStateWithLifecycle()
    val categories by viewModel.garmentCategories.collectAsStateWithLifecycle()
    val staffList by viewModel.allStaff.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val allOrders by viewModel.allOrders.collectAsStateWithLifecycle()

    val existing = remember(allOrders, orderId) {
        allOrders.firstOrNull { it.order.id == orderId }
    }

    var selectedCustomerId by remember { mutableStateOf(initialCustomerId) }
    var garmentCategory by remember { mutableStateOf("GOWN / KAFTAN") }
    var styleName by remember { mutableStateOf("") }
    var styleDesc by remember { mutableStateOf("") }
    var fabricType by remember { mutableStateOf("") }
    var fabricColour by remember { mutableStateOf("") }
    var fabricQuantity by remember { mutableStateOf("") }
    var fabricSuppliedBy by remember { mutableStateOf("CUSTOMER") }
    var numberOfGarments by remember { mutableStateOf("1") }
    var sewingPrefs by remember { mutableStateOf("") }
    var specialInstr by remember { mutableStateOf("") }
    var agreedPrice by remember { mutableStateOf("") }
    var advancePayment by remember { mutableStateOf("") }
    var advanceMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var advanceRef by remember { mutableStateOf("") }
    var deliveryDate by remember {
        mutableStateOf(System.currentTimeMillis() + settings.defaultDeliveryDays.coerceAtLeast(1) * 86_400_000L)
    }
    var assignedStaffId by remember { mutableStateOf<Long?>(null) }
    var isUrgent by remember { mutableStateOf(false) }
    val referenceImages = remember { mutableStateListOf<String>() }
    val draftItems = remember { mutableStateListOf<DraftOrderItem>() }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(existing) {
        if (existing != null && !loaded) {
            selectedCustomerId = existing.order.customerId
            garmentCategory = existing.order.garmentCategory
            styleName = existing.order.garmentStyleName
            styleDesc = existing.order.styleDescription
            fabricType = existing.order.fabricType
            fabricColour = existing.order.fabricColour
            fabricQuantity = existing.order.fabricQuantity
            fabricSuppliedBy = existing.order.fabricSuppliedBy
            numberOfGarments = existing.order.numberOfGarments.toString()
            sewingPrefs = existing.order.sewingPreferences
            specialInstr = existing.order.specialInstructions
            agreedPrice = Formatters.formatMeasurementValue(existing.order.agreedPrice)
            deliveryDate = existing.order.deliveryDate
            assignedStaffId = existing.order.assignedStaffId
            isUrgent = existing.order.isUrgent
            referenceImages.clear()
            runCatching {
                val arr = JSONArray(existing.order.referenceImagesJson)
                for (i in 0 until arr.length()) referenceImages.add(arr.getString(i))
            }
            draftItems.clear()
            existing.items.forEach { itItem ->
                draftItems.add(
                    DraftOrderItem(
                        itemName = itItem.itemName,
                        category = itItem.garmentCategory,
                        quantity = itItem.quantity.toString(),
                        unitPrice = Formatters.formatMeasurementValue(itItem.unitPrice),
                        fabricDetails = itItem.fabricDetails
                    )
                )
            }
            loaded = true
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importPickedPhoto(uri, "orders") { path ->
                if (path != null) referenceImages.add(path)
            }
        }
    }

    val categoryOptions = remember(categories) {
        categories.map { it.name }.distinct().ifEmpty { listOf("GOWN / KAFTAN", "BLOUSE / TOP", "TROUSER", "TOP / SHIRT / SENATOR") }
    }

    Scaffold(
        topBar = {
            DashmeTopBar(
                title = if (orderId == 0L) "New Garment Order" else "Edit Order",
                subtitle = existing?.order?.orderNumber,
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
                val custLabel = customers.firstOrNull { it.id == selectedCustomerId }
                    ?.let { "${it.fullName} (${it.customerNumber})" } ?: "Select Customer *"
                DropdownSelector(
                    label = "Customer *",
                    selectedLabel = custLabel,
                    options = customers.map { it.id to "${it.fullName} (${it.customerNumber})" },
                    onSelected = { selectedCustomerId = it },
                    enabled = orderId == 0L && customers.isNotEmpty()
                )
            }

            item {
                DropdownSelector(
                    label = "Primary Garment Category",
                    selectedLabel = garmentCategory,
                    options = categoryOptions.map { it to it },
                    onSelected = { garmentCategory = it }
                )
            }

            item {
                OutlinedTextField(
                    value = styleName,
                    onValueChange = { styleName = it },
                    label = { Text("Garment Style / Title *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_style_input")
                )
            }

            item {
                OutlinedTextField(
                    value = styleDesc,
                    onValueChange = { styleDesc = it },
                    label = { Text("Style Description") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                SectionHeader("Fabric & Materials")
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = fabricType,
                        onValueChange = { fabricType = it },
                        label = { Text("Fabric Type") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fabricColour,
                        onValueChange = { fabricColour = it },
                        label = { Text("Colour") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = fabricQuantity,
                        onValueChange = { fabricQuantity = it },
                        label = { Text("Fabric Qty (e.g. 5 yards)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = numberOfGarments,
                        onValueChange = { numberOfGarments = it.filter { c -> c.isDigit() } },
                        label = { Text("No. of Garments") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Text("Fabric Supplied By", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(6.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("CUSTOMER" to "Customer", "SHOP" to "Dashme Couture Shop").forEachIndexed { idx, (k, lbl) ->
                        SegmentedButton(
                            selected = fabricSuppliedBy == k,
                            onClick = { fabricSuppliedBy = k },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2)
                        ) { Text(lbl) }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Garment Line Items (${draftItems.size})",
                    actionText = "+ Add Item",
                    onAction = {
                        draftItems.add(
                            DraftOrderItem(
                                itemName = styleName.ifBlank { "Garment ${draftItems.size + 1}" },
                                category = garmentCategory,
                                quantity = "1",
                                unitPrice = "",
                                fabricDetails = ""
                            )
                        )
                    }
                )
            }

            items(draftItems.size) { index ->
                val item = draftItems[index]
                Card(
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Item #${index + 1}", style = MaterialTheme.typography.labelLarge)
                            IconButton(onClick = { draftItems.removeAt(index) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove Item", tint = StatusCrimson)
                            }
                        }
                        OutlinedTextField(
                            value = item.itemName,
                            onValueChange = { draftItems[index] = item.copy(itemName = it) },
                            label = { Text("Item Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = item.quantity,
                                onValueChange = { draftItems[index] = item.copy(quantity = it.filter { c -> c.isDigit() }) },
                                label = { Text("Qty") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = item.unitPrice,
                                onValueChange = { draftItems[index] = item.copy(unitPrice = it.filter { c -> c.isDigit() || c == '.' }) },
                                label = { Text("Unit Price (${settings.currencySymbol})") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(2f)
                            )
                        }
                    }
                }
            }

            item {
                SectionHeader("Reference Photos")
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.height(88.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Add Reference Photo")
                                Text("Add Photo", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    items(referenceImages) { path ->
                        Box(modifier = Modifier.size(88.dp)) {
                            AsyncImage(
                                model = if (path.startsWith("content://")) path else File(path),
                                contentDescription = "Style Reference",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            IconButton(
                                onClick = { referenceImages.remove(path) },
                                modifier = Modifier.align(Alignment.TopEnd).size(26.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove", tint = StatusCrimson)
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = sewingPrefs,
                    onValueChange = { sewingPrefs = it },
                    label = { Text("Sewing Preferences (lining, zip, boning, etc.)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                OutlinedTextField(
                    value = specialInstr,
                    onValueChange = { specialInstr = it },
                    label = { Text("Special Instructions") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                SectionHeader("Pricing, Delivery & Assignment")
            }

            item {
                val itemsSum = draftItems.sumOf {
                    (it.quantity.toIntOrNull() ?: 1) * (it.unitPrice.toDoubleOrNull() ?: 0.0)
                }
                if (draftItems.isNotEmpty() && itemsSum > 0.0) {
                    TextButton(onClick = { agreedPrice = Formatters.formatMeasurementValue(itemsSum) }) {
                        Text("Use sum of items (${Formatters.currency(itemsSum, settings.currencySymbol)})")
                    }
                }
                OutlinedTextField(
                    value = agreedPrice,
                    onValueChange = { agreedPrice = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Agreed Total Price (${settings.currencySymbol}) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_price_input")
                )
            }

            if (orderId == 0L) {
                item {
                    OutlinedTextField(
                        value = advancePayment,
                        onValueChange = { advancePayment = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Advance Payment (${settings.currencySymbol}, optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("order_advance_input")
                    )
                    if ((advancePayment.toDoubleOrNull() ?: 0.0) > 0.0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        DropdownSelector(
                            label = "Advance Payment Method",
                            selectedLabel = PaymentMethod.displayLabel(advanceMethod),
                            options = PaymentMethod.all.map { it to PaymentMethod.displayLabel(it) },
                            onSelected = { advanceMethod = it }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = advanceRef,
                            onValueChange = { advanceRef = it },
                            label = { Text("Payment Reference (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                DatePickerField(
                    label = "Delivery Date",
                    dateMillis = deliveryDate,
                    onDateSelected = { deliveryDate = it }
                )
            }

            item {
                val staffOptions = listOf<Pair<Long?, String>>(null to "Unassigned") +
                    staffList.map { it.staff.id to "${it.staff.fullName} (${it.staff.role})" }
                val currentStaffLabel = staffOptions.firstOrNull { it.first == assignedStaffId }?.second ?: "Unassigned"
                DropdownSelector(
                    label = "Assigned Tailor / Apprentice",
                    selectedLabel = currentStaffLabel,
                    options = staffOptions,
                    onSelected = { assignedStaffId = it }
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Mark as Urgent Order", style = MaterialTheme.typography.titleSmall)
                        Text("Highlights order on dashboard and priority filters", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = isUrgent, onCheckedChange = { isUrgent = it })
                }
            }

            item {
                Button(
                    onClick = {
                        if (selectedCustomerId <= 0L) {
                            Toast.makeText(context, "Select a customer", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val priceVal = agreedPrice.toDoubleOrNull() ?: -1.0
                        if (styleName.isBlank() || priceVal < 0.0) {
                            Toast.makeText(context, "Enter garment style and valid agreed price", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val imgsJson = JSONArray(referenceImages.toList()).toString()
                        val itemInputs = draftItems.map {
                            OrderItemInput(
                                itemName = it.itemName.ifBlank { styleName },
                                garmentCategory = it.category,
                                quantity = it.quantity.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                                unitPrice = it.unitPrice.toDoubleOrNull() ?: 0.0,
                                fabricDetails = it.fabricDetails,
                                notes = ""
                            )
                        }
                        if (orderId == 0L) {
                            viewModel.createOrder(
                                OrderCreationInput(
                                    customerId = selectedCustomerId,
                                    garmentCategory = garmentCategory,
                                    garmentStyleName = styleName,
                                    styleDescription = styleDesc,
                                    fabricType = fabricType,
                                    fabricColour = fabricColour,
                                    fabricQuantity = fabricQuantity,
                                    fabricSuppliedBy = fabricSuppliedBy,
                                    numberOfGarments = numberOfGarments.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                                    sewingPreferences = sewingPrefs,
                                    specialInstructions = specialInstr,
                                    referenceImagesJson = imgsJson,
                                    agreedPrice = priceVal,
                                    advancePayment = advancePayment.toDoubleOrNull() ?: 0.0,
                                    advancePaymentMethod = advanceMethod,
                                    advancePaymentReference = advanceRef,
                                    deliveryDate = deliveryDate,
                                    assignedStaffId = assignedStaffId,
                                    isUrgent = isUrgent,
                                    items = itemInputs
                                )
                            ) { createdId ->
                                Toast.makeText(context, "Order created", Toast.LENGTH_SHORT).show()
                                onSaved(createdId)
                            }
                        } else if (existing != null) {
                            val updatedOrder = existing.order.copy(
                                garmentCategory = garmentCategory,
                                garmentStyleName = styleName,
                                styleDescription = styleDesc,
                                fabricType = fabricType,
                                fabricColour = fabricColour,
                                fabricQuantity = fabricQuantity,
                                fabricSuppliedBy = fabricSuppliedBy,
                                numberOfGarments = numberOfGarments.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                                sewingPreferences = sewingPrefs,
                                specialInstructions = specialInstr,
                                referenceImagesJson = imgsJson,
                                agreedPrice = priceVal,
                                deliveryDate = deliveryDate,
                                assignedStaffId = assignedStaffId,
                                isUrgent = isUrgent
                            )
                            val updatedItems = if (itemInputs.isNotEmpty()) {
                                itemInputs.map {
                                    OrderItemEntity(
                                        orderId = orderId,
                                        itemName = it.itemName,
                                        garmentCategory = it.garmentCategory,
                                        quantity = it.quantity,
                                        unitPrice = it.unitPrice,
                                        fabricDetails = it.fabricDetails,
                                        notes = it.notes
                                    )
                                }
                            } else null
                            viewModel.updateOrderDetails(updatedOrder, updatedItems) {
                                Toast.makeText(context, "Order updated", Toast.LENGTH_SHORT).show()
                                onSaved(orderId)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurple, contentColor = PureWhite),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_order_button")
                ) {
                    Text(if (orderId == 0L) "Create Order" else "Update Order")
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun OrderDetailScreen(
    orderId: Long,
    viewModel: DashmeViewModel,
    onBack: () -> Unit,
    onEditOrder: (Long, Long) -> Unit,
    onOpenCustomer: (Long) -> Unit,
    onOpenReceipt: (Long) -> Unit
) {
    val context = LocalContext.current
    val allOrders by viewModel.allOrders.collectAsStateWithLifecycle()
    val allPayments by viewModel.allPayments.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sym = settings.currencySymbol.ifBlank { "₦" }

    val orderDetails = remember(allOrders, orderId) {
        allOrders.firstOrNull { it.order.id == orderId }
    }
    val orderPayments = remember(allPayments, orderId) {
        allPayments.filter { it.payment.orderId == orderId }
    }

    var showStatusDialog by remember { mutableStateOf(false) }
    var showPaymentDialog by remember { mutableStateOf(false) }

    if (orderDetails == null) {
        Scaffold(topBar = { DashmeTopBar(title = "Order Details", onBack = onBack) }) { p ->
            Box(Modifier.fillMaxSize().padding(p), contentAlignment = Alignment.Center) {
                Text("Order not found.")
            }
        }
        return
    }

    val order = orderDetails.order
    val refPhotos = remember(order.referenceImagesJson) {
        runCatching {
            val arr = JSONArray(order.referenceImagesJson)
            (0 until arr.length()).map { arr.getString(it) }
        }.getOrDefault(emptyList())
    }

    Scaffold(
        topBar = {
            DashmeTopBar(
                title = order.orderNumber,
                subtitle = orderDetails.customer.fullName,
                onBack = onBack,
                actions = {
                    IconButton(onClick = { onEditOrder(order.customerId, order.id) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Order")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Order Summary Banner
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DeepPurple, contentColor = PureWhite),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                order.garmentStyleName,
                                style = MaterialTheme.typography.titleLarge.copy(color = PureWhite, fontWeight = FontWeight.Bold),
                                modifier = Modifier.weight(1f)
                            )
                            OrderStatusPill(order.status)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "${order.garmentCategory} • Qty: ${order.numberOfGarments}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.85f)
                        )
                        Text(
                            "Customer: ${orderDetails.customer.fullName} (Tap to view profile)",
                            style = MaterialTheme.typography.labelMedium,
                            color = CoutureGold,
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .clickable { onOpenCustomer(order.customerId) }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Agreed Price", style = MaterialTheme.typography.labelSmall, color = PureWhite.copy(alpha = 0.7f))
                                Text(Formatters.currency(order.agreedPrice, sym), style = MaterialTheme.typography.titleMedium.copy(color = PureWhite, fontWeight = FontWeight.Bold))
                            }
                            Column {
                                Text("Total Paid", style = MaterialTheme.typography.labelSmall, color = PureWhite.copy(alpha = 0.7f))
                                Text(Formatters.currency(orderDetails.totalPaid, sym), style = MaterialTheme.typography.titleMedium.copy(color = CoutureGold, fontWeight = FontWeight.Bold))
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Balance", style = MaterialTheme.typography.labelSmall, color = PureWhite.copy(alpha = 0.7f))
                                Text(Formatters.currency(orderDetails.outstandingBalance, sym), style = MaterialTheme.typography.titleMedium.copy(color = PureWhite, fontWeight = FontWeight.Bold))
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Due: ${Formatters.formatDate(order.deliveryDate)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (orderDetails.isOverdue()) CoutureGold else PureWhite
                            )
                            StatusPill(
                                label = orderDetails.paymentStatusLabel,
                                containerColor = if (orderDetails.outstandingBalance <= 0.0) StatusEmeraldBg else StatusAmberBg,
                                contentColor = if (orderDetails.outstandingBalance <= 0.0) StatusEmerald else StatusAmber
                            )
                        }
                    }
                }
            }

            // Action Buttons
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { showStatusDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("update_order_status_button")
                    ) {
                        Text("Update Status")
                    }
                    Button(
                        onClick = { showPaymentDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurple),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("record_order_payment_button")
                    ) {
                        Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Record Payment")
                    }
                }
            }

            // Production Workflow Progress
            item {
                SectionHeader("Production Workflow")
                Spacer(modifier = Modifier.height(8.dp))
                val currentIdx = OrderStatus.workflowSteps.indexOf(order.status)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(OrderStatus.workflowSteps.size) { idx ->
                        val step = OrderStatus.workflowSteps[idx]
                        val completed = currentIdx >= idx
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (completed) DeepPurple else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (completed) CoutureGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clickable {
                                viewModel.updateOrderStatus(order.id, step, "Updated via workflow stepper")
                            }
                        ) {
                            Text(
                                text = "${idx + 1}. ${OrderStatus.displayLabel(step)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Garment & Fabric Specs
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Garment & Fabric Details", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        if (order.styleDescription.isNotBlank()) Text("Style: ${order.styleDescription}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "Fabric: ${listOf(order.fabricType, order.fabricColour, order.fabricQuantity).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "Not specified" }} (${order.fabricSuppliedBy})",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (order.sewingPreferences.isNotBlank()) Text("Sewing Prefs: ${order.sewingPreferences}", style = MaterialTheme.typography.bodySmall)
                        if (order.specialInstructions.isNotBlank()) Text("Instructions: ${order.specialInstructions}", style = MaterialTheme.typography.bodySmall)
                        if (orderDetails.assignedStaff != null) {
                            Text("Assigned: ${orderDetails.assignedStaff.fullName}", style = MaterialTheme.typography.bodySmall, color = RoyalPurple)
                        }
                    }
                }
            }

            // Items
            if (orderDetails.items.isNotEmpty()) {
                item { SectionHeader("Garment Items (${orderDetails.items.size})") }
                items(orderDetails.items, key = { it.id }) { item ->
                    Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("${item.quantity}x ${item.itemName}", style = MaterialTheme.typography.titleSmall)
                                Text(item.garmentCategory, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                Formatters.currency(item.quantity * item.unitPrice, sym),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            // Reference Images
            if (refPhotos.isNotEmpty()) {
                item {
                    SectionHeader("Reference Photos")
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(refPhotos) { path ->
                            AsyncImage(
                                model = if (path.startsWith("content://")) path else File(path),
                                contentDescription = "Garment reference photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(110.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }
                    }
                }
            }

            // Payments & Receipts
            item { SectionHeader("Payments & Receipts (${orderPayments.size})") }
            if (orderPayments.isEmpty()) {
                item {
                    Text(
                        "No payments recorded for this order yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(orderPayments, key = { it.payment.id }) { p ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { p.receipt?.id?.let(onOpenReceipt) },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    p.receipt?.receiptNumber ?: PaymentType.displayLabel(p.payment.paymentType),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    "${PaymentMethod.displayLabel(p.payment.paymentMethod)} • ${Formatters.formatDate(p.payment.paymentDate)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    Formatters.currency(p.payment.amount, sym),
                                    style = MaterialTheme.typography.titleSmall.copy(color = StatusEmerald, fontWeight = FontWeight.Bold)
                                )
                                if (p.receipt != null) {
                                    Text("View Receipt", style = MaterialTheme.typography.labelSmall, color = RoyalPurple)
                                }
                            }
                        }
                    }
                }
            }

            // Status History
            item { SectionHeader("Order Status History") }
            items(orderDetails.statusHistory.sortedByDescending { it.changedAt }, key = { it.id }) { h ->
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(OrderStatus.displayLabel(h.status), style = MaterialTheme.typography.labelLarge)
                        Text(Formatters.formatDateTime(h.changedAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (h.notes.isNotBlank()) {
                        Text(h.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HorizontalDivider(modifier = Modifier.padding(top = 6.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                }
            }
        }
    }

    if (showStatusDialog) {
        var chosenStatus by remember { mutableStateOf(order.status) }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showStatusDialog = false },
            title = { Text("Update Production Status") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DropdownSelector(
                        label = "New Status",
                        selectedLabel = OrderStatus.displayLabel(chosenStatus),
                        options = OrderStatus.allStatuses.map { it to OrderStatus.displayLabel(it) },
                        onSelected = { chosenStatus = it }
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Progress Notes (Optional)") },
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateOrderStatus(order.id, chosenStatus, notes) {
                            showStatusDialog = false
                            Toast.makeText(context, "Status updated", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurple)
                ) { Text("Update") }
            },
            dismissButton = { TextButton(onClick = { showStatusDialog = false }) { Text("Cancel") } }
        )
    }

    if (showPaymentDialog) {
        RecordPaymentDialog(
            orderNumber = order.orderNumber,
            customerName = orderDetails.customer.fullName,
            outstandingBalance = orderDetails.outstandingBalance,
            currencySymbol = sym,
            onDismiss = { showPaymentDialog = false },
            onSubmit = { amount, method, type, date, ref, notes, confirmedOverpay ->
                viewModel.recordOrderPayment(
                    orderId = order.id,
                    amount = amount,
                    paymentMethod = method,
                    paymentType = type,
                    paymentDate = date,
                    reference = ref,
                    notes = notes,
                    overpaymentConfirmed = confirmedOverpay,
                    onReceiptGenerated = { receiptId ->
                        showPaymentDialog = false
                        Toast.makeText(context, "Payment recorded & receipt created", Toast.LENGTH_SHORT).show()
                        onOpenReceipt(receiptId)
                    },
                    onError = { err ->
                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                    }
                )
            }
        )
    }
}

@Composable
fun RecordPaymentDialog(
    orderNumber: String,
    customerName: String,
    outstandingBalance: Double,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSubmit: (
        amount: Double,
        method: String,
        type: String,
        date: Long,
        reference: String,
        notes: String,
        confirmedOverpay: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    var amountText by remember {
        mutableStateOf(if (outstandingBalance > 0.0) Formatters.formatMeasurementValue(outstandingBalance) else "")
    }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var paymentType by remember {
        mutableStateOf(if (outstandingBalance > 0.0) PaymentType.FINAL else PaymentType.INSTALMENT)
    }
    var paymentDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var reference by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var confirmOverpay by remember { mutableStateOf(false) }

    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
    val isOverpayment = parsedAmount > outstandingBalance + 0.001

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Payment • $orderNumber") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Client: $customerName\nOutstanding Balance: ${Formatters.currency(outstandingBalance, currencySymbol)}",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Amount ($currencySymbol) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("payment_amount_input")
                )
                DropdownSelector(
                    label = "Payment Method",
                    selectedLabel = PaymentMethod.displayLabel(method),
                    options = PaymentMethod.all.map { it to PaymentMethod.displayLabel(it) },
                    onSelected = { method = it }
                )
                DropdownSelector(
                    label = "Payment Type",
                    selectedLabel = PaymentType.displayLabel(paymentType),
                    options = PaymentType.all.map { it to PaymentType.displayLabel(it) },
                    onSelected = { paymentType = it }
                )
                DatePickerField(
                    label = "Payment Date",
                    dateMillis = paymentDate,
                    onDateSelected = { paymentDate = it }
                )
                OutlinedTextField(
                    value = reference,
                    onValueChange = { reference = it },
                    label = { Text("Reference / Transfer ID") },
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
                if (isOverpayment) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = confirmOverpay, onCheckedChange = { confirmOverpay = it })
                        Text(
                            "Amount exceeds outstanding balance. Confirm overpayment.",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusCrimson
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (parsedAmount <= 0.0) {
                        Toast.makeText(context, "Enter a valid payment amount", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (isOverpayment && !confirmOverpay) {
                        Toast.makeText(context, "Confirm overpayment checkbox to proceed", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    onSubmit(parsedAmount, method, paymentType, paymentDate, reference, notes, confirmOverpay)
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurple),
                modifier = Modifier.testTag("confirm_record_payment_button")
            ) { Text("Save & Issue Receipt") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
