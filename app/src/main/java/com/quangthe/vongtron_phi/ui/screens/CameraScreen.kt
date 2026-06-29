package com.quangthe.vongtron_phi.ui.screens

import android.Manifest
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.quangthe.vongtron_phi.R
import com.quangthe.vongtron_phi.ui.viewmodels.MeasurementViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CameraScreen(
    viewModel: MeasurementViewModel,
    onBack: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)
    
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
                title = { Text(stringResource(R.string.camera_measurement)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.resetCircle() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.reset))
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.settings))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (cameraPermissionState.status.isGranted) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val screenSize = Offset(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
                    
                    LaunchedEffect(viewModel.circleCenter, viewModel.circleRadius) {
                        viewModel.handleAvoidance(screenSize)
                    }

                    CameraPreview(modifier = Modifier.fillMaxSize())
                    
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
            } else {
                PermissionRequestContent(
                    shouldShowRationale = cameraPermissionState.status.shouldShowRationale,
                    onRequestPermission = { cameraPermissionState.launchPermissionRequest() },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
fun CameraPreview(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }

    AndroidView(
        factory = { ctx ->
            PreviewView(ctx).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            }
        },
        modifier = modifier,
        update = { previewView ->
            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }

                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                try {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview
                    )
                } catch (exc: Exception) {
                    Log.e("CameraPreview", "Use case binding failed", exc)
                }
            }, ContextCompat.getMainExecutor(context))
        }
    )
}

@Composable
fun PermissionRequestContent(
    shouldShowRationale: Boolean,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (shouldShowRationale) {
                    stringResource(R.string.camera_permission_required)
                } else {
                    stringResource(R.string.camera_permission_required)
                },
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            Button(onClick = onRequestPermission) {
                Text(stringResource(R.string.grant_permission))
            }
        }
    }
}
