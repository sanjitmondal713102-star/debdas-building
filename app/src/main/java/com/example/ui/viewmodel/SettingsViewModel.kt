package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.model.AppLanguage
import com.example.data.model.CompanySettings
import com.example.data.repository.ConstructionRepository
import com.example.data.security.PinSecurity
import com.example.util.BackupManager
import com.example.util.ParsedBackupData
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.InputStream
import java.io.OutputStream

class SettingsViewModel(
    private val repository: ConstructionRepository,
    private val preferences: AppPreferences
) : ViewModel() {

    val companySettings: StateFlow<CompanySettings> = preferences.companySettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CompanySettings())

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferences.setLanguage(language)
        }
    }

    fun updateCompanyProfile(
        companyName: String,
        companyAddress: String,
        defaultDailyWage: Double,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                preferences.updateCompanyProfile(companyName, companyAddress, defaultDailyWage)
            }.onSuccess { onResult(Result.success(Unit)) }
                .onFailure { onResult(Result.failure(it)) }
        }
    }

    fun changePin(
        currentPin: String,
        newPin: String,
        confirmPin: String,
        onResult: (PinErrorType) -> Unit
    ) {
        viewModelScope.launch {
            if (!PinSecurity.isValidPinFormat(newPin)) {
                onResult(PinErrorType.INVALID_FORMAT)
                return@launch
            }
            if (newPin != confirmPin) {
                onResult(PinErrorType.MISMATCH)
                return@launch
            }
            if (!preferences.verifyPin(currentPin)) {
                onResult(PinErrorType.WRONG_CURRENT_PIN)
                return@launch
            }
            preferences.saveNewPin(newPin)
            onResult(PinErrorType.NONE)
        }
    }

    suspend fun exportBackupJson(outputStream: OutputStream) {
        val workers = repository.getAllWorkersOnce()
        val attendance = repository.getAllAttendanceOnce()
        val payments = repository.getAllPaymentsOnce()
        val overtime = repository.getAllOvertimeOnce()
        val settings = preferences.getCompanySettingsOnce()
        val json = BackupManager.serializeBackupJson(workers, attendance, payments, overtime, settings)
        outputStream.write(json.toByteArray(Charsets.UTF_8))
        outputStream.flush()
    }

    suspend fun parseBackup(jsonText: String): ParsedBackupData =
        BackupManager.parseBackupJson(jsonText)

    suspend fun applyRestoredBackup(data: ParsedBackupData) {
        repository.restoreAllDataAtomically(
            workers = data.workers,
            attendance = data.attendance,
            payments = data.payments,
            overtime = data.overtime
        )
        val current = preferences.getCompanySettingsOnce()
        val name = data.companyName?.takeIf { it.isNotBlank() } ?: current.companyName
        val address = data.companyAddress?.takeIf { it.isNotBlank() } ?: current.companyAddress
        val wage = data.defaultDailyWage?.takeIf { it > 0.0 } ?: current.defaultDailyWage
        preferences.updateCompanyProfile(name, address, wage)
    }

    suspend fun exportWorkersCsv(outputStream: OutputStream) {
        val workers = repository.getAllWorkersOnce()
        BackupManager.writeWorkersCsv(outputStream, workers)
    }

    suspend fun importWorkersFromCsv(inputStream: InputStream): Pair<Int, Int> {
        val settings = preferences.getCompanySettingsOnce()
        val (workers, result) = BackupManager.parseWorkersCsv(inputStream, settings.defaultDailyWage)
        val inserted = repository.importWorkersAtomically(workers)
        return inserted to (workers.size - inserted + result.skippedCount)
    }

    companion object {
        fun factory(repository: ConstructionRepository, preferences: AppPreferences) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    SettingsViewModel(repository, preferences) as T
            }
    }
}
