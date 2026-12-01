package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.CustomerMeasurementEntity
import com.example.data.local.entity.GarmentCategoryEntity
import com.example.data.local.entity.MeasurementFieldEntity
import com.example.data.local.model.MeasurementWithFields
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers WHERE isArchived = 0 ORDER BY fullName ASC")
    fun observeActiveCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers ORDER BY fullName ASC")
    fun observeAllCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers")
    suspend fun getAllCustomersSync(): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE id = :customerId")
    fun observeCustomerById(customerId: Long): Flow<CustomerEntity?>

    @Query("SELECT * FROM customers WHERE id = :customerId")
    suspend fun getCustomerByIdSync(customerId: Long): CustomerEntity?

    @Query("SELECT * FROM customers WHERE REPLACE(REPLACE(phoneNumber, ' ', ''), '-', '') = :normalizedPhone AND id != :excludeId LIMIT 1")
    suspend fun findByNormalizedPhone(normalizedPhone: String, excludeId: Long = -1L): CustomerEntity?

    @Query("SELECT COUNT(*) FROM customers WHERE isArchived = 0")
    fun observeActiveCustomerCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomersBulk(customers: List<CustomerEntity>)

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Query("UPDATE customers SET isArchived = 1 WHERE id = :customerId")
    suspend fun archiveCustomer(customerId: Long)

    @Query("UPDATE customers SET isArchived = 0 WHERE id = :customerId")
    suspend fun unarchiveCustomer(customerId: Long)

    @Query("DELETE FROM customers WHERE id = :customerId")
    suspend fun deleteCustomerById(customerId: Long)

    @Query("SELECT COUNT(*) FROM orders WHERE customerId = :customerId")
    suspend fun countOrdersForCustomer(customerId: Long): Int

    @Query("SELECT COUNT(*) FROM order_payments WHERE customerId = :customerId")
    suspend fun countPaymentsForCustomer(customerId: Long): Int

    // Garment Categories
    @Query("SELECT * FROM garment_categories ORDER BY sortOrder ASC, name ASC")
    fun observeGarmentCategories(): Flow<List<GarmentCategoryEntity>>

    @Query("SELECT * FROM garment_categories")
    suspend fun getAllGarmentCategoriesSync(): List<GarmentCategoryEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGarmentCategories(categories: List<GarmentCategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertGarmentCategory(category: GarmentCategoryEntity): Long

    // Measurements
    @Transaction
    @Query("SELECT * FROM customer_measurements WHERE customerId = :customerId ORDER BY recordedAt DESC")
    fun observeMeasurementsForCustomer(customerId: Long): Flow<List<MeasurementWithFields>>

    @Transaction
    @Query("SELECT * FROM customer_measurements ORDER BY recordedAt DESC")
    fun observeAllMeasurements(): Flow<List<MeasurementWithFields>>

    @Transaction
    @Query("SELECT * FROM customer_measurements WHERE id = :measurementId")
    suspend fun getMeasurementWithFieldsSync(measurementId: Long): MeasurementWithFields?

    @Query("SELECT * FROM customer_measurements")
    suspend fun getAllMeasurementsSync(): List<CustomerMeasurementEntity>

    @Query("SELECT * FROM measurement_fields")
    suspend fun getAllMeasurementFieldsSync(): List<MeasurementFieldEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurement(measurement: CustomerMeasurementEntity): Long

    @Update
    suspend fun updateMeasurement(measurement: CustomerMeasurementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurementFields(fields: List<MeasurementFieldEntity>)

    @Query("DELETE FROM measurement_fields WHERE measurementId = :measurementId")
    suspend fun deleteFieldsForMeasurement(measurementId: Long)

    @Query("DELETE FROM customer_measurements WHERE id = :measurementId")
    suspend fun deleteMeasurementById(measurementId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurementsBulk(measurements: List<CustomerMeasurementEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurementFieldsBulk(fields: List<MeasurementFieldEntity>)
}
