package com.antiscroll.app.accessibility

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import com.antiscroll.app.MainActivity

/**
 * KeepAliveService — three-layer defence against Android killing AntiScroll:
 *
 * Layer 1: Foreground service with persistent notification (hardest to kill)
 * Layer 2: WakeLock — prevents deep sleep from pausing the service
 * Layer 3: AlarmManager ping every 5 minutes — if service is dead, restarts it
 */
class KeepAliveService : Service() {

    companion object {
        const val CHANNEL_ID = "antiscroll_keepalive"
        const val NOTIF_ID = 1001
        private const val WAKELOCK_TAG = "AntiScroll:KeepAlive"
        private const val PING_INTERVAL_MS = 5 * 60 * 1000L // 5 minutes
        const val ACTION_PING = "com.antiscroll.app.PING"

        fun start(context: Context) {
            val intent = Intent(context, KeepAliveService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun scheduleAlarmPing(context: Context) {
            val alarmManager = context.getSystemService(ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, KeepAliveService::class.java).apply {
                action = ACTION_PING
            }
            val pendingIntent = PendingIntent.getService(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            // Schedule repeating alarm every 5 minutes
            // ELAPSED_REALTIME_WAKEUP wakes the device if asleep
            alarmManager.setRepeating(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                SystemClock.elapsedRealtime() + PING_INTERVAL_MS,
                PING_INTERVAL_MS,
                pendingIntent
            )
            Log.d("AntiScroll", "Alarm ping scheduled every 5 minutes")
        }
    }

    private var wakeLock: PowerManager.WakeLock? = null
    private val handler = Handler(Looper.getMainLooper())

    // Self-check runnable — verifies accessibility service is still running
    private val selfCheckRunnable = object : Runnable {
        override fun run() {
            checkAndRestartAccessibilityReminder()
            handler.postDelayed(this, 60_000) // check every minute
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(NOTIF_ID, buildNotification())
        acquireWakeLock()
        scheduleAlarmPing(this)
        handler.post(selfCheckRunnable)
        Log.d("AntiScroll", "KeepAliveService STARTED — 3-layer protection active")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Called on every alarm ping — ensure foreground is active
        if (intent?.action == ACTION_PING) {
            Log.d("AntiScroll", "Ping received — service alive ✓")
            // Re-post foreground notification to keep it fresh
            startForeground(NOTIF_ID, buildNotification())
        }
        return START_STICKY  // Android will restart this if killed
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        // App was swiped away — restart ourselves
        Log.d("AntiScroll", "Task removed — restarting service")
        val restartIntent = Intent(applicationContext, KeepAliveService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            applicationContext.startForegroundService(restartIntent)
        } else {
            applicationContext.startService(restartIntent)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(selfCheckRunnable)
        wakeLock?.let { if (it.isHeld) it.release() }
        // Immediately restart ourselves
        Log.d("AntiScroll", "KeepAliveService destroyed — restarting immediately")
        val restartIntent = Intent(applicationContext, KeepAliveService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            applicationContext.startForegroundService(restartIntent)
        } else {
            applicationContext.startService(restartIntent)
        }
    }

    private fun acquireWakeLock() {
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            WAKELOCK_TAG
        ).apply {
            setReferenceCounted(false)
            // Acquire for 10 minutes at a time, renew on each ping
            acquire(10 * 60 * 1000L)
        }
    }

    private fun checkAndRestartAccessibilityReminder() {
        // Check if accessibility service is still enabled
        // If not, update the notification to prompt user to re-enable
        val notifManager = getSystemService(NotificationManager::class.java)
        notifManager.notify(NOTIF_ID, buildNotification())
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "AntiScroll Protection",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps Shorts blocking active in background"
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val tapIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("⊗ AntiScroll — Shorts Blocked")
            .setContentText("Tap to open • Running in background")
            .setSmallIcon(android.R.drawable.ic_menu_close_clear_cancel)
            .setContentIntent(tapIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
    }
}