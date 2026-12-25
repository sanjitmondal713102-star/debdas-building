package com.example.util

import com.example.data.local.AttendanceEntity
import com.example.data.local.OvertimeEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.WorkerEntity
import com.example.data.model.BackupSummary
import com.example.data.model.CompanySettings
import com.example.data.model.CsvImportResult
import com.example.data.model.JobType
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets

data class ParsedBackupData(
    val summary: BackupSummary,
    val workers: List<WorkerEntity>,
    val attendance: List<AttendanceEntity>,
    val payments: List<PaymentEntity>,
    val overtime: List<OvertimeEntity>,
    val companyName: String?,
    val companyAddress: String?,
    val defaultDailyWage: Double?
)

object BackupManager {
    private const val BACKUP_FORMAT_VERSION = 1

    fun serializeBackupJson(
        workers: List<WorkerEntity>,
        attendance: List<AttendanceEntity>,
        payments: List<PaymentEntity>,
        overtime: List<OvertimeEntity>,
        settings: CompanySettings,
        appVersion: String = "1.0.0"
    ): String {
        val root = JSONObject().apply {
            put("formatVersion", BACKUP_FORMAT_VERSION)
            put("appVersion", appVersion)
            put("exportedAt", DateUtils.nowTimestampDisplay())
            put("companyName", settings.companyName)
            put("companyAddress", settings.companyAddress)
            put("defaultDailyWage", settings.defaultDailyWage)

            put("workers", JSONArray().apply {
                workers.forEach { w ->
                    put(JSONObject().apply {
                        put("id", w.id)
                        put("workerCode", w.workerCode)
                        put("fullName", w.fullName)
                        put("mobileNumber", w.mobileNumber)
                        put("address", w.address)
                        put("photoPath", w.photoPath ?: JSONObject.NULL)
                        put("jobType", w.jobType)
                        put("dailyWage", w.dailyWage)
                        put("joiningDate", w.joiningDate)
                        put("isActive", w.isActive)
                        put("notes", w.notes)
                        put("createdAt", w.createdAt)
                        put("updatedAt", w.updatedAt)
                    })
                }
            })

            put("attendance", JSONArray().apply {
                attendance.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("workerId", a.workerId)
                        put("date", a.date)
                        put("status", a.status)
                        put("checkInTime", a.checkInTime ?: JSONObject.NULL)
                        put("checkOutTime", a.checkOutTime ?: JSONObject.NULL)
                        put("latitude", a.latitude ?: JSONObject.NULL)
                        put("longitude", a.longitude ?: JSONObject.NULL)
                        put("locationAccuracy", a.locationAccuracy?.toDouble() ?: JSONObject.NULL)
                        put("isManualEntry", a.isManualEntry)
                        put("isCorrected", a.isCorrected)
                        put("dailyWageSnapshot", a.dailyWageSnapshot)
                        put("overtimeHours", a.overtimeHours)
                        put("overtimeAmount", a.overtimeAmount)
                        put("notes", a.notes)
                        put("updatedAt", a.updatedAt)
                    })
                }
            })

            put("payments", JSONArray().apply {
                payments.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("workerId", p.workerId)
                        put("paymentDate", p.paymentDate)
                        put("amount", p.amount)
                        put("method", p.method)
                        put("category", p.category)
                        put("description", p.description)
                        put("createdAt", p.createdAt)
                        put("updatedAt", p.updatedAt)
                    })
                }
            })

            put("overtime", JSONArray().apply {
                overtime.forEach { o ->
                    put(JSONObject().apply {
                        put("id", o.id)
                        put("workerId", o.workerId)
                        put("date", o.date)
                        put("hours", o.hours)
                        put("amount", o.amount)
                        put("notes", o.notes)
                        put("createdAt", o.createdAt)
                    })
                }
            })
        }
        return root.toString(2)
    }

    fun parseBackupJson(jsonText: String): ParsedBackupData {
        val root = JSONObject(jsonText)
        val workersJson = root.optJSONArray("workers") ?: JSONArray()
        val workers = buildList {
            for (i in 0 until workersJson.length()) {
                val obj = workersJson.getJSONObject(i)
                add(
                    WorkerEntity(
                        id = obj.getLong("id"),
                        workerCode = obj.getString("workerCode"),
                        fullName = obj.getString("fullName"),
                        mobileNumber = obj.optString("mobileNumber", ""),
                        address = obj.optString("address", ""),
                        photoPath = obj.optNullableString("photoPath"),
                        jobType = obj.optString("jobType", JobType.HELPER.storageKey),
                        dailyWage = obj.getDouble("dailyWage"),
                        joiningDate = obj.optString("joiningDate", DateUtils.todayIso()),
                        isActive = obj.optBoolean("isActive", true),
                        notes = obj.optString("notes", ""),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val attJson = root.optJSONArray("attendance") ?: JSONArray()
        val attendance = buildList {
            for (i in 0 until attJson.length()) {
                val obj = attJson.getJSONObject(i)
                add(
                    AttendanceEntity(
                        id = obj.getLong("id"),
                        workerId = obj.getLong("workerId"),
                        date = obj.getString("date"),
                        status = obj.getString("status"),
                        checkInTime = obj.optNullableString("checkInTime"),
                        checkOutTime = obj.optNullableString("checkOutTime"),
                        latitude = obj.optNullableDouble("latitude"),
                        longitude = obj.optNullableDouble("longitude"),
                        locationAccuracy = obj.optNullableDouble("locationAccuracy")?.toFloat(),
                        isManualEntry = obj.optBoolean("isManualEntry", true),
                        isCorrected = obj.optBoolean("isCorrected", false),
                        dailyWageSnapshot = obj.optDouble("dailyWageSnapshot", 0.0),
                        overtimeHours = obj.optDouble("overtimeHours", 0.0),
                        overtimeAmount = obj.optDouble("overtimeAmount", 0.0),
                        notes = obj.optString("notes", ""),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val payJson = root.optJSONArray("payments") ?: JSONArray()
        val payments = buildList {
            for (i in 0 until payJson.length()) {
                val obj = payJson.getJSONObject(i)
                add(
                    PaymentEntity(
                        id = obj.getLong("id"),
                        workerId = obj.getLong("workerId"),
                        paymentDate = obj.getString("paymentDate"),
                        amount = obj.getDouble("amount"),
                        method = obj.getString("method"),
                        category = obj.getString("category"),
                        description = obj.optString("description", ""),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val otJson = root.optJSONArray("overtime") ?: JSONArray()
        val overtime = buildList {
            for (i in 0 until otJson.length()) {
                val obj = otJson.getJSONObject(i)
                add(
                    OvertimeEntity(
                        id = obj.getLong("id"),
                        workerId = obj.getLong("workerId"),
                        date = obj.getString("date"),
                        hours = obj.getDouble("hours"),
                        amount = obj.getDouble("amount"),
                        notes = obj.optString("notes", ""),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        return ParsedBackupData(
            summary = BackupSummary(
                workerCount = workers.size,
                attendanceCount = attendance.size,
                paymentCount = payments.size,
                overtimeCount = overtime.size,
                exportedAt = root.optString("exportedAt", ""),
                appVersion = root.optString("appVersion", "1.0.0")
            ),
            workers = workers,
            attendance = attendance,
            payments = payments,
            overtime = overtime,
            companyName = root.optNullableString("companyName"),
            companyAddress = root.optNullableString("companyAddress"),
            defaultDailyWage = root.optNullableDouble("defaultDailyWage")
        )
    }

    fun writeWorkersCsv(outputStream: OutputStream, workers: List<WorkerEntity>) {
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.appendLine(
            ReportExportManager.csvRow(
                listOf("worker_code", "full_name", "mobile_number", "address", "job_type", "daily_wage", "joining_date", "is_active", "notes")
            )
        )
        workers.forEach { w ->
            sb.appendLine(
                ReportExportManager.csvRow(
                    listOf(
                        w.workerCode,
                        w.fullName,
                        w.mobileNumber,
                        w.address,
                        w.jobType,
                        w.dailyWage.toString(),
                        w.joiningDate,
                        w.isActive.toString(),
                        w.notes
                    )
                )
            )
        }
        outputStream.write(sb.toString().toByteArray(StandardCharsets.UTF_8))
        outputStream.flush()
    }

    fun parseWorkersCsv(inputStream: InputStream, defaultDailyWage: Double): Pair<List<WorkerEntity>, CsvImportResult> {
        val text = inputStream.bufferedReader(StandardCharsets.UTF_8).readText().removePrefix("\uFEFF")
        val lines = text.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) {
            return emptyList<WorkerEntity>() to CsvImportResult(0, 0, listOf("CSV file is empty"))
        }

        val parsed = mutableListOf<WorkerEntity>()
        val errors = mutableListOf<String>()
        var skipped = 0
        val startIndex = if (lines.first().contains("full_name", true) || lines.first().contains("name", true)) 1 else 0

        for (i in startIndex until lines.size) {
            val cols = parseCsvLine(lines[i])
            if (cols.size < 2) {
                skipped++
                errors.add("Row ${i + 1}: Not enough columns")
                continue
            }
            val code = cols.getOrNull(0)?.trim().orEmpty()
            val name = cols.getOrNull(1)?.trim().orEmpty()
            if (name.isBlank()) {
                skipped++
                errors.add("Row ${i + 1}: Missing worker name")
                continue
            }
            val mobile = cols.getOrNull(2)?.trim().orEmpty()
            val address = cols.getOrNull(3)?.trim().orEmpty()
            val jobType = JobType.fromKey(cols.getOrNull(4)?.trim()).storageKey
            val wage = cols.getOrNull(5)?.trim()?.toDoubleOrNull()?.takeIf { it > 0 } ?: defaultDailyWage
            val joiningDate = cols.getOrNull(6)?.trim()?.takeIf { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) }
                ?: DateUtils.todayIso()
            val active = cols.getOrNull(7)?.trim()?.lowercase()?.let { it != "false" && it != "0" && it != "inactive" } ?: true
            val notes = cols.getOrNull(8)?.trim().orEmpty()

            parsed.add(
                WorkerEntity(
                    workerCode = code,
                    fullName = name,
                    mobileNumber = mobile,
                    address = address,
                    jobType = jobType,
                    dailyWage = wage,
                    joiningDate = joiningDate,
                    isActive = active,
                    notes = notes
                )
            )
        }
        return parsed to CsvImportResult(parsed.size, skipped, errors)
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    current.append('"')
                    i++
                }
                c == '"' -> inQuotes = !inQuotes
                c == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(c)
            }
            i++
        }
        result.add(current.toString())
        return result
    }

    private fun JSONObject.optNullableString(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotBlank() }

    private fun JSONObject.optNullableDouble(key: String): Double? =
        if (!has(key) || isNull(key)) null else runCatching { getDouble(key) }.getOrNull()
}
