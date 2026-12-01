package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.AppointmentEntity
import com.example.data.local.entity.AttendanceEntity
import com.example.data.local.entity.BackupHistoryEntity
import com.example.data.local.entity.BusinessSettingsEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.InventoryItemEntity
import com.example.data.local.entity.InventoryTransactionEntity
import com.example.data.local.entity.StaffEntity
import com.example.data.local.entity.StaffTaskEntity
import com.example.data.local.model.AppointmentWithDetails
import com.example.data.local.model.InventoryWithTransactions
import com.example.data.local.model.StaffWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface OperationsDao {
    // Staff & Apprentices
    @Transaction
    @Query("SELECT * FROM staff ORDER BY fullName ASC")
    fun observeAllStaffWithDetails(): Flow<List<StaffWithDetails>>

    @Query("SELECT * FROM staff ORDER BY fullName ASC")
    fun observeAllStaff(): Flow<List<StaffEntity>>

    @Query("SELECT * FROM staff")
    suspend fun getAllStaffSync(): List<StaffEntity>

    @Query("SELECT * FROM attendance")
    suspend fun getAllAttendanceSync(): List<AttendanceEntity>

    @Query("SELECT * FROM staff_tasks")
    suspend fun getAllStaffTasksSync(): List<StaffTaskEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStaff(staff: StaffEntity): Long

    @Update
    suspend fun updateStaff(staff: StaffEntity)

    @Query("DELETE FROM staff WHERE id = :staffId")
    suspend fun deleteStaffById(staffId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendance(attendance: AttendanceEntity): Long

    @Update
    suspend fun updateAttendance(attendance: AttendanceEntity)

    @Query("SELECT * FROM attendance WHERE staffId = :staffId AND dateMillis = :dateMillis LIMIT 1")
    suspend fun getAttendanceForDay(staffId: Long, dateMillis: Long): AttendanceEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStaffTask(task: StaffTaskEntity): Long

    @Update
    suspend fun updateStaffTask(task: StaffTaskEntity)

    // Inventory
    @Transaction
    @Query("SELECT * FROM inventory_items ORDER BY itemName ASC")
    fun observeInventoryWithTransactions(): Flow<List<InventoryWithTransactions>>

    @Query("SELECT * FROM inventory_items WHERE id = :itemId")
    suspend fun getInventoryItemByIdSync(itemId: Long): InventoryItemEntity?

    @Query("SELECT * FROM inventory_items")
    suspend fun getAllInventoryItemsSync(): List<InventoryItemEntity>

    @Query("SELECT * FROM inventory_transactions")
    suspend fun getAllInventoryTransactionsSync(): List<InventoryTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertInventoryItem(item: InventoryItemEntity): Long

    @Update
    suspend fun updateInventoryItem(item: InventoryItemEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertInventoryTransaction(tx: InventoryTransactionEntity): Long

    // Appointments
    @Transaction
    @Query("SELECT * FROM appointments ORDER BY scheduledAt ASC")
    fun observeAllAppointments(): Flow<List<AppointmentWithDetails>>

    @Query("SELECT * FROM appointments")
    suspend fun getAllAppointmentsSync(): List<AppointmentEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAppointment(appointment: AppointmentEntity): Long

    @Update
    suspend fun updateAppointment(appointment: AppointmentEntity)

    @Query("DELETE FROM appointments WHERE id = :appointmentId")
    suspend fun deleteAppointmentById(appointmentId: Long)

    // Expenses
    @Query("SELECT * FROM expenses ORDER BY expenseDate DESC, id DESC")
    fun observeAllExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses")
    suspend fun getAllExpensesSync(): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :expenseId")
    suspend fun deleteExpenseById(expenseId: Long)

    // Settings
    @Query("SELECT * FROM business_settings WHERE id = 1")
    fun observeSettings(): Flow<BusinessSettingsEntity?>

    @Query("SELECT * FROM business_settings WHERE id = 1")
    suspend fun getSettingsSync(): BusinessSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: BusinessSettingsEntity)

    // Backup History
    @Query("SELECT * FROM backup_history ORDER BY createdAt DESC")
    fun observeBackupHistory(): Flow<List<BackupHistoryEntity>>

    @Query("SELECT * FROM backup_history")
    suspend fun getAllBackupHistorySync(): List<BackupHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBackupHistory(entry: BackupHistoryEntity): Long

    // Bulk inserts for Backup Restore
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStaffBulk(list: List<StaffEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendanceBulk(list: List<AttendanceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStaffTasksBulk(list: List<StaffTaskEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInventoryItemsBulk(list: List<InventoryItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInventoryTransactionsBulk(list: List<InventoryTransactionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppointmentsBulk(list: List<AppointmentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpensesBulk(list: List<ExpenseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBackupHistoryBulk(list: List<BackupHistoryEntity>)
}
