package com.example.data.model

import java.time.LocalDate

enum class AppLanguage(val code: String, val displayName: String) {
    BENGALI("bn", "বাংলা"),
    ENGLISH("en", "English");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: BENGALI
    }
}

enum class AttendanceStatus(val storageKey: String, val wageMultiplier: Double) {
    PRESENT("PRESENT", 1.0),
    HALF_DAY("HALF_DAY", 0.5),
    LEAVE("LEAVE", 0.0),
    ABSENT("ABSENT", 0.0);

    companion object {
        fun fromKey(key: String?): AttendanceStatus =
            entries.firstOrNull { it.storageKey == key } ?: ABSENT
    }
}

enum class PaymentMethod(val storageKey: String) {
    CASH("CASH"),
    UPI("UPI"),
    BANK("BANK");

    companion object {
        fun fromKey(key: String?): PaymentMethod =
            entries.firstOrNull { it.storageKey == key } ?: CASH
    }
}

enum class PaymentCategory(val storageKey: String) {
    ADVANCE("ADVANCE"),
    SALARY("SALARY"),
    OTHER("OTHER");

    companion object {
        fun fromKey(key: String?): PaymentCategory =
            entries.firstOrNull { it.storageKey == key } ?: SALARY
    }
}

enum class JobType(val storageKey: String, val labelBn: String, val labelEn: String) {
    MASON("MASON", "রাজমিস্ত্রি", "Mason"),
    HELPER("HELPER", "জোগাড়ে", "Helper"),
    CARPENTER("CARPENTER", "ছুতোর মিস্ত্রি", "Carpenter"),
    BAR_BENDER("BAR_BENDER", "রড মিস্ত্রি", "Bar Bender"),
    ELECTRICIAN("ELECTRICIAN", "ইলেকট্রিশিয়ান", "Electrician"),
    PLUMBER("PLUMBER", "প্লাম্বার", "Plumber"),
    PAINTER("PAINTER", "রঙ মিস্ত্রি", "Painter"),
    WELDER("WELDER", "ওয়েল্ডার", "Welder"),
    SUPERVISOR("SUPERVISOR", "সুপারভাইজার", "Supervisor"),
    OTHER("OTHER", "অন্যান্য", "Other");

    fun label(lang: AppLanguage): String =
        if (lang == AppLanguage.BENGALI) labelBn else labelEn

    companion object {
        fun fromKey(key: String?): JobType =
            entries.firstOrNull { it.storageKey == key || it.labelEn.equals(key, true) || it.labelBn == key } ?: HELPER
    }
}

enum class ReportType {
    DAILY_ATTENDANCE,
    MONTHLY_ATTENDANCE,
    INDIVIDUAL_WORKER,
    MONTHLY_SALARY,
    PAYMENT_REPORT,
    OUTSTANDING_BALANCE
}

data class DashboardStats(
    val totalWorkers: Int = 0,
    val activeWorkers: Int = 0,
    val presentToday: Int = 0,
    val halfDayToday: Int = 0,
    val leaveToday: Int = 0,
    val absentToday: Int = 0,
    val notMarkedToday: Int = 0,
    val totalDailyWageBudget: Double = 0.0,
    val monthlyWageTotal: Double = 0.0,
    val monthlyOvertimeTotal: Double = 0.0,
    val monthlyPaidTotal: Double = 0.0,
    val totalPaidAllTime: Double = 0.0,
    val totalOutstandingBalance: Double = 0.0,
    val todayDate: String = LocalDate.now().toString()
)

data class WorkerSalarySummary(
    val workerId: Long,
    val workerCode: String,
    val fullName: String,
    val jobType: String,
    val dailyWage: Double,
    val presentDays: Int,
    val halfDays: Int,
    val absentDays: Int,
    val leaveDays: Int,
    val payableDays: Double,
    val baseEarned: Double,
    val overtimeHours: Double,
    val overtimeAmount: Double,
    val totalEarned: Double,
    val advancePaid: Double,
    val salaryPaid: Double,
    val otherPaid: Double,
    val totalPaid: Double,
    val outstandingBalance: Double
)

data class CompanySettings(
    val companyName: String = DEFAULT_COMPANY_NAME,
    val companyAddress: String = "West Bengal, India",
    val currencySymbol: String = "₹",
    val defaultDailyWage: Double = 600.0,
    val language: AppLanguage = AppLanguage.BENGALI
) {
    companion object {
        const val DEFAULT_COMPANY_NAME = "DEBDAS BUILDING AND CONSTRUCTION"
    }
}

data class GpsSnapshot(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val capturedAtMillis: Long = System.currentTimeMillis()
)

data class BackupSummary(
    val workerCount: Int,
    val attendanceCount: Int,
    val paymentCount: Int,
    val overtimeCount: Int,
    val exportedAt: String,
    val appVersion: String
)

data class CsvImportResult(
    val importedCount: Int,
    val skippedCount: Int,
    val errorMessages: List<String> = emptyList()
)
