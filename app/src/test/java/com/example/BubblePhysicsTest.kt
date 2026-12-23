package com.example

import com.example.data.BubbleDisplayState
import com.example.data.SnapEdge
import com.example.overlay.BubblePhysics
import com.example.overlay.ScreenBounds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

class BubblePhysicsTest {

    private val phoneBounds = ScreenBounds(
        widthPx = 1080,
        heightPx = 2400,
        topInsetPx = 80,
        bottomInsetPx = 60,
        edgeMarginPx = 24,
    )

    private val bubbleSize = 160

    @Test
    fun `clampPosition keeps bubble strictly inside safe screen bounds`() {
        val topLeft = BubblePhysics.clampPosition(-200, -100, bubbleSize, phoneBounds)
        assertEquals(24, topLeft.x)
        assertEquals(104, topLeft.y)
        assertEquals(SnapEdge.LEFT, topLeft.edge)

        val bottomRight = BubblePhysics.clampPosition(2000, 3000, bubbleSize, phoneBounds)
        assertEquals(1080 - bubbleSize - 24, bottomRight.x)
        assertEquals(2400 - 60 - bubbleSize - 24, bottomRight.y)
        assertEquals(SnapEdge.RIGHT, bottomRight.edge)
    }

    @Test
    fun `snapToEdge anchors bubble to nearest horizontal edge when enabled`() {
        val leftSide = BubblePhysics.snapToEdge(300, 600, bubbleSize, phoneBounds, autoSnap = true)
        assertEquals(24, leftSide.x)
        assertEquals(600, leftSide.y)
        assertEquals(SnapEdge.LEFT, leftSide.edge)

        val rightSide = BubblePhysics.snapToEdge(700, 600, bubbleSize, phoneBounds, autoSnap = true)
        assertEquals(1080 - bubbleSize - 24, rightSide.x)
        assertEquals(600, rightSide.y)
        assertEquals(SnapEdge.RIGHT, rightSide.edge)
    }

    @Test
    fun `snapToEdge preserves free position when autoSnap is disabled`() {
        val freePos = BubblePhysics.snapToEdge(410, 820, bubbleSize, phoneBounds, autoSnap = false)
        assertEquals(410, freePos.x)
        assertEquals(820, freePos.y)
    }

    @Test
    fun `isTap distinguishes taps from deliberate drags`() {
        assertTrue(BubblePhysics.isTap(3f, -4f, touchSlopPx = 12f))
        assertTrue(BubblePhysics.isTap(0f, 12f, touchSlopPx = 12f))
        assertFalse(BubblePhysics.isTap(20f, 5f, touchSlopPx = 12f))
        assertFalse(BubblePhysics.isTap(9f, 9f, touchSlopPx = 12f))
    }

    @Test
    fun `computePanelGeometry adapts cleanly across phone and tablet screens`() {
        val phonePanel = BubblePhysics.computePanelGeometry(
            bounds = phoneBounds,
            heightFraction = 0.68f,
            maxPanelWidthPx = 1200,
            horizontalMarginPx = 32,
        )
        assertEquals(((1080 - 64) * 0.80f).roundToInt(), phonePanel.widthPx)
        assertTrue(phonePanel.widthPx < phonePanel.heightPx)
        assertTrue(phonePanel.x >= 32)
        assertTrue(phonePanel.y >= phoneBounds.topInsetPx + 32)
        assertTrue(phonePanel.y + phonePanel.heightPx <= phoneBounds.heightPx - phoneBounds.bottomInsetPx)

        val tabletBounds = ScreenBounds(widthPx = 2560, heightPx = 1600, topInsetPx = 48, bottomInsetPx = 48, edgeMarginPx = 24)
        val tabletPanel = BubblePhysics.computePanelGeometry(
            bounds = tabletBounds,
            heightFraction = 0.72f,
            maxPanelWidthPx = 1200,
            horizontalMarginPx = 32,
        )
        assertEquals(1200, tabletPanel.widthPx)
        assertEquals((2560 - tabletPanel.widthPx) / 2, tabletPanel.x)
    }

    @Test
    fun `bubble tap state transitions toggle between collapsed and expanded`() {
        assertEquals(BubbleDisplayState.EXPANDED, BubblePhysics.nextStateOnBubbleTap(BubbleDisplayState.COLLAPSED))
        assertEquals(BubbleDisplayState.COLLAPSED, BubblePhysics.nextStateOnBubbleTap(BubbleDisplayState.EXPANDED))
        assertEquals(BubbleDisplayState.COLLAPSED, BubblePhysics.nextStateOnBubbleTap(BubbleDisplayState.HIDDEN))
        assertEquals(BubbleDisplayState.COLLAPSED, BubblePhysics.nextStateOnBubbleTap(BubbleDisplayState.STOPPED))
    }

    @Test
    fun `landscape phone panel keeps compact width and generous height to show full site`() {
        val landscapeBounds = ScreenBounds(
            widthPx = 2400,
            heightPx = 1080,
            topInsetPx = 0,
            bottomInsetPx = 48,
            edgeMarginPx = 24,
        )
        val panel = BubblePhysics.computePanelGeometry(
            bounds = landscapeBounds,
            heightFraction = 0.90f,
            maxPanelWidthPx = 1000,
            horizontalMarginPx = 24,
        )
        assertTrue(panel.widthPx <= 1050)
        assertTrue(panel.heightPx >= (landscapeBounds.heightPx - 96) * 0.85f)
        assertTrue(panel.y + panel.heightPx <= landscapeBounds.heightPx - landscapeBounds.bottomInsetPx)
    }
}
