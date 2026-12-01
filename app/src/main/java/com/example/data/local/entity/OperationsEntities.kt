package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object StaffRole {
    const val LEAD_TAILOR = "LEAD_TAILOR"
    const val TAILOR = "TAILOR"
    const val CUTTER = "CUTTER"
    const val BEADER = "BEADER"
    const val APPRENTICE = "APPRENTICE"
    const val ADMIN = "ADMIN"
    const val OTHER = "OTHER"

    val all = listOf(LEAD_TAILOR, TAILOR, CUTTER, BEADER, APPRENTICE, ADMIN, OTHER)

    fun displayLabel(role: String): String = when (role) {
        LEAD_TAILOR -> "Lead Tailor"
        TAILOR -> "Tailor"
        CUTTER -> "Cutter"
        BEADER -> "Beader / Embellisher"
        APPRENTICE -> "Apprentice"
        ADMIN -> "Front Desk / Admin"
        OTHER -> "Other"
        else -> role
    }
}

object AttendanceStatus {
    const val PRESENT = "PRESENT"
    const val LATE = "LATE"
    const val AUTHORISED_ABSENCE = "AUTHORISED_ABSENCE"
    const val ABSENT = "ABSENT"

    val all = listOf(PRESENT, LATE, AUTHORISED_ABSENCE, ABSENT)

    fun displayLabel(status: String): String = when (status) {
        PRESENT -> "Present"
        LATE -> "Late"
        AUTHORISED_ABSENCE -> "Authorised Absence"
        ABSENT -> "Absent"
        else -> status
    }
}

object InventoryCategory {
    const val ANKARA = "ANKARA"
    const val LACE = "LACE"
    const val SATIN = "SATIN"
    const val COTTON = "COTTON"
    const val LINING = "LINING"
    const val ZIPS = "ZIPS"
    const val THREADS = "THREADS"
    const val BUTTONS = "BUTTONS"
    const val INTERFACING = "INTERFACING"
    const val SEWING_ACCESSORIES = "SEWING_ACCESSORIES"
    const val PACKAGING = "PACKAGING"
    const val OTHER_FABRIC = "OTHER_FABRIC"

    val all = listOf(
        ANKARA, LACE, SATIN, COTTON, LINING, ZIPS,
        THREADS, BUTTONS, INTERFACING, SEWING_ACCESSORIES, PACKAGING, OTHER_FABRIC
    )

    fun displayLabel(cat: String): String = when (cat) {
        ANKARA -> "Ankara"
        LACE -> "Lace"
        SATIN -> "Satin"
        COTTON -> "Cotton"
        LINING -> "Lining"
        ZIPS -> "Zips"
        THREADS -> "Threads"
        BUTTONS -> "Buttons"
        INTERFACING -> "Interfacing"
        SEWING_ACCESSORIES -> "Sewing Accessories"
        PACKAGING -> "Packaging Materials"
        OTHER_FABRIC -> "Other Fabrics"
        else -> cat
    }
}

object AppointmentType {
    const val FIRST_FITTING = "FIRST_FITTING"
    const val SECOND_FITTING = "SECOND_FITTING"
    const val FINAL_FITTING = "FINAL_FITTING"
    const val ALTERATION = "ALTERATION"
    const val COLLECTION = "COLLECTION"
    const val CONSULTATION = "CONSULTATION"

    val all = listOf(FIRST_FITTING, SECOND_FITTING, FINAL_FITTING, ALTERATION, COLLECTION, CONSULTATION)

    fun displayLabel(type: String): String = when (type) {
        FIRST_FITTING -> "First Fitting"
        SECOND_FITTING -> "Second Fitting"
        FINAL_FITTING -> "Final Fitting"
        ALTERATION -> "Alteration Appointment"
        COLLECTION -> "Collection Appointment"
        CONSULTATION -> "Customer Consultation"
        else -> type
    }
}

object AppointmentStatus {
    const val SCHEDULED = "SCHEDULED"
    const val COMPLETED = "COMPLETED"
    const val CANCELLED = "CANCELLED"
    const val RESCHEDULED = "RESCHEDULED"
    const val NO_SHOW = "NO_SHOW"

    val all = listOf(SCHEDULED, COMPLETED, CANCELLED, RESCHEDULED, NO_SHOW)

    fun displayLabel(status: String): String = when (status) {
        SCHEDULED -> "Scheduled"
        COMPLETED -> "Completed"
        CANCELLED -> "Cancelled"
        RESCHEDULED -> "Rescheduled"
        NO_SHOW -> "No Show"
        else -> status
    }
}

object ExpenseCategory {
    const val FABRIC_PURCHASES = "FABRIC_PURCHASES"
    const val SEWING_ACCESSORIES = "SEWING_ACCESSORIES"
    const val TRANSPORTATION = "TRANSPORTATION"
    const val ELECTRICITY = "ELECTRICITY"
    const val RENT = "RENT"
    const val STAFF_PAYMENTS = "STAFF_PAYMENTS"
    const val MACHINE_REPAIRS = "MACHINE_REPAIRS"
    const val PACKAGING = "PACKAGING"
    const val OTHER = "OTHER"

    val all = listOf(
        FABRIC_PURCHASES, SEWING_ACCESSORIES, TRANSPORTATION,
        ELECTRICITY, RENT, STAFF_PAYMENTS, MACHINE_REPAIRS, PACKAGING, OTHER
    )

    fun displayLabel(cat: String): String = when (cat) {
        FABRIC_PURCHASES -> "Fabric Purchases"
        SEWING_ACCESSORIES -> "Sewing Accessories"
        TRANSPORTATION -> "Transportation"
        ELECTRICITY -> "Electricity"
        RENT -> "Rent"
        STAFF_PAYMENTS -> "Staff Payments"
        MACHINE_REPAIRS -> "Machine Repairs"
        PACKAGING -> "Packaging"
        OTHER -> "Other Expenses"
        else -> cat
    }
}

@Entity(
    tableName = "staff",
    indices = [Index(value = ["fullName"]), Index(value = ["status"])]
)
data class StaffEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val phoneNumber: String = "",
    val address: String = "",
    val photoUri: String = "",
    val role: String = StaffRole.APPRENTICE,
    val dateJoined: Long = System.currentTimeMillis(),
    val status: String = "ACTIVE", // "ACTIVE", "ON_LEAVE", "INACTIVE"
    val learningProgress: Int = 0, // 0..100 for apprentices
    val notes: String = ""
)

@Entity(
    tableName = "attendance",
    foreignKeys = [
        ForeignKey(
            entity = StaffEntity::class,
            parentColumns = ["id"],
            childColumns = ["staffId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["staffId"]), Index(value = ["dateMillis"])]
)
data class AttendanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val staffId: Long,
    val dateMillis: Long, // start-of-day UTC/local millis
    val checkInTimeMinutes: Int? = null, // minutes since midnight e.g. 9*60+15
    val status: String = AttendanceStatus.PRESENT,
    val permissionBeforeDeadline: Boolean = false,
    val lateActionType: String = "NONE", // "NONE", "WARNING", "FINE_PENDING", "FINE_CONFIRMED", "OTHER"
    val fineAmount: Double = 0.0,
    val fineConfirmedByOwner: Boolean = false,
    val notes: String = "",
    val recordedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "staff_tasks",
    foreignKeys = [
        ForeignKey(
            entity = StaffEntity::class,
            parentColumns = ["id"],
            childColumns = ["staffId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = OrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["staffId"]), Index(value = ["orderId"])]
)
data class StaffTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val staffId: Long,
    val orderId: Long? = null,
    val title: String,
    val taskType: String = "PRODUCTION", // "PRODUCTION" or "TRAINING"
    val status: String = "ASSIGNED", // "ASSIGNED", "IN_PROGRESS", "COMPLETED"
    val dueDate: Long? = null,
    val performanceNotes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)

@Entity(
    tableName = "inventory_items",
    indices = [Index(value = ["itemName"]), Index(value = ["category"])]
)
data class InventoryItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemName: String,
    val category: String = InventoryCategory.ANKARA,
    val quantity: Double = 0.0,
    val unit: String = "Yards",
    val purchasePrice: Double = 0.0,
    val supplier: String = "",
    val datePurchased: Long = System.currentTimeMillis(),
    val minimumStockLevel: Double = 5.0,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "inventory_transactions",
    foreignKeys = [
        ForeignKey(
            entity = InventoryItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["inventoryItemId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = OrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["inventoryItemId"]), Index(value = ["orderId"]), Index(value = ["createdAt"])]
)
data class InventoryTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val inventoryItemId: Long,
    val transactionType: String, // "PURCHASE", "USAGE", "ADJUSTMENT"
    val quantityDelta: Double, // positive for purchase/add, negative for usage
    val quantityAfter: Double,
    val unitCost: Double = 0.0,
    val orderId: Long? = null,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "appointments",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = OrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["customerId"]), Index(value = ["orderId"]), Index(value = ["scheduledAt"])]
)
data class AppointmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long,
    val orderId: Long? = null,
    val appointmentType: String = AppointmentType.FIRST_FITTING,
    val scheduledAt: Long = System.currentTimeMillis(),
    val notes: String = "",
    val status: String = AppointmentStatus.SCHEDULED,
    val reminderEnabled: Boolean = true,
    val reminderMinutesBefore: Int = 60
)

@Entity(
    tableName = "expenses",
    indices = [Index(value = ["expenseDate"]), Index(value = ["category"])]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String = ExpenseCategory.OTHER,
    val amount: Double,
    val expenseDate: Long = System.currentTimeMillis(),
    val description: String,
    val receiptPhotoUri: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "business_settings")
data class BusinessSettingsEntity(
    @PrimaryKey val id: Long = 1,
    val businessName: String = "Dashme Couture",
    val tagline: String = "Create. Manage. Deliver.",
    val logoUri: String = "",
    val phoneNumber: String = "",
    val whatsappNumber: String = "",
    val address: String = "",
    val currencySymbol: String = "₦",
    val currencyCode: String = "NGN",
    val defaultMeasurementUnit: String = "INCHES",
    val customerPrefix: String = "DC-CUS",
    val nextCustomerSeq: Int = 1,
    val orderPrefix: String = "DC-ORD",
    val nextOrderSeq: Int = 1,
    val receiptPrefix: String = "DC-RCT",
    val nextReceiptSeq: Int = 1,
    val defaultDeliveryDays: Int = 14,
    val shopOpeningHour: Int = 9,
    val shopOpeningMinute: Int = 0,
    val latenessGraceHour: Int = 10,
    val latenessGraceMinute: Int = 0,
    val latePolicyDescription: String = "Opening time: 9:00 AM. Grace period until 10:00 AM. Permission must be recorded before deadline. Fines require owner confirmation.",
    val defaultLateFineAmount: Double = 1000.0,
    val notificationsEnabled: Boolean = true,
    val themeMode: String = "SYSTEM"
)

@Entity(
    tableName = "backup_history",
    indices = [Index(value = ["createdAt"])]
)
data class BackupHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val backupType: String, // "JSON_FULL", "JSON_ENCRYPTED", "CSV_EXPORT", "PDF_REPORT", "RESTORE"
    val destinationLabel: String,
    val isPasswordProtected: Boolean = false,
    val recordCount: Int = 0,
    val status: String = "SUCCESS", // "SUCCESS", "FAILED"
    val notes: String = ""
)
