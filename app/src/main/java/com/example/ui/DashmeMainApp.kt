package com.example.ui

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.navigation.Routes
import com.example.ui.screens.AboutDashmeScreen
import com.example.ui.screens.AppointmentsScreen
import com.example.ui.screens.BackupAndRestoreScreen
import com.example.ui.screens.CustomerDetailScreen
import com.example.ui.screens.CustomerFormScreen
import com.example.ui.screens.CustomersListScreen
import com.example.ui.screens.DashmeSplashScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.FinanceHubScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.MeasurementFormScreen
import com.example.ui.screens.MeasurementsHubScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.OrderDetailScreen
import com.example.ui.screens.OrderFormScreen
import com.example.ui.screens.OrdersListScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.ReceiptDetailScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StaffScreen
import com.example.ui.theme.CoutureGoldSoft
import com.example.ui.theme.DashmeCoutureTheme
import com.example.ui.theme.DeepPurple
import com.example.ui.viewmodel.DashmeViewModel

private data class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun DashmeMainApp(skipSplashForTest: Boolean = false) {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val viewModel: DashmeViewModel = viewModel(factory = DashmeViewModel.factory(application))

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val secPrefs by viewModel.securityPrefs.collectAsStateWithLifecycle()
    val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()
    var splashCompleted by remember { mutableStateOf(skipSplashForTest) }

    DashmeCoutureTheme(themeMode = secPrefs.themeMode) {
        when {
            !splashCompleted -> {
                DashmeSplashScreen(
                    businessName = settings.businessName,
                    tagline = settings.tagline,
                    onSplashFinished = { splashCompleted = true }
                )
            }
            secPrefs.pinEnabled && secPrefs.hasPinConfigured && !isUnlocked -> {
                PinLockScreen(
                    businessName = settings.businessName,
                    onPinAttempt = { pin, callback -> viewModel.unlockWithPin(pin, callback) }
                )
            }
            else -> {
                DashmeNavScaffold(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun DashmeNavScaffold(viewModel: DashmeViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val topLevelItems = remember {
        listOf(
            BottomNavItem(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
            BottomNavItem(Routes.CUSTOMERS, "Customers", Icons.Filled.People, Icons.Outlined.People, "nav_customers"),
            BottomNavItem(Routes.ORDERS, "Orders", Icons.Filled.Checkroom, Icons.Outlined.Checkroom, "nav_orders"),
            BottomNavItem(Routes.FINANCE, "Finance", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_finance"),
            BottomNavItem(Routes.MORE, "More", Icons.Filled.GridView, Icons.Outlined.GridView, "nav_more")
        )
    }

    val isTopLevel = topLevelItems.any { it.route == currentRoute }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (isTopLevel && !useRail) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        topLevelItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = DeepPurple,
                                    selectedTextColor = DeepPurple,
                                    indicatorColor = CoutureGoldSoft
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevel && useRail) {
                    NavigationRail {
                        topLevelItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME
                    ) {
                        composable(Routes.HOME) {
                            HomeDashboardScreen(
                                viewModel = viewModel,
                                onNavigateToCustomers = { navigateTopLevel(Routes.CUSTOMERS) },
                                onNavigateToOrders = { navigateTopLevel(Routes.ORDERS) },
                                onNavigateToFinance = { navigateTopLevel(Routes.FINANCE) },
                                onNavigateToMeasurements = { navController.navigate(Routes.MEASUREMENTS_HUB) },
                                onNavigateToAppointments = { navController.navigate(Routes.APPOINTMENTS) },
                                onNavigateToInventory = { navController.navigate(Routes.INVENTORY) },
                                onCreateCustomer = { navController.navigate(Routes.customerForm()) },
                                onCreateOrder = { navController.navigate(Routes.orderForm()) },
                                onOpenOrderDetail = { id -> navController.navigate(Routes.orderDetail(id)) },
                                onOpenReceipt = { id -> navController.navigate(Routes.receiptDetail(id)) }
                            )
                        }

                        composable(Routes.CUSTOMERS) {
                            CustomersListScreen(
                                viewModel = viewModel,
                                onAddCustomer = { navController.navigate(Routes.customerForm()) },
                                onCustomerClick = { id -> navController.navigate(Routes.customerDetail(id)) }
                            )
                        }

                        composable(
                            route = Routes.CUSTOMER_FORM,
                            arguments = listOf(navArgument("customerId") { type = NavType.LongType; defaultValue = 0L })
                        ) { entry ->
                            val cid = entry.arguments?.getLong("customerId") ?: 0L
                            CustomerFormScreen(
                                customerId = cid,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onSaved = { savedId ->
                                    navController.popBackStack()
                                    if (cid == 0L) {
                                        navController.navigate(Routes.customerDetail(savedId))
                                    }
                                }
                            )
                        }

                        composable(
                            route = Routes.CUSTOMER_DETAIL,
                            arguments = listOf(navArgument("customerId") { type = NavType.LongType })
                        ) { entry ->
                            val cid = entry.arguments?.getLong("customerId") ?: 0L
                            CustomerDetailScreen(
                                customerId = cid,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onEditCustomer = { id -> navController.navigate(Routes.customerForm(id)) },
                                onAddMeasurement = { id -> navController.navigate(Routes.measurementForm(customerId = id)) },
                                onEditMeasurement = { cId, mId ->
                                    navController.navigate(Routes.measurementForm(customerId = cId, measurementId = mId))
                                },
                                onCopyMeasurement = { cId, mId ->
                                    navController.navigate(Routes.measurementForm(customerId = cId, copyFromId = mId))
                                },
                                onCreateOrder = { id -> navController.navigate(Routes.orderForm(customerId = id)) },
                                onOpenOrderDetail = { oId -> navController.navigate(Routes.orderDetail(oId)) },
                                onOpenReceipt = { rId -> navController.navigate(Routes.receiptDetail(rId)) }
                            )
                        }

                        composable(Routes.MEASUREMENTS_HUB) {
                            MeasurementsHubScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onAddMeasurement = { cId -> navController.navigate(Routes.measurementForm(customerId = cId)) },
                                onEditMeasurement = { cId, mId ->
                                    navController.navigate(Routes.measurementForm(customerId = cId, measurementId = mId))
                                },
                                onCopyMeasurement = { cId, mId ->
                                    navController.navigate(Routes.measurementForm(customerId = cId, copyFromId = mId))
                                }
                            )
                        }

                        composable(
                            route = Routes.MEASUREMENT_FORM,
                            arguments = listOf(
                                navArgument("customerId") { type = NavType.LongType; defaultValue = 0L },
                                navArgument("measurementId") { type = NavType.LongType; defaultValue = 0L },
                                navArgument("copyFromId") { type = NavType.LongType; defaultValue = 0L }
                            )
                        ) { entry ->
                            MeasurementFormScreen(
                                initialCustomerId = entry.arguments?.getLong("customerId") ?: 0L,
                                measurementId = entry.arguments?.getLong("measurementId") ?: 0L,
                                copyFromId = entry.arguments?.getLong("copyFromId") ?: 0L,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onSaved = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.ORDERS) {
                            OrdersListScreen(
                                viewModel = viewModel,
                                onCreateOrder = { navController.navigate(Routes.orderForm()) },
                                onOpenOrderDetail = { id -> navController.navigate(Routes.orderDetail(id)) }
                            )
                        }

                        composable(
                            route = Routes.ORDER_FORM,
                            arguments = listOf(
                                navArgument("customerId") { type = NavType.LongType; defaultValue = 0L },
                                navArgument("orderId") { type = NavType.LongType; defaultValue = 0L }
                            )
                        ) { entry ->
                            val cId = entry.arguments?.getLong("customerId") ?: 0L
                            val oId = entry.arguments?.getLong("orderId") ?: 0L
                            OrderFormScreen(
                                initialCustomerId = cId,
                                orderId = oId,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onSaved = { savedId ->
                                    navController.popBackStack()
                                    if (oId == 0L) {
                                        navController.navigate(Routes.orderDetail(savedId))
                                    }
                                }
                            )
                        }

                        composable(
                            route = Routes.ORDER_DETAIL,
                            arguments = listOf(navArgument("orderId") { type = NavType.LongType })
                        ) { entry ->
                            val oId = entry.arguments?.getLong("orderId") ?: 0L
                            OrderDetailScreen(
                                orderId = oId,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onEditOrder = { cId, id -> navController.navigate(Routes.orderForm(cId, id)) },
                                onOpenCustomer = { cId -> navController.navigate(Routes.customerDetail(cId)) },
                                onOpenReceipt = { rId -> navController.navigate(Routes.receiptDetail(rId)) }
                            )
                        }

                        composable(Routes.FINANCE) {
                            FinanceHubScreen(
                                viewModel = viewModel,
                                onOpenReceipt = { rId -> navController.navigate(Routes.receiptDetail(rId)) },
                                onOpenOrder = { oId -> navController.navigate(Routes.orderDetail(oId)) },
                                onOpenExpenses = { navController.navigate(Routes.EXPENSES) }
                            )
                        }

                        composable(
                            route = Routes.RECEIPT_DETAIL,
                            arguments = listOf(navArgument("receiptId") { type = NavType.LongType })
                        ) { entry ->
                            val rId = entry.arguments?.getLong("receiptId") ?: 0L
                            ReceiptDetailScreen(
                                receiptId = rId,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.MORE) {
                            MoreHubScreen(
                                viewModel = viewModel,
                                onOpenMeasurements = { navController.navigate(Routes.MEASUREMENTS_HUB) },
                                onOpenStaff = { navController.navigate(Routes.STAFF) },
                                onOpenInventory = { navController.navigate(Routes.INVENTORY) },
                                onOpenAppointments = { navController.navigate(Routes.APPOINTMENTS) },
                                onOpenReports = { navController.navigate(Routes.REPORTS) },
                                onOpenExpenses = { navController.navigate(Routes.EXPENSES) },
                                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                onOpenBackup = { navController.navigate(Routes.BACKUP) },
                                onOpenAbout = { navController.navigate(Routes.ABOUT) }
                            )
                        }

                        composable(Routes.STAFF) {
                            StaffScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                            )
                        }

                        composable(Routes.INVENTORY) {
                            InventoryScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.APPOINTMENTS) {
                            AppointmentsScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.EXPENSES) {
                            ExpensesScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.REPORTS) {
                            ReportsScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.BACKUP) {
                            BackupAndRestoreScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onOpenBackup = { navController.navigate(Routes.BACKUP) }
                            )
                        }

                        composable(Routes.ABOUT) {
                            AboutDashmeScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
