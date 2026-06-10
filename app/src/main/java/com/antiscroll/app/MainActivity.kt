package com.antiscroll.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.antiscroll.app.accessibility.KeepAliveService
import com.antiscroll.app.ui.navigation.AntiScrollNavHost
import com.antiscroll.app.ui.theme.AntiScrollTheme
import com.antiscroll.app.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory(application)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        splashScreen.setKeepOnScreenCondition { viewModel.isLoading.value }

        // Start the foreground keep-alive service so Android doesn't
        // kill our accessibility service due to battery optimisation
        startKeepAliveService()

        // Ask user to disable battery optimisation for this app
        requestBatteryOptimisationExemption()

        setContent {
            AntiScrollTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = AntiScrollTheme.colors.background
                ) {
                    AntiScrollNavHost(viewModel = viewModel)
                }
            }
        }
    }

    private fun startKeepAliveService() {
        val intent = Intent(this, KeepAliveService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }

    private fun requestBatteryOptimisationExemption() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val pm = getSystemService(POWER_SERVICE) as PowerManager
            if (!pm.isIgnoringBatteryOptimizations(packageName)) {
                // Open battery optimisation settings so user can exempt us
                // (Direct Intent.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
                //  is rejected on many phones — settings page is more reliable)
                try {
                    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                        data = Uri.parse("package:$packageName")
                    }
                    startActivity(intent)
                } catch (e: Exception) {
                    // Fallback: open general battery settings
                    try {
                        startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                    } catch (_: Exception) {}
                }
            }
        }
    }
}