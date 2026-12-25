package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "workers",
    indices = [
        Index(value = ["worker_code"], unique = true),
        Index(value = ["is_active"])
    ]
)
data class WorkerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "worker_code") val workerCode: String,
    @ColumnInfo(name = "full_name") val fullName: String,
    @ColumnInfo(name = "mobile_number") val mobileNumber: String,
    @ColumnInfo(name = "address") val address: String,
    @ColumnInfo(name = "photo_path") val photoPath: String? = null,
    @ColumnInfo(name = "job_type") val jobType: String,
    @ColumnInfo(name = "daily_wage") val dailyWage: Double,
    @ColumnInfo(name = "joining_date") val joiningDate: String, // ISO YYYY-MM-DD
    @ColumnInfo(name = "is_active") val isActive: Boolean = true,
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "attendance",
    foreignKeys = [
        ForeignKey(
            entity = WorkerEntity::class,
            parentColumns = ["id"],
            childColumns = ["worker_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        // Enforces database-level prevention of duplicate attendance for the same worker & date
        Index(value = ["worker_id", "date"], unique = true),
        Index(value = ["date"]),
        Index(value = ["worker_id"])
    ]
)
data class AttendanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "worker_id") val workerId: Long,
    @ColumnInfo(name = "date") val date: String, // ISO YYYY-MM-DD
    @ColumnInfo(name = "status") val status: String, // PRESENT, HALF_DAY, LEAVE, ABSENT
    @ColumnInfo(name = "check_in_time") val checkInTime: String? = null, // HH:mm
    @ColumnInfo(name = "check_out_time") val checkOutTime: String? = null, // HH:mm
    @ColumnInfo(name = "latitude") val latitude: Double? = null,
    @ColumnInfo(name = "longitude") val longitude: Double? = null,
    @ColumnInfo(name = "location_accuracy") val locationAccuracy: Float? = null,
    @ColumnInfo(name = "is_manual_entry") val isManualEntry: Boolean = true,
    @ColumnInfo(name = "is_corrected") val isCorrected: Boolean = false,
    @ColumnInfo(name = "daily_wage_snapshot") val dailyWageSnapshot: Double = 0.0,
    @ColumnInfo(name = "overtime_hours") val overtimeHours: Double = 0.0,
    @ColumnInfo(name = "overtime_amount") val overtimeAmount: Double = 0.0,
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = WorkerEntity::class,
            parentColumns = ["id"],
            childColumns = ["worker_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["worker_id"]),
        Index(value = ["payment_date"]),
        Index(value = ["category"])
    ]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "worker_id") val workerId: Long,
    @ColumnInfo(name = "payment_date") val paymentDate: String, // ISO YYYY-MM-DD
    @ColumnInfo(name = "amount") val amount: Double,
    @ColumnInfo(name = "method") val method: String, // CASH, UPI, BANK
    @ColumnInfo(name = "category") val category: String, // ADVANCE, SALARY, OTHER
    @ColumnInfo(name = "description") val description: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "overtime_entries",
    foreignKeys = [
        ForeignKey(
            entity = WorkerEntity::class,
            parentColumns = ["id"],
            childColumns = ["worker_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["worker_id"]),
        Index(value = ["date"])
    ]
)
data class OvertimeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "worker_id") val workerId: Long,
    @ColumnInfo(name = "date") val date: String, // ISO YYYY-MM-DD
    @ColumnInfo(name = "hours") val hours: Double,
    @ColumnInfo(name = "amount") val amount: Double,
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)
