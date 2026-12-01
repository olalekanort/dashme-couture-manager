package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object OrderStatus {
    const val PENDING = "PENDING"
    const val CONFIRMED = "CONFIRMED"
    const val CUTTING = "CUTTING"
    const val STITCHING = "STITCHING"
    const val FINISHING = "FINISHING"
    const val FITTING = "FITTING"
    const val ALTERATION = "ALTERATION"
    const val READY_FOR_COLLECTION = "READY_FOR_COLLECTION"
    const val DELIVERED = "DELIVERED"
    const val CANCELLED = "CANCELLED"

    val workflowSteps = listOf(
        PENDING,
        CONFIRMED,
        CUTTING,
        STITCHING,
        FINISHING,
        FITTING,
        ALTERATION,
        READY_FOR_COLLECTION,
        DELIVERED
    )

    val allStatuses = workflowSteps + CANCELLED

    fun displayLabel(status: String): String = when (status) {
        PENDING -> "Pending"
        CONFIRMED -> "Confirmed"
        CUTTING -> "Cutting"
        STITCHING -> "Stitching"
        FINISHING -> "Finishing"
        FITTING -> "Fitting"
        ALTERATION -> "Alteration"
        READY_FOR_COLLECTION -> "Ready for Collection"
        DELIVERED -> "Delivered"
        CANCELLED -> "Cancelled"
        else -> status
    }
}

object PaymentMethod {
    const val CASH = "CASH"
    const val BANK_TRANSFER = "BANK_TRANSFER"
    const val POS = "POS"
    const val OTHER = "OTHER"

    val all = listOf(CASH, BANK_TRANSFER, POS, OTHER)

    fun displayLabel(method: String): String = when (method) {
        CASH -> "Cash"
        BANK_TRANSFER -> "Bank Transfer"
        POS -> "POS"
        OTHER -> "Other"
        else -> method
    }
}

object PaymentType {
    const val ADVANCE = "ADVANCE"
    const val INSTALMENT = "INSTALMENT"
    const val FINAL = "FINAL"

    val all = listOf(ADVANCE, INSTALMENT, FINAL)

    fun displayLabel(type: String): String = when (type) {
        ADVANCE -> "Advance Payment"
        INSTALMENT -> "Instalment"
        FINAL -> "Final Payment"
        else -> type
    }
}

@Entity(
    tableName = "orders",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = StaffEntity::class,
            parentColumns = ["id"],
            childColumns = ["assignedStaffId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["orderNumber"], unique = true),
        Index(value = ["customerId"]),
        Index(value = ["assignedStaffId"]),
        Index(value = ["status"]),
        Index(value = ["deliveryDate"])
    ]
)
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderNumber: String,
    val customerId: Long,
    val dateReceived: Long = System.currentTimeMillis(),
    val garmentCategory: String,
    val garmentStyleName: String,
    val styleDescription: String = "",
    val fabricType: String = "",
    val fabricColour: String = "",
    val fabricQuantity: String = "",
    val fabricSuppliedBy: String = "CUSTOMER", // "CUSTOMER" or "SHOP"
    val numberOfGarments: Int = 1,
    val sewingPreferences: String = "",
    val specialInstructions: String = "",
    val referenceImagesJson: String = "[]", // JSON array of local URIs/paths
    val agreedPrice: Double = 0.0,
    val deliveryDate: Long = System.currentTimeMillis(),
    val assignedStaffId: Long? = null,
    val isUrgent: Boolean = false,
    val status: String = OrderStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "order_items",
    foreignKeys = [
        ForeignKey(
            entity = OrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["orderId"])]
)
data class OrderItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long,
    val itemName: String,
    val garmentCategory: String,
    val quantity: Int = 1,
    val unitPrice: Double = 0.0,
    val fabricDetails: String = "",
    val notes: String = ""
)

@Entity(
    tableName = "order_payments",
    foreignKeys = [
        ForeignKey(
            entity = OrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["orderId"]),
        Index(value = ["customerId"]),
        Index(value = ["paymentDate"])
    ]
)
data class OrderPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long,
    val customerId: Long,
    val amount: Double,
    val paymentDate: Long = System.currentTimeMillis(),
    val paymentMethod: String = PaymentMethod.CASH,
    val paymentType: String = PaymentType.ADVANCE,
    val reference: String = "",
    val notes: String = "",
    val overpaymentConfirmed: Boolean = false
)

@Entity(
    tableName = "order_status_history",
    foreignKeys = [
        ForeignKey(
            entity = OrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["orderId"])]
)
data class OrderStatusHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long,
    val status: String,
    val changedAt: Long = System.currentTimeMillis(),
    val notes: String = ""
)

@Entity(
    tableName = "receipts",
    foreignKeys = [
        ForeignKey(
            entity = OrderPaymentEntity::class,
            parentColumns = ["id"],
            childColumns = ["paymentId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = OrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["receiptNumber"], unique = true),
        Index(value = ["paymentId"], unique = true),
        Index(value = ["orderId"]),
        Index(value = ["customerId"])
    ]
)
data class ReceiptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val receiptNumber: String,
    val paymentId: Long,
    val orderId: Long,
    val customerId: Long,
    val customerName: String,
    val orderNumber: String,
    val amount: Double,
    val previousBalance: Double,
    val newBalance: Double,
    val paymentDate: Long,
    val paymentMethod: String,
    val generatedAt: Long = System.currentTimeMillis()
)
