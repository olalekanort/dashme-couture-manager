package com.example.util

import android.content.Context
import android.net.Uri
import android.util.Base64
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
import com.example.data.local.entity.OrderStatusHistoryEntity
import com.example.data.local.entity.ReceiptEntity
import com.example.data.local.entity.StaffEntity
import com.example.data.local.entity.StaffTaskEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

sealed class BackupOutcome {
    data class Success(val recordCount: Int, val encrypted: Boolean) : BackupOutcome()
    data class Error(val message: String) : BackupOutcome()
}

sealed class RestorePreviewResult {
    data class Ready(
        val rawJson: JSONObject,
        val exportedAt: Long,
        val totalRecords: Int,
        val customerCount: Int,
        val orderCount: Int
    ) : RestorePreviewResult()
    data object PasswordRequired : RestorePreviewResult()
    data class Error(val message: String) : RestorePreviewResult()
}

object BackupManager {
    private const val BACKUP_FORMAT = "DASHME_COUTURE_BACKUP_V1"
    private const val ENCRYPTED_FORMAT = "DASHME_COUTURE_ENC_V1"

    suspend fun exportBackupToUri(
        context: Context,
        db: DashmeDatabase,
        uri: Uri,
        password: String?
    ): BackupOutcome = withContext(Dispatchers.IO) {
        try {
            val (payloadJson, totalCount) = serializeDatabaseToJson(db)
            val finalContent = if (!password.isNullOrBlank()) {
                encryptBackup(payloadJson.toString(), password)
            } else {
                payloadJson.toString(2)
            }
            val bytes = finalContent.toByteArray(Charsets.UTF_8)
            val stream = context.contentResolver.openOutputStream(uri)
                ?: return@withContext BackupOutcome.Error("Unable to open destination file.")
            stream.use { out ->
                out.write(bytes)
                out.flush()
            }
            BackupOutcome.Success(recordCount = totalCount, encrypted = !password.isNullOrBlank())
        } catch (e: Exception) {
            BackupOutcome.Error(e.message ?: "Backup export failed.")
        }
    }

    suspend fun inspectBackupFromUri(
        context: Context,
        uri: Uri,
        password: String?
    ): RestorePreviewResult = withContext(Dispatchers.IO) {
        try {
            val text = context.contentResolver.openInputStream(uri)?.use {
                it.bufferedReader(Charsets.UTF_8).readText()
            } ?: return@withContext RestorePreviewResult.Error("Could not read the selected file.")

            val root = JSONObject(text)
            val payload = when (root.optString("format")) {
                ENCRYPTED_FORMAT -> {
                    if (password.isNullOrBlank()) {
                        return@withContext RestorePreviewResult.PasswordRequired
                    }
                    val decrypted = decryptBackup(root, password)
                        ?: return@withContext RestorePreviewResult.Error("Incorrect backup password or corrupted file.")
                    JSONObject(decrypted)
                }
                BACKUP_FORMAT -> root
                else -> return@withContext RestorePreviewResult.Error("Selected file is not a valid Dashme Couture backup.")
            }

            if (payload.optString("format") != BACKUP_FORMAT) {
                return@withContext RestorePreviewResult.Error("Unsupported backup format.")
            }

            val customers = payload.optJSONArray("customers")?.length() ?: 0
            val orders = payload.optJSONArray("orders")?.length() ?: 0
            val total = payload.optInt("totalRecords", customers + orders)
            val exportedAt = payload.optLong("exportedAt", System.currentTimeMillis())

            RestorePreviewResult.Ready(
                rawJson = payload,
                exportedAt = exportedAt,
                totalRecords = total,
                customerCount = customers,
                orderCount = orders
            )
        } catch (e: Exception) {
            RestorePreviewResult.Error(e.message ?: "Failed to parse backup file.")
        }
    }

    suspend fun restoreFromJson(db: DashmeDatabase, root: JSONObject): Int = withContext(Dispatchers.IO) {
        val customerDao = db.customerDao()
        val orderDao = db.orderDao()
        val opsDao = db.operationsDao()

        db.withTransaction {
            db.clearAllTables()

            val settingsList = parseSettings(root.optJSONObject("settings"))
            opsDao.upsertSettings(settingsList)

            val categories = parseCategories(root.optJSONArray("garment_categories"))
            if (categories.isNotEmpty()) customerDao.insertGarmentCategories(categories)

            val customers = parseCustomers(root.optJSONArray("customers"))
            if (customers.isNotEmpty()) customerDao.insertCustomersBulk(customers)

            val staff = parseStaff(root.optJSONArray("staff"))
            if (staff.isNotEmpty()) opsDao.insertStaffBulk(staff)

            val measurements = parseMeasurements(root.optJSONArray("customer_measurements"))
            if (measurements.isNotEmpty()) customerDao.insertMeasurementsBulk(measurements)

            val measurementFields = parseMeasurementFields(root.optJSONArray("measurement_fields"))
            if (measurementFields.isNotEmpty()) customerDao.insertMeasurementFieldsBulk(measurementFields)

            val orders = parseOrders(root.optJSONArray("orders"))
            if (orders.isNotEmpty()) orderDao.insertOrdersBulk(orders)

            val orderItems = parseOrderItems(root.optJSONArray("order_items"))
            if (orderItems.isNotEmpty()) orderDao.insertOrderItemsBulk(orderItems)

            val payments = parsePayments(root.optJSONArray("order_payments"))
            if (payments.isNotEmpty()) orderDao.insertPaymentsBulk(payments)

            val statusHistory = parseStatusHistory(root.optJSONArray("order_status_history"))
            if (statusHistory.isNotEmpty()) orderDao.insertStatusHistoryBulk(statusHistory)

            val receipts = parseReceipts(root.optJSONArray("receipts"))
            if (receipts.isNotEmpty()) orderDao.insertReceiptsBulk(receipts)

            val attendance = parseAttendance(root.optJSONArray("attendance"))
            if (attendance.isNotEmpty()) opsDao.insertAttendanceBulk(attendance)

            val tasks = parseTasks(root.optJSONArray("staff_tasks"))
            if (tasks.isNotEmpty()) opsDao.insertStaffTasksBulk(tasks)

            val invItems = parseInventoryItems(root.optJSONArray("inventory_items"))
            if (invItems.isNotEmpty()) opsDao.insertInventoryItemsBulk(invItems)

            val invTx = parseInventoryTx(root.optJSONArray("inventory_transactions"))
            if (invTx.isNotEmpty()) opsDao.insertInventoryTransactionsBulk(invTx)

            val appointments = parseAppointments(root.optJSONArray("appointments"))
            if (appointments.isNotEmpty()) opsDao.insertAppointmentsBulk(appointments)

            val expenses = parseExpenses(root.optJSONArray("expenses"))
            if (expenses.isNotEmpty()) opsDao.insertExpensesBulk(expenses)

            val history = parseBackupHistory(root.optJSONArray("backup_history"))
            if (history.isNotEmpty()) opsDao.insertBackupHistoryBulk(history)

            customers.size + orders.size + payments.size + measurements.size +
                staff.size + invItems.size + appointments.size + expenses.size
        }
    }

    suspend fun serializeDatabaseToJson(db: DashmeDatabase): Pair<JSONObject, Int> {
        val customerDao = db.customerDao()
        val orderDao = db.orderDao()
        val opsDao = db.operationsDao()

        val settings = opsDao.getSettingsSync() ?: BusinessSettingsEntity()
        val categories = customerDao.getAllGarmentCategoriesSync()
        val customers = customerDao.getAllCustomersSync()
        val measurements = customerDao.getAllMeasurementsSync()
        val measurementFields = customerDao.getAllMeasurementFieldsSync()
        val orders = orderDao.getAllOrdersSync()
        val orderItems = orderDao.getAllOrderItemsSync()
        val payments = orderDao.getAllPaymentsSync()
        val statusHistory = orderDao.getAllStatusHistorySync()
        val receipts = orderDao.getAllReceiptsSync()
        val staff = opsDao.getAllStaffSync()
        val attendance = opsDao.getAllAttendanceSync()
        val tasks = opsDao.getAllStaffTasksSync()
        val invItems = opsDao.getAllInventoryItemsSync()
        val invTx = opsDao.getAllInventoryTransactionsSync()
        val appointments = opsDao.getAllAppointmentsSync()
        val expenses = opsDao.getAllExpensesSync()
        val backupHistory = opsDao.getAllBackupHistorySync()

        val totalRecords = customers.size + measurements.size + orders.size + payments.size +
            staff.size + attendance.size + tasks.size + invItems.size + invTx.size +
            appointments.size + expenses.size

        val root = JSONObject().apply {
            put("format", BACKUP_FORMAT)
            put("exportedAt", System.currentTimeMillis())
            put("totalRecords", totalRecords)
            put("settings", settingsToJson(settings))
            put("garment_categories", JSONArray(categories.map { categoryToJson(it) }))
            put("customers", JSONArray(customers.map { customerToJson(it) }))
            put("customer_measurements", JSONArray(measurements.map { measurementToJson(it) }))
            put("measurement_fields", JSONArray(measurementFields.map { fieldToJson(it) }))
            put("orders", JSONArray(orders.map { orderToJson(it) }))
            put("order_items", JSONArray(orderItems.map { orderItemToJson(it) }))
            put("order_payments", JSONArray(payments.map { paymentToJson(it) }))
            put("order_status_history", JSONArray(statusHistory.map { statusHistoryToJson(it) }))
            put("receipts", JSONArray(receipts.map { receiptToJson(it) }))
            put("staff", JSONArray(staff.map { staffToJson(it) }))
            put("attendance", JSONArray(attendance.map { attendanceToJson(it) }))
            put("staff_tasks", JSONArray(tasks.map { taskToJson(it) }))
            put("inventory_items", JSONArray(invItems.map { invItemToJson(it) }))
            put("inventory_transactions", JSONArray(invTx.map { invTxToJson(it) }))
            put("appointments", JSONArray(appointments.map { appointmentToJson(it) }))
            put("expenses", JSONArray(expenses.map { expenseToJson(it) }))
            put("backup_history", JSONArray(backupHistory.map { backupHistoryToJson(it) }))
        }
        return root to totalRecords
    }

    private fun encryptBackup(plainText: String, password: String): String {
        val random = SecureRandom()
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val iv = ByteArray(12).also { random.nextBytes(it) }
        val keySpec = PBEKeySpec(password.toCharArray(), salt, 65536, 256)
        val secretKey = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(keySpec)
        val aesKey = SecretKeySpec(secretKey.encoded, "AES")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, aesKey, GCMParameterSpec(128, iv))
        val cipherText = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))

        return JSONObject().apply {
            put("format", ENCRYPTED_FORMAT)
            put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
            put("ciphertext", Base64.encodeToString(cipherText, Base64.NO_WRAP))
        }.toString(2)
    }

    private fun decryptBackup(root: JSONObject, password: String): String? {
        return runCatching {
            val salt = Base64.decode(root.getString("salt"), Base64.NO_WRAP)
            val iv = Base64.decode(root.getString("iv"), Base64.NO_WRAP)
            val cipherText = Base64.decode(root.getString("ciphertext"), Base64.NO_WRAP)
            val keySpec = PBEKeySpec(password.toCharArray(), salt, 65536, 256)
            val secretKey = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(keySpec)
            val aesKey = SecretKeySpec(secretKey.encoded, "AES")
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, aesKey, GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherText), Charsets.UTF_8)
        }.getOrNull()
    }

    // Serialization helpers
    private fun settingsToJson(s: BusinessSettingsEntity) = JSONObject().apply {
        put("id", s.id); put("businessName", s.businessName); put("tagline", s.tagline)
        put("logoUri", s.logoUri); put("phoneNumber", s.phoneNumber); put("whatsappNumber", s.whatsappNumber)
        put("address", s.address); put("currencySymbol", s.currencySymbol); put("currencyCode", s.currencyCode)
        put("defaultMeasurementUnit", s.defaultMeasurementUnit); put("customerPrefix", s.customerPrefix)
        put("nextCustomerSeq", s.nextCustomerSeq); put("orderPrefix", s.orderPrefix); put("nextOrderSeq", s.nextOrderSeq)
        put("receiptPrefix", s.receiptPrefix); put("nextReceiptSeq", s.nextReceiptSeq)
        put("defaultDeliveryDays", s.defaultDeliveryDays); put("shopOpeningHour", s.shopOpeningHour)
        put("shopOpeningMinute", s.shopOpeningMinute); put("latenessGraceHour", s.latenessGraceHour)
        put("latenessGraceMinute", s.latenessGraceMinute); put("latePolicyDescription", s.latePolicyDescription)
        put("defaultLateFineAmount", s.defaultLateFineAmount); put("notificationsEnabled", s.notificationsEnabled)
        put("themeMode", s.themeMode)
    }

    private fun parseSettings(o: JSONObject?): BusinessSettingsEntity {
        if (o == null) return BusinessSettingsEntity()
        return BusinessSettingsEntity(
            id = 1L,
            businessName = o.optString("businessName", "Dashme Couture"),
            tagline = o.optString("tagline", "Create. Manage. Deliver."),
            logoUri = o.optString("logoUri", ""),
            phoneNumber = o.optString("phoneNumber", ""),
            whatsappNumber = o.optString("whatsappNumber", ""),
            address = o.optString("address", ""),
            currencySymbol = o.optString("currencySymbol", "₦"),
            currencyCode = o.optString("currencyCode", "NGN"),
            defaultMeasurementUnit = o.optString("defaultMeasurementUnit", "INCHES"),
            customerPrefix = o.optString("customerPrefix", "DC-CUS"),
            nextCustomerSeq = o.optInt("nextCustomerSeq", 1),
            orderPrefix = o.optString("orderPrefix", "DC-ORD"),
            nextOrderSeq = o.optInt("nextOrderSeq", 1),
            receiptPrefix = o.optString("receiptPrefix", "DC-RCT"),
            nextReceiptSeq = o.optInt("nextReceiptSeq", 1),
            defaultDeliveryDays = o.optInt("defaultDeliveryDays", 14),
            shopOpeningHour = o.optInt("shopOpeningHour", 9),
            shopOpeningMinute = o.optInt("shopOpeningMinute", 0),
            latenessGraceHour = o.optInt("latenessGraceHour", 10),
            latenessGraceMinute = o.optInt("latenessGraceMinute", 0),
            latePolicyDescription = o.optString("latePolicyDescription", ""),
            defaultLateFineAmount = o.optDouble("defaultLateFineAmount", 1000.0),
            notificationsEnabled = o.optBoolean("notificationsEnabled", true),
            themeMode = o.optString("themeMode", "SYSTEM")
        )
    }

    private fun categoryToJson(c: GarmentCategoryEntity) = JSONObject().apply {
        put("id", c.id); put("name", c.name); put("genderProfile", c.genderProfile)
        put("isCustom", c.isCustom); put("sortOrder", c.sortOrder)
    }
    private fun parseCategories(arr: JSONArray?) = (0 until (arr?.length() ?: 0)).map {
        val o = arr!!.getJSONObject(it)
        GarmentCategoryEntity(o.getLong("id"), o.getString("name"), o.getString("genderProfile"), o.optBoolean("isCustom"), o.optInt("sortOrder"))
    }

    private fun customerToJson(c: CustomerEntity) = JSONObject().apply {
        put("id", c.id); put("customerNumber", c.customerNumber); put("fullName", c.fullName)
        put("phoneNumber", c.phoneNumber); put("whatsappNumber", c.whatsappNumber)
        put("address", c.address); put("gender", c.gender); put("photoUri", c.photoUri)
        put("dateRegistered", c.dateRegistered); put("notes", c.notes); put("isArchived", c.isArchived)
    }
    private fun parseCustomers(arr: JSONArray?) = (0 until (arr?.length() ?: 0)).map {
        val o = arr!!.getJSONObject(it)
        CustomerEntity(
            o.getLong("id"), o.getString("customerNumber"), o.getString("fullName"),
            o.getString("phoneNumber"), o.optString("whatsappNumber"), o.optString("address"),
            o.optString("gender"), o.optString("photoUri"), o.optLong("dateRegistered"),
            o.optString("notes"), o.optBoolean("isArchived")
        )
    }

    private fun measurementToJson(m: CustomerMeasurementEntity) = JSONObject().apply {
        put("id", m.id); put("customerId", m.customerId); put("profileGender", m.profileGender)
        put("garmentCategoryName", m.garmentCategoryName); put("unit", m.unit)
        put("recordedAt", m.recordedAt); put("updatedAt", m.updatedAt); put("fittingNotes", m.fittingNotes)
    }
    private fun parseMeasurements(arr: JSONArray?) = (0 until (arr?.length() ?: 0)).map {
        val o = arr!!.getJSONObject(it)
        CustomerMeasurementEntity(
            o.getLong("id"), o.getLong("customerId"), o.getString("profileGender"),
            o.getString("garmentCategoryName"), o.optString("unit", "INCHES"),
            o.optLong("recordedAt"), o.optLong("updatedAt"), o.optString("fittingNotes")
        )
    }

    private fun fieldToJson(f: MeasurementFieldEntity) = JSONObject().apply {
        put("id", f.id); put("measurementId", f.measurementId); put("fieldName", f.fieldName)
        put("value", f.value); put("sectionName", f.sectionName); put("isCustom", f.isCustom); put("sortOrder", f.sortOrder)
    }
    private fun parseMeasurementFields(arr: JSONArray?) = (0 until (arr?.length() ?: 0)).map {
        val o = arr!!.getJSONObject(it)
        MeasurementFieldEntity(
            o.getLong("id"), o.getLong("measurementId"), o.getString("fieldName"),
            o.getDouble("value"), o.optString("sectionName", "Core Measurements"),
            o.optBoolean("isCustom"), o.optInt("sortOrder")
        )
    }

    private fun orderToJson(x: OrderEntity) = JSONObject().apply {
        put("id", x.id); put("orderNumber", x.orderNumber); put("customerId", x.customerId)
        put("dateReceived", x.dateReceived); put("garmentCategory", x.garmentCategory)
        put("garmentStyleName", x.garmentStyleName); put("styleDescription", x.styleDescription)
        put("fabricType", x.fabricType); put("fabricColour", x.fabricColour); put("fabricQuantity", x.fabricQuantity)
        put("fabricSuppliedBy", x.fabricSuppliedBy); put("numberOfGarments", x.numberOfGarments)
        put("sewingPreferences", x.sewingPreferences); put("specialInstructions", x.specialInstructions)
        put("referenceImagesJson", x.referenceImagesJson); put("agreedPrice", x.agreedPrice)
        put("deliveryDate", x.deliveryDate); put("assignedStaffId", x.assignedStaffId ?: JSONObject.NULL)
        put("isUrgent", x.isUrgent); put("status", x.status); put("createdAt", x.createdAt); put("updatedAt", x.updatedAt)
    }
    private fun parseOrders(arr: JSONArray?) = (0 until (arr?.length() ?: 0)).map {
        val o = arr!!.getJSONObject(it)
        OrderEntity(
            o.getLong("id"), o.getString("orderNumber"), o.getLong("customerId"),
            o.optLong("dateReceived"), o.optString("garmentCategory"), o.optString("garmentStyleName"),
            o.optString("styleDescription"), o.optString("fabricType"), o.optString("fabricColour"),
            o.optString("fabricQuantity"), o.optString("fabricSuppliedBy", "CUSTOMER"),
            o.optInt("numberOfGarments", 1), o.optString("sewingPreferences"),
            o.optString("specialInstructions"), o.optString("referenceImagesJson", "[]"),
            o.optDouble("agreedPrice"), o.optLong("deliveryDate"),
            if (o.isNull("assignedStaffId")) null else o.getLong("assignedStaffId"),
            o.optBoolean("isUrgent"), o.optString("status", "PENDING"),
            o.optLong("createdAt"), o.optLong("updatedAt")
        )
    }

    private fun orderItemToJson(x: OrderItemEntity) = JSONObject().apply {
        put("id", x.id); put("orderId", x.orderId); put("itemName", x.itemName)
        put("garmentCategory", x.garmentCategory); put("quantity", x.quantity)
        put("unitPrice", x.unitPrice); put("fabricDetails", x.fabricDetails); put("notes", x.notes)
    }
    private fun parseOrderItems(arr: JSONArray?) = (0 until (arr?.length() ?: 0)).map {
        val o = arr!!.getJSONObject(it)
        OrderItemEntity(
            o.getLong("id"), o.getLong("orderId"), o.getString("itemName"),
            o.optString("garmentCategory"), o.optInt("quantity", 1),
            o.optDouble("unitPrice"), o.optString("fabricDetails"), o.optString("notes")
        )
    }

    private fun paymentToJson(p: OrderPaymentEntity) = JSONObject().apply {
        put("id", p.id); put("orderId", p.orderId); put("customerId", p.customerId)
        put("amount", p.amount); put("paymentDate", p.paymentDate); put("paymentMethod", p.paymentMethod)
        put("paymentType", p.paymentType); put("reference", p.reference); put("notes", p.notes)
        put("overpaymentConfirmed", p.overpaymentConfirmed)
    }
    private fun parsePayments(arr: JSONArray?) = (0 until (arr?.length() ?: 0)).map {
        val o = arr!!.getJSONObject(it)
        OrderPaymentEntity(
            o.getLong("id"), o.getLong("orderId"), o.getLong("customerId"),
            o.getDouble("amount"), o.optLong("paymentDate"), o.optString("paymentMethod", "CASH"),
            o.optString("paymentType", "INSTALMENT"), o.optString("reference"),
            o.optString("notes"), o.optBoolean("overpaymentConfirmed")
        )
    }

    private fun statusHistoryToJson(h: OrderStatusHistoryEntity) = JSONObject().apply {
        put("id", h.id); put("orderId", h.orderId); put("status", h.status); put("changedAt", h.changedAt); put("notes", h.notes)
    }
    private fun parseStatusHistory(arr: JSONArray?) = (0 until (arr?.length() ?: 0)).map {
        val o = arr!!.getJSONObject(it)
        OrderStatusHistoryEntity(o.getLong("id"), o.getLong("orderId"), o.getString("status"), o.optLong("changedAt"), o.optString("notes"))
    }

    private fun receiptToJson(r: ReceiptEntity) = JSONObject().apply {
        put("id", r.id); put("receiptNumber", r.receiptNumber); put("paymentId", r.paymentId)
        put("orderId", r.orderId); put("customerId", r.customerId); put("customerName", r.customerName)
        put("orderNumber", r.orderNumber); put("amount", r.amount); put("previousBalance", r.previousBalance)
        put("newBalance", r.newBalance); put("paymentDate", r.paymentDate); put("paymentMethod", r.paymentMethod)
        put("generatedAt", r.generatedAt)
    }
    private fun parseReceipts(arr: JSONArray?) = (0 until (arr?.length() ?: 0)).map {
        val o = arr!!.getJSONObject(it)
        ReceiptEntity(
            o.getLong("id"), o.getString("receiptNumber"), o.getLong("paymentId"),
            o.getLong("orderId"), o.getLong("customerId"), o.getString("customerName"),
            o.getString("orderNumber"), o.getDouble("amount"), o.getDouble("previousBalance"),
            o.getDouble("newBalance"), o.optLong("paymentDate"), o.optString("paymentMethod"),
            o.optLong("generatedAt")
        )
    }

    private fun staffToJson(s: StaffEntity) = JSONObject().apply {
        put("id", s.id); put("fullName", s.fullName); put("phoneNumber", s.phoneNumber)
        put("address", s.address); put("photoUri", s.photoUri); put("role", s.role)
        put("dateJoined", s.dateJoined); put("status", s.status); put("learningProgress", s.learningProgress); put("notes", s.notes)
    }
    private fun parseStaff(arr: JSONArray?) = (0 until (arr?.length() ?: 0)).map {
        val o = arr!!.getJSONObject(it)
        StaffEntity(
            o.getLong("id"), o.getString("fullName"), o.optString("phoneNumber"),
            o.optString("address"), o.optString("photoUri"), o.optString("role", "APPRENTICE"),
            o.optLong("dateJoined"), o.optString("status", "ACTIVE"),
            o.optInt("learningProgress"), o.optString("notes")
        )
    }

    private fun attendanceToJson(a: AttendanceEntity) = JSONObject().apply {
        put("id", a.id); put("staffId", a.staffId); put("dateMillis", a.dateMillis)
        put("checkInTimeMinutes", a.checkInTimeMinutes ?: JSONObject.NULL)
        put("status", a.status); put("permissionBeforeDeadline", a.permissionBeforeDeadline)
        put("lateActionType", a.lateActionType); put("fineAmount", a.fineAmount)
        put("fineConfirmedByOwner", a.fineConfirmedByOwner); put("notes", a.notes); put("recordedAt", a.recordedAt)
    }
    private fun parseAttendance(arr: JSONArray?) = (0 until (arr?.length() ?: 0)).map {
        val o = arr!!.getJSONObject(it)
        AttendanceEntity(
            o.getLong("id"), o.getLong("staffId"), o.getLong("dateMillis"),
            if (o.isNull("checkInTimeMinutes")) null else o.getInt("checkInTimeMinutes"),
            o.optString("status", "PRESENT"), o.optBoolean("permissionBeforeDeadline"),
            o.optString("lateActionType", "NONE"), o.optDouble("fineAmount"),
            o.optBoolean("fineConfirmedByOwner"), o.optString("notes"), o.optLong("recordedAt")
        )
    }

    private fun taskToJson(t: StaffTaskEntity) = JSONObject().apply {
        put("id", t.id); put("staffId", t.staffId); put("orderId", t.orderId ?: JSONObject.NULL)
        put("title", t.title); put("taskType", t.taskType); put("status", t.status)
        put("dueDate", t.dueDate ?: JSONObject.NULL); put("performanceNotes", t.performanceNotes)
        put("createdAt", t.createdAt); put("completedAt", t.completedAt ?: JSONObject.NULL)
    }
    private fun parseTasks(arr: JSONArray?) = (0 until (arr?.length() ?: 0)).map {
        val o = arr!!.getJSONObject(it)
        StaffTaskEntity(
            o.getLong("id"), o.getLong("staffId"),
            if (o.isNull("orderId")) null else o.getLong("orderId"),
            o.getString("title"), o.optString("taskType", "PRODUCTION"), o.optString("status", "ASSIGNED"),
            if (o.isNull("dueDate")) null else o.getLong("dueDate"),
            o.optString("performanceNotes"), o.optLong("createdAt"),
            if (o.isNull("completedAt")) null else o.getLong("completedAt")
        )
    }

    private fun invItemToJson(i: InventoryItemEntity) = JSONObject().apply {
        put("id", i.id); put("itemName", i.itemName); put("category", i.category)
        put("quantity", i.quantity); put("unit", i.unit); put("purchasePrice", i.purchasePrice)
        put("supplier", i.supplier); put("datePurchased", i.datePurchased)
        put("minimumStockLevel", i.minimumStockLevel); put("notes", i.notes); put("updatedAt", i.updatedAt)
    }
    private fun parseInventoryItems(arr: JSONArray?) = (0 until (arr?.length() ?: 0)).map {
        val o = arr!!.getJSONObject(it)
        InventoryItemEntity(
            o.getLong("id"), o.getString("itemName"), o.optString("category"),
            o.optDouble("quantity"), o.optString("unit", "Yards"), o.optDouble("purchasePrice"),
            o.optString("supplier"), o.optLong("datePurchased"), o.optDouble("minimumStockLevel", 5.0),
            o.optString("notes"), o.optLong("updatedAt")
        )
    }

    private fun invTxToJson(t: InventoryTransactionEntity) = JSONObject().apply {
        put("id", t.id); put("inventoryItemId", t.inventoryItemId); put("transactionType", t.transactionType)
        put("quantityDelta", t.quantityDelta); put("quantityAfter", t.quantityAfter)
        put("unitCost", t.unitCost); put("orderId", t.orderId ?: JSONObject.NULL)
        put("notes", t.notes); put("createdAt", t.createdAt)
    }
    private fun parseInventoryTx(arr: JSONArray?) = (0 until (arr?.length() ?: 0)).map {
        val o = arr!!.getJSONObject(it)
        InventoryTransactionEntity(
            o.getLong("id"), o.getLong("inventoryItemId"), o.getString("transactionType"),
            o.optDouble("quantityDelta"), o.optDouble("quantityAfter"), o.optDouble("unitCost"),
            if (o.isNull("orderId")) null else o.getLong("orderId"),
            o.optString("notes"), o.optLong("createdAt")
        )
    }

    private fun appointmentToJson(a: AppointmentEntity) = JSONObject().apply {
        put("id", a.id); put("customerId", a.customerId); put("orderId", a.orderId ?: JSONObject.NULL)
        put("appointmentType", a.appointmentType); put("scheduledAt", a.scheduledAt)
        put("notes", a.notes); put("status", a.status); put("reminderEnabled", a.reminderEnabled)
        put("reminderMinutesBefore", a.reminderMinutesBefore)
    }
    private fun parseAppointments(arr: JSONArray?) = (0 until (arr?.length() ?: 0)).map {
        val o = arr!!.getJSONObject(it)
        AppointmentEntity(
            o.getLong("id"), o.getLong("customerId"),
            if (o.isNull("orderId")) null else o.getLong("orderId"),
            o.optString("appointmentType"), o.optLong("scheduledAt"),
            o.optString("notes"), o.optString("status", "SCHEDULED"),
            o.optBoolean("reminderEnabled", true), o.optInt("reminderMinutesBefore", 60)
        )
    }

    private fun expenseToJson(e: ExpenseEntity) = JSONObject().apply {
        put("id", e.id); put("category", e.category); put("amount", e.amount)
        put("expenseDate", e.expenseDate); put("description", e.description)
        put("receiptPhotoUri", e.receiptPhotoUri); put("createdAt", e.createdAt)
    }
    private fun parseExpenses(arr: JSONArray?) = (0 until (arr?.length() ?: 0)).map {
        val o = arr!!.getJSONObject(it)
        ExpenseEntity(
            o.getLong("id"), o.optString("category"), o.optDouble("amount"),
            o.optLong("expenseDate"), o.optString("description"), o.optString("receiptPhotoUri"), o.optLong("createdAt")
        )
    }

    private fun backupHistoryToJson(b: BackupHistoryEntity) = JSONObject().apply {
        put("id", b.id); put("createdAt", b.createdAt); put("backupType", b.backupType)
        put("destinationLabel", b.destinationLabel); put("isPasswordProtected", b.isPasswordProtected)
        put("recordCount", b.recordCount); put("status", b.status); put("notes", b.notes)
    }
    private fun parseBackupHistory(arr: JSONArray?) = (0 until (arr?.length() ?: 0)).map {
        val o = arr!!.getJSONObject(it)
        BackupHistoryEntity(
            o.getLong("id"), o.optLong("createdAt"), o.optString("backupType"),
            o.optString("destinationLabel"), o.optBoolean("isPasswordProtected"),
            o.optInt("recordCount"), o.optString("status"), o.optString("notes")
        )
    }
}
