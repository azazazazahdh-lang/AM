package com.example

import android.content.Context
import android.provider.Settings
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.BubbleDisplayState
import com.example.data.BubbleSizePreset
import com.example.data.FreeFireEdition
import com.example.data.OverlayPreferences
import com.example.data.OverlaySettings
import com.example.data.SnapEdge
import com.example.overlay.FreeFireLauncher
import com.example.overlay.InstalledFreeFireGames
import com.example.overlay.OverlayPermissionHelper
import com.example.overlay.OverlayServiceState
import com.example.ui.CorexUiState
import com.example.ui.screens.OverlayInjectScreen
import com.example.ui.theme.CorexFloatTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CorexFloatRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `app name matches Anthony Mods`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Anthony Mods", context.getString(R.string.app_name))
    }

    @Test
    fun `overlay settings intent targets Android overlay permission screen`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = OverlayPermissionHelper.buildOverlaySettingsIntent(context)
        assertEquals(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, intent.action)
    }

    @Test
    fun `overlay preferences persist size opacity autoSnap and position`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = OverlayPreferences(context)
        prefs.updateBubbleSize(BubbleSizePreset.LARGE)
        prefs.updateBubbleOpacity(0.72f)
        prefs.updateAutoSnap(false)
        prefs.saveBubblePosition(120, 460, SnapEdge.LEFT)
        prefs.updateSelectedGame(FreeFireEdition.FREE_FIRE_MAX)
        prefs.updateCustomSiteUrl("https://example.com/panel")

        val reloaded = OverlayPreferences(context).settings.value
        assertEquals(BubbleSizePreset.LARGE, reloaded.bubbleSize)
        assertEquals(0.72f, reloaded.bubbleOpacity, 0.001f)
        assertEquals(false, reloaded.autoSnapToEdge)
        assertEquals(120, reloaded.savedBubbleX)
        assertEquals(460, reloaded.savedBubbleY)
        assertEquals(SnapEdge.LEFT, reloaded.savedEdge)
        assertEquals(FreeFireEdition.FREE_FIRE_MAX, reloaded.selectedGame)
        assertEquals("https://example.com/panel", reloaded.customSiteUrl)
    }

    @Test
    fun `free fire launcher picks chosen edition or falls back to installed one`() {
        val bothInstalled = InstalledFreeFireGames(hasFreeFire = true, hasFreeFireMax = true)
        val onlyNormal = InstalledFreeFireGames(hasFreeFire = true, hasFreeFireMax = false)
        val onlyMax = InstalledFreeFireGames(hasFreeFire = false, hasFreeFireMax = true)
        val none = InstalledFreeFireGames(hasFreeFire = false, hasFreeFireMax = false)

        assertEquals(
            FreeFireEdition.FREE_FIRE,
            FreeFireLauncher.resolveLaunchTarget(FreeFireEdition.FREE_FIRE, bothInstalled),
        )
        assertEquals(
            FreeFireEdition.FREE_FIRE_MAX,
            FreeFireLauncher.resolveLaunchTarget(FreeFireEdition.FREE_FIRE_MAX, bothInstalled),
        )
        assertEquals(
            FreeFireEdition.FREE_FIRE,
            FreeFireLauncher.resolveLaunchTarget(FreeFireEdition.FREE_FIRE_MAX, onlyNormal),
        )
        assertEquals(
            FreeFireEdition.FREE_FIRE_MAX,
            FreeFireLauncher.resolveLaunchTarget(FreeFireEdition.FREE_FIRE, onlyMax),
        )
        assertNull(
            FreeFireLauncher.resolveLaunchTarget(FreeFireEdition.FREE_FIRE, none),
        )
    }

    @Test
    fun `overlay runtime state transitions cleanly between collapsed expanded hidden and stopped`() {
        OverlayServiceState.reset()
        OverlayServiceState.setDisplayState(BubbleDisplayState.COLLAPSED)
        assertEquals(BubbleDisplayState.COLLAPSED, OverlayServiceState.state.value.displayState)

        OverlayServiceState.setDisplayState(BubbleDisplayState.EXPANDED)
        assertEquals(BubbleDisplayState.EXPANDED, OverlayServiceState.state.value.displayState)

        OverlayServiceState.setDisplayState(BubbleDisplayState.HIDDEN)
        assertEquals(BubbleDisplayState.HIDDEN, OverlayServiceState.state.value.displayState)

        OverlayServiceState.setDisplayState(BubbleDisplayState.STOPPED)
        assertEquals(BubbleDisplayState.STOPPED, OverlayServiceState.state.value.displayState)
    }

    @Test
    fun `overlay inject screen prompts for permission when missing`() {
        var settingsClicked = false

        composeRule.setContent {
            CorexFloatTheme {
                OverlayInjectScreen(
                    uiState = CorexUiState(hasOverlayPermission = false),
                    onOpenOverlaySettings = { settingsClicked = true },
                    onInjectBubble = {},
                    onHideBubble = {},
                    onStopBubble = {},
                    onRequestNotifications = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Inyectar a Free Fire").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_open_settings_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        assertTrue(settingsClicked)
    }

    @Test
    fun `overlay inject screen lets user choose Free Fire MAX and triggers injection`() {
        var injected = false
        var chosen: FreeFireEdition? = null

        composeRule.setContent {
            CorexFloatTheme {
                OverlayInjectScreen(
                    uiState = CorexUiState(
                        hasOverlayPermission = true,
                        installedGames = InstalledFreeFireGames(
                            hasFreeFire = true,
                            hasFreeFireMax = true,
                        ),
                        settings = OverlaySettings(selectedGame = FreeFireEdition.FREE_FIRE_MAX),
                    ),
                    onOpenOverlaySettings = {},
                    onSelectGame = { chosen = it },
                    onInjectBubble = { injected = true },
                    onHideBubble = {},
                    onStopBubble = {},
                    onRequestNotifications = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("select_free_fire_card")
            .performScrollTo()
            .performClick()
        assertEquals(FreeFireEdition.FREE_FIRE, chosen)

        composeRule.onNodeWithText("Inyectar a Free Fire MAX")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("inject_bubble_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        assertTrue(injected)
    }
}
