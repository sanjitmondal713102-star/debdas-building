package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AttendanceEntity
import com.example.data.local.OvertimeEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.WorkerEntity
import com.example.data.model.WorkerSalarySummary
import com.example.data.repository.ConstructionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class WorkerFilter { ALL, ACTIVE, INACTIVE }

data class WorkerListItemUi(
    val worker: WorkerEntity,
    val outstandingBalance: Double,
    val totalEarned: Double,
    val totalPaid: Double
)

data class WorkerDetailState(
    val worker: WorkerEntity? = null,
    val salarySummary: WorkerSalarySummary? = null,
    val attendanceHistory: List<AttendanceEntity> = emptyList(),
    val paymentHistory: List<PaymentEntity> = emptyList(),
    val overtimeEntries: List<OvertimeEntity> = emptyList()
)

class WorkersViewModel(
    private val repository: ConstructionRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filter = MutableStateFlow(WorkerFilter.ALL)
    val filter: StateFlow<WorkerFilter> = _filter.asStateFlow()

    val workersWithBalance: StateFlow<List<WorkerListItemUi>> = combine(
        repository.allWorkers,
        repository.allAttendance,
        repository.allPayments,
        repository.allOvertime,
        _searchQuery,
        _filter
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val workers = values[0] as List<WorkerEntity>
        @Suppress("UNCHECKED_CAST")
        val attendance = values[1] as List<AttendanceEntity>
        @Suppress("UNCHECKED_CAST")
        val payments = values[2] as List<PaymentEntity>
        @Suppress("UNCHECKED_CAST")
        val overtime = values[3] as List<OvertimeEntity>
        val query = (values[4] as String).trim().lowercase()
        val statusFilter = values[5] as WorkerFilter

        workers
            .filter { w ->
                when (statusFilter) {
                    WorkerFilter.ALL -> true
                    WorkerFilter.ACTIVE -> w.isActive
                    WorkerFilter.INACTIVE -> !w.isActive
                }
            }
            .filter { w ->
                query.isBlank() ||
                    w.fullName.lowercase().contains(query) ||
                    w.workerCode.lowercase().contains(query) ||
                    w.mobileNumber.contains(query)
            }
            .map { w ->
                val summary = ConstructionRepository.calculateWorkerSalarySummary(w, attendance, payments, overtime)
                WorkerListItemUi(
                    worker = w,
                    outstandingBalance = summary.outstandingBalance,
                    totalEarned = summary.totalEarned,
                    totalPaid = summary.totalPaid
                )
            }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allWorkersRaw: StateFlow<List<WorkerEntity>> = repository.allWorkers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: WorkerFilter) {
        _filter.value = filter
    }

    fun observeWorkerDetail(workerId: Long): StateFlow<WorkerDetailState> =
        combine(
            repository.observeWorkerById(workerId),
            repository.observeAttendanceForWorker(workerId),
            repository.observePaymentsForWorker(workerId),
            repository.observeOvertimeForWorker(workerId)
        ) { worker, attendance, payments, overtime ->
            if (worker == null) {
                WorkerDetailState()
            } else {
                WorkerDetailState(
                    worker = worker,
                    salarySummary = ConstructionRepository.calculateWorkerSalarySummary(
                        worker, attendance, payments, overtime
                    ),
                    attendanceHistory = attendance,
                    paymentHistory = payments,
                    overtimeEntries = overtime
                )
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = WorkerDetailState()
        )

    suspend fun generateNextCode(): String = repository.generateNextWorkerCode()

    suspend fun getWorkerById(workerId: Long): WorkerEntity? = repository.getWorkerById(workerId)

    fun saveWorker(worker: WorkerEntity, onResult: (Result<Long>) -> Unit) {
        viewModelScope.launch {
            runCatching { repository.saveWorker(worker) }
                .onSuccess { onResult(Result.success(it)) }
                .onFailure { onResult(Result.failure(it)) }
        }
    }

    fun toggleActiveStatus(workerId: Long, isActive: Boolean) {
        viewModelScope.launch {
            repository.setWorkerActiveStatus(workerId, isActive)
        }
    }

    fun deleteWorker(worker: WorkerEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteWorker(worker)
            onDone()
        }
    }

    fun addOvertime(workerId: Long, date: String, hours: Double, amount: Double, notes: String, onDone: () -> Unit) {
        viewModelScope.launch {
            runCatching {
                repository.addOvertimeEntry(workerId, date, hours, amount, notes)
            }.onSuccess { onDone() }
        }
    }

    fun deleteOvertime(entry: OvertimeEntity) {
        viewModelScope.launch {
            repository.deleteOvertimeEntry(entry)
        }
    }

    companion object {
        fun factory(repository: ConstructionRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                WorkersViewModel(repository) as T
        }
    }
}
