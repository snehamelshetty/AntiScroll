package com.antiscroll.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AppState(
    val isProtectionEnabled: Boolean = false,
    val isAccessibilityEnabled: Boolean = false,
    val shortsBlockedToday: Int = 0,
    val minutesSaved: Int = 0,
    val focusStreak: Int = 0,
    val currentQuote: String = "Every second you scroll, your dreams wait.",
    val minutesUntilNextQuote: Int = 9,
    // Real weekly data — all zeros until user actually blocks things
    val weeklyStats: List<Int> = listOf(0, 0, 0, 0, 0, 0, 0),
    val blockYouTubeShorts: Boolean = true,
    val blockInstagramReels: Boolean = true,
    val blockTikTok: Boolean = true,
    val quotesEnabled: Boolean = true,
    val hapticEnabled: Boolean = true,
    val emergencyBypassActive: Boolean = false,
)

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "antiscroll_prefs")

object PrefsKeys {
    val PROTECTION_ENABLED   = booleanPreferencesKey("protection_enabled")
    val SHORTS_BLOCKED_TODAY = intPreferencesKey("shorts_blocked_today")
    val MINUTES_SAVED        = intPreferencesKey("minutes_saved")
    val FOCUS_STREAK         = intPreferencesKey("focus_streak")
    val BLOCK_YOUTUBE        = booleanPreferencesKey("block_youtube")
    val BLOCK_INSTAGRAM      = booleanPreferencesKey("block_instagram")
    val BLOCK_TIKTOK         = booleanPreferencesKey("block_tiktok")
    val QUOTES_ENABLED       = booleanPreferencesKey("quotes_enabled")
    val HAPTIC_ENABLED       = booleanPreferencesKey("haptic_enabled")
    // Store as "mon,tue,wed,thu,fri,sat,sun" — real values, reset weekly
    val WEEKLY_STATS         = stringPreferencesKey("weekly_stats")
    val LAST_RESET_DATE      = stringPreferencesKey("last_reset_date")
    val LAST_WEEK_DATE       = stringPreferencesKey("last_week_date")
}

class UserPreferences(private val context: Context) {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val weekFormat = SimpleDateFormat("w-yyyy", Locale.getDefault()) // week number

    val preferencesFlow: Flow<AppState> = context.dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs ->
            // Auto-reset today's count if it's a new day
            val today = dateFormat.format(Date())
            val lastReset = prefs[PrefsKeys.LAST_RESET_DATE] ?: ""
            val blockedToday = if (lastReset == today) {
                prefs[PrefsKeys.SHORTS_BLOCKED_TODAY] ?: 0
            } else {
                0 // new day — real count starts at 0
            }

            val weeklyStr = prefs[PrefsKeys.WEEKLY_STATS] ?: "0,0,0,0,0,0,0"
            val weekly = weeklyStr.split(",").mapNotNull { it.toIntOrNull() }
                .let { if (it.size == 7) it else List(7) { 0 } }

            AppState(
                isProtectionEnabled   = prefs[PrefsKeys.PROTECTION_ENABLED] ?: false,
                shortsBlockedToday    = blockedToday,
                minutesSaved          = prefs[PrefsKeys.MINUTES_SAVED] ?: 0,
                focusStreak           = prefs[PrefsKeys.FOCUS_STREAK] ?: 0,
                weeklyStats           = weekly,
                blockYouTubeShorts    = prefs[PrefsKeys.BLOCK_YOUTUBE] ?: true,
                blockInstagramReels   = prefs[PrefsKeys.BLOCK_INSTAGRAM] ?: true,
                blockTikTok           = prefs[PrefsKeys.BLOCK_TIKTOK] ?: true,
                quotesEnabled         = prefs[PrefsKeys.QUOTES_ENABLED] ?: true,
                hapticEnabled         = prefs[PrefsKeys.HAPTIC_ENABLED] ?: true,
            )
        }

    suspend fun setProtectionEnabled(v: Boolean) =
        context.dataStore.edit { it[PrefsKeys.PROTECTION_ENABLED] = v }

    /**
     * Called whenever the accessibility service blocks a Short.
     * Increments today's counter, updates today's slot in weekly stats,
     * and resets if it's a new day.
     */
    suspend fun incrementShortsBlocked() = context.dataStore.edit { prefs ->
        val today = dateFormat.format(Date())
        val lastReset = prefs[PrefsKeys.LAST_RESET_DATE] ?: ""

        // Reset today's count on new day
        val currentCount = if (lastReset == today) {
            (prefs[PrefsKeys.SHORTS_BLOCKED_TODAY] ?: 0)
        } else {
            0
        }
        val newCount = currentCount + 1
        prefs[PrefsKeys.SHORTS_BLOCKED_TODAY] = newCount
        prefs[PrefsKeys.LAST_RESET_DATE] = today

        // Update minutes saved (avg 7 min per Short avoided)
        prefs[PrefsKeys.MINUTES_SAVED] = (prefs[PrefsKeys.MINUTES_SAVED] ?: 0) + 7

        // Update weekly slot — day of week 0=Mon..6=Sun
        val dayOfWeek = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK)
        // Calendar: 1=Sun,2=Mon..7=Sat → remap to 0=Mon..6=Sun
        val slot = when (dayOfWeek) {
            java.util.Calendar.MONDAY    -> 0
            java.util.Calendar.TUESDAY   -> 1
            java.util.Calendar.WEDNESDAY -> 2
            java.util.Calendar.THURSDAY  -> 3
            java.util.Calendar.FRIDAY    -> 4
            java.util.Calendar.SATURDAY  -> 5
            java.util.Calendar.SUNDAY    -> 6
            else                         -> 6
        }

        // Check if we need to reset weekly stats (new week)
        val thisWeek = weekFormat.format(Date())
        val lastWeek = prefs[PrefsKeys.LAST_WEEK_DATE] ?: ""
        val weeklyStr = if (lastWeek == thisWeek) {
            prefs[PrefsKeys.WEEKLY_STATS] ?: "0,0,0,0,0,0,0"
        } else {
            "0,0,0,0,0,0,0" // new week — reset
        }
        prefs[PrefsKeys.LAST_WEEK_DATE] = thisWeek

        val weekly = weeklyStr.split(",").mapNotNull { it.toIntOrNull() }
            .let { if (it.size == 7) it.toMutableList() else MutableList(7) { 0 } }
        weekly[slot] = newCount
        prefs[PrefsKeys.WEEKLY_STATS] = weekly.joinToString(",")

        // Update streak
        if (lastReset != today) {
            // First block of a new day = streak continues
            val yesterday = dateFormat.format(Date(System.currentTimeMillis() - 86_400_000))
            val streak = if (lastReset == yesterday) {
                (prefs[PrefsKeys.FOCUS_STREAK] ?: 0) + 1
            } else if (lastReset.isEmpty()) {
                1
            } else {
                1 // streak broken, restart
            }
            prefs[PrefsKeys.FOCUS_STREAK] = streak
        }
    }

    suspend fun setBlockYouTube(v: Boolean)   = context.dataStore.edit { it[PrefsKeys.BLOCK_YOUTUBE] = v }
    suspend fun setBlockInstagram(v: Boolean) = context.dataStore.edit { it[PrefsKeys.BLOCK_INSTAGRAM] = v }
    suspend fun setBlockTikTok(v: Boolean)    = context.dataStore.edit { it[PrefsKeys.BLOCK_TIKTOK] = v }
    suspend fun setQuotesEnabled(v: Boolean)  = context.dataStore.edit { it[PrefsKeys.QUOTES_ENABLED] = v }
    suspend fun setHapticEnabled(v: Boolean)  = context.dataStore.edit { it[PrefsKeys.HAPTIC_ENABLED] = v }

    suspend fun resetStatistics() = context.dataStore.edit { prefs ->
        prefs[PrefsKeys.SHORTS_BLOCKED_TODAY] = 0
        prefs[PrefsKeys.MINUTES_SAVED] = 0
        prefs[PrefsKeys.FOCUS_STREAK] = 0
        prefs[PrefsKeys.WEEKLY_STATS] = "0,0,0,0,0,0,0"
        prefs[PrefsKeys.LAST_RESET_DATE] = ""
    }
}