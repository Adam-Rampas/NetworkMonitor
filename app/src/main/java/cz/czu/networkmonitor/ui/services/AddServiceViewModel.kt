package cz.czu.networkmonitor.ui.services

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cz.czu.networkmonitor.R
import cz.czu.networkmonitor.data.local.MonitorCheckEntity
import cz.czu.networkmonitor.data.local.MonitoringDatabase
import cz.czu.networkmonitor.data.local.MonitoringRepository
import cz.czu.networkmonitor.data.local.TargetEntity
import cz.czu.networkmonitor.monitoring.MonitorTargetType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

data class AddServiceUiState(
    val name: String = "",
    val address: String = "",
    val interval: String = "15 minut",
    val httpEnabled: Boolean = false,
    val pingEnabled: Boolean = false,
    val dnsEnabled: Boolean = false,
    val nameError: Int? = null,
    val addressError: Int? = null,
    val intervalError: Int? = null,
    val checksError: Int? = null,
    val saveError: String? = null,
    val isSaving: Boolean = false
)

sealed interface AddServiceEvent {
    data class Saved(val name: String, val id: Long) : AddServiceEvent
}

class AddServiceViewModel(
    private val repository: MonitoringRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddServiceUiState())
    val uiState = _uiState.asStateFlow()

    private val eventChannel = Channel<AddServiceEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    fun onNameChanged(value: String) {
        _uiState.value = _uiState.value.copy(
            name = value,
            nameError = null,
            saveError = null
        )
    }

    fun onAddressChanged(value: String) {
        _uiState.value = _uiState.value.copy(
            address = value,
            addressError = null,
            saveError = null
        )
    }

    fun onIntervalChanged(value: String) {
        _uiState.value = _uiState.value.copy(
            interval = value,
            intervalError = null,
            saveError = null
        )
    }

    fun onHttpEnabledChanged(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(
            httpEnabled = enabled,
            checksError = null,
            saveError = null
        )
    }

    fun onPingEnabledChanged(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(
            pingEnabled = enabled,
            checksError = null,
            saveError = null
        )
    }

    fun onDnsEnabledChanged(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(
            dnsEnabled = enabled,
            checksError = null,
            saveError = null
        )
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving) return

        val name = state.name.trim()
        val address = state.address.trim()
        val intervalMinutes = state.interval.filter(Char::isDigit).toIntOrNull()
        val hasChecks = state.httpEnabled || state.pingEnabled || state.dnsEnabled

        val nameError = if (name.isEmpty()) {
            R.string.validation_name
        } else {
            null
        }
        val addressError = if (address.isEmpty()) {
            R.string.validation_address
        } else {
            null
        }
        val intervalError = if (intervalMinutes == null || intervalMinutes <= 0) {
            R.string.validation_interval
        } else {
            null
        }
        val checksError = if (!hasChecks) R.string.validation_check_type else null

        if (nameError != null || addressError != null ||
            intervalError != null || checksError != null
        ) {
            _uiState.value = state.copy(
                nameError = nameError,
                addressError = addressError,
                intervalError = intervalError,
                checksError = checksError,
                saveError = null
            )
            return
        }

        val hasHttpScheme = address.startsWith("http://", ignoreCase = true) ||
            address.startsWith("https://", ignoreCase = true)
        if (address.contains("://") && !hasHttpScheme) {
            _uiState.value = state.copy(
                addressError = R.string.validation_host
            )
            return
        }

        val webAddress = if (hasHttpScheme) address else "https://$address"
        val host = Uri.parse(webAddress).host?.takeIf(String::isNotEmpty)
        if (host == null) {
            _uiState.value = state.copy(
                addressError = R.string.validation_host
            )
            return
        }

        val checks = buildList {
            if (state.httpEnabled) {
                add(
                    MonitorCheckEntity(
                        targetId = 0,
                        type = MonitorTargetType.HTTP,
                        address = webAddress
                    )
                )
            }
            if (state.pingEnabled) {
                add(
                    MonitorCheckEntity(
                        targetId = 0,
                        type = MonitorTargetType.PING,
                        address = host
                    )
                )
            }
            if (state.dnsEnabled) {
                add(
                    MonitorCheckEntity(
                        targetId = 0,
                        type = MonitorTargetType.DNS,
                        address = host
                    )
                )
            }
        }

        _uiState.value = state.copy(
            nameError = null,
            addressError = null,
            intervalError = null,
            checksError = null,
            saveError = null,
            isSaving = true
        )

        viewModelScope.launch {
            try {
                val targetId = repository.addTarget(
                    target = TargetEntity(
                        name = name,
                        intervalMinutes = requireNotNull(intervalMinutes)
                    ),
                    checks = checks
                )
                _uiState.value = AddServiceUiState()
                eventChannel.send(AddServiceEvent.Saved(name, targetId))
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: IllegalArgumentException) {
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    saveError = exception.message ?: exception.javaClass.simpleName
                )
            } catch (exception: android.database.SQLException) {
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    saveError = exception.message ?: exception.javaClass.simpleName
                )
            }
        }
    }

    class Factory(context: Context) : ViewModelProvider.Factory {
        private val appContext = context.applicationContext

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (!modelClass.isAssignableFrom(AddServiceViewModel::class.java)) {
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }

            val database = MonitoringDatabase.getInstance(appContext)
            return AddServiceViewModel(
                MonitoringRepository(database)
            ) as T
        }
    }
}
