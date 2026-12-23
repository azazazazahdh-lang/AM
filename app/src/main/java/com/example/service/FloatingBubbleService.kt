package com.example.service

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Display
import android.view.Gravity
import android.view.MotionEvent
import android.view.Surface
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.webkit.WebView
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.BubbleDisplayState
import com.example.data.CorexConfig
import com.example.data.OverlayPreferences
import com.example.overlay.BubblePhysics
import com.example.overlay.CorexWebCallbacks
import com.example.overlay.CorexWebNavigation
import com.example.overlay.CorexWebViewFactory
import com.example.overlay.LowEndDeviceHelper
import com.example.overlay.OverlayPermissionHelper
import com.example.overlay.OverlayServiceState
import com.example.overlay.ScreenBounds
import com.example.overlay.WebNavigationState
import kotlin.math.roundToInt

class FloatingBubbleService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var displayManager: DisplayManager
    private lateinit var preferences: OverlayPreferences
    private var notificationManager: NotificationManager? = null

    private var bubbleViews: OverlayBubbleViews? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var panelViews: OverlayPanelViews? = null
    private var panelParams: WindowManager.LayoutParams? = null
    private var overlayWebView: WebView? = null

    private var isBubbleAttached = false
    private var isPanelAttached = false
    private var isExpanded = false
    private var isHidden = false
    private var isPanelLargeMode = false
    private var isLowEndDevice = false
    private var lastLoadedBaseUrl: String = CorexConfig.BASE_URL
    private var lastRotation: Int = Surface.ROTATION_0
    private var snapAnimator: ValueAnimator? = null
    private var touchSlopPx: Float = 16f
    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingWebDragRunnable: Runnable? = null
    private var pendingRotationSettleRunnable: Runnable? = null

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            if (displayId != Display.DEFAULT_DISPLAY) return
            val rotation = currentDisplayRotation()
            if (rotation != lastRotation) {
                lastRotation = rotation
                handleOrientationChanged()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        displayManager = getSystemService(DisplayManager::class.java)
        notificationManager = getSystemService(NotificationManager::class.java)
        preferences = OverlayPreferences(this)
        isLowEndDevice = LowEndDeviceHelper.isLowEnd(this)
        touchSlopPx = ViewConfiguration.get(this).scaledTouchSlop.toFloat().coerceAtLeast(12f)
        lastRotation = currentDisplayRotation()
        displayManager.registerDisplayListener(displayListener, mainHandler)
        createNotificationChannel()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // Release detached WebView RAM when playing heavy games like Free Fire on ultra-low-end phones
        val isPressure = level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND ||
            level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL
        if (isPressure && !isExpanded && !isPanelAttached && overlayWebView != null) {
            pendingWebDragRunnable?.let { mainHandler.removeCallbacks(it) }
            pendingWebDragRunnable = null
            detachPanel()
            CorexWebViewFactory.destroySafely(overlayWebView)
            overlayWebView = null
            panelViews = null
            panelParams = null
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!OverlayPermissionHelper.canDrawOverlays(this)) {
            OverlayServiceState.setDisplayState(BubbleDisplayState.STOPPED)
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundCompat()

        when (intent?.action ?: CorexConfig.ACTION_START_OR_SHOW) {
            CorexConfig.ACTION_START_OR_SHOW -> showBubble()
            CorexConfig.ACTION_OPEN_URL -> {
                val targetUrl = com.example.overlay.CorexWebNavigation
                    .sanitizeExternalOrWebUrl(intent?.getStringExtra(CorexConfig.EXTRA_TARGET_URL))
                showBubble()
                expandPanel()
                if (targetUrl != null) {
                    overlayWebView?.loadUrl(targetUrl)
                }
            }
            CorexConfig.ACTION_HIDE -> hideOverlay()
            CorexConfig.ACTION_TOGGLE_EXPAND -> toggleExpand()
            CorexConfig.ACTION_COLLAPSE -> collapseToBubble()
            CorexConfig.ACTION_APPLY_SETTINGS -> applyLiveSettings()
            CorexConfig.ACTION_RELOAD_WEB -> overlayWebView?.reload()
            CorexConfig.ACTION_STOP -> {
                stopAndCleanup()
                return START_NOT_STICKY
            }
        }
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        lastRotation = currentDisplayRotation()
        handleOrientationChanged()
    }

    private fun handleOrientationChanged() {
        applyRotationLayout()
        pendingRotationSettleRunnable?.let { mainHandler.removeCallbacks(it) }
        val settle = Runnable { applyRotationLayout() }
        pendingRotationSettleRunnable = settle
        mainHandler.postDelayed(settle, 160L)
    }

    private fun applyRotationLayout() {
        val bounds = currentScreenBounds()
        val settings = preferences.settings.value
        val bubbleSizePx = OverlayViewBuilder.dp(this, settings.bubbleSize.dp.toFloat())

        bubbleParams?.let { params ->
            val clamped = BubblePhysics.snapToEdge(
                currentX = params.x,
                currentY = params.y,
                bubbleSizePx = bubbleSizePx,
                bounds = bounds,
                autoSnap = settings.autoSnapToEdge,
            )
            params.x = clamped.x
            params.y = clamped.y
            if (isBubbleAttached) {
                runCatching { windowManager.updateViewLayout(bubbleViews?.root, params) }
            }
            preferences.saveBubblePosition(clamped.x, clamped.y, clamped.edge)
            OverlayServiceState.updateBubblePosition(clamped.x, clamped.y, clamped.edge)
        }

        if (isPanelAttached && isExpanded) {
            repositionPanelForCurrentScreen()
            panelViews?.card?.invalidateOutline()
            overlayWebView?.requestLayout()
        }
    }

    private fun currentDisplayRotation(): Int =
        displayManager.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0

    override fun onDestroy() {
        pendingWebDragRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingWebDragRunnable = null
        pendingRotationSettleRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingRotationSettleRunnable = null
        runCatching { displayManager.unregisterDisplayListener(displayListener) }
        snapAnimator?.cancel()
        detachBubble()
        detachPanel()
        CorexWebViewFactory.destroySafely(overlayWebView)
        overlayWebView = null
        OverlayServiceState.setDisplayState(BubbleDisplayState.STOPPED)
        super.onDestroy()
    }

    private fun startForegroundCompat() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                CorexConfig.NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(CorexConfig.NOTIFICATION_ID, notification)
        }
    }

    private fun showBubble() {
        ensureBubbleCreated()
        isHidden = false
        attachBubbleIfNeeded()
        bubbleViews?.root?.visibility = View.VISIBLE
        if (!isExpanded) {
            val anim = bubbleViews?.root?.animate()
                ?.alpha(preferences.settings.value.bubbleOpacity)
                ?.scaleX(1f)
                ?.scaleY(1f)
                ?.setDuration(if (isLowEndDevice) 110L else 200L)
            if (!isLowEndDevice) anim?.setInterpolator(OvershootInterpolator(1.2f))
            anim?.start()
            OverlayServiceState.setDisplayState(BubbleDisplayState.COLLAPSED)
        } else {
            OverlayServiceState.setDisplayState(BubbleDisplayState.EXPANDED)
        }
        updateNotification()
    }

    private fun hideOverlay() {
        isHidden = true
        pendingWebDragRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingWebDragRunnable = null
        if (isExpanded) {
            collapseToBubble(hideAfter = true)
        } else {
            CorexWebViewFactory.pauseLightweight(overlayWebView)
            bubbleViews?.root?.visibility = View.GONE
            OverlayServiceState.setDisplayState(BubbleDisplayState.HIDDEN)
            updateNotification()
        }
    }

    private fun toggleExpand() {
        if (isHidden) {
            showBubble()
        }
        if (isExpanded) collapseToBubble() else expandPanel()
    }

    private fun expandPanel() {
        ensureBubbleCreated()
        ensurePanelCreated()
        isHidden = false
        isExpanded = true
        triggerHaptic()

        CorexWebViewFactory.resumeLightweight(overlayWebView)
        repositionPanelForCurrentScreen()
        attachPanelIfNeeded()

        bubbleViews?.root?.animate()
            ?.scaleX(if (isLowEndDevice) 0.9f else 0.78f)
            ?.scaleY(if (isLowEndDevice) 0.9f else 0.78f)
            ?.alpha(0f)
            ?.setDuration(if (isLowEndDevice) 90L else 140L)
            ?.withEndAction {
                bubbleViews?.root?.visibility = View.GONE
            }
            ?.start()

        panelViews?.root?.apply {
            visibility = View.VISIBLE
            alpha = 0f
            scaleX = if (isLowEndDevice) 0.95f else 0.86f
            scaleY = if (isLowEndDevice) 0.95f else 0.76f
            translationY = if (isLowEndDevice) 0f else -OverlayViewBuilder.dp(this@FloatingBubbleService, 14f).toFloat()
            val anim = animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .translationY(0f)
                .setDuration(if (isLowEndDevice) 120L else 240L)
            if (!isLowEndDevice) anim.setInterpolator(OvershootInterpolator(0.85f))
            anim.start()
        }

        OverlayServiceState.setDisplayState(BubbleDisplayState.EXPANDED)
        updateNotification()
    }

    private fun collapseToBubble(hideAfter: Boolean = false) {
        if (!isExpanded && !hideAfter) return
        isExpanded = false
        pendingWebDragRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingWebDragRunnable = null
        triggerHaptic()

        panelViews?.root?.animate()
            ?.alpha(0f)
            ?.scaleX(if (isLowEndDevice) 0.95f else 0.86f)
            ?.scaleY(if (isLowEndDevice) 0.95f else 0.76f)
            ?.setDuration(if (isLowEndDevice) 100L else 170L)
            ?.setInterpolator(DecelerateInterpolator())
            ?.setListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    panelViews?.root?.animate()?.setListener(null)
                    detachPanel()
                    CorexWebViewFactory.pauseLightweight(overlayWebView)
                    if (hideAfter) {
                        bubbleViews?.root?.visibility = View.GONE
                        OverlayServiceState.setDisplayState(BubbleDisplayState.HIDDEN)
                    } else {
                        attachBubbleIfNeeded()
                        bubbleViews?.root?.apply {
                            visibility = View.VISIBLE
                            scaleX = if (isLowEndDevice) 0.9f else 0.76f
                            scaleY = if (isLowEndDevice) 0.9f else 0.76f
                            alpha = 0f
                            val anim = animate()
                                .alpha(preferences.settings.value.bubbleOpacity)
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(if (isLowEndDevice) 110L else 200L)
                            if (!isLowEndDevice) anim.setInterpolator(OvershootInterpolator(1.2f))
                            anim.start()
                        }
                        OverlayServiceState.setDisplayState(BubbleDisplayState.COLLAPSED)
                    }
                    updateNotification()
                }
            })
            ?.start()
    }

    private fun applyLiveSettings() {
        val settings = preferences.settings.value
        val sizePx = OverlayViewBuilder.dp(this, settings.bubbleSize.dp.toFloat())
        bubbleViews?.let { views ->
            views.orbContainer.layoutParams = views.orbContainer.layoutParams.apply {
                width = sizePx
                height = sizePx
            }
            val iconSize = (sizePx * 0.78f).toInt().coerceAtLeast(OverlayViewBuilder.dp(this, 28f))
            views.iconView.layoutParams = views.iconView.layoutParams.apply {
                width = iconSize
                height = iconSize
            }
            if (!isExpanded && !isHidden) {
                views.root.alpha = settings.bubbleOpacity
            }
        }
        bubbleParams?.let { params ->
            params.width = sizePx
            params.height = sizePx
            val clamped = BubblePhysics.snapToEdge(
                params.x,
                params.y,
                sizePx,
                currentScreenBounds(),
                settings.autoSnapToEdge,
            )
            params.x = clamped.x
            params.y = clamped.y
            if (isBubbleAttached) {
                runCatching { windowManager.updateViewLayout(bubbleViews?.root, params) }
            }
            OverlayServiceState.updateBubblePosition(clamped.x, clamped.y, clamped.edge)
        }
        overlayWebView?.let { webView ->
            CorexWebViewFactory.applyDesktopMode(webView, settings.desktopUserAgent)
            val configuredUrl = CorexWebNavigation.sanitizePanelSiteUrl(settings.customSiteUrl)
                ?: CorexConfig.BASE_URL
            if (configuredUrl != lastLoadedBaseUrl) {
                lastLoadedBaseUrl = configuredUrl
                webView.loadUrl(configuredUrl)
            }
        }
        if (isPanelAttached && isExpanded) {
            repositionPanelForCurrentScreen()
        }
    }

    private fun stopAndCleanup() {
        snapAnimator?.cancel()
        detachBubble()
        detachPanel()
        CorexWebViewFactory.destroySafely(overlayWebView)
        overlayWebView = null
        OverlayServiceState.setDisplayState(BubbleDisplayState.STOPPED)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun ensureBubbleCreated() {
        if (bubbleViews != null) return
        val settings = preferences.settings.value
        val sizePx = OverlayViewBuilder.dp(this, settings.bubbleSize.dp.toFloat())
        val views = OverlayViewBuilder.buildBubble(this, sizePx)
        val bounds = currentScreenBounds()
        val initialPos = if (settings.savedBubbleX >= 0) {
            BubblePhysics.clampPosition(
                settings.savedBubbleX,
                settings.savedBubbleY,
                sizePx,
                bounds,
            )
        } else {
            BubblePhysics.defaultPosition(sizePx, bounds, settings.savedEdge)
        }

        val params = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = initialPos.x
            y = initialPos.y
        }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f

        views.orbContainer.setOnTouchListener { view, event ->
            val currentParams = bubbleParams ?: return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    snapAnimator?.cancel()
                    initialX = currentParams.x
                    initialY = currentParams.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    view.animate().scaleX(0.9f).scaleY(0.9f).setDuration(90L).start()
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).roundToInt()
                    val dy = (event.rawY - initialTouchY).roundToInt()
                    val currentSize = currentParams.width
                    val clamped = BubblePhysics.clampPosition(
                        initialX + dx,
                        initialY + dy,
                        currentSize,
                        currentScreenBounds(),
                    )
                    currentParams.x = clamped.x
                    currentParams.y = clamped.y
                    if (isBubbleAttached) {
                        runCatching { windowManager.updateViewLayout(views.root, currentParams) }
                    }
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    view.animate().scaleX(1f).scaleY(1f).setDuration(120L).start()
                    val deltaX = event.rawX - initialTouchX
                    val deltaY = event.rawY - initialTouchY
                    if (event.actionMasked == MotionEvent.ACTION_UP &&
                        BubblePhysics.isTap(deltaX, deltaY, touchSlopPx)
                    ) {
                        expandPanel()
                    } else {
                        val liveSettings = preferences.settings.value
                        val target = BubblePhysics.snapToEdge(
                            currentX = currentParams.x,
                            currentY = currentParams.y,
                            bubbleSizePx = currentParams.width,
                            bounds = currentScreenBounds(),
                            autoSnap = liveSettings.autoSnapToEdge,
                        )
                        animateBubbleSnap(currentParams, views.root, target.x, target.y, target.edge)
                    }
                    true
                }

                else -> false
            }
        }

        bubbleViews = views
        bubbleParams = params
        OverlayServiceState.updateBubblePosition(initialPos.x, initialPos.y, initialPos.edge)
    }

    private fun animateBubbleSnap(
        params: WindowManager.LayoutParams,
        root: View,
        targetX: Int,
        targetY: Int,
        edge: com.example.data.SnapEdge,
    ) {
        val startX = params.x
        val startY = params.y
        snapAnimator?.cancel()
        snapAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 240L
            interpolator = OvershootInterpolator(0.85f)
            addUpdateListener { anim ->
                val f = anim.animatedValue as Float
                params.x = (startX + (targetX - startX) * f).roundToInt()
                params.y = (startY + (targetY - startY) * f).roundToInt()
                if (isBubbleAttached) {
                    runCatching { windowManager.updateViewLayout(root, params) }
                }
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    preferences.saveBubblePosition(targetX, targetY, edge)
                    OverlayServiceState.updateBubblePosition(targetX, targetY, edge)
                    triggerHaptic()
                }
            })
            start()
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun ensurePanelCreated() {
        if (panelViews != null) return
        val settings = preferences.settings.value
        val webView = CorexWebViewFactory.create(
            context = this,
            desktopUserAgent = settings.desktopUserAgent,
            callbacks = object : CorexWebCallbacks {
                override fun onStateChanged(state: WebNavigationState) {
                    updatePanelWebState(state)
                    OverlayServiceState.updateWebStatus(
                        url = state.url,
                        isLoading = state.isLoading,
                        progress = state.progress,
                        error = state.errorMessage,
                        clearError = state.errorMessage == null,
                    )
                }

                override fun onExternalLaunchError(message: String) {
                    OverlayServiceState.updateWebStatus(error = message)
                }

                override fun onSiteLinksDetected(links: com.example.data.SiteChannelLinks) {
                    OverlayServiceState.mergeDetectedLinks(links)
                    preferences.saveChannelLinks(
                        telegramUrl = links.telegramUrl ?: preferences.settings.value.savedTelegramUrl,
                        resellersUrl = links.resellersUrl ?: preferences.settings.value.savedResellersUrl,
                        supportUrl = links.supportUrl ?: preferences.settings.value.savedSupportUrl,
                    )
                }
            },
        )
        webView.setBackgroundColor(Color.TRANSPARENT)
        overlayWebView = webView

        val views = OverlayViewBuilder.buildPanel(
            context = this,
            webView = webView,
            onRetry = {
                panelViews?.errorOverlay?.visibility = View.GONE
                webView.reload()
            },
        )

        // Helper to clamp and apply panel drag position immediately
        fun movePanelTo(rawX: Int, rawY: Int) {
            val currentParams = panelParams ?: return
            val clamped = BubblePhysics.clampPanelPosition(
                rawX = rawX,
                rawY = rawY,
                panelWidthPx = currentParams.width,
                panelHeightPx = currentParams.height,
                bounds = currentScreenBounds(),
                marginPx = OverlayViewBuilder.dp(this, 6f),
            )
            currentParams.x = clamped.first
            currentParams.y = clamped.second
            if (isPanelAttached) {
                runCatching { windowManager.updateViewLayout(views.root, currentParams) }
            }
        }

        // 1) Minimize (−) button: single short tap minimizes; hold or drag moves the panel freely
        var minStartX = 0
        var minStartY = 0
        var minTouchX = 0f
        var minTouchY = 0f
        var minDownTime = 0L
        var minDragged = false
        val holdMoveThresholdMs = 240L
        views.minimizeButton.setOnTouchListener { btn, event ->
            val currentParams = panelParams ?: return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    minStartX = currentParams.x
                    minStartY = currentParams.y
                    minTouchX = event.rawX
                    minTouchY = event.rawY
                    minDownTime = event.downTime
                    minDragged = false
                    btn.isPressed = true
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val deltaX = event.rawX - minTouchX
                    val deltaY = event.rawY - minTouchY
                    if (!minDragged && !BubblePhysics.isTap(deltaX, deltaY, touchSlopPx)) {
                        minDragged = true
                        btn.isPressed = false
                        triggerHaptic()
                    }
                    if (minDragged) {
                        movePanelTo(minStartX + deltaX.roundToInt(), minStartY + deltaY.roundToInt())
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    btn.isPressed = false
                    val deltaX = event.rawX - minTouchX
                    val deltaY = event.rawY - minTouchY
                    val heldDuration = event.eventTime - minDownTime
                    val isShortTap = !minDragged &&
                        BubblePhysics.isTap(deltaX, deltaY, touchSlopPx) &&
                        heldDuration < holdMoveThresholdMs
                    if (isShortTap) {
                        collapseToBubble()
                    }
                    true
                }

                MotionEvent.ACTION_CANCEL -> {
                    btn.isPressed = false
                    true
                }

                else -> false
            }
        }

        // 2) Invisible top edge drag strip for immediate panel dragging
        var topStartX = 0
        var topStartY = 0
        var topTouchX = 0f
        var topTouchY = 0f
        views.topDragZone.setOnTouchListener { _, event ->
            val currentParams = panelParams ?: return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    topStartX = currentParams.x
                    topStartY = currentParams.y
                    topTouchX = event.rawX
                    topTouchY = event.rawY
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - topTouchX).roundToInt()
                    val dy = (event.rawY - topTouchY).roundToInt()
                    movePanelTo(topStartX + dx, topStartY + dy)
                    true
                }

                else -> false
            }
        }

        // 3) Drag from inside the webpage by holding briefly (~220ms) and moving; quick taps/scrolls stay in WebView
        var webStartX = 0
        var webStartY = 0
        var webTouchX = 0f
        var webTouchY = 0f
        var isDraggingFromWeb = false
        webView.setOnTouchListener { v, event ->
            val currentParams = panelParams ?: return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    pendingWebDragRunnable?.let { mainHandler.removeCallbacks(it) }
                    webStartX = currentParams.x
                    webStartY = currentParams.y
                    webTouchX = event.rawX
                    webTouchY = event.rawY
                    isDraggingFromWeb = false
                    val runnable = Runnable {
                        isDraggingFromWeb = true
                        triggerHaptic()
                        val cancelEvent = MotionEvent.obtain(event).apply {
                            action = MotionEvent.ACTION_CANCEL
                        }
                        v.onTouchEvent(cancelEvent)
                        cancelEvent.recycle()
                    }
                    pendingWebDragRunnable = runnable
                    mainHandler.postDelayed(runnable, 220L)
                    false
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - webTouchX
                    val dy = event.rawY - webTouchY
                    if (isDraggingFromWeb) {
                        movePanelTo(webStartX + dx.roundToInt(), webStartY + dy.roundToInt())
                        true
                    } else {
                        if (!BubblePhysics.isTap(dx, dy, touchSlopPx)) {
                            pendingWebDragRunnable?.let { mainHandler.removeCallbacks(it) }
                            pendingWebDragRunnable = null
                        }
                        false
                    }
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    pendingWebDragRunnable?.let { mainHandler.removeCallbacks(it) }
                    pendingWebDragRunnable = null
                    val consumed = isDraggingFromWeb
                    isDraggingFromWeb = false
                    consumed
                }

                else -> false
            }
        }

        val initialBounds = currentScreenBounds()
        val geometry = computeCurrentPanelGeometry(initialBounds)
        val params = WindowManager.LayoutParams(
            geometry.widthPx,
            geometry.heightPx,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = geometry.x
            y = geometry.y
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }

        panelViews = views
        panelParams = params
        CorexWebViewFactory.applyResponsiveZoom(
            webView,
            isLandscape = initialBounds.widthPx > initialBounds.heightPx,
        )
        val initialUrl = CorexWebNavigation.sanitizePanelSiteUrl(settings.customSiteUrl)
            ?: CorexConfig.BASE_URL
        lastLoadedBaseUrl = initialUrl
        webView.loadUrl(initialUrl)
    }

    private fun updatePanelWebState(state: WebNavigationState) {
        val views = panelViews ?: return
        views.progressBar.visibility = if (state.isLoading) View.VISIBLE else View.GONE
        views.progressBar.progress = state.progress

        if (state.errorMessage != null) {
            views.errorText.text = state.errorMessage
            views.errorOverlay.visibility = View.VISIBLE
        } else {
            views.errorOverlay.visibility = View.GONE
        }
    }

    private fun repositionPanelForCurrentScreen() {
        val params = panelParams ?: return
        val bounds = currentScreenBounds()
        val isLandscape = bounds.widthPx > bounds.heightPx
        val geometry = computeCurrentPanelGeometry(bounds)
        params.width = geometry.widthPx
        params.height = geometry.heightPx
        params.x = geometry.x
        params.y = geometry.y
        if (isPanelAttached) {
            runCatching { windowManager.updateViewLayout(panelViews?.root, params) }
        }
        overlayWebView?.let { CorexWebViewFactory.applyResponsiveZoom(it, isLandscape) }
    }

    private fun computeCurrentPanelGeometry(bounds: ScreenBounds = currentScreenBounds()): com.example.overlay.PanelGeometry {
        val isLandscape = bounds.widthPx > bounds.heightPx
        return BubblePhysics.computePanelGeometry(
            bounds = bounds,
            heightFraction = if (isLandscape) {
                0.88f
            } else if (isPanelLargeMode) {
                0.80f
            } else {
                preferences.settings.value.panelHeightFraction.coerceAtMost(0.72f)
            },
            maxPanelWidthPx = OverlayViewBuilder.dp(
                this,
                if (isLandscape) 520f else if (isPanelLargeMode) 420f else 305f,
            ),
            horizontalMarginPx = OverlayViewBuilder.dp(this, if (isLandscape) 12f else 14f),
        )
    }

    private fun attachBubbleIfNeeded() {
        val view = bubbleViews?.root ?: return
        val params = bubbleParams ?: return
        if (!isBubbleAttached) {
            runCatching {
                windowManager.addView(view, params)
                isBubbleAttached = true
            }
        }
    }

    private fun detachBubble() {
        bubbleViews?.root?.animate()?.cancel()
        if (isBubbleAttached) {
            runCatching { windowManager.removeView(bubbleViews?.root) }
            isBubbleAttached = false
        }
    }

    private fun attachPanelIfNeeded() {
        val view = panelViews?.root ?: return
        val params = panelParams ?: return
        if (!isPanelAttached) {
            runCatching {
                windowManager.addView(view, params)
                isPanelAttached = true
            }
        }
    }

    private fun detachPanel() {
        panelViews?.root?.animate()?.cancel()
        if (isPanelAttached) {
            runCatching { windowManager.removeView(panelViews?.root) }
            isPanelAttached = false
        }
    }

    private fun currentScreenBounds(): ScreenBounds {
        val margin = OverlayViewBuilder.dp(this, 8f)
        val configLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

        val rawBounds = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val metrics = windowManager.currentWindowMetrics
            val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout(),
            )
            ScreenBounds(
                widthPx = metrics.bounds.width(),
                heightPx = metrics.bounds.height(),
                topInsetPx = insets.top,
                bottomInsetPx = insets.bottom,
                edgeMarginPx = margin,
            )
        } else {
            val dm = resources.displayMetrics
            val statusBarFallback = OverlayViewBuilder.dp(this, 28f)
            val navBarFallback = OverlayViewBuilder.dp(this, 24f)
            ScreenBounds(
                widthPx = dm.widthPixels,
                heightPx = dm.heightPixels,
                topInsetPx = statusBarFallback,
                bottomInsetPx = navBarFallback,
                edgeMarginPx = margin,
            )
        }

        // Guard against mid-transition WindowMetrics before the compositor swaps axes
        val shouldSwap = (configLandscape && rawBounds.widthPx < rawBounds.heightPx) ||
            (!configLandscape && rawBounds.widthPx > rawBounds.heightPx)
        return if (shouldSwap) {
            rawBounds.copy(widthPx = rawBounds.heightPx, heightPx = rawBounds.widthPx)
        } else {
            rawBounds
        }
    }

    private fun overlayWindowType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

    private fun triggerHaptic() {
        if (!preferences.settings.value.hapticFeedback) return
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(18L)
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CorexConfig.NOTIFICATION_CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.notif_channel_desc)
                setShowBadge(false)
            }
            notificationManager?.createNotificationChannel(channel)
        }
    }

    private fun updateNotification() {
        notificationManager?.notify(CorexConfig.NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            100,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val toggleAction = if (isHidden) {
            NotificationCompat.Action.Builder(
                0,
                getString(R.string.notif_action_show),
                servicePendingIntent(CorexConfig.ACTION_START_OR_SHOW, 101),
            ).build()
        } else {
            NotificationCompat.Action.Builder(
                0,
                getString(R.string.notif_action_hide),
                servicePendingIntent(CorexConfig.ACTION_HIDE, 102),
            ).build()
        }

        val closeAction = NotificationCompat.Action.Builder(
            0,
            getString(R.string.notif_action_close),
            servicePendingIntent(CorexConfig.ACTION_STOP, 103),
        ).build()

        val statusText = when {
            isHidden -> getString(R.string.notif_text_hidden)
            isExpanded -> getString(R.string.notif_text_expanded)
            else -> getString(R.string.notif_text_visible)
        }

        return NotificationCompat.Builder(this, CorexConfig.NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_corex)
            .setContentTitle(getString(R.string.notif_title_active))
            .setContentText(statusText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppIntent)
            .addAction(toggleAction)
            .addAction(closeAction)
            .build()
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, FloatingBubbleService::class.java).setAction(action)
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        fun dispatch(context: Context, action: String) {
            val intent = Intent(context, FloatingBubbleService::class.java).setAction(action)
            if (action == CorexConfig.ACTION_STOP) {
                context.stopService(intent)
                return
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun openUrlInBubble(context: Context, url: String) {
            val intent = Intent(context, FloatingBubbleService::class.java)
                .setAction(CorexConfig.ACTION_OPEN_URL)
                .putExtra(CorexConfig.EXTRA_TARGET_URL, url)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
