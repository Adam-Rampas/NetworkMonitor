package cz.czu.networkmonitor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.czu.networkmonitor.ui.services.AddServiceEvent
import cz.czu.networkmonitor.ui.services.AddServiceScreen
import cz.czu.networkmonitor.ui.services.AddServiceViewModel
import cz.czu.networkmonitor.ui.services.ServiceDetailScreen
import cz.czu.networkmonitor.ui.services.ServiceDetailViewModel
import cz.czu.networkmonitor.ui.services.ServicesScreen
import cz.czu.networkmonitor.ui.services.ServicesViewModel
import cz.czu.networkmonitor.ui.history.HistoryScreen
import cz.czu.networkmonitor.ui.history.HistoryViewModel
import cz.czu.networkmonitor.monitoring.MonitoringWorkScheduler
import kotlinx.coroutines.flow.collect

private data class MainTab(
    val label: Int,
    val icon: Int
)

@Composable
fun NetworkMonitorApp(
    servicesViewModel: ServicesViewModel,
    addServiceViewModel: AddServiceViewModel,
    historyViewModel: HistoryViewModel,
    detailViewModelFor: (Long) -> ServiceDetailViewModel
) {
    val servicesState by servicesViewModel.uiState.collectAsStateWithLifecycle()
    val addServiceState by addServiceViewModel.uiState.collectAsStateWithLifecycle()
    val historyState by historyViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val tabs = listOf(
        MainTab(R.string.nav_overview, R.drawable.ic_home),
        MainTab(R.string.nav_services, R.drawable.ic_list),
        MainTab(R.string.nav_history, R.drawable.ic_history),
        MainTab(R.string.nav_settings, R.drawable.ic_settings)
    )

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedTargetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var addingService by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(addServiceViewModel) {
        addServiceViewModel.events.collect { event ->
            when (event) {
                is AddServiceEvent.Saved -> {
                    addingService = false
                    selectedTargetId = null
                    selectedTab = 1
                    MonitoringWorkScheduler.enqueueDueChecks(context)
                    snackbarHostState.showSnackbar(
                        context.getString(R.string.target_saved, event.name, event.id)
                    )
                }
            }
        }
    }

    BackHandler(enabled = addingService || selectedTargetId != null) {
        if (addingService) {
            addingService = false
        } else {
            selectedTargetId = null
            selectedTab = 1
        }
    }

    MaterialTheme {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                NavigationBar {
                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = selectedTab == index &&
                                !addingService && selectedTargetId == null,
                            onClick = {
                                selectedTab = index
                                addingService = false
                                selectedTargetId = null
                            },
                            icon = {
                                Icon(
                                    painter = painterResource(tab.icon),
                                    contentDescription = stringResource(tab.label)
                                )
                            },
                            label = { Text(stringResource(tab.label)) }
                        )
                    }
                }
            },
            containerColor = Color.White
        ) { contentPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
            ) {
                when {
                    addingService -> AddServiceScreen(
                        state = addServiceState,
                        onBack = { addingService = false },
                        onNameChanged = addServiceViewModel::onNameChanged,
                        onAddressChanged = addServiceViewModel::onAddressChanged,
                        onIntervalChanged = addServiceViewModel::onIntervalChanged,
                        onHttpChanged = addServiceViewModel::onHttpEnabledChanged,
                        onPingChanged = addServiceViewModel::onPingEnabledChanged,
                        onDnsChanged = addServiceViewModel::onDnsEnabledChanged,
                        onSave = addServiceViewModel::save
                    )

                    selectedTargetId != null -> {
                        val detailViewModel = remember(selectedTargetId) {
                            detailViewModelFor(requireNotNull(selectedTargetId))
                        }
                        val detailState by detailViewModel.uiState.collectAsStateWithLifecycle()
                        ServiceDetailScreen(
                            state = detailState,
                            onBack = {
                                selectedTargetId = null
                                selectedTab = 1
                            },
                            onRunChecks = detailViewModel::runChecks
                        )
                    }

                    selectedTab == 1 -> ServicesScreen(
                        state = servicesState,
                        onServiceClick = { selectedTargetId = it },
                        onAddServiceClick = { addingService = true }
                    )

                    selectedTab == 2 -> HistoryScreen(
                        state = historyState,
                        onTargetSelected = historyViewModel::selectTarget,
                        onPeriodSelected = historyViewModel::selectPeriod
                    )

                    else -> Text(
                        text = stringResource(
                            R.string.screen_placeholder,
                            stringResource(tabs[selectedTab].label)
                        ),
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        }
    }
}
