package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CorexConfig
import com.example.ui.components.GlassCard
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SiteUrlCard(
    currentUrl: String,
    onSaveUrl: (String) -> Boolean,
    onResetUrl: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var input by remember { mutableStateOf(currentUrl) }
    var isError by remember { mutableStateOf(false) }

    LaunchedEffect(currentUrl) {
        input = currentUrl
        isError = false
    }

    val submit: () -> Unit = {
        val ok = onSaveUrl(input)
        isError = !ok
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.site_url_section_title),
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
        )
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        tint = CyanBright,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.site_url_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }

                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        isError = false
                    },
                    singleLine = true,
                    isError = isError,
                    shape = RoundedCornerShape(16.dp),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.site_url_hint),
                            color = TextMuted,
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanGlow,
                        unfocusedBorderColor = GlassBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = CyanBright,
                        errorBorderColor = CoralAlert,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_site_url_input"),
                )

                if (isError) {
                    Text(
                        text = stringResource(R.string.site_url_invalid),
                        color = CoralAlert,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = submit,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanGlow,
                            contentColor = ObsidianVoid,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_site_url_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(text = stringResource(R.string.site_url_save))
                    }

                    TextButton(
                        onClick = {
                            input = CorexConfig.BASE_URL
                            isError = false
                            onResetUrl()
                        },
                        enabled = currentUrl != CorexConfig.BASE_URL,
                        border = BorderStroke(
                            1.dp,
                            if (currentUrl != CorexConfig.BASE_URL) GlassBorder else GlassBorder.copy(alpha = 0.25f),
                        ),
                        shape = CircleShape,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("reset_site_url_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Restore,
                            contentDescription = null,
                            tint = if (currentUrl != CorexConfig.BASE_URL) TextPrimary else TextMuted,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = stringResource(R.string.site_url_reset),
                            color = if (currentUrl != CorexConfig.BASE_URL) TextPrimary else TextMuted,
                        )
                    }
                }
            }
        }
    }
}
