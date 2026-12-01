package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.OrderStatus
import com.example.data.local.entity.PaymentMethod
import com.example.data.local.entity.PaymentType
import com.example.data.local.model.OrderWithDetails
import com.example.ui.components.DashmeMonogramLogo
import com.example.ui.components.DashmeTopBar
import com.example.ui.components.DropdownSelector
import com.example.ui.components.EmptyStateView
import com.example.ui.components.KpiCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CormorantGaramondFamily
import com.example.ui.theme.CoutureGold
import com.example.ui.theme.CoutureGoldSoft
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusEmeraldBg
import com.example.ui.viewmodel.DashmeViewModel
import com.example.util.Formatters
import com.example.util.PdfAndCsvExporter
import kotlinx.coroutines.launch

@Composable
fun FinanceHubScreen(
    viewModel: DashmeViewModel,
    onOpenReceipt: (Long) -> Unit,
    onOpenOrder: (Long) -> Unit,
    onOpenExpenses: () -> Unit
) {
    val context = LocalContext.current
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val allOrders by viewModel.allOrders.collectAsStateWithLifecycle()
    val allPayments by viewModel.allPayments.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sym = settings.currencySymbol.ifBlank { "₦" }

    var selectedTab by remember { mutableIntStateOf(0) }
    var paymentTargetOrder by remember { mutableStateOf<OrderWithDetails?>(null) }
    var showOrderPickerForPayment by remember { mutableStateOf(false) }

    val balanceOrders = remember(allOrders) {
        allOrders.filter { it.order.status != OrderStatus.CANCELLED && it.outstandingBalance > 0.0 }
    }

    Scaffold(
        topBar = {
            DashmeTopBar(
                title = "Finance & Payments",
                subtitle = "Naira ($sym) ledger"
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (allOrders.isEmpty()) {
                        Toast.makeText(context, "Create a customer order first before recording a payment", Toast.LENGTH_LONG).show()
                    } else {
                        showOrderPickerForPayment = true
                    }
                },
                containerColor = DeepPurple,
                contentColor = CoutureGold,
                modifier = Modifier.testTag("add_payment_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Record Payment")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = "Total Received",
                        value = Formatters.currency(metrics.totalMoneyReceived, sym),
                        icon = Icons.Default.Payments,
                        accentColor = StatusEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Outstanding Balances",
                        value = Formatters.currency(metrics.outstandingBalances, sym),
                        icon = Icons.Default.AccountBalanceWallet,
                        accentColor = StatusAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Net Recorded Income (Month)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                Formatters.currency(metrics.netRecordedIncomeMonth, sym),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (metrics.netRecordedIncomeMonth >= 0) StatusEmerald else StatusCrimson
                                )
                            )
                            Text(
                                "Recorded cash movement (Received − Expenses), not audited profit",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(onClick = onOpenExpenses) {
                            Icon(Icons.Default.TrendingDown, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Expenses")
                        }
                    }
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Payments (${allPayments.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Balances (${balanceOrders.size})") })
            }

            if (selectedTab == 0) {
                if (allPayments.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Default.Receipt,
                        title = "No Payments Recorded",
                        message = "Record an advance, instalment, or final payment against any order to issue an official PDF receipt."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(allPayments, key = { it.payment.id }) { p ->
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
                                            p.customer?.fullName ?: "Customer",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            "${p.order?.orderNumber ?: ""} • ${PaymentType.displayLabel(p.payment.paymentType)} • ${PaymentMethod.displayLabel(p.payment.paymentMethod)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "${p.receipt?.receiptNumber ?: ""} • ${Formatters.formatDate(p.payment.paymentDate)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RoyalPurple
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            Formatters.currency(p.payment.amount, sym),
                                            style = MaterialTheme.typography.titleMedium.copy(color = StatusEmerald, fontWeight = FontWeight.Bold)
                                        )
                                        if (p.receipt != null) {
                                            Text("Receipt →", style = MaterialTheme.typography.labelSmall, color = DeepPurple)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (balanceOrders.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Default.Payments,
                        title = "All Orders Settled",
                        message = "There are no outstanding customer balances right now."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(balanceOrders, key = { it.order.id }) { od ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenOrder(od.order.id) },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(od.customer.fullName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text(
                                            "${od.order.orderNumber} • ${od.order.garmentStyleName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "Agreed: ${Formatters.currency(od.order.agreedPrice, sym)} • Paid: ${Formatters.currency(od.totalPaid, sym)}",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            Formatters.currency(od.outstandingBalance, sym),
                                            style = MaterialTheme.typography.titleSmall.copy(color = StatusCrimson, fontWeight = FontWeight.Bold)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        OutlinedButton(onClick = { paymentTargetOrder = od }) {
                                            Text("Pay")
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

    if (showOrderPickerForPayment) {
        val eligibleOrders = remember(allOrders) {
            allOrders.filter { it.order.status != OrderStatus.CANCELLED }
        }
        var chosenOrderId by remember { mutableStateOf(eligibleOrders.firstOrNull()?.order?.id ?: 0L) }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showOrderPickerForPayment = false },
            title = { Text("Select Order for Payment") },
            text = {
                val chosenLabel = eligibleOrders.firstOrNull { it.order.id == chosenOrderId }
                    ?.let { "${it.order.orderNumber} - ${it.customer.fullName} (Bal: ${Formatters.currency(it.outstandingBalance, sym)})" }
                    ?: "Select Order"
                DropdownSelector(
                    label = "Order",
                    selectedLabel = chosenLabel,
                    options = eligibleOrders.map {
                        it.order.id to "${it.order.orderNumber} - ${it.customer.fullName} (${Formatters.currency(it.outstandingBalance, sym)})"
                    },
                    onSelected = { chosenOrderId = it }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        paymentTargetOrder = eligibleOrders.firstOrNull { it.order.id == chosenOrderId }
                        showOrderPickerForPayment = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurple)
                ) { Text("Continue") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showOrderPickerForPayment = false }) { Text("Cancel") }
            }
        )
    }

    if (paymentTargetOrder != null) {
        val target = paymentTargetOrder!!
        RecordPaymentDialog(
            orderNumber = target.order.orderNumber,
            customerName = target.customer.fullName,
            outstandingBalance = target.outstandingBalance,
            currencySymbol = sym,
            onDismiss = { paymentTargetOrder = null },
            onSubmit = { amount, method, type, date, ref, notes, confirmedOverpay ->
                viewModel.recordOrderPayment(
                    orderId = target.order.id,
                    amount = amount,
                    paymentMethod = method,
                    paymentType = type,
                    paymentDate = date,
                    reference = ref,
                    notes = notes,
                    overpaymentConfirmed = confirmedOverpay,
                    onReceiptGenerated = { receiptId ->
                        paymentTargetOrder = null
                        Toast.makeText(context, "Payment recorded", Toast.LENGTH_SHORT).show()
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
fun ReceiptDetailScreen(
    receiptId: Long,
    viewModel: DashmeViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val receipt by viewModel.observeReceipt(receiptId).collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sym = settings.currencySymbol.ifBlank { "₦" }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val r = receipt
        if (uri != null && r != null) {
            scope.launch {
                val ok = PdfAndCsvExporter.writeReceiptPdfToUri(context, uri, r, settings)
                Toast.makeText(
                    context,
                    if (ok) "Receipt PDF saved" else "Could not save PDF",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Scaffold(
        topBar = {
            DashmeTopBar(
                title = "Payment Receipt",
                subtitle = receipt?.receiptNumber,
                onBack = onBack
            )
        }
    ) { padding ->
        val r = receipt
        if (r == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Receipt not found.")
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, CoutureGold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    // Branded Top Header
                    Card(
                        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                        colors = CardDefaults.cardColors(containerColor = DeepPurple, contentColor = PureWhite),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DashmeMonogramLogo(size = 54.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    settings.businessName.ifBlank { "Dashme Couture" },
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = CormorantGaramondFamily,
                                        color = PureWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    settings.tagline.ifBlank { "Create. Manage. Deliver." },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CoutureGold
                                )
                                if (settings.phoneNumber.isNotBlank() || settings.address.isNotBlank()) {
                                    Text(
                                        listOf(settings.phoneNumber, settings.address).filter { it.isNotBlank() }.joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PureWhite.copy(alpha = 0.78f)
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("OFFICIAL RECEIPT", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = DeepPurple))
                            StatusPill(r.receiptNumber, CoutureGoldSoft, DeepPurple)
                        }

                        HorizontalDivider(color = CoutureGold.copy(alpha = 0.6f))

                        ReceiptRow("Customer", r.customerName)
                        ReceiptRow("Order Number", r.orderNumber)
                        ReceiptRow("Payment Date", Formatters.formatDate(r.paymentDate))
                        ReceiptRow("Payment Method", PaymentMethod.displayLabel(r.paymentMethod))

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                        ReceiptRow("Previous Balance", Formatters.currency(r.previousBalance, sym))
                        ReceiptRow(
                            "Amount Paid",
                            Formatters.currency(r.amount, sym),
                            highlight = true
                        )
                        ReceiptRow(
                            "New Balance",
                            Formatters.currency(r.newBalance, sym),
                            valueColor = if (r.newBalance <= 0.0) StatusEmerald else StatusCrimson
                        )

                        Spacer(modifier = Modifier.height(6.dp))
                        StatusPill(
                            label = if (r.newBalance <= 0.0) "FULLY PAID" else "BALANCE REMAINING",
                            containerColor = if (r.newBalance <= 0.0) StatusEmeraldBg else StatusAmberBg,
                            contentColor = if (r.newBalance <= 0.0) StatusEmerald else StatusAmber
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { savePdfLauncher.launch("Receipt_${r.receiptNumber}.pdf") },
                    modifier = Modifier.weight(1f).testTag("save_receipt_pdf_button")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save PDF")
                }
                Button(
                    onClick = {
                        scope.launch {
                            val file = PdfAndCsvExporter.generateReceiptPdfToFile(context, r, settings)
                            PdfAndCsvExporter.shareFile(context, file, "application/pdf", "Share Receipt PDF")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurple, contentColor = PureWhite),
                    modifier = Modifier.weight(1f).testTag("share_receipt_pdf_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share PDF")
                }
            }
        }
    }
}

@Composable
private fun ReceiptRow(
    label: String,
    value: String,
    highlight: Boolean = false,
    valueColor: androidx.compose.ui.graphics.Color? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = (if (highlight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium)
                .copy(fontWeight = FontWeight.Bold),
            color = valueColor ?: if (highlight) DeepPurple else MaterialTheme.colorScheme.onSurface
        )
    }
}
