package cz.czu.networkmonitor.ui.services

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cz.czu.networkmonitor.data.local.MeasurementEntity
import cz.czu.networkmonitor.data.local.MonitorCheckEntity
import cz.czu.networkmonitor.data.local.MonitoringDatabase
import cz.czu.networkmonitor.data.local.MonitoringRepository
import cz.czu.networkmonitor.data.local.TargetWithChecks
import cz.czu.networkmonitor.monitoring.MonitorEngine
import cz.czu.networkmonitor.monitoring.MonitorStatus
import cz.czu.networkmonitor.monitoring.MonitorTargetType
import cz.czu.networkmonitor.monitoring.MonitoringRunner
import cz.czu.networkmonitor.monitoring.NetworkPerimeter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ServiceDetailOverallStatus {
    UNKNOWN,
    AVAILABLE,
    UNAVAILABLE,
    PARTIAL,
    ERROR
}

enum class ServiceDetailRunStatus {
    IDLE,
    RUNNING,
    COMPLETED,
    NO_CHECKS,
    FAILED
}

data class ServiceCheckUiModel(
    val id: Long,
    val type: MonitorTargetType,
    val address: String,
    val enabled: Boolean,
    val status: MonitorStatus?,
    val responseTimeMs: Double?,
    val errorMessage: String?
)

data class ServiceDetailUiState(
    val isLoading: Boolean = true,
    val serviceName: String? = null,
    val overallStatus: ServiceDetailOverallStatus = ServiceDetailOverallStatus.UNKNOWN,
    val lastCheckTimestamp: Long? = null,
    val perimeter: NetworkPerimeter? = null,
    val checks: List<ServiceCheckUiModel> = emptyList(),
    val runStatus: ServiceDetailRunStatus = ServiceDetailRunStatus.IDLE,
    val completedChecks: Int = 0,
    val runError: String? = null,
    val loadingError: String? = null
)

class ServiceDetailViewModel(
    private val targetId: Long,
    private val repository: MonitoringRepository,
    private val runner: MonitoringRunner
) : ViewModel() {

    private val runStatus = MutableStateFlow(ServiceDetailRunStatus.IDLE)
    private val completedChecks = MutableStateFlow(0)
    private val runError = MutableStateFlow<String?>(null)

    private val serviceState = combine(
        repository.observeTargetWithChecks(targetId),
        repository.observeLatestMeasurementsForTarget(targetId)
    ) { target, measurements ->
        createUiState(target, measurements.associateBy { it.monitorCheckId })
    }.catch { exception ->
        emit(
            ServiceDetailUiState(
                isLoading = false,
                loadingError = exception.message ?: exception.javaClass.simpleName
            )
        )
    }

    val uiState = combine(
        serviceState,
        runStatus,
        completedChecks,
        runError
    ) { service, status, count, error ->
        service.copy(
            runStatus = status,
            completedChecks = count,
            runError = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ServiceDetailUiState()
    )

    fun runChecks() {
        if (runStatus.value == ServiceDetailRunStatus.RUNNING) return

        viewModelScope.launch {
            runStatus.value = ServiceDetailRunStatus.RUNNING
            completedChecks.value = 0
            runError.value = null

            try {
                val results = runner.runChecksForTarget(targetId)
                completedChecks.value = results.size
                runStatus.value = if (results.isEmpty()) {
                    ServiceDetailRunStatus.NO_CHECKS
                } else {
                    ServiceDetailRunStatus.COMPLETED
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                runError.value = exception.message ?: exception.javaClass.simpleName
                runStatus.value = ServiceDetailRunStatus.FAILED
            }
        }
    }

    private fun createUiState(
        target: TargetWithChecks?,
        latestMeasurements: Map<Long, MeasurementEntity>
    ): ServiceDetailUiState {
        if (target == null) {
            return ServiceDetailUiState(isLoading = false)
        }

        val checks = target.checks.map { check ->
            check.toUiModel(latestMeasurements[check.id])
        }
        val enabledChecks = checks.filter { it.enabled }
        val measuredChecks = enabledChecks.filter { it.status != null }
        val overallStatus = when {
            enabledChecks.isEmpty() || measuredChecks.isEmpty() ->
                ServiceDetailOverallStatus.UNKNOWN
            measuredChecks.size < enabledChecks.size ->
                ServiceDetailOverallStatus.PARTIAL
            measuredChecks.all { it.status == MonitorStatus.AVAILABLE } ->
                ServiceDetailOverallStatus.AVAILABLE
            measuredChecks.any { it.status == MonitorStatus.AVAILABLE } ->
                ServiceDetailOverallStatus.PARTIAL
            measuredChecks.any { it.status == MonitorStatus.UNAVAILABLE } ->
                ServiceDetailOverallStatus.UNAVAILABLE
            else -> ServiceDetailOverallStatus.ERROR
        }
        val latestMeasurement = measuredChecks
            .mapNotNull { check -> latestMeasurements[check.id] }
            .maxWithOrNull(compareBy<MeasurementEntity> { it.timestamp }.thenBy { it.id })

        return ServiceDetailUiState(
            isLoading = false,
            serviceName = target.target.name,
            overallStatus = overallStatus,
            lastCheckTimestamp = latestMeasurement?.timestamp,
            perimeter = latestMeasurement?.networkPerimeter,
            checks = checks
        )
    }

    private fun MonitorCheckEntity.toUiModel(
        measurement: MeasurementEntity?
    ) = ServiceCheckUiModel(
        id = id,
        type = type,
        address = address,
        enabled = enabled,
        status = measurement?.status,
        responseTimeMs = measurement?.responseTimeMs,
        errorMessage = measurement?.errorMessage
    )

    class Factory(
        context: Context,
        private val targetId: Long
    ) : ViewModelProvider.Factory {
        private val appContext = context.applicationContext

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (!modelClass.isAssignableFrom(ServiceDetailViewModel::class.java)) {
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }

            val database = MonitoringDatabase.getInstance(appContext)
            val repository = MonitoringRepository(database)
            return ServiceDetailViewModel(
                targetId = targetId,
                repository = repository,
                runner = MonitoringRunner(
                    dao = database.monitoringDao(),
                    repository = repository,
                    engine = MonitorEngine(appContext)
                )
            ) as T
        }
    }
}
