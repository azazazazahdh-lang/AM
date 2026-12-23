package com.example.service

import android.content.Context
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewOutlineProvider
import android.webkit.WebView
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.example.R

data class OverlayPanelViews(
    val root: FrameLayout,
    val card: FrameLayout,
    val topDragZone: View,
    val progressBar: ProgressBar,
    val errorOverlay: LinearLayout,
    val errorText: TextView,
    val retryButton: TextView,
    val minimizeButton: ImageButton,
)

data class OverlayBubbleViews(
    val root: FrameLayout,
    val orbContainer: FrameLayout,
    val iconView: ImageView,
    val pulseDot: View,
)

object OverlayViewBuilder {

    fun buildBubble(context: Context, sizePx: Int): OverlayBubbleViews {
        val root = FrameLayout(context).apply {
            clipChildren = false
            clipToPadding = false
        }

        val orbContainer = FrameLayout(context).apply {
            background = ContextCompat.getDrawable(context, R.drawable.bg_bubble_orb)
            elevation = dp(context, 4f).toFloat()
            contentDescription = context.getString(R.string.cd_bubble_icon)
            isClickable = true
            isFocusable = true
        }

        val iconSize = (sizePx * 0.78f).toInt().coerceAtLeast(dp(context, 28f))
        val iconView = ImageView(context).apply {
            setImageResource(R.drawable.ic_anthony_mods_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = context.getString(R.string.cd_bubble_icon)
            alpha = 0.96f
        }
        orbContainer.addView(
            iconView,
            FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER),
        )

        val dotSize = dp(context, 8.5f)
        val pulseDot = View(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#FB7185"))
                setStroke(dp(context, 1.4f), Color.parseColor("#FFE4E6"))
            }
        }
        val dotParams = FrameLayout.LayoutParams(dotSize, dotSize, Gravity.TOP or Gravity.END).apply {
            topMargin = dp(context, 6.5f)
            marginEnd = dp(context, 6.5f)
        }
        orbContainer.addView(pulseDot, dotParams)

        root.addView(
            orbContainer,
            FrameLayout.LayoutParams(sizePx, sizePx, Gravity.CENTER),
        )

        return OverlayBubbleViews(root, orbContainer, iconView, pulseDot)
    }

    fun buildPanel(
        context: Context,
        webView: WebView,
        onRetry: () -> Unit,
    ): OverlayPanelViews {
        val displayFont = runCatching {
            ResourcesCompat.getFont(context, R.font.space_grotesk)
        }.getOrNull() ?: Typeface.DEFAULT_BOLD

        // Completely transparent root wrapper with zero outer borders
        val root = FrameLayout(context).apply {
            setBackgroundColor(Color.TRANSPARENT)
            clipChildren = false
            clipToPadding = false
        }

        val card = FrameLayout(context).apply {
            background = ContextCompat.getDrawable(context, R.drawable.bg_panel_glass)
            elevation = 0f
            val radius = dp(context, 28f).toFloat()
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, radius)
                }
            }
            clipToOutline = true
        }

        // Full edge-to-edge WebView filling the transparent rounded panel
        card.addView(
            webView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )

        // Subtle inline error fallback only when network/SSL fails
        val errorOverlay = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#D814080E"))
            setPadding(dp(context, 24f), dp(context, 24f), dp(context, 24f), dp(context, 24f))
            visibility = View.GONE
        }
        val errorTitle = TextView(context).apply {
            text = context.getString(R.string.web_error_title)
            setTextColor(Color.parseColor("#FFF1F2"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = displayFont
            gravity = Gravity.CENTER
        }
        val errorText = TextView(context).apply {
            text = context.getString(R.string.web_error_no_internet)
            setTextColor(Color.parseColor("#FECDD3"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            gravity = Gravity.CENTER
            setPadding(0, dp(context, 8f), 0, dp(context, 18f))
        }
        val retryButton = TextView(context).apply {
            text = context.getString(R.string.web_action_retry)
            setTextColor(Color.parseColor("#1C050C"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = displayFont
            gravity = Gravity.CENTER
            minHeight = dp(context, 48f)
            setPadding(dp(context, 24f), dp(context, 10f), dp(context, 24f), dp(context, 10f))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(context, 99f).toFloat()
                setColor(Color.parseColor("#FB7185"))
            }
            setOnClickListener { onRetry() }
        }
        errorOverlay.addView(errorTitle)
        errorOverlay.addView(errorText)
        errorOverlay.addView(retryButton)
        card.addView(
            errorOverlay,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )

        // Hairline ruby-water shimmer progress bar along top edge while loading
        val progressBar = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            visibility = View.GONE
            progressDrawable.setTint(Color.parseColor("#FB7185"))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                progressTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#FB7185"))
            }
        }
        card.addView(
            progressBar,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                dp(context, 2f),
                Gravity.TOP,
            ),
        )

        // Invisible top drag zone so users can also grab & move directly from the top edge
        val topDragZone = View(context).apply {
            setBackgroundColor(Color.TRANSPARENT)
        }
        card.addView(
            topDragZone,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                dp(context, 22f),
                Gravity.TOP,
            ).apply {
                marginEnd = dp(context, 52f)
            },
        )

        // Tiny borderless Minimize (−) button tucked inside the top-right corner of the panel
        // Accessible 48dp hit target with very small 16dp visual icon and NO border.
        val minimizeButton = ImageButton(context).apply {
            setImageResource(R.drawable.ic_panel_minimize)
            scaleType = ImageView.ScaleType.FIT_CENTER
            background = ContextCompat.getDrawable(context, R.drawable.bg_panel_btn)
            val pad = dp(context, 16f)
            setPadding(pad, pad, pad, pad)
            alpha = 0.85f
            contentDescription = context.getString(R.string.bubble_action_minimize)
            isClickable = true
            isFocusable = true
        }
        card.addView(
            minimizeButton,
            FrameLayout.LayoutParams(
                dp(context, 48f),
                dp(context, 48f),
                Gravity.TOP or Gravity.END,
            ).apply {
                topMargin = dp(context, 2f)
                marginEnd = dp(context, 2f)
            },
        )

        root.addView(
            card,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )

        return OverlayPanelViews(
            root = root,
            card = card,
            topDragZone = topDragZone,
            progressBar = progressBar,
            errorOverlay = errorOverlay,
            errorText = errorText,
            retryButton = retryButton,
            minimizeButton = minimizeButton,
        )
    }

    fun dp(context: Context, value: Float): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value,
            context.resources.displayMetrics,
        ).toInt()
}
