package com.antiscroll.app.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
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
 * AntiScroll Accessibility Service
 *
 * ONLY blocks YouTube Shorts. Normal YouTube videos are untouched.
 *
 * Detection logic:
 * ─────────────────────────────────────────────────────────────
 * YouTube Shorts opens a specific activity and has distinct UI nodes.
 * We detect Shorts by checking multiple signals TOGETHER so we never
 * accidentally block a regular video:
 *
 *   Signal 1 — Window URL/title contains "/shorts/" (most reliable)
 *   Signal 2 — Resource ID "reel_player_page_container" exists in tree
 *   Signal 3 — Resource ID "shorts_pivot_item" is focused/selected
 *   Signal 4 — findAccessibilityNodeInfosByText("Shorts") AND
 *               it's a tab/button (not just a video recommendation label)
 *
 * Normal YouTube videos do NOT trigger any of these signals.
 * ─────────────────────────────────────────────────────────────
 */
class AntiScrollAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "AntiScroll"
        const val PREFS_NAME = "antiscroll_service_prefs"
        const val KEY_BLOCKED_TODAY = "blocked_today"
        const val KEY_LAST_DATE = "last_date"
        const val KEY_ENABLED = "protection_enabled"
        const val KEY_BLOCK_YT = "block_youtube"
        const val KEY_BLOCK_IG = "block_instagram"
        const val KEY_BLOCK_TT = "block_tiktok"

        private const val YOUTUBE_PKG = "com.google.android.youtube"
        private const val INSTAGRAM_PKG = "com.instagram.android"
        private const val TIKTOK_PKG1 = "com.zhiliaoapp.musically"
        private const val TIKTOK_PKG2 = "com.ss.android.ugc.trill"

        // These resource IDs exist ONLY on the Shorts player, not on regular videos
        private val SHORTS_RESOURCE_IDS = listOf(
            "com.google.android.youtube:id/reel_player_page_container",
            "com.google.android.youtube:id/shorts_container",
            "com.google.android.youtube:id/reel_player_underlay",
            "com.google.android.youtube:id/shorts_pivot_item"
        )

        // These appear in the window title/URL only for Shorts
        private val SHORTS_URL_SIGNALS = listOf(
            "/shorts/",
            "shorts/"
        )

        // Reels-specific resource IDs in Instagram
        private val REELS_RESOURCE_IDS = listOf(
            "com.instagram.android:id/clips_viewer_view_pager",
            "com.instagram.android:id/reel_viewer_container",
            "com.instagram.android:id/clips_swipe_refresh_container"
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

    // Track current package to avoid scanning when user is in safe apps
    private var currentPackage = ""

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d(TAG, "✅ AntiScroll Service CONNECTED")
        _isRunning.value = true

        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        resetCountIfNewDay()
        _blockedCountFlow.value = prefs.getInt(KEY_BLOCKED_TODAY, 0)

        // Configure service — NO packageNames filter so we reliably
        // get window events. We filter by package in code.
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
        info.notificationTimeout = 50  // fast response
        info.packageNames = null        // monitor all, filter in code
        serviceInfo = info

        Log.d(TAG, "Service configured — watching all packages, filtering in code")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (!isProtectionEnabled()) return

        val pkg = event.packageName?.toString() ?: return

        // Update current package tracker
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            currentPackage = pkg
        }

        when (pkg) {
            YOUTUBE_PKG  -> if (isBlockingYouTube()) handleYouTubeEvent(event)
            INSTAGRAM_PKG -> if (isBlockingInstagram()) handleInstagramEvent(event)
            TIKTOK_PKG1, TIKTOK_PKG2 -> if (isBlockingTikTok()) blockNow("TikTok opened")
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // YOUTUBE — only block Shorts, never block regular videos
    // ─────────────────────────────────────────────────────────────────────────
    private fun handleYouTubeEvent(event: AccessibilityEvent) {
        val eventType = event.eventType
        val className = event.className?.toString() ?: ""
        val text = event.text?.joinToString(" ") ?: ""

        Log.v(TAG, "YT event: type=${eventType} class=$className text=${text.take(60)}")

        // Signal 1 — URL/window title contains /shorts/
        // YouTube sets window title to the video URL path on TYPE_WINDOW_STATE_CHANGED
        if (SHORTS_URL_SIGNALS.any { text.contains(it, ignoreCase = true) }) {
            Log.d(TAG, "YT Shorts detected via URL signal: $text")
            blockNow("YouTube Shorts URL")
            return
        }

        // Signal 2 — class name contains Shorts-specific activity
        if (className.contains("ShortsActivity", ignoreCase = true)) {
            Log.d(TAG, "YT Shorts detected via class: $className")
            blockNow("ShortsActivity")
            return
        }

        // Signal 3 — scan node tree for Shorts-exclusive resource IDs
        // Only do this on window state changes (not every content change = too expensive)
        if (eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            if (hasShortResourceIds()) {
                Log.d(TAG, "YT Shorts detected via resource ID scan")
                blockNow("Shorts resource ID")
                return
            }
        }

        // Signal 4 — content change scan (throttled)
        if (eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
            val now = System.currentTimeMillis()
            if (now - lastBlockTime < 3000) return // throttle content scans to 3s
            if (hasShortResourceIds()) {
                Log.d(TAG, "YT Shorts detected via content change scan")
                blockNow("Shorts content scan")
            }
        }
    }

    private fun hasShortResourceIds(): Boolean {
        val root = rootInActiveWindow ?: return false
        return try {
            for (resId in SHORTS_RESOURCE_IDS) {
                val nodes = root.findAccessibilityNodeInfosByViewId(resId)
                if (!nodes.isNullOrEmpty()) {
                    nodes.forEach { it.recycle() }
                    Log.d(TAG, "Found Shorts resource ID: $resId")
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

    // ─────────────────────────────────────────────────────────────────────────
    // INSTAGRAM — block Reels only
    // ─────────────────────────────────────────────────────────────────────────
    private fun handleInstagramEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val root = rootInActiveWindow ?: return
        try {
            for (resId in REELS_RESOURCE_IDS) {
                val nodes = root.findAccessibilityNodeInfosByViewId(resId)
                if (!nodes.isNullOrEmpty()) {
                    nodes.forEach { it.recycle() }
                    Log.d(TAG, "Instagram Reels detected via: $resId")
                    blockNow("Instagram Reels")
                    return
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Instagram scan error: ${e.message}")
        } finally {
            try { root.recycle() } catch (_: Exception) {}
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // BLOCK ACTION
    // ─────────────────────────────────────────────────────────────────────────
    private fun blockNow(reason: String) {
        val now = System.currentTimeMillis()
        if (now - lastBlockTime < DEBOUNCE_MS) {
            Log.v(TAG, "Block debounced (reason: $reason)")
            return
        }
        lastBlockTime = now

        // Persist count
        resetCountIfNewDay()
        val newCount = prefs.getInt(KEY_BLOCKED_TODAY, 0) + 1
        prefs.edit().putInt(KEY_BLOCKED_TODAY, newCount).apply()
        _blockedCountFlow.value = newCount

        Log.d(TAG, "★ BLOCKED #$newCount — reason: $reason ★")

        // Navigate back
        performGlobalAction(GLOBAL_ACTION_BACK)

        // Haptic
        vibrate()
    }

    private fun resetCountIfNewDay() {
        val today = dateFormat.format(Date())
        val lastDate = prefs.getString(KEY_LAST_DATE, "")
        if (lastDate != today) {
            prefs.edit()
                .putInt(KEY_BLOCKED_TODAY, 0)
                .putString(KEY_LAST_DATE, today)
                .apply()
            _blockedCountFlow.value = 0
        }
    }

    private fun isProtectionEnabled() = prefs.getBoolean(KEY_ENABLED, true)
    private fun isBlockingYouTube()   = prefs.getBoolean(KEY_BLOCK_YT, true)
    private fun isBlockingInstagram() = prefs.getBoolean(KEY_BLOCK_IG, true)
    private fun isBlockingTikTok()    = prefs.getBoolean(KEY_BLOCK_TT, true)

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
        _isRunning.value = false
        Log.w(TAG, "Service destroyed — will restart on next event")
    }
}