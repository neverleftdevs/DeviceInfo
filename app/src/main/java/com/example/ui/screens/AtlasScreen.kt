@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.atlas.AtlasConfigSnapshot
import com.example.data.atlas.AtlasConnectionState
import com.example.data.atlas.AtlasMessage
import com.example.data.atlas.AtlasQuickPrompt
import com.example.data.atlas.AtlasQuickPrompts
import com.example.data.atlas.AtlasRole
import com.example.model.DeviceDiagnosticsSnapshot
import com.example.model.StatusTone
import com.example.ui.components.BonnetMaterialShapes
import com.example.ui.components.ExpressiveHeroBloomBackdrop
import com.example.ui.components.ExpressiveMorphSurface
import com.example.ui.components.ExpressiveSectionLabel
import com.example.ui.components.ExpressiveTone
import com.example.ui.components.MaterialShapeBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.amoledCardBorder
import com.example.ui.components.expressiveColorPair
import com.example.ui.theme.AppIcons
import com.example.ui.theme.LocalIsAmoledTheme
import com.example.ui.theme.LocalStatusColors
import com.example.util.ExternalLinkOpener
import com.example.viewmodel.AtlasViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AtlasScreen(
    viewModel: AtlasViewModel,
    snapshot: DeviceDiagnosticsSnapshot?,
    appVersion: String,
    onCopy: (String, String) -> Unit,
    onLinkOpenFailed: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val config by viewModel.config.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val isValidating by viewModel.isValidatingKey.collectAsStateWithLifecycle()
    val validationFeedback by viewModel.validationFeedback.collectAsStateWithLifecycle()
    val validationSucceeded by viewModel.validationSucceeded.collectAsStateWithLifecycle()

    var inputText by rememberSaveable { mutableStateOf("") }
    var showConfigSheet by rememberSaveable { mutableStateOf(false) }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size, isGenerating) {
        val targetIndex = messages.size + (if (isGenerating) 1 else 0)
        if (targetIndex > 0) {
            listState.animateScrollToItem(targetIndex - 1)
        }
    }

    fun openAiStudio() {
        val result = ExternalLinkOpener.openUrl(context, GOOGLE_AI_STUDIO_KEY_URL)
        if (!result.launched) {
            onLinkOpenFailed(result.feedbackMessage ?: "Unable to open Google AI Studio.")
        }
    }

    if (showConfigSheet) {
        AtlasConfigBottomSheet(
            config = config,
            isValidating = isValidating,
            validationFeedback = validationFeedback,
            validationSucceeded = validationSucceeded,
            onSaveKey = { viewModel.saveApiKey(it, verifyImmediately = true) },
            onTestSavedKey = { viewModel.testSavedKey() },
            onClearKey = { viewModel.clearApiKey() },
            onSelectModel = { viewModel.selectModel(it) },
            onToggleDeviceContext = { viewModel.setIncludeDeviceContext(it) },
            onToggleAccessStatus = { viewModel.setIncludeAccessStatus(it) },
            onOpenAiStudio = ::openAiStudio,
            onDismiss = {
                viewModel.clearValidationFeedback()
                showConfigSheet = false
            }
        )
    }

    val sendCurrentPrompt: (String) -> Unit = { prompt ->
        val cleaned = prompt.trim()
        if (cleaned.isNotEmpty() && config.hasApiKey && !isGenerating) {
            inputText = ""
            viewModel.sendMessage(
                prompt = cleaned,
                snapshot = snapshot,
                appVersion = appVersion
            )
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AtlasOrbBadge(size = 32.dp, animated = isGenerating)
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.screen_atlas_ai),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Text(
                                        text = "BETA",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (config.hasApiKey) {
                                    config.selectedModel.displayName
                                } else {
                                    "Bring your own Gemini key"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("atlas_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    if (messages.isNotEmpty()) {
                        IconButton(
                            onClick = { viewModel.clearConversation() },
                            modifier = Modifier.testTag("atlas_clear_chat_button")
                        ) {
                            Icon(
                                imageVector = AppIcons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.atlas_clear_chat)
                            )
                        }
                    }
                    IconButton(
                        onClick = { showConfigSheet = true },
                        modifier = Modifier.testTag("atlas_settings_button")
                    ) {
                        Icon(
                            imageVector = AppIcons.Outlined.Key,
                            contentDescription = stringResource(R.string.atlas_config_title),
                            tint = if (config.hasApiKey) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 820.dp)
                    .fillMaxSize()
                    .imePadding()
            ) {
                // Live Telemetry Context Strip
                AtlasContextRibbon(
                    config = config,
                    snapshot = snapshot,
                    onToggleContext = { viewModel.setIncludeDeviceContext(!config.includeDeviceContext) },
                    onOpenSettings = { showConfigSheet = true },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )

                // Main Content Stream
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("atlas_chat_list"),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!config.hasApiKey && messages.isEmpty()) {
                            item(key = "atlas_setup_card") {
                                AtlasSetupCard(
                                    selectedModel = config.selectedModel,
                                    isValidating = isValidating,
                                    validationFeedback = validationFeedback,
                                    validationSucceeded = validationSucceeded,
                                    onSaveKey = { viewModel.saveApiKey(it, verifyImmediately = true) },
                                    onSelectModel = { viewModel.selectModel(it) },
                                    onOpenAiStudio = ::openAiStudio
                                )
                            }
                        } else if (messages.isEmpty()) {
                            item(key = "atlas_welcome_hero") {
                                AtlasEmptyStateHero(
                                    snapshot = snapshot,
                                    modelLabel = config.selectedModel.shortLabel,
                                    onSelectPrompt = { sendCurrentPrompt(it.prompt) }
                                )
                            }
                        } else {
                            items(items = messages, key = { it.id }) { message ->
                                AtlasMessageBubble(
                                    message = message,
                                    onCopy = {
                                        onCopy("ATLAS AI", message.text)
                                    },
                                    onRetry = {
                                        viewModel.retryLastMessage(snapshot = snapshot, appVersion = appVersion)
                                    }
                                )
                            }
                            if (isGenerating) {
                                item(key = "atlas_typing") {
                                    Surface(
                                        shape = RoundedCornerShape(
                                            topStart = 6.dp,
                                            topEnd = 20.dp,
                                            bottomStart = 20.dp,
                                            bottomEnd = 20.dp
                                        ),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = amoledCardBorder(0.6f)
                                    ) {
                                        AtlasTypingIndicator(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick follow-up chips while chatting
                AnimatedVisibility(
                    visible = config.hasApiKey && messages.isNotEmpty() && !isGenerating,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AtlasQuickPrompts.starterCards.forEach { prompt ->
                            Surface(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .minimumInteractiveComponentSize()
                                    .clickable { sendCurrentPrompt(prompt.prompt) },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    0.75.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                )
                            ) {
                                Text(
                                    text = prompt.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Bottom Composer Bar
                AtlasComposerBar(
                    value = inputText,
                    onValueChange = { inputText = it },
                    hasApiKey = config.hasApiKey,
                    isGenerating = isGenerating,
                    onSend = { sendCurrentPrompt(inputText) },
                    onStop = { viewModel.cancelGeneration() },
                    onOpenSetup = { showConfigSheet = true }
                )
            }
        }
    }
}

@Composable
private fun AtlasContextRibbon(
    config: AtlasConfigSnapshot,
    snapshot: DeviceDiagnosticsSnapshot?,
    onToggleContext: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contextActive = config.includeDeviceContext && snapshot != null
    val liveMetrics = remember(snapshot) {
        if (snapshot == null) {
            null
        } else {
            val ram = "${snapshot.overview.ramUsagePercent}% RAM"
            val bat = snapshot.overview.batteryPercent?.let { "$it% Bat" }
            val temp = snapshot.battery.temperatureCelsius?.let { "${it.toInt()}°C" }
            listOfNotNull(ram, bat, temp).joinToString(" · ")
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            modifier = Modifier
                .clip(CircleShape)
                .minimumInteractiveComponentSize()
                .clickable(onClick = onToggleContext),
            shape = CircleShape,
            color = if (contextActive) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            border = BorderStroke(
                0.75.dp,
                if (contextActive) {
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                }
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = AppIcons.Outlined.Memory,
                    contentDescription = null,
                    tint = if (contextActive) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (contextActive) {
                        liveMetrics ?: stringResource(R.string.atlas_context_on_label)
                    } else {
                        stringResource(R.string.atlas_context_off_label)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (contextActive) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        val (pillLabel, pillTone) = when {
            !config.hasApiKey -> stringResource(R.string.atlas_status_setup) to StatusTone.WARNING
            config.connectionState == AtlasConnectionState.VALID -> stringResource(R.string.atlas_status_verified) to StatusTone.POSITIVE
            config.connectionState == AtlasConnectionState.INVALID -> stringResource(R.string.atlas_status_invalid) to StatusTone.CRITICAL
            else -> config.selectedModel.shortLabel to StatusTone.INFO
        }
        StatusPill(
            text = pillLabel,
            tone = pillTone,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onOpenSettings)
        )
    }
}

@Composable
private fun AtlasEmptyStateHero(
    snapshot: DeviceDiagnosticsSnapshot?,
    modelLabel: String,
    onSelectPrompt: (AtlasQuickPrompt) -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val isAmoled = LocalIsAmoledTheme.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = if (isAmoled) {
                MaterialTheme.colorScheme.surfaceContainerLow
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            border = amoledCardBorder(0.75f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                ExpressiveHeroBloomBackdrop(
                    primaryBloomColor = primary,
                    secondaryBloomColor = MaterialTheme.colorScheme.tertiary,
                    dotColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.065f),
                    modifier = Modifier.matchParentSize()
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MaterialShapeBadge(
                        polygon = BonnetMaterialShapes.Cookie9,
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        size = 82.dp
                    ) {
                        AtlasOrbBadge(size = 60.dp, animated = true)
                    }
                    Text(
                        text = "Meet ATLAS AI",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (snapshot != null) {
                            "Ready to inspect your ${snapshot.overview.manufacturer} ${snapshot.overview.model} " +
                                "or answer any question about Bonnet and Android ($modelLabel)."
                        } else {
                            "Ask anything about your Android device, diagnostics, or Bonnet ($modelLabel)."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        ExpressiveSectionLabel(
            text = "Suggested Diagnostics",
            modifier = Modifier.padding(start = 6.dp)
        )

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val useTwoColumns = maxWidth >= 340.dp
            val tones = listOf(
                ExpressiveTone.PRIMARY,
                ExpressiveTone.SECONDARY,
                ExpressiveTone.TERTIARY,
                ExpressiveTone.PRIMARY,
                ExpressiveTone.TERTIARY,
                ExpressiveTone.SECONDARY
            )
            val badgePolygons = listOf(
                BonnetMaterialShapes.Cookie9,
                BonnetMaterialShapes.Clover4,
                BonnetMaterialShapes.SoftBurst,
                BonnetMaterialShapes.Arch,
                BonnetMaterialShapes.Diamond,
                BonnetMaterialShapes.Cookie7
            )
            if (useTwoColumns) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AtlasQuickPrompts.starterCards.chunked(2).forEachIndexed { rowIdx, pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEachIndexed { colIdx, card ->
                                val idx = rowIdx * 2 + colIdx
                                AtlasStarterCard(
                                    prompt = card,
                                    icon = starterPromptIcon(card.id),
                                    tone = tones[idx % tones.size],
                                    badgePolygon = badgePolygons[idx % badgePolygons.size],
                                    onClick = { onSelectPrompt(card) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AtlasQuickPrompts.starterCards.forEachIndexed { idx, card ->
                        AtlasStarterCard(
                            prompt = card,
                            icon = starterPromptIcon(card.id),
                            tone = tones[idx % tones.size],
                            badgePolygon = badgePolygons[idx % badgePolygons.size],
                            onClick = { onSelectPrompt(card) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun starterPromptIcon(id: String): ImageVector = when (id) {
    "full_check" -> AppIcons.Outlined.AutoAwesome
    "battery" -> AppIcons.Outlined.BatteryChargingFull
    "performance" -> AppIcons.Outlined.Memory
    "storage_display" -> AppIcons.Outlined.DisplaySettings
    "security" -> AppIcons.Outlined.Shield
    else -> AppIcons.Outlined.Tune
}

@Composable
private fun AtlasStarterCard(
    prompt: AtlasQuickPrompt,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: ExpressiveTone = ExpressiveTone.SECONDARY,
    badgePolygon: RoundedPolygon = BonnetMaterialShapes.Cookie9
) {
    val palette = expressiveColorPair(tone)
    val isAmoled = LocalIsAmoledTheme.current
    ExpressiveMorphSurface(
        onClick = onClick,
        color = if (isAmoled) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            palette.container.copy(alpha = 0.42f)
        },
        restCorner = 24.dp,
        pressedCorner = 14.dp,
        border = amoledCardBorder(0.75f),
        modifier = modifier.testTag("atlas_prompt_${prompt.id}")
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MaterialShapeBadge(
                polygon = badgePolygon,
                containerColor = palette.container,
                size = 42.dp
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.onContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = prompt.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = prompt.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AtlasMessageBubble(
    message: AtlasMessage,
    onCopy: () -> Unit,
    onRetry: () -> Unit
) {
    val isUser = message.role == AtlasRole.USER
    val statusColors = LocalStatusColors.current
    val timeLabel = remember(message.timestampMillis) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestampMillis))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (isUser) {
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.widthIn(max = 310.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(
                        topStart = 22.dp,
                        topEnd = 6.dp,
                        bottomStart = 22.dp,
                        bottomEnd = 22.dp
                    ),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.padding(top = 3.dp, end = 6.dp)
                )
            }
        } else {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 6.dp,
                    topEnd = 22.dp,
                    bottomStart = 22.dp,
                    bottomEnd = 22.dp
                ),
                color = if (message.isError) {
                    statusColors.criticalContainer.copy(alpha = 0.75f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = if (message.isError) {
                    BorderStroke(0.75.dp, statusColors.critical.copy(alpha = 0.45f))
                } else {
                    amoledCardBorder(0.65f)
                },
                modifier = Modifier.fillMaxWidth(0.94f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AtlasOrbBadge(size = 20.dp, animated = false)
                            Text(
                                text = "ATLAS AI",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (message.isError) {
                                    statusColors.onCriticalContainer
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                            message.modelLabel?.let { model ->
                                Text(
                                    text = "· $model",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }

                    if (message.isError) {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = statusColors.onCriticalContainer
                        )
                    } else {
                        AtlasMarkdownText(
                            markdown = message.text,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (message.includedDeviceContext && !message.isError) {
                            Text(
                                text = "Used live device telemetry",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (message.isError) {
                                TextButton(onClick = onRetry) {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Retry")
                                }
                            } else {
                                IconButton(onClick = onCopy) {
                                    Icon(
                                        imageVector = AppIcons.Rounded.ContentCopy,
                                        contentDescription = "Copy response",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AtlasComposerBar(
    value: String,
    onValueChange: (String) -> Unit,
    hasApiKey: Boolean,
    isGenerating: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onOpenSetup: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = amoledCardBorder(0.85f),
            shape = RoundedCornerShape(30.dp),
            tonalElevation = 4.dp,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
            if (!hasApiKey) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onOpenSetup),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Text(
                        text = stringResource(R.string.atlas_composer_needs_key),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    )
                }
                FilledIconButton(
                    onClick = onOpenSetup,
                    shape = CircleShape,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Outlined.Key,
                        contentDescription = "Add Gemini API key",
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                TextField(
                    value = value,
                    onValueChange = onValueChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.atlas_composer_placeholder),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Send
                    ),
                    keyboardActions = KeyboardActions(
                        onSend = { onSend() }
                    ),
                    shape = RoundedCornerShape(24.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("atlas_composer_input")
                )

                if (isGenerating) {
                    FilledIconButton(
                        onClick = onStop,
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("atlas_stop_button")
                    ) {
                        Icon(
                            imageVector = AppIcons.Outlined.Stop,
                            contentDescription = "Stop generating",
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
                    FilledIconButton(
                        onClick = onSend,
                        enabled = value.isNotBlank(),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("atlas_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send message",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
        }
    }
}
