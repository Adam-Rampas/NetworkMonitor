package cz.czu.networkmonitor

import android.os.Bundle
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import cz.czu.networkmonitor.monitoring.DnsChecker
import cz.czu.networkmonitor.monitoring.HttpChecker
import cz.czu.networkmonitor.monitoring.MonitorEngine
import cz.czu.networkmonitor.monitoring.MonitorTarget
import cz.czu.networkmonitor.monitoring.MonitorTargetType
import cz.czu.networkmonitor.monitoring.NetworkPerimeterDetector
import cz.czu.networkmonitor.monitoring.PingChecker
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        lifecycleScope.launch {

            val engine = MonitorEngine(this@MainActivity)

            val pingTarget = MonitorTarget(
                id = 1L,
                address = "127.0.0.1",
                type = MonitorTargetType.PING
            )

            val httpTarget = MonitorTarget(
                id = 2L,
                address = "https://www.google.com",
                type = MonitorTargetType.HTTP
            )

            val dnsTarget = MonitorTarget(
                id = 3L,
                address = "www.google.com",
                type = MonitorTargetType.DNS
            )

            val pingResult = engine.check(pingTarget)
            val httpResult = engine.check(httpTarget)
            val dnsResult = engine.check(dnsTarget)

            Log.d(
                "PING_TEST",
                "Stav: ${pingResult.status}, " +
                        "odezva: ${pingResult.responseTimeMs} ms, " +
                        "perimetr: ${pingResult.networkPerimeter}, " +
                        "chyba: ${pingResult.errorMessage}"
            )

            Log.d(
                "HTTP_TEST",
                "Stav: ${httpResult.status}, " +
                        "odezva: ${httpResult.responseTimeMs} ms, " +
                        "perimetr: ${httpResult.networkPerimeter}, " +
                        "chyba: ${httpResult.errorMessage}"
            )

            Log.d(
                "DNS_TEST",
                "Stav: ${dnsResult.status}, " +
                        "odezva: ${dnsResult.responseTimeMs} ms, " +
                        "perimetr: ${dnsResult.networkPerimeter}, " +
                        "chyba: ${dnsResult.errorMessage}"
            )
        }
    }
}