package com.quangthe.vongtron_phi.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.quangthe.vongtron_phi.R
import com.quangthe.vongtron_phi.data.MeasurementUnit
import com.quangthe.vongtron_phi.ui.viewmodels.MeasurementViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: MeasurementViewModel,
    onBack: () -> Unit
) {
    val pixelsPerMm by viewModel.pixelsPerMm.collectAsState()
    val selectedUnit by viewModel.selectedUnit.collectAsState()
    
    var calibrationValue by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.calibration)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Column {
                Text(
                    text = stringResource(R.string.preferred_unit),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Column(Modifier.selectableGroup()) {
                    MeasurementUnit.entries.forEach { unit ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .selectable(
                                    selected = (unit == selectedUnit),
                                    onClick = { viewModel.setUnit(unit) },
                                    role = Role.RadioButton
                                )
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (unit == selectedUnit),
                                onClick = null
                            )
                            Text(
                                text = unit.label,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(start = 16.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            Column {
                Text(
                    text = stringResource(R.string.calibration),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.calibration_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                
                OutlinedTextField(
                    value = calibrationValue,
                    onValueChange = { calibrationValue = it },
                    label = { Text(stringResource(R.string.known_diameter)) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("e.g., 25.0") }
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Button(
                    onClick = {
                        val dimension = calibrationValue.toDoubleOrNull()
                        if (dimension != null) {
                            viewModel.updatePixelsPerMm(dimension)
                            calibrationValue = ""
                        }
                    },
                    modifier = Modifier.align(Alignment.End),
                    enabled = calibrationValue.isNotEmpty()
                ) {
                    Text(stringResource(R.string.calibrate))
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = stringResource(R.string.current_scale).format(pixelsPerMm),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}
