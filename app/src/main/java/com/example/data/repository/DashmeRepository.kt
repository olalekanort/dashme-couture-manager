package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.DashmeDatabase
import com.example.data.local.entity.AppointmentEntity
import com.example.data.local.entity.AttendanceEntity
import com.example.data.local.entity.BackupHistoryEntity
import com.example.data.local.entity.BusinessSettingsEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.CustomerMeasurementEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.GarmentCategoryEntity
import com.example.data.local.entity.InventoryItemEntity
import com.example.data.local.entity.InventoryTransactionEntity
import com.example.data.local.entity.MeasurementFieldEntity
import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.OrderItemEntity
import com.example.data.local.entity.OrderPaymentEntity
import com.example.data.local.entity.OrderStatus
import com.example.data.local.entity.OrderStatusHistoryEntity
import com.example.data.local.entity.PaymentType
import com.example.data.local.entity.ReceiptEntity
import com.example.data.local.entity.StaffEntity
import com.example.data.local.entity.StaffTaskEntity
import com.example.data.local.model.AppointmentWithDetails
import com.example.data.local.model.InventoryWithTransactions
import com.example.data.local.model.MeasurementTemplates
import com.example.data.local.model.MeasurementWithFields
import com.example.data.local.model.OrderWithDetails
import com.example.data.local.model.PaymentWithReceiptAndCustomer
import com.example.data.local.model.StaffWithDetails
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale

sealed class CustomerDeleteOutcome {
    data object Deleted : CustomerDeleteOutcome()
    data object ArchivedDueToHistory : CustomerDeleteOutcome()
}

data class OrderCreationInput(
    val customerId: Long,
    val garmentCategory: String,
    val garmentStyleName: String,
    val styleDescription: String,
    val fabricType: String,
    val fabricColour: String,
    val fabricQuantity: String,
    val fabricSuppliedBy: String,
    val numberOfGarments: Int,
    val sewingPreferences: String,
    val specialInstructions: String,
    val referenceImagesJson: String,
    val agreedPrice: Double,
    val advancePayment: Double,
    val advancePaymentMethod: String,
    val advancePaymentReference: String,
    val deliveryDate: Long,
    val assignedStaffId: Long?,
    val isUrgent: Boolean,
    val items: List<OrderItemInput>
)

data class OrderItemInput(
    val itemName: String,
    val garmentCategory: String,
    val quantity: Int,
    val unitPrice: Double,
    val fabricDetails: String,
    val notes: String
)

class DashmeRepository(private val db: DashmeDatabase) {
    private val customerDao = db.customerDao()
    private val orderDao = db.orderDao()
    private val opsDao = db.operationsDao()

    suspend fun ensureSeeded() {
        db.withTransaction {
            if (opsDao.getSettingsSync() == null) {
                opsDao.upsertSettings(BusinessSettingsEntity())
            }
            if (customerDao.getAllGarmentCategoriesSync().isEmpty()) {
                customerDao.insertGarmentCategories(MeasurementTemplates.defaultGarmentCategories())
            }
        }
    }

    // Settings
    fun observeSettings(): Flow<BusinessSettingsEntity> =
        opsDao.observeSettings().map { it ?: BusinessSettingsEntity() }

    suspend fun getSettingsSync(): BusinessSettingsEntity {
        return opsDao.getSettingsSync() ?: BusinessSettingsEntity().also {
            opsDao.upsertSettings(it)
        }
    }

    suspend fun saveSettings(settings: BusinessSettingsEntity) {
        opsDao.upsertSettings(settings.copy(id = 1))
    }

    // Customers
    fun observeActiveCustomers(): Flow<List<CustomerEntity>> = customerDao.observeActiveCustomers()
    fun observeAllCustomers(): Flow<List<CustomerEntity>> = customerDao.observeAllCustomers()
    fun observeCustomerById(id: Long): Flow<CustomerEntity?> = customerDao.observeCustomerById(id)

    suspend fun findDuplicatePhoneCustomer(phone: String, excludeId: Long = -1L): CustomerEntity? {
        val normalized = phone.replace(" ", "").replace("-", "").trim()
        if (normalized.isBlank()) return null
        return customerDao.findByNormalizedPhone(normalized, excludeId)
    }

    suspend fun saveCustomer(
        id: Long = 0L,
        fullName: String,
        phoneNumber: String,
        whatsappNumber: String,
        address: String,
        gender: String,
        photoUri: String,
        notes: String
    ): Long {
        return db.withTransaction {
            ensureSeededInternal()
            val settings = opsDao.getSettingsSync() ?: BusinessSettingsEntity()
            if (id == 0L) {
                val number = formatCode(settings.customerPrefix, settings.nextCustomerSeq)
                opsDao.upsertSettings(settings.copy(nextCustomerSeq = settings.nextCustomerSeq + 1))
                customerDao.insertCustomer(
                    CustomerEntity(
                        customerNumber = number,
                        fullName = fullName.trim(),
                        phoneNumber = phoneNumber.trim(),
                        whatsappNumber = whatsappNumber.trim(),
                        address = address.trim(),
                        gender = gender.trim(),
                        photoUri = photoUri,
                        dateRegistered = System.currentTimeMillis(),
                        notes = notes.trim()
                    )
                )
            } else {
                val existing = customerDao.getCustomerByIdSync(id) ?: error("Customer not found")
                customerDao.updateCustomer(
                    existing.copy(
                        fullName = fullName.trim(),
                        phoneNumber = phoneNumber.trim(),
                        whatsappNumber = whatsappNumber.trim(),
                        address = address.trim(),
                        gender = gender.trim(),
                        photoUri = photoUri,
                        notes = notes.trim()
                    )
                )
                id
            }
        }
    }

    suspend fun deleteOrArchiveCustomer(customerId: Long, forceArchive: Boolean = false): CustomerDeleteOutcome {
        return db.withTransaction {
            val orderCount = customerDao.countOrdersForCustomer(customerId)
            val paymentCount = customerDao.countPaymentsForCustomer(customerId)
            if (orderCount > 0 || paymentCount > 0 || forceArchive) {
                customerDao.archiveCustomer(customerId)
                CustomerDeleteOutcome.ArchivedDueToHistory
            } else {
                customerDao.deleteCustomerById(customerId)
                CustomerDeleteOutcome.Deleted
            }
        }
    }

    suspend fun hasCustomerFinancialOrOrderHistory(customerId: Long): Boolean {
        return customerDao.countOrdersForCustomer(customerId) > 0 ||
            customerDao.countPaymentsForCustomer(customerId) > 0
    }

    suspend fun unarchiveCustomer(customerId: Long) {
        customerDao.unarchiveCustomer(customerId)
    }

    // Garment Categories & Measurements
    fun observeGarmentCategories(): Flow<List<GarmentCategoryEntity>> = customerDao.observeGarmentCategories()

    suspend fun addCustomGarmentCategory(name: String, genderProfile: String): Long {
        val cleanName = name.trim().uppercase(Locale.getDefault())
        return customerDao.insertGarmentCategory(
            GarmentCategoryEntity(
                name = cleanName,
                genderProfile = genderProfile,
                isCustom = true,
                sortOrder = 100
            )
        )
    }

    fun observeMeasurementsForCustomer(customerId: Long): Flow<List<MeasurementWithFields>> =
        customerDao.observeMeasurementsForCustomer(customerId)

    fun observeAllMeasurements(): Flow<List<MeasurementWithFields>> =
        customerDao.observeAllMeasurements()

    suspend fun getMeasurementWithFieldsSync(measurementId: Long): MeasurementWithFields? =
        customerDao.getMeasurementWithFieldsSync(measurementId)

    suspend fun saveMeasurementRecord(
        measurementId: Long = 0L,
        customerId: Long,
        profileGender: String,
        garmentCategoryName: String,
        unit: String,
        recordedAt: Long,
        fittingNotes: String,
        fields: List<MeasurementFieldEntity>
    ): Long {
        return db.withTransaction {
            val now = System.currentTimeMillis()
            val savedId = if (measurementId == 0L) {
                customerDao.insertMeasurement(
                    CustomerMeasurementEntity(
                        customerId = customerId,
                        profileGender = profileGender,
                        garmentCategoryName = garmentCategoryName,
                        unit = unit,
                        recordedAt = recordedAt,
                        updatedAt = now,
                        fittingNotes = fittingNotes.trim()
                    )
                )
            } else {
                customerDao.updateMeasurement(
                    CustomerMeasurementEntity(
                        id = measurementId,
                        customerId = customerId,
                        profileGender = profileGender,
                        garmentCategoryName = garmentCategoryName,
                        unit = unit,
                        recordedAt = recordedAt,
                        updatedAt = now,
                        fittingNotes = fittingNotes.trim()
                    )
                )
                customerDao.deleteFieldsForMeasurement(measurementId)
                measurementId
            }
            val cleanedFields = fields.mapIndexed { idx, field ->
                field.copy(id = 0L, measurementId = savedId, sortOrder = idx)
            }
            customerDao.insertMeasurementFields(cleanedFields)
            savedId
        }
    }

    suspend fun copyMeasurementRecord(sourceMeasurementId: Long, newRecordedAt: Long = System.currentTimeMillis()): Long {
        return db.withTransaction {
            val source = customerDao.getMeasurementWithFieldsSync(sourceMeasurementId)
                ?: error("Source measurement record not found")
            val newId = customerDao.insertMeasurement(
                source.measurement.copy(
                    id = 0L,
                    recordedAt = newRecordedAt,
                    updatedAt = newRecordedAt
                )
            )
            val copiedFields = source.fields.map {
                it.copy(id = 0L, measurementId = newId)
            }
            customerDao.insertMeasurementFields(copiedFields)
            newId
        }
    }

    suspend fun deleteMeasurementRecord(measurementId: Long) {
        customerDao.deleteMeasurementById(measurementId)
    }

    // Orders & Payments & Receipts
    fun observeAllOrdersWithDetails(): Flow<List<OrderWithDetails>> = orderDao.observeAllOrdersWithDetails()
    fun observeOrdersForCustomer(customerId: Long): Flow<List<OrderWithDetails>> = orderDao.observeOrdersForCustomer(customerId)
    fun observeOrderWithDetails(orderId: Long): Flow<OrderWithDetails?> = orderDao.observeOrderWithDetails(orderId)

    fun observeAllPaymentsWithDetails(): Flow<List<PaymentWithReceiptAndCustomer>> =
        orderDao.observeAllPaymentsWithDetails()

    fun observePaymentsForCustomer(customerId: Long): Flow<List<PaymentWithReceiptAndCustomer>> =
        orderDao.observePaymentsForCustomer(customerId)

    fun observeReceiptById(receiptId: Long): Flow<ReceiptEntity?> =
        orderDao.observeReceiptById(receiptId)

    suspend fun createOrder(input: OrderCreationInput): Long {
        return db.withTransaction {
            ensureSeededInternal()
            val settings = opsDao.getSettingsSync() ?: BusinessSettingsEntity()
            val orderNumber = formatCode(settings.orderPrefix, settings.nextOrderSeq)
            var nextReceiptSeq = settings.nextReceiptSeq
            val now = System.currentTimeMillis()

            val orderId = orderDao.insertOrder(
                OrderEntity(
                    orderNumber = orderNumber,
                    customerId = input.customerId,
                    dateReceived = now,
                    garmentCategory = input.garmentCategory.trim(),
                    garmentStyleName = input.garmentStyleName.trim(),
                    styleDescription = input.styleDescription.trim(),
                    fabricType = input.fabricType.trim(),
                    fabricColour = input.fabricColour.trim(),
                    fabricQuantity = input.fabricQuantity.trim(),
                    fabricSuppliedBy = input.fabricSuppliedBy,
                    numberOfGarments = input.numberOfGarments.coerceAtLeast(1),
                    sewingPreferences = input.sewingPreferences.trim(),
                    specialInstructions = input.specialInstructions.trim(),
                    referenceImagesJson = input.referenceImagesJson,
                    agreedPrice = input.agreedPrice,
                    deliveryDate = input.deliveryDate,
                    assignedStaffId = input.assignedStaffId,
                    isUrgent = input.isUrgent,
                    status = OrderStatus.PENDING,
                    createdAt = now,
                    updatedAt = now
                )
            )

            val itemEntities = if (input.items.isNotEmpty()) {
                input.items.map {
                    OrderItemEntity(
                        orderId = orderId,
                        itemName = it.itemName.trim(),
                        garmentCategory = it.garmentCategory.trim(),
                        quantity = it.quantity.coerceAtLeast(1),
                        unitPrice = it.unitPrice,
                        fabricDetails = it.fabricDetails.trim(),
                        notes = it.notes.trim()
                    )
                }
            } else {
                listOf(
                    OrderItemEntity(
                        orderId = orderId,
                        itemName = input.garmentStyleName.trim(),
                        garmentCategory = input.garmentCategory.trim(),
                        quantity = input.numberOfGarments.coerceAtLeast(1),
                        unitPrice = input.agreedPrice / input.numberOfGarments.coerceAtLeast(1),
                        fabricDetails = listOf(input.fabricType, input.fabricColour, input.fabricQuantity)
                            .filter { it.isNotBlank() }.joinToString(" • "),
                        notes = input.styleDescription.trim()
                    )
                )
            }
            orderDao.insertOrderItems(itemEntities)

            orderDao.insertStatusHistory(
                OrderStatusHistoryEntity(
                    orderId = orderId,
                    status = OrderStatus.PENDING,
                    changedAt = now,
                    notes = "Order created"
                )
            )

            if (input.advancePayment > 0.0) {
                val customer = customerDao.getCustomerByIdSync(input.customerId)
                    ?: error("Customer not found")
                val paymentId = orderDao.insertPayment(
                    OrderPaymentEntity(
                        orderId = orderId,
                        customerId = input.customerId,
                        amount = input.advancePayment,
                        paymentDate = now,
                        paymentMethod = input.advancePaymentMethod,
                        paymentType = PaymentType.ADVANCE,
                        reference = input.advancePaymentReference.trim(),
                        notes = "Advance payment on order creation",
                        overpaymentConfirmed = input.advancePayment > input.agreedPrice
                    )
                )
                val receiptNumber = formatCode(settings.receiptPrefix, nextReceiptSeq)
                nextReceiptSeq += 1
                orderDao.insertReceipt(
                    ReceiptEntity(
                        receiptNumber = receiptNumber,
                        paymentId = paymentId,
                        orderId = orderId,
                        customerId = input.customerId,
                        customerName = customer.fullName,
                        orderNumber = orderNumber,
                        amount = input.advancePayment,
                        previousBalance = input.agreedPrice,
                        newBalance = (input.agreedPrice - input.advancePayment).coerceAtLeast(0.0),
                        paymentDate = now,
                        paymentMethod = input.advancePaymentMethod,
                        generatedAt = now
                    )
                )
            }

            opsDao.upsertSettings(
                settings.copy(
                    nextOrderSeq = settings.nextOrderSeq + 1,
                    nextReceiptSeq = nextReceiptSeq
                )
            )

            orderId
        }
    }

    suspend fun updateOrderDetails(
        order: OrderEntity,
        items: List<OrderItemEntity>? = null
    ) {
        db.withTransaction {
            orderDao.updateOrder(order.copy(updatedAt = System.currentTimeMillis()))
            if (items != null) {
                orderDao.deleteItemsForOrder(order.id)
                orderDao.insertOrderItems(items.map { it.copy(id = 0L, orderId = order.id) })
            }
        }
    }

    suspend fun updateOrderStatus(orderId: Long, newStatus: String, notes: String = "") {
        db.withTransaction {
            val details = orderDao.getOrderWithDetailsSync(orderId) ?: error("Order not found")
            val now = System.currentTimeMillis()
            orderDao.updateOrder(details.order.copy(status = newStatus, updatedAt = now))
            orderDao.insertStatusHistory(
                OrderStatusHistoryEntity(
                    orderId = orderId,
                    status = newStatus,
                    changedAt = now,
                    notes = notes.trim()
                )
            )
        }
    }

    suspend fun recordOrderPayment(
        orderId: Long,
        amount: Double,
        paymentMethod: String,
        paymentType: String,
        paymentDate: Long,
        reference: String,
        notes: String,
        overpaymentConfirmed: Boolean
    ): Long {
        require(amount > 0.0) { "Payment amount must be greater than zero" }
        return db.withTransaction {
            ensureSeededInternal()
            val details = orderDao.getOrderWithDetailsSync(orderId) ?: error("Order not found")
            val previousBalance = (details.order.agreedPrice - details.totalPaid).coerceAtLeast(0.0)
            if (amount > previousBalance && !overpaymentConfirmed) {
                error("Overpayment requires explicit owner confirmation")
            }
            val newBalance = (details.order.agreedPrice - (details.totalPaid + amount)).coerceAtLeast(0.0)
            val settings = opsDao.getSettingsSync() ?: BusinessSettingsEntity()
            val receiptNumber = formatCode(settings.receiptPrefix, settings.nextReceiptSeq)
            opsDao.upsertSettings(settings.copy(nextReceiptSeq = settings.nextReceiptSeq + 1))

            val paymentId = orderDao.insertPayment(
                OrderPaymentEntity(
                    orderId = orderId,
                    customerId = details.customer.id,
                    amount = amount,
                    paymentDate = paymentDate,
                    paymentMethod = paymentMethod,
                    paymentType = paymentType,
                    reference = reference.trim(),
                    notes = notes.trim(),
                    overpaymentConfirmed = overpaymentConfirmed
                )
            )

            val receiptId = orderDao.insertReceipt(
                ReceiptEntity(
                    receiptNumber = receiptNumber,
                    paymentId = paymentId,
                    orderId = orderId,
                    customerId = details.customer.id,
                    customerName = details.customer.fullName,
                    orderNumber = details.order.orderNumber,
                    amount = amount,
                    previousBalance = previousBalance,
                    newBalance = newBalance,
                    paymentDate = paymentDate,
                    paymentMethod = paymentMethod,
                    generatedAt = System.currentTimeMillis()
                )
            )
            receiptId
        }
    }

    // Staff & Attendance & Tasks
    fun observeAllStaffWithDetails(): Flow<List<StaffWithDetails>> = opsDao.observeAllStaffWithDetails()
    fun observeAllStaff(): Flow<List<StaffEntity>> = opsDao.observeAllStaff()

    suspend fun saveStaff(staff: StaffEntity): Long {
        return if (staff.id == 0L) {
            opsDao.insertStaff(staff)
        } else {
            opsDao.updateStaff(staff)
            staff.id
        }
    }

    suspend fun deleteStaff(staffId: Long) = opsDao.deleteStaffById(staffId)

    suspend fun recordAttendance(attendance: AttendanceEntity): Long {
        return db.withTransaction {
            val existing = opsDao.getAttendanceForDay(attendance.staffId, attendance.dateMillis)
            if (existing != null && attendance.id == 0L) {
                val updated = attendance.copy(id = existing.id)
                opsDao.updateAttendance(updated)
                existing.id
            } else if (attendance.id != 0L) {
                opsDao.updateAttendance(attendance)
                attendance.id
            } else {
                opsDao.insertAttendance(attendance)
            }
        }
    }

    suspend fun confirmAttendanceFine(attendanceId: Long, fineAmount: Double) {
        db.withTransaction {
            val all = opsDao.getAllAttendanceSync()
            val target = all.firstOrNull { it.id == attendanceId } ?: return@withTransaction
            opsDao.updateAttendance(
                target.copy(
                    lateActionType = "FINE_CONFIRMED",
                    fineAmount = fineAmount,
                    fineConfirmedByOwner = true
                )
            )
        }
    }

    suspend fun saveStaffTask(task: StaffTaskEntity): Long {
        return if (task.id == 0L) {
            opsDao.insertStaffTask(task)
        } else {
            opsDao.updateStaffTask(task)
            task.id
        }
    }

    // Inventory (never silently reduce inventory: always record transaction!)
    fun observeInventoryWithTransactions(): Flow<List<InventoryWithTransactions>> =
        opsDao.observeInventoryWithTransactions()

    suspend fun addInventoryItem(item: InventoryItemEntity, initialNotes: String = "Initial stock entry"): Long {
        return db.withTransaction {
            val itemId = opsDao.insertInventoryItem(item)
            if (item.quantity != 0.0) {
                opsDao.insertInventoryTransaction(
                    InventoryTransactionEntity(
                        inventoryItemId = itemId,
                        transactionType = "PURCHASE",
                        quantityDelta = item.quantity,
                        quantityAfter = item.quantity,
                        unitCost = item.purchasePrice,
                        notes = initialNotes,
                        createdAt = System.currentTimeMillis()
                    )
                )
            }
            itemId
        }
    }

    suspend fun updateInventoryMetadata(item: InventoryItemEntity) {
        opsDao.updateInventoryItem(item.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun recordInventoryMovement(
        inventoryItemId: Long,
        transactionType: String, // "PURCHASE", "USAGE", "ADJUSTMENT"
        quantityAmount: Double, // positive magnitude for PURCHASE/USAGE; signed delta for ADJUSTMENT
        unitCost: Double = 0.0,
        orderId: Long? = null,
        notes: String = ""
    ) {
        db.withTransaction {
            val item = opsDao.getInventoryItemByIdSync(inventoryItemId) ?: error("Inventory item not found")
            val delta = when (transactionType) {
                "PURCHASE" -> kotlin.math.abs(quantityAmount)
                "USAGE" -> -kotlin.math.abs(quantityAmount)
                else -> quantityAmount
            }
            val newQty = (item.quantity + delta).coerceAtLeast(0.0)
            val actualDelta = newQty - item.quantity
            opsDao.updateInventoryItem(
                item.copy(
                    quantity = newQty,
                    purchasePrice = if (transactionType == "PURCHASE" && unitCost > 0.0) unitCost else item.purchasePrice,
                    updatedAt = System.currentTimeMillis()
                )
            )
            opsDao.insertInventoryTransaction(
                InventoryTransactionEntity(
                    inventoryItemId = inventoryItemId,
                    transactionType = transactionType,
                    quantityDelta = actualDelta,
                    quantityAfter = newQty,
                    unitCost = unitCost,
                    orderId = orderId,
                    notes = notes.trim(),
                    createdAt = System.currentTimeMillis()
                )
            )
        }
    }

    // Appointments
    fun observeAllAppointments(): Flow<List<AppointmentWithDetails>> = opsDao.observeAllAppointments()

    suspend fun saveAppointment(appointment: AppointmentEntity): Long {
        return if (appointment.id == 0L) {
            opsDao.insertAppointment(appointment)
        } else {
            opsDao.updateAppointment(appointment)
            appointment.id
        }
    }

    suspend fun deleteAppointment(appointmentId: Long) = opsDao.deleteAppointmentById(appointmentId)

    // Expenses
    fun observeAllExpenses(): Flow<List<ExpenseEntity>> = opsDao.observeAllExpenses()

    suspend fun saveExpense(expense: ExpenseEntity): Long {
        return if (expense.id == 0L) {
            opsDao.insertExpense(expense)
        } else {
            opsDao.updateExpense(expense)
            expense.id
        }
    }

    suspend fun deleteExpense(expenseId: Long) = opsDao.deleteExpenseById(expenseId)

    // Backup History
    fun observeBackupHistory(): Flow<List<BackupHistoryEntity>> = opsDao.observeBackupHistory()

    suspend fun logBackupHistory(entry: BackupHistoryEntity): Long = opsDao.insertBackupHistory(entry)

    private suspend fun ensureSeededInternal() {
        if (opsDao.getSettingsSync() == null) {
            opsDao.upsertSettings(BusinessSettingsEntity())
        }
        if (customerDao.getAllGarmentCategoriesSync().isEmpty()) {
            customerDao.insertGarmentCategories(MeasurementTemplates.defaultGarmentCategories())
        }
    }

    private fun formatCode(prefix: String, seq: Int): String {
        return String.format(Locale.US, "%s-%04d", prefix.trim().ifBlank { "DC" }, seq)
    }
}
