package com.example

import android.app.Application
import com.example.data.local.DashmeDatabase
import com.example.data.preferences.AppPreferences
import com.example.data.repository.DashmeRepository
import com.example.notifications.AppointmentReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DashmeApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: DashmeDatabase by lazy { DashmeDatabase.getInstance(this) }
    val repository: DashmeRepository by lazy { DashmeRepository(database) }
    val preferences: AppPreferences by lazy { AppPreferences(this) }

    override fun onCreate() {
        super.onCreate()
        AppointmentReminderScheduler.ensureChannel(this)
        appScope.launch {
            repository.ensureSeeded()
        }
    }
}
