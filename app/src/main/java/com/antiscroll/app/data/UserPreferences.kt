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
import java.util.Calendar
import java.util.Date
import java.util.Locale

// ─────────────────────────────────────────────────────────────────────────────
// Data models
// ─────────────────────────────────────────────────────────────────────────────

/** One entry per calendar day — persisted as a Room entity (see DailyStatsEntity). */
data class DailyRecord(
    val dateStr: String,         // "yyyy-MM-dd"
    val blocked: Int,
    val minutesSaved: Int,
    val youtubeBlocked: Int,
    val instagramBlocked: Int,
    val snapchatBlocked: Int
)

data class StreakInfo(
    val currentStreak: Int,
    val level: Int,              // floor(streak / 21)
    val daysToNextLevel: Int,
    val progressFraction: Float, // 0..1 within current 21-day cycle
    val message: String
)

data class AppState(
    val isProtectionEnabled: Boolean = false,
    val isAccessibilityEnabled: Boolean = false,
    val shortsBlockedToday: Int = 0,
    val minutesSaved: Int = 0,
    val focusStreak: Int = 0,
    val currentQuote: String = "Every second you scroll, your dreams wait.",
    val minutesUntilNextQuote: Int = 9,
    // Real 7-day data Mon..Sun of current week
    val weeklyStats: List<Int> = List(7) { 0 },
    val weeklyDates: List<String> = List(7) { "" }, // "Mon\n12", "Tue\n13" …
    val blockYouTubeShorts: Boolean = true,
    val blockInstagramReels: Boolean = true,
    val blockSnapchat: Boolean = true,
    val quotesEnabled: Boolean = true,
    val hapticEnabled: Boolean = true,
    val emergencyBypassActive: Boolean = false,
    val streakInfo: StreakInfo = StreakInfo(0, 0, 21, 0f, "Start your streak today!"),
    val serviceAlive: Boolean = false,
)

// ─────────────────────────────────────────────────────────────────────────────
// DataStore
// ─────────────────────────────────────────────────────────────────────────────

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "antiscroll_prefs")

object PrefsKeys {
    val PROTECTION_ENABLED   = booleanPreferencesKey("protection_enabled")
    val SHORTS_BLOCKED_TODAY = intPreferencesKey("shorts_blocked_today")
    val MINUTES_SAVED        = intPreferencesKey("minutes_saved")
    val FOCUS_STREAK         = intPreferencesKey("focus_streak")
    val STREAK_START_DATE    = stringPreferencesKey("streak_start_date")
    val LAST_PROTECTION_DATE = stringPreferencesKey("last_protection_date") // last date protection was ON
    val BLOCK_YOUTUBE        = booleanPreferencesKey("block_youtube")
    val BLOCK_INSTAGRAM      = booleanPreferencesKey("block_instagram")
    val BLOCK_SNAPCHAT       = booleanPreferencesKey("block_snapchat")
    val QUOTES_ENABLED       = booleanPreferencesKey("quotes_enabled")
    val HAPTIC_ENABLED       = booleanPreferencesKey("haptic_enabled")
    // 7 ints comma-separated — current week Mon..Sun
    val WEEKLY_STATS         = stringPreferencesKey("weekly_stats")
    val WEEKLY_DATES         = stringPreferencesKey("weekly_dates")
    val LAST_RESET_DATE      = stringPreferencesKey("last_reset_date")
    val LAST_WEEK_KEY        = stringPreferencesKey("last_week_key")   // "w-yyyy" format
}

class UserPreferences(private val context: Context) {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val weekKey    = SimpleDateFormat("w-yyyy",     Locale.getDefault())
    private val dayLabel   = SimpleDateFormat("EEE",        Locale.getDefault()) // "Mon"
    private val dayNum     = SimpleDateFormat("d",          Locale.getDefault()) // "12"

    val preferencesFlow: Flow<AppState> = context.dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs ->
            val today    = dateFormat.format(Date())
            val lastReset = prefs[PrefsKeys.LAST_RESET_DATE] ?: ""
            val blockedToday = if (lastReset == today) prefs[PrefsKeys.SHORTS_BLOCKED_TODAY] ?: 0 else 0
            val minutesSaved = prefs[PrefsKeys.MINUTES_SAVED] ?: 0

            // Weekly stats — 7 slots Mon..Sun with real dates
            val weeklyStr   = prefs[PrefsKeys.WEEKLY_STATS] ?: "0,0,0,0,0,0,0"
            val weeklyDatesStr = prefs[PrefsKeys.WEEKLY_DATES] ?: buildWeekDates()
            val weekly = weeklyStr.split(",").mapNotNull { it.toIntOrNull() }
                .let { if (it.size == 7) it else List(7) { 0 } }
            val weeklyDates = weeklyDatesStr.split("|")
                .let { if (it.size == 7) it else buildWeekDates().split("|") }

            // Streak
            val streakDays = prefs[PrefsKeys.FOCUS_STREAK] ?: 0
            val streakInfo = computeStreakInfo(streakDays)

            AppState(
                isProtectionEnabled = prefs[PrefsKeys.PROTECTION_ENABLED] ?: false,
                shortsBlockedToday  = blockedToday,
                minutesSaved        = minutesSaved,
                focusStreak         = streakDays,
                weeklyStats         = weekly,
                weeklyDates         = weeklyDates,
                blockYouTubeShorts  = prefs[PrefsKeys.BLOCK_YOUTUBE]    ?: true,
                blockInstagramReels = prefs[PrefsKeys.BLOCK_INSTAGRAM]  ?: true,
                blockSnapchat       = prefs[PrefsKeys.BLOCK_SNAPCHAT]   ?: true,
                quotesEnabled       = prefs[PrefsKeys.QUOTES_ENABLED]   ?: true,
                hapticEnabled       = prefs[PrefsKeys.HAPTIC_ENABLED]   ?: true,
                streakInfo          = streakInfo,
            )
        }

    // ── STREAK ──────────────────────────────────────────────────────────────

    /**
     * Called by ViewModel once per day when protection is ON.
     * Advances streak; breaks it if a day was missed.
     */
    suspend fun tickStreakIfProtectionOn() = context.dataStore.edit { prefs ->
        val today     = dateFormat.format(Date())
        val lastDate  = prefs[PrefsKeys.LAST_PROTECTION_DATE] ?: ""
        if (lastDate == today) return@edit // already ticked today

        val yesterday = dateFormat.format(Date(System.currentTimeMillis() - 86_400_000L))
        val current   = prefs[PrefsKeys.FOCUS_STREAK] ?: 0
        val newStreak = when {
            lastDate == yesterday -> current + 1   // consecutive day ✓
            lastDate.isEmpty()    -> 1             // first day ever
            else                  -> 1             // gap detected — reset
        }
        prefs[PrefsKeys.FOCUS_STREAK]         = newStreak
        prefs[PrefsKeys.LAST_PROTECTION_DATE] = today
    }

    suspend fun breakStreak() = context.dataStore.edit { prefs ->
        prefs[PrefsKeys.FOCUS_STREAK]         = 0
        prefs[PrefsKeys.LAST_PROTECTION_DATE] = ""
    }

    // ── BLOCKING COUNTER ────────────────────────────────────────────────────

    suspend fun incrementShortsBlocked() = context.dataStore.edit { prefs ->
        val today     = dateFormat.format(Date())
        val lastReset = prefs[PrefsKeys.LAST_RESET_DATE] ?: ""
        val current   = if (lastReset == today) prefs[PrefsKeys.SHORTS_BLOCKED_TODAY] ?: 0 else 0
        val newCount  = current + 1

        prefs[PrefsKeys.SHORTS_BLOCKED_TODAY] = newCount
        prefs[PrefsKeys.LAST_RESET_DATE]      = today
        prefs[PrefsKeys.MINUTES_SAVED]        = (prefs[PrefsKeys.MINUTES_SAVED] ?: 0) + 7

        // Update current week's daily slot
        val thisWeek = weekKey.format(Date())
        val lastWeek = prefs[PrefsKeys.LAST_WEEK_KEY] ?: ""
        val baseStr  = if (lastWeek == thisWeek) prefs[PrefsKeys.WEEKLY_STATS] ?: "0,0,0,0,0,0,0"
        else "0,0,0,0,0,0,0"
        if (lastWeek != thisWeek) {
            prefs[PrefsKeys.WEEKLY_DATES] = buildWeekDates()
        }
        prefs[PrefsKeys.LAST_WEEK_KEY] = thisWeek

        val slot = todaySlot()
        val arr  = baseStr.split(",").mapNotNull { it.toIntOrNull() }
            .let { if (it.size == 7) it.toMutableList() else MutableList(7) { 0 } }
        arr[slot] = newCount
        prefs[PrefsKeys.WEEKLY_STATS] = arr.joinToString(",")
    }

    // ── SETTINGS ────────────────────────────────────────────────────────────

    suspend fun setProtectionEnabled(v: Boolean) =
        context.dataStore.edit { it[PrefsKeys.PROTECTION_ENABLED] = v }

    suspend fun setBlockYouTube(v: Boolean)    = context.dataStore.edit { it[PrefsKeys.BLOCK_YOUTUBE]    = v }
    suspend fun setBlockInstagram(v: Boolean)  = context.dataStore.edit { it[PrefsKeys.BLOCK_INSTAGRAM]  = v }
    suspend fun setBlockSnapchat(v: Boolean)   = context.dataStore.edit { it[PrefsKeys.BLOCK_SNAPCHAT]   = v }
    suspend fun setQuotesEnabled(v: Boolean)   = context.dataStore.edit { it[PrefsKeys.QUOTES_ENABLED]   = v }
    suspend fun setHapticEnabled(v: Boolean)   = context.dataStore.edit { it[PrefsKeys.HAPTIC_ENABLED]   = v }

    suspend fun resetStatistics() = context.dataStore.edit { prefs ->
        prefs[PrefsKeys.SHORTS_BLOCKED_TODAY] = 0
        prefs[PrefsKeys.MINUTES_SAVED]        = 0
        prefs[PrefsKeys.FOCUS_STREAK]         = 0
        prefs[PrefsKeys.WEEKLY_STATS]         = "0,0,0,0,0,0,0"
        prefs[PrefsKeys.LAST_RESET_DATE]      = ""
        prefs[PrefsKeys.LAST_PROTECTION_DATE] = ""
    }

    // ── PRIVATE HELPERS ─────────────────────────────────────────────────────

    /** Returns 0=Mon..6=Sun for today. */
    private fun todaySlot(): Int {
        val cal = Calendar.getInstance()
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY    -> 0
            Calendar.TUESDAY   -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY  -> 3
            Calendar.FRIDAY    -> 4
            Calendar.SATURDAY  -> 5
            Calendar.SUNDAY    -> 6
            else               -> 6
        }
    }

    /**
     * Builds pipe-separated 7 strings for the current Mon-Sun week.
     * Each entry: "Mon\n12"
     */
    private fun buildWeekDates(): String {
        val cal = Calendar.getInstance()
        // Find this week's Monday
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val daysFromMon = (dow - Calendar.MONDAY + 7) % 7
        cal.add(Calendar.DAY_OF_YEAR, -daysFromMon)
        return (0..6).joinToString("|") { offset ->
            val c = cal.clone() as Calendar
            c.add(Calendar.DAY_OF_YEAR, offset)
            "${dayLabel.format(c.time)}\n${dayNum.format(c.time)}"
        }
    }

    fun computeStreakInfo(streakDays: Int): StreakInfo {
        val level          = streakDays / 21
        val daysInCycle    = streakDays % 21
        val daysToNext     = 21 - daysInCycle
        val progress       = daysInCycle / 21f
        val message = when {
            streakDays == 0  -> "Start your streak today!"
            streakDays < 3   -> "Great start! Keep going 💪"
            streakDays < 7   -> "One week coming up — you've got this!"
            streakDays < 14  -> "Two weeks of freedom ahead 🔥"
            streakDays < 21  -> "Almost at Level 1 — incredible focus!"
            daysInCycle == 0 -> "🏆 Level $level unlocked! New cycle begins!"
            daysToNext <= 3  -> "Only $daysToNext days to Level ${level + 1}!"
            else             -> "Level $level · $daysToNext days to next level"
        }
        return StreakInfo(streakDays, level, daysToNext, progress, message)
    }
}
