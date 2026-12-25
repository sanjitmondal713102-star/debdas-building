package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.AttendanceEntity
import com.example.data.local.OvertimeEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.WorkerEntity
import com.example.data.model.AttendanceStatus
import com.example.data.model.DashboardStats
import com.example.data.model.GpsSnapshot
import com.example.data.model.PaymentCategory
import com.example.data.model.PaymentMethod
import com.example.data.model.WorkerSalarySummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.roundToLong

sealed class AttendanceSaveResult {
    data class Success(val id: Long, val wasCorrection: Boolean) : AttendanceSaveResult()
    data class DuplicateFound(val existing: AttendanceEntity) : AttendanceSaveResult()
    data class Error(val message: String) : AttendanceSaveResult()
}

sealed class PaymentSaveResult {
    data class Success(val id: Long) : PaymentSaveResult()
    data object DuplicateDetected : PaymentSaveResult()
    data class Error(val message: String) : PaymentSaveResult()
}

class ConstructionRepository(private val database: AppDatabase) {
    private val workerDao = database.workerDao()
    private val attendanceDao = database.attendanceDao()
    private val paymentDao = database.paymentDao()
    private val overtimeDao = database.overtimeDao()

    val allWorkers: Flow<List<WorkerEntity>> = workerDao.observeAllWorkers()
    val activeWorkers: Flow<List<WorkerEntity>> = workerDao.observeActiveWorkers()
    val allAttendance: Flow<List<AttendanceEntity>> = attendanceDao.observeAllAttendance()
    val allPayments: Flow<List<PaymentEntity>> = paymentDao.observeAllPayments()
    val allOvertime: Flow<List<OvertimeEntity>> = overtimeDao.observeAllOvertime()

    fun observeWorkerById(workerId: Long): Flow<WorkerEntity?> =
        workerDao.observeWorkerById(workerId)

    fun observeAttendanceForDate(date: String): Flow<List<AttendanceEntity>> =
        attendanceDao.observeAttendanceForDate(date)

    fun observeAttendanceForWorker(workerId: Long): Flow<List<AttendanceEntity>> =
        attendanceDao.observeAttendanceForWorker(workerId)

    fun observePaymentsForWorker(workerId: Long): Flow<List<PaymentEntity>> =
        paymentDao.observePaymentsForWorker(workerId)

    fun observeOvertimeForWorker(workerId: Long): Flow<List<OvertimeEntity>> =
        overtimeDao.observeOvertimeForWorker(workerId)

    fun observeDashboardStats(today: LocalDate = LocalDate.now()): Flow<DashboardStats> {
        val todayStr = today.toString()
        val monthPrefix = YearMonth.from(today).toString() // YYYY-MM

        return combine(allWorkers, allAttendance, allPayments, allOvertime) { workers, attendance, payments, overtime ->
            val active = workers.filter { it.isActive }
            val activeIds = active.map { it.id }.toSet()
            val workerWageMap = workers.associateBy({ it.id }, { it.dailyWage })

            val todayRecords = attendance.filter { it.date == todayStr && it.workerId in activeIds }
            val presentToday = todayRecords.count { it.status == AttendanceStatus.PRESENT.storageKey }
            val halfDayToday = todayRecords.count { it.status == AttendanceStatus.HALF_DAY.storageKey }
            val leaveToday = todayRecords.count { it.status == AttendanceStatus.LEAVE.storageKey }
            val absentToday = todayRecords.count { it.status == AttendanceStatus.ABSENT.storageKey }
            val markedCount = todayRecords.map { it.workerId }.distinct().size
            val notMarkedToday = (active.size - markedCount).coerceAtLeast(0)

            val totalDailyWageBudget = active.sumOf { it.dailyWage }

            val monthAttendance = attendance.filter { it.date.startsWith(monthPrefix) }
            val monthOvertime = overtime.filter { it.date.startsWith(monthPrefix) }
            val monthPayments = payments.filter { it.paymentDate.startsWith(monthPrefix) }

            val monthlyBaseWage = monthAttendance.sumOf { record ->
                computeAttendancePay(record, workerWageMap[record.workerId] ?: 0.0)
            }
            val monthlyOvertimeTotal =
                monthAttendance.sumOf { it.overtimeAmount } + monthOvertime.sumOf { it.amount }
            val monthlyWageTotal = monthlyBaseWage + monthlyOvertimeTotal
            val monthlyPaidTotal = monthPayments.sumOf { it.amount }

            val totalEarnedAllTime =
                attendance.sumOf { record ->
                    computeAttendancePay(record, workerWageMap[record.workerId] ?: 0.0) + record.overtimeAmount
                } + overtime.sumOf { it.amount }
            val totalPaidAllTime = payments.sumOf { it.amount }
            val totalOutstanding = roundCurrency(totalEarnedAllTime - totalPaidAllTime)

            DashboardStats(
                totalWorkers = workers.size,
                activeWorkers = active.size,
                presentToday = presentToday,
                halfDayToday = halfDayToday,
                leaveToday = leaveToday,
                absentToday = absentToday,
                notMarkedToday = notMarkedToday,
                totalDailyWageBudget = roundCurrency(totalDailyWageBudget),
                monthlyWageTotal = roundCurrency(monthlyWageTotal),
                monthlyOvertimeTotal = roundCurrency(monthlyOvertimeTotal),
                monthlyPaidTotal = roundCurrency(monthlyPaidTotal),
                totalPaidAllTime = roundCurrency(totalPaidAllTime),
                totalOutstandingBalance = totalOutstanding,
                todayDate = todayStr
            )
        }
    }

    suspend fun generateNextWorkerCode(): String {
        val nextNum = workerDao.getMaxId() + 1
        var candidate = "DBC-%03d".format(nextNum)
        var offset = 1
        while (workerDao.getWorkerByCode(candidate) != null) {
            candidate = "DBC-%03d".format(nextNum + offset)
            offset++
        }
        return candidate
    }

    suspend fun getWorkerById(workerId: Long): WorkerEntity? = workerDao.getWorkerById(workerId)

    suspend fun saveWorker(worker: WorkerEntity): Long {
        require(worker.fullName.isNotBlank()) { "Worker name is required" }
        require(worker.dailyWage > 0.0) { "Daily wage must be greater than zero" }
        val sanitized = worker.copy(
            fullName = worker.fullName.trim(),
            mobileNumber = worker.mobileNumber.trim(),
            address = worker.address.trim(),
            notes = worker.notes.trim(),
            updatedAt = System.currentTimeMillis()
        )
        return if (sanitized.id == 0L) {
            val code = sanitized.workerCode.ifBlank { generateNextWorkerCode() }
            workerDao.insertWorker(sanitized.copy(workerCode = code))
        } else {
            workerDao.updateWorker(sanitized)
            sanitized.id
        }
    }

    suspend fun setWorkerActiveStatus(workerId: Long, isActive: Boolean) {
        val existing = workerDao.getWorkerById(workerId) ?: return
        workerDao.updateWorker(existing.copy(isActive = isActive, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteWorker(worker: WorkerEntity) {
        workerDao.deleteWorker(worker)
    }

    suspend fun markAttendance(
        workerId: Long,
        date: String,
        status: AttendanceStatus,
        checkInTime: String?,
        checkOutTime: String?,
        gps: GpsSnapshot?,
        isManualEntry: Boolean,
        overtimeHours: Double = 0.0,
        overtimeAmount: Double = 0.0,
        notes: String = "",
        allowCorrection: Boolean = false
    ): AttendanceSaveResult {
        if (overtimeHours < 0.0 || overtimeAmount < 0.0) {
            return AttendanceSaveResult.Error("Overtime values cannot be negative")
        }
        val worker = workerDao.getWorkerById(workerId)
            ?: return AttendanceSaveResult.Error("Worker not found")

        val existing = attendanceDao.getAttendanceByWorkerAndDate(workerId, date)
        if (existing != null && !allowCorrection) {
            return AttendanceSaveResult.DuplicateFound(existing)
        }

        val now = System.currentTimeMillis()
        return if (existing != null) {
            val updated = existing.copy(
                status = status.storageKey,
                checkInTime = checkInTime ?: existing.checkInTime,
                checkOutTime = checkOutTime ?: existing.checkOutTime,
                latitude = gps?.latitude ?: existing.latitude,
                longitude = gps?.longitude ?: existing.longitude,
                locationAccuracy = gps?.accuracyMeters ?: existing.locationAccuracy,
                isManualEntry = if (gps != null) false else isManualEntry,
                isCorrected = true,
                dailyWageSnapshot = if (existing.dailyWageSnapshot > 0.0) existing.dailyWageSnapshot else worker.dailyWage,
                overtimeHours = overtimeHours,
                overtimeAmount = overtimeAmount,
                notes = notes.trim(),
                updatedAt = now
            )
            attendanceDao.updateAttendance(updated)
            AttendanceSaveResult.Success(updated.id, wasCorrection = true)
        } else {
            val defaultCheckIn = if (status == AttendanceStatus.PRESENT || status == AttendanceStatus.HALF_DAY) {
                checkInTime ?: LocalDate.now().let {
                    java.time.LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
                }
            } else null
            val entity = AttendanceEntity(
                workerId = workerId,
                date = date,
                status = status.storageKey,
                checkInTime = defaultCheckIn,
                checkOutTime = checkOutTime,
                latitude = gps?.latitude,
                longitude = gps?.longitude,
                locationAccuracy = gps?.accuracyMeters,
                isManualEntry = gps == null || isManualEntry,
                isCorrected = false,
                dailyWageSnapshot = worker.dailyWage,
                overtimeHours = overtimeHours,
                overtimeAmount = overtimeAmount,
                notes = notes.trim(),
                updatedAt = now
            )
            val id = attendanceDao.insertAttendance(entity)
            AttendanceSaveResult.Success(id, wasCorrection = false)
        }
    }

    suspend fun deleteAttendance(attendance: AttendanceEntity) {
        attendanceDao.deleteAttendance(attendance)
    }

    suspend fun addOvertimeEntry(
        workerId: Long,
        date: String,
        hours: Double,
        amount: Double,
        notes: String
    ): Long {
        require(hours >= 0.0 && amount > 0.0) { "Invalid overtime entry" }
        return overtimeDao.insertOvertime(
            OvertimeEntity(
                workerId = workerId,
                date = date,
                hours = hours,
                amount = amount,
                notes = notes.trim()
            )
        )
    }

    suspend fun deleteOvertimeEntry(entry: OvertimeEntity) {
        overtimeDao.deleteOvertime(entry)
    }

    suspend fun recordPayment(
        workerId: Long,
        date: String,
        amount: Double,
        method: PaymentMethod,
        category: PaymentCategory,
        description: String,
        allowDuplicate: Boolean = false
    ): PaymentSaveResult {
        if (amount <= 0.0 || amount.isNaN() || amount.isInfinite()) {
            return PaymentSaveResult.Error("Amount must be greater than zero")
        }
        workerDao.getWorkerById(workerId)
            ?: return PaymentSaveResult.Error("Worker not found")

        if (!allowDuplicate) {
            val dupCount = paymentDao.countMatchingPayments(
                workerId = workerId,
                date = date,
                amount = amount,
                method = method.storageKey,
                category = category.storageKey
            )
            if (dupCount > 0) {
                return PaymentSaveResult.DuplicateDetected
            }
        }

        val id = paymentDao.insertPayment(
            PaymentEntity(
                workerId = workerId,
                paymentDate = date,
                amount = roundCurrency(amount),
                method = method.storageKey,
                category = category.storageKey,
                description = description.trim()
            )
        )
        return PaymentSaveResult.Success(id)
    }

    suspend fun updatePayment(payment: PaymentEntity) {
        require(payment.amount > 0.0) { "Amount must be greater than zero" }
        paymentDao.updatePayment(
            payment.copy(
                amount = roundCurrency(payment.amount),
                description = payment.description.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deletePayment(payment: PaymentEntity) {
        paymentDao.deletePayment(payment)
    }

    suspend fun getAllWorkersOnce(): List<WorkerEntity> = workerDao.getAllWorkersOnce()
    suspend fun getAllAttendanceOnce(): List<AttendanceEntity> = attendanceDao.getAllAttendanceOnce()
    suspend fun getAllPaymentsOnce(): List<PaymentEntity> = paymentDao.getAllPaymentsOnce()
    suspend fun getAllOvertimeOnce(): List<OvertimeEntity> = overtimeDao.getAllOvertimeOnce()

    suspend fun restoreAllDataAtomically(
        workers: List<WorkerEntity>,
        attendance: List<AttendanceEntity>,
        payments: List<PaymentEntity>,
        overtime: List<OvertimeEntity>
    ) {
        database.withTransaction {
            overtimeDao.deleteAllOvertime()
            paymentDao.deleteAllPayments()
            attendanceDao.deleteAllAttendance()
            workerDao.deleteAllWorkers()
            if (workers.isNotEmpty()) workerDao.insertWorkersReplace(workers)
            if (attendance.isNotEmpty()) attendanceDao.insertAttendanceReplace(attendance)
            if (payments.isNotEmpty()) paymentDao.insertPaymentsReplace(payments)
            if (overtime.isNotEmpty()) overtimeDao.insertOvertimeReplace(overtime)
        }
    }

    suspend fun importWorkersAtomically(workers: List<WorkerEntity>): Int {
        var inserted = 0
        database.withTransaction {
            for (worker in workers) {
                val existing = if (worker.workerCode.isNotBlank()) {
                    workerDao.getWorkerByCode(worker.workerCode)
                } else null
                if (existing == null) {
                    val code = worker.workerCode.ifBlank { generateNextWorkerCode() }
                    workerDao.insertWorker(worker.copy(id = 0, workerCode = code))
                    inserted++
                }
            }
        }
        return inserted
    }

    companion object {
        fun computeAttendancePay(record: AttendanceEntity, fallbackWage: Double): Double {
            val status = AttendanceStatus.fromKey(record.status)
            // Absent and Leave days MUST NEVER count as payable days
            val multiplier = when (status) {
                AttendanceStatus.PRESENT -> 1.0
                AttendanceStatus.HALF_DAY -> 0.5
                AttendanceStatus.LEAVE, AttendanceStatus.ABSENT -> 0.0
            }
            val wage = if (record.dailyWageSnapshot > 0.0) record.dailyWageSnapshot else fallbackWage
            return roundCurrency(wage * multiplier)
        }

        fun calculateWorkerSalarySummary(
            worker: WorkerEntity,
            attendance: List<AttendanceEntity>,
            payments: List<PaymentEntity>,
            overtime: List<OvertimeEntity>,
            startDate: String? = null,
            endDate: String? = null
        ): WorkerSalarySummary {
            val filteredAtt = attendance.filter {
                it.workerId == worker.id &&
                    (startDate == null || it.date >= startDate) &&
                    (endDate == null || it.date <= endDate)
            }
            val filteredPay = payments.filter {
                it.workerId == worker.id &&
                    (startDate == null || it.paymentDate >= startDate) &&
                    (endDate == null || it.paymentDate <= endDate)
            }
            val filteredOt = overtime.filter {
                it.workerId == worker.id &&
                    (startDate == null || it.date >= startDate) &&
                    (endDate == null || it.date <= endDate)
            }

            val presentDays = filteredAtt.count { it.status == AttendanceStatus.PRESENT.storageKey }
            val halfDays = filteredAtt.count { it.status == AttendanceStatus.HALF_DAY.storageKey }
            val absentDays = filteredAtt.count { it.status == AttendanceStatus.ABSENT.storageKey }
            val leaveDays = filteredAtt.count { it.status == AttendanceStatus.LEAVE.storageKey }
            val payableDays = presentDays * 1.0 + halfDays * 0.5

            val baseEarned = filteredAtt.sumOf { computeAttendancePay(it, worker.dailyWage) }
            val otHours = filteredAtt.sumOf { it.overtimeHours } + filteredOt.sumOf { it.hours }
            val otAmount = filteredAtt.sumOf { it.overtimeAmount } + filteredOt.sumOf { it.amount }
            val totalEarned = roundCurrency(baseEarned + otAmount)

            val advancePaid = filteredPay.filter { it.category == PaymentCategory.ADVANCE.storageKey }.sumOf { it.amount }
            val salaryPaid = filteredPay.filter { it.category == PaymentCategory.SALARY.storageKey }.sumOf { it.amount }
            val otherPaid = filteredPay.filter { it.category == PaymentCategory.OTHER.storageKey }.sumOf { it.amount }
            val totalPaid = roundCurrency(advancePaid + salaryPaid + otherPaid)

            return WorkerSalarySummary(
                workerId = worker.id,
                workerCode = worker.workerCode,
                fullName = worker.fullName,
                jobType = worker.jobType,
                dailyWage = worker.dailyWage,
                presentDays = presentDays,
                halfDays = halfDays,
                absentDays = absentDays,
                leaveDays = leaveDays,
                payableDays = payableDays,
                baseEarned = roundCurrency(baseEarned),
                overtimeHours = otHours,
                overtimeAmount = roundCurrency(otAmount),
                totalEarned = totalEarned,
                advancePaid = roundCurrency(advancePaid),
                salaryPaid = roundCurrency(salaryPaid),
                otherPaid = roundCurrency(otherPaid),
                totalPaid = totalPaid,
                outstandingBalance = roundCurrency(totalEarned - totalPaid)
            )
        }

        fun roundCurrency(value: Double): Double = (value * 100.0).roundToLong() / 100.0
    }
}
