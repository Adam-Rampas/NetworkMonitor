package cz.czu.networkmonitor.ui.services

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.czu.networkmonitor.R
import cz.czu.networkmonitor.monitoring.MonitorTargetType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServicesScreen(
    state: ServicesUiState,
    onServiceClick: (Long) -> Unit,
    onAddServiceClick: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0.dp),
                title = {
                    Text(
                        text = stringResource(R.string.services_title),
                        color = Color.White
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF2D5B9A)
                )
            )
        },
        containerColor = Color.White,
        bottomBar = {
            Button(
                onClick = onAddServiceClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2D5B9A)
                )
            ) {
                Text(text = stringResource(R.string.add_service))
            }
        }
    ) { contentPadding ->
        when {
            state.isLoading -> {
                Text(
                    text = stringResource(R.string.services_loading),
                    modifier = Modifier
                        .padding(contentPadding)
                        .padding(16.dp)
                )
            }
            state.services.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = stringResource(R.string.services_empty))
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    items(
                        items = state.services,
                        key = ServiceListItemUiModel::id
                    ) { service ->
                        ServiceListRow(
                            service = service,
                            onClick = { onServiceClick(service.id) }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 40.dp),
                            color = Color(0xFFE1E6EF)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceListRow(
    service: ServiceListItemUiModel,
    onClick: () -> Unit
) {
    val context = LocalContext.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "●",
            color = Color(0xFF8290A3),
            modifier = Modifier
                .padding(end = 10.dp)
                .semantics {
                    contentDescription = context.getString(R.string.service_status_unknown)
                },
            fontSize = 20.sp
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = service.name,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = service.addresses.joinToString(" · ")
                    .ifBlank { stringResource(R.string.service_no_address) },
                modifier = Modifier.padding(top = 3.dp),
                color = Color(0xFF64748B),
                maxLines = 1
            )
            Text(
                text = if (service.hasEnabledChecks) {
                    service.checkTypes.joinToString(" · ") { type ->
                        context.getString(type.toLabel())
                    }
                } else {
                    stringResource(R.string.service_checks_disabled)
                },
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        Text(
            text = stringResource(R.string.response_time_missing),
            color = Color(0xFF64748B),
            fontSize = 14.sp
        )
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            modifier = Modifier.padding(start = 4.dp),
            tint = Color(0xFF64748B)
        )
    }
}

private fun MonitorTargetType.toLabel(): Int =
    when (this) {
        MonitorTargetType.HTTP -> R.string.http_check
        MonitorTargetType.PING -> R.string.ping_check
        MonitorTargetType.DNS -> R.string.dns_check
    }