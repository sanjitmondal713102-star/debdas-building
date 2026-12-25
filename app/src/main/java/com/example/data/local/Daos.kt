package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkerDao {
    @Query("SELECT * FROM workers ORDER BY is_active DESC, full_name ASC")
    fun observeAllWorkers(): Flow<List<WorkerEntity>>

    @Query("SELECT * FROM workers WHERE is_active = 1 ORDER BY full_name ASC")
    fun observeActiveWorkers(): Flow<List<WorkerEntity>>

    @Query("SELECT * FROM workers WHERE id = :workerId LIMIT 1")
    fun observeWorkerById(workerId: Long): Flow<WorkerEntity?>

    @Query("SELECT * FROM workers WHERE id = :workerId LIMIT 1")
    suspend fun getWorkerById(workerId: Long): WorkerEntity?

    @Query("SELECT * FROM workers ORDER BY id ASC")
    suspend fun getAllWorkersOnce(): List<WorkerEntity>

    @Query("SELECT * FROM workers WHERE worker_code = :code LIMIT 1")
    suspend fun getWorkerByCode(code: String): WorkerEntity?

    @Query("SELECT COUNT(*) FROM workers")
    suspend fun getWorkerCount(): Int

    @Query("SELECT COALESCE(MAX(id), 0) FROM workers")
    suspend fun getMaxId(): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWorker(worker: WorkerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkersReplace(workers: List<WorkerEntity>)

    @Update
    suspend fun updateWorker(worker: WorkerEntity)

    @Delete
    suspend fun deleteWorker(worker: WorkerEntity)

    @Query("DELETE FROM workers")
    suspend fun deleteAllWorkers()
}

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance ORDER BY date DESC, id DESC")
    fun observeAllAttendance(): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE date = :date ORDER BY id ASC")
    fun observeAttendanceForDate(date: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE worker_id = :workerId ORDER BY date DESC")
    fun observeAttendanceForWorker(workerId: Long): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE date BETWEEN :startDate AND :endDate ORDER BY date ASC, worker_id ASC")
    fun observeAttendanceInRange(startDate: String, endDate: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE worker_id = :workerId AND date = :date LIMIT 1")
    suspend fun getAttendanceByWorkerAndDate(workerId: Long, date: String): AttendanceEntity?

    @Query("SELECT * FROM attendance WHERE date BETWEEN :startDate AND :endDate ORDER BY date ASC, worker_id ASC")
    suspend fun getAttendanceInRangeOnce(startDate: String, endDate: String): List<AttendanceEntity>

    @Query("SELECT * FROM attendance ORDER BY date ASC, worker_id ASC")
    suspend fun getAllAttendanceOnce(): List<AttendanceEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAttendance(attendance: AttendanceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendanceReplace(records: List<AttendanceEntity>)

    @Update
    suspend fun updateAttendance(attendance: AttendanceEntity)

    @Delete
    suspend fun deleteAttendance(attendance: AttendanceEntity)

    @Query("DELETE FROM attendance")
    suspend fun deleteAllAttendance()
}

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments ORDER BY payment_date DESC, id DESC")
    fun observeAllPayments(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE worker_id = :workerId ORDER BY payment_date DESC, id DESC")
    fun observePaymentsForWorker(workerId: Long): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE payment_date BETWEEN :startDate AND :endDate ORDER BY payment_date DESC, id DESC")
    fun observePaymentsInRange(startDate: String, endDate: String): Flow<List<PaymentEntity>>

    @Query(
        """
        SELECT COUNT(*) FROM payments
        WHERE worker_id = :workerId
          AND payment_date = :date
          AND ABS(amount - :amount) < 0.01
          AND method = :method
          AND category = :category
        """
    )
    suspend fun countMatchingPayments(
        workerId: Long,
        date: String,
        amount: Double,
        method: String,
        category: String
    ): Int

    @Query("SELECT * FROM payments ORDER BY payment_date ASC, id ASC")
    suspend fun getAllPaymentsOnce(): List<PaymentEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPayment(payment: PaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPaymentsReplace(payments: List<PaymentEntity>)

    @Update
    suspend fun updatePayment(payment: PaymentEntity)

    @Delete
    suspend fun deletePayment(payment: PaymentEntity)

    @Query("DELETE FROM payments")
    suspend fun deleteAllPayments()
}

@Dao
interface OvertimeDao {
    @Query("SELECT * FROM overtime_entries ORDER BY date DESC, id DESC")
    fun observeAllOvertime(): Flow<List<OvertimeEntity>>

    @Query("SELECT * FROM overtime_entries WHERE worker_id = :workerId ORDER BY date DESC, id DESC")
    fun observeOvertimeForWorker(workerId: Long): Flow<List<OvertimeEntity>>

    @Query("SELECT * FROM overtime_entries ORDER BY date ASC, id ASC")
    suspend fun getAllOvertimeOnce(): List<OvertimeEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertOvertime(entry: OvertimeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOvertimeReplace(entries: List<OvertimeEntity>)

    @Delete
    suspend fun deleteOvertime(entry: OvertimeEntity)

    @Query("DELETE FROM overtime_entries")
    suspend fun deleteAllOvertime()
}
