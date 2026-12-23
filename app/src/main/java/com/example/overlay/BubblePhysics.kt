package com.example.overlay

import com.example.data.BubbleDisplayState
import com.example.data.SnapEdge
import kotlin.math.hypot
import kotlin.math.roundToInt

data class ScreenBounds(
    val widthPx: Int,
    val heightPx: Int,
    val topInsetPx: Int = 0,
    val bottomInsetPx: Int = 0,
    val edgeMarginPx: Int = 0,
)

data class BubblePosition(
    val x: Int,
    val y: Int,
    val edge: SnapEdge,
)

data class PanelGeometry(
    val x: Int,
    val y: Int,
    val widthPx: Int,
    val heightPx: Int,
)

object BubblePhysics {

    /**
     * Clamps a bubble origin (top-left pixel coordinates) inside the usable screen bounds.
     */
    fun clampPosition(
        rawX: Int,
        rawY: Int,
        bubbleSizePx: Int,
        bounds: ScreenBounds,
    ): BubblePosition {
        val minX = bounds.edgeMarginPx
        val maxX = (bounds.widthPx - bubbleSizePx - bounds.edgeMarginPx).coerceAtLeast(minX)
        val minY = bounds.topInsetPx + bounds.edgeMarginPx
        val maxY = (bounds.heightPx - bounds.bottomInsetPx - bubbleSizePx - bounds.edgeMarginPx)
            .coerceAtLeast(minY)

        val clampedX = rawX.coerceIn(minX, maxX)
        val clampedY = rawY.coerceIn(minY, maxY)
        val centerX = clampedX + bubbleSizePx / 2f
        val edge = if (centerX < bounds.widthPx / 2f) SnapEdge.LEFT else SnapEdge.RIGHT
        return BubblePosition(clampedX, clampedY, edge)
    }

    /**
     * Snaps the bubble horizontally to the nearest left or right screen edge when autoSnap is true,
     * while preserving a safe vertical coordinate.
     */
    fun snapToEdge(
        currentX: Int,
        currentY: Int,
        bubbleSizePx: Int,
        bounds: ScreenBounds,
        autoSnap: Boolean,
    ): BubblePosition {
        val clamped = clampPosition(currentX, currentY, bubbleSizePx, bounds)
        if (!autoSnap) return clamped

        val minX = bounds.edgeMarginPx
        val maxX = (bounds.widthPx - bubbleSizePx - bounds.edgeMarginPx).coerceAtLeast(minX)
        val centerX = clamped.x + bubbleSizePx / 2f
        return if (centerX < bounds.widthPx / 2f) {
            BubblePosition(minX, clamped.y, SnapEdge.LEFT)
        } else {
            BubblePosition(maxX, clamped.y, SnapEdge.RIGHT)
        }
    }

    /**
     * Distinguishes a deliberate drag gesture from a tap (used for expand/collapse toggling).
     */
    fun isTap(
        deltaX: Float,
        deltaY: Float,
        touchSlopPx: Float,
    ): Boolean = hypot(deltaX.toDouble(), deltaY.toDouble()) <= touchSlopPx.toDouble()

    /**
     * Computes an initial bubble position when no prior position has been saved.
     */
    fun defaultPosition(
        bubbleSizePx: Int,
        bounds: ScreenBounds,
        preferredEdge: SnapEdge = SnapEdge.RIGHT,
    ): BubblePosition {
        val minX = bounds.edgeMarginPx
        val maxX = (bounds.widthPx - bubbleSizePx - bounds.edgeMarginPx).coerceAtLeast(minX)
        val targetX = if (preferredEdge == SnapEdge.LEFT) minX else maxX
        val usableHeight = (bounds.heightPx - bounds.topInsetPx - bounds.bottomInsetPx).coerceAtLeast(bubbleSizePx)
        val targetY = bounds.topInsetPx + (usableHeight * 0.28f).roundToInt()
        return clampPosition(targetX, targetY, bubbleSizePx, bounds)
    }

    /**
     * Computes adaptive floating panel geometry that fits cleanly on phones, landscape, and tablets.
     */
    fun computePanelGeometry(
        bounds: ScreenBounds,
        heightFraction: Float,
        maxPanelWidthPx: Int,
        horizontalMarginPx: Int,
        preferredY: Int? = null,
    ): PanelGeometry {
        val isLandscape = bounds.widthPx > bounds.heightPx
        val usableWidth = (bounds.widthPx - horizontalMarginPx * 2).coerceAtLeast(220)
        val panelWidth = if (isLandscape) {
            (usableWidth * 0.62f).roundToInt()
                .coerceIn(220.coerceAtMost(usableWidth), maxPanelWidthPx.coerceAtMost(usableWidth))
        } else {
            (usableWidth * 0.80f).roundToInt()
                .coerceIn(220.coerceAtMost(usableWidth), maxPanelWidthPx.coerceAtMost(usableWidth))
        }
        val usableHeight = (bounds.heightPx - bounds.topInsetPx - bounds.bottomInsetPx - horizontalMarginPx * 2)
            .coerceAtLeast(260)
        val targetFraction = if (isLandscape) {
            heightFraction.coerceIn(0.86f, 0.94f)
        } else {
            heightFraction.coerceIn(0.50f, 0.80f)
        }
        val panelHeight = (usableHeight * targetFraction).roundToInt()
            .coerceIn(260.coerceAtMost(usableHeight), usableHeight)

        val x = ((bounds.widthPx - panelWidth) / 2f).roundToInt().coerceAtLeast(horizontalMarginPx)
        val minY = bounds.topInsetPx + horizontalMarginPx
        val maxY = (bounds.heightPx - bounds.bottomInsetPx - panelHeight - horizontalMarginPx)
            .coerceAtLeast(minY)
        val defaultY = bounds.topInsetPx + ((bounds.heightPx - bounds.topInsetPx - bounds.bottomInsetPx - panelHeight) / 2f)
            .roundToInt()
        val y = (preferredY ?: defaultY).coerceIn(minY, maxY)

        return PanelGeometry(x = x, y = y, widthPx = panelWidth, heightPx = panelHeight)
    }

    /**
     * Clamps a dragged panel top-left origin so the header stays reachable inside the screen.
     */
    fun clampPanelPosition(
        rawX: Int,
        rawY: Int,
        panelWidthPx: Int,
        panelHeightPx: Int,
        bounds: ScreenBounds,
        marginPx: Int,
    ): Pair<Int, Int> {
        val minX = marginPx
        val maxX = (bounds.widthPx - panelWidthPx - marginPx).coerceAtLeast(minX)
        val minY = bounds.topInsetPx + marginPx
        val maxY = (bounds.heightPx - bounds.bottomInsetPx - panelHeightPx - marginPx).coerceAtLeast(minY)
        return rawX.coerceIn(minX, maxX) to rawY.coerceIn(minY, maxY)
    }

    /**
     * Pure state transition helper for the bubble visibility state machine.
     */
    fun nextStateOnBubbleTap(current: BubbleDisplayState): BubbleDisplayState = when (current) {
        BubbleDisplayState.COLLAPSED -> BubbleDisplayState.EXPANDED
        BubbleDisplayState.EXPANDED -> BubbleDisplayState.COLLAPSED
        BubbleDisplayState.HIDDEN -> BubbleDisplayState.COLLAPSED
        BubbleDisplayState.STOPPED -> BubbleDisplayState.COLLAPSED
    }
}
