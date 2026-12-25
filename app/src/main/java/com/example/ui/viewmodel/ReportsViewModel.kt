package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.local.AttendanceEntity
import com.example.data.local.OvertimeEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.WorkerEntity
import com.example.data.model.AttendanceStatus
import com.example.data.model.CompanySettings
import com.example.data.model.JobType
import com.example.data.model.PaymentCategory
import com.example.data.model.PaymentMethod
import com.example.data.model.ReportType
import com.example.data.repository.ConstructionRepository
import com.example.ui.i18n.stringsFor
import com.example.util.DateUtils
import com.example.util.ReportTableData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth

class ReportsViewModel(
    private val repository: ConstructionRepository,
    preferences: AppPreferences
) : ViewModel() {

    private val _selectedType = MutableStateFlow(ReportType.DAILY_ATTENDANCE)
    val selectedType: StateFlow<ReportType> = _selectedType.asStateFlow()

    private val _selectedDate = MutableStateFlow(DateUtils.todayIso())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _startDate = MutableStateFlow(YearMonth.now().atDay(1).toString())
    val startDate: StateFlow<String> = _startDate.asStateFlow()

    private val _endDate = MutableStateFlow(YearMonth.now().atEndOfMonth().toString())
    val endDate: StateFlow<String> = _endDate.asStateFlow()

    private val _selectedMonth = MutableStateFlow(YearMonth.now())
    val selectedMonth: StateFlow<YearMonth> = _selectedMonth.asStateFlow()

    private val _selectedWorkerId = MutableStateFlow<Long?>(null)
    val selectedWorkerId: StateFlow<Long?> = _selectedWorkerId.asStateFlow()

    val workers: StateFlow<List<WorkerEntity>> = repository.allWorkers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val companySettings: StateFlow<CompanySettings> = preferences.companySettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CompanySettings())

    val reportData: StateFlow<ReportTableData> = combine(
        combine(repository.allWorkers, repository.allAttendance, repository.allPayments, repository.allOvertime) { w, a, p, o ->
            DataBundle(w, a, p, o)
        },
        combine(_selectedType, _selectedDate, _startDate, _endDate, _selectedMonth) { t, d, s, e, m ->
            FilterBundle(t, d, s, e, m)
        },
        combine(_selectedWorkerId, companySettings) { wid, settings -> wid to settings }
    ) { data, filter, (workerId, settings) ->
        buildReport(data, filter, workerId, settings)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ReportTableData(
            title = "",
            subtitle = "",
            companyName = CompanySettings.DEFAULT_COMPANY_NAME,
            companyAddress = "West Bengal, India",
            generatedAt = DateUtils.nowTimestampDisplay(),
            headers = emptyList(),
            rows = emptyList()
        )
    )

    fun setReportType(type: ReportType) { _selectedType.value = type }
    fun setSelectedDate(iso: String) { _selectedDate.value = iso }
    fun setStartDate(iso: String) { _startDate.value = iso }
    fun setEndDate(iso: String) { _endDate.value = iso }
    fun setSelectedMonth(month: YearMonth) {
        _selectedMonth.value = month
        _startDate.value = month.atDay(1).toString()
        _endDate.value = month.atEndOfMonth().toString()
    }
    fun setSelectedWorkerId(id: Long?) { _selectedWorkerId.value = id }

    private data class DataBundle(
        val workers: List<WorkerEntity>,
        val attendance: List<AttendanceEntity>,
        val payments: List<PaymentEntity>,
        val overtime: List<OvertimeEntity>
    )

    private data class FilterBundle(
        val type: ReportType,
        val date: String,
        val startDate: String,
        val endDate: String,
        val month: YearMonth
    )

    private fun buildReport(
        data: DataBundle,
        filter: FilterBundle,
        workerId: Long?,
        settings: CompanySettings
    ): ReportTableData {
        val lang = settings.language
        val str = stringsFor(lang)
        val workerMap = data.workers.associateBy { it.id }
        val generatedAt = DateUtils.nowTimestampDisplay()
        val sym = settings.currencySymbol

        return when (filter.type) {
            ReportType.DAILY_ATTENDANCE -> {
                val records = data.attendance.filter { it.date == filter.date }
                val present = records.count { it.status == AttendanceStatus.PRESENT.storageKey }
                val halfDay = records.count { it.status == AttendanceStatus.HALF_DAY.storageKey }
                val absent = records.count { it.status == AttendanceStatus.ABSENT.storageKey }
                val leave = records.count { it.status == AttendanceStatus.LEAVE.storageKey }
                ReportTableData(
                    title = str.reportDailyAttendance,
                    subtitle = DateUtils.formatDateDisplay(filter.date, lang),
                    companyName = settings.companyName,
                    companyAddress = settings.companyAddress,
                    generatedAt = generatedAt,
                    headers = listOf(str.workerId, str.worker, str.jobType, str.status, str.checkIn, str.checkOut, str.gpsStatusLabel),
                    columnWeights = listOf(0.9f, 1.5f, 1.1f, 0.9f, 0.8f, 0.8f, 1.2f),
                    rows = records.map { r ->
                        val w = workerMap[r.workerId]
                        val gpsText = if (r.latitude != null && r.longitude != null) {
                            "%.4f, %.4f".format(r.latitude, r.longitude)
                        } else str.manualEntryBadge
                        listOf(
                            w?.workerCode ?: "-",
                            w?.fullName ?: "Worker #${r.workerId}",
                            w?.let { JobType.fromKey(it.jobType).label(lang) } ?: "-",
                            str.statusLabel(AttendanceStatus.fromKey(r.status)),
                            r.checkInTime ?: "-",
                            r.checkOutTime ?: "-",
                            gpsText
                        )
                    },
                    summaryItems = listOf(
                        str.present to present.toString(),
                        str.halfDay to halfDay.toString(),
                        str.absent to absent.toString(),
                        str.leave to leave.toString()
                    )
                )
            }

            ReportType.MONTHLY_ATTENDANCE -> {
                val start = filter.month.atDay(1).toString()
                val end = filter.month.atEndOfMonth().toString()
                val summaries = data.workers.map { w ->
                    ConstructionRepository.calculateWorkerSalarySummary(
                        w, data.attendance, data.payments, data.overtime, start, end
                    )
                }
                ReportTableData(
                    title = str.reportMonthlyAttendance,
                    subtitle = DateUtils.formatMonthYear(filter.month, lang),
                    companyName = settings.companyName,
                    companyAddress = settings.companyAddress,
                    generatedAt = generatedAt,
                    headers = listOf(str.workerId, str.worker, str.jobType, str.present, str.halfDay, str.absent, str.leave, str.payableDays),
                    columnWeights = listOf(0.9f, 1.6f, 1.1f, 0.7f, 0.7f, 0.7f, 0.7f, 0.9f),
                    rows = summaries.map { s ->
                        listOf(
                            s.workerCode,
                            s.fullName,
                            JobType.fromKey(s.jobType).label(lang),
                            s.presentDays.toString(),
                            s.halfDays.toString(),
                            s.absentDays.toString(),
                            s.leaveDays.toString(),
                            DateUtils.formatDays(s.payableDays)
                        )
                    },
                    summaryItems = listOf(
                        str.totalWorkers to summaries.size.toString(),
                        str.present to summaries.sumOf { it.presentDays }.toString(),
                        str.absent to summaries.sumOf { it.absentDays }.toString(),
                        str.payableDays to DateUtils.formatDays(summaries.sumOf { it.payableDays })
                    )
                )
            }

            ReportType.INDIVIDUAL_WORKER -> {
                val targetWorker = workerId?.let { workerMap[it] } ?: data.workers.firstOrNull()
                if (targetWorker == null) {
                    ReportTableData(
                        title = str.reportIndividualWorker,
                        subtitle = "${filter.startDate} - ${filter.endDate}",
                        companyName = settings.companyName,
                        companyAddress = settings.companyAddress,
                        generatedAt = generatedAt,
                        headers = listOf(str.date, str.status, str.checkIn, str.checkOut, str.overtimeHours, str.notes),
                        rows = emptyList()
                    )
                } else {
                    val att = data.attendance.filter {
                        it.workerId == targetWorker.id && it.date in filter.startDate..filter.endDate
                    }.sortedBy { it.date }
                    val summary = ConstructionRepository.calculateWorkerSalarySummary(
                        targetWorker, data.attendance, data.payments, data.overtime, filter.startDate, filter.endDate
                    )
                    ReportTableData(
                        title = "${str.reportIndividualWorker}: ${targetWorker.fullName} (${targetWorker.workerCode})",
                        subtitle = "${DateUtils.formatDateDisplay(filter.startDate, lang)} - ${DateUtils.formatDateDisplay(filter.endDate, lang)}",
                        companyName = settings.companyName,
                        companyAddress = settings.companyAddress,
                        generatedAt = generatedAt,
                        headers = listOf(str.date, str.status, str.checkIn, str.checkOut, str.overtimeHours, str.notes),
                        columnWeights = listOf(1.1f, 0.9f, 0.8f, 0.8f, 0.8f, 1.5f),
                        rows = att.map { r ->
                            listOf(
                                r.date,
                                str.statusLabel(AttendanceStatus.fromKey(r.status)),
                                r.checkInTime ?: "-",
                                r.checkOutTime ?: "-",
                                DateUtils.formatNumber(r.overtimeHours),
                                r.notes.ifBlank { if (r.isCorrected) str.correctedBadge else "-" }
                            )
                        },
                        summaryItems = listOf(
                            str.payableDays to DateUtils.formatDays(summary.payableDays),
                            str.totalEarned to DateUtils.formatCurrency(summary.totalEarned, sym),
                            str.totalPaid to DateUtils.formatCurrency(summary.totalPaid, sym),
                            str.outstandingBalance to DateUtils.formatCurrency(summary.outstandingBalance, sym)
                        )
                    )
                }
            }

            ReportType.MONTHLY_SALARY -> {
                val start = filter.month.atDay(1).toString()
                val end = filter.month.atEndOfMonth().toString()
                val summaries = data.workers.map { w ->
                    ConstructionRepository.calculateWorkerSalarySummary(
                        w, data.attendance, data.payments, data.overtime, start, end
                    )
                }
                ReportTableData(
                    title = str.reportMonthlySalary,
                    subtitle = DateUtils.formatMonthYear(filter.month, lang),
                    companyName = settings.companyName,
                    companyAddress = settings.companyAddress,
                    generatedAt = generatedAt,
                    headers = listOf(str.workerId, str.worker, str.dailyWage, str.payableDays, str.overtimeAmount, str.totalEarned, str.totalPaid, str.outstandingBalance),
                    columnWeights = listOf(0.85f, 1.4f, 0.8f, 0.8f, 0.8f, 1.0f, 0.95f, 1.0f),
                    rows = summaries.map { s ->
                        listOf(
                            s.workerCode,
                            s.fullName,
                            DateUtils.formatNumber(s.dailyWage),
                            DateUtils.formatDays(s.payableDays),
                            DateUtils.formatNumber(s.overtimeAmount),
                            DateUtils.formatNumber(s.totalEarned),
                            DateUtils.formatNumber(s.totalPaid),
                            DateUtils.formatNumber(s.outstandingBalance)
                        )
                    },
                    summaryItems = listOf(
                        str.totalEarned to DateUtils.formatCurrency(summaries.sumOf { it.totalEarned }, sym),
                        str.totalPaid to DateUtils.formatCurrency(summaries.sumOf { it.totalPaid }, sym),
                        str.outstandingBalance to DateUtils.formatCurrency(summaries.sumOf { it.outstandingBalance }, sym),
                        str.overtimeAmount to DateUtils.formatCurrency(summaries.sumOf { it.overtimeAmount }, sym)
                    )
                )
            }

            ReportType.PAYMENT_REPORT -> {
                val filtered = data.payments.filter { it.paymentDate in filter.startDate..filter.endDate }
                ReportTableData(
                    title = str.reportPayments,
                    subtitle = "${DateUtils.formatDateDisplay(filter.startDate, lang)} - ${DateUtils.formatDateDisplay(filter.endDate, lang)}",
                    companyName = settings.companyName,
                    companyAddress = settings.companyAddress,
                    generatedAt = generatedAt,
                    headers = listOf(str.paymentDate, str.workerId, str.worker, str.paymentCategory, str.paymentMethod, str.amount, str.paymentDescription),
                    columnWeights = listOf(1.0f, 0.85f, 1.3f, 0.9f, 0.85f, 0.9f, 1.4f),
                    rows = filtered.map { p ->
                        val w = workerMap[p.workerId]
                        listOf(
                            p.paymentDate,
                            w?.workerCode ?: "-",
                            w?.fullName ?: "Worker #${p.workerId}",
                            str.categoryLabel(PaymentCategory.fromKey(p.category)),
                            str.methodLabel(PaymentMethod.fromKey(p.method)),
                            DateUtils.formatNumber(p.amount),
                            p.description.ifBlank { "-" }
                        )
                    },
                    summaryItems = listOf(
                        str.totalPaid to DateUtils.formatCurrency(filtered.sumOf { it.amount }, sym),
                        str.advance to DateUtils.formatCurrency(
                            filtered.filter { it.category == PaymentCategory.ADVANCE.storageKey }.sumOf { it.amount }, sym
                        ),
                        str.salary to DateUtils.formatCurrency(
                            filtered.filter { it.category == PaymentCategory.SALARY.storageKey }.sumOf { it.amount }, sym
                        ),
                        str.other to DateUtils.formatCurrency(
                            filtered.filter { it.category == PaymentCategory.OTHER.storageKey }.sumOf { it.amount }, sym
                        )
                    )
                )
            }

            ReportType.OUTSTANDING_BALANCE -> {
                val summaries = data.workers.map { w ->
                    ConstructionRepository.calculateWorkerSalarySummary(w, data.attendance, data.payments, data.overtime)
                }.sortedByDescending { it.outstandingBalance }
                ReportTableData(
                    title = str.reportOutstanding,
                    subtitle = DateUtils.formatDateDisplay(DateUtils.todayIso(), lang),
                    companyName = settings.companyName,
                    companyAddress = settings.companyAddress,
                    generatedAt = generatedAt,
                    headers = listOf(str.workerId, str.worker, str.jobType, str.totalEarned, str.advancePaid, str.totalPaid, str.outstandingBalance),
                    columnWeights = listOf(0.9f, 1.5f, 1.0f, 1.0f, 0.95f, 0.95f, 1.1f),
                    rows = summaries.map { s ->
                        listOf(
                            s.workerCode,
                            s.fullName,
                            JobType.fromKey(s.jobType).label(lang),
                            DateUtils.formatNumber(s.totalEarned),
                            DateUtils.formatNumber(s.advancePaid),
                            DateUtils.formatNumber(s.totalPaid),
                            DateUtils.formatNumber(s.outstandingBalance)
                        )
                    },
                    summaryItems = listOf(
                        str.totalEarned to DateUtils.formatCurrency(summaries.sumOf { it.totalEarned }, sym),
                        str.totalPaid to DateUtils.formatCurrency(summaries.sumOf { it.totalPaid }, sym),
                        str.outstandingBalance to DateUtils.formatCurrency(summaries.sumOf { it.outstandingBalance }, sym)
                    )
                )
            }
        }
    }

    companion object {
        fun factory(repository: ConstructionRepository, preferences: AppPreferences) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    ReportsViewModel(repository, preferences) as T
            }
    }
}
