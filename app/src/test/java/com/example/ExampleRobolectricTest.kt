package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.WorkerEntity
import com.example.data.model.AttendanceStatus
import com.example.data.model.PaymentCategory
import com.example.data.model.PaymentMethod
import com.example.data.repository.AttendanceSaveResult
import com.example.data.repository.ConstructionRepository
import com.example.data.repository.PaymentSaveResult
import com.example.util.ReportExportManager
import com.example.util.ReportTableData
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: ConstructionRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ConstructionRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun readCompanyStringsFromContext() {
        assertEquals("DEBDAS BUILDING AND CONSTRUCTION", context.getString(R.string.company_name))
        assertTrue(context.getString(R.string.app_name).isNotBlank())
    }

    @Test
    fun workerCrud_duplicateAttendancePrevention_and_paymentBalanceFlow() = runTest {
        val code = repository.generateNextWorkerCode()
        assertEquals("DBC-001", code)

        val workerId = repository.saveWorker(
            WorkerEntity(
                workerCode = code,
                fullName = "Arjun Sen",
                mobileNumber = "9830012345",
                address = "Kolkata, WB",
                jobType = "MASON",
                dailyWage = 650.0,
                joiningDate = "2026-12-01"
            )
        )
        assertTrue(workerId > 0)

        // First attendance succeeds
        val firstAtt = repository.markAttendance(
            workerId = workerId,
            date = "2026-12-20",
            status = AttendanceStatus.PRESENT,
            checkInTime = "08:00",
            checkOutTime = "17:00",
            gps = null,
            isManualEntry = true,
            allowCorrection = false
        )
        assertTrue(firstAtt is AttendanceSaveResult.Success)

        // Duplicate attendance for same worker and date is prevented
        val dupAtt = repository.markAttendance(
            workerId = workerId,
            date = "2026-12-20",
            status = AttendanceStatus.ABSENT,
            checkInTime = null,
            checkOutTime = null,
            gps = null,
            isManualEntry = true,
            allowCorrection = false
        )
        assertTrue(dupAtt is AttendanceSaveResult.DuplicateFound)

        // Explicit manual correction updates existing row
        val corrected = repository.markAttendance(
            workerId = workerId,
            date = "2026-12-20",
            status = AttendanceStatus.HALF_DAY,
            checkInTime = "08:00",
            checkOutTime = "13:00",
            gps = null,
            isManualEntry = true,
            allowCorrection = true
        )
        assertTrue(corrected is AttendanceSaveResult.Success && corrected.wasCorrection)

        // Payment recording & duplicate detection
        val pay1 = repository.recordPayment(
            workerId = workerId,
            date = "2026-12-20",
            amount = 200.0,
            method = PaymentMethod.CASH,
            category = PaymentCategory.ADVANCE,
            description = "Lunch advance"
        )
        assertTrue(pay1 is PaymentSaveResult.Success)

        val payDup = repository.recordPayment(
            workerId = workerId,
            date = "2026-12-20",
            amount = 200.0,
            method = PaymentMethod.CASH,
            category = PaymentCategory.ADVANCE,
            description = "Lunch advance"
        )
        assertTrue(payDup is PaymentSaveResult.DuplicateDetected)

        // Negative payment rejected
        val negPay = repository.recordPayment(
            workerId = workerId,
            date = "2026-12-21",
            amount = -50.0,
            method = PaymentMethod.UPI,
            category = PaymentCategory.SALARY,
            description = "Invalid"
        )
        assertTrue(negPay is PaymentSaveResult.Error)

        // Verify earned=325 (half-day of 650), paid=200, outstanding=125
        val w = repository.getWorkerById(workerId)!!
        val summary = ConstructionRepository.calculateWorkerSalarySummary(
            w,
            repository.getAllAttendanceOnce(),
            repository.getAllPaymentsOnce(),
            repository.getAllOvertimeOnce()
        )
        assertEquals(325.0, summary.totalEarned, 0.001)
        assertEquals(200.0, summary.totalPaid, 0.001)
        assertEquals(125.0, summary.outstandingBalance, 0.001)
    }

    @Test
    fun backupJson_and_workersCsv_roundTrip_and_atomicRestore() = runTest {
        val worker = WorkerEntity(
            id = 1L,
            workerCode = "DBC-001",
            fullName = "Bikash Mondal",
            mobileNumber = "9000000001",
            address = "Durgapur, WB",
            jobType = "HELPER",
            dailyWage = 500.0,
            joiningDate = "2026-10-01"
        )
        val json = com.example.util.BackupManager.serializeBackupJson(
            workers = listOf(worker),
            attendance = emptyList(),
            payments = emptyList(),
            overtime = emptyList(),
            settings = com.example.data.model.CompanySettings()
        )
        val parsed = com.example.util.BackupManager.parseBackupJson(json)
        assertEquals(1, parsed.summary.workerCount)
        assertEquals("Bikash Mondal", parsed.workers.first().fullName)
        assertEquals("DEBDAS BUILDING AND CONSTRUCTION", parsed.companyName)

        repository.restoreAllDataAtomically(parsed.workers, parsed.attendance, parsed.payments, parsed.overtime)
        assertEquals(1, repository.getAllWorkersOnce().size)

        val csvOut = ByteArrayOutputStream()
        com.example.util.BackupManager.writeWorkersCsv(csvOut, listOf(worker))
        val (importedWorkers, result) = com.example.util.BackupManager.parseWorkersCsv(
            java.io.ByteArrayInputStream(csvOut.toByteArray()),
            defaultDailyWage = 600.0
        )
        assertEquals(1, result.importedCount)
        assertEquals("DBC-001", importedWorkers.first().workerCode)
        assertEquals("Bikash Mondal", importedWorkers.first().fullName)
    }

    @Test
    fun databasePersistsDataAfterCloseAndReopen() = runTest {
        val dbName = "persist_test_debdas.db"
        context.deleteDatabase(dbName)
        val db1 = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        val repo1 = ConstructionRepository(db1)
        val id = repo1.saveWorker(
            WorkerEntity(
                workerCode = "DBC-001",
                fullName = "Subhash Ghosh",
                mobileNumber = "9900001122",
                address = "Burdwan, WB",
                jobType = "CARPENTER",
                dailyWage = 700.0,
                joiningDate = "2026-12-01"
            )
        )
        db1.close()

        val db2 = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        val repo2 = ConstructionRepository(db2)
        val loaded = repo2.getWorkerById(id)
        db2.close()
        context.deleteDatabase(dbName)

        assertEquals("Subhash Ghosh", loaded?.fullName)
        assertEquals(700.0, loaded?.dailyWage ?: 0.0, 0.001)
    }
}
