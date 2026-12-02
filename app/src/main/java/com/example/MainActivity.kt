package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppThemeMode
import com.example.ui.i18n.midadCopy
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ProviderVaultScreen
import com.example.ui.theme.MidadAppTheme
import com.example.ui.theme.MidadTheme
import com.example.ui.viewmodel.ActiveDestination
import com.example.ui.viewmodel.MidadViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            val viewModel: MidadViewModel = viewModel()
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()

            LaunchedEffect(preferences.themeMode) {
                if (preferences.themeMode == AppThemeMode.INK) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    )
                }
            }

            MidadRootApp(viewModel = viewModel)
        }
    }
}

@Composable
private fun MidadRootApp(viewModel: MidadViewModel) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val destination by viewModel.destination.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val savedProfiles by viewModel.savedProfiles.collectAsStateWithLifecycle()
    val conversations by viewModel.filteredConversations.collectAsStateWithLifecycle()
    val activeConversationId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val streamingOverlay by viewModel.streamingOverlay.collectAsStateWithLifecycle()
    val composerText by viewModel.composerText.collectAsStateWithLifecycle()
    val searchQuery by viewModel.archiveSearchQuery.collectAsStateWithLifecycle()
    val vaultEditor by viewModel.vaultEditor.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val copy = remember(preferences.language) { midadCopy(preferences.language) }
    val layoutDirection = if (preferences.language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MidadAppTheme(themeMode = preferences.themeMode) {
            val colors = MidadTheme.colors
            Box(modifier = Modifier.fillMaxSize()) {
                Crossfade(
                    targetState = destination,
                    animationSpec = tween(durationMillis = 220),
                    label = "midad_screen_transition"
                ) { screen ->
                    when (screen) {
                        ActiveDestination.CHAT -> {
                            ChatScreen(
                                conversations = conversations,
                                activeConversationId = activeConversationId,
                                messages = messages,
                                activeProfile = activeProfile,
                                savedProfiles = savedProfiles,
                                preferences = preferences,
                                streamingOverlay = streamingOverlay,
                                composerText = composerText,
                                searchQuery = searchQuery,
                                copy = copy,
                                onComposerChange = viewModel::onComposerTextChange,
                                onSearchChange = viewModel::onArchiveSearchChange,
                                onSend = viewModel::sendMessage,
                                onStop = viewModel::stopGeneration,
                                onRegenerate = viewModel::regenerateAssistantMessage,
                                onNewChat = viewModel::startNewConversation,
                                onSelectConversation = viewModel::selectConversation,
                                onTogglePin = viewModel::togglePinConversation,
                                onDeleteConversation = viewModel::deleteConversation,
                                onOpenVault = viewModel::openVault,
                                onQuickSwitchModel = viewModel::switchActiveModel,
                                onActivateProfile = viewModel::activateSavedProfile,
                                onToggleTheme = {
                                    val next = if (preferences.themeMode == AppThemeMode.PAPER) {
                                        AppThemeMode.INK
                                    } else {
                                        AppThemeMode.PAPER
                                    }
                                    viewModel.setThemeMode(next)
                                },
                                onToggleLanguage = {
                                    val next = if (preferences.language == AppLanguage.AR) {
                                        AppLanguage.EN
                                    } else {
                                        AppLanguage.AR
                                    }
                                    viewModel.setLanguage(next)
                                },
                                onShowCopyToast = { viewModel.showMessage(copy.copiedToast) }
                            )
                        }
                        ActiveDestination.VAULT -> {
                            ProviderVaultScreen(
                                editorState = vaultEditor,
                                savedProfiles = savedProfiles,
                                preferences = preferences,
                                copy = copy,
                                onBack = viewModel::closeVault,
                                onSelectProvider = viewModel::selectProviderInVault,
                                onApiKeyChange = viewModel::updateVaultApiKey,
                                onBaseUrlChange = viewModel::updateVaultBaseUrl,
                                onModelChange = viewModel::updateVaultModel,
                                onSystemPromptChange = viewModel::updateVaultSystemPrompt,
                                onTemperatureChange = viewModel::updateVaultTemperature,
                                onStreamingToggle = viewModel::setStreamingEnabled,
                                onTestConnection = viewModel::testVaultConnection,
                                onSaveAndActivate = viewModel::saveAndActivateVaultProfile,
                                onActivateSavedProfile = viewModel::activateSavedProfile,
                                onDeleteSavedProfile = viewModel::deleteSavedProfile,
                                onSelectTheme = viewModel::setThemeMode,
                                onSelectLanguage = viewModel::setLanguage
                            )
                        }
                    }
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 84.dp, start = 16.dp, end = 16.dp)
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(14.dp),
                        containerColor = colors.inkPrimary,
                        contentColor = colors.vellum
                    )
                }
            }
        }
    }
}
