package cz.czu.networkmonitor.monitoring

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import cz.czu.networkmonitor.data.local.MonitoringDatabase
import cz.czu.networkmonitor.data.local.MonitoringRepository
import kotlinx.coroutines.CancellationException

class MonitoringWorker(
    appContext: Context,
    workerParameters: WorkerParameters
) : CoroutineWorker(appContext, workerParameters) {

    override suspend fun doWork(): Result {
        val database = MonitoringDatabase.getInstance(applicationContext)
        val repository = MonitoringRepository(database)
        val runner = MonitoringRunner(
            dao = database.monitoringDao(),
            repository = repository,
            engine = MonitorEngine(applicationContext)
        )

        return try {
            runner.runDueChecks()
            Result.success()
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Log.e(TAG, "Scheduled monitoring run failed", exception)
            Result.retry()
        }
    }

    private companion object {
        const val TAG = "MonitoringWorker"
    }
}
