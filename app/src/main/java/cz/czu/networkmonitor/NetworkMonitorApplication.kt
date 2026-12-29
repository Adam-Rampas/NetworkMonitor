package cz.czu.networkmonitor

import android.app.Application
import cz.czu.networkmonitor.monitoring.MonitoringWorkScheduler

class NetworkMonitorApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        MonitoringWorkScheduler.schedule(this)
        MonitoringWorkScheduler.enqueueDueChecks(this)
    }
}
