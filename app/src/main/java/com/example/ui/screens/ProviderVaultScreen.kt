package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ProviderProfileEntity
import com.example.data.local.UserPreferences
import com.example.domain.model.AiProviderType
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppThemeMode
import com.example.ui.components.atelierPaperBackdrop
import com.example.ui.i18n.MidadCopy
import com.example.ui.theme.MidadTheme
import com.example.ui.theme.StudioMonoFamily
import com.example.ui.viewmodel.VaultEditorState
import java.util.Locale

@Composable
fun ProviderVaultScreen(
    editorState: VaultEditorState,
    savedProfiles: List<ProviderProfileEntity>,
    preferences: UserPreferences,
    copy: MidadCopy,
    onBack: () -> Unit,
    onSelectProvider: (AiProviderType) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onBaseUrlChange: (String) -> Unit,
    onModelChange: (String) -> Unit,
    onSystemPromptChange: (String) -> Unit,
    onTemperatureChange: (Float) -> Unit,
    onStreamingToggle: (Boolean) -> Unit,
    onTestConnection: () -> Unit,
    onSaveAndActivate: () -> Unit,
    onActivateSavedProfile: (ProviderProfileEntity) -> Unit,
    onDeleteSavedProfile: (Long) -> Unit,
    onSelectTheme: (AppThemeMode) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    BackHandler(onBack = onBack)

    val colors = MidadTheme.colors
    val clipboard = LocalClipboardManager.current
    var showKeyPlaintext by remember { mutableStateOf(false) }

    val availableModels = remember(editorState.selectedProvider, editorState.fetchedModels) {
        (editorState.fetchedModels + editorState.selectedProvider.curatedModels).distinct()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .atelierPaperBackdrop()
    ) {
        // Top Header Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("vault_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = colors.inkPrimary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = copy.vaultTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.inkPrimary
                    )
                    Text(
                        text = copy.vaultSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            HorizontalDivider(color = colors.rule, thickness = 0.8.dp)
        }

        // Scrollable Vault Form
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Saved Connections Section
                if (savedProfiles.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = copy.savedProfilesTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.inkSecondary
                        )
                        savedProfiles.forEach { profile ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onActivateSavedProfile(profile) }
                                    .minimumInteractiveComponentSize()
                                    .testTag("saved_profile_card_${profile.id}"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (profile.isActive) colors.verifiedSoft else colors.vellum,
                                border = BorderStroke(
                                    1.dp,
                                    if (profile.isActive) colors.verified else colors.rule
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = profile.displayName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = colors.inkPrimary
                                            )
                                            if (profile.isActive) {
                                                Text(
                                                    text = copy.activeBadge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.verified
                                                )
                                            }
                                        }
                                        Text(
                                            text = profile.selectedModel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.inkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteSavedProfile(profile.id) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("delete_profile_button_${profile.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = stringResource(R.string.cd_delete),
                                            tint = colors.inkMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 1. Provider Carousel
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = copy.chooseProviderLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.inkSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AiProviderType.entries.forEach { provider ->
                            val selected = provider == editorState.selectedProvider
                            Surface(
                                modifier = Modifier
                                    .width(136.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSelectProvider(provider) }
                                    .minimumInteractiveComponentSize()
                                    .testTag("vault_provider_${provider.id}"),
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) colors.inkPrimary else colors.vellum,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) colors.inkPrimary else colors.rule
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) colors.accent else colors.recessed
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = provider.monogram,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) colors.onAccent else colors.inkPrimary
                                        )
                                    }
                                    Text(
                                        text = provider.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) colors.vellum else colors.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (preferences.language == AppLanguage.AR) provider.taglineAr else provider.taglineEn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (selected) colors.vellum.copy(alpha = 0.78f) else colors.inkMuted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. API Key & Endpoint Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.vellum,
                    border = BorderStroke(1.dp, colors.rule)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = copy.apiKeyLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.inkPrimary
                            )
                            TextButton(
                                onClick = {
                                    clipboard.getText()?.text?.trim()?.let { pasted ->
                                        if (pasted.isNotEmpty()) onApiKeyChange(pasted)
                                    }
                                },
                                modifier = Modifier.testTag("vault_paste_key_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentPaste,
                                    contentDescription = stringResource(R.string.cd_paste_clipboard),
                                    tint = colors.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(copy.pasteAction, color = colors.accent)
                            }
                        }

                        OutlinedTextField(
                            value = editorState.apiKey,
                            onValueChange = onApiKeyChange,
                            placeholder = {
                                Text(
                                    text = editorState.selectedProvider.keyHint,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = StudioMonoFamily),
                                    color = colors.inkMuted
                                )
                            },
                            visualTransformation = if (showKeyPlaintext) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(
                                    onClick = { showKeyPlaintext = !showKeyPlaintext },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("vault_toggle_key_visibility")
                                ) {
                                    Icon(
                                        imageVector = if (showKeyPlaintext) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = stringResource(R.string.cd_toggle_key_visibility),
                                        tint = colors.inkMuted
                                    )
                                }
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = StudioMonoFamily),
                            shape = RoundedCornerShape(12.dp),
                            colors = vaultFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vault_api_key_input")
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = colors.verified,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = copy.apiKeySecurityNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkMuted
                            )
                        }

                        HorizontalDivider(color = colors.rule.copy(alpha = 0.7f))

                        // Base URL
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = copy.baseUrlLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.inkSecondary
                            )
                            OutlinedTextField(
                                value = editorState.baseUrl,
                                onValueChange = onBaseUrlChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = StudioMonoFamily),
                                shape = RoundedCornerShape(12.dp),
                                colors = vaultFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("vault_base_url_input")
                            )
                        }

                        // Model ID + Fetch Models
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = copy.modelLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.inkSecondary
                                )
                                TextButton(
                                    onClick = onTestConnection,
                                    enabled = !editorState.isTesting,
                                    modifier = Modifier.testTag("vault_fetch_models_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (editorState.isTesting) copy.fetchingModels else copy.fetchModelsAction,
                                        color = colors.accent
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = editorState.modelId,
                                onValueChange = onModelChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = StudioMonoFamily),
                                shape = RoundedCornerShape(12.dp),
                                colors = vaultFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("vault_model_input")
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                availableModels.take(18).forEach { model ->
                                    val selected = model == editorState.modelId
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onModelChange(model) }
                                            .minimumInteractiveComponentSize()
                                            .testTag("vault_model_chip_$model"),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) colors.inkPrimary else colors.canvas,
                                        border = BorderStroke(1.dp, if (selected) colors.inkPrimary else colors.rule)
                                    ) {
                                        Text(
                                            text = model,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) colors.vellum else colors.inkSecondary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Live Connection Test Diagnostic Banner
                        AnimatedVisibility(visible = editorState.isTesting || editorState.testResult != null) {
                            val result = editorState.testResult
                            val bannerBg = when {
                                editorState.isTesting -> colors.recessed
                                result?.isSuccess == true -> colors.verifiedSoft
                                else -> colors.errorBg
                            }
                            val bannerInk = when {
                                editorState.isTesting -> colors.inkSecondary
                                result?.isSuccess == true -> colors.verified
                                else -> colors.errorInk
                            }
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = bannerBg,
                                border = BorderStroke(1.dp, bannerInk.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (editorState.isTesting) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = colors.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = copy.testingConnection,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.inkPrimary
                                        )
                                    } else if (result != null) {
                                        Icon(
                                            imageVector = if (result.isSuccess) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                                            contentDescription = null,
                                            tint = bannerInk,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = result.message,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = bannerInk
                                            )
                                            if (result.latencyMs > 0L) {
                                                Text(
                                                    text = "${result.latencyMs} ms",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = bannerInk.copy(alpha = 0.85f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Craft & Generation Parameters Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.vellum,
                    border = BorderStroke(1.dp, colors.rule)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Streaming Switch
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = copy.streamingLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.inkPrimary
                                )
                                Text(
                                    text = copy.streamingSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkMuted
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Switch(
                                checked = preferences.streamingEnabled,
                                onCheckedChange = onStreamingToggle,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.onAccent,
                                    checkedTrackColor = colors.accent
                                ),
                                modifier = Modifier.testTag("vault_streaming_switch")
                            )
                        }

                        HorizontalDivider(color = colors.rule.copy(alpha = 0.7f))

                        // Temperature Slider
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = copy.temperatureLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.inkPrimary
                                )
                                Text(
                                    text = String.format(Locale.US, "%.1f", editorState.temperature),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.accent
                                )
                            }
                            Slider(
                                value = editorState.temperature,
                                onValueChange = onTemperatureChange,
                                valueRange = 0f..1.5f,
                                colors = SliderDefaults.colors(
                                    thumbColor = colors.accent,
                                    activeTrackColor = colors.accent,
                                    inactiveTrackColor = colors.rule
                                )
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(copy.preciseLabel, style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                                Text(copy.balancedLabel, style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                                Text(copy.creativeLabel, style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                            }
                        }

                        HorizontalDivider(color = colors.rule.copy(alpha = 0.7f))

                        // System Prompt
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = copy.systemPromptLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.inkPrimary
                            )
                            OutlinedTextField(
                                value = editorState.systemPrompt,
                                onValueChange = onSystemPromptChange,
                                placeholder = {
                                    Text(
                                        text = copy.systemPromptPlaceholder,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkMuted
                                    )
                                },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(12.dp),
                                colors = vaultFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("vault_system_prompt_input")
                            )
                        }
                    }
                }

                // 4. Appearance & Language Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.vellum,
                    border = BorderStroke(1.dp, colors.rule)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = copy.appearanceSection,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.inkPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SegmentPill(
                                label = copy.themePaper,
                                selected = preferences.themeMode == AppThemeMode.PAPER,
                                onClick = { onSelectTheme(AppThemeMode.PAPER) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("vault_theme_paper")
                            )
                            SegmentPill(
                                label = copy.themeInk,
                                selected = preferences.themeMode == AppThemeMode.INK,
                                onClick = { onSelectTheme(AppThemeMode.INK) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("vault_theme_ink")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SegmentPill(
                                label = "العربية",
                                selected = preferences.language == AppLanguage.AR,
                                onClick = { onSelectLanguage(AppLanguage.AR) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("vault_lang_ar")
                            )
                            SegmentPill(
                                label = "English",
                                selected = preferences.language == AppLanguage.EN,
                                onClick = { onSelectLanguage(AppLanguage.EN) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("vault_lang_en")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        // Sticky Bottom Action Bar
        Surface(
            color = colors.canvas,
            border = BorderStroke(0.8.dp, colors.rule)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onTestConnection,
                    enabled = !editorState.isTesting,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.inkPrimary.copy(alpha = 0.45f)),
                    contentPadding = PaddingValues(vertical = 14.dp, horizontal = 16.dp),
                    modifier = Modifier
                        .weight(0.45f)
                        .testTag("vault_test_connection_button")
                ) {
                    Text(
                        text = if (editorState.isTesting) copy.testingConnection else copy.testConnectionAction,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onSaveAndActivate,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp, horizontal = 16.dp),
                    modifier = Modifier
                        .weight(0.55f)
                        .testTag("vault_save_activate_button")
                ) {
                    Text(
                        text = copy.saveAndConnectAction,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SegmentPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MidadTheme.colors
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) colors.inkPrimary else colors.canvas,
        border = BorderStroke(1.dp, if (selected) colors.inkPrimary else colors.rule)
    ) {
        Box(
            modifier = Modifier.padding(vertical = 11.dp, horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) colors.vellum else colors.inkSecondary
            )
        }
    }
}

@Composable
private fun vaultFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MidadTheme.colors.accent,
    unfocusedBorderColor = MidadTheme.colors.rule,
    focusedContainerColor = MidadTheme.colors.canvas,
    unfocusedContainerColor = MidadTheme.colors.canvas,
    focusedTextColor = MidadTheme.colors.inkPrimary,
    unfocusedTextColor = MidadTheme.colors.inkPrimary,
    cursorColor = MidadTheme.colors.accent
)
