package com.v2ray.ang.freeway

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.v2ray.ang.handler.MmkvManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Owns the FreeWay remote-config state for the main screen. The fetch runs at
 * most once per process (cold start), off the main thread; dismissal and
 * announcement impressions persist through [MmkvManager] settings storage.
 */
class RemoteConfigViewModel(application: Application) : AndroidViewModel(application) {

    data class UiState(
        val config: RemoteConfig = RemoteConfig.EMPTY,
        val showPromo: Boolean = false,
        val showAnnouncement: Boolean = false,
        val showFooter: Boolean = false
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    init {
        if (fetchStarted.compareAndSet(false, true)) {
            viewModelScope.launch {
                val config = withContext(Dispatchers.IO) { RemoteConfigFetcher.fetch() }
                _uiState.value = UiState(
                    config = config,
                    showPromo = RemoteConfigParser.shouldShowPromo(
                        config,
                        MmkvManager.decodeSettingsString(KEY_PROMO_DISMISSED)
                    ),
                    showAnnouncement = RemoteConfigParser.shouldShowAnnouncement(
                        config,
                        MmkvManager.decodeSettingsString(KEY_ANNOUNCEMENT_SHOWN)
                    ),
                    showFooter = RemoteConfigParser.shouldShowFooter(config)
                )
            }
        }
    }

    fun dismissPromo() {
        MmkvManager.encodeSettings(
            KEY_PROMO_DISMISSED,
            RemoteConfigParser.promoKey(_uiState.value.config)
        )
        _uiState.update { it.copy(showPromo = false) }
    }

    fun announcementShown() {
        MmkvManager.encodeSettings(
            KEY_ANNOUNCEMENT_SHOWN,
            _uiState.value.config.announcementId
        )
        _uiState.update { it.copy(showAnnouncement = false) }
    }

    companion object {
        private const val KEY_PROMO_DISMISSED = "FREEWAY_PROMO_DISMISSED_KEY"
        private const val KEY_ANNOUNCEMENT_SHOWN = "FREEWAY_ANNOUNCEMENT_SHOWN_ID"
        private val fetchStarted = AtomicBoolean(false)
    }
}
