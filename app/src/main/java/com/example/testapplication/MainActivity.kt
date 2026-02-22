package com.example.testapplication

import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

val targetPackages = listOf(
    "com.spotify.music",
    "com.google.android.youtube",
    "com.instagram.android"
)

const val NUDGE_THRESHOLD = 10_000L // 10 seconds
const val MONITOR_INTERVAL = 2_000L // 2 seconds for faster detection

// Rolling Buffer Configuration
object BufferConfig {
    const val WINDOW_SIZE = 6_000L // 6 seconds (smaller than event limit)
    const val OVERLAP_SIZE = 2_000L // 2 seconds overlap
    const val MAX_BUFFER_SIZE = 4 // Keep last 4 windows
    const val CONTINUITY_TIMEOUT = 15_000L // 15 seconds max continuity assumption
}

// Global state for nudge tracking
object NudgeState {
    @Volatile
    var lastNudgeTime = 0L
    @Volatile
    var lastNudgedApp: String? = null

    fun recordNudge(appPackage: String) {
        lastNudgeTime = System.currentTimeMillis()
        lastNudgedApp = appPackage
        // Clear rolling buffer cache immediately
        UsageStatsHelper.clearBuffer()
    }

    fun isRecentlyNudged(): Boolean {
        return System.currentTimeMillis() - lastNudgeTime < 15_000L // 15 seconds buffer
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SetupScreen()
                }
            }
        }
    }

    @Composable
    fun SetupScreen() {
        Column(
            modifier = Modifier.padding(24.dp).fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Reclaim Digital Wellbeing", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = { UsageStatsHelper.requestUsageAccess(this@MainActivity) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("1. Grant Usage Access")
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { requestOverlayPermission(this@MainActivity) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("2. Grant Overlay Permission")
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = { startMonitoringService() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Start Monitoring")
            }
        }
    }

    private fun hasRequiredPermissions(): Boolean {
        val hasUsageAccess = try {
            val usageManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val now = System.currentTimeMillis()
            val stats = usageManager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 1000, now)
            stats.isNotEmpty()
        } catch (e: Exception) {
            false
        }

        val hasOverlay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(this)
        } else true

        return hasUsageAccess && hasOverlay
    }

    private fun startMonitoringService() {
        if (!hasRequiredPermissions()) {
            Toast.makeText(this, "Please grant all required permissions first", Toast.LENGTH_LONG).show()
            return
        }

        val serviceIntent = Intent(this, MonitoringService::class.java)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
            Toast.makeText(this, "Monitoring service started", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to start service: ${e.message}", Toast.LENGTH_LONG).show()
            android.util.Log.e("MainActivity", "Service start failed", e)
        }
    }
}

fun requestOverlayPermission(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        )
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        context.startActivity(intent)
    }
}

fun showNudgePopup(context: Context, appPackage: String) {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            !Settings.canDrawOverlays(context)) {
            android.util.Log.w("Reclaim", "Cannot show popup - no overlay permission")
            return
        }

        // Record the nudge before showing popup
        NudgeState.recordNudge(appPackage)

        val intent = Intent(context, PopupActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra("nudged_app", appPackage)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        android.util.Log.e("Reclaim", "Failed to show popup: ${e.message}")
    }
}
