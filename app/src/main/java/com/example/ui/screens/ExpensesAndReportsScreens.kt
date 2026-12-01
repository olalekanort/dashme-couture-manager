package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.entity.AttendanceStatus
import com.example.data.local.entity.ExpenseCategory
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.InventoryCategory
import com.example.data.local.entity.OrderStatus
import com.example.data.local.entity.PaymentMethod
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.DashmeTopBar
import com.example.ui.components.DatePickerField
import com.example.ui.components.DropdownSelector
import com.example.ui.components.EmptyStateView
import com.example.ui.components.KpiCard
import com.example.ui.theme.CoutureGold
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.viewmodel.DashmeViewModel
import com.example.util.Formatters
import com.example.util.PdfAndCsvExporter
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ExpensesScreen(
    viewModel: DashmeViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val expenses by viewModel.allExpenses.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sym = settings.currencySymbol.ifBlank { "₦" }

    var periodFilter by remember { mutableStateOf("MONTH") }
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ExpenseEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<ExpenseEntity?>(null) }

    val now = System.currentTimeMillis()
    val dayStart = Formatters.startOfDayMillis(now)
    val weekStart = Formatters.startOfWeekMillis(now)
    val monthStart = Formatters.startOfMonthMillis(now)

    val dailyTotal = remember(expenses) { expenses.filter { it.expenseDate >= dayStart }.sumOf { it.amount } }
    val weeklyTotal = remember(expenses) { expenses.filter { it.expenseDate >= weekStart }.sumOf { it.amount } }
    val monthlyTotal = remember(expenses) { expenses.filter { it.expenseDate >= monthStart }.sumOf { it.amount } }

    val filtered = remember(expenses, periodFilter) {
        when (periodFilter) {
            "TODAY" -> expenses.filter { it.expenseDate >= dayStart }
            "WEEK" -> expenses.filter { it.expenseDate >= weekStart }
            "MONTH" -> expenses.filter { it.expenseDate >= monthStart }
            else -> expenses
        }
    }

    Scaffold(
        topBar = {
            DashmeTopBar(
                title = "Business Expenses",
                subtitle = "${expenses.size} recorded entries",
                onBack = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editing = null
                    showForm = true
                },
                containerColor = DeepPurple,
                contentColor = CoutureGold,
                modifier = Modifier.testTag("add_expense_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Expense")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiCard(
                        title = "Today",
                        value = Formatters.currency(dailyTotal, sym),
                        icon = Icons.Default.TrendingDown,
                        accentColor = StatusAmber,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "This Week",
                        value = Formatters.currency(weeklyTotal, sym),
                        icon = Icons.Default.TrendingDown,
                        accentColor = RoyalPurple,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "This Month",
                        value = Formatters.currency(monthlyTotal, sym),
                        icon = Icons.Default.TrendingDown,
                        accentColor = StatusCrimson,
                        modifier = Modifier.weight(1f)
                    )
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Recorded Net Income (Month): ${Formatters.currency(metrics.netRecordedIncomeMonth, sym)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "Net recorded income = Payments received − Recorded expenses (Recorded cash movement, not audited profit).",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("TODAY" to "Today", "WEEK" to "Week", "MONTH" to "Month", "ALL" to "All").forEach { (k, lbl) ->
                    FilterChip(
                        selected = periodFilter == k,
                        onClick = { periodFilter = k },
                        label = { Text(lbl) }
                    )
                }
            }

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.ReceiptLong,
                    title = "No Expenses Recorded",
                    message = "Track fabric purchases, electricity, rent, staff payments, repairs, and packaging.",
                    actionLabel = "Record Expense",
                    onAction = {
                        editing = null
                        showForm = true
                    }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { exp ->
                        Card(
                            modifier = Modifier.clickable {
                                editing = exp
                                showForm = true
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (exp.receiptPhotoUri.isNotBlank() && File(exp.receiptPhotoUri).exists()) {
                                    AsyncImage(
                                        model = File(exp.receiptPhotoUri),
                                        contentDescription = "Receipt photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(exp.description, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        "${ExpenseCategory.displayLabel(exp.category)} • ${Formatters.formatDate(exp.expenseDate)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    Formatters.currency(exp.amount, sym),
                                    style = MaterialTheme.typography.titleSmall.copy(color = StatusCrimson, fontWeight = FontWeight.Bold)
                                )
                                IconButton(onClick = { deleteTarget = exp }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete Expense", tint = StatusCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        ExpenseFormDialog(
            existing = editing,
            currencySymbol = sym,
            viewModel = viewModel,
            onDismiss = { showForm = false },
            onSave = { exp ->
                viewModel.saveExpense(exp) {
                    showForm = false
                    Toast.makeText(context, "Expense saved", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    if (deleteTarget != null) {
        ConfirmDialog(
            title = "Delete Expense?",
            message = "Remove '${deleteTarget!!.description}' from expense records?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteExpense(deleteTarget!!.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun ExpenseFormDialog(
    existing: ExpenseEntity?,
    currencySymbol: String,
    viewModel: DashmeViewModel,
    onDismiss: () -> Unit,
    onSave: (ExpenseEntity) -> Unit
) {
    val context = LocalContext.current
    var category by remember { mutableStateOf(existing?.category ?: ExpenseCategory.FABRIC_PURCHASES) }
    var amountText by remember { mutableStateOf(existing?.let { Formatters.formatMeasurementValue(it.amount) } ?: "") }
    var dateMillis by remember { mutableStateOf(existing?.expenseDate ?: System.currentTimeMillis()) }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var photoUri by remember { mutableStateOf(existing?.receiptPhotoUri ?: "") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            viewModel.importPickedPhoto(uri, "expenses") { path ->
                if (path != null) photoUri = path
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Record Business Expense" else "Edit Expense") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DropdownSelector(
                    label = "Category",
                    selectedLabel = ExpenseCategory.displayLabel(category),
                    options = ExpenseCategory.all.map { it to ExpenseCategory.displayLabel(it) },
                    onSelected = { category = it }
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Amount ($currencySymbol) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("expense_amount_input")
                )
                DatePickerField(
                    label = "Expense Date",
                    dateMillis = dateMillis,
                    onDateSelected = { dateMillis = it }
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description *") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("expense_desc_input")
                )
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (photoUri.isBlank()) "Attach Receipt Photo (Optional)" else "Receipt Attached ✓")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (amt <= 0.0 || description.isBlank()) {
                        Toast.makeText(context, "Enter amount and description", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    onSave(
                        (existing ?: ExpenseEntity(amount = amt, description = description)).copy(
                            category = category,
                            amount = amt,
                            expenseDate = dateMillis,
                            description = description.trim(),
                            receiptPhotoUri = photoUri
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurple),
                modifier = Modifier.testTag("save_expense_button")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

enum class ReportType(val title: String) {
    CUSTOMERS("Customers"),
    ORDERS("Orders"),
    COMPLETED_GARMENTS("Completed Garments"),
    PENDING_WORK("Pending Work"),
    OVERDUE_ORDERS("Overdue Orders"),
    CUSTOMER_BALANCES("Customer Balances"),
    PAYMENTS_RECEIVED("Payments Received"),
    REVENUE("Order Revenue"),
    EXPENSES("Business Expenses"),
    NET_CASH_MOVEMENT("Recorded Net Cash Movement"),
    INVENTORY("Inventory Stock"),
    APPRENTICE_ATTENDANCE("Apprentice Attendance")
}

private data class GeneratedReport(
    val title: String,
    val subtitle: String,
    val headers: List<String>,
    val rows: List<List<String>>,
    val summary: List<Pair<String, String>>
)

@Composable
fun ReportsScreen(
    viewModel: DashmeViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val customers by viewModel.activeCustomers.collectAsStateWithLifecycle()
    val orders by viewModel.allOrders.collectAsStateWithLifecycle()
    val payments by viewModel.allPayments.collectAsStateWithLifecycle()
    val expenses by viewModel.allExpenses.collectAsStateWithLifecycle()
    val inventory by viewModel.inventoryItems.collectAsStateWithLifecycle()
    val staff by viewModel.allStaff.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sym = settings.currencySymbol.ifBlank { "₦" }

    var selectedReport by remember { mutableStateOf(ReportType.ORDERS) }
    var rangeMode by remember { mutableStateOf("MONTH") } // DAY, WEEK, MONTH, CUSTOM
    var customStart by remember { mutableStateOf(Formatters.startOfMonthMillis()) }
    var customEnd by remember { mutableStateOf(Formatters.endOfDayMillis()) }

    val (rangeStart, rangeEnd) = remember(rangeMode, customStart, customEnd) {
        val now = System.currentTimeMillis()
        when (rangeMode) {
            "DAY" -> Formatters.startOfDayMillis(now) to Formatters.endOfDayMillis(now)
            "WEEK" -> Formatters.startOfWeekMillis(now) to Formatters.endOfDayMillis(now)
            "MONTH" -> Formatters.startOfMonthMillis(now) to Formatters.endOfDayMillis(now)
            else -> Formatters.startOfDayMillis(customStart) to Formatters.endOfDayMillis(customEnd)
        }
    }

    val report = remember(
        selectedReport, rangeStart, rangeEnd,
        customers, orders, payments, expenses, inventory, staff, sym
    ) {
        val sub = "${Formatters.formatDate(rangeStart)} - ${Formatters.formatDate(rangeEnd)}"
        when (selectedReport) {
            ReportType.CUSTOMERS -> {
                val filtered = customers.filter { it.dateRegistered in rangeStart..rangeEnd }
                GeneratedReport(
                    title = selectedReport.title,
                    subtitle = sub,
                    headers = listOf("Code", "Name", "Phone", "Registered"),
                    rows = filtered.map { listOf(it.customerNumber, it.fullName, it.phoneNumber, Formatters.formatDate(it.dateRegistered)) },
                    summary = listOf("Total Customers in Range" to filtered.size.toString())
                )
            }
            ReportType.ORDERS -> {
                val filtered = orders.filter { it.order.dateReceived in rangeStart..rangeEnd }
                GeneratedReport(
                    title = selectedReport.title,
                    subtitle = sub,
                    headers = listOf("Order No", "Customer", "Style", "Status", "Agreed"),
                    rows = filtered.map {
                        listOf(it.order.orderNumber, it.customer.fullName, it.order.garmentStyleName, OrderStatus.displayLabel(it.order.status), Formatters.currency(it.order.agreedPrice, sym))
                    },
                    summary = listOf(
                        "Total Orders" to filtered.size.toString(),
                        "Total Order Value" to Formatters.currency(filtered.sumOf { it.order.agreedPrice }, sym)
                    )
                )
            }
            ReportType.COMPLETED_GARMENTS -> {
                val filtered = orders.filter {
                    (it.order.status == OrderStatus.READY_FOR_COLLECTION || it.order.status == OrderStatus.DELIVERED) &&
                        it.order.updatedAt in rangeStart..rangeEnd
                }
                GeneratedReport(
                    title = selectedReport.title,
                    subtitle = sub,
                    headers = listOf("Order No", "Customer", "Garment", "Qty", "Status"),
                    rows = filtered.map {
                        listOf(it.order.orderNumber, it.customer.fullName, it.order.garmentStyleName, it.order.numberOfGarments.toString(), OrderStatus.displayLabel(it.order.status))
                    },
                    summary = listOf(
                        "Completed Orders" to filtered.size.toString(),
                        "Total Garments" to filtered.sumOf { it.order.numberOfGarments }.toString()
                    )
                )
            }
            ReportType.PENDING_WORK -> {
                val filtered = orders.filter {
                    it.order.status != OrderStatus.DELIVERED &&
                        it.order.status != OrderStatus.CANCELLED &&
                        it.order.dateReceived in rangeStart..rangeEnd
                }
                GeneratedReport(
                    title = selectedReport.title,
                    subtitle = sub,
                    headers = listOf("Order No", "Customer", "Stage", "Due Date", "Assigned"),
                    rows = filtered.map {
                        listOf(it.order.orderNumber, it.customer.fullName, OrderStatus.displayLabel(it.order.status), Formatters.formatDate(it.order.deliveryDate), it.assignedStaff?.fullName ?: "Unassigned")
                    },
                    summary = listOf("Pending Work Orders" to filtered.size.toString())
                )
            }
            ReportType.OVERDUE_ORDERS -> {
                val now = System.currentTimeMillis()
                val filtered = orders.filter { it.isOverdue(now) && it.order.deliveryDate in rangeStart..rangeEnd }
                GeneratedReport(
                    title = selectedReport.title,
                    subtitle = sub,
                    headers = listOf("Order No", "Customer", "Style", "Due Date", "Balance"),
                    rows = filtered.map {
                        listOf(it.order.orderNumber, it.customer.fullName, it.order.garmentStyleName, Formatters.formatDate(it.order.deliveryDate), Formatters.currency(it.outstandingBalance, sym))
                    },
                    summary = listOf("Overdue Orders" to filtered.size.toString())
                )
            }
            ReportType.CUSTOMER_BALANCES -> {
                val filtered = orders.filter { it.order.status != OrderStatus.CANCELLED && it.outstandingBalance > 0.0 }
                GeneratedReport(
                    title = selectedReport.title,
                    subtitle = "Active Outstanding Balances",
                    headers = listOf("Order No", "Customer", "Agreed", "Paid", "Balance"),
                    rows = filtered.map {
                        listOf(it.order.orderNumber, it.customer.fullName, Formatters.currency(it.order.agreedPrice, sym), Formatters.currency(it.totalPaid, sym), Formatters.currency(it.outstandingBalance, sym))
                    },
                    summary = listOf("Total Outstanding" to Formatters.currency(filtered.sumOf { it.outstandingBalance }, sym))
                )
            }
            ReportType.PAYMENTS_RECEIVED -> {
                val filtered = payments.filter { it.payment.paymentDate in rangeStart..rangeEnd }
                GeneratedReport(
                    title = selectedReport.title,
                    subtitle = sub,
                    headers = listOf("Receipt", "Customer", "Order", "Method", "Amount"),
                    rows = filtered.map {
                        listOf(it.receipt?.receiptNumber ?: "—", it.customer?.fullName ?: "—", it.order?.orderNumber ?: "—", PaymentMethod.displayLabel(it.payment.paymentMethod), Formatters.currency(it.payment.amount, sym))
                    },
                    summary = listOf(
                        "Payment Count" to filtered.size.toString(),
                        "Total Received" to Formatters.currency(filtered.sumOf { it.payment.amount }, sym)
                    )
                )
            }
            ReportType.REVENUE -> {
                val filtered = orders.filter { it.order.status != OrderStatus.CANCELLED && it.order.dateReceived in rangeStart..rangeEnd }
                GeneratedReport(
                    title = selectedReport.title,
                    subtitle = sub,
                    headers = listOf("Order No", "Customer", "Date", "Order Value", "Collected"),
                    rows = filtered.map {
                        listOf(it.order.orderNumber, it.customer.fullName, Formatters.formatDate(it.order.dateReceived), Formatters.currency(it.order.agreedPrice, sym), Formatters.currency(it.totalPaid, sym))
                    },
                    summary = listOf(
                        "Total Order Revenue Value" to Formatters.currency(filtered.sumOf { it.order.agreedPrice }, sym),
                        "Cash Collected" to Formatters.currency(filtered.sumOf { it.totalPaid }, sym)
                    )
                )
            }
            ReportType.EXPENSES -> {
                val filtered = expenses.filter { it.expenseDate in rangeStart..rangeEnd }
                GeneratedReport(
                    title = selectedReport.title,
                    subtitle = sub,
                    headers = listOf("Date", "Category", "Description", "Amount"),
                    rows = filtered.map {
                        listOf(Formatters.formatDate(it.expenseDate), ExpenseCategory.displayLabel(it.category), it.description, Formatters.currency(it.amount, sym))
                    },
                    summary = listOf("Total Expenses" to Formatters.currency(filtered.sumOf { it.amount }, sym))
                )
            }
            ReportType.NET_CASH_MOVEMENT -> {
                val payIn = payments.filter { it.payment.paymentDate in rangeStart..rangeEnd }.sumOf { it.payment.amount }
                val expOut = expenses.filter { it.expenseDate in rangeStart..rangeEnd }.sumOf { it.amount }
                val net = payIn - expOut
                GeneratedReport(
                    title = selectedReport.title,
                    subtitle = "$sub (Recorded cash movement, not audited profit)",
                    headers = listOf("Metric", "Amount"),
                    rows = listOf(
                        listOf("Total Payments Received", Formatters.currency(payIn, sym)),
                        listOf("Total Recorded Expenses", Formatters.currency(expOut, sym)),
                        listOf("Net Recorded Cash Movement", Formatters.currency(net, sym))
                    ),
                    summary = listOf("Recorded Net Cash Movement" to Formatters.currency(net, sym))
                )
            }
            ReportType.INVENTORY -> {
                GeneratedReport(
                    title = selectedReport.title,
                    subtitle = "Current Stock Levels",
                    headers = listOf("Item", "Category", "Qty", "Min Level", "Status"),
                    rows = inventory.map {
                        listOf(it.item.itemName, InventoryCategory.displayLabel(it.item.category), "${Formatters.formatMeasurementValue(it.item.quantity)} ${it.item.unit}", Formatters.formatMeasurementValue(it.item.minimumStockLevel), if (it.isLowStock) "LOW" else "OK")
                    },
                    summary = listOf(
                        "Total Items" to inventory.size.toString(),
                        "Low Stock Items" to inventory.count { it.isLowStock }.toString()
                    )
                )
            }
            ReportType.APPRENTICE_ATTENDANCE -> {
                val attRows = staff.flatMap { swd ->
                    swd.attendance.filter { it.dateMillis in rangeStart..rangeEnd }.map { att ->
                        listOf(
                            swd.staff.fullName,
                            Formatters.formatDate(att.dateMillis),
                            AttendanceStatus.displayLabel(att.status),
                            Formatters.formatMinutesOfDay(att.checkInTimeMinutes),
                            if (att.fineConfirmedByOwner) Formatters.currency(att.fineAmount, sym) else "—"
                        )
                    }
                }
                GeneratedReport(
                    title = selectedReport.title,
                    subtitle = sub,
                    headers = listOf("Staff", "Date", "Status", "Check-In", "Confirmed Fine"),
                    rows = attRows,
                    summary = listOf("Attendance Entries" to attRows.size.toString())
                )
            }
        }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = PdfAndCsvExporter.writeReportPdfToUri(
                    context, uri, report.title, report.subtitle, report.headers, report.rows, report.summary, settings
                )
                if (ok) viewModel.logExportHistory("PDF_REPORT", report.title, report.rows.size)
                Toast.makeText(context, if (ok) "PDF report saved" else "Save failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = PdfAndCsvExporter.writeCsvToUri(context, uri, report.headers, report.rows)
                if (ok) viewModel.logExportHistory("CSV_EXPORT", report.title, report.rows.size)
                Toast.makeText(context, if (ok) "CSV report saved" else "Save failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Scaffold(
        topBar = {
            DashmeTopBar(
                title = "Business Reports",
                subtitle = report.title,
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
                DropdownSelector(
                    label = "Report Type",
                    selectedLabel = selectedReport.title,
                    options = ReportType.entries.map { it to it.title },
                    onSelected = { selectedReport = it }
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("DAY" to "Daily", "WEEK" to "Weekly", "MONTH" to "Monthly", "CUSTOM" to "Custom Range").forEach { (k, lbl) ->
                        item {
                            FilterChip(
                                selected = rangeMode == k,
                                onClick = { rangeMode = k },
                                label = { Text(lbl) }
                            )
                        }
                    }
                }
                if (rangeMode == "CUSTOM") {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DatePickerField("From", customStart, { customStart = it }, Modifier.weight(1f))
                        DatePickerField("To", customEnd, { customEnd = it }, Modifier.weight(1f))
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DeepPurple, contentColor = PureWhite),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(report.title, style = MaterialTheme.typography.titleMedium.copy(color = CoutureGold, fontWeight = FontWeight.Bold))
                        Text(report.subtitle, style = MaterialTheme.typography.bodySmall, color = PureWhite.copy(alpha = 0.8f))
                        Spacer(modifier = Modifier.height(4.dp))
                        report.summary.forEach { (k, v) ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(k, style = MaterialTheme.typography.bodySmall, color = PureWhite.copy(alpha = 0.85f))
                                Text(v, style = MaterialTheme.typography.titleSmall.copy(color = PureWhite, fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { savePdfLauncher.launch("Dashme_${selectedReport.name}_${Formatters.fileTimestamp()}.pdf") },
                        modifier = Modifier.weight(1f).testTag("export_report_pdf_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save PDF")
                    }
                    OutlinedButton(
                        onClick = { saveCsvLauncher.launch("Dashme_${selectedReport.name}_${Formatters.fileTimestamp()}.csv") },
                        modifier = Modifier.weight(1f).testTag("export_report_csv_button")
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save CSV")
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                val file = PdfAndCsvExporter.generateReportPdfToFile(
                                    context, report.title, report.subtitle, report.headers, report.rows, report.summary, settings
                                )
                                viewModel.logExportHistory("PDF_REPORT", "Shared ${report.title}", report.rows.size)
                                PdfAndCsvExporter.shareFile(context, file, "application/pdf", "Share ${report.title}")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurple),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share")
                    }
                }
            }

            if (report.rows.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.Assessment,
                        title = "No Records in Selected Range",
                        message = "Adjust the date range or add records to populate this report."
                    )
                }
            } else {
                items(report.rows) { row ->
                    Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            report.headers.forEachIndexed { idx, header ->
                                val cellVal = row.getOrElse(idx) { "" }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(header, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(cellVal, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
