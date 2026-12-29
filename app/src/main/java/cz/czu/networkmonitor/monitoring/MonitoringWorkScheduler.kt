package cz.czu.networkmonitor.monitoring

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object MonitoringWorkScheduler {
    private const val PERIODIC_WORK_NAME = "periodic_network_monitoring"
    private const val IMMEDIATE_WORK_NAME = "due_network_monitoring"
    private const val MINIMUM_PERIOD_MINUTES = 15L

    fun schedule(context: Context) {
        val periodicWork = PeriodicWorkRequestBuilder<MonitoringWorker>(
            MINIMUM_PERIOD_MINUTES,
            TimeUnit.MINUTES
        ).addTag(PERIODIC_WORK_NAME)
            .build()

        WorkManager.getInstance(context.applicationContext)
            .enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                periodicWork
            )
    }

    fun enqueueDueChecks(context: Context) {
        val immediateWork = OneTimeWorkRequestBuilder<MonitoringWorker>()
            .addTag(IMMEDIATE_WORK_NAME)
            .build()

        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                immediateWork
            )
    }
}
