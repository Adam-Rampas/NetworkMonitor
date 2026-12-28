package cz.czu.networkmonitor.ui.history

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cz.czu.networkmonitor.R
import cz.czu.networkmonitor.data.local.MeasurementHistoryRecord
import cz.czu.networkmonitor.data.local.MonitoringDatabase
import cz.czu.networkmonitor.data.local.MonitoringRepository
import cz.czu.networkmonitor.data.local.TargetEntity
import cz.czu.networkmonitor.monitoring.MonitorStatus
import cz.czu.networkmonitor.monitoring.MonitorTargetType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

enum class HistoryPeriod(
    val durationMillis: Long,
    val labelResource: Int
) {
    LAST_24_HOURS(24 * 60 * 60 * 1000L, R.string.history_period_24_hours),
    LAST_7_DAYS(7 * 24 * 60 * 60 * 1000L, R.string.history_period_7_days),
    LAST_30_DAYS(30 * 24 * 60 * 60 * 1000L, R.string.history_period_30_days)
}

data class HistoryTargetUiModel(
    val id: Long,
    val name: String
)

data class HistoryPointUiModel(
    val elapsedHours: Float,
    val responseTimeMs: Float?,
    val status: MonitorStatus?
)

data class HistorySeriesUiModel(
    val targetId: Long,
    val targetName: String,
    val points: List<HistoryPointUiModel>
)

data class HistorySectionUiModel(
    val type: MonitorTargetType,
    val series: List<HistorySeriesUiModel>
)

data class HistoryUiState(
    val isLoading: Boolean = true,
    val targets: List<HistoryTargetUiModel> = emptyList(),
    val selectedTargetId: Long? = null,
    val period: HistoryPeriod = HistoryPeriod.LAST_24_HOURS,
    val sections: List<HistorySectionUiModel> = emptyList(),
    val errorMessage: String? = null
)

private data class TargetOptionsState(
    val isLoading: Boolean = true,
    val targets: List<HistoryTargetUiModel> = emptyList(),
    val errorMessage: String? = null
)

private data class HistorySelection(
    val options: TargetOptionsState,
    val selectedTargetId: Long?,
    val period: HistoryPeriod
)

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(
    private val repository: MonitoringRepository
) : ViewModel() {

    private val selectedTargetId = MutableStateFlow<Long?>(null)
    private val selectedPeriod = MutableStateFlow(HistoryPeriod.LAST_24_HOURS)

    private val targetOptions = repository.observeTargets()
        .map { targets ->
            TargetOptionsState(
                isLoading = false,
                targets = targets.map { it.toHistoryTarget() }
            )
        }
        .onStart {
            emit(TargetOptionsState())
        }
        .catch { exception ->
            emit(
                TargetOptionsState(
                    isLoading = false,
                    errorMessage = exception.message ?: exception.javaClass.simpleName
                )
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TargetOptionsState()
        )

    val uiState = combine(
        targetOptions,
        selectedTargetId,
        selectedPeriod
    ) { options, targetId, period ->
        HistorySelection(options, targetId, period)
    }.flatMapLatest { selection ->
        val options = selection.options
        when {
            options.isLoading -> flowOf(
                HistoryUiState(period = selection.period)
            )

            options.errorMessage != null -> flowOf(
                HistoryUiState(
                    isLoading = false,
                    period = selection.period,
                    errorMessage = options.errorMessage
                )
            )

            options.targets.isEmpty() -> flowOf(
                HistoryUiState(
                    isLoading = false,
                    period = selection.period
                )
            )

            else -> {
                val target = options.targets.firstOrNull {
                    it.id == selection.selectedTargetId
                } ?: options.targets.first()
                val fromTimestamp =
                    System.currentTimeMillis() - selection.period.durationMillis

                repository.observeMeasurementHistoryForTargetSince(
                    targetId = target.id,
                    fromTimestamp = fromTimestamp
                )
                    .map { records ->
                        HistoryUiState(
                            isLoading = false,
                            targets = options.targets,
                            selectedTargetId = target.id,
                            period = selection.period,
                            sections = createSections(records, target, fromTimestamp, selection.period)
                        )
                    }
                    .onStart {
                        emit(
                            HistoryUiState(
                                targets = options.targets,
                                selectedTargetId = target.id,
                                period = selection.period
                            )
                        )
                    }
                    .catch { exception ->
                        emit(
                            HistoryUiState(
                                isLoading = false,
                                targets = options.targets,
                                selectedTargetId = target.id,
                                period = selection.period,
                                errorMessage = exception.message
                                    ?: exception.javaClass.simpleName
                            )
                        )
                    }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState()
    )

    fun selectTarget(targetId: Long) {
        selectedTargetId.value = targetId
    }

    fun selectPeriod(period: HistoryPeriod) {
        selectedPeriod.value = period
    }

    private fun createSections(
        records: List<MeasurementHistoryRecord>,
        target: HistoryTargetUiModel,
        fromTimestamp: Long,
        period: HistoryPeriod
    ): List<HistorySectionUiModel> =
        listOf(
            MonitorTargetType.DNS,
            MonitorTargetType.HTTP,
            MonitorTargetType.PING
        ).map { type ->
            val typeRecords = records.filter { it.measurement.type == type }
            val series = if (typeRecords.isEmpty()) {
                emptyList()
            } else {
                val pointsByBucket = typeRecords.groupBy { record ->
                    ((record.measurement.timestamp - fromTimestamp)
                        .coerceAtLeast(0L) * MAX_BUCKETS / period.durationMillis)
                        .coerceIn(0L, MAX_BUCKETS - 1L)
                        .toInt()
                }

                listOf(
                    HistorySeriesUiModel(
                        targetId = target.id,
                        targetName = target.name,
                        points = (0 until MAX_BUCKETS.toInt()).map { bucket ->
                            val bucketRecords = pointsByBucket[bucket].orEmpty()
                            val responseTimes = bucketRecords.mapNotNull {
                                it.measurement.responseTimeMs
                            }
                            HistoryPointUiModel(
                                elapsedHours = (
                                    bucket.toLong() * period.durationMillis /
                                        MAX_BUCKETS / MILLIS_PER_HOUR
                                    ).toFloat(),
                                responseTimeMs = responseTimes
                                    .takeIf { it.isNotEmpty() }
                                    ?.average()
                                    ?.toFloat(),
                                status = bucketRecords
                                    .map { it.measurement.status }
                                    .worstStatusOrNull()
                            )
                        }
                    )
                )
            }

            HistorySectionUiModel(type = type, series = series)
        }

    private fun List<MonitorStatus>.worstStatusOrNull(): MonitorStatus? = when {
        isEmpty() -> null
        any { it == MonitorStatus.UNAVAILABLE } -> MonitorStatus.UNAVAILABLE
        any { it == MonitorStatus.ERROR } -> MonitorStatus.ERROR
        else -> MonitorStatus.AVAILABLE
    }

    private fun TargetEntity.toHistoryTarget() =
        HistoryTargetUiModel(id = id, name = name)

    class Factory(context: Context) : ViewModelProvider.Factory {
        private val appContext = context.applicationContext

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (!modelClass.isAssignableFrom(HistoryViewModel::class.java)) {
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }

            return HistoryViewModel(
                MonitoringRepository(MonitoringDatabase.getInstance(appContext))
            ) as T
        }
    }

    private companion object {
        const val MAX_BUCKETS = 96L
        const val MILLIS_PER_HOUR = 60 * 60 * 1000L
    }
}
