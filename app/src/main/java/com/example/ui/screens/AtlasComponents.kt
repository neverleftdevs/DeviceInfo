package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.atlas.AtlasConfigSnapshot
import com.example.data.atlas.AtlasConnectionState
import com.example.data.atlas.AtlasModelOption
import com.example.model.StatusTone
import com.example.ui.components.BonnetMaterialShapes
import com.example.ui.components.ExpressiveHeroBloomBackdrop
import com.example.ui.components.ExpressiveSectionLabel
import com.example.ui.components.MaterialShapeBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.amoledCardBorder
import com.example.ui.theme.AppIcons
import com.example.ui.theme.ExpressiveGroupShapes
import com.example.ui.theme.LocalIsAmoledTheme
import com.example.ui.theme.LocalStatusColors
import com.example.ui.theme.rememberReducedMotionEnabled

const val GOOGLE_AI_STUDIO_KEY_URL = "https://aistudio.google.com/apikey"

/**
 * Bespoke animated vector orb & 4-point compass-star mark representing ATLAS AI.
 */
@Composable
fun AtlasOrbBadge(
    size: Dp = 40.dp,
    animated: Boolean = true,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val isAmoled = LocalIsAmoledTheme.current
    val reducedMotion = rememberReducedMotionEnabled()

    val rotationDeg = if (animated && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "atlasOrbSpin")
        val angle by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "atlasOrbAngle"
        )
        angle
    } else {
        0f
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            // Outer soft halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = if (isAmoled) 0.34f else 0.24f),
                        secondary.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            // Rotating orbital ring
            rotate(degrees = rotationDeg, pivot = center) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(primary, secondary, tertiary.copy(alpha = 0.8f), primary),
                        center = center
                    ),
                    radius = radius * 0.78f,
                    center = center,
                    style = Stroke(width = (radius * 0.12f).coerceAtLeast(1.8f), cap = StrokeCap.Round)
                )
            }

            // Inner glowing core circle
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(primary, secondary),
                    start = Offset(center.x - radius * 0.5f, center.y - radius * 0.5f),
                    end = Offset(center.x + radius * 0.5f, center.y + radius * 0.5f)
                ),
                radius = radius * 0.62f,
                center = center
            )

            // 4-point compass star emblem inside
            val starR = radius * 0.42f
            val innerR = radius * 0.13f
            val starPath = Path().apply {
                moveTo(center.x, center.y - starR)
                quadraticTo(center.x + innerR * 0.4f, center.y - innerR * 0.4f, center.x + starR, center.y)
                quadraticTo(center.x + innerR * 0.4f, center.y + innerR * 0.4f, center.x, center.y + starR)
                quadraticTo(center.x - innerR * 0.4f, center.y + innerR * 0.4f, center.x - starR, center.y)
                quadraticTo(center.x - innerR * 0.4f, center.y - innerR * 0.4f, center.x, center.y - starR)
                close()
            }
            drawPath(path = starPath, color = Color.White.copy(alpha = 0.96f))
        }
    }
}

@Composable
internal fun AtlasTypingIndicator(
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val dotAlphas = if (reducedMotion) {
        listOf(0.8f, 0.55f, 0.35f)
    } else {
        val transition = rememberInfiniteTransition(label = "atlasTyping")
        listOf(0, 180, 360).map { delay ->
            val value by transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 650, delayMillis = delay, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "atlasDot$delay"
            )
            value
        }
    }

    Row(
        modifier = modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            dotAlphas.forEach { alpha ->
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha))
                )
            }
        }
        Text(
            text = stringResource(R.string.atlas_thinking),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * First-run inline onboarding card for adding a user's Gemini API key directly in ATLAS AI.
 */
@Composable
internal fun AtlasSetupCard(
    selectedModel: AtlasModelOption,
    isValidating: Boolean,
    validationFeedback: String?,
    validationSucceeded: Boolean?,
    onSaveKey: (String) -> Unit,
    onSelectModel: (AtlasModelOption) -> Unit,
    onOpenAiStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    var apiKeyInput by rememberSaveable { mutableStateOf("") }
    var showKey by rememberSaveable { mutableStateOf(false) }
    val statusColors = LocalStatusColors.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = amoledCardBorder(0.75f)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            ExpressiveHeroBloomBackdrop(
                primaryBloomColor = MaterialTheme.colorScheme.primary,
                secondaryBloomColor = MaterialTheme.colorScheme.tertiary,
                dotColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.065f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    MaterialShapeBadge(
                        polygon = BonnetMaterialShapes.Cookie9,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        size = 58.dp
                    ) {
                        AtlasOrbBadge(size = 42.dp, animated = true)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.atlas_setup_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    Text(
                        text = stringResource(R.string.atlas_tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = stringResource(R.string.atlas_subtitle_setup),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = { apiKeyInput = it },
                label = { Text(stringResource(R.string.atlas_api_key_label)) },
                placeholder = { Text(stringResource(R.string.atlas_api_key_placeholder)) },
                singleLine = true,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                leadingIcon = {
                    Icon(
                        imageVector = AppIcons.Outlined.Key,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    IconButton(onClick = { showKey = !showKey }) {
                        Icon(
                            imageVector = if (showKey) AppIcons.Outlined.VisibilityOff else AppIcons.Outlined.Visibility,
                            contentDescription = if (showKey) "Hide API key" else "Show API key",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("atlas_setup_key_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .clickable(onClick = onOpenAiStudio)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = AppIcons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.atlas_get_key_link),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    textDecoration = TextDecoration.Underline
                )
            }

            // Full-pill expressive model picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AtlasModelOption.entries.forEach { option ->
                    val selected = option == selectedModel
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectModel(option) },
                        shape = CircleShape,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = option.shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = option.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = !validationFeedback.isNullOrBlank()) {
                val isOk = validationSucceeded == true
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isOk) statusColors.positiveContainer else statusColors.criticalContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = validationFeedback.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isOk) statusColors.onPositiveContainer else statusColors.onCriticalContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            Button(
                onClick = { onSaveKey(apiKeyInput) },
                enabled = apiKeyInput.isNotBlank() && !isValidating,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("atlas_save_key_button")
            ) {
                if (isValidating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(stringResource(R.string.atlas_save_and_verify))
            }

            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp).padding(top = 1.dp)
                )
                Text(
                    text = stringResource(R.string.atlas_api_key_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            }
        }
    }
}

/**
 * Reusable configuration bottom sheet used from both ATLAS AI and SettingsScreen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AtlasConfigBottomSheet(
    config: AtlasConfigSnapshot,
    isValidating: Boolean,
    validationFeedback: String?,
    validationSucceeded: Boolean?,
    onSaveKey: (String) -> Unit,
    onTestSavedKey: () -> Unit,
    onClearKey: () -> Unit,
    onSelectModel: (AtlasModelOption) -> Unit,
    onToggleDeviceContext: (Boolean) -> Unit,
    onToggleAccessStatus: (Boolean) -> Unit,
    onOpenAiStudio: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newKeyInput by rememberSaveable { mutableStateOf("") }
    var showKey by rememberSaveable { mutableStateOf(false) }
    val statusColors = LocalStatusColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AtlasOrbBadge(size = 38.dp, animated = false)
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.atlas_config_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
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
                            text = "Gemini BYOK · Local Encrypted Storage",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            if (config.hasApiKey) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Saved key",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = config.maskedKeyPreview,
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        val (label, tone) = when (config.connectionState) {
                            AtlasConnectionState.VALID -> stringResource(R.string.atlas_status_verified) to StatusTone.POSITIVE
                            AtlasConnectionState.INVALID -> stringResource(R.string.atlas_status_invalid) to StatusTone.CRITICAL
                            AtlasConnectionState.TESTING -> "Testing…" to StatusTone.INFO
                            AtlasConnectionState.CONFIGURED -> stringResource(R.string.atlas_status_ready) to StatusTone.INFO
                            AtlasConnectionState.UNCONFIGURED -> stringResource(R.string.atlas_status_setup) to StatusTone.NEUTRAL
                        }
                        StatusPill(text = label, tone = tone)
                    }
                }
            }

            OutlinedTextField(
                value = newKeyInput,
                onValueChange = { newKeyInput = it },
                label = {
                    Text(
                        if (config.hasApiKey) "Replace Gemini API key" else stringResource(R.string.atlas_api_key_label)
                    )
                },
                placeholder = { Text(stringResource(R.string.atlas_api_key_placeholder)) },
                singleLine = true,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                leadingIcon = { Icon(AppIcons.Outlined.Key, contentDescription = null, modifier = Modifier.size(20.dp)) },
                trailingIcon = {
                    IconButton(onClick = { showKey = !showKey }) {
                        Icon(
                            imageVector = if (showKey) AppIcons.Outlined.VisibilityOff else AppIcons.Outlined.Visibility,
                            contentDescription = if (showKey) "Hide API key" else "Show API key",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("atlas_sheet_key_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        onSaveKey(newKeyInput)
                        newKeyInput = ""
                    },
                    enabled = newKeyInput.isNotBlank() && !isValidating,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    if (isValidating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(stringResource(R.string.atlas_save_and_verify), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                if (config.hasApiKey) {
                    OutlinedButton(
                        onClick = onTestSavedKey,
                        enabled = !isValidating,
                        shape = CircleShape,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(stringResource(R.string.atlas_verify_key), maxLines = 1)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onOpenAiStudio) {
                    Icon(
                        imageVector = AppIcons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Google AI Studio")
                }

                if (config.hasApiKey) {
                    TextButton(
                        onClick = onClearKey,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(
                            imageVector = AppIcons.Outlined.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.atlas_remove_key))
                    }
                }
            }

            AnimatedVisibility(visible = !validationFeedback.isNullOrBlank()) {
                val isOk = validationSucceeded == true
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isOk) statusColors.positiveContainer else statusColors.criticalContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = validationFeedback.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isOk) statusColors.onPositiveContainer else statusColors.onCriticalContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }

            ExpressiveSectionLabel(text = stringResource(R.string.atlas_model_label))

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                AtlasModelOption.entries.forEachIndexed { idx, option ->
                    val selected = option == config.selectedModel
                    val tileShape = ExpressiveGroupShapes.forIndex(idx, AtlasModelOption.entries.size)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(tileShape)
                            .clickable { onSelectModel(option) },
                        shape = tileShape,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = option.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHighest
                                        }
                                    ) {
                                        Text(
                                            text = option.badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = option.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            ExpressiveSectionLabel(text = "Privacy & Context")

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Surface(
                    shape = ExpressiveGroupShapes.Top,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.atlas_context_toggle_title),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = stringResource(R.string.atlas_context_toggle_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = config.includeDeviceContext,
                            onCheckedChange = onToggleDeviceContext
                        )
                    }
                }

                Surface(
                    shape = ExpressiveGroupShapes.Bottom,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.atlas_access_toggle_title),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = stringResource(R.string.atlas_access_toggle_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = config.includeAccessStatus,
                            onCheckedChange = onToggleAccessStatus,
                            enabled = config.includeDeviceContext
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.atlas_api_key_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Safe, native Compose Markdown renderer for ATLAS AI replies.
 * Handles fenced code blocks, headings, bullets, **bold**, *italic*, and `inline code`
 * with zero HTML/WebView risk.
 */
@Composable
internal fun AtlasMarkdownText(
    markdown: String,
    color: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    val blocks = remember(markdown) { splitMarkdownBlocks(markdown) }
    val codeBg = MaterialTheme.colorScheme.surfaceContainerHighest
    val codeTextColor = MaterialTheme.colorScheme.onSurface
    val accentColor = MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.CodeBlock -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = codeBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            if (block.language.isNotBlank()) {
                                Text(
                                    text = block.language.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                            }
                            Text(
                                text = block.code,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = codeTextColor
                            )
                        }
                    }
                }
                is MarkdownBlock.TextBlock -> {
                    val lines = remember(block.text) { block.text.lines() }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        lines.forEach { rawLine ->
                            val line = rawLine.trimEnd()
                            when {
                                line.isBlank() -> Spacer(modifier = Modifier.height(2.dp))
                                line.startsWith("### ") -> Text(
                                    text = formatInlineMarkdown(line.removePrefix("### ").trim(), codeBg, accentColor),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = color
                                )
                                line.startsWith("## ") -> Text(
                                    text = formatInlineMarkdown(line.removePrefix("## ").trim(), codeBg, accentColor),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = color
                                )
                                line.startsWith("# ") -> Text(
                                    text = formatInlineMarkdown(line.removePrefix("# ").trim(), codeBg, accentColor),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = color
                                )
                                line.trimStart().startsWith("- ") || line.trimStart().startsWith("* ") -> {
                                    val content = line.trimStart().drop(2).trim()
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = accentColor
                                        )
                                        Text(
                                            text = formatInlineMarkdown(content, codeBg, accentColor),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = color,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                else -> Text(
                                    text = formatInlineMarkdown(line, codeBg, accentColor),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = color
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private sealed interface MarkdownBlock {
    data class TextBlock(val text: String) : MarkdownBlock
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock
}

private fun splitMarkdownBlocks(raw: String): List<MarkdownBlock> {
    val result = mutableListOf<MarkdownBlock>()
    val regex = Regex("```([a-zA-Z0-9_+-]*)\\n([\\s\\S]*?)```")
    var cursor = 0
    for (match in regex.findAll(raw)) {
        if (match.range.first > cursor) {
            val before = raw.substring(cursor, match.range.first).trim('\n')
            if (before.isNotBlank()) result.add(MarkdownBlock.TextBlock(before))
        }
        val lang = match.groupValues[1].trim()
        val code = match.groupValues[2].trimEnd('\n')
        result.add(MarkdownBlock.CodeBlock(lang, code))
        cursor = match.range.last + 1
    }
    if (cursor < raw.length) {
        val tail = raw.substring(cursor).trim('\n')
        if (tail.isNotBlank()) result.add(MarkdownBlock.TextBlock(tail))
    }
    if (result.isEmpty()) result.add(MarkdownBlock.TextBlock(raw))
    return result
}

private fun formatInlineMarkdown(
    text: String,
    codeBg: Color,
    accentColor: Color
): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end != -1) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(text.substring(i + 2, end))
                    }
                    i = end + 2
                } else {
                    append(text[i])
                    i++
                }
            }
            text.startsWith("`", i) -> {
                val end = text.indexOf("`", i + 1)
                if (end != -1) {
                    withStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = codeBg,
                            color = accentColor,
                            fontWeight = FontWeight.Medium
                        )
                    ) {
                        append(" ${text.substring(i + 1, end)} ")
                    }
                    i = end + 1
                } else {
                    append(text[i])
                    i++
                }
            }
            text.startsWith("*", i) && (i + 1 < text.length && text[i + 1] != ' ') -> {
                val end = text.indexOf("*", i + 1)
                if (end != -1) {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(text.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    append(text[i])
                    i++
                }
            }
            else -> {
                append(text[i])
                i++
            }
        }
    }
}
