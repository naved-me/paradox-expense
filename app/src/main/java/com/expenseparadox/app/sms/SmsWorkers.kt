package com.expenseparadox.app.sms

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.expenseparadox.app.data.TransactionRepository
import com.expenseparadox.app.widget.BudgetWidgetUpdater
import java.util.concurrent.TimeUnit

class SmsProcessWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val address = inputData.getString(KEY_ADDRESS).orEmpty()
        val body = inputData.getString(KEY_BODY).orEmpty()
        val timestamp = inputData.getLong(KEY_TIMESTAMP, System.currentTimeMillis())
        if (body.isBlank()) return Result.success()

        val repo = TransactionRepository(applicationContext)
        repo.ingestSingleSms(address, body, timestamp)
        return Result.success()
    }

    companion object {
        const val KEY_ADDRESS = "address"
        const val KEY_BODY = "body"
        const val KEY_TIMESTAMP = "timestamp"
    }
}

class WidgetRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        BudgetWidgetUpdater.refresh(applicationContext)
        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "periodic_budget_widget_refresh"

        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(6, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
