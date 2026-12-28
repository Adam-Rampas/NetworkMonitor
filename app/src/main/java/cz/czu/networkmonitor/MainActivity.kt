package cz.czu.networkmonitor

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import cz.czu.networkmonitor.ui.services.AddServiceViewModel
import cz.czu.networkmonitor.ui.history.HistoryViewModel
import cz.czu.networkmonitor.ui.services.ServiceDetailViewModel
import cz.czu.networkmonitor.ui.services.ServicesViewModel

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val servicesViewModel = ViewModelProvider(
            this,
            ServicesViewModel.Factory(applicationContext)
        )[ServicesViewModel::class.java]
        val addServiceViewModel = ViewModelProvider(
            this,
            AddServiceViewModel.Factory(applicationContext)
        )[AddServiceViewModel::class.java]
        val historyViewModel = ViewModelProvider(
            this,
            HistoryViewModel.Factory(applicationContext)
        )[HistoryViewModel::class.java]

        setContent {
            NetworkMonitorApp(
                servicesViewModel = servicesViewModel,
                addServiceViewModel = addServiceViewModel,
                historyViewModel = historyViewModel,
                detailViewModelFor = { targetId ->
                    ViewModelProvider(
                        this,
                        ServiceDetailViewModel.Factory(applicationContext, targetId)
                    ).get(
                        "service_detail_$targetId",
                        ServiceDetailViewModel::class.java
                    )
                }
            )
        }
    }
}
