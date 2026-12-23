package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CorexConfig
import com.example.data.FreeFireEdition
import com.example.overlay.CorexWebViewFactory
import com.example.overlay.OverlayPermissionHelper
import com.example.ui.CorexDestination
import com.example.ui.CorexViewModel
import com.example.ui.InjectLaunchResult
import com.example.ui.components.FloatingGlassBottomBar
import com.example.ui.components.FloatingGlassNavRail
import com.example.ui.components.ObsidianAmbientBackground
import com.example.ui.screens.OverlayInjectScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CorexFloatTheme

class MainActivity : ComponentActivity() {

    private val viewModel: CorexViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CorexFloatTheme {
                CorexFloatApp(
                    viewModel = viewModel,
                    onCloseAppAfterInject = {
                        moveTaskToBack(true)
                        finish()
                    },
                )
            }
        }
    }
}

@Composable
private fun CorexFloatApp(
    viewModel: CorexViewModel,
    onCloseAppAfterInject: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val cacheClearedMsg = stringResource(R.string.settings_clear_cache_done)
    val ffNotInstalledMsg = stringResource(R.string.ff_not_installed_msg)
    val ffFallbackNormalMsg = stringResource(R.string.ff_launched_fallback_normal)
    val ffFallbackMaxMsg = stringResource(R.string.ff_launched_fallback_max)

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshPermissions()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.snackMessage) {
        val msg = uiState.snackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    BackHandler(enabled = uiState.selectedTab != CorexDestination.BUBBLE) {
        viewModel.selectTab(CorexDestination.BUBBLE)
    }

    val openOverlaySettings = {
        context.startActivity(OverlayPermissionHelper.buildOverlaySettingsIntent(context))
    }

    val requestNotificationsIfNeeded = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.refreshPermissions()
        }
    }

    val injectAndLaunch = {
        when (val result = viewModel.injectAndLaunchGame()) {
            InjectLaunchResult.MissingOverlayPermission -> openOverlaySettings()
            is InjectLaunchResult.LaunchedGame -> {
                if (result.usedFallback) {
                    val msg = if (result.edition == FreeFireEdition.FREE_FIRE_MAX) {
                        ffFallbackMaxMsg
                    } else {
                        ffFallbackNormalMsg
                    }
                    android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                }
                onCloseAppAfterInject()
            }
            InjectLaunchResult.OverlayStartedGameNotInstalled -> {
                viewModel.showMessage(ffNotInstalledMsg)
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 86.dp),
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { _ ->
        ObsidianAmbientBackground {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                val useRail = maxWidth >= 720.dp
                val bottomBarReserve = if (useRail) 12.dp else 88.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        FloatingGlassNavRail(
                            selectedTab = uiState.selectedTab,
                            onSelect = viewModel::selectTab,
                        )
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        Crossfade(
                            targetState = uiState.selectedTab,
                            label = "corex_tab_switch",
                        ) { destination ->
                            when (destination) {
                                CorexDestination.BUBBLE -> {
                                    OverlayInjectScreen(
                                        uiState = uiState,
                                        onOpenOverlaySettings = openOverlaySettings,
                                        onSelectGame = viewModel::selectGame,
                                        onInjectBubble = injectAndLaunch,
                                        onShowBubble = { viewModel.injectBubble() },
                                        onHideBubble = viewModel::requestHideBubble,
                                        onStopBubble = viewModel::requestStopBubble,
                                        onRequestNotifications = requestNotificationsIfNeeded,
                                        bottomInsetPadding = bottomBarReserve,
                                    )
                                }

                                CorexDestination.SETTINGS -> {
                                    val savedMsg = stringResource(R.string.channels_saved)
                                    val siteSavedMsg = stringResource(R.string.site_url_saved)
                                    val siteResetMsg = stringResource(R.string.site_url_reset_done)
                                    SettingsScreen(
                                        uiState = uiState,
                                        onOpenOverlaySettings = openOverlaySettings,
                                        onOpenAppSettings = {
                                            context.startActivity(
                                                OverlayPermissionHelper.buildAppDetailsIntent(context),
                                            )
                                        },
                                        onOpenExternalBrowser = {
                                            CorexWebViewFactory.launchExternal(
                                                context = context,
                                                rawUrl = uiState.settings.customSiteUrl,
                                            )
                                        },
                                        onOpenChannel = { type, url ->
                                            if (type == com.example.ui.ChannelLinkType.RESELLERS &&
                                                com.example.overlay.CorexWebNavigation.isCorexOrigin(url) &&
                                                viewModel.openUrlInBubble(url)
                                            ) {
                                                onCloseAppAfterInject()
                                            } else {
                                                CorexWebViewFactory.launchExternal(
                                                    context = context,
                                                    rawUrl = url,
                                                )
                                            }
                                        },
                                        onSaveChannelLink = { type, rawUrl ->
                                            val ok = viewModel.saveChannelLink(type, rawUrl)
                                            if (ok) viewModel.showMessage(savedMsg)
                                            ok
                                        },
                                        onSaveCustomSiteUrl = { rawUrl ->
                                            val ok = viewModel.saveCustomSiteUrl(rawUrl)
                                            if (ok) viewModel.showMessage(siteSavedMsg)
                                            ok
                                        },
                                        onResetCustomSiteUrl = {
                                            viewModel.resetCustomSiteUrl()
                                            viewModel.showMessage(siteResetMsg)
                                        },
                                        onConfirmClearCache = {
                                            viewModel.clearWebCache(cacheClearedMsg)
                                        },
                                        bottomInsetPadding = bottomBarReserve,
                                    )
                                }
                            }
                        }

                        if (!useRail) {
                            FloatingGlassBottomBar(
                                selectedTab = uiState.selectedTab,
                                onSelect = viewModel::selectTab,
                                modifier = Modifier.align(Alignment.BottomCenter),
                            )
                        }
                    }
                }
            }
        }
    }
}
