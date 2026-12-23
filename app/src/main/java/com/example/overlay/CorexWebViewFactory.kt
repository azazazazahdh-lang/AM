package com.example.overlay

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.view.View
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.R
import com.example.data.SiteChannelLinks
import org.json.JSONObject

data class WebNavigationState(
    val url: String = com.example.data.CorexConfig.BASE_URL,
    val title: String = "Anthony Mods",
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val errorMessage: String? = null,
)

interface CorexWebCallbacks {
    fun onStateChanged(state: WebNavigationState)
    fun onExternalLaunchError(message: String)
    fun onSiteLinksDetected(links: SiteChannelLinks) {}
    fun onShowFileChooser(
        callback: ValueCallback<Array<Uri>>,
        params: WebChromeClient.FileChooserParams,
    ): Boolean = false
}

object CorexWebViewFactory {

    private const val DESKTOP_USER_AGENT =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36"

    private const val BRAND_REPLACEMENT = "Anthony Mods"
    private val BRAND_REGEX = Regex("\\b(corex|codex)\\b", RegexOption.IGNORE_CASE)

    private const val BRAND_REPLACE_JS = """
        (function() {
            var pattern = /\b(corex|codex)\b/gi;
            var replacement = 'Anthony Mods';
            var skippedTags = { SCRIPT: 1, STYLE: 1, NOSCRIPT: 1, INPUT: 1, TEXTAREA: 1, CODE: 1, PRE: 1 };

            function replaceInNode(root) {
                if (!root) return;
                if (root.nodeType === 3) {
                    var parent = root.parentNode;
                    if (parent && skippedTags[parent.nodeName]) return;
                    if (pattern.test(root.nodeValue)) {
                        pattern.lastIndex = 0;
                        root.nodeValue = root.nodeValue.replace(pattern, replacement);
                    }
                    return;
                }
                if (root.nodeType !== 1 || skippedTags[root.nodeName]) return;
                var walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT, null, false);
                var node;
                while ((node = walker.nextNode())) {
                    var p = node.parentNode;
                    if (p && skippedTags[p.nodeName]) continue;
                    if (pattern.test(node.nodeValue)) {
                        pattern.lastIndex = 0;
                        node.nodeValue = node.nodeValue.replace(pattern, replacement);
                    }
                }
            }

            if (document.title && pattern.test(document.title)) {
                pattern.lastIndex = 0;
                document.title = document.title.replace(pattern, replacement);
            }
            replaceInNode(document.body);

            if (!window.__anthonyModsObserver && document.body && typeof MutationObserver !== 'undefined') {
                var pendingNodes = [];
                var scheduled = false;
                function flushNodes() {
                    scheduled = false;
                    var batch = pendingNodes;
                    pendingNodes = [];
                    for (var i = 0; i < batch.length; i++) {
                        replaceInNode(batch[i]);
                    }
                }
                window.__anthonyModsObserver = new MutationObserver(function(mutations) {
                    for (var i = 0; i < mutations.length; i++) {
                        var m = mutations[i];
                        if (m.type === 'characterData') {
                            pendingNodes.push(m.target);
                        } else {
                            for (var j = 0; j < m.addedNodes.length; j++) {
                                pendingNodes.push(m.addedNodes[j]);
                            }
                        }
                    }
                    if (!scheduled && pendingNodes.length > 0) {
                        scheduled = true;
                        setTimeout(flushNodes, 180);
                    }
                });
                window.__anthonyModsObserver.observe(document.body, {
                    childList: true,
                    subtree: true,
                    characterData: true
                });
            }
        })();
    """

    private fun injectBrandReplacement(webView: WebView) {
        runCatching { webView.evaluateJavascript(BRAND_REPLACE_JS, null) }
    }

    private const val MUTE_AND_DARK_BG_JS = """
        (function() {
            var styleId = '__anthony_mods_dark_clean';
            if (!document.getElementById(styleId) && (document.head || document.documentElement)) {
                var style = document.createElement('style');
                style.id = styleId;
                style.textContent = [
                    'html, body { background: #0A0609 !important; background-image: none !important; }',
                    '*, *::before, *::after { backdrop-filter: none !important; -webkit-backdrop-filter: none !important; animation-duration: 0.01ms !important; animation-iteration-count: 1 !important; transition-duration: 0.01ms !important; }',
                    'video, audio, iframe[src*="youtube"], iframe[src*="vimeo"] { display: none !important; visibility: hidden !important; opacity: 0 !important; pointer-events: none !important; }',
                    '.bg-video, .video-bg, .video-background, [class*="video-bg"], [class*="bg-video"] { display: none !important; background: #0A0609 !important; }'
                ].join(' ');
                (document.head || document.documentElement).appendChild(style);
            }

            if (!window.__anthonyModsMutePatched && typeof HTMLMediaElement !== 'undefined') {
                window.__anthonyModsMutePatched = true;
                try {
                    HTMLMediaElement.prototype.play = function() {
                        try { this.muted = true; this.volume = 0; this.pause(); } catch (e) {}
                        return Promise.resolve();
                    };
                } catch (e) {}
            }

            function silenceElement(el) {
                try {
                    el.muted = true;
                    el.defaultMuted = true;
                    el.volume = 0;
                    el.autoplay = false;
                    el.removeAttribute('autoplay');
                    el.pause();
                    if (el.tagName === 'VIDEO') {
                        el.style.setProperty('display', 'none', 'important');
                        el.style.setProperty('visibility', 'hidden', 'important');
                    }
                } catch (e) {}
            }

            function silenceMedia(root) {
                if (!root || !root.querySelectorAll) return;
                if (root.tagName === 'VIDEO' || root.tagName === 'AUDIO') {
                    silenceElement(root);
                }
                var media = root.querySelectorAll('video, audio');
                for (var i = 0; i < media.length; i++) {
                    silenceElement(media[i]);
                }
            }

            silenceMedia(document);
            if (!window.__anthonyModsMediaObserver && document.documentElement && typeof MutationObserver !== 'undefined') {
                var timer = null;
                var added = [];
                window.__anthonyModsMediaObserver = new MutationObserver(function(mutations) {
                    for (var i = 0; i < mutations.length; i++) {
                        for (var j = 0; j < mutations[i].addedNodes.length; j++) {
                            var n = mutations[i].addedNodes[j];
                            if (n && n.nodeType === 1) added.push(n);
                        }
                    }
                    if (!timer && added.length > 0) {
                        timer = setTimeout(function() {
                            timer = null;
                            var batch = added;
                            added = [];
                            for (var k = 0; k < batch.length; k++) {
                                silenceMedia(batch[k]);
                            }
                        }, 200);
                    }
                });
                window.__anthonyModsMediaObserver.observe(document.documentElement, {
                    childList: true,
                    subtree: true
                });
            }
        })();
    """

    private fun injectMuteAndDarkBackground(webView: WebView, url: String?) {
        if (CorexWebNavigation.isCorexOrigin(url)) {
            runCatching { webView.evaluateJavascript(MUTE_AND_DARK_BG_JS, null) }
        }
    }

    private const val EXTRACT_LINKS_JS = """
        (function() {
            var res = { telegram: null, resellers: null, support: null };
            var anchors = document.querySelectorAll('a[href]');
            for (var i = 0; i < anchors.length; i++) {
                var a = anchors[i];
                var href = a.href || '';
                if (!href) continue;
                var lowerHref = href.toLowerCase();
                var text = (a.innerText || a.textContent || a.getAttribute('aria-label') || '').toLowerCase();

                if (!res.telegram && (lowerHref.indexOf('t.me/') !== -1 || lowerHref.indexOf('telegram.me/') !== -1 || lowerHref.indexOf('tg://') === 0 || text.indexOf('telegram') !== -1)) {
                    res.telegram = href;
                }
                if (!res.resellers && (lowerHref.indexOf('reseller') !== -1 || lowerHref.indexOf('seller') !== -1 || lowerHref.indexOf('vendedor') !== -1 || lowerHref.indexOf('dealer') !== -1 || text.indexOf('reseller') !== -1 || text.indexOf('seller') !== -1 || text.indexOf('vendedor') !== -1 || text.indexOf('red de vendedores') !== -1)) {
                    res.resellers = href;
                }
                if (!res.support && (lowerHref.indexOf('zalo.me') !== -1 || lowerHref.indexOf('zalo://') === 0 || lowerHref.indexOf('wa.me/') !== -1 || lowerHref.indexOf('discord.gg/') !== -1 || lowerHref.indexOf('support') !== -1 || lowerHref.indexOf('soporte') !== -1 || text.indexOf('support') !== -1 || text.indexOf('soporte') !== -1 || text.indexOf('zalo') !== -1 || text.indexOf('ayuda') !== -1 || text.indexOf('contacto') !== -1)) {
                    res.support = href;
                }
            }
            return JSON.stringify(res);
        })();
    """

    private fun extractSiteChannelLinks(webView: WebView, callbacks: CorexWebCallbacks) {
        runCatching {
            webView.evaluateJavascript(EXTRACT_LINKS_JS) { raw ->
                if (raw.isNullOrBlank() || raw == "null") return@evaluateJavascript
                val unquoted = runCatching { JSONObject("{\"v\":$raw}").getString("v") }
                    .getOrNull() ?: return@evaluateJavascript
                val json = runCatching { JSONObject(unquoted) }.getOrNull() ?: return@evaluateJavascript
                val tg = CorexWebNavigation.sanitizeExternalOrWebUrl(json.optString("telegram", ""))
                val rs = CorexWebNavigation.sanitizeExternalOrWebUrl(json.optString("resellers", ""))
                val sp = CorexWebNavigation.sanitizeExternalOrWebUrl(json.optString("support", ""))
                if (tg != null || rs != null || sp != null) {
                    callbacks.onSiteLinksDetected(
                        SiteChannelLinks(
                            telegramUrl = tg,
                            resellersUrl = rs,
                            supportUrl = sp,
                        ),
                    )
                }
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun create(
        context: Context,
        desktopUserAgent: Boolean,
        callbacks: CorexWebCallbacks,
    ): WebView {
        val webView = WebView(context)
        var currentState = WebNavigationState()
        val defaultUserAgent = webView.settings.userAgentString

        fun emit(transform: (WebNavigationState) -> WebNavigationState) {
            currentState = transform(currentState).copy(
                canGoBack = webView.canGoBack(),
                canGoForward = webView.canGoForward(),
            )
            callbacks.onStateChanged(currentState)
        }

        webView.setBackgroundColor(Color.parseColor("#0A0609"))
        webView.overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
        webView.isVerticalScrollBarEnabled = true
        webView.isHorizontalScrollBarEnabled = false

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            loadsImagesAutomatically = true
            loadWithOverviewMode = true
            useWideViewPort = true
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            allowFileAccess = false
            allowContentAccess = true
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            mediaPlaybackRequiresUserGesture = true
            setGeolocationEnabled(false)
            setNeedInitialFocus(false)
            offscreenPreRaster = false
            layoutAlgorithm = WebSettings.LayoutAlgorithm.NORMAL
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                safeBrowsingEnabled = true
            }
            userAgentString = if (desktopUserAgent) DESKTOP_USER_AGENT else defaultUserAgent
        }
        webView.setTag(R.id.webview_default_ua_tag, defaultUserAgent)

        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(webView, true)

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest,
            ): Boolean {
                val url = request.url?.toString() ?: return true
                return when (CorexWebNavigation.classifyUrl(url)) {
                    UrlNavigationAction.LOAD_IN_WEBVIEW -> false
                    UrlNavigationAction.OPEN_EXTERNAL_APP -> {
                        launchExternal(context, url, callbacks)
                        true
                    }
                    UrlNavigationAction.BLOCK_UNSAFE -> true
                }
            }

            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                injectMuteAndDarkBackground(view, url)
                emit {
                    it.copy(
                        url = url ?: it.url,
                        isLoading = true,
                        progress = 8,
                        errorMessage = null,
                    )
                }
            }

            override fun onPageFinished(view: WebView, url: String?) {
                super.onPageFinished(view, url)
                CookieManager.getInstance().flush()
                injectMuteAndDarkBackground(view, url)
                if (CorexWebNavigation.isCorexOrigin(url)) {
                    injectBrandReplacement(view)
                }
                applyStoredResponsiveZoom(view)
                extractSiteChannelLinks(view, callbacks)
                val sanitizedTitle = view.title
                    ?.replace(BRAND_REGEX, BRAND_REPLACEMENT)
                    ?.takeIf { t -> t.isNotBlank() }
                    ?: BRAND_REPLACEMENT
                emit {
                    it.copy(
                        url = url ?: it.url,
                        title = sanitizedTitle,
                        isLoading = false,
                        progress = 100,
                    )
                }
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError,
            ) {
                super.onReceivedError(view, request, error)
                if (request.isForMainFrame) {
                    emit {
                        it.copy(
                            isLoading = false,
                            errorMessage = context.getString(R.string.web_error_no_internet),
                        )
                    }
                }
            }

            override fun onReceivedSslError(
                view: WebView,
                handler: SslErrorHandler,
                error: SslError,
            ) {
                // Never bypass SSL errors; cancel and surface clear message.
                handler.cancel()
                emit {
                    it.copy(
                        isLoading = false,
                        errorMessage = context.getString(R.string.web_error_ssl),
                    )
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                emit {
                    it.copy(
                        progress = newProgress,
                        isLoading = newProgress < 100,
                    )
                }
            }

            override fun onReceivedTitle(view: WebView, title: String?) {
                if (!title.isNullOrBlank()) {
                    emit { it.copy(title = title.replace(BRAND_REGEX, BRAND_REPLACEMENT)) }
                }
            }

            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?,
            ): Boolean {
                if (filePathCallback == null || fileChooserParams == null) return false
                return callbacks.onShowFileChooser(filePathCallback, fileChooserParams)
            }
        }

        return webView
    }

    fun applyDesktopMode(webView: WebView, desktopMode: Boolean) {
        val defaultUa = webView.getTag(R.id.webview_default_ua_tag) as? String
            ?: webView.settings.userAgentString
        val desiredUa = if (desktopMode) DESKTOP_USER_AGENT else defaultUa
        if (webView.settings.userAgentString != desiredUa) {
            webView.settings.userAgentString = desiredUa
            webView.reload()
        }
    }

    /**
     * Scales the webpage smaller so the entire site fits comfortably inside the compact
     * vertical floating panel in both portrait and landscape orientations.
     */
    fun applyResponsiveZoom(webView: WebView, isLandscape: Boolean) {
        webView.setTag(R.id.webview_landscape_tag, isLandscape)
        webView.settings.textZoom = if (isLandscape) 74 else 76
        applyStoredResponsiveZoom(webView)
    }

    private fun applyStoredResponsiveZoom(webView: WebView) {
        val isLandscape = webView.getTag(R.id.webview_landscape_tag) as? Boolean ?: false
        val zoomValue = if (isLandscape) "0.62" else "0.68"
        val js = """
            (function() {
                if (document.documentElement) {
                    document.documentElement.style.zoom = '$zoomValue';
                }
            })();
        """.trimIndent()
        runCatching { webView.evaluateJavascript(js, null) }
    }

    fun clearSessionData(context: Context, onComplete: () -> Unit = {}) {
        val tempWebView = runCatching { WebView(context) }.getOrNull()
        tempWebView?.clearCache(true)
        tempWebView?.clearHistory()
        tempWebView?.clearFormData()
        tempWebView?.destroy()
        WebStorage.getInstance().deleteAllData()
        val cookieManager = CookieManager.getInstance()
        cookieManager.removeAllCookies {
            cookieManager.flush()
            onComplete()
        }
    }

    fun pauseLightweight(webView: WebView?) {
        if (webView == null) return
        runCatching {
            webView.onPause()
            webView.pauseTimers()
        }
    }

    fun resumeLightweight(webView: WebView?) {
        if (webView == null) return
        runCatching {
            webView.onResume()
            webView.resumeTimers()
        }
    }

    fun destroySafely(webView: WebView?) {
        if (webView == null) return
        runCatching {
            webView.stopLoading()
            webView.onPause()
            webView.loadUrl("about:blank")
            webView.clearHistory()
            webView.removeAllViews()
            (webView.parent as? android.view.ViewGroup)?.removeView(webView)
            webView.destroy()
        }
    }

    fun getWebViewVersion(context: Context): String {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WebView.getCurrentWebViewPackage()?.versionName ?: "Sistema"
            } else {
                context.packageManager.getPackageInfo("com.google.android.webview", 0).versionName
                    ?: "Sistema"
            }
        }.getOrDefault("Sistema")
    }

    fun launchExternal(context: Context, rawUrl: String, callbacks: CorexWebCallbacks? = null) {
        val intent = runCatching {
            if (rawUrl.startsWith("intent://")) {
                Intent.parseUri(rawUrl, Intent.URI_INTENT_SCHEME)
            } else {
                Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl))
            }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }.getOrNull()

        if (intent == null) {
            callbacks?.onExternalLaunchError(context.getString(R.string.web_external_error))
            return
        }

        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            callbacks?.onExternalLaunchError(context.getString(R.string.web_external_error))
        } catch (_: SecurityException) {
            callbacks?.onExternalLaunchError(context.getString(R.string.web_external_error))
        }
    }
}
