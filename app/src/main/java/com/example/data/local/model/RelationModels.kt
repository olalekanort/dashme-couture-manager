package com.example.data.local.model

import androidx.room.Embedded
import androidx.room.Relation
import com.example.data.local.entity.AppointmentEntity
import com.example.data.local.entity.AttendanceEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.CustomerMeasurementEntity
import com.example.data.local.entity.InventoryItemEntity
import com.example.data.local.entity.InventoryTransactionEntity
import com.example.data.local.entity.MeasurementFieldEntity
import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.OrderItemEntity
import com.example.data.local.entity.OrderPaymentEntity
import com.example.data.local.entity.OrderStatus
import com.example.data.local.entity.OrderStatusHistoryEntity
import com.example.data.local.entity.ReceiptEntity
import com.example.data.local.entity.StaffEntity
import com.example.data.local.entity.StaffTaskEntity

data class MeasurementWithFields(
    @Embedded val measurement: CustomerMeasurementEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "measurementId"
    )
    val fields: List<MeasurementFieldEntity>
)

data class OrderWithDetails(
    @Embedded val order: OrderEntity,
    @Relation(
        parentColumn = "customerId",
        entityColumn = "id"
    )
    val customer: CustomerEntity,
    @Relation(
        parentColumn = "assignedStaffId",
        entityColumn = "id"
    )
    val assignedStaff: StaffEntity?,
    @Relation(
        parentColumn = "id",
        entityColumn = "orderId"
    )
    val items: List<OrderItemEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "orderId"
    )
    val payments: List<OrderPaymentEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "orderId"
    )
    val statusHistory: List<OrderStatusHistoryEntity>
) {
    val totalPaid: Double
        get() = payments.sumOf { it.amount }

    val outstandingBalance: Double
        get() = (order.agreedPrice - totalPaid).coerceAtLeast(0.0)

    val rawBalance: Double
        get() = order.agreedPrice - totalPaid

    val paymentStatusLabel: String
        get() = when {
            totalPaid <= 0.0 -> "Unpaid"
            totalPaid < order.agreedPrice -> "Partially Paid"
            else -> "Fully Paid"
        }

    fun isOverdue(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return order.status != OrderStatus.DELIVERED &&
            order.status != OrderStatus.CANCELLED &&
            order.deliveryDate < nowMillis
    }
}

data class PaymentWithReceiptAndCustomer(
    @Embedded val payment: OrderPaymentEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "paymentId"
    )
    val receipt: ReceiptEntity?,
    @Relation(
        parentColumn = "customerId",
        entityColumn = "id"
    )
    val customer: CustomerEntity?,
    @Relation(
        parentColumn = "orderId",
        entityColumn = "id"
    )
    val order: OrderEntity?
)

data class AppointmentWithDetails(
    @Embedded val appointment: AppointmentEntity,
    @Relation(
        parentColumn = "customerId",
        entityColumn = "id"
    )
    val customer: CustomerEntity?,
    @Relation(
        parentColumn = "orderId",
        entityColumn = "id"
    )
    val order: OrderEntity?
)

data class StaffWithDetails(
    @Embedded val staff: StaffEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "staffId"
    )
    val attendance: List<AttendanceEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "staffId"
    )
    val tasks: List<StaffTaskEntity>
)

data class InventoryWithTransactions(
    @Embedded val item: InventoryItemEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "inventoryItemId"
    )
    val transactions: List<InventoryTransactionEntity>
) {
    val isLowStock: Boolean
        get() = item.quantity <= item.minimumStockLevel
}
