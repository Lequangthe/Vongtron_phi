package com.quangthe.vongtron_phi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import com.quangthe.vongtron_phi.navigation.AppNavKey
import com.quangthe.vongtron_phi.ui.screens.CameraScreen
import com.quangthe.vongtron_phi.ui.screens.MainScreen
import com.quangthe.vongtron_phi.ui.screens.SettingsScreen
import com.quangthe.vongtron_phi.ui.theme.VongtronPhiTheme
import com.quangthe.vongtron_phi.ui.viewmodels.MeasurementViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VongtronPhiTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    var backStack by rememberSaveable { mutableStateOf(listOf<AppNavKey>(AppNavKey.Main)) }
    val viewModel: MeasurementViewModel = viewModel()
    val currentKey = backStack.lastOrNull() ?: AppNavKey.Main

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentKey is AppNavKey.Main,
                    onClick = {
                        if (currentKey !is AppNavKey.Main) {
                            backStack = listOf(AppNavKey.Main)
                        }
                    },
                    icon = {
                        Icon(
                            Icons.Rounded.Home,
                            contentDescription = stringResource(R.string.home)
                        )
                    },
                    label = { Text(stringResource(R.string.home)) }
                )
                NavigationBarItem(
                    selected = currentKey is AppNavKey.Camera,
                    onClick = {
                        if (currentKey !is AppNavKey.Camera) {
                            backStack += AppNavKey.Camera
                        }
                    },
                    icon = {
                        Icon(
                            Icons.Rounded.CameraAlt,
                            contentDescription = stringResource(R.string.camera)
                        )
                    },
                    label = { Text(stringResource(R.string.camera)) }
                )
                NavigationBarItem(
                    selected = currentKey is AppNavKey.Settings,
                    onClick = {
                        if (currentKey !is AppNavKey.Settings) {
                            backStack += AppNavKey.Settings
                        }
                    },
                    icon = {
                        Icon(
                            Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.settings)
                        )
                    },
                    label = { Text(stringResource(R.string.settings)) },
                )
            }
        }
    ) { innerPadding ->
        NavDisplay(
            backStack = backStack,
            onBack = { if (backStack.size > 1) backStack = backStack.dropLast(1) },
            modifier = Modifier.padding(innerPadding)
        ) { key ->
            when (key) {
                is AppNavKey.Main -> NavEntry(key) {
                    MainScreen(
                        viewModel = viewModel,
                        onNavigateToCamera = { backStack += AppNavKey.Camera },
                    ) { backStack += AppNavKey.Settings }
                }

                is AppNavKey.Camera -> NavEntry(key) {
                    CameraScreen(
                        viewModel = viewModel,
                        onBack = { if (backStack.size > 1) backStack = backStack.dropLast(1) },
                    ) { backStack += AppNavKey.Settings }
                }

                is AppNavKey.Settings -> NavEntry(key) {
                    SettingsScreen(
                        viewModel = viewModel,
                    ) { if (backStack.size > 1) backStack = backStack.dropLast(1) }
                }
            }
        }
    }
}
