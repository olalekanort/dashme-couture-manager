package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.OrderItemEntity
import com.example.data.local.entity.OrderPaymentEntity
import com.example.data.local.entity.OrderStatusHistoryEntity
import com.example.data.local.entity.ReceiptEntity
import com.example.data.local.model.OrderWithDetails
import com.example.data.local.model.PaymentWithReceiptAndCustomer
import kotlinx.coroutines.flow.Flow

@Dao
interface OrderDao {
    @Transaction
    @Query("SELECT * FROM orders ORDER BY dateReceived DESC, id DESC")
    fun observeAllOrdersWithDetails(): Flow<List<OrderWithDetails>>

    @Transaction
    @Query("SELECT * FROM orders WHERE customerId = :customerId ORDER BY dateReceived DESC, id DESC")
    fun observeOrdersForCustomer(customerId: Long): Flow<List<OrderWithDetails>>

    @Transaction
    @Query("SELECT * FROM orders WHERE id = :orderId")
    fun observeOrderWithDetails(orderId: Long): Flow<OrderWithDetails?>

    @Transaction
    @Query("SELECT * FROM orders WHERE id = :orderId")
    suspend fun getOrderWithDetailsSync(orderId: Long): OrderWithDetails?

    @Query("SELECT * FROM orders")
    suspend fun getAllOrdersSync(): List<OrderEntity>

    @Query("SELECT * FROM order_items")
    suspend fun getAllOrderItemsSync(): List<OrderItemEntity>

    @Query("SELECT * FROM order_payments")
    suspend fun getAllPaymentsSync(): List<OrderPaymentEntity>

    @Query("SELECT * FROM order_status_history")
    suspend fun getAllStatusHistorySync(): List<OrderStatusHistoryEntity>

    @Query("SELECT * FROM receipts")
    suspend fun getAllReceiptsSync(): List<ReceiptEntity>

    @Transaction
    @Query("SELECT * FROM order_payments ORDER BY paymentDate DESC, id DESC")
    fun observeAllPaymentsWithDetails(): Flow<List<PaymentWithReceiptAndCustomer>>

    @Transaction
    @Query("SELECT * FROM order_payments WHERE customerId = :customerId ORDER BY paymentDate DESC, id DESC")
    fun observePaymentsForCustomer(customerId: Long): Flow<List<PaymentWithReceiptAndCustomer>>

    @Query("SELECT * FROM receipts WHERE paymentId = :paymentId LIMIT 1")
    suspend fun getReceiptForPaymentSync(paymentId: Long): ReceiptEntity?

    @Query("SELECT * FROM receipts WHERE id = :receiptId LIMIT 1")
    fun observeReceiptById(receiptId: Long): Flow<ReceiptEntity?>

    @Query("SELECT * FROM receipts WHERE id = :receiptId LIMIT 1")
    suspend fun getReceiptByIdSync(receiptId: Long): ReceiptEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertOrder(order: OrderEntity): Long

    @Update
    suspend fun updateOrder(order: OrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrderItems(items: List<OrderItemEntity>)

    @Query("DELETE FROM order_items WHERE orderId = :orderId")
    suspend fun deleteItemsForOrder(orderId: Long)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPayment(payment: OrderPaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStatusHistory(history: OrderStatusHistoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReceipt(receipt: ReceiptEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrdersBulk(orders: List<OrderEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrderItemsBulk(items: List<OrderItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPaymentsBulk(payments: List<OrderPaymentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStatusHistoryBulk(history: List<OrderStatusHistoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReceiptsBulk(receipts: List<ReceiptEntity>)
}
