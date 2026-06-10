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

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = UserPreferences(application)
    private val ctx: Context get() = getApplication()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state

    private var quoteIndex = 0

    init {
        // 1. Load persisted prefs
        viewModelScope.launch {
            prefs.preferencesFlow.collect { saved ->
                _state.update {
                    it.copy(
                        shortsBlockedToday  = saved.shortsBlockedToday,
                        minutesSaved        = saved.minutesSaved,
                        focusStreak         = saved.focusStreak,
                        weeklyStats         = saved.weeklyStats,
                        blockYouTubeShorts  = saved.blockYouTubeShorts,
                        blockInstagramReels = saved.blockInstagramReels,
                        blockTikTok         = saved.blockTikTok,
                        quotesEnabled       = saved.quotesEnabled,
                        hapticEnabled       = saved.hapticEnabled,
                        isProtectionEnabled = saved.isProtectionEnabled,
                    )
                }
            }
        }

        // 2. Initial setup
        viewModelScope.launch {
            _state.update { it.copy(currentQuote = QuoteRepository.getRandom().text) }
            _isLoading.value = false

            // Poll accessibility status every 2 seconds
            while (true) {
                val isEnabled = isAccessibilityEnabled()
                _state.update { it.copy(isAccessibilityEnabled = isEnabled) }
                delay(2000)
            }
        }

        // 3. Quote rotation every 9 minutes
        viewModelScope.launch {
            while (true) {
                for (second in 0 until 540) {
                    val remaining = (540 - second) / 60
                    _state.update { it.copy(minutesUntilNextQuote = remaining) }
                    delay(1000)
                }
                quoteIndex = (quoteIndex + 1) % QuoteRepository.ALL_QUOTES.size
                _state.update { it.copy(currentQuote = QuoteRepository.ALL_QUOTES[quoteIndex].text) }
            }
        }

        // 4. Observe blocks from the accessibility service
        // The service uses SharedPreferences to survive process boundaries.
        // We poll it here to update the UI and persist to DataStore.
        viewModelScope.launch {
            var lastKnownCount = 0
            while (true) {
                delay(500) // check every 500ms
                val servicePrefs = ctx.getSharedPreferences(
                    "antiscroll_service_prefs", Context.MODE_PRIVATE
                )
                val serviceCount = servicePrefs.getInt("blocked_today", 0)
                if (serviceCount > lastKnownCount) {
                    // Service blocked something new — persist it properly
                    val delta = serviceCount - lastKnownCount
                    repeat(delta) { prefs.incrementShortsBlocked() }
                    lastKnownCount = serviceCount
                    // Force re-read from DataStore to update UI
                }
                // Also sync the current count to UI directly for instant feedback
                _state.update { it.copy(shortsBlockedToday = serviceCount) }
            }
        }
    }

    fun toggleProtection() {
        val newVal = !_state.value.isProtectionEnabled
        viewModelScope.launch {
            prefs.setProtectionEnabled(newVal)
            _state.update { it.copy(isProtectionEnabled = newVal) }
            // Write to SharedPrefs so service can read it (no binder needed)
            AntiScrollAccessibilityService.setProtectionEnabled(newVal, ctx)
        }
    }

    fun setBlockYouTubeShorts(v: Boolean) = viewModelScope.launch {
        prefs.setBlockYouTube(v); _state.update { it.copy(blockYouTubeShorts = v) }
    }

    fun setBlockInstagramReels(v: Boolean) = viewModelScope.launch {
        prefs.setBlockInstagram(v); _state.update { it.copy(blockInstagramReels = v) }
    }

    fun setBlockTikTok(v: Boolean) = viewModelScope.launch {
        prefs.setBlockTikTok(v); _state.update { it.copy(blockTikTok = v) }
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
        // Also reset the service SharedPrefs
        ctx.getSharedPreferences("antiscroll_service_prefs", Context.MODE_PRIVATE)
            .edit().putInt("blocked_today", 0).apply()
        _state.update {
            it.copy(
                shortsBlockedToday = 0,
                minutesSaved = 0,
                focusStreak = 0,
                weeklyStats = listOf(0, 0, 0, 0, 0, 0, 0)
            )
        }
    }

    private fun isAccessibilityEnabled(): Boolean {
        val enabledServices = Settings.Secure.getString(
            ctx.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val target = "${ctx.packageName}/${AntiScrollAccessibilityService::class.java.name}"
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            val component = splitter.next()
            if (component.equals(target, ignoreCase = true)) return true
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