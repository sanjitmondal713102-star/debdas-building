package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AttendanceEntity
import com.example.data.local.WorkerEntity
import com.example.data.model.AttendanceStatus
import com.example.data.model.GpsSnapshot
import com.example.data.repository.AttendanceSaveResult
import com.example.data.repository.ConstructionRepository
import com.example.util.DateUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class DailyAttendanceRow(
    val worker: WorkerEntity,
    val record: AttendanceEntity?
)

data class DailyAttendanceSummary(
    val totalActive: Int = 0,
    val present: Int = 0,
    val halfDay: Int = 0,
    val leave: Int = 0,
    val absent: Int = 0,
    val notMarked: Int = 0
)

data class AttendanceHistoryRow(
    val attendance: AttendanceEntity,
    val workerName: String,
    val workerCode: String
)

@OptIn(ExperimentalCoroutinesApi::class)
class AttendanceViewModel(
    private val repository: ConstructionRepository
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(DateUtils.todayIso())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _currentGps = MutableStateFlow<GpsSnapshot?>(null)
    val currentGps: StateFlow<GpsSnapshot?> = _currentGps.asStateFlow()

    private val _gpsUnavailableNotice = MutableStateFlow(false)
    val gpsUnavailableNotice: StateFlow<Boolean> = _gpsUnavailableNotice.asStateFlow()

    val dailyRows: StateFlow<List<DailyAttendanceRow>> = _selectedDate
        .flatMapLatest { date ->
            combine(repository.activeWorkers, repository.observeAttendanceForDate(date)) { workers, records ->
                val map = records.associateBy { it.workerId }
                workers.map { worker -> DailyAttendanceRow(worker, map[worker.id]) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailySummary: StateFlow<DailyAttendanceSummary> = dailyRows
        .combine(_selectedDate) { rows, _ ->
            val present = rows.count { it.record?.status == AttendanceStatus.PRESENT.storageKey }
            val halfDay = rows.count { it.record?.status == AttendanceStatus.HALF_DAY.storageKey }
            val leave = rows.count { it.record?.status == AttendanceStatus.LEAVE.storageKey }
            val absent = rows.count { it.record?.status == AttendanceStatus.ABSENT.storageKey }
            val marked = rows.count { it.record != null }
            DailyAttendanceSummary(
                totalActive = rows.size,
                present = present,
                halfDay = halfDay,
                leave = leave,
                absent = absent,
                notMarked = (rows.size - marked).coerceAtLeast(0)
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DailyAttendanceSummary())

    val historyRows: StateFlow<List<AttendanceHistoryRow>> = combine(
        repository.allAttendance,
        repository.allWorkers
    ) { attendance, workers ->
        val workerMap = workers.associateBy { it.id }
        attendance.map { record ->
            val w = workerMap[record.workerId]
            AttendanceHistoryRow(
                attendance = record,
                workerName = w?.fullName ?: "Worker #${record.workerId}",
                workerCode = w?.workerCode ?: ""
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectDate(isoDate: String) {
        _selectedDate.value = isoDate
    }

    fun stepDate(deltaDays: Long) {
        val current = DateUtils.parseDateOrToday(_selectedDate.value)
        _selectedDate.value = current.plusDays(deltaDays).toString()
    }

    fun setGpsSnapshot(snapshot: GpsSnapshot?) {
        _currentGps.value = snapshot
        _gpsUnavailableNotice.value = snapshot == null
    }

    fun markAttendance(
        workerId: Long,
        date: String = _selectedDate.value,
        status: AttendanceStatus,
        checkInTime: String? = null,
        checkOutTime: String? = null,
        overtimeHours: Double = 0.0,
        overtimeAmount: Double = 0.0,
        notes: String = "",
        allowCorrection: Boolean = false,
        onResult: (AttendanceSaveResult) -> Unit
    ) {
        viewModelScope.launch {
            val gps = _currentGps.value
            val result = repository.markAttendance(
                workerId = workerId,
                date = date,
                status = status,
                checkInTime = checkInTime,
                checkOutTime = checkOutTime,
                gps = gps,
                isManualEntry = gps == null,
                overtimeHours = overtimeHours,
                overtimeAmount = overtimeAmount,
                notes = notes,
                allowCorrection = allowCorrection
            )
            onResult(result)
        }
    }

    fun markAllUnmarkedPresent(onDone: (Int) -> Unit) {
        viewModelScope.launch {
            val date = _selectedDate.value
            val gps = _currentGps.value
            val timeNow = DateUtils.nowTimeFormatted()
            var count = 0
            for (row in dailyRows.value) {
                if (row.record == null) {
                    val res = repository.markAttendance(
                        workerId = row.worker.id,
                        date = date,
                        status = AttendanceStatus.PRESENT,
                        checkInTime = timeNow,
                        checkOutTime = null,
                        gps = gps,
                        isManualEntry = gps == null,
                        allowCorrection = false
                    )
                    if (res is AttendanceSaveResult.Success) count++
                }
            }
            onDone(count)
        }
    }

    fun deleteAttendance(attendance: AttendanceEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteAttendance(attendance)
            onDone()
        }
    }

    companion object {
        fun factory(repository: ConstructionRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                AttendanceViewModel(repository) as T
        }
    }
}
