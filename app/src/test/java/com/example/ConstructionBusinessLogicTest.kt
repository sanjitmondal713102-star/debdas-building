package com.example

import com.example.data.local.AttendanceEntity
import com.example.data.local.OvertimeEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.WorkerEntity
import com.example.data.model.AttendanceStatus
import com.example.data.model.CompanySettings
import com.example.data.model.PaymentCategory
import com.example.data.model.PaymentMethod
import com.example.data.repository.ConstructionRepository
import com.example.data.security.PinSecurity
import com.example.util.BackupManager
import com.example.util.ReportExportManager
import com.example.util.ReportTableData
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

class ConstructionBusinessLogicTest {

    @Test
    fun pinSecurity_hashesWithSaltAndVerifiesCorrectly() {
        assertTrue(PinSecurity.isValidPinFormat("1234"))
        assertFalse(PinSecurity.isValidPinFormat("123"))
        assertFalse(PinSecurity.isValidPinFormat("12ab"))

        val hashed1 = PinSecurity.hashPin("4829")
        val hashed2 = PinSecurity.hashPin("4829")
        assertTrue(hashed1.hashBase64 != "4829")
        assertTrue(hashed1.saltBase64 != hashed2.saltBase64)
        assertTrue(PinSecurity.verifyPin("4829", hashed1.hashBase64, hashed1.saltBase64))
        assertFalse(PinSecurity.verifyPin("9999", hashed1.hashBase64, hashed1.saltBase64))
    }

    @Test
    fun salaryCalculation_neverCountsAbsentOrLeaveDays_andAppliesHalfDayAndOvertime() {
        val worker = WorkerEntity(
            id = 1L,
            workerCode = "DBC-001",
            fullName = "Ramesh Das",
            mobileNumber = "9876543210",
            address = "Howrah, WB",
            jobType = "MASON",
            dailyWage = 600.0,
            joiningDate = "2026-01-01"
        )
        val attendance = listOf(
            AttendanceEntity(1, 1L, "2026-12-01", AttendanceStatus.PRESENT.storageKey, dailyWageSnapshot = 600.0),
            AttendanceEntity(2, 1L, "2026-12-02", AttendanceStatus.PRESENT.storageKey, dailyWageSnapshot = 600.0, overtimeHours = 2.0, overtimeAmount = 150.0),
            AttendanceEntity(3, 1L, "2026-12-03", AttendanceStatus.HALF_DAY.storageKey, dailyWageSnapshot = 600.0),
            AttendanceEntity(4, 1L, "2026-12-04", AttendanceStatus.ABSENT.storageKey, dailyWageSnapshot = 600.0),
            AttendanceEntity(5, 1L, "2026-12-05", AttendanceStatus.LEAVE.storageKey, dailyWageSnapshot = 600.0)
        )
        val overtime = listOf(
            OvertimeEntity(1, 1L, "2026-12-06", hours = 3.0, amount = 250.0, notes = "Concrete pour")
        )
        val payments = listOf(
            PaymentEntity(1, 1L, "2026-12-03", amount = 500.0, method = PaymentMethod.CASH.storageKey, category = PaymentCategory.ADVANCE.storageKey),
            PaymentEntity(2, 1L, "2026-12-06", amount = 400.0, method = PaymentMethod.UPI.storageKey, category = PaymentCategory.SALARY.storageKey)
        )

        val summary = ConstructionRepository.calculateWorkerSalarySummary(worker, attendance, payments, overtime)
        assertEquals(2, summary.presentDays)
        assertEquals(1, summary.halfDays)
        assertEquals(1, summary.absentDays)
        assertEquals(1, summary.leaveDays)
        assertEquals(2.5, summary.payableDays, 0.001)
        assertEquals(1500.0, summary.baseEarned, 0.001)
        assertEquals(400.0, summary.overtimeAmount, 0.001)
        assertEquals(1900.0, summary.totalEarned, 0.001)
        assertEquals(500.0, summary.advancePaid, 0.001)
        assertEquals(400.0, summary.salaryPaid, 0.001)
        assertEquals(900.0, summary.totalPaid, 0.001)
        assertEquals(1000.0, summary.outstandingBalance, 0.001)
    }

    @Test
    fun csvAndXlsxExports_includeExactCompanyNameAndValidWorkbookStructure() = runTest {
        val report = ReportTableData(
            title = "মাসিক বেতন রিপোর্ট",
            subtitle = "December 2026",
            companyName = CompanySettings.DEFAULT_COMPANY_NAME,
            companyAddress = "West Bengal, India",
            generatedAt = "24 Dec 2026",
            headers = listOf("ID", "Name", "Earned"),
            rows = listOf(listOf("DBC-001", "সঞ্জয় মণ্ডল", "1900")),
            summaryItems = listOf("Total" to "₹1,900")
        )

        val csvOut = ByteArrayOutputStream()
        ReportExportManager.writeCsv(csvOut, report)
        val csvText = csvOut.toString(Charsets.UTF_8.name())
        assertTrue(csvText.startsWith("\uFEFF"))
        assertTrue(csvText.contains("DEBDAS BUILDING AND CONSTRUCTION"))
        assertTrue(csvText.contains("সঞ্জয় মণ্ডল"))

        val xlsxOut = ByteArrayOutputStream()
        ReportExportManager.writeXlsx(xlsxOut, report)
        val entryNames = mutableSetOf<String>()
        ZipInputStream(ByteArrayInputStream(xlsxOut.toByteArray())).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entryNames.add(entry.name)
                entry = zip.nextEntry
            }
        }
        assertTrue(entryNames.contains("[Content_Types].xml"))
        assertTrue(entryNames.contains("xl/workbook.xml"))
        assertTrue(entryNames.contains("xl/worksheets/sheet1.xml"))
    }
}
