package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BubbleDisplayState
import com.example.data.CorexConfig
import com.example.data.SnapEdge
import com.example.ui.ChannelLinkType
import com.example.ui.CorexUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    uiState: CorexUiState,
    onOpenOverlaySettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenExternalBrowser: () -> Unit,
    onOpenChannel: (ChannelLinkType, String) -> Unit,
    onSaveChannelLink: (ChannelLinkType, String) -> Boolean,
    onSaveCustomSiteUrl: (String) -> Boolean = { false },
    onResetCustomSiteUrl: () -> Unit = {},
    onConfirmClearCache: () -> Unit,
    bottomInsetPadding: Dp = 0.dp,
) {
    var showClearDialog by remember { mutableStateOf(false) }
    var editingChannel by remember { mutableStateOf<ChannelLinkType?>(null) }
    var editUrlInput by remember { mutableStateOf("") }
    var editUrlError by remember { mutableStateOf(false) }

    val bubbleStateLabel = when (uiState.overlayState.displayState) {
        BubbleDisplayState.STOPPED -> stringResource(R.string.bubble_state_stopped)
        BubbleDisplayState.COLLAPSED -> stringResource(R.string.bubble_state_collapsed)
        BubbleDisplayState.EXPANDED -> stringResource(R.string.bubble_state_expanded)
        BubbleDisplayState.HIDDEN -> stringResource(R.string.bubble_state_hidden)
    }

    val openEditor: (ChannelLinkType, String?) -> Unit = { type, currentUrl ->
        editingChannel = type
        editUrlInput = currentUrl.orEmpty()
        editUrlError = false
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp)
                .padding(bottom = bottomInsetPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.nav_settings),
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
            )

            // Custom panel website URL configuration
            SiteUrlCard(
                currentUrl = uiState.settings.customSiteUrl,
                onSaveUrl = onSaveCustomSiteUrl,
                onResetUrl = onResetCustomSiteUrl,
            )

            // Site channels section: Telegram, Red de vendedores, Soporte
            Text(
                text = stringResource(R.string.channels_section_title),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChannelLinkRow(
                        icon = Icons.AutoMirrored.Rounded.Send,
                        iconTint = CyanBright,
                        title = stringResource(R.string.channels_telegram_title),
                        url = uiState.channelLinks.telegramUrl,
                        onOpen = { url -> onOpenChannel(ChannelLinkType.TELEGRAM, url) },
                        onEdit = { openEditor(ChannelLinkType.TELEGRAM, uiState.channelLinks.telegramUrl) },
                        tag = "channel_telegram_row",
                    )
                    HorizontalDivider(color = GlassBorder)
                    ChannelLinkRow(
                        icon = Icons.Rounded.Storefront,
                        iconTint = CyanGlow,
                        title = stringResource(R.string.channels_resellers_title),
                        url = uiState.channelLinks.resellersUrl,
                        onOpen = { url -> onOpenChannel(ChannelLinkType.RESELLERS, url) },
                        onEdit = { openEditor(ChannelLinkType.RESELLERS, uiState.channelLinks.resellersUrl) },
                        tag = "channel_resellers_row",
                    )
                    HorizontalDivider(color = GlassBorder)
                    ChannelLinkRow(
                        icon = Icons.Rounded.SupportAgent,
                        iconTint = EmeraldLive,
                        title = stringResource(R.string.channels_support_title),
                        url = uiState.channelLinks.supportUrl,
                        onOpen = { url -> onOpenChannel(ChannelLinkType.SUPPORT, url) },
                        onEdit = { openEditor(ChannelLinkType.SUPPORT, uiState.channelLinks.supportUrl) },
                        tag = "channel_support_row",
                    )
                }
            }

            // Permissions section
            Text(
                text = stringResource(R.string.settings_section_permissions),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    PermissionStatusRow(
                        icon = Icons.Rounded.Layers,
                        title = stringResource(R.string.settings_perm_overlay_title),
                        granted = uiState.hasOverlayPermission,
                        onClick = onOpenOverlaySettings,
                        tag = "settings_perm_overlay_row",
                    )
                    HorizontalDivider(color = GlassBorder)
                    PermissionStatusRow(
                        icon = Icons.Rounded.Notifications,
                        title = stringResource(R.string.settings_perm_notif_title),
                        granted = uiState.hasNotificationPermission,
                        onClick = onOpenAppSettings,
                        tag = "settings_perm_notif_row",
                    )
                    HorizontalDivider(color = GlassBorder)
                    PermissionStatusRow(
                        icon = Icons.Rounded.Language,
                        title = stringResource(R.string.settings_perm_internet_title),
                        granted = true,
                        onClick = null,
                        tag = "settings_perm_internet_row",
                    )
                }
            }

            // Session controls
            Text(
                text = stringResource(R.string.settings_section_session),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsActionRow(
                        icon = Icons.Rounded.OpenInBrowser,
                        iconTint = CyanBright,
                        title = stringResource(R.string.web_action_open_external),
                        description = uiState.settings.customSiteUrl,
                        onClick = onOpenExternalBrowser,
                        tag = "settings_open_browser_row",
                    )
                    HorizontalDivider(color = GlassBorder)
                    SettingsActionRow(
                        icon = Icons.Rounded.DeleteSweep,
                        iconTint = CoralAlert,
                        title = stringResource(R.string.settings_clear_cache_title),
                        description = stringResource(R.string.settings_clear_cache_desc),
                        onClick = { showClearDialog = true },
                        tag = "settings_clear_cache_row",
                    )
                }
            }

            // Diagnostics
            Text(
                text = stringResource(R.string.settings_section_diagnostics),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DiagnosticRow(
                        label = stringResource(R.string.settings_diag_url),
                        value = com.example.overlay.CorexWebNavigation.formatDisplayHost(uiState.settings.customSiteUrl),
                    )
                    DiagnosticRow(
                        label = stringResource(R.string.settings_diag_state),
                        value = bubbleStateLabel,
                    )
                    val edgeLabel = when (uiState.overlayState.snappedEdge) {
                        SnapEdge.LEFT -> stringResource(R.string.edge_left)
                        SnapEdge.RIGHT -> stringResource(R.string.edge_right)
                    }
                    DiagnosticRow(
                        label = stringResource(R.string.settings_diag_position),
                        value = "${uiState.overlayState.bubbleX}, ${uiState.overlayState.bubbleY} ($edgeLabel)",
                    )
                    DiagnosticRow(
                        label = stringResource(R.string.settings_diag_android),
                        value = uiState.androidVersionLabel,
                    )
                    DiagnosticRow(
                        label = stringResource(R.string.settings_diag_webview),
                        value = uiState.webViewVersion,
                    )
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = ObsidianElevated,
            title = {
                Text(
                    text = stringResource(R.string.settings_clear_cache_confirm_title),
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.settings_clear_cache_confirm_body),
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onConfirmClearCache()
                    },
                    modifier = Modifier.testTag("confirm_clear_cache_button"),
                ) {
                    Text(
                        text = stringResource(R.string.settings_confirm),
                        color = CoralAlert,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(
                        text = stringResource(R.string.settings_cancel),
                        color = TextSecondary,
                    )
                }
            },
        )
    }

    editingChannel?.let { type ->
        val channelLabel = when (type) {
            ChannelLinkType.TELEGRAM -> stringResource(R.string.channels_telegram_title)
            ChannelLinkType.RESELLERS -> stringResource(R.string.channels_resellers_title)
            ChannelLinkType.SUPPORT -> stringResource(R.string.channels_support_title)
        }
        AlertDialog(
            onDismissRequest = { editingChannel = null },
            containerColor = ObsidianElevated,
            title = {
                Text(
                    text = "${stringResource(R.string.channels_edit_title)} · $channelLabel",
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editUrlInput,
                        onValueChange = {
                            editUrlInput = it
                            editUrlError = false
                        },
                        singleLine = true,
                        isError = editUrlError,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.channels_edit_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("channel_url_input"),
                    )
                    if (editUrlError) {
                        Text(
                            text = stringResource(R.string.channels_edit_invalid),
                            color = CoralAlert,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val saved = onSaveChannelLink(type, editUrlInput)
                        if (saved) {
                            editingChannel = null
                        } else {
                            editUrlError = true
                        }
                    },
                    modifier = Modifier.testTag("save_channel_url_button"),
                ) {
                    Text(
                        text = stringResource(R.string.channels_save),
                        color = CyanBright,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { editingChannel = null }) {
                    Text(
                        text = stringResource(R.string.settings_cancel),
                        color = TextSecondary,
                    )
                }
            },
        )
    }
}

@Composable
private fun ChannelLinkRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    url: String?,
    onOpen: (String) -> Unit,
    onEdit: () -> Unit,
    tag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                if (!url.isNullOrBlank()) onOpen(url) else onEdit()
            }
            .padding(vertical = 4.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
            Text(
                text = url ?: stringResource(R.string.channels_not_detected),
                style = MaterialTheme.typography.bodyMedium,
                color = if (url != null) CyanBright else TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onEdit) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = stringResource(R.string.channels_edit_title),
                tint = TextMuted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun PermissionStatusRow(
    icon: ImageVector,
    title: String,
    granted: Boolean,
    onClick: (() -> Unit)?,
    tag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
            )
            .padding(vertical = 4.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background((if (granted) EmeraldLive else AmberWarn).copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.Verified else icon,
                contentDescription = null,
                tint = if (granted) EmeraldLive else AmberWarn,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            modifier = Modifier.weight(1f),
        )
        StatusPill(
            label = if (granted) {
                stringResource(R.string.settings_status_active)
            } else {
                stringResource(R.string.settings_status_inactive)
            },
            accentColor = if (granted) EmeraldLive else AmberWarn,
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    description: String,
    onClick: () -> Unit,
    tag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
            )
        }
    }
}

@Composable
private fun DiagnosticRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = CyanGlow,
        )
    }
}
