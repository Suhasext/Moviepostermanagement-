package com.example.moviepostermanagementapp

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.example.moviepostermanagementapp.data.preferences.SettingsDataStore
import com.example.moviepostermanagementapp.navigation.CineVaultNavigation
import com.example.moviepostermanagementapp.ui.theme.BackgroundDark
import com.example.moviepostermanagementapp.ui.theme.MoviePosterManagementAppTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsDataStore: SettingsDataStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MoviePosterManagementAppTheme {
                // Use BackgroundDark instead of Transparent to prevent grey flash during transitions
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = BackgroundDark
                ) {
                    CineVaultApp(
                        settingsDataStore = settingsDataStore
                    )
                }
            }
        }
    }
}

@Composable
fun CineVaultApp(
    settingsDataStore: SettingsDataStore
) {
    val navController = rememberNavController()
    
    // Request notification permission on Android 13+
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
        ) { _ -> }
        
        androidx.compose.runtime.LaunchedEffect(Unit) {
            permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    CineVaultNavigation(
        navController = navController,
        settingsDataStore = settingsDataStore
    )
}
