package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.PaymentEntity
import com.example.data.local.WorkerEntity
import com.example.data.model.PaymentCategory
import com.example.data.model.PaymentMethod
import com.example.data.repository.ConstructionRepository
import com.example.data.repository.PaymentSaveResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth

data class PaymentListItemUi(
    val payment: PaymentEntity,
    val workerName: String,
    val workerCode: String
)

data class PaymentsOverview(
    val totalOutstanding: Double = 0.0,
    val thisMonthPaid: Double = 0.0,
    val totalPaidAllTime: Double = 0.0
)

class PaymentsViewModel(
    private val repository: ConstructionRepository
) : ViewModel() {

    private val _selectedCategory = MutableStateFlow<PaymentCategory?>(null)
    val selectedCategory: StateFlow<PaymentCategory?> = _selectedCategory.asStateFlow()

    val workers: StateFlow<List<WorkerEntity>> = repository.allWorkers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val paymentsUi: StateFlow<List<PaymentListItemUi>> = combine(
        repository.allPayments,
        repository.allWorkers,
        _selectedCategory
    ) { payments, workers, categoryFilter ->
        val workerMap = workers.associateBy { it.id }
        payments
            .filter { categoryFilter == null || it.category == categoryFilter.storageKey }
            .map { p ->
                val w = workerMap[p.workerId]
                PaymentListItemUi(
                    payment = p,
                    workerName = w?.fullName ?: "Worker #${p.workerId}",
                    workerCode = w?.workerCode ?: ""
                )
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val overview: StateFlow<PaymentsOverview> = repository.observeDashboardStats()
        .combine(_selectedCategory) { stats, _ ->
            PaymentsOverview(
                totalOutstanding = stats.totalOutstandingBalance,
                thisMonthPaid = stats.monthlyPaidTotal,
                totalPaidAllTime = stats.totalPaidAllTime
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PaymentsOverview())

    val workerBalances: StateFlow<Map<Long, Double>> = combine(
        repository.allWorkers,
        repository.allAttendance,
        repository.allPayments,
        repository.allOvertime
    ) { workers, attendance, payments, overtime ->
        workers.associate { worker ->
            val summary = ConstructionRepository.calculateWorkerSalarySummary(worker, attendance, payments, overtime)
            worker.id to summary.outstandingBalance
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun setCategoryFilter(category: PaymentCategory?) {
        _selectedCategory.value = category
    }

    fun recordPayment(
        workerId: Long,
        date: String,
        amount: Double,
        method: PaymentMethod,
        category: PaymentCategory,
        description: String,
        allowDuplicate: Boolean = false,
        onResult: (PaymentSaveResult) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.recordPayment(
                workerId = workerId,
                date = date,
                amount = amount,
                method = method,
                category = category,
                description = description,
                allowDuplicate = allowDuplicate
            )
            onResult(result)
        }
    }

    fun updatePayment(payment: PaymentEntity, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            runCatching { repository.updatePayment(payment) }
                .onSuccess { onDone(Result.success(Unit)) }
                .onFailure { onDone(Result.failure(it)) }
        }
    }

    fun deletePayment(payment: PaymentEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deletePayment(payment)
            onDone()
        }
    }

    companion object {
        fun factory(repository: ConstructionRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                PaymentsViewModel(repository) as T
        }
    }
}
