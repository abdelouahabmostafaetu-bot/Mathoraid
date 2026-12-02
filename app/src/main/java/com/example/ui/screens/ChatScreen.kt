package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.data.local.ProviderProfileEntity
import com.example.data.local.UserPreferences
import com.example.domain.model.AiProviderType
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppThemeMode
import com.example.ui.components.MessageEditorialItem
import com.example.ui.components.atelierPaperBackdrop
import com.example.ui.i18n.MidadCopy
import com.example.ui.theme.MidadTheme
import com.example.ui.viewmodel.StreamingOverlay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    conversations: List<ConversationEntity>,
    activeConversationId: Long?,
    messages: List<MessageEntity>,
    activeProfile: ProviderProfileEntity?,
    savedProfiles: List<ProviderProfileEntity>,
    preferences: UserPreferences,
    streamingOverlay: StreamingOverlay,
    composerText: String,
    searchQuery: String,
    copy: MidadCopy,
    onComposerChange: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onSend: (String?) -> Unit,
    onStop: () -> Unit,
    onRegenerate: (MessageEntity) -> Unit,
    onNewChat: () -> Unit,
    onSelectConversation: (Long) -> Unit,
    onTogglePin: (ConversationEntity) -> Unit,
    onDeleteConversation: (Long) -> Unit,
    onOpenVault: (AiProviderType?) -> Unit,
    onQuickSwitchModel: (String) -> Unit,
    onActivateProfile: (ProviderProfileEntity) -> Unit,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit,
    onShowCopyToast: () -> Unit
) {
    val colors = MidadTheme.colors
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var showQuickSheet by remember { mutableStateOf(false) }

    // Smooth auto-scroll when new messages arrive or tokens stream
    LaunchedEffect(messages.size, streamingOverlay.content.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ArchiveDrawerContent(
                conversations = conversations,
                activeConversationId = activeConversationId,
                activeProfile = activeProfile,
                searchQuery = searchQuery,
                copy = copy,
                onSearchChange = onSearchChange,
                onNewChat = {
                    onNewChat()
                    scope.launch { drawerState.close() }
                },
                onSelectConversation = { id ->
                    onSelectConversation(id)
                    scope.launch { drawerState.close() }
                },
                onTogglePin = onTogglePin,
                onDeleteConversation = onDeleteConversation,
                onOpenVault = {
                    scope.launch { drawerState.close() }
                    onOpenVault(null)
                }
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .atelierPaperBackdrop()
        ) {
            // Architectural Editorial Top Bar
            EditorialTopBar(
                activeProfile = activeProfile,
                copy = copy,
                onOpenDrawer = { scope.launch { drawerState.open() } },
                onTapProviderPill = {
                    if (activeProfile == null) onOpenVault(null) else showQuickSheet = true
                },
                onNewChat = onNewChat
            )

            // Main Editorial Body
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                if (messages.isEmpty()) {
                    StudioEmptyCanvas(
                        activeProfile = activeProfile,
                        copy = copy,
                        onOpenVault = onOpenVault,
                        onSelectStarter = { prompt -> onSend(prompt) }
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 12.dp,
                            bottom = 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            val isCurrentStream =
                                streamingOverlay.isGenerating && streamingOverlay.messageId == msg.id
                            MessageEditorialItem(
                                message = msg,
                                displayContent = if (isCurrentStream) streamingOverlay.content else msg.content,
                                displayReasoning = if (isCurrentStream) streamingOverlay.reasoning else msg.reasoning,
                                isStreaming = isCurrentStream,
                                copy = copy,
                                onCopyToast = onShowCopyToast,
                                onRegenerate = { onRegenerate(msg) },
                                onOpenVault = { onOpenVault(null) }
                            )
                        }
                    }
                }
            }

            // Floating Tactile Composer Dock
            TactileComposerDock(
                text = composerText,
                hasActiveProfile = activeProfile != null,
                isGenerating = streamingOverlay.isGenerating,
                copy = copy,
                onTextChange = onComposerChange,
                onSend = { onSend(null) },
                onStop = onStop,
                onOpenVault = { onOpenVault(null) }
            )
        }
    }

    if (showQuickSheet && activeProfile != null) {
        ModalBottomSheet(
            onDismissRequest = { showQuickSheet = false },
            containerColor = colors.canvas,
            contentColor = colors.inkPrimary
        ) {
            QuickStudioSheetContent(
                activeProfile = activeProfile,
                savedProfiles = savedProfiles,
                preferences = preferences,
                copy = copy,
                onSelectModel = { model ->
                    onQuickSwitchModel(model)
                    showQuickSheet = false
                },
                onActivateProfile = { profile ->
                    onActivateProfile(profile)
                    showQuickSheet = false
                },
                onToggleTheme = onToggleTheme,
                onToggleLanguage = onToggleLanguage,
                onOpenVault = {
                    showQuickSheet = false
                    onOpenVault(null)
                }
            )
        }
    }
}

@Composable
private fun EditorialTopBar(
    activeProfile: ProviderProfileEntity?,
    copy: MidadCopy,
    onOpenDrawer: () -> Unit,
    onTapProviderPill: () -> Unit,
    onNewChat: () -> Unit
) {
    val colors = MidadTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onOpenDrawer,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("open_drawer_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Menu,
                    contentDescription = stringResource(R.string.cd_open_drawer),
                    tint = colors.inkPrimary
                )
            }

            // Center Provider / Model Selector Pill
            Surface(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(horizontal = 6.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onTapProviderPill)
                    .minimumInteractiveComponentSize()
                    .testTag("top_provider_pill"),
                shape = RoundedCornerShape(24.dp),
                color = if (activeProfile != null) colors.vellum else colors.accentSoft,
                border = BorderStroke(
                    1.dp,
                    if (activeProfile != null) colors.rule else colors.accent.copy(alpha = 0.45f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (activeProfile != null) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(colors.verified)
                        )
                        Text(
                            text = activeProfile.selectedModel,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 180.dp)
                        )
                        Icon(
                            imageVector = Icons.Outlined.UnfoldMore,
                            contentDescription = null,
                            tint = colors.inkMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Key,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = copy.addApiKeyPill,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accent
                        )
                    }
                }
            }

            IconButton(
                onClick = onNewChat,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("top_new_chat_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.EditNote,
                    contentDescription = stringResource(R.string.cd_new_chat),
                    tint = colors.inkPrimary
                )
            }
        }
        HorizontalDivider(
            color = colors.rule.copy(alpha = 0.7f),
            thickness = 0.8.dp
        )
    }
}

@Composable
private fun StudioEmptyCanvas(
    activeProfile: ProviderProfileEntity?,
    copy: MidadCopy,
    onOpenVault: (AiProviderType?) -> Unit,
    onSelectStarter: (String) -> Unit
) {
    val colors = MidadTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 620.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        // Gallery-Framed Bespoke Editorial Illustration
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .height(if (activeProfile == null) 188.dp else 148.dp),
            shape = RoundedCornerShape(18.dp),
            color = colors.vellum,
            border = BorderStroke(1.dp, colors.rule)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_studio_atelier_1796238802949),
                contentDescription = stringResource(R.string.cd_atelier_illustration),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
                    .clip(RoundedCornerShape(13.dp))
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = if (activeProfile == null) copy.welcomeHeadline else copy.readyHeadline,
            style = MaterialTheme.typography.displaySmall,
            color = colors.inkPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (activeProfile == null) copy.welcomeSubline else copy.readySubline,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 440.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        if (activeProfile == null) {
            // Direct Connect API Key Hero Action
            Button(
                onClick = { onOpenVault(null) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                ),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 15.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hero_connect_api_key_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Key,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = copy.connectProviderCta,
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Horizontal Tactile Provider Quick-Pick Cards
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AiProviderType.entries.forEach { provider ->
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenVault(provider) }
                            .minimumInteractiveComponentSize()
                            .testTag("quick_provider_chip_${provider.id}"),
                        shape = RoundedCornerShape(14.dp),
                        color = colors.vellum,
                        border = BorderStroke(1.dp, colors.rule)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(colors.recessed),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = provider.monogram,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkPrimary
                                )
                            }
                            Text(
                                text = provider.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.inkPrimary
                            )
                        }
                    }
                }
            }
        } else {
            // Curated Human Starter Notes
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                copy.starterPrompts.forEachIndexed { index, (title, prompt) ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectStarter(prompt) }
                            .minimumInteractiveComponentSize()
                            .testTag("starter_prompt_card_$index"),
                        shape = RoundedCornerShape(14.dp),
                        color = colors.vellum,
                        border = BorderStroke(1.dp, colors.rule)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.accent
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TactileComposerDock(
    text: String,
    hasActiveProfile: Boolean,
    isGenerating: Boolean,
    copy: MidadCopy,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onOpenVault: () -> Unit
) {
    val colors = MidadTheme.colors
    val canSend = text.isNotBlank() && hasActiveProfile && !isGenerating

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp),
            shape = RoundedCornerShape(22.dp),
            color = colors.vellum,
            border = BorderStroke(
                width = 1.dp,
                color = if (text.isNotBlank()) colors.accent.copy(alpha = 0.65f) else colors.rule
            ),
            tonalElevation = 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 10.dp)
                ) {
                    if (text.isEmpty()) {
                        Text(
                            text = if (hasActiveProfile) copy.composerPlaceholder else copy.composerNoKeyPlaceholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.inkMuted
                        )
                    }
                    BasicTextField(
                        value = text,
                        onValueChange = onTextChange,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.inkPrimary),
                        cursorBrush = SolidColor(colors.accent),
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_composer_input")
                    )
                }

                if (isGenerating) {
                    IconButton(
                        onClick = onStop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.accent)
                            .testTag("stop_generation_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = stringResource(R.string.cd_stop_generation),
                            tint = colors.onAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else if (!hasActiveProfile) {
                    IconButton(
                        onClick = onOpenVault,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.accentSoft)
                            .testTag("composer_open_vault_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Key,
                            contentDescription = stringResource(R.string.cd_open_vault),
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = { if (canSend) onSend() },
                        enabled = canSend,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (canSend) colors.inkPrimary else colors.recessed)
                            .testTag("send_message_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ArrowUpward,
                            contentDescription = stringResource(R.string.cd_send_message),
                            tint = if (canSend) colors.vellum else colors.inkMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickStudioSheetContent(
    activeProfile: ProviderProfileEntity,
    savedProfiles: List<ProviderProfileEntity>,
    preferences: UserPreferences,
    copy: MidadCopy,
    onSelectModel: (String) -> Unit,
    onActivateProfile: (ProviderProfileEntity) -> Unit,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenVault: () -> Unit
) {
    val colors = MidadTheme.colors
    val provider = AiProviderType.fromId(activeProfile.providerTypeId)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = copy.quickModelSheetTitle,
            style = MaterialTheme.typography.headlineSmall,
            color = colors.inkPrimary
        )

        // Curated Models for Active Provider
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            provider.curatedModels.forEach { model ->
                val selected = model == activeProfile.selectedModel
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectModel(model) }
                        .minimumInteractiveComponentSize()
                        .testTag("quick_model_chip_$model"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) colors.inkPrimary else colors.vellum,
                    border = BorderStroke(1.dp, if (selected) colors.inkPrimary else colors.rule)
                ) {
                    Text(
                        text = model,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) colors.vellum else colors.inkPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        if (savedProfiles.size > 1) {
            HorizontalDivider(color = colors.rule)
            Text(
                text = copy.savedProfilesTitle,
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkMuted
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                savedProfiles.forEach { profile ->
                    val isCurrent = profile.id == activeProfile.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onActivateProfile(profile) }
                            .minimumInteractiveComponentSize(),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isCurrent) colors.verifiedSoft else colors.vellum,
                        border = BorderStroke(1.dp, if (isCurrent) colors.verified else colors.rule)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = profile.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.inkPrimary
                                )
                                Text(
                                    text = profile.selectedModel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary
                                )
                            }
                            Text(
                                text = if (isCurrent) copy.activeBadge else copy.switchAction,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isCurrent) colors.verified else colors.accent
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = colors.rule)

        // Quick Theme & Language Studio Toggles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleTheme)
                    .minimumInteractiveComponentSize()
                    .testTag("quick_toggle_theme_button"),
                shape = RoundedCornerShape(12.dp),
                color = colors.vellum,
                border = BorderStroke(1.dp, colors.rule)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (preferences.themeMode == AppThemeMode.PAPER) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (preferences.themeMode == AppThemeMode.PAPER) copy.themeInk else copy.themePaper,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.inkPrimary
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleLanguage)
                    .minimumInteractiveComponentSize()
                    .testTag("quick_toggle_language_button"),
                shape = RoundedCornerShape(12.dp),
                color = colors.vellum,
                border = BorderStroke(1.dp, colors.rule)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Translate,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (preferences.language == AppLanguage.AR) "English" else "العربية",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.inkPrimary
                    )
                }
            }
        }

        Button(
            onClick = onOpenVault,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accent,
                contentColor = colors.onAccent
            ),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(vertical = 13.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sheet_open_vault_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Tune,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = copy.editVaultFromSheet, style = MaterialTheme.typography.labelLarge)
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
