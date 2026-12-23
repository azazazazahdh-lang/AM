package com.example.overlay

import com.example.data.CorexConfig
import java.net.URI
import java.util.Locale

enum class UrlNavigationAction {
    LOAD_IN_WEBVIEW,
    OPEN_EXTERNAL_APP,
    BLOCK_UNSAFE,
}

object CorexWebNavigation {

    private val externalSchemes = setOf("mailto", "tel", "sms", "geo", "market", "intent", "tg", "zalo", "whatsapp")
    private val blockedSchemes = setOf("file", "javascript", "content", "data")
    private val externalMessagingHosts = setOf(
        "t.me",
        "telegram.me",
        "telegram.dog",
        "zalo.me",
        "wa.me",
        "api.whatsapp.com",
        "discord.gg",
    )

    /**
     * Classifies a navigation URI into safe in-app loading, external app handoff, or blocked.
     */
    fun classifyUrl(rawUrl: String?): UrlNavigationAction {
        if (rawUrl.isNullOrBlank()) return UrlNavigationAction.BLOCK_UNSAFE
        val trimmed = rawUrl.trim()
        val scheme = trimmed.substringBefore(":", missingDelimiterValue = "")
            .lowercase(Locale.ROOT)

        return when {
            scheme == "https" || scheme == "http" -> {
                val host = extractHost(trimmed)?.lowercase(Locale.ROOT)?.removePrefix("www.")
                if (host != null && (host in externalMessagingHosts || host.endsWith(".t.me"))) {
                    UrlNavigationAction.OPEN_EXTERNAL_APP
                } else {
                    UrlNavigationAction.LOAD_IN_WEBVIEW
                }
            }
            scheme in externalSchemes -> UrlNavigationAction.OPEN_EXTERNAL_APP
            scheme in blockedSchemes -> UrlNavigationAction.BLOCK_UNSAFE
            scheme.isNotEmpty() -> UrlNavigationAction.OPEN_EXTERNAL_APP
            else -> UrlNavigationAction.BLOCK_UNSAFE
        }
    }

    /**
     * Validates a URL extracted from the website or entered by the user.
     */
    fun sanitizeExternalOrWebUrl(rawUrl: String?): String? {
        if (rawUrl.isNullOrBlank()) return null
        val trimmed = rawUrl.trim()
        val action = classifyUrl(trimmed)
        if (action == UrlNavigationAction.BLOCK_UNSAFE) return null
        val hasScheme = trimmed.contains("://") ||
            trimmed.startsWith("mailto:", ignoreCase = true) ||
            trimmed.startsWith("tel:", ignoreCase = true) ||
            trimmed.startsWith("tg:", ignoreCase = true) ||
            trimmed.startsWith("zalo:", ignoreCase = true)
        return if (hasScheme) trimmed else null
    }

    /**
     * Validates and normalizes a user-entered website URL for loading inside the floating panel.
     * Auto-prepends https:// when omitted and rejects non-HTTPS or unsafe schemes.
     */
    fun sanitizePanelSiteUrl(rawUrl: String?): String? {
        if (rawUrl.isNullOrBlank()) return null
        val trimmed = rawUrl.trim()
        if (trimmed.contains(" ") || trimmed.contains("\n") || trimmed.contains("\r")) return null
        val lower = trimmed.lowercase(Locale.ROOT)
        if (lower.startsWith("http://")) return null
        if (blockedSchemes.any { lower.startsWith("$it:") } ||
            externalSchemes.any { lower.startsWith("$it:") }
        ) {
            return null
        }
        val candidate = if (lower.startsWith("https://")) trimmed else "https://$trimmed"
        val uri = runCatching { URI(candidate) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        val host = uri.host ?: return null
        if (host.isBlank() || !host.contains(".") || host.startsWith(".") || host.endsWith(".")) {
            return null
        }
        return candidate
    }

    /**
     * Formats a URL into a concise pill label.
     */
    fun formatDisplayHost(rawUrl: String?): String {
        if (rawUrl.isNullOrBlank()) return CorexConfig.BASE_HOST
        val host = extractHost(rawUrl)?.removePrefix("www.")
        return if (!host.isNullOrBlank()) host else CorexConfig.BASE_HOST
    }

    /**
     * Checks if the URL is the corebypass origin (or a subdomain of it).
     */
    fun isCorexOrigin(rawUrl: String?): Boolean {
        if (rawUrl.isNullOrBlank()) return false
        val host = extractHost(rawUrl)?.lowercase(Locale.ROOT) ?: return false
        return host == CorexConfig.BASE_HOST || host.endsWith(".${CorexConfig.BASE_HOST}")
    }

    private fun extractHost(rawUrl: String): String? =
        runCatching { URI(rawUrl.trim()).host }.getOrNull()
}
