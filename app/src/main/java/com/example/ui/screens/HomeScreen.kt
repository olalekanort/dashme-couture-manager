package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.entity.AppointmentType
import com.example.data.local.entity.PaymentMethod
import com.example.ui.components.DashmeMonogramLogo
import com.example.ui.components.EmptyStateView
import com.example.ui.components.KpiCard
import com.example.ui.components.MonthlyIncomeExpenseChart
import com.example.ui.components.OrderStatusDistributionChart
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CormorantGaramondFamily
import com.example.ui.theme.CoutureGold
import com.example.ui.theme.CoutureGoldSoft
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusCrimsonBg
import com.example.ui.theme.StatusEmerald
import com.example.ui.viewmodel.DashmeViewModel
import com.example.util.Formatters

@Composable
fun HomeDashboardScreen(
    viewModel: DashmeViewModel,
    onNavigateToCustomers: () -> Unit,
    onNavigateToOrders: () -> Unit,
    onNavigateToFinance: () -> Unit,
    onNavigateToMeasurements: () -> Unit,
    onNavigateToAppointments: () -> Unit,
    onNavigateToInventory: () -> Unit,
    onCreateCustomer: () -> Unit,
    onCreateOrder: () -> Unit,
    onOpenOrderDetail: (Long) -> Unit,
    onOpenReceipt: (Long) -> Unit
) {
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sym = settings.currencySymbol.ifBlank { "₦" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_dashboard_list"),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        // Brand Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_atelier_banner),
                    contentDescription = "Dashme Couture Atelier",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    DeepPurple.copy(alpha = 0.94f),
                                    DeepPurple.copy(alpha = 0.78f),
                                    RoyalPurple.copy(alpha = 0.62f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DashmeMonogramLogo(size = 48.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = settings.businessName.ifBlank { "Dashme Couture" },
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontFamily = CormorantGaramondFamily,
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = settings.tagline.ifBlank { "Create. Manage. Deliver." },
                                style = MaterialTheme.typography.labelMedium,
                                color = CoutureGold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                "Month Received",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite.copy(alpha = 0.78f)
                            )
                            Text(
                                Formatters.currency(metrics.monthlyRevenue, sym),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = CoutureGold,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "Outstanding Balances",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite.copy(alpha = 0.78f)
                            )
                            Text(
                                Formatters.currency(metrics.outstandingBalances, sym),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }

        // Quick Actions Strip
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    AssistChip(
                        onClick = onCreateOrder,
                        label = { Text("New Order") },
                        leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = DeepPurple,
                            labelColor = PureWhite,
                            leadingIconContentColor = CoutureGold
                        ),
                        modifier = Modifier.testTag("quick_new_order_chip")
                    )
                }
                item {
                    AssistChip(
                        onClick = onCreateCustomer,
                        label = { Text("New Customer") },
                        leadingIcon = { Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("quick_new_customer_chip")
                    )
                }
                item {
                    AssistChip(
                        onClick = onNavigateToMeasurements,
                        label = { Text("Measurements") },
                        leadingIcon = { Icon(Icons.Default.Straighten, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
                item {
                    AssistChip(
                        onClick = onNavigateToAppointments,
                        label = { Text("Appointments") },
                        leadingIcon = { Icon(Icons.Default.Event, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
        }

        // All 12 Dashboard Metrics Grid
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                SectionHeader("Atelier Snapshot")
                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = "Total Customers",
                        value = metrics.totalCustomers.toString(),
                        icon = Icons.Default.People,
                        accentColor = RoyalPurple,
                        onClick = onNavigateToCustomers,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Total Orders",
                        value = metrics.totalOrders.toString(),
                        icon = Icons.Default.Checkroom,
                        accentColor = DeepPurple,
                        onClick = onNavigateToOrders,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = "New Orders",
                        value = metrics.newOrders.toString(),
                        icon = Icons.Default.ReceiptLong,
                        accentColor = RoyalPurple,
                        onClick = onNavigateToOrders,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "In Production",
                        value = metrics.inProductionOrders.toString(),
                        icon = Icons.Default.ContentCut,
                        accentColor = DeepPurple,
                        onClick = onNavigateToOrders,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = "Awaiting Fitting",
                        value = metrics.awaitingFittingOrders.toString(),
                        icon = Icons.Default.Straighten,
                        accentColor = StatusAmber,
                        onClick = onNavigateToOrders,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Completed / Ready",
                        value = metrics.completedReadyOrders.toString(),
                        icon = Icons.Default.CheckCircle,
                        accentColor = StatusEmerald,
                        onClick = onNavigateToOrders,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = "Delivered Orders",
                        value = metrics.deliveredOrders.toString(),
                        icon = Icons.Default.LocalShipping,
                        accentColor = StatusEmerald,
                        onClick = onNavigateToOrders,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Overdue Orders",
                        value = metrics.overdueOrders.toString(),
                        icon = Icons.Default.Warning,
                        accentColor = StatusCrimson,
                        onClick = onNavigateToOrders,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = "Total Received",
                        value = Formatters.currency(metrics.totalMoneyReceived, sym),
                        icon = Icons.Default.Payments,
                        accentColor = StatusEmerald,
                        onClick = onNavigateToFinance,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Customer Balances",
                        value = Formatters.currency(metrics.outstandingBalances, sym),
                        icon = Icons.Default.AccountBalanceWallet,
                        accentColor = StatusAmber,
                        onClick = onNavigateToFinance,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = "Monthly Revenue",
                        value = Formatters.currency(metrics.monthlyRevenue, sym),
                        icon = Icons.Default.Payments,
                        accentColor = RoyalPurple,
                        onClick = onNavigateToFinance,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Monthly Expenses",
                        value = Formatters.currency(metrics.monthlyExpenses, sym),
                        icon = Icons.Default.TrendingDown,
                        accentColor = StatusCrimson,
                        onClick = onNavigateToFinance,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Charts
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MonthlyIncomeExpenseChart(
                    bars = metrics.monthlyBars,
                    currencySymbol = sym
                )
                OrderStatusDistributionChart(
                    newOrders = metrics.newOrders,
                    inProduction = metrics.inProductionOrders,
                    awaitingFitting = metrics.awaitingFittingOrders,
                    readyOrCompleted = metrics.completedReadyOrders + metrics.deliveredOrders,
                    overdueCount = metrics.overdueOrders
                )
            }
        }

        // Low-stock alerts
        if (metrics.lowStockItems.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    SectionHeader("Low-Stock Alerts", "Inventory", onNavigateToInventory)
                    Spacer(modifier = Modifier.height(8.dp))
                    metrics.lowStockItems.forEach { inv ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable(onClick = onNavigateToInventory),
                            colors = CardDefaults.cardColors(containerColor = StatusCrimsonBg.copy(alpha = 0.55f)),
                            border = BorderStroke(1.dp, StatusCrimson.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Inventory2, contentDescription = null, tint = StatusCrimson)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(inv.item.itemName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Remaining: ${Formatters.formatMeasurementValue(inv.item.quantity)} ${inv.item.unit} (Min: ${Formatters.formatMeasurementValue(inv.item.minimumStockLevel)})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StatusCrimson
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Urgent Orders
        if (metrics.urgentOrders.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    SectionHeader("Urgent Orders", "All Orders", onNavigateToOrders)
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
            items(metrics.urgentOrders, key = { "urgent_${it.order.id}" }) { orderDetails ->
                DashboardOrderCard(
                    orderNumber = orderDetails.order.orderNumber,
                    customerName = orderDetails.customer.fullName,
                    styleName = orderDetails.order.garmentStyleName,
                    deliveryDate = orderDetails.order.deliveryDate,
                    status = orderDetails.order.status,
                    isUrgent = true,
                    isOverdue = orderDetails.isOverdue(),
                    balance = Formatters.currency(orderDetails.outstandingBalance, sym),
                    onClick = { onOpenOrderDetail(orderDetails.order.id) }
                )
            }
        }

        // Today's Appointments
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                SectionHeader("Today's Appointments", "Schedule", onNavigateToAppointments)
                Spacer(modifier = Modifier.height(8.dp))
                if (metrics.todaysAppointments.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "No appointments scheduled for today.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    metrics.todaysAppointments.forEach { appt ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable(onClick = onNavigateToAppointments),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Event, contentDescription = null, tint = RoyalPurple)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        appt.customer?.fullName ?: "Customer",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        "${AppointmentType.displayLabel(appt.appointment.appointmentType)} • ${Formatters.formatTime(appt.appointment.scheduledAt)}",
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

        // Upcoming Delivery Dates
        if (metrics.upcomingDeliveries.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    SectionHeader("Upcoming Delivery Dates", "Orders", onNavigateToOrders)
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
            items(metrics.upcomingDeliveries, key = { "deliv_${it.order.id}" }) { orderDetails ->
                DashboardOrderCard(
                    orderNumber = orderDetails.order.orderNumber,
                    customerName = orderDetails.customer.fullName,
                    styleName = orderDetails.order.garmentStyleName,
                    deliveryDate = orderDetails.order.deliveryDate,
                    status = orderDetails.order.status,
                    isUrgent = orderDetails.order.isUrgent,
                    isOverdue = orderDetails.isOverdue(),
                    balance = Formatters.currency(orderDetails.outstandingBalance, sym),
                    onClick = { onOpenOrderDetail(orderDetails.order.id) }
                )
            }
        }

        // Recent Customer Orders
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                SectionHeader("Recent Customer Orders", "View All", onNavigateToOrders)
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
        if (metrics.recentOrders.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Default.Checkroom,
                    title = "Welcome to Dashme Couture",
                    message = "Add your first customer and garment order to start tracking measurements, fittings, and payments.",
                    actionLabel = "Create First Order",
                    onAction = onCreateOrder
                )
            }
        } else {
            items(metrics.recentOrders, key = { "recent_${it.order.id}" }) { orderDetails ->
                DashboardOrderCard(
                    orderNumber = orderDetails.order.orderNumber,
                    customerName = orderDetails.customer.fullName,
                    styleName = orderDetails.order.garmentStyleName,
                    deliveryDate = orderDetails.order.deliveryDate,
                    status = orderDetails.order.status,
                    isUrgent = orderDetails.order.isUrgent,
                    isOverdue = orderDetails.isOverdue(),
                    balance = Formatters.currency(orderDetails.outstandingBalance, sym),
                    onClick = { onOpenOrderDetail(orderDetails.order.id) }
                )
            }
        }

        // Recent Payments
        if (metrics.recentPayments.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    SectionHeader("Recent Payments", "Finance", onNavigateToFinance)
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
            items(metrics.recentPayments, key = { "pay_${it.payment.id}" }) { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clickable {
                            item.receipt?.id?.let(onOpenReceipt) ?: onNavigateToFinance()
                        },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                item.customer?.fullName ?: "Customer",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                "${item.order?.orderNumber ?: ""} • ${PaymentMethod.displayLabel(item.payment.paymentMethod)} • ${Formatters.formatDate(item.payment.paymentDate)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            Formatters.currency(item.payment.amount, sym),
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

@Composable
private fun DashboardOrderCard(
    orderNumber: String,
    customerName: String,
    styleName: String,
    deliveryDate: Long,
    status: String,
    isUrgent: Boolean,
    isOverdue: Boolean,
    balance: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (isOverdue) StatusCrimson.copy(alpha = 0.45f)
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
                        text = styleName.ifBlank { orderNumber },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isUrgent) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            Icons.Default.PriorityHigh,
                            contentDescription = "Urgent",
                            tint = StatusCrimson,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                OrderStatusPill(status)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$customerName • $orderNumber",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Due: ${Formatters.formatDate(deliveryDate)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOverdue) StatusCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isOverdue) {
                        Spacer(modifier = Modifier.width(6.dp))
                        StatusPill("OVERDUE", StatusCrimsonBg, StatusCrimson)
                    }
                }
                Text(
                    text = "Bal: $balance",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = DeepPurple
                )
            }
        }
    }
}
