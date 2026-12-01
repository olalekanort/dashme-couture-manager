package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.DashmeApp
import com.example.data.local.entity.AppointmentEntity
import com.example.data.local.entity.AppointmentStatus
import com.example.data.local.entity.AppointmentType
import com.example.data.local.entity.AttendanceEntity
import com.example.data.local.entity.BackupHistoryEntity
import com.example.data.local.entity.BusinessSettingsEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.GarmentCategoryEntity
import com.example.data.local.entity.InventoryItemEntity
import com.example.data.local.entity.MeasurementFieldEntity
import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.OrderItemEntity
import com.example.data.local.entity.OrderStatus
import com.example.data.local.entity.ReceiptEntity
import com.example.data.local.entity.StaffEntity
import com.example.data.local.entity.StaffTaskEntity
import com.example.data.local.model.AppointmentWithDetails
import com.example.data.local.model.InventoryWithTransactions
import com.example.data.local.model.MeasurementWithFields
import com.example.data.local.model.OrderWithDetails
import com.example.data.local.model.PaymentWithReceiptAndCustomer
import com.example.data.local.model.StaffWithDetails
import com.example.data.preferences.SecurityAndUiPreferences
import com.example.data.repository.CustomerDeleteOutcome
import com.example.data.repository.OrderCreationInput
import com.example.notifications.AppointmentReminderScheduler
import com.example.ui.components.MonthlyBarData
import com.example.util.BackupManager
import com.example.util.BackupOutcome
import com.example.util.Formatters
import com.example.util.MediaStorageManager
import com.example.util.RestorePreviewResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DashboardMetrics(
    val totalCustomers: Int = 0,
    val totalOrders: Int = 0,
    val newOrders: Int = 0,
    val inProductionOrders: Int = 0,
    val awaitingFittingOrders: Int = 0,
    val completedReadyOrders: Int = 0,
    val deliveredOrders: Int = 0,
    val overdueOrders: Int = 0,
    val outstandingBalances: Double = 0.0,
    val totalMoneyReceived: Double = 0.0,
    val monthlyRevenue: Double = 0.0,
    val monthlyExpenses: Double = 0.0,
    val netRecordedIncomeAllTime: Double = 0.0,
    val netRecordedIncomeMonth: Double = 0.0,
    val recentOrders: List<OrderWithDetails> = emptyList(),
    val upcomingDeliveries: List<OrderWithDetails> = emptyList(),
    val urgentOrders: List<OrderWithDetails> = emptyList(),
    val todaysAppointments: List<AppointmentWithDetails> = emptyList(),
    val recentPayments: List<PaymentWithReceiptAndCustomer> = emptyList(),
    val lowStockItems: List<InventoryWithTransactions> = emptyList(),
    val monthlyBars: List<MonthlyBarData> = emptyList()
)

class DashmeViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as DashmeApp
    val repository = app.repository
    val preferences = app.preferences
    val database = app.database

    val settings: StateFlow<BusinessSettingsEntity> = repository.observeSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BusinessSettingsEntity())

    val securityPrefs: StateFlow<SecurityAndUiPreferences> = preferences.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SecurityAndUiPreferences())

    val activeCustomers: StateFlow<List<CustomerEntity>> = repository.observeActiveCustomers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCustomers: StateFlow<List<CustomerEntity>> = repository.observeAllCustomers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val garmentCategories: StateFlow<List<GarmentCategoryEntity>> = repository.observeGarmentCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMeasurements: StateFlow<List<MeasurementWithFields>> = repository.observeAllMeasurements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allOrders: StateFlow<List<OrderWithDetails>> = repository.observeAllOrdersWithDetails()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPayments: StateFlow<List<PaymentWithReceiptAndCustomer>> = repository.observeAllPaymentsWithDetails()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allStaff: StateFlow<List<StaffWithDetails>> = repository.observeAllStaffWithDetails()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val inventoryItems: StateFlow<List<InventoryWithTransactions>> = repository.observeInventoryWithTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAppointments: StateFlow<List<AppointmentWithDetails>> = repository.observeAllAppointments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allExpenses: StateFlow<List<ExpenseEntity>> = repository.observeAllExpenses()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val backupHistory: StateFlow<List<BackupHistoryEntity>> = repository.observeBackupHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        activeCustomers,
        allOrders,
        allPayments,
        allExpenses,
        combine(allAppointments, inventoryItems) { appts, inv -> appts to inv }
    ) { customers, orders, payments, expenses, (appointments, inventory) ->
        computeDashboardMetrics(customers, orders, payments, expenses, appointments, inventory)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardMetrics())

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun unlockWithPin(pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = preferences.verifyPin(pin)
            if (ok) _isUnlocked.value = true
            onResult(ok)
        }
    }

    fun markSessionUnlocked() {
        _isUnlocked.value = true
    }

    fun lockSession() {
        _isUnlocked.value = false
    }

    // Customer actions
    suspend fun findDuplicatePhoneCustomer(phone: String, excludeId: Long = -1L): CustomerEntity? =
        repository.findDuplicatePhoneCustomer(phone, excludeId)

    fun saveCustomer(
        id: Long = 0L,
        fullName: String,
        phoneNumber: String,
        whatsappNumber: String,
        address: String,
        gender: String,
        photoUri: String,
        notes: String,
        onSaved: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val savedId = repository.saveCustomer(
                id = id,
                fullName = fullName,
                phoneNumber = phoneNumber,
                whatsappNumber = whatsappNumber,
                address = address,
                gender = gender,
                photoUri = photoUri,
                notes = notes
            )
            onSaved(savedId)
        }
    }

    fun deleteOrArchiveCustomer(
        customerId: Long,
        forceArchive: Boolean = false,
        onOutcome: (CustomerDeleteOutcome) -> Unit
    ) {
        viewModelScope.launch {
            val outcome = repository.deleteOrArchiveCustomer(customerId, forceArchive)
            onOutcome(outcome)
        }
    }

    fun unarchiveCustomer(customerId: Long) {
        viewModelScope.launch { repository.unarchiveCustomer(customerId) }
    }

    // Measurement actions
    fun addCustomGarmentCategory(name: String, genderProfile: String, onDone: (String) -> Unit) {
        viewModelScope.launch {
            runCatching { repository.addCustomGarmentCategory(name, genderProfile) }
            onDone(name.trim().uppercase(Locale.getDefault()))
        }
    }

    fun saveMeasurementRecord(
        measurementId: Long = 0L,
        customerId: Long,
        profileGender: String,
        garmentCategoryName: String,
        unit: String,
        recordedAt: Long,
        fittingNotes: String,
        fields: List<MeasurementFieldEntity>,
        onSaved: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val id = repository.saveMeasurementRecord(
                measurementId = measurementId,
                customerId = customerId,
                profileGender = profileGender,
                garmentCategoryName = garmentCategoryName,
                unit = unit,
                recordedAt = recordedAt,
                fittingNotes = fittingNotes,
                fields = fields
            )
            onSaved(id)
        }
    }

    fun copyMeasurementRecord(sourceId: Long, onCopied: (Long) -> Unit) {
        viewModelScope.launch {
            val newId = repository.copyMeasurementRecord(sourceId)
            onCopied(newId)
        }
    }

    fun deleteMeasurementRecord(measurementId: Long) {
        viewModelScope.launch { repository.deleteMeasurementRecord(measurementId) }
    }

    // Order actions
    fun createOrder(input: OrderCreationInput, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            val orderId = repository.createOrder(input)
            onCreated(orderId)
        }
    }

    fun updateOrderDetails(order: OrderEntity, items: List<OrderItemEntity>? = null, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateOrderDetails(order, items)
            onDone()
        }
    }

    fun updateOrderStatus(orderId: Long, newStatus: String, notes: String = "", onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateOrderStatus(orderId, newStatus, notes)
            onDone()
        }
    }

    // Payment actions
    fun recordOrderPayment(
        orderId: Long,
        amount: Double,
        paymentMethod: String,
        paymentType: String,
        paymentDate: Long,
        reference: String,
        notes: String,
        overpaymentConfirmed: Boolean,
        onReceiptGenerated: (Long) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                repository.recordOrderPayment(
                    orderId = orderId,
                    amount = amount,
                    paymentMethod = paymentMethod,
                    paymentType = paymentType,
                    paymentDate = paymentDate,
                    reference = reference,
                    notes = notes,
                    overpaymentConfirmed = overpaymentConfirmed
                )
            }.onSuccess(onReceiptGenerated)
                .onFailure { onError(it.message ?: "Unable to record payment") }
        }
    }

    fun observeReceipt(receiptId: Long): StateFlow<ReceiptEntity?> =
        repository.observeReceiptById(receiptId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Staff & Attendance & Tasks
    fun saveStaff(staff: StaffEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveStaff(staff)
            onDone()
        }
    }

    fun deleteStaff(staffId: Long) {
        viewModelScope.launch { repository.deleteStaff(staffId) }
    }

    fun recordAttendance(attendance: AttendanceEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.recordAttendance(attendance)
            onDone()
        }
    }

    fun confirmAttendanceFine(attendanceId: Long, fineAmount: Double) {
        viewModelScope.launch { repository.confirmAttendanceFine(attendanceId, fineAmount) }
    }

    fun saveStaffTask(task: StaffTaskEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveStaffTask(task)
            onDone()
        }
    }

    // Inventory
    fun addInventoryItem(item: InventoryItemEntity, notes: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.addInventoryItem(item, notes)
            onDone()
        }
    }

    fun updateInventoryMetadata(item: InventoryItemEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateInventoryMetadata(item)
            onDone()
        }
    }

    fun recordInventoryMovement(
        inventoryItemId: Long,
        transactionType: String,
        quantityAmount: Double,
        unitCost: Double,
        orderId: Long?,
        notes: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.recordInventoryMovement(
                inventoryItemId = inventoryItemId,
                transactionType = transactionType,
                quantityAmount = quantityAmount,
                unitCost = unitCost,
                orderId = orderId,
                notes = notes
            )
            onDone()
        }
    }

    // Appointments
    fun saveAppointment(
        appointment: AppointmentEntity,
        customerName: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val id = repository.saveAppointment(appointment)
            val currentSettings = settings.value
            if (appointment.reminderEnabled &&
                currentSettings.notificationsEnabled &&
                appointment.status == AppointmentStatus.SCHEDULED
            ) {
                val triggerAt = appointment.scheduledAt - appointment.reminderMinutesBefore * 60_000L
                AppointmentReminderScheduler.scheduleReminder(
                    context = app,
                    appointmentId = id,
                    triggerAtMillis = triggerAt,
                    title = "${AppointmentType.displayLabel(appointment.appointmentType)} • $customerName",
                    message = "Scheduled for ${Formatters.formatDateTime(appointment.scheduledAt)}"
                )
            } else {
                AppointmentReminderScheduler.cancelReminder(app, id)
            }
            onDone()
        }
    }

    fun deleteAppointment(appointmentId: Long) {
        viewModelScope.launch {
            AppointmentReminderScheduler.cancelReminder(app, appointmentId)
            repository.deleteAppointment(appointmentId)
        }
    }

    // Expenses
    fun saveExpense(expense: ExpenseEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveExpense(expense)
            onDone()
        }
    }

    fun deleteExpense(expenseId: Long) {
        viewModelScope.launch { repository.deleteExpense(expenseId) }
    }

    // Settings & PIN
    fun saveSettings(updated: BusinessSettingsEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveSettings(updated)
            preferences.setThemeMode(updated.themeMode)
            preferences.setNotificationsEnabled(updated.notificationsEnabled)
            onDone()
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            val current = repository.getSettingsSync()
            repository.saveSettings(current.copy(themeMode = mode))
            preferences.setThemeMode(mode)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val current = repository.getSettingsSync()
            repository.saveSettings(current.copy(notificationsEnabled = enabled))
            preferences.setNotificationsEnabled(enabled)
        }
    }

    fun configurePin(pin: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            preferences.setPin(pin)
            _isUnlocked.value = true
            onDone()
        }
    }

    fun setPinEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setPinEnabled(enabled)
        }
    }

    fun clearPin() {
        viewModelScope.launch {
            preferences.clearPin()
            _isUnlocked.value = true
        }
    }

    // Media copy
    fun importPickedPhoto(uri: Uri, folder: String = "media", onImported: (String?) -> Unit) {
        viewModelScope.launch {
            val path = MediaStorageManager.copyImageToAppStorage(app, uri, folder)
            onImported(path)
        }
    }

    // Backup & Restore
    fun exportJsonBackup(
        uri: Uri,
        destinationLabel: String,
        password: String?,
        onResult: (BackupOutcome) -> Unit
    ) {
        viewModelScope.launch {
            val outcome = BackupManager.exportBackupToUri(app, database, uri, password)
            when (outcome) {
                is BackupOutcome.Success -> {
                    val now = System.currentTimeMillis()
                    preferences.setLastBackupAt(now)
                    repository.logBackupHistory(
                        BackupHistoryEntity(
                            createdAt = now,
                            backupType = if (outcome.encrypted) "JSON_ENCRYPTED" else "JSON_FULL",
                            destinationLabel = destinationLabel,
                            isPasswordProtected = outcome.encrypted,
                            recordCount = outcome.recordCount,
                            status = "SUCCESS",
                            notes = "Exported ${outcome.recordCount} records"
                        )
                    )
                }
                is BackupOutcome.Error -> {
                    repository.logBackupHistory(
                        BackupHistoryEntity(
                            createdAt = System.currentTimeMillis(),
                            backupType = if (!password.isNullOrBlank()) "JSON_ENCRYPTED" else "JSON_FULL",
                            destinationLabel = destinationLabel,
                            isPasswordProtected = !password.isNullOrBlank(),
                            recordCount = 0,
                            status = "FAILED",
                            notes = outcome.message
                        )
                    )
                }
            }
            onResult(outcome)
        }
    }

    fun inspectBackup(uri: Uri, password: String?, onResult: (RestorePreviewResult) -> Unit) {
        viewModelScope.launch {
            val preview = BackupManager.inspectBackupFromUri(app, uri, password)
            onResult(preview)
        }
    }

    fun restoreFromPreview(rawJson: JSONObject, sourceLabel: String, onDone: (Result<Int>) -> Unit) {
        viewModelScope.launch {
            runCatching {
                val restoredCount = BackupManager.restoreFromJson(database, rawJson)
                val restoredSettings = repository.getSettingsSync()
                preferences.setThemeMode(restoredSettings.themeMode)
                preferences.setNotificationsEnabled(restoredSettings.notificationsEnabled)
                repository.logBackupHistory(
                    BackupHistoryEntity(
                        createdAt = System.currentTimeMillis(),
                        backupType = "RESTORE",
                        destinationLabel = sourceLabel,
                        isPasswordProtected = false,
                        recordCount = restoredCount,
                        status = "SUCCESS",
                        notes = "Restored $restoredCount core records"
                    )
                )
                restoredCount
            }.let(onDone)
        }
    }

    fun logExportHistory(type: String, label: String, count: Int) {
        viewModelScope.launch {
            repository.logBackupHistory(
                BackupHistoryEntity(
                    createdAt = System.currentTimeMillis(),
                    backupType = type,
                    destinationLabel = label,
                    isPasswordProtected = false,
                    recordCount = count,
                    status = "SUCCESS",
                    notes = "Exported $count rows"
                )
            )
        }
    }

    private fun computeDashboardMetrics(
        customers: List<CustomerEntity>,
        orders: List<OrderWithDetails>,
        payments: List<PaymentWithReceiptAndCustomer>,
        expenses: List<ExpenseEntity>,
        appointments: List<AppointmentWithDetails>,
        inventory: List<InventoryWithTransactions>
    ): DashboardMetrics {
        val now = System.currentTimeMillis()
        val monthStart = Formatters.startOfMonthMillis(now)
        val dayStart = Formatters.startOfDayMillis(now)
        val dayEnd = Formatters.endOfDayMillis(now)

        val newOrders = orders.count { it.order.status == OrderStatus.PENDING || it.order.status == OrderStatus.CONFIRMED }
        val inProd = orders.count {
            it.order.status == OrderStatus.CUTTING ||
                it.order.status == OrderStatus.STITCHING ||
                it.order.status == OrderStatus.FINISHING
        }
        val awaitingFitting = orders.count {
            it.order.status == OrderStatus.FITTING || it.order.status == OrderStatus.ALTERATION
        }
        val completedReady = orders.count { it.order.status == OrderStatus.READY_FOR_COLLECTION }
        val delivered = orders.count { it.order.status == OrderStatus.DELIVERED }
        val overdue = orders.count { it.isOverdue(now) }

        val activeBalanceOrders = orders.filter { it.order.status != OrderStatus.CANCELLED }
        val outstandingBalances = activeBalanceOrders.sumOf { it.outstandingBalance }

        val totalReceived = payments.sumOf { it.payment.amount }
        val monthlyReceived = payments.filter { it.payment.paymentDate >= monthStart }.sumOf { it.payment.amount }
        val totalExpenses = expenses.sumOf { it.amount }
        val monthlyExpenses = expenses.filter { it.expenseDate >= monthStart }.sumOf { it.amount }

        val recentOrders = orders.take(5)
        val upcomingDeliveries = orders
            .filter {
                it.order.status != OrderStatus.DELIVERED &&
                    it.order.status != OrderStatus.CANCELLED
            }
            .sortedBy { it.order.deliveryDate }
            .take(5)
        val urgentOrders = orders
            .filter {
                it.order.isUrgent &&
                    it.order.status != OrderStatus.DELIVERED &&
                    it.order.status != OrderStatus.CANCELLED
            }
            .sortedBy { it.order.deliveryDate }
            .take(5)

        val todaysAppointments = appointments.filter {
            it.appointment.scheduledAt in dayStart..dayEnd &&
                it.appointment.status == AppointmentStatus.SCHEDULED
        }

        val lowStock = inventory.filter { it.isLowStock }

        // Last 4 months comparison bars
        val monthFmt = SimpleDateFormat("MMM", Locale.getDefault())
        val bars = (3 downTo 0).map { offset ->
            val cal = Calendar.getInstance().apply {
                add(Calendar.MONTH, -offset)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val start = cal.timeInMillis
            cal.add(Calendar.MONTH, 1)
            val end = cal.timeInMillis
            val label = monthFmt.format(Date(start))
            val inc = payments.filter { it.payment.paymentDate in start until end }.sumOf { it.payment.amount }
            val exp = expenses.filter { it.expenseDate in start until end }.sumOf { it.amount }
            MonthlyBarData(monthLabel = label, income = inc, expense = exp)
        }

        return DashboardMetrics(
            totalCustomers = customers.size,
            totalOrders = orders.size,
            newOrders = newOrders,
            inProductionOrders = inProd,
            awaitingFittingOrders = awaitingFitting,
            completedReadyOrders = completedReady,
            deliveredOrders = delivered,
            overdueOrders = overdue,
            outstandingBalances = outstandingBalances,
            totalMoneyReceived = totalReceived,
            monthlyRevenue = monthlyReceived,
            monthlyExpenses = monthlyExpenses,
            netRecordedIncomeAllTime = totalReceived - totalExpenses,
            netRecordedIncomeMonth = monthlyReceived - monthlyExpenses,
            recentOrders = recentOrders,
            upcomingDeliveries = upcomingDeliveries,
            urgentOrders = urgentOrders,
            todaysAppointments = todaysAppointments,
            recentPayments = payments.take(5),
            lowStockItems = lowStock,
            monthlyBars = bars
        )
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                    return DashmeViewModel(application) as T
                }
            }
    }
}
