package com.example.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.SonarDorApp

class GoldPriceCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as SonarDorApp
        val outcome = app.container.goldRepository.syncLivePrices(triggerNotifications = true)
        return if (outcome.isSuccess) {
            Result.success()
        } else {
            Result.retry()
        }
    }
}
