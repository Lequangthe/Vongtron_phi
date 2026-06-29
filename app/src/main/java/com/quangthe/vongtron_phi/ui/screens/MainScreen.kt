package com.quangthe.vongtron_phi.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quangthe.vongtron_phi.R
import com.quangthe.vongtron_phi.data.MeasurementUnit
import com.quangthe.vongtron_phi.ui.viewmodels.MeasurementViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MeasurementViewModel,
    onNavigateToCamera: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val pixelsPerMm by viewModel.pixelsPerMm.collectAsState()
    val selectedUnit by viewModel.selectedUnit.collectAsState()

    val displayRadius = viewModel.getDisplayRadius(pixelsPerMm, selectedUnit)
    val displayDiameter = viewModel.getDisplayDiameter(pixelsPerMm, selectedUnit)
    val displayCircumference = viewModel.getDisplayCircumference(pixelsPerMm, selectedUnit)
    val displayArea = viewModel.getDisplayArea(pixelsPerMm, selectedUnit)

    var showDiameterDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = { viewModel.resetCircle() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.reset))
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.settings))
                    }
                }
            )
        },
        floatingActionButton = {
            LargeFloatingActionButton(
                onClick = onNavigateToCamera,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = stringResource(R.string.open_camera))
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val screenSize = Offset(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
                
                LaunchedEffect(viewModel.circleCenter, viewModel.circleRadius) {
                    viewModel.handleAvoidance(screenSize)
                }

                MeasurementCanvas(
                    center = viewModel.circleCenter,
                    radius = viewModel.circleRadius,
                    onCenterChange = { viewModel.circleCenter = it },
                    onRadiusChange = { viewModel.circleRadius = it },
                    modifier = Modifier.fillMaxSize()
                )

                DimensionCard(
                    radius = displayRadius.toFloat(),
                    diameter = displayDiameter.toFloat(),
                    circumference = displayCircumference.toFloat(),
                    area = displayArea.toFloat(),
                    unit = selectedUnit,
                    onDiameterClick = { showDiameterDialog = true },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset { 
                            androidx.compose.ui.unit.IntOffset(
                                viewModel.dimensionCardOffset.x.toInt(),
                                viewModel.dimensionCardOffset.y.toInt()
                            )
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                viewModel.updateDimensionCardOffset(dragAmount)
                            }
                        }
                        .padding(16.dp)
                )
            }

            if (showDiameterDialog) {
                DiameterInputDialog(
                    currentDiameter = displayDiameter,
                    unit = selectedUnit,
                    onConfirm = { value ->
                        viewModel.setDiameterFromDisplayValue(value, pixelsPerMm, selectedUnit)
                        showDiameterDialog = false
                    },
                    onDismiss = { showDiameterDialog = false }
                )
            }
        }
    }
}

@Composable
fun MeasurementCanvas(
    center: Offset,
    radius: Float,
    onCenterChange: (Offset) -> Unit,
    onRadiusChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    
    // Using updatedState to avoid stale closure during drag
    val currentCenter by rememberUpdatedState(center)
    val currentRadius by rememberUpdatedState(radius)
    
    var dragMode by remember { mutableStateOf(DragMode.NONE) }

    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        val distance = (offset - currentCenter).getDistance()
                        dragMode = when {
                            distance in (currentRadius - 60f)..(currentRadius + 60f) -> DragMode.RESIZE
                            distance < currentRadius -> DragMode.MOVE
                            else -> DragMode.NONE
                        }
                    },
                    onDrag = { change, dragAmount ->
                        when (dragMode) {
                            DragMode.RESIZE -> {
                                val newRadius = (change.position - currentCenter).getDistance()
                                onRadiusChange(newRadius.coerceAtLeast(20f))
                            }
                            DragMode.MOVE -> {
                                onCenterChange(currentCenter + dragAmount)
                            }
                            DragMode.NONE -> {}
                        }
                        change.consume()
                    },
                    onDragEnd = { dragMode = DragMode.NONE },
                    onDragCancel = { dragMode = DragMode.NONE }
                )
            }
    ) {
        // Draw the measurement circle with a thinner stroke
        drawCircle(
            color = primaryColor,
            center = center,
            radius = radius,
            style = Stroke(width = 2.dp.toPx())
        )

        // Center '+' marker - thin lines
        val crossSize = 12.dp.toPx()
        val thinStroke = 1.dp.toPx()
        drawLine(
            color = primaryColor,
            start = Offset(center.x - crossSize, center.y),
            end = Offset(center.x + crossSize, center.y),
            strokeWidth = thinStroke
        )
        drawLine(
            color = primaryColor,
            start = Offset(center.x, center.y - crossSize),
            end = Offset(center.x, center.y + crossSize),
            strokeWidth = thinStroke
        )

        // Resize handle
        val handleOffset = Offset(center.x + radius, center.y)
        drawCircle(
            color = secondaryColor,
            center = handleOffset,
            radius = 8.dp.toPx()
        )
    }
}

enum class DragMode { NONE, MOVE, RESIZE }

@Composable
fun DimensionCard(
    radius: Float,
    diameter: Float,
    circumference: Float,
    area: Float,
    unit: MeasurementUnit,
    onDiameterClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "${stringResource(R.string.dimensions)} (${unit.label})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DimensionItem(label = stringResource(R.string.radius), value = "%.2f".format(radius))
                DimensionItem(label = stringResource(R.string.diameter), value = "%.2f".format(diameter), onClick = onDiameterClick)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DimensionItem(label = stringResource(R.string.circumference), value = "%.2f".format(circumference))
                DimensionItem(label = stringResource(R.string.area), value = "%.1f".format(area))
            }
        }
    }
}

@Composable
fun DimensionItem(label: String, value: String, onClick: (() -> Unit)? = null) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall)
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
fun DiameterInputDialog(
    currentDiameter: Double,
    unit: MeasurementUnit,
    onConfirm: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember { mutableStateOf("%.2f".format(currentDiameter)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nhập đường kính") },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("Đường kính (${unit.label})") },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(onClick = {
                input.toDoubleOrNull()?.let { onConfirm(it) }
            }) { Text("OK") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Huỷ") }
        }
    )
}
