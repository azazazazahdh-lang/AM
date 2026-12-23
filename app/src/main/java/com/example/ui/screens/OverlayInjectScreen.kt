package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BubbleDisplayState
import com.example.data.FreeFireEdition
import com.example.ui.CorexUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassFill
import com.example.ui.theme.IndigoAura
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun OverlayInjectScreen(
    uiState: CorexUiState,
    onOpenOverlaySettings: () -> Unit,
    onSelectGame: (FreeFireEdition) -> Unit = {},
    onInjectBubble: () -> Unit,
    onShowBubble: () -> Unit = onInjectBubble,
    onHideBubble: () -> Unit,
    onStopBubble: () -> Unit,
    onRequestNotifications: () -> Unit,
    bottomInsetPadding: Dp = 0.dp,
) {
    val displayState = uiState.overlayState.displayState
    val isLive = displayState != BubbleDisplayState.STOPPED
    val selectedGame = uiState.settings.selectedGame
    val injectButtonText = if (selectedGame == FreeFireEdition.FREE_FIRE_MAX) {
        stringResource(R.string.perm_action_inject_max)
    } else {
        stringResource(R.string.perm_action_inject)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            CyanGlow.copy(alpha = 0.28f),
                            IndigoAura.copy(alpha = 0.12f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 14.dp)
                .padding(bottom = bottomInsetPadding)
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.brand_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                )
                StatusPill(
                    label = when {
                        !uiState.hasOverlayPermission -> stringResource(R.string.perm_badge)
                        displayState == BubbleDisplayState.EXPANDED -> stringResource(R.string.bubble_state_expanded)
                        displayState == BubbleDisplayState.COLLAPSED -> stringResource(R.string.bubble_state_collapsed)
                        displayState == BubbleDisplayState.HIDDEN -> stringResource(R.string.bubble_state_hidden)
                        else -> stringResource(R.string.perm_badge_ready)
                    },
                    accentColor = when {
                        !uiState.hasOverlayPermission -> AmberWarn
                        isLive -> CyanBright
                        else -> EmeraldLive
                    },
                )
            }

            // Big prominent Anthony Mods logo centerpiece (zero blue)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(164.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    CyanGlow.copy(alpha = 0.30f),
                                    ObsidianVoid.copy(alpha = 0.85f),
                                ),
                            ),
                        )
                        .border(2.dp, CyanGlow.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_anthony_mods_logo),
                        contentDescription = stringResource(R.string.cd_corex_emblem),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(152.dp)
                            .clip(CircleShape),
                    )
                }
                Text(
                    text = stringResource(R.string.brand_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.perm_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary,
                )
                Text(
                    text = stringResource(R.string.perm_description),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                )
            }

            // Free Fire / Free Fire MAX selector
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.ff_selector_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    GameEditionCard(
                        title = stringResource(R.string.ff_edition_normal),
                        icon = Icons.Rounded.SportsEsports,
                        installed = uiState.installedGames.hasFreeFire,
                        selected = selectedGame == FreeFireEdition.FREE_FIRE,
                        onClick = { onSelectGame(FreeFireEdition.FREE_FIRE) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("select_free_fire_card"),
                    )
                    GameEditionCard(
                        title = stringResource(R.string.ff_edition_max),
                        icon = Icons.Rounded.LocalFireDepartment,
                        installed = uiState.installedGames.hasFreeFireMax,
                        selected = selectedGame == FreeFireEdition.FREE_FIRE_MAX,
                        onClick = { onSelectGame(FreeFireEdition.FREE_FIRE_MAX) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("select_free_fire_max_card"),
                    )
                }
                Text(
                    text = stringResource(R.string.ff_fallback_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                )
            }

            // Primary action: ask for overlay permission or inject & open chosen Free Fire edition
            if (!uiState.hasOverlayPermission) {
                GlassPrimaryButton(
                    text = stringResource(R.string.perm_action_open_settings),
                    icon = Icons.Rounded.OpenInNew,
                    onClick = onOpenOverlaySettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_open_settings_button"),
                )
            } else {
                GlassPrimaryButton(
                    text = injectButtonText,
                    icon = Icons.Rounded.RocketLaunch,
                    onClick = onInjectBubble,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inject_bubble_button"),
                )
            }

            if (isLive) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            if (displayState == BubbleDisplayState.HIDDEN) onShowBubble() else onHideBubble()
                        },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, GlassBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("hub_hide_show_button"),
                    ) {
                        Icon(
                            imageVector = if (displayState == BubbleDisplayState.HIDDEN) {
                                Icons.Rounded.Visibility
                            } else {
                                Icons.Rounded.VisibilityOff
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = if (displayState == BubbleDisplayState.HIDDEN) {
                                stringResource(R.string.bubble_action_show)
                            } else {
                                stringResource(R.string.bubble_action_hide)
                            },
                        )
                    }
                    OutlinedButton(
                        onClick = onStopBubble,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralAlert),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("hub_stop_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(text = stringResource(R.string.bubble_action_stop))
                    }
                }
            }

            // Optional Notification permission card on Android 13+
            if (!uiState.hasNotificationPermission && uiState.hasOverlayPermission) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = IndigoAura.copy(alpha = 0.45f),
                    contentPadding = 16.dp,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = CyanBright,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.perm_notif_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                            Text(
                                text = stringResource(R.string.perm_notif_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onRequestNotifications,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, CyanGlow.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("hub_request_notifications"),
                    ) {
                        Text(
                            text = stringResource(R.string.perm_notif_action),
                            color = CyanBright,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun GameEditionCard(
    title: String,
    icon: ImageVector,
    installed: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val borderColor by animateColorAsState(
        targetValue = if (selected) CyanGlow else GlassBorder,
        label = "game_card_border",
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) CyanGlow.copy(alpha = 0.16f) else GlassFill,
        label = "game_card_bg",
    )
    val accentColor = if (selected) CyanBright else TextSecondary
    val statusColor = if (installed) EmeraldLive else TextMuted

    Surface(
        modifier = modifier
            .heightIn(min = 96.dp)
            .clip(RoundedCornerShape(20.dp))
            .semantics { this.selected = selected }
            .clickable(role = Role.RadioButton, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (selected) {
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.08f), Color.Transparent),
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.03f), Color.Transparent),
                        )
                    },
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = CyanBright,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(statusColor),
                    )
                    Text(
                        text = if (installed) {
                            stringResource(R.string.ff_status_installed)
                        } else {
                            stringResource(R.string.ff_status_not_installed)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
