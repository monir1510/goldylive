package com.example

import androidx.glance.appwidget.updateAll
import com.example.widget.GoldyLiveWidget
import android.app.Application
import android.util.Log
import androidx.work.Configuration
import com.example.data.local.SonarDorDatabase
import com.example.data.preferences.AlertPreferencesRepository
import com.example.data.remote.BajusPriceFetcher
import com.example.data.repository.GoldRepository
import com.example.notifications.GoldNotificationHelper
import com.example.worker.WorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    private val database = SonarDorDatabase.getInstance(application)
    private val fetcher = BajusPriceFetcher()
    private val preferencesRepository = AlertPreferencesRepository(application)
    val notificationHelper = GoldNotificationHelper(application)

    val goldRepository = GoldRepository(
        dao = database.goldDao(),
        fetcher = fetcher,
        preferencesRepository = preferencesRepository,
        notificationHelper = notificationHelper,
        onPricesChanged = { GoldyLiveWidget().updateAll(application) }
    )
}

class SonarDorApp : Application(), Configuration.Provider {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(Log.INFO)
            .build()

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notificationHelper.createNotificationChannels()

        appScope.launch {
            runCatching {
                val prefs = AlertPreferencesRepository(this@SonarDorApp).getOnce()
                WorkScheduler.schedulePeriodicMonitor(this@SonarDorApp, prefs.checkIntervalMinutes)
            }
        }
    }
}
