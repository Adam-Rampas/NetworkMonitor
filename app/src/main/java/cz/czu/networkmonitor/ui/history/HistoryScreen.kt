package cz.czu.networkmonitor.ui.history

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.patrykandpatrick.vico.compose.axis.horizontal.rememberBottomAxis
import com.patrykandpatrick.vico.compose.axis.vertical.rememberStartAxis
import com.patrykandpatrick.vico.compose.chart.Chart
import com.patrykandpatrick.vico.compose.chart.line.lineChart
import com.patrykandpatrick.vico.core.chart.line.LineChart
import com.patrykandpatrick.vico.core.entry.FloatEntry
import com.patrykandpatrick.vico.core.entry.entryModelOf
import cz.czu.networkmonitor.R
import cz.czu.networkmonitor.monitoring.MonitorStatus
import cz.czu.networkmonitor.monitoring.MonitorTargetType

private val ToolbarBlue = Color(0xFF2D5B9A)
private val AvailableColor = Color(0xFF2E7D32)
private val UnavailableColor = Color(0xFFC62828)
private val ErrorColor = Color(0xFFB7791F)
private val NoMeasurementColor = Color(0xFFE1E6EF)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    state: HistoryUiState,
    onTargetSelected: (Long) -> Unit,
    onPeriodSelected: (HistoryPeriod) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0.dp),
                title = { Text(stringResource(R.string.history_title)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ToolbarBlue,
                    titleContentColor = Color.White
                )
            )
        },
        containerColor = Color.White
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.targets.isNotEmpty()) {
                TargetSelector(
                    targets = state.targets,
                    selectedTargetId = state.selectedTargetId,
                    onTargetSelected = onTargetSelected
                )
                PeriodSelector(
                    selectedPeriod = state.period,
                    onPeriodSelected = onPeriodSelected
                )
            }

            when {
                state.isLoading -> Text(stringResource(R.string.history_loading))
                state.errorMessage != null -> Text(
                    text = stringResource(R.string.history_load_failed, state.errorMessage),
                    color = MaterialTheme.colorScheme.error
                )
                state.targets.isEmpty() -> Text(stringResource(R.string.history_no_targets))
                state.sections.all { it.series.isEmpty() } ->
                    Text(stringResource(R.string.history_empty))
            }

            state.sections.forEach { section ->
                HistorySectionCard(section)
            }
        }
    }
}

@Composable
private fun TargetSelector(
    targets: List<HistoryTargetUiModel>,
    selectedTargetId: Long?,
    onTargetSelected: (Long) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedTarget = targets.firstOrNull { it.id == selectedTargetId }

    Column {
        Text(
            text = stringResource(R.string.history_target_label),
            style = MaterialTheme.typography.labelLarge
        )
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = selectedTarget?.name.orEmpty(),
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
                Icon(
                    painter = painterResource(R.drawable.ic_expand_more),
                    contentDescription = null,
                    tint = ToolbarBlue
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                targets.forEach { target ->
                    DropdownMenuItem(
                        text = { Text(target.name) },
                        onClick = {
                            onTargetSelected(target.id)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PeriodSelector(
    selectedPeriod: HistoryPeriod,
    onPeriodSelected: (HistoryPeriod) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column {
        Text(
            text = stringResource(R.string.history_period_label),
            style = MaterialTheme.typography.labelLarge
        )
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(selectedPeriod.labelResource),
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    painter = painterResource(R.drawable.ic_expand_more),
                    contentDescription = null,
                    tint = ToolbarBlue
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                HistoryPeriod.values().forEach { period ->
                    DropdownMenuItem(
                        text = { Text(stringResource(period.labelResource)) },
                        onClick = {
                            onPeriodSelected(period)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HistorySectionCard(section: HistorySectionUiModel) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(section.type.toLabel()),
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = stringResource(R.string.history_latency_title),
                style = MaterialTheme.typography.titleMedium
            )

            val series = section.series.singleOrNull()
            val responsePoints = series?.points.orEmpty().filter {
                it.responseTimeMs != null
            }
            if (responsePoints.isEmpty()) {
                Text(
                    text = stringResource(R.string.history_chart_empty),
                    color = Color(0xFF64748B)
                )
            } else {
                val chartEntries = remember(responsePoints) {
                    responsePoints.map { point ->
                        FloatEntry(
                            point.elapsedHours,
                            requireNotNull(point.responseTimeMs)
                        )
                    }
                }
                val model = remember(chartEntries) {
                    entryModelOf(chartEntries)
                }
                Chart(
                    chart = lineChart(
                        lines = listOf(
                            LineChart.LineSpec(
                                lineColor = ToolbarBlue.toArgb(),
                                lineThicknessDp = 2f
                            )
                        )
                    ),
                    model = model,
                    startAxis = rememberStartAxis(),
                    bottomAxis = rememberBottomAxis(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                )
            }

            Text(
                text = stringResource(R.string.history_availability_title),
                style = MaterialTheme.typography.titleMedium
            )
            if (series == null) {
                Text(
                    text = stringResource(R.string.history_chart_empty),
                    color = Color(0xFF64748B)
                )
            } else {
                AvailabilityRow(series)
                AvailabilityLegend()
            }
        }
    }
}

@Composable
private fun AvailabilityRow(series: HistorySeriesUiModel) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(12.dp)
    ) {
        val segmentWidth = size.width / series.points.size
        series.points.forEachIndexed { index, point ->
            drawRect(
                color = point.status.toAvailabilityColor(),
                topLeft = androidx.compose.ui.geometry.Offset(
                    x = index * segmentWidth,
                    y = 0f
                ),
                size = androidx.compose.ui.geometry.Size(
                    width = segmentWidth + 0.5f,
                    height = size.height
                )
            )
        }
    }
}

@Composable
private fun AvailabilityLegend() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AvailabilityLegendItem(
                color = AvailableColor,
                label = stringResource(R.string.service_status_available)
            )
            AvailabilityLegendItem(
                color = UnavailableColor,
                label = stringResource(R.string.service_status_unavailable)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AvailabilityLegendItem(
                color = ErrorColor,
                label = stringResource(R.string.service_status_error)
            )
            AvailabilityLegendItem(
                color = NoMeasurementColor,
                label = stringResource(R.string.history_unknown_status)
            )
        }
    }
}

@Composable
private fun AvailabilityLegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(label, fontSize = 11.sp, maxLines = 1)
    }
}

private fun MonitorTargetType.toLabel(): Int = when (this) {
    MonitorTargetType.HTTP -> R.string.http_check
    MonitorTargetType.PING -> R.string.ping_check
    MonitorTargetType.DNS -> R.string.dns_check
}

private fun MonitorStatus?.toAvailabilityColor(): Color = when (this) {
    MonitorStatus.AVAILABLE -> AvailableColor
    MonitorStatus.UNAVAILABLE -> UnavailableColor
    MonitorStatus.ERROR -> ErrorColor
    null -> NoMeasurementColor
}
