package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferences
import com.example.data.repository.ConstructionRepository

class AppContainer(application: Application) {
    val database: AppDatabase by lazy { AppDatabase.getInstance(application) }
    val preferences: AppPreferences by lazy { AppPreferences(application) }
    val repository: ConstructionRepository by lazy { ConstructionRepository(database) }
}

class DebdasApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
