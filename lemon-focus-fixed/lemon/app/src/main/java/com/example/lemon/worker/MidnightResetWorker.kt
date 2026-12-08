package com.example.lemon.worker

import android.content.Context
import androidx.work.*
import com.example.lemon.data.repository.FocusRepository
import java.util.Calendar
import java.util.concurrent.TimeUnit

class MidnightResetWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // Calling getTodayUsageDirect() with today's date ensures the row exists
        // in Room for the new day; the daily counter is implicitly reset because
        // the new date key has no prior entry.
        FocusRepository(applicationContext).getTodayUsageDirect()
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "lemon_midnight_reset"

        fun schedule(context: Context) {
            val now = Calendar.getInstance()
            val midnight = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val delayMs = midnight.timeInMillis - now.timeInMillis

            val request = PeriodicWorkRequestBuilder<MidnightResetWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
