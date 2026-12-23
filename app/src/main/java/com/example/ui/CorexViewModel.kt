package com.example.ui

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BubbleDisplayState
import com.example.data.BubbleSizePreset
import com.example.data.CorexConfig
import com.example.data.FreeFireEdition
import com.example.data.OverlayPreferences
import com.example.data.OverlayRuntimeState
import com.example.data.OverlaySettings
import com.example.data.SiteChannelLinks
import com.example.overlay.CorexWebNavigation
import com.example.overlay.CorexWebViewFactory
import com.example.overlay.FreeFireLauncher
import com.example.overlay.InstalledFreeFireGames
import com.example.overlay.OverlayPermissionHelper
import com.example.overlay.OverlayServiceState
import com.example.service.FloatingBubbleService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class ChannelLinkType {
    TELEGRAM,
    RESELLERS,
    SUPPORT,
}

enum class CorexDestination(val route: String) {
    BUBBLE("bubble"),
    SETTINGS("settings"),
}

sealed interface InjectLaunchResult {
    data object MissingOverlayPermission : InjectLaunchResult
    data class LaunchedGame(
        val edition: FreeFireEdition,
        val usedFallback: Boolean,
    ) : InjectLaunchResult
    data object OverlayStartedGameNotInstalled : InjectLaunchResult
}

data class CorexUiState(
    val selectedTab: CorexDestination = CorexDestination.BUBBLE,
    val hasOverlayPermission: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val installedGames: InstalledFreeFireGames = InstalledFreeFireGames(),
    val settings: OverlaySettings = OverlaySettings(),
    val overlayState: OverlayRuntimeState = OverlayRuntimeState(),
    val channelLinks: SiteChannelLinks = SiteChannelLinks(),
    val webViewVersion: String = "Sistema",
    val androidVersionLabel: String = "Android ${Build.VERSION.RELEASE ?: Build.VERSION.SDK_INT}",
    val snackMessage: String? = null,
)

class CorexViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = OverlayPreferences(application)

    private val _selectedTab = MutableStateFlow(CorexDestination.BUBBLE)
    private val _hasOverlayPermission = MutableStateFlow(
        OverlayPermissionHelper.canDrawOverlays(application),
    )
    private val _hasNotificationPermission = MutableStateFlow(
        OverlayPermissionHelper.hasNotificationPermission(application),
    )
    private val _installedGames = MutableStateFlow(
        FreeFireLauncher.detectInstalled(application),
    )
    private val _snackMessage = MutableStateFlow<String?>(null)
    private val webViewVersion = CorexWebViewFactory.getWebViewVersion(application)

    private data class CoreFlags(
        val tab: CorexDestination,
        val hasOverlay: Boolean,
        val hasNotif: Boolean,
        val installedGames: InstalledFreeFireGames,
        val snack: String?,
    )

    private val flagsFlow = combine(
        _selectedTab,
        _hasOverlayPermission,
        _hasNotificationPermission,
        _installedGames,
        _snackMessage,
    ) { tab, hasOverlay, hasNotif, installedGames, snack ->
        CoreFlags(tab, hasOverlay, hasNotif, installedGames, snack)
    }

    val uiState: StateFlow<CorexUiState> = combine(
        flagsFlow,
        preferences.settings,
        OverlayServiceState.state,
    ) { flags, settings, overlayState ->
        CorexUiState(
            selectedTab = flags.tab,
            hasOverlayPermission = flags.hasOverlay,
            hasNotificationPermission = flags.hasNotif,
            installedGames = flags.installedGames,
            settings = settings,
            overlayState = overlayState,
            channelLinks = SiteChannelLinks(
                telegramUrl = settings.savedTelegramUrl ?: overlayState.detectedLinks.telegramUrl,
                resellersUrl = settings.savedResellersUrl ?: overlayState.detectedLinks.resellersUrl,
                supportUrl = settings.savedSupportUrl ?: overlayState.detectedLinks.supportUrl,
            ),
            webViewVersion = webViewVersion,
            snackMessage = flags.snack,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CorexUiState(
            hasOverlayPermission = _hasOverlayPermission.value,
            hasNotificationPermission = _hasNotificationPermission.value,
            installedGames = _installedGames.value,
            settings = preferences.settings.value,
            webViewVersion = webViewVersion,
        ),
    )

    fun refreshPermissions() {
        val app = getApplication<Application>()
        _hasOverlayPermission.value = OverlayPermissionHelper.canDrawOverlays(app)
        _hasNotificationPermission.value = OverlayPermissionHelper.hasNotificationPermission(app)
        _installedGames.value = FreeFireLauncher.detectInstalled(app)
    }

    fun selectGame(edition: FreeFireEdition) {
        preferences.updateSelectedGame(edition)
    }

    fun selectTab(destination: CorexDestination) {
        _selectedTab.value = destination
    }

    fun showMessage(message: String) {
        _snackMessage.value = message
    }

    fun clearMessage() {
        _snackMessage.value = null
    }

    /**
     * Starts the floating bubble service when overlay permission is granted.
     * Returns true when injection started successfully so the Activity can close itself.
     */
    fun injectBubble(): Boolean {
        val app = getApplication<Application>()
        if (!OverlayPermissionHelper.canDrawOverlays(app)) {
            _hasOverlayPermission.value = false
            return false
        }
        FloatingBubbleService.dispatch(app, CorexConfig.ACTION_START_OR_SHOW)
        return true
    }

    /**
     * Starts the floating bubble service and launches the selected Free Fire edition
     * (falling back to the other installed edition if the chosen one is missing).
     */
    fun injectAndLaunchGame(): InjectLaunchResult {
        val app = getApplication<Application>()
        if (!OverlayPermissionHelper.canDrawOverlays(app)) {
            _hasOverlayPermission.value = false
            return InjectLaunchResult.MissingOverlayPermission
        }
        val installed = FreeFireLauncher.detectInstalled(app)
        _installedGames.value = installed
        FloatingBubbleService.dispatch(app, CorexConfig.ACTION_START_OR_SHOW)

        val preferred = preferences.settings.value.selectedGame
        val target = FreeFireLauncher.resolveLaunchTarget(preferred, installed)
            ?: return InjectLaunchResult.OverlayStartedGameNotInstalled

        val launched = FreeFireLauncher.launch(app, target)
        return if (launched) {
            InjectLaunchResult.LaunchedGame(
                edition = target,
                usedFallback = target != preferred,
            )
        } else {
            InjectLaunchResult.OverlayStartedGameNotInstalled
        }
    }

    fun requestHideBubble() {
        FloatingBubbleService.dispatch(getApplication(), CorexConfig.ACTION_HIDE)
    }

    fun requestStopBubble() {
        FloatingBubbleService.dispatch(getApplication(), CorexConfig.ACTION_STOP)
    }

    fun updateBubbleSize(size: BubbleSizePreset) {
        preferences.updateBubbleSize(size)
        syncSettingsToRunningService()
    }

    fun updateBubbleOpacity(opacity: Float) {
        preferences.updateBubbleOpacity(opacity)
        syncSettingsToRunningService()
    }

    fun updatePanelHeight(fraction: Float) {
        preferences.updatePanelHeightFraction(fraction)
        syncSettingsToRunningService()
    }

    fun updateAutoSnap(enabled: Boolean) {
        preferences.updateAutoSnap(enabled)
        syncSettingsToRunningService()
    }

    fun updateHaptics(enabled: Boolean) {
        preferences.updateHapticFeedback(enabled)
        syncSettingsToRunningService()
    }

    fun updateDesktopMode(enabled: Boolean) {
        preferences.updateDesktopUserAgent(enabled)
        syncSettingsToRunningService()
    }

    fun clearWebCache(doneMessage: String) {
        CorexWebViewFactory.clearSessionData(getApplication()) {
            showMessage(doneMessage)
            if (OverlayServiceState.state.value.displayState != BubbleDisplayState.STOPPED) {
                FloatingBubbleService.dispatch(getApplication(), CorexConfig.ACTION_RELOAD_WEB)
            }
        }
    }

    fun saveCustomSiteUrl(rawUrl: String): Boolean {
        val sanitized = CorexWebNavigation.sanitizePanelSiteUrl(rawUrl) ?: return false
        preferences.updateCustomSiteUrl(sanitized)
        syncSettingsToRunningService()
        return true
    }

    fun resetCustomSiteUrl() {
        preferences.updateCustomSiteUrl(CorexConfig.BASE_URL)
        syncSettingsToRunningService()
    }

    fun saveChannelLink(type: ChannelLinkType, rawUrl: String): Boolean {
        val sanitized = CorexWebNavigation.sanitizeExternalOrWebUrl(rawUrl)
            ?: return false
        when (type) {
            ChannelLinkType.TELEGRAM -> preferences.saveChannelLinks(telegramUrl = sanitized)
            ChannelLinkType.RESELLERS -> preferences.saveChannelLinks(resellersUrl = sanitized)
            ChannelLinkType.SUPPORT -> preferences.saveChannelLinks(supportUrl = sanitized)
        }
        return true
    }

    fun openUrlInBubble(url: String): Boolean {
        val app = getApplication<Application>()
        if (!OverlayPermissionHelper.canDrawOverlays(app)) {
            _hasOverlayPermission.value = false
            return false
        }
        FloatingBubbleService.openUrlInBubble(app, url)
        return true
    }

    private fun syncSettingsToRunningService() {
        if (OverlayServiceState.state.value.displayState != BubbleDisplayState.STOPPED) {
            FloatingBubbleService.dispatch(getApplication(), CorexConfig.ACTION_APPLY_SETTINGS)
        }
    }
}
