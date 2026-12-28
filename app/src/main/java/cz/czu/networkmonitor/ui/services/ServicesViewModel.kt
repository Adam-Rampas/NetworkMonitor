package cz.czu.networkmonitor.ui.services

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cz.czu.networkmonitor.data.local.MonitoringDatabase
import cz.czu.networkmonitor.data.local.MonitoringRepository
import cz.czu.networkmonitor.data.local.TargetWithChecks
import cz.czu.networkmonitor.monitoring.MonitorTargetType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class ServiceListItemUiModel(
    val id: Long,
    val name: String,
    val addresses: List<String>,
    val checkTypes: List<MonitorTargetType>,
    val hasEnabledChecks: Boolean
)

data class ServicesUiState(
    val isLoading: Boolean = true,
    val services: List<ServiceListItemUiModel> = emptyList(),
    val errorMessage: String? = null
)

class ServicesViewModel(
    repository: MonitoringRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ServicesUiState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeTargetsWithChecks()
                .catch { exception ->
                    _uiState.value = ServicesUiState(
                        isLoading = false,
                        errorMessage = exception.message ?: exception.javaClass.simpleName
                    )
                }
                .collect { targets ->
                    _uiState.value = ServicesUiState(
                        isLoading = false,
                        services = targets.map(::toUiModel)
                    )
                }
        }
    }

    private fun toUiModel(target: TargetWithChecks): ServiceListItemUiModel {
        val enabledChecks = target.checks.filter { it.enabled }
        val displayedChecks = enabledChecks.ifEmpty { target.checks }

        return ServiceListItemUiModel(
            id = target.target.id,
            name = target.target.name,
            addresses = displayedChecks.map { it.address }.distinct(),
            checkTypes = enabledChecks.map { it.type }.distinct(),
            hasEnabledChecks = enabledChecks.isNotEmpty()
        )
    }

    class Factory(context: Context) : ViewModelProvider.Factory {
        private val appContext = context.applicationContext

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (!modelClass.isAssignableFrom(ServicesViewModel::class.java)) {
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }

            val database = MonitoringDatabase.getInstance(appContext)
            return ServicesViewModel(
                MonitoringRepository(database)
            ) as T
        }
    }
}
