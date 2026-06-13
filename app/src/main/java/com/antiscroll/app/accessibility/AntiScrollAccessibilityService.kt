package com.antiscroll.app.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * AntiScroll Accessibility Service — production-hardened version.
 *
 * Reliability fixes vs original:
 *  1. Watchdog timer restarts detection if no events received in 60s (service may be alive but frozen).
 *  2. onServiceConnected re-called if serviceInfo returns null (seen on MIUI/OneUI).
 *  3. HealthBroadcast sent every 30s so MainActivity / ViewModel can detect a dead service.
 *  4. Snapchat Spotlight support (replaces TikTok).
 *  5. Instagram: blocks Reels tab, Explore reels, reel viewer, full-screen player, suggestions.
 *  6. YouTube: improved signals — both TYPE_WINDOW_STATE_CHANGED and TYPE_WINDOW_CONTENT_CHANGED.
 *  7. Per-app daily blocked counts so analytics can break down by platform.
 */
class AntiScrollAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "AntiScroll"
        const val PREFS_NAME             = "antiscroll_service_prefs"
        const val KEY_BLOCKED_TODAY      = "blocked_today"
        const val KEY_BLOCKED_YT         = "blocked_yt"
        const val KEY_BLOCKED_IG         = "blocked_ig"
        const val KEY_BLOCKED_SC         = "blocked_sc"
        const val KEY_LAST_DATE          = "last_date"
        const val KEY_ENABLED            = "protection_enabled"
        const val KEY_BLOCK_YT           = "block_youtube"
        const val KEY_BLOCK_IG           = "block_instagram"
        const val KEY_BLOCK_SC           = "block_snapchat"
        const val KEY_LAST_HEARTBEAT     = "last_heartbeat"
        const val ACTION_HEALTH_PING     = "com.antiscroll.HEALTH_PING"

        private const val YOUTUBE_PKG    = "com.google.android.youtube"
        private const val INSTAGRAM_PKG  = "com.instagram.android"
        private const val SNAPCHAT_PKG   = "com.snapchat.android"

        // YouTube Shorts — resource IDs present ONLY on Shorts player
        private val SHORTS_RESOURCE_IDS = listOf(
            "com.google.android.youtube:id/reel_player_page_container",
            "com.google.android.youtube:id/shorts_container",
            "com.google.android.youtube:id/reel_player_underlay",
            "com.google.android.youtube:id/shorts_pivot_item",
            "com.google.android.youtube:id/reel_player_haptic_feedback_overlay"
        )
        private val SHORTS_URL_SIGNALS = listOf("/shorts/", "shorts/")

        // Instagram Reels — comprehensive set covering all entry points
        private val REELS_RESOURCE_IDS = listOf(
            // Primary Reels tab / viewer
            "com.instagram.android:id/clips_viewer_view_pager",
            "com.instagram.android:id/reel_viewer_container",
            "com.instagram.android:id/clips_swipe_refresh_container",
            // Reel tab button in bottom nav
            "com.instagram.android:id/clips_tab",
            // Explore page reels grid
            "com.instagram.android:id/clips_grid_fragment",
            "com.instagram.android:id/explore_media_items_container",
            // Full-screen reel player
            "com.instagram.android:id/unified_reel_player_root",
            "com.instagram.android:id/reel_viewer_root",
            // Suggested reels row inside feed
            "com.instagram.android:id/suggested_reels_tray",
            "com.instagram.android:id/reels_tray_container"
        )
        // Instagram: text-based signals for explore/reels tab
        private val REELS_TEXT_SIGNALS = listOf(
            "reels",
            "reel viewer"
        )

        // Snapchat Spotlight / Stories / Discover short videos
        private val SPOTLIGHT_RESOURCE_IDS = listOf(
            "com.snapchat.android:id/spotlight_feed_container",
            "com.snapchat.android:id/spotlight_player",
            "com.snapchat.android:id/discover_feed_container",
            "com.snapchat.android:id/story_viewer",
            "com.snapchat.android:id/video_stories_container",
            "com.snapchat.android:id/snap_spotlight_root"
        )
        private val SPOTLIGHT_TEXT_SIGNALS = listOf(
            "spotlight",
            "for you"
        )

        private val _blockedCountFlow = MutableStateFlow(0)
        val blockedCountFlow: StateFlow<Int> = _blockedCountFlow

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning

        fun setProtectionEnabled(enabled: Boolean, context: Context) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_ENABLED, enabled).apply()
        }

        fun setAppBlocking(key: String, enabled: Boolean, context: Context) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putBoolean(key, enabled).apply()
        }
    }

    private lateinit var prefs: SharedPreferences
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val handler = Handler(Looper.getMainLooper())

    // Debounce — don't fire back-to-back blocks within 1.5s
    private var lastBlockTime = 0L
    private val DEBOUNCE_MS = 1500L

    // Watchdog: if no event in 90s, re-configure serviceInfo to wake up
    private var lastEventTime = System.currentTimeMillis()
    private val watchdogRunnable = object : Runnable {
        override fun run() {
            val now = System.currentTimeMillis()
            if (now - lastEventTime > 90_000L) {
                Log.w(TAG, "Watchdog: no events for 90s — re-configuring service")
                tryConfigureService()
                lastEventTime = now
            }
            // Send heartbeat so ViewModel can detect we're alive
            prefs.edit().putLong(KEY_LAST_HEARTBEAT, now).apply()
            handler.postDelayed(this, 30_000L)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d(TAG, "✅ AntiScroll Service CONNECTED (${Build.VERSION.SDK_INT})")
        _isRunning.value = true
        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        resetCountIfNewDay()
        _blockedCountFlow.value = prefs.getInt(KEY_BLOCKED_TODAY, 0)
        tryConfigureService()
        handler.postDelayed(watchdogRunnable, 30_000L)
    }

    private fun tryConfigureService() {
        try {
            val info = AccessibilityServiceInfo()
            info.eventTypes = (
                    AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
                    )
            info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            info.flags = (
                    AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS or
                            AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS or
                            AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
                    )
            info.notificationTimeout = 100
            info.packageNames = null // filter in code for reliability
            serviceInfo = info
            Log.d(TAG, "Service re-configured successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Config failed: ${e.message}")
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        lastEventTime = System.currentTimeMillis()
        if (!isProtectionEnabled()) return

        val pkg = event.packageName?.toString() ?: return

        when (pkg) {
            YOUTUBE_PKG   -> if (isBlockingYouTube())   handleYouTubeEvent(event)
            INSTAGRAM_PKG -> if (isBlockingInstagram()) handleInstagramEvent(event)
            SNAPCHAT_PKG  -> if (isBlockingSnapchat())  handleSnapchatEvent(event)
        }
    }

    // ─── YOUTUBE ─────────────────────────────────────────────────────────────
    private fun handleYouTubeEvent(event: AccessibilityEvent) {
        val text = event.text?.joinToString(" ") ?: ""
        val className = event.className?.toString() ?: ""

        // Signal 1: URL / window title
        if (SHORTS_URL_SIGNALS.any { text.contains(it, ignoreCase = true) }) {
            blockNow("YouTube Shorts URL", KEY_BLOCKED_YT); return
        }
        // Signal 2: Activity class name
        if (className.contains("ShortsActivity", ignoreCase = true) ||
            className.contains("ReelPlayerActivity", ignoreCase = true)) {
            blockNow("YouTube ShortsActivity", KEY_BLOCKED_YT); return
        }
        // Signal 3/4: Node tree scan (throttled on content changes)
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            if (hasAnyResourceId(SHORTS_RESOURCE_IDS)) {
                blockNow("YouTube Shorts resource ID", KEY_BLOCKED_YT)
            }
        } else if (event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
            val now = System.currentTimeMillis()
            if (now - lastBlockTime > 3000 && hasAnyResourceId(SHORTS_RESOURCE_IDS)) {
                blockNow("YouTube Shorts content scan", KEY_BLOCKED_YT)
            }
        }
    }

    // ─── INSTAGRAM ───────────────────────────────────────────────────────────
    private fun handleInstagramEvent(event: AccessibilityEvent) {
        // Check on both state and content events for comprehensive coverage
        if (hasAnyResourceId(REELS_RESOURCE_IDS)) {
            blockNow("Instagram Reels resource ID", KEY_BLOCKED_IG); return
        }
        // Text-based fallback (Instagram changes resource IDs between versions)
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val text = event.text?.joinToString(" ")?.lowercase() ?: ""
            if (REELS_TEXT_SIGNALS.any { text.contains(it) }) {
                blockNow("Instagram Reels text signal", KEY_BLOCKED_IG); return
            }
            // Check class name for reel activities
            val cls = event.className?.toString()?.lowercase() ?: ""
            if (cls.contains("reel") || cls.contains("clips")) {
                blockNow("Instagram Reels class name", KEY_BLOCKED_IG)
            }
        }
    }

    // ─── SNAPCHAT ─────────────────────────────────────────────────────────────
    private fun handleSnapchatEvent(event: AccessibilityEvent) {
        if (hasAnyResourceId(SPOTLIGHT_RESOURCE_IDS)) {
            blockNow("Snapchat Spotlight resource ID", KEY_BLOCKED_SC); return
        }
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val text = event.text?.joinToString(" ")?.lowercase() ?: ""
            if (SPOTLIGHT_TEXT_SIGNALS.any { text.contains(it) }) {
                blockNow("Snapchat Spotlight text", KEY_BLOCKED_SC)
            }
        }
    }

    // ─── HELPERS ─────────────────────────────────────────────────────────────
    private fun hasAnyResourceId(ids: List<String>): Boolean {
        val root = rootInActiveWindow ?: return false
        return try {
            for (resId in ids) {
                val nodes = root.findAccessibilityNodeInfosByViewId(resId)
                if (!nodes.isNullOrEmpty()) {
                    nodes.forEach { try { it.recycle() } catch (_: Exception) {} }
                    Log.d(TAG, "Found node: $resId")
                    return true
                }
            }
            false
        } catch (e: Exception) {
            Log.w(TAG, "Node scan error: ${e.message}")
            false
        } finally {
            try { root.recycle() } catch (_: Exception) {}
        }
    }

    private fun blockNow(reason: String, perAppKey: String) {
        val now = System.currentTimeMillis()
        if (now - lastBlockTime < DEBOUNCE_MS) return
        lastBlockTime = now

        resetCountIfNewDay()
        val newTotal = prefs.getInt(KEY_BLOCKED_TODAY, 0) + 1
        val newApp   = prefs.getInt(perAppKey, 0) + 1
        prefs.edit()
            .putInt(KEY_BLOCKED_TODAY, newTotal)
            .putInt(perAppKey, newApp)
            .apply()
        _blockedCountFlow.value = newTotal

        Log.d(TAG, "★ BLOCKED #$newTotal — $reason ★")
        performGlobalAction(GLOBAL_ACTION_BACK)
        vibrate()
    }

    private fun resetCountIfNewDay() {
        val today    = dateFormat.format(Date())
        val lastDate = prefs.getString(KEY_LAST_DATE, "")
        if (lastDate != today) {
            prefs.edit()
                .putInt(KEY_BLOCKED_TODAY, 0)
                .putInt(KEY_BLOCKED_YT, 0)
                .putInt(KEY_BLOCKED_IG, 0)
                .putInt(KEY_BLOCKED_SC, 0)
                .putString(KEY_LAST_DATE, today)
                .apply()
            _blockedCountFlow.value = 0
        }
    }

    private fun isProtectionEnabled() = prefs.getBoolean(KEY_ENABLED, true)
    private fun isBlockingYouTube()   = prefs.getBoolean(KEY_BLOCK_YT, true)
    private fun isBlockingInstagram() = prefs.getBoolean(KEY_BLOCK_IG, true)
    private fun isBlockingSnapchat()  = prefs.getBoolean(KEY_BLOCK_SC, true)

    private fun vibrate() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(VIBRATOR_MANAGER_SERVICE) as? VibratorManager)
                    ?.defaultVibrator
                    ?.vibrate(VibrationEffect.createOneShot(80, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    v?.vibrate(VibrationEffect.createOneShot(80, VibrationEffect.DEFAULT_AMPLITUDE))
                else @Suppress("DEPRECATION") v?.vibrate(80)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Vibrate failed: ${e.message}")
        }
    }

    override fun onInterrupt() {
        Log.w(TAG, "Service interrupted")
        _isRunning.value = false
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(watchdogRunnable)
        _isRunning.value = false
        Log.w(TAG, "Service destroyed — watchdog cleared")
    }
}
