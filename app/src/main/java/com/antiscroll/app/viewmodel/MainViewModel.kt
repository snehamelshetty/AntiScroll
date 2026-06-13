package com.antiscroll.app.viewmodel

import android.app.Application
import android.content.Context
import android.provider.Settings
import android.text.TextUtils
import androidx.lifecycle.*
import com.antiscroll.app.accessibility.AntiScrollAccessibilityService
import com.antiscroll.app.data.AppState
import com.antiscroll.app.data.QuoteRepository
import com.antiscroll.app.data.UserPreferences
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = UserPreferences(application)
    private val ctx: Context get() = getApplication()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state

    private var quoteIndex = 0
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    init {
        // 1. Stream persisted preferences → UI state
        viewModelScope.launch {
            prefs.preferencesFlow.collect { saved ->
                _state.update {
                    it.copy(
                        isProtectionEnabled = saved.isProtectionEnabled,
                        shortsBlockedToday  = saved.shortsBlockedToday,
                        minutesSaved        = saved.minutesSaved,
                        focusStreak         = saved.focusStreak,
                        weeklyStats         = saved.weeklyStats,
                        weeklyDates         = saved.weeklyDates,
                        blockYouTubeShorts  = saved.blockYouTubeShorts,
                        blockInstagramReels = saved.blockInstagramReels,
                        blockSnapchat       = saved.blockSnapchat,
                        quotesEnabled       = saved.quotesEnabled,
                        hapticEnabled       = saved.hapticEnabled,
                        streakInfo          = saved.streakInfo,
                    )
                }
            }
        }

        // 2. Initial quote + loading flag
        viewModelScope.launch {
            _state.update { it.copy(currentQuote = QuoteRepository.getRandom().text) }
            _isLoading.value = false
        }

        // 3. Poll accessibility service status + heartbeat every 2s
        viewModelScope.launch {
            while (true) {
                val isEnabled = isAccessibilityEnabled()
                val heartbeat = ctx.getSharedPreferences(
                    AntiScrollAccessibilityService.PREFS_NAME, Context.MODE_PRIVATE
                ).getLong(AntiScrollAccessibilityService.KEY_LAST_HEARTBEAT, 0L)
                val alive = System.currentTimeMillis() - heartbeat < 60_000L && isEnabled

                _state.update { it.copy(isAccessibilityEnabled = isEnabled, serviceAlive = alive) }
                delay(2000)
            }
        }

        // 4. Quote rotation every 9 minutes
        viewModelScope.launch {
            while (true) {
                for (second in 0 until 540) {
                    _state.update { it.copy(minutesUntilNextQuote = (540 - second) / 60) }
                    delay(1000)
                }
                quoteIndex = (quoteIndex + 1) % QuoteRepository.ALL_QUOTES.size
                _state.update { it.copy(currentQuote = QuoteRepository.ALL_QUOTES[quoteIndex].text) }
            }
        }

        // 5. Poll service SharedPrefs for block counts (cross-process bridge)
        viewModelScope.launch {
            var lastKnown = 0
            while (true) {
                delay(500)
                val sp = ctx.getSharedPreferences(
                    AntiScrollAccessibilityService.PREFS_NAME, Context.MODE_PRIVATE
                )
                val serviceCount = sp.getInt(AntiScrollAccessibilityService.KEY_BLOCKED_TODAY, 0)
                if (serviceCount > lastKnown) {
                    val delta = serviceCount - lastKnown
                    repeat(delta) { prefs.incrementShortsBlocked() }
                    lastKnown = serviceCount
                }
                _state.update { it.copy(shortsBlockedToday = serviceCount) }
            }
        }

        // 6. Daily streak tick — runs once per day when protection is on
        viewModelScope.launch {
            while (true) {
                if (_state.value.isProtectionEnabled) {
                    prefs.tickStreakIfProtectionOn()
                }
                delay(60_000L) // check every minute (cheap — DataStore deduplicates)
            }
        }
    }

    // ── ACTIONS ──────────────────────────────────────────────────────────────

    fun toggleProtection() {
        val newVal = !_state.value.isProtectionEnabled
        viewModelScope.launch {
            prefs.setProtectionEnabled(newVal)
            _state.update { it.copy(isProtectionEnabled = newVal) }
            AntiScrollAccessibilityService.setProtectionEnabled(newVal, ctx)
            // If user disabled protection, break the streak
            if (!newVal) {
                prefs.breakStreak()
                _state.update { it.copy(focusStreak = 0, streakInfo = prefs.computeStreakInfo(0)) }
            }
        }
    }

    fun setBlockYouTubeShorts(v: Boolean) = viewModelScope.launch {
        prefs.setBlockYouTube(v)
        _state.update { it.copy(blockYouTubeShorts = v) }
        AntiScrollAccessibilityService.setAppBlocking(AntiScrollAccessibilityService.KEY_BLOCK_YT, v, ctx)
    }

    fun setBlockInstagramReels(v: Boolean) = viewModelScope.launch {
        prefs.setBlockInstagram(v)
        _state.update { it.copy(blockInstagramReels = v) }
        AntiScrollAccessibilityService.setAppBlocking(AntiScrollAccessibilityService.KEY_BLOCK_IG, v, ctx)
    }

    fun setBlockSnapchat(v: Boolean) = viewModelScope.launch {
        prefs.setBlockSnapchat(v)
        _state.update { it.copy(blockSnapchat = v) }
        AntiScrollAccessibilityService.setAppBlocking(AntiScrollAccessibilityService.KEY_BLOCK_SC, v, ctx)
    }

    fun setQuotesEnabled(v: Boolean) = viewModelScope.launch {
        prefs.setQuotesEnabled(v); _state.update { it.copy(quotesEnabled = v) }
    }

    fun setHapticEnabled(v: Boolean) = viewModelScope.launch {
        prefs.setHapticEnabled(v); _state.update { it.copy(hapticEnabled = v) }
    }

    fun activateEmergencyBypass() = viewModelScope.launch {
        _state.update { it.copy(emergencyBypassActive = true) }
        AntiScrollAccessibilityService.setProtectionEnabled(false, ctx)
        delay(5 * 60 * 1000L)
        _state.update { it.copy(emergencyBypassActive = false) }
        if (_state.value.isProtectionEnabled) {
            AntiScrollAccessibilityService.setProtectionEnabled(true, ctx)
        }
    }

    fun resetStatistics() = viewModelScope.launch {
        prefs.resetStatistics()
        ctx.getSharedPreferences(AntiScrollAccessibilityService.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putInt(AntiScrollAccessibilityService.KEY_BLOCKED_TODAY, 0).apply()
        _state.update {
            it.copy(
                shortsBlockedToday = 0,
                minutesSaved = 0,
                focusStreak = 0,
                weeklyStats = List(7) { 0 },
                streakInfo = prefs.computeStreakInfo(0)
            )
        }
    }

    private fun isAccessibilityEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            ctx.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val target   = "${ctx.packageName}/${AntiScrollAccessibilityService::class.java.name}"
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabled)
        while (splitter.hasNext()) {
            if (splitter.next().equals(target, ignoreCase = true)) return true
        }
        return false
    }

    class Factory(private val app: Application) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(app) as T
        }
    }
}
