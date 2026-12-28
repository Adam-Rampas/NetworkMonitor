package cz.czu.networkmonitor.ui.services

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.czu.networkmonitor.R
import cz.czu.networkmonitor.monitoring.MonitorStatus
import cz.czu.networkmonitor.monitoring.MonitorTargetType
import cz.czu.networkmonitor.monitoring.NetworkPerimeter
import java.util.Date

private val ToolbarBlue = Color(0xFF2D5B9A)
private val ScreenBackground = Color.White
private val PrimaryText = Color(0xFF17243A)
private val SecondaryText = Color(0xFF64748B)
private val AvailableColor = Color(0xFF2E7D32)
private val UnavailableColor = Color(0xFFC62828)
private val WarningColor = Color(0xFFB7791F)

@Composable
fun ServiceDetailScreen(
    state: ServiceDetailUiState,
    onBack: () -> Unit,
    onRunChecks: () -> Unit
) {
    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(ToolbarBlue),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.navigate_back),
                        tint = Color.White
                    )
                }
                Text(
                    text = stringResource(R.string.service_detail_title),
                    color = Color.White,
                    fontSize = 20.sp
                )
            }
        },
        containerColor = ScreenBackground
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            when {
                state.isLoading -> Text(stringResource(R.string.service_detail_loading))
                state.loadingError != null -> Text(
                    text = stringResource(
                        R.string.service_detail_data_failed,
                        state.loadingError
                    ),
                    color = UnavailableColor
                )
                state.serviceName == null -> Text(
                    stringResource(R.string.service_detail_target_missing),
                    color = SecondaryText
                )
                else -> ServiceDetailContent(
                    state = state,
                    onRunChecks = onRunChecks
                )
            }
        }
    }
}

@Composable
private fun ServiceDetailContent(
    state: ServiceDetailUiState,
    onRunChecks: () -> Unit
) {
    Text(
        text = state.serviceName.orEmpty(),
        color = PrimaryText,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold
    )
    Spacer(Modifier.height(20.dp))

    Text(
        text = stringResource(state.overallStatus.toLabel()),
        color = state.overallStatus.toColor(),
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold
    )
    Spacer(Modifier.height(4.dp))
    Text(
        text = state.lastCheckTimestamp?.let { timestamp ->
            stringResource(
                R.string.service_detail_last_check_at,
                formatTimestamp(timestamp)
            )
        } ?: stringResource(R.string.service_detail_last_check_pending),
        color = SecondaryText,
        fontSize = 14.sp
    )
    Spacer(Modifier.height(4.dp))
    Text(
        text = stringResource(
            R.string.service_detail_perimeter,
            stringResource(state.perimeter.toLabel())
        ),
        color = SecondaryText,
        fontSize = 14.sp
    )

    Spacer(Modifier.height(16.dp))
    HorizontalDivider(color = Color(0xFFE1E6EF))
    Spacer(Modifier.height(20.dp))

    Text(
        text = stringResource(R.string.service_detail_checks_title),
        color = PrimaryText,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold
    )

    if (state.checks.isEmpty()) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.service_detail_no_checks),
            color = SecondaryText,
            fontSize = 14.sp
        )
    } else {
        Spacer(Modifier.height(4.dp))
        state.checks.forEachIndexed { index, check ->
            CheckResultRow(check)
            if (index < state.checks.lastIndex) {
                HorizontalDivider(color = Color(0xFFE1E6EF))
            }
        }
    }

    Spacer(Modifier.height(20.dp))
    Button(
        onClick = onRunChecks,
        enabled = state.runStatus != ServiceDetailRunStatus.RUNNING,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.buttonColors(containerColor = ToolbarBlue),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        if (state.runStatus == ServiceDetailRunStatus.RUNNING) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.service_detail_checks_running),
                maxLines = 1,
                softWrap = false
            )
        } else {
            Text(
                text = stringResource(R.string.service_detail_run_checks),
                maxLines = 1,
                softWrap = false
            )
        }
    }

    RunStatusMessage(state)
}

@Composable
private fun CheckResultRow(check: ServiceCheckUiModel) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = stringResource(check.type.toLabel()),
            color = PrimaryText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = check.address,
            color = SecondaryText,
            fontSize = 14.sp
        )

        if (!check.enabled) {
            Text(
                text = stringResource(R.string.service_checks_disabled),
                color = SecondaryText,
                fontSize = 14.sp
            )
        } else if (check.status == null) {
            Text(
                text = stringResource(R.string.service_detail_check_not_run),
                color = SecondaryText,
                fontSize = 14.sp
            )
        } else {
            Text(
                text = stringResource(
                    R.string.service_detail_check_status,
                    stringResource(check.status.toLabel())
                ),
                color = check.status.toColor(),
                fontSize = 14.sp
            )
            check.responseTimeMs?.let { responseTime ->
                Text(
                    text = stringResource(
                        R.string.service_detail_check_latency,
                        responseTime
                    ),
                    color = responseTime.toColor(),
                    fontSize = 14.sp
                )
            }
            check.errorMessage?.let { message ->
                Text(
                    text = message,
                    color = SecondaryText,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun RunStatusMessage(state: ServiceDetailUiState) {
    val message = when (state.runStatus) {
        ServiceDetailRunStatus.IDLE,
        ServiceDetailRunStatus.RUNNING -> null
        ServiceDetailRunStatus.COMPLETED ->
            stringResource(R.string.service_detail_checks_complete, state.completedChecks)
        ServiceDetailRunStatus.NO_CHECKS ->
            stringResource(R.string.service_detail_checks_unavailable)
        ServiceDetailRunStatus.FAILED ->
            stringResource(
                R.string.service_detail_checks_failed,
                state.runError.orEmpty()
            )
    } ?: return

    Text(
        text = message,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        color = if (state.runStatus == ServiceDetailRunStatus.FAILED) {
            UnavailableColor
        } else {
            SecondaryText
        },
        fontSize = 14.sp
    )
}

@Composable
private fun ServiceDetailOverallStatus.toLabel(): Int =
    when (this) {
        ServiceDetailOverallStatus.UNKNOWN -> R.string.service_status_unknown
        ServiceDetailOverallStatus.AVAILABLE -> R.string.service_status_available
        ServiceDetailOverallStatus.UNAVAILABLE -> R.string.service_status_unavailable
        ServiceDetailOverallStatus.PARTIAL -> R.string.service_status_partial
        ServiceDetailOverallStatus.ERROR -> R.string.service_status_error
    }

private fun ServiceDetailOverallStatus.toColor(): Color =
    when (this) {
        ServiceDetailOverallStatus.AVAILABLE -> AvailableColor
        ServiceDetailOverallStatus.UNAVAILABLE -> UnavailableColor
        ServiceDetailOverallStatus.PARTIAL,
        ServiceDetailOverallStatus.ERROR -> WarningColor
        ServiceDetailOverallStatus.UNKNOWN -> Color(0xFF8290A3)
    }

@Composable
private fun MonitorStatus.toLabel(): Int =
    when (this) {
        MonitorStatus.AVAILABLE -> R.string.service_status_available
        MonitorStatus.UNAVAILABLE -> R.string.service_status_unavailable
        MonitorStatus.ERROR -> R.string.service_status_error
    }

private fun MonitorStatus.toColor(): Color =
    when (this) {
        MonitorStatus.AVAILABLE -> AvailableColor
        MonitorStatus.UNAVAILABLE -> UnavailableColor
        MonitorStatus.ERROR -> WarningColor
    }

@Composable
private fun MonitorTargetType.toLabel(): Int =
    when (this) {
        MonitorTargetType.HTTP -> R.string.http_check
        MonitorTargetType.PING -> R.string.ping_check
        MonitorTargetType.DNS -> R.string.dns_check
    }

@Composable
private fun NetworkPerimeter?.toLabel(): Int =
    when (this) {
        NetworkPerimeter.INTERNAL -> R.string.service_detail_perimeter_internal
        NetworkPerimeter.EXTERNAL -> R.string.service_detail_perimeter_external
        NetworkPerimeter.UNKNOWN,
        null -> R.string.service_detail_perimeter_unknown_value
    }

private fun Double.toColor(): Color =
    when {
        this < 100.0 -> AvailableColor
        this <= 500.0 -> WarningColor
        else -> UnavailableColor
    }

@Composable
private fun formatTimestamp(timestamp: Long): String {
    val context = LocalContext.current
    val date = Date(timestamp)
    val datePart = DateFormat.getDateFormat(context).format(date)
    val timePart = DateFormat.getTimeFormat(context).format(date)
    return "$datePart $timePart"
}
