package com.example.testapplication

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write

private val EXCL_PACKAGES = setOf(
    "com.android.launcher", "com.android.launcher3", "com.google.android.googlequicksearchbox",
    "com.google.android.apps.nexuslauncher", "com.motorola.launcher3","com.samsung.android.launcher",
    "com.samsung.android.app.launcher","com.samsung.android.home","net.oneplus.launcher",
    "com.miui.home", "com.mi.android.globallauncher","com.android.systemui","android",
    "com.android.settings","com.oneplus.launcher","com.oppo.launcher",
    "com.huawei.android.launcher", "com.nova.launcher", "com.microsoft.launcher",
    "org.adw.launcher", "com.lge.launcher3", "com.sonymobile.home",
    "com.asus.launcher", "com.htc.launcher", "com.nothing.launcher"
)

private val HOME_INDICATORS = setOf(
    "com.android.launcher", "com.android.launcher3", "com.google.android.apps.nexuslauncher",
    "com.samsung.android.home", "com.miui.home", "com.oneplus.launcher",
    "com.huawei.android.launcher", "com.nova.launcher", "com.microsoft.launcher",
    "com.lge.launcher3", "com.sonymobile.home", "com.asus.launcher",
    "com.htc.launcher", "com.nothing.launcher", "com.motorola.launcher3"
)

data class EventWindow(
    val startTime: Long,
    val endTime: Long,
    val lastForegroundApp: String?,
    val lastEventTime: Long,
    val timestamp: Long = System.currentTimeMillis()
) {
    fun isExpired(maxAge: Long): Boolean {
        return System.currentTimeMillis() - timestamp > maxAge
    }

    fun hasApp(): Boolean = lastForegroundApp != null

    fun isLauncher(context: Context): Boolean {
        return lastForegroundApp?.let {
            HOME_INDICATORS.contains(it) || UsageStatsHelper.isLauncherApp(context, it)
        } ?: false
    }
}

class RollingEventsBuffer {
    private val buffer = mutableListOf<EventWindow>()
    private val lock = ReentrantReadWriteLock()

    fun addWindow(window: EventWindow) {
        lock.write {
            buffer.add(window)

            // Remove old windows beyond max buffer size
            while (buffer.size > BufferConfig.MAX_BUFFER_SIZE) {
                buffer.removeFirst()
            }

            // Remove expired windows
            buffer.removeAll { it.isExpired(BufferConfig.CONTINUITY_TIMEOUT) }

            Log.d("RollingBuffer", "Buffer size: ${buffer.size}, New window: ${window.lastForegroundApp}")
        }
    }

    fun detectForegroundApp(context: Context): String? {
        return lock.read {
            if (buffer.isEmpty()) return null

            // Check most recent window first
            val recentWindow = buffer.last()

            if (recentWindow.hasApp()) {
                if (recentWindow.isLauncher(context)) {
                    Log.d("RollingBuffer", "Recent window shows launcher - home screen")
                    return null
                } else {
                    Log.d("RollingBuffer", "Recent window has app: ${recentWindow.lastForegroundApp}")
                    return recentWindow.lastForegroundApp
                }
            }

            // Recent window is empty - check for continuity
            return checkContinuity(context)
        }
    }

    private fun checkContinuity(context: Context): String? {
        if (buffer.size < 2) return null

        // Look for the most recent non-empty window
        for (i in buffer.size - 2 downTo 0) {
            val window = buffer[i]
            if (window.hasApp() && !window.isLauncher(context)) {
                val age = System.currentTimeMillis() - window.timestamp
                if (age < BufferConfig.CONTINUITY_TIMEOUT) {
                    Log.d("RollingBuffer", "Continuity detected: ${window.lastForegroundApp} (${age/1000}s ago)")
                    return window.lastForegroundApp
                } else {
                    Log.d("RollingBuffer", "Continuity too old: ${window.lastForegroundApp} (${age/1000}s ago)")
                    break
                }
            }
        }

        Log.d("RollingBuffer", "No continuity found - user on home")
        return null
    }

    fun clear() {
        lock.write {
            buffer.clear()
            Log.d("RollingBuffer", "Buffer cleared")
        }
    }

    fun getBufferState(): String {
        return lock.read {
            buffer.joinToString(" → ") { "${it.lastForegroundApp ?: "null"}(${(System.currentTimeMillis() - it.timestamp)/1000}s)" }
        }
    }
}

object UsageStatsHelper {
    private val rollingBuffer = RollingEventsBuffer()
    private var lastWindowEndTime = 0L
    private var defaultLauncher: String? = null

    fun clearBuffer() {
        rollingBuffer.clear()
        lastWindowEndTime = 0L
        Log.d("ForegroundDetection", "Buffer and state cleared")
    }

    fun getCurrentForegroundApp(context: Context): String? {
        return try {
            updateRollingBuffer(context)
            val result = rollingBuffer.detectForegroundApp(context)

            Log.d("ForegroundDetection", "Detection result: $result")
            Log.d("ForegroundDetection", "Buffer state: ${rollingBuffer.getBufferState()}")

            result
        } catch (e: Exception) {
            Log.e("ForegroundDetection", "Detection failed: ${e.message}")
            null
        }
    }

    private fun updateRollingBuffer(context: Context) {
        val now = System.currentTimeMillis()

        // Calculate window boundaries
        val windowEndTime = now
        val windowStartTime = now - BufferConfig.WINDOW_SIZE

        // Skip if we've already processed this window recently (avoid duplicate processing)
        if (windowEndTime - lastWindowEndTime < BufferConfig.OVERLAP_SIZE) {
            return
        }

        // Query events for this window
        val eventWindow = getEventsInWindow(context, windowStartTime, windowEndTime)
        rollingBuffer.addWindow(eventWindow)

        lastWindowEndTime = windowEndTime
    }

    private fun getEventsInWindow(context: Context, startTime: Long, endTime: Long): EventWindow {
        return try {
            val usageManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return EventWindow(startTime, endTime, null, 0L)

            val events = usageManager.queryEvents(startTime, endTime)
            var currentForegroundApp: String? = null
            var lastEventTime = 0L

            // Process all events in the window
            while (events.hasNextEvent()) {
                val event = UsageEvents.Event()
                events.getNextEvent(event)

                when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED -> {
                        if (event.timeStamp >= lastEventTime) {
                            lastEventTime = event.timeStamp
                            currentForegroundApp = event.packageName
                        }
                    }
                    UsageEvents.Event.ACTIVITY_PAUSED -> {
                        if (event.packageName == currentForegroundApp &&
                            event.timeStamp >= lastEventTime) {
                            lastEventTime = event.timeStamp
                            currentForegroundApp = null
                        }
                    }
                }
            }

            // Filter out excluded packages but keep launchers for home detection
            val filteredApp = currentForegroundApp?.let { app ->
                if (EXCL_PACKAGES.contains(app) || app == context.packageName) {
                    // Keep launchers, filter others
                    if (HOME_INDICATORS.contains(app) || isLauncherApp(context, app)) {
                        app
                    } else {
                        null
                    }
                } else {
                    app
                }
            }

            Log.d("ForegroundDetection",
                "Window [${startTime}-${endTime}]: app=$filteredApp, eventTime=$lastEventTime")

            EventWindow(startTime, endTime, filteredApp, lastEventTime)

        } catch (e: SecurityException) {
            Log.e("ForegroundDetection", "Permission denied: ${e.message}")
            EventWindow(startTime, endTime, null, 0L)
        } catch (e: Exception) {
            Log.e("ForegroundDetection", "Events query failed: ${e.message}")
            EventWindow(startTime, endTime, null, 0L)
        }
    }

    fun isUserOnHomeScreen(context: Context): Boolean {
        return try {
            val foregroundApp = getCurrentForegroundApp(context)
            val onHome = foregroundApp == null

            Log.d("ForegroundDetection", "Home screen check: $onHome (foreground app: $foregroundApp)")
            onHome

        } catch (e: Exception) {
            Log.e("ForegroundDetection", "Home screen detection failed: ${e.message}")
            false
        }
    }

    fun isLauncherApp(context: Context, packageName: String): Boolean {
        return try {
            // Check cached result first
            if (packageName == defaultLauncher) return true

            // Check known indicators
            if (HOME_INDICATORS.contains(packageName)) return true

            // Query system for launcher apps
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
            }
            val pm = context.packageManager
            val launchers = pm.queryIntentActivities(intent, 0)
            val isLauncher = launchers.any { it.activityInfo.packageName == packageName }

            // Cache default launcher
            if (isLauncher && defaultLauncher == null) {
                val resolveInfo = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
                defaultLauncher = resolveInfo?.activityInfo?.packageName
            }

            isLauncher
        } catch (e: Exception) {
            Log.e("ForegroundDetection", "Launcher detection failed: ${e.message}")
            false
        }
    }

    fun requestUsageAccess(context: Context) {
        val i = android.content.Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS)
        i.flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
        context.startActivity(i)
    }
}
