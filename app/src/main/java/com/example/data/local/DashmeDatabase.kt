package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.local.dao.CustomerDao
import com.example.data.local.dao.OperationsDao
import com.example.data.local.dao.OrderDao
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

@Database(
    entities = [
        CustomerEntity::class,
        GarmentCategoryEntity::class,
        CustomerMeasurementEntity::class,
        MeasurementFieldEntity::class,
        OrderEntity::class,
        OrderItemEntity::class,
        OrderPaymentEntity::class,
        OrderStatusHistoryEntity::class,
        ReceiptEntity::class,
        StaffEntity::class,
        AttendanceEntity::class,
        StaffTaskEntity::class,
        InventoryItemEntity::class,
        InventoryTransactionEntity::class,
        AppointmentEntity::class,
        ExpenseEntity::class,
        BusinessSettingsEntity::class,
        BackupHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class DashmeDatabase : RoomDatabase() {
    abstract fun customerDao(): CustomerDao
    abstract fun orderDao(): OrderDao
    abstract fun operationsDao(): OperationsDao

    companion object {
        @Volatile
        private var INSTANCE: DashmeDatabase? = null

        fun getInstance(context: Context): DashmeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DashmeDatabase::class.java,
                    "dashme_couture.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
