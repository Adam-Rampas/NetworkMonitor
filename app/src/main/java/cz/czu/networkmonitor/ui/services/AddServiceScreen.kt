package cz.czu.networkmonitor.ui.services

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.czu.networkmonitor.R

private val ToolbarBlue = Color(0xFF2D5B9A)
private val ScreenBackground = Color.White
private val PrimaryText = Color(0xFF17243A)

@Composable
fun AddServiceScreen(
    state: AddServiceUiState,
    onBack: () -> Unit,
    onNameChanged: (String) -> Unit,
    onAddressChanged: (String) -> Unit,
    onIntervalChanged: (String) -> Unit,
    onHttpChanged: (Boolean) -> Unit,
    onPingChanged: (Boolean) -> Unit,
    onDnsChanged: (Boolean) -> Unit,
    onSave: () -> Unit
) {
    val intervalOptions = stringArrayResource(R.array.monitoring_intervals)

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
                    text = stringResource(R.string.add_service_title),
                    color = Color.White,
                    fontSize = 20.sp
                )
            }
        },
        containerColor = ScreenBackground,
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedButton(
                    onClick = onBack,
                    enabled = !state.isSaving,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.cancel))
                }
                Button(
                    onClick = onSave,
                    enabled = !state.isSaving,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = ToolbarBlue)
                ) {
                    Text(
                        text = if (state.isSaving) {
                            stringResource(R.string.saving)
                        } else {
                            stringResource(R.string.save_target)
                        }
                    )
                }
            }
        }
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = state.name,
                onValueChange = onNameChanged,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.target_name_hint)) },
                singleLine = true,
                isError = state.nameError != null,
                supportingText = {
                    state.nameError?.let { Text(stringResource(it)) }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
            )

            OutlinedTextField(
                value = state.address,
                onValueChange = onAddressChanged,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.address_field_label)) },
                placeholder = { Text(stringResource(R.string.address_hint)) },
                singleLine = true,
                isError = state.addressError != null,
                supportingText = {
                    state.addressError?.let { Text(stringResource(it)) }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
            )

            Text(
                text = stringResource(R.string.check_types_title),
                color = PrimaryText,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Column {
                CheckTypeRow(
                    label = stringResource(R.string.http_check_description),
                    checked = state.httpEnabled,
                    onCheckedChange = onHttpChanged
                )
                CheckTypeRow(
                    label = stringResource(R.string.ping_check_description),
                    checked = state.pingEnabled,
                    onCheckedChange = onPingChanged
                )
                CheckTypeRow(
                    label = stringResource(R.string.dns_check_description),
                    checked = state.dnsEnabled,
                    onCheckedChange = onDnsChanged
                )
            }
            state.checksError?.let {
                Text(
                    text = stringResource(it),
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp
                )
            }

            IntervalSelector(
                value = state.interval,
                options = intervalOptions.toList(),
                error = state.intervalError,
                onValueChange = onIntervalChanged
            )

            state.saveError?.let {
                Text(
                    text = stringResource(R.string.save_service_failed, it),
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun CheckTypeRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, color = PrimaryText)
    }
}

@Composable
private fun IntervalSelector(
    value: String,
    options: List<String>,
    error: Int?,
    onValueChange: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true },
            label = { Text(stringResource(R.string.interval_hint)) },
            readOnly = true,
            singleLine = true,
            isError = error != null,
            supportingText = {
                error?.let { Text(stringResource(it)) }
            },
            trailingIcon = {
                IconButton(onClick = { expanded = !expanded }) {
                    Text(text = "⌄", fontSize = 18.sp)
                }
            }
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onValueChange(option)
                        expanded = false
                    }
                )
            }
        }
    }
}
