package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class OverlayPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readFromPrefs())
    val settings: StateFlow<OverlaySettings> = _settings.asStateFlow()

    private fun readFromPrefs(): OverlaySettings {
        val edgeName = prefs.getString(KEY_SAVED_EDGE, SnapEdge.RIGHT.name)
        val edge = runCatching { SnapEdge.valueOf(edgeName ?: SnapEdge.RIGHT.name) }
            .getOrDefault(SnapEdge.RIGHT)
        return OverlaySettings(
            bubbleSize = BubbleSizePreset.fromKey(prefs.getString(KEY_BUBBLE_SIZE, null)),
            bubbleOpacity = prefs.getFloat(KEY_BUBBLE_OPACITY, 0.94f).coerceIn(0.45f, 1.0f),
            panelHeightFraction = prefs.getFloat(KEY_PANEL_HEIGHT, 0.68f).coerceIn(0.42f, 0.88f),
            autoSnapToEdge = prefs.getBoolean(KEY_AUTO_SNAP, true),
            hapticFeedback = prefs.getBoolean(KEY_HAPTICS, true),
            desktopUserAgent = prefs.getBoolean(KEY_DESKTOP_UA, false),
            onboardingDismissed = prefs.getBoolean(KEY_ONBOARDING_DISMISSED, false),
            savedBubbleX = prefs.getInt(KEY_SAVED_X, -1),
            savedBubbleY = prefs.getInt(KEY_SAVED_Y, 280),
            savedEdge = edge,
            savedTelegramUrl = prefs.getString(KEY_TELEGRAM_URL, null)?.takeIf { it.isNotBlank() },
            savedResellersUrl = prefs.getString(KEY_RESELLERS_URL, null)?.takeIf { it.isNotBlank() },
            savedSupportUrl = prefs.getString(KEY_SUPPORT_URL, null)?.takeIf { it.isNotBlank() },
            selectedGame = FreeFireEdition.fromKey(prefs.getString(KEY_SELECTED_GAME, null)),
            customSiteUrl = prefs.getString(KEY_CUSTOM_SITE_URL, null)
                ?.takeIf { it.isNotBlank() }
                ?: CorexConfig.BASE_URL,
        )
    }

    fun updateBubbleSize(size: BubbleSizePreset) {
        prefs.edit().putString(KEY_BUBBLE_SIZE, size.labelResKey).apply()
        _settings.update { it.copy(bubbleSize = size) }
    }

    fun updateBubbleOpacity(opacity: Float) {
        val clamped = opacity.coerceIn(0.45f, 1.0f)
        prefs.edit().putFloat(KEY_BUBBLE_OPACITY, clamped).apply()
        _settings.update { it.copy(bubbleOpacity = clamped) }
    }

    fun updatePanelHeightFraction(fraction: Float) {
        val clamped = fraction.coerceIn(0.42f, 0.88f)
        prefs.edit().putFloat(KEY_PANEL_HEIGHT, clamped).apply()
        _settings.update { it.copy(panelHeightFraction = clamped) }
    }

    fun updateAutoSnap(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_SNAP, enabled).apply()
        _settings.update { it.copy(autoSnapToEdge = enabled) }
    }

    fun updateHapticFeedback(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTICS, enabled).apply()
        _settings.update { it.copy(hapticFeedback = enabled) }
    }

    fun updateDesktopUserAgent(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DESKTOP_UA, enabled).apply()
        _settings.update { it.copy(desktopUserAgent = enabled) }
    }

    fun markOnboardingDismissed() {
        prefs.edit().putBoolean(KEY_ONBOARDING_DISMISSED, true).apply()
        _settings.update { it.copy(onboardingDismissed = true) }
    }

    fun saveBubblePosition(x: Int, y: Int, edge: SnapEdge) {
        prefs.edit()
            .putInt(KEY_SAVED_X, x)
            .putInt(KEY_SAVED_Y, y)
            .putString(KEY_SAVED_EDGE, edge.name)
            .apply()
        _settings.update { it.copy(savedBubbleX = x, savedBubbleY = y, savedEdge = edge) }
    }

    fun saveChannelLinks(
        telegramUrl: String? = _settings.value.savedTelegramUrl,
        resellersUrl: String? = _settings.value.savedResellersUrl,
        supportUrl: String? = _settings.value.savedSupportUrl,
    ) {
        val tg = telegramUrl?.trim()?.takeIf { it.isNotBlank() }
        val rs = resellersUrl?.trim()?.takeIf { it.isNotBlank() }
        val sp = supportUrl?.trim()?.takeIf { it.isNotBlank() }
        prefs.edit()
            .putString(KEY_TELEGRAM_URL, tg)
            .putString(KEY_RESELLERS_URL, rs)
            .putString(KEY_SUPPORT_URL, sp)
            .apply()
        _settings.update {
            it.copy(
                savedTelegramUrl = tg,
                savedResellersUrl = rs,
                savedSupportUrl = sp,
            )
        }
    }

    fun updateSelectedGame(edition: FreeFireEdition) {
        prefs.edit().putString(KEY_SELECTED_GAME, edition.key).apply()
        _settings.update { it.copy(selectedGame = edition) }
    }

    fun updateCustomSiteUrl(url: String) {
        val clean = url.trim().ifBlank { CorexConfig.BASE_URL }
        prefs.edit().putString(KEY_CUSTOM_SITE_URL, clean).apply()
        _settings.update { it.copy(customSiteUrl = clean) }
    }

    companion object {
        private const val PREFS_NAME = "corex_float_preferences"
        private const val KEY_BUBBLE_SIZE = "bubble_size"
        private const val KEY_BUBBLE_OPACITY = "bubble_opacity"
        private const val KEY_PANEL_HEIGHT = "panel_height_fraction"
        private const val KEY_AUTO_SNAP = "auto_snap_to_edge"
        private const val KEY_HAPTICS = "haptic_feedback"
        private const val KEY_DESKTOP_UA = "desktop_user_agent"
        private const val KEY_ONBOARDING_DISMISSED = "onboarding_dismissed"
        private const val KEY_SAVED_X = "saved_bubble_x"
        private const val KEY_SAVED_Y = "saved_bubble_y"
        private const val KEY_SAVED_EDGE = "saved_bubble_edge"
        private const val KEY_TELEGRAM_URL = "saved_telegram_url"
        private const val KEY_RESELLERS_URL = "saved_resellers_url"
        private const val KEY_SUPPORT_URL = "saved_support_url"
        private const val KEY_SELECTED_GAME = "selected_free_fire_edition"
        private const val KEY_CUSTOM_SITE_URL = "custom_panel_site_url"
    }
}
