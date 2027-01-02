package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.repository.UpdateRepository
import com.example.model.ChangelogEntry
import com.example.model.ChangelogUiState
import com.example.model.ReleaseInfo
import com.example.model.StatusTone
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.MonoValueStyle
import com.example.ui.theme.rememberReducedMotionEnabled
import com.example.util.ClipboardUtils
import com.example.util.ExternalLinkOpener
import com.example.util.FormatUtils
import com.example.util.UpiSupportHelper
import kotlinx.coroutines.delay
import com.example.ui.theme.AppIcons
import com.example.ui.theme.ExpressiveGroupShapes

@Composable
fun WhatsNewChangelogDialog(
    state: ChangelogUiState,
    currentVersionName: String,
    previousVersionName: String?,
    isReleaseFlow: Boolean,
    onRetry: () -> Unit,
    onPrimaryAction: () -> Unit,
    onDismiss: () -> Unit,
    onLinkOpenFailed: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val reducedMotion = rememberReducedMotionEnabled()
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val cleanCurrent = currentVersionName.removePrefix("v").removePrefix("V")
    val cleanPrev = previousVersionName?.trim()?.removePrefix("v")?.removePrefix("V")?.takeIf { it.isNotEmpty() }
    val versionBadge = when {
        isReleaseFlow && cleanPrev != null && cleanPrev != cleanCurrent -> "v$cleanPrev → v$cleanCurrent"
        else -> "v$cleanCurrent"
    }
    val dialogTitle = when {
        isReleaseFlow && cleanPrev == null -> stringResource(R.string.changelog_welcome_title)
        else -> stringResource(R.string.changelog_title)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AnimatedVisibility(
            visible = visible || reducedMotion,
            enter = if (reducedMotion) {
                fadeIn(tween(80))
            } else {
                fadeIn(tween(220)) + scaleIn(
                    initialScale = 0.9f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp)
                    .testTag("whats_new_changelog_dialog"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 0.dp,
                border = beszelCardBorder(0.9f)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Expressive hero header strip with dot-matrix texture
                    Box(modifier = Modifier.fillMaxWidth()) {
                        HeroDotMatrixBackdrop(
                            dotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            modifier = Modifier.matchParentSize()
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            MaterialShapeBadge(
                                polygon = BonnetMaterialShapes.Cookie9,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                size = 56.dp,
                                rotationDegrees = 18f
                            ) {
                                Icon(
                                    imageVector = AppIcons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = dialogTitle,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                StatusPill(text = versionBadge, tone = StatusTone.INFO)
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 24.dp, end = 24.dp, bottom = 22.dp)
                    ) {

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 340.dp)
                    ) {
                        when (state) {
                            ChangelogUiState.Idle,
                            ChangelogUiState.Loading -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(34.dp))
                                    Text(
                                        text = stringResource(R.string.changelog_loading),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            is ChangelogUiState.Loaded -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    if (state.isFallback) {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = state.noticeMessage
                                                        ?: stringResource(R.string.changelog_fallback_notice),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                IconButton(
                                                    onClick = onRetry,
                                                    modifier = Modifier.testTag("changelog_retry_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Refresh,
                                                        contentDescription = stringResource(R.string.changelog_retry),
                                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        state.entries.forEachIndexed { idx, entry ->
                                            val entryShape = ExpressiveGroupShapes.forIndex(idx, state.entries.size)
                                            ChangelogEntryCard(entry = entry, shape = entryShape)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = {
                                val res = ExternalLinkOpener.openUrl(
                                    context = context,
                                    url = UpdateRepository.GITHUB_RELEASES_URL,
                                    preferredAppPackage = ExternalLinkOpener.GITHUB_PACKAGE
                                )
                                if (!res.launched) {
                                    onLinkOpenFailed(res.feedbackMessage ?: "No compatible app or browser found.")
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("changelog_github_button")
                        ) {
                            Icon(
                                imageVector = AppIcons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.changelog_view_github))
                        }

                        Button(
                            onClick = onPrimaryAction,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("changelog_primary_button")
                        ) {
                            Text(
                                text = if (isReleaseFlow) {
                                    stringResource(R.string.changelog_continue)
                                } else {
                                    stringResource(R.string.changelog_done)
                                }
                            )
                        }
                    }
                    }
                }
            }
        }
    }
}

@Composable
fun UpdateAvailableWhatsNewDialog(
    currentVersionName: String,
    release: ReleaseInfo,
    onUpdateNow: () -> Unit,
    onDismiss: () -> Unit,
    onLinkOpenFailed: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val reducedMotion = rememberReducedMotionEnabled()
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val cleanCurrent = currentVersionName.removePrefix("v").removePrefix("V")
    val cleanNext = release.versionName.ifBlank { release.tagName }.removePrefix("v").removePrefix("V")
    val versionBadge = if (cleanCurrent.isNotBlank() && cleanNext.isNotBlank() && cleanCurrent != cleanNext) {
        "v$cleanCurrent → v$cleanNext"
    } else {
        "v${cleanNext.ifBlank { cleanCurrent }}"
    }
    val dialogTitle = if (release.isPrerelease) {
        stringResource(R.string.update_popup_title_prerelease)
    } else {
        stringResource(R.string.update_popup_title_stable)
    }
    val fallbackNotes = stringResource(R.string.update_popup_notes_empty)
    val releaseEntry = remember(release, fallbackNotes) {
        ChangelogEntry(
            versionName = release.versionName.ifBlank { release.tagName },
            tagName = release.tagName,
            releaseName = release.releaseName.ifBlank { release.tagName },
            publishedAt = release.publishedAt,
            body = release.body.ifBlank { fallbackNotes },
            htmlUrl = release.htmlUrl
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AnimatedVisibility(
            visible = visible || reducedMotion,
            enter = if (reducedMotion) {
                fadeIn(tween(80))
            } else {
                fadeIn(tween(220)) + scaleIn(
                    initialScale = 0.9f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp)
                    .testTag("update_available_whats_new_dialog"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 0.dp,
                border = beszelCardBorder(0.9f)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        HeroDotMatrixBackdrop(
                            dotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            modifier = Modifier.matchParentSize()
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            MaterialShapeBadge(
                                polygon = BonnetMaterialShapes.Cookie9,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                size = 56.dp,
                                rotationDegrees = 18f
                            ) {
                                Icon(
                                    imageVector = AppIcons.Outlined.SystemUpdate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = dialogTitle,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StatusPill(text = versionBadge, tone = StatusTone.INFO)
                                    if (release.isPrerelease) {
                                        StatusPill(
                                            text = stringResource(R.string.update_popup_prerelease_badge),
                                            tone = StatusTone.WARNING
                                        )
                                    }
                                    val apkSize = release.apkSizeBytes ?: 0L
                                    if (apkSize > 0L) {
                                        StatusPill(
                                            text = FormatUtils.formatBytesBinary(apkSize),
                                            tone = StatusTone.NEUTRAL
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 24.dp, end = 24.dp, bottom = 22.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.update_popup_whats_new_label),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 100.dp, max = 320.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                            ) {
                                ChangelogEntryCard(
                                    entry = releaseEntry,
                                    shape = RoundedCornerShape(14.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        TextButton(
                            onClick = {
                                val res = ExternalLinkOpener.openUrl(
                                    context = context,
                                    url = release.htmlUrl.ifBlank { UpdateRepository.GITHUB_RELEASES_URL },
                                    preferredAppPackage = ExternalLinkOpener.GITHUB_PACKAGE
                                )
                                if (!res.launched) {
                                    onLinkOpenFailed(res.feedbackMessage ?: "No compatible app or browser found.")
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("update_popup_github_button")
                        ) {
                            Icon(
                                imageVector = AppIcons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.changelog_view_github))
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("update_popup_later_button")
                            ) {
                                Text(stringResource(R.string.update_popup_later))
                            }

                            Button(
                                onClick = onUpdateNow,
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("update_popup_confirm_button")
                            ) {
                                Text(stringResource(R.string.update_popup_update_now))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChangelogEntryCard(
    entry: ChangelogEntry,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(22.dp)
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = entry.releaseName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (entry.publishedAt.isNotBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = FormatUtils.formatIsoDate(entry.publishedAt),
                        style = MonoCaptionStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val parsedLines = remember(entry.body) { parseChangelogLines(entry.body) }
            parsedLines.forEach { line ->
                when (line) {
                    is ChangelogLine.Heading -> Text(
                        text = line.text,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    is ChangelogLine.Bullet -> Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 7.dp)
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Text(
                            text = line.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    is ChangelogLine.Paragraph -> Text(
                        text = line.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private sealed interface ChangelogLine {
    data class Heading(val text: String) : ChangelogLine
    data class Bullet(val text: String) : ChangelogLine
    data class Paragraph(val text: String) : ChangelogLine
}

private fun parseChangelogLines(raw: String): List<ChangelogLine> {
    val lines = mutableListOf<ChangelogLine>()
    for (original in raw.lines()) {
        val trimmed = original.trim()
        if (trimmed.isEmpty()) continue
        val cleanBold = trimmed.replace("**", "").replace("__", "")
        when {
            cleanBold.startsWith("#") -> {
                val heading = cleanBold.trimStart('#').trim()
                if (heading.isNotEmpty()) lines.add(ChangelogLine.Heading(heading))
            }
            cleanBold.startsWith("- ") || cleanBold.startsWith("* ") || cleanBold.startsWith("• ") -> {
                val bullet = cleanBold.drop(2).trim()
                if (bullet.isNotEmpty()) lines.add(ChangelogLine.Bullet(bullet))
            }
            else -> lines.add(ChangelogLine.Paragraph(cleanBold))
        }
    }
    return lines
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UpiSupportDialog(
    isReleaseFlow: Boolean,
    onDismiss: () -> Unit,
    onCopiedUpiId: () -> Unit = {},
    onFeedback: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val reducedMotion = rememberReducedMotionEnabled()
    var visible by remember { mutableStateOf(false) }
    var selectedPreset by rememberSaveable { mutableStateOf<Int?>(null) }
    var customSelected by rememberSaveable { mutableStateOf(false) }
    var customAmountText by rememberSaveable { mutableStateOf("") }
    var justCopied by remember { mutableStateOf(false) }
    var inlineFeedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { visible = true }
    LaunchedEffect(justCopied) {
        if (justCopied) {
            delay(1800)
            justCopied = false
        }
    }

    val effectiveAmount = remember(selectedPreset, customSelected, customAmountText) {
        if (customSelected) UpiSupportHelper.parseCustomAmount(customAmountText) else selectedPreset
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AnimatedVisibility(
            visible = visible || reducedMotion,
            enter = if (reducedMotion) {
                fadeIn(tween(80))
            } else {
                fadeIn(tween(220)) + scaleIn(
                    initialScale = 0.9f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .testTag("upi_support_dialog"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 0.dp,
                border = beszelCardBorder(0.9f)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    HeroDotMatrixBackdrop(
                        dotColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(126.dp)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        MaterialShapeBadge(
                            polygon = BonnetMaterialShapes.Clover4,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            size = 50.dp,
                            rotationDegrees = 20f
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.support_title),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        StatusPill(
                            text = stringResource(R.string.support_subtitle),
                            tone = StatusTone.INFO
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.support_message),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Scalloped Material You halo behind the light un-inverted QR card for reliable scanning
                        Box(contentAlignment = Alignment.Center) {
                            MaterialShapeBadge(
                                polygon = BonnetMaterialShapes.SoftBurst,
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                size = 198.dp
                            ) {}
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFF6F2EC),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.size(172.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.upi_qr_neverleftdevs),
                                    contentDescription = stringResource(R.string.support_qr_cd),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .testTag("upi_qr_image")
                                )
                            }
                        }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.support_scan_qr_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Copyable UPI ID row
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "UPI ID",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = UpiSupportHelper.UPI_ID,
                                    style = MonoValueStyle,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            val copiedUpiMessage = stringResource(R.string.support_copied_upi)
                            IconButton(
                                onClick = {
                                    ClipboardUtils.copyText(context, "UPI ID", UpiSupportHelper.UPI_ID)
                                    justCopied = true
                                    inlineFeedback = copiedUpiMessage
                                    onCopiedUpiId()
                                },
                                modifier = Modifier.testTag("upi_copy_button")
                            ) {
                                Icon(
                                    imageVector = if (justCopied) Icons.Rounded.Check else AppIcons.Rounded.ContentCopy,
                                    contentDescription = stringResource(R.string.support_copy_upi),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = stringResource(R.string.support_amount_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Start)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        UpiSupportHelper.PRESET_AMOUNTS_INR.forEach { amount ->
                            val selected = !customSelected && selectedPreset == amount
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    customSelected = false
                                    selectedPreset = if (selected) null else amount
                                },
                                label = { Text("₹$amount") },
                                shape = RoundedCornerShape(999.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("upi_amount_chip_$amount")
                            )
                        }
                        FilterChip(
                            selected = customSelected,
                            onClick = {
                                customSelected = !customSelected
                                if (customSelected) selectedPreset = null
                            },
                            label = { Text(stringResource(R.string.support_amount_custom)) },
                            shape = RoundedCornerShape(999.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("upi_amount_chip_custom")
                        )
                    }

                    AnimatedVisibility(
                        visible = customSelected,
                        enter = fadeIn(tween(150)) + expandVertically(),
                        exit = fadeOut(tween(120)) + shrinkVertically()
                    ) {
                        OutlinedTextField(
                            value = customAmountText,
                            onValueChange = { input ->
                                customAmountText = input.filter { it.isDigit() }.take(6)
                            },
                            label = { Text(stringResource(R.string.support_amount_custom_hint)) },
                            prefix = { Text("₹") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .testTag("upi_custom_amount_input")
                        )
                    }

                    AnimatedVisibility(visible = inlineFeedback != null) {
                        inlineFeedback?.let { message ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp)
                                    .testTag("upi_feedback_banner")
                            ) {
                                Text(
                                    text = message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            val result = UpiSupportHelper.launchUpiApp(
                                context = context,
                                amountInr = effectiveAmount
                            )
                            if (!result.launched) {
                                val msg = result.feedbackMessage
                                    ?: "No UPI app found. Copy ${UpiSupportHelper.UPI_ID} or scan the QR code."
                                inlineFeedback = msg
                                onFeedback(msg)
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("upi_open_app_button")
                    ) {
                        Icon(
                            imageVector = AppIcons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (effectiveAmount != null) {
                                stringResource(R.string.support_open_upi_amount, effectiveAmount)
                            } else {
                                stringResource(R.string.support_open_upi)
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("upi_dismiss_button")
                    ) {
                        Text(
                            text = if (isReleaseFlow) {
                                stringResource(R.string.support_maybe_later)
                            } else {
                                stringResource(R.string.support_close)
                            }
                        )
                    }
                    }
                }
            }
        }
    }
}
