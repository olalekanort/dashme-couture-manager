package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "customers",
    indices = [
        Index(value = ["customerNumber"], unique = true),
        Index(value = ["phoneNumber"]),
        Index(value = ["fullName"])
    ]
)
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerNumber: String,
    val fullName: String,
    val phoneNumber: String,
    val whatsappNumber: String = "",
    val address: String = "",
    val gender: String = "", // "Female", "Male", "Other", or ""
    val photoUri: String = "",
    val dateRegistered: Long = System.currentTimeMillis(),
    val notes: String = "",
    val isArchived: Boolean = false
)

@Entity(
    tableName = "garment_categories",
    indices = [Index(value = ["name", "genderProfile"], unique = true)]
)
data class GarmentCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val genderProfile: String, // "FEMALE", "MALE", "UNISEX"
    val isCustom: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "customer_measurements",
    foreignKeys = [
        androidx.room.ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = androidx.room.ForeignKey.RESTRICT
        )
    ],
    indices = [Index(value = ["customerId"]), Index(value = ["recordedAt"])]
)
data class CustomerMeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long,
    val profileGender: String, // "FEMALE" or "MALE"
    val garmentCategoryName: String,
    val unit: String = "INCHES", // "INCHES" or "CM"
    val recordedAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val fittingNotes: String = ""
)

@Entity(
    tableName = "measurement_fields",
    foreignKeys = [
        androidx.room.ForeignKey(
            entity = CustomerMeasurementEntity::class,
            parentColumns = ["id"],
            childColumns = ["measurementId"],
            onDelete = androidx.room.ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["measurementId"])]
)
data class MeasurementFieldEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val measurementId: Long,
    val fieldName: String,
    val value: Double,
    val sectionName: String = "Core Measurements",
    val isCustom: Boolean = false,
    val sortOrder: Int = 0
)
