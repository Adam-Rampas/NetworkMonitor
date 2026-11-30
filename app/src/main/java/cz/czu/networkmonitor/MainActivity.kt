package cz.czu.networkmonitor

import android.os.Bundle
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import cz.czu.networkmonitor.data.local.MonitorCheckEntity
import cz.czu.networkmonitor.data.local.MonitoringDatabase
import cz.czu.networkmonitor.data.local.MonitoringRepository
import cz.czu.networkmonitor.data.local.TargetEntity
import cz.czu.networkmonitor.monitoring.MonitorEngine
import cz.czu.networkmonitor.monitoring.MonitorResult
import cz.czu.networkmonitor.monitoring.MonitoringRunner
import cz.czu.networkmonitor.monitoring.MonitorTargetType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.net.URI
import java.net.URISyntaxException

class MainActivity : AppCompatActivity() {
    private lateinit var repository: MonitoringRepository
    private lateinit var runner: MonitoringRunner

    private lateinit var targetNameInput: EditText
    private lateinit var addressInput: EditText
    private lateinit var intervalInput: EditText
    private lateinit var httpCheck: CheckBox
    private lateinit var pingCheck: CheckBox
    private lateinit var dnsCheck: CheckBox
    private lateinit var saveTargetButton: Button
    private lateinit var runChecksButton: Button
    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val database = MonitoringDatabase.getInstance(applicationContext)
        val dao = database.monitoringDao()
        repository = MonitoringRepository(database)
        runner = MonitoringRunner(
            dao = dao,
            repository = repository,
            engine = MonitorEngine(applicationContext)
        )

        targetNameInput = findViewById(R.id.targetNameInput)
        addressInput = findViewById(R.id.addressInput)
        intervalInput = findViewById(R.id.intervalInput)
        httpCheck = findViewById(R.id.httpCheck)
        pingCheck = findViewById(R.id.pingCheck)
        dnsCheck = findViewById(R.id.dnsCheck)
        saveTargetButton = findViewById(R.id.saveTargetButton)
        runChecksButton = findViewById(R.id.runChecksButton)
        statusText = findViewById(R.id.statusText)

        intervalInput.setText(R.string.default_interval)
        saveTargetButton.setOnClickListener { saveTarget() }
        runChecksButton.setOnClickListener { runChecks() }
    }

    private fun saveTarget() {
        val name = targetNameInput.text.toString().trim()
        val address = addressInput.text.toString().trim()
        val intervalMinutes = intervalInput.text.toString().toIntOrNull()

        if (name.isBlank()) {
            statusText.setText(R.string.validation_name)
            return
        }
        if (address.isBlank()) {
            statusText.setText(R.string.validation_address)
            return
        }
        if (intervalMinutes == null || intervalMinutes <= 0) {
            statusText.setText(R.string.validation_interval)
            return
        }
        if (!httpCheck.isChecked && !pingCheck.isChecked && !dnsCheck.isChecked) {
            statusText.setText(R.string.validation_check_type)
            return
        }

        val uri = try {
            URI(address)
        } catch (_: URISyntaxException) {
            null
        }

        if (httpCheck.isChecked &&
            (uri == null ||
                uri.scheme?.lowercase() !in listOf("http", "https") ||
                uri.host.isNullOrBlank())
        ) {
            statusText.setText(R.string.validation_http_url)
            return
        }

        val host = uri?.host?.takeIf { it.isNotBlank() } ?: address
        if ((pingCheck.isChecked || dnsCheck.isChecked) &&
            (host.isBlank() || host.any { it.isWhitespace() || it.isISOControl() })
        ) {
            statusText.setText(R.string.validation_host)
            return
        }

        val checks = buildList {
            if (httpCheck.isChecked) {
                add(
                    MonitorCheckEntity(
                        targetId = 0,
                        type = MonitorTargetType.HTTP,
                        address = address
                    )
                )
            }
            if (pingCheck.isChecked) {
                add(
                    MonitorCheckEntity(
                        targetId = 0,
                        type = MonitorTargetType.PING,
                        address = host
                    )
                )
            }
            if (dnsCheck.isChecked) {
                add(
                    MonitorCheckEntity(
                        targetId = 0,
                        type = MonitorTargetType.DNS,
                        address = host
                    )
                )
            }
        }

        setBusy(true)
        statusText.text = ""
        lifecycleScope.launch {
            try {
                val targetId = repository.addTarget(
                    target = TargetEntity(
                        name = name,
                        intervalMinutes = intervalMinutes
                    ),
                    checks = checks
                )
                statusText.text = getString(R.string.target_saved, name, targetId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                statusText.text = getString(
                    R.string.operation_error,
                    e.message ?: e.javaClass.simpleName
                )
            } finally {
                setBusy(false)
            }
        }
    }

    private fun runChecks() {
        setBusy(true)
        statusText.text = ""
        lifecycleScope.launch {
            try {
                val results = runner.runEnabledChecks()
                statusText.text = if (results.isEmpty()) {
                    getString(R.string.no_enabled_checks)
                } else {
                    results.joinToString(separator = "\n\n") { formatResult(it) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                statusText.text = getString(
                    R.string.operation_error,
                    e.message ?: e.javaClass.simpleName
                )
            } finally {
                setBusy(false)
            }
        }
    }

    private fun formatResult(result: MonitorResult): String {
        val responseTime = result.responseTimeMs?.let {
            getString(R.string.response_time_value, it)
        } ?: getString(R.string.response_time_missing)

        return buildString {
            append(
                getString(
                    R.string.measurement_result,
                    result.target,
                    result.status,
                    responseTime,
                    result.networkPerimeter
                )
            )
            result.errorMessage?.let { append("\n$it") }
        }
    }

    private fun setBusy(busy: Boolean) {
        saveTargetButton.isEnabled = !busy
        runChecksButton.isEnabled = !busy
    }
}
