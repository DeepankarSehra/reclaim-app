package com.example.testapplication

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat

class MonitoringService : Service() {
    private val TAG = "ReclaimService"
    private lateinit var handler: Handler
    private lateinit var monitoringRunnable: Runnable

    // Tracking variables
    private var currentlyTrackedApp: String? = null
    private var sessionStartTime: Long = 0L
    private var consecutiveNullDetections = 0
    private var lastLoggedState = ""

    override fun onCreate() {
        super.onCreate()
        handler = Handler(Looper.getMainLooper())
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            startForeground(1, createNotification())
            startMonitoring()
            Log.d(TAG, "🚀 Rolling buffer monitoring service started successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start foreground service", e)
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "reclaim_monitoring",
                "Reclaim Monitoring",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Monitoring your app usage with rolling buffer detection"
                setShowBadge(false)
            }

            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager?.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val channelId = "reclaim_monitoring"

        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("Reclaim Active (Rolling Buffer)")
            .setContentText("Smart app usage monitoring")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun startMonitoring() {
        monitoringRunnable = object : Runnable {
            override fun run() {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                        !Settings.canDrawOverlays(this@MonitoringService)) {
                        Log.w(TAG, "No overlay permission")
                        handler.postDelayed(this, MONITOR_INTERVAL)
                        return
                    }

                    val foregroundApp = UsageStatsHelper.getCurrentForegroundApp(this@MonitoringService)
                    val isOnHome = UsageStatsHelper.isUserOnHomeScreen(this@MonitoringService)

                    // Reduce log spam - only log state changes
                    val currentState = "App: $foregroundApp, Home: $isOnHome"
                    if (currentState != lastLoggedState) {
                        Log.d(TAG, "📱 $currentState")
                        lastLoggedState = currentState
                    }

                    // Enhanced logic for post-nudge handling
                    if (NudgeState.isRecentlyNudged()) {
                        handlePostNudgeMode(foregroundApp, isOnHome)
                        handler.postDelayed(this, MONITOR_INTERVAL)
                        return
                    }

                    // Normal monitoring logic with rolling buffer
                    handleNormalMode(foregroundApp, isOnHome)

                } catch (e: SecurityException) {
                    Log.e(TAG, "Permission denied: ${e.message}")
                } catch (e: Exception) {
                    Log.e(TAG, "Monitoring error: ${e.message}")
                }

                handler.postDelayed(this, MONITOR_INTERVAL)
            }
        }
        handler.post(monitoringRunnable)
    }

    private fun handlePostNudgeMode(foregroundApp: String?, isOnHome: Boolean) {
        Log.d(TAG, "🔄 Post-nudge mode: Recently nudged ${NudgeState.lastNudgedApp}")

        when {
            isOnHome -> {
                Log.d(TAG, "✅ User successfully moved to home screen after nudge")
                resetTracking()
            }
            foregroundApp == NudgeState.lastNudgedApp -> {
                Log.d(TAG, "🔄 User returned to nudged app: $foregroundApp - resetting timer")
                resetTracking()
                currentlyTrackedApp = foregroundApp
                sessionStartTime = System.currentTimeMillis()
            }
            foregroundApp != null && targetPackages.contains(foregroundApp) -> {
                Log.d(TAG, "🔄 User switched to different target app: $foregroundApp")
                resetTracking()
                currentlyTrackedApp = foregroundApp
                sessionStartTime = System.currentTimeMillis()
            }
        }
    }

    private fun handleNormalMode(foregroundApp: String?, isOnHome: Boolean) {
        when {
            isOnHome || foregroundApp == null -> {
                if (currentlyTrackedApp != null) {
                    Log.d(TAG, "🏠 User moved to home screen - resetting tracking")
                    resetTracking()
                }
                consecutiveNullDetections = 0
            }
            foregroundApp != null -> {
                consecutiveNullDetections = 0
                if (foregroundApp != currentlyTrackedApp) {
                    resetTracking()
                    if (targetPackages.contains(foregroundApp)) {
                        currentlyTrackedApp = foregroundApp
                        sessionStartTime = System.currentTimeMillis()
                        Log.d(TAG, "🎯 Started tracking $foregroundApp")
                    }
                } else {
                    val elapsed = System.currentTimeMillis() - sessionStartTime
                    if (elapsed >= NUDGE_THRESHOLD && targetPackages.contains(foregroundApp)) {
                        Log.d(TAG, "🚨 TRIGGERING NUDGE for $foregroundApp after ${elapsed/1000}s")
                        showNudgePopup(this@MonitoringService, foregroundApp)
                        resetTracking()
                    }
                }
            }
        }
    }

    private fun resetTracking() {
        currentlyTrackedApp = null
        sessionStartTime = 0L
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(monitoringRunnable)
        UsageStatsHelper.clearBuffer()
        Log.d(TAG, "🛑 Monitoring service destroyed, buffer cleared")
    }
}
