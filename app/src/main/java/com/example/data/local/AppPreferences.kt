package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.CompanySettings
import com.example.data.security.PinSecurity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "debdas_settings"
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val PIN_HASH = stringPreferencesKey("admin_pin_hash")
        val PIN_SALT = stringPreferencesKey("admin_pin_salt")
        val LANGUAGE = stringPreferencesKey("app_language")
        val COMPANY_NAME = stringPreferencesKey("company_name")
        val COMPANY_ADDRESS = stringPreferencesKey("company_address")
        val DEFAULT_DAILY_WAGE = doublePreferencesKey("default_daily_wage")
    }

    val isPinConfigured: Flow<Boolean> = context.appDataStore.data.map { prefs ->
        !prefs[Keys.PIN_HASH].isNullOrBlank() && !prefs[Keys.PIN_SALT].isNullOrBlank()
    }

    val companySettings: Flow<CompanySettings> = context.appDataStore.data.map { prefs ->
        CompanySettings(
            companyName = prefs[Keys.COMPANY_NAME]?.takeIf { it.isNotBlank() }
                ?: CompanySettings.DEFAULT_COMPANY_NAME,
            companyAddress = prefs[Keys.COMPANY_ADDRESS]?.takeIf { it.isNotBlank() }
                ?: "West Bengal, India",
            currencySymbol = "₹",
            defaultDailyWage = prefs[Keys.DEFAULT_DAILY_WAGE]?.takeIf { it > 0.0 } ?: 600.0,
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE])
        )
    }

    val languageFlow: Flow<AppLanguage> = context.appDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[Keys.LANGUAGE])
    }

    suspend fun saveNewPin(pin: String) {
        val hashed = PinSecurity.hashPin(pin)
        context.appDataStore.edit { prefs ->
            prefs[Keys.PIN_HASH] = hashed.hashBase64
            prefs[Keys.PIN_SALT] = hashed.saltBase64
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val prefs = context.appDataStore.data.first()
        val hash = prefs[Keys.PIN_HASH] ?: return false
        val salt = prefs[Keys.PIN_SALT] ?: return false
        return PinSecurity.verifyPin(pin, hash, salt)
    }

    suspend fun hasPin(): Boolean {
        val prefs = context.appDataStore.data.first()
        return !prefs[Keys.PIN_HASH].isNullOrBlank() && !prefs[Keys.PIN_SALT].isNullOrBlank()
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.appDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    suspend fun updateCompanyProfile(
        companyName: String,
        companyAddress: String,
        defaultDailyWage: Double
    ) {
        require(companyName.isNotBlank()) { "Company name cannot be empty" }
        require(defaultDailyWage > 0.0) { "Default daily wage must be positive" }
        context.appDataStore.edit { prefs ->
            prefs[Keys.COMPANY_NAME] = companyName.trim()
            prefs[Keys.COMPANY_ADDRESS] = companyAddress.trim()
            prefs[Keys.DEFAULT_DAILY_WAGE] = defaultDailyWage
        }
    }

    suspend fun getCompanySettingsOnce(): CompanySettings = companySettings.first()
}
