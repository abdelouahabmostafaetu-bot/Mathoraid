package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.MessageEntity
import com.example.ui.i18n.MidadCopy
import com.example.ui.theme.MidadTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MessageEditorialItem(
    message: MessageEntity,
    displayContent: String,
    displayReasoning: String,
    isStreaming: Boolean,
    copy: MidadCopy,
    onCopyToast: () -> Unit,
    onRegenerate: () -> Unit,
    onOpenVault: () -> Unit
) {
    if (message.role == "user") {
        UserManuscriptSlip(
            content = displayContent,
            timestamp = message.createdAt,
            copy = copy,
            onCopyToast = onCopyToast
        )
    } else if (message.isError) {
        ErrorDiagnosticCard(
            errorMessage = displayContent,
            copy = copy,
            onRetry = onRegenerate,
            onOpenVault = onOpenVault
        )
    } else {
        AssistantEditorialEntry(
            content = displayContent,
            reasoning = displayReasoning,
            modelId = message.modelId,
            latencyMs = message.latencyMs,
            tokensPerSec = message.tokensPerSec,
            isStreaming = isStreaming,
            copy = copy,
            onCopyToast = onCopyToast,
            onRegenerate = onRegenerate
        )
    }
}

@Composable
private fun UserManuscriptSlip(
    content: String,
    timestamp: Long,
    copy: MidadCopy,
    onCopyToast: () -> Unit
) {
    val colors = MidadTheme.colors
    val clipboard = LocalClipboardManager.current
    val timeText = remember(timestamp) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        color = colors.vellum,
        border = BorderStroke(1.dp, colors.rule)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(colors.accent)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = copy.youLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.accent
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkMuted
                        )
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(content))
                                onCopyToast()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("copy_user_message_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_text),
                                tint = colors.inkMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Text(
                    text = content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.inkPrimary
                )
            }
        }
    }
}

@Composable
private fun AssistantEditorialEntry(
    content: String,
    reasoning: String,
    modelId: String,
    latencyMs: Long,
    tokensPerSec: Double,
    isStreaming: Boolean,
    copy: MidadCopy,
    onCopyToast: () -> Unit,
    onRegenerate: () -> Unit
) {
    val colors = MidadTheme.colors
    val clipboard = LocalClipboardManager.current
    var showReasoning by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 12.dp)
    ) {
        // Editorial Header Row with Calligraphy Nib & Model Badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = colors.vellum,
                border = BorderStroke(1.dp, colors.rule),
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CalligraphyNibEmblem(size = 18.dp)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = modelId.ifBlank { copy.appTitle },
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!isStreaming && latencyMs > 0L) {
                    val speedStr = if (tokensPerSec >= 1.0) {
                        String.format(Locale.US, "%d ms · %.0f tok/s", latencyMs, tokensPerSec)
                    } else {
                        String.format(Locale.US, "%d ms", latencyMs)
                    }
                    Text(
                        text = speedStr,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkMuted
                    )
                }
            }
            if (isStreaming) {
                PulsingInkDot()
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Optional Reasoning Trace Accordion (for DeepSeek R1 / Gemini thinking / Claude thinking)
        if (reasoning.isNotBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showReasoning = !showReasoning }
                    .minimumInteractiveComponentSize()
                    .testTag("toggle_reasoning_button"),
                shape = RoundedCornerShape(12.dp),
                color = colors.recessed.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, colors.rule)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Psychology,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = copy.thinkingLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.inkSecondary
                            )
                        }
                        Icon(
                            imageVector = if (showReasoning) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = colors.inkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    AnimatedVisibility(visible = showReasoning) {
                        Text(
                            text = reasoning.trim(),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }

        if (content.isNotBlank()) {
            MarkdownEditorialText(
                markdown = content,
                onCodeCopied = onCopyToast
            )
        } else if (isStreaming) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                PulsingInkDot()
                Text(
                    text = "...",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.inkMuted
                )
            }
        }

        // Refined Footer Action Bar once complete
        if (!isStreaming && content.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(content))
                        onCopyToast()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("copy_assistant_message_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = stringResource(R.string.cd_copy_text),
                        tint = colors.inkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onRegenerate,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("regenerate_message_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.cd_regenerate),
                        tint = colors.inkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            HorizontalDivider(
                color = colors.rule.copy(alpha = 0.6f),
                thickness = 0.8.dp,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun ErrorDiagnosticCard(
    errorMessage: String,
    copy: MidadCopy,
    onRetry: () -> Unit,
    onOpenVault: () -> Unit
) {
    val colors = MidadTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = colors.errorBg,
        border = BorderStroke(1.dp, colors.errorInk.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = colors.errorInk,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.errorInk
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onRetry,
                    border = BorderStroke(1.dp, colors.errorInk.copy(alpha = 0.5f)),
                    modifier = Modifier.testTag("error_retry_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        tint = colors.errorInk,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(copy.regenerateAction, color = colors.errorInk)
                }
                OutlinedButton(
                    onClick = onOpenVault,
                    border = BorderStroke(1.dp, colors.rule),
                    modifier = Modifier.testTag("error_open_vault_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Key,
                        contentDescription = null,
                        tint = colors.inkPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(copy.vaultTitle, color = colors.inkPrimary)
                }
            }
        }
    }
}

@Composable
private fun PulsingInkDot() {
    val colors = MidadTheme.colors
    val transition = rememberInfiniteTransition(label = "ink_pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ink_pulse_alpha"
    )
    Box(
        modifier = Modifier
            .size(9.dp)
            .alpha(alpha)
            .clip(CircleShape)
            .background(colors.accent)
    )
}
