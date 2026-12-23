package com.example.data

object CorexConfig {
    const val BASE_URL = "https://corebypass.xyz/"
    const val BASE_HOST = "corebypass.xyz"
    const val NOTIFICATION_CHANNEL_ID = "corex_float_overlay_channel"
    const val NOTIFICATION_ID = 4092

    const val ACTION_START_OR_SHOW = "com.example.action.START_OR_SHOW"
    const val ACTION_OPEN_URL = "com.example.action.OPEN_URL"
    const val EXTRA_TARGET_URL = "com.example.extra.TARGET_URL"
    const val ACTION_HIDE = "com.example.action.HIDE"
    const val ACTION_TOGGLE_EXPAND = "com.example.action.TOGGLE_EXPAND"
    const val ACTION_COLLAPSE = "com.example.action.COLLAPSE"
    const val ACTION_STOP = "com.example.action.STOP"
    const val ACTION_APPLY_SETTINGS = "com.example.action.APPLY_SETTINGS"
    const val ACTION_RELOAD_WEB = "com.example.action.RELOAD_WEB"
}

enum class BubbleSizePreset(val dp: Int, val labelResKey: String) {
    COMPACT(50, "compact"),
    NORMAL(58, "normal"),
    LARGE(66, "large");

    companion object {
        fun fromKey(key: String?): BubbleSizePreset =
            entries.firstOrNull { it.labelResKey == key } ?: NORMAL
    }
}

enum class BubbleDisplayState {
    STOPPED,
    COLLAPSED,
    EXPANDED,
    HIDDEN,
}

enum class SnapEdge {
    LEFT,
    RIGHT,
}

data class SiteChannelLinks(
    val telegramUrl: String? = null,
    val resellersUrl: String? = null,
    val supportUrl: String? = null,
)

enum class FreeFireEdition(val packageName: String, val key: String) {
    FREE_FIRE("com.dts.freefireth", "free_fire"),
    FREE_FIRE_MAX("com.dts.freefiremax", "free_fire_max");

    companion object {
        fun fromKey(key: String?): FreeFireEdition =
            entries.firstOrNull { it.key == key } ?: FREE_FIRE
    }
}

data class OverlaySettings(
    val bubbleSize: BubbleSizePreset = BubbleSizePreset.NORMAL,
    val bubbleOpacity: Float = 0.94f,
    val panelHeightFraction: Float = 0.68f,
    val autoSnapToEdge: Boolean = true,
    val hapticFeedback: Boolean = true,
    val desktopUserAgent: Boolean = false,
    val onboardingDismissed: Boolean = false,
    val savedBubbleX: Int = -1,
    val savedBubbleY: Int = 280,
    val savedEdge: SnapEdge = SnapEdge.RIGHT,
    val savedTelegramUrl: String? = null,
    val savedResellersUrl: String? = null,
    val savedSupportUrl: String? = null,
    val selectedGame: FreeFireEdition = FreeFireEdition.FREE_FIRE,
    val customSiteUrl: String = CorexConfig.BASE_URL,
)

data class OverlayRuntimeState(
    val displayState: BubbleDisplayState = BubbleDisplayState.STOPPED,
    val bubbleX: Int = 0,
    val bubbleY: Int = 280,
    val snappedEdge: SnapEdge = SnapEdge.RIGHT,
    val currentUrl: String = CorexConfig.BASE_URL,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val lastError: String? = null,
    val detectedLinks: SiteChannelLinks = SiteChannelLinks(),
)
