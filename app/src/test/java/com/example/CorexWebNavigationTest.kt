package com.example

import com.example.overlay.CorexWebNavigation
import com.example.overlay.UrlNavigationAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CorexWebNavigationTest {

    @Test
    fun `classifyUrl loads http and https in WebView`() {
        assertEquals(
            UrlNavigationAction.LOAD_IN_WEBVIEW,
            CorexWebNavigation.classifyUrl("https://corebypass.xyz/"),
        )
        assertEquals(
            UrlNavigationAction.LOAD_IN_WEBVIEW,
            CorexWebNavigation.classifyUrl("https://corebypass.xyz/dashboard"),
        )
        assertEquals(
            UrlNavigationAction.LOAD_IN_WEBVIEW,
            CorexWebNavigation.classifyUrl("http://example.com"),
        )
    }

    @Test
    fun `classifyUrl hands off external schemes to system apps`() {
        assertEquals(
            UrlNavigationAction.OPEN_EXTERNAL_APP,
            CorexWebNavigation.classifyUrl("mailto:support@corebypass.xyz"),
        )
        assertEquals(
            UrlNavigationAction.OPEN_EXTERNAL_APP,
            CorexWebNavigation.classifyUrl("tel:+1234567890"),
        )
        assertEquals(
            UrlNavigationAction.OPEN_EXTERNAL_APP,
            CorexWebNavigation.classifyUrl("intent://open#Intent;scheme=https;end"),
        )
    }

    @Test
    fun `classifyUrl blocks unsafe schemes and blank URLs`() {
        assertEquals(UrlNavigationAction.BLOCK_UNSAFE, CorexWebNavigation.classifyUrl("javascript:alert(1)"))
        assertEquals(UrlNavigationAction.BLOCK_UNSAFE, CorexWebNavigation.classifyUrl("file:///etc/passwd"))
        assertEquals(UrlNavigationAction.BLOCK_UNSAFE, CorexWebNavigation.classifyUrl("data:text/html,hi"))
        assertEquals(UrlNavigationAction.BLOCK_UNSAFE, CorexWebNavigation.classifyUrl(""))
        assertEquals(UrlNavigationAction.BLOCK_UNSAFE, CorexWebNavigation.classifyUrl(null))
    }

    @Test
    fun `origin and host helpers behave correctly`() {
        assertTrue(CorexWebNavigation.isCorexOrigin("https://corebypass.xyz/login"))
        assertTrue(CorexWebNavigation.isCorexOrigin("https://api.corebypass.xyz/v1"))
        assertFalse(CorexWebNavigation.isCorexOrigin("https://evil-corebypass.xyz/"))
    }

    @Test
    fun `messaging and support links hand off to external apps`() {
        assertEquals(
            UrlNavigationAction.OPEN_EXTERNAL_APP,
            CorexWebNavigation.classifyUrl("https://t.me/example_channel"),
        )
        assertEquals(
            UrlNavigationAction.OPEN_EXTERNAL_APP,
            CorexWebNavigation.classifyUrl("tg://resolve?domain=example_channel"),
        )
        assertEquals(
            UrlNavigationAction.OPEN_EXTERNAL_APP,
            CorexWebNavigation.classifyUrl("https://zalo.me/0123456789"),
        )
        assertEquals(
            UrlNavigationAction.OPEN_EXTERNAL_APP,
            CorexWebNavigation.classifyUrl("https://wa.me/1234567890"),
        )
        assertEquals(
            "https://t.me/example_channel",
            CorexWebNavigation.sanitizeExternalOrWebUrl("  https://t.me/example_channel  "),
        )
        assertEquals(null, CorexWebNavigation.sanitizeExternalOrWebUrl("javascript:void(0)"))
    }

    @Test
    fun `sanitizePanelSiteUrl normalizes valid HTTPS URLs and rejects unsafe or HTTP inputs`() {
        assertEquals(
            "https://corebypass.xyz/",
            CorexWebNavigation.sanitizePanelSiteUrl("https://corebypass.xyz/"),
        )
        assertEquals(
            "https://example.com/path",
            CorexWebNavigation.sanitizePanelSiteUrl("  example.com/path  "),
        )
        assertEquals(null, CorexWebNavigation.sanitizePanelSiteUrl("http://example.com"))
        assertEquals(null, CorexWebNavigation.sanitizePanelSiteUrl("javascript:alert(1)"))
        assertEquals(null, CorexWebNavigation.sanitizePanelSiteUrl("file:///sdcard/test.html"))
        assertEquals(null, CorexWebNavigation.sanitizePanelSiteUrl("not a url"))
        assertEquals(null, CorexWebNavigation.sanitizePanelSiteUrl("   "))
    }
}
