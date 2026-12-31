package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.StatusTone
import com.example.model.ThemeMode
import com.example.model.UpdateChannel
import com.example.ui.components.BonnetMaterialShapes
import com.example.ui.components.ExpressiveHeroBloomBackdrop
import com.example.ui.components.MaterialShapeBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.amoledCardBorder
import com.example.ui.theme.AppIcons
import com.example.ui.theme.BackgroundAmoled
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.DeviceInfoMotion
import com.example.ui.theme.LocalIsAmoledTheme
import com.example.ui.theme.PrimaryDark
import com.example.ui.theme.PrimaryLight
import com.example.ui.theme.SurfaceContainerHighDark
import com.example.ui.theme.SurfaceContainerHighLight
import com.example.ui.theme.rememberReducedMotionEnabled
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Corner shapes for Material 3 Expressive grouped inset cards.
 */
internal object SettingsGroupShapes {
    val Single = RoundedCornerShape(26.dp)
    val Top = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomStart = 7.dp, bottomEnd = 7.dp)
    val Middle = RoundedCornerShape(7.dp)
    val Bottom = RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp, bottomStart = 26.dp, bottomEnd = 26.dp)
}

@Composable
internal fun SettingsSectionLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.1.sp),
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp)
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun SettingsIdentityBanner(
    versionName: String,
    versionCode: Long,
    updateChannel: UpdateChannel,
    hasUpdateBadge: Boolean,
    isShizukuConnected: Boolean,
    onOpenUpdates: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isAmoled = LocalIsAmoledTheme.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val baseColor = if (isAmoled) {
        MaterialTheme.colorScheme.surfaceContainerLow
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    }

    val resources = LocalResources.current
    val appIconBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = resources,
        key2 = R.drawable.ic_deviceinfo_mark_1796660230747
    ) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val res = resources
                val resId = R.drawable.ic_deviceinfo_mark_1796660230747
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeResource(res, resId, bounds)
                var sampleSize = 1
                val targetPx = 192
                while (bounds.outWidth / (sampleSize * 2) >= targetPx &&
                    bounds.outHeight / (sampleSize * 2) >= targetPx
                ) {
                    sampleSize *= 2
                }
                BitmapFactory.decodeResource(
                    res,
                    resId,
                    BitmapFactory.Options().apply { inSampleSize = sampleSize }
                )?.asImageBitmap()
            }.getOrNull()
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClick = onOpenUpdates),
        shape = RoundedCornerShape(28.dp),
        color = baseColor,
        border = if (isAmoled) {
            BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
        } else {
            BorderStroke(0.75.dp, primary.copy(alpha = 0.16f))
        }
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            ExpressiveHeroBloomBackdrop(
                primaryBloomColor = primary,
                secondaryBloomColor = MaterialTheme.colorScheme.tertiary,
                dotColor = primary.copy(alpha = if (isAmoled) 0.16f else 0.14f),
                modifier = Modifier.matchParentSize()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                MaterialShapeBadge(
                    polygon = BonnetMaterialShapes.Cookie9,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f),
                    size = 62.dp,
                    rotationDegrees = 10f
                ) {
                    val icon = appIconBitmap
                    if (icon != null) {
                        Image(
                            bitmap = icon,
                            contentDescription = stringResource(R.string.app_name),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                imageVector = AppIcons.Outlined.Tune,
                                contentDescription = stringResource(R.string.app_name),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = if (isAmoled) 0.9f else 0.72f),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "v$versionName ($versionCode)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                maxLines = 1
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (hasUpdateBadge) {
                            StatusPill(
                                text = stringResource(R.string.settings_status_update_ready),
                                tone = StatusTone.POSITIVE
                            )
                        } else {
                            StatusPill(
                                text = if (updateChannel == UpdateChannel.PRERELEASE) {
                                    stringResource(R.string.settings_update_channel_prerelease)
                                } else {
                                    stringResource(R.string.settings_update_channel_stable)
                                },
                                tone = if (updateChannel == UpdateChannel.PRERELEASE) {
                                    StatusTone.WARNING
                                } else {
                                    StatusTone.INFO
                                },
                                icon = AppIcons.Outlined.SystemUpdate
                            )
                        }
                        StatusPill(
                            text = if (isShizukuConnected) {
                                stringResource(R.string.settings_status_shizuku_ready)
                            } else {
                                stringResource(R.string.settings_status_shizuku_off)
                            },
                            tone = if (isShizukuConnected) StatusTone.POSITIVE else StatusTone.NEUTRAL,
                            icon = null
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SettingsIconBadge(
    icon: ImageVector,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    iconTint: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    shape: Shape = RoundedCornerShape(14.dp),
    modifier: Modifier = Modifier
) {
    Surface(
        shape = shape,
        color = containerColor,
        modifier = modifier.size(42.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
internal fun SettingsGroupedActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    shape: Shape,
    onClick: () -> Unit,
    testTag: String,
    iconContainerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    iconTint: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    iconBadgeShape: Shape = RoundedCornerShape(14.dp),
    badgeText: String? = null,
    showProgress: Boolean = false
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = amoledCardBorder(0.65f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SettingsIconBadge(
                icon = icon,
                containerColor = iconContainerColor,
                iconTint = iconTint,
                shape = iconBadgeShape
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AnimatedVisibility(
                visible = badgeText != null,
                enter = fadeIn(tween(DeviceInfoMotion.DURATION_FAST_MS)),
                exit = fadeOut(tween(DeviceInfoMotion.DURATION_FAST_MS))
            ) {
                badgeText?.let { badge ->
                    StatusPill(text = badge, tone = StatusTone.POSITIVE)
                }
            }
            if (showProgress) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = AppIcons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
internal fun SettingsGroupedSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    shape: Shape,
    switchTestTag: String,
    enabled: Boolean = true,
    iconContainerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    iconTint: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    iconBadgeShape: Shape = RoundedCornerShape(14.dp),
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange
            ),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = amoledCardBorder(0.65f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SettingsIconBadge(
                icon = icon,
                containerColor = if (enabled) iconContainerColor else MaterialTheme.colorScheme.surfaceContainerHigh,
                iconTint = if (enabled) iconTint else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                shape = iconBadgeShape
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (enabled) subtitleColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                modifier = Modifier.testTag(switchTestTag)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SettingsQuickActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    containerColor: Color,
    contentColor: Color,
    iconBadgeShape: Shape = RoundedCornerShape(14.dp),
    isBusy: Boolean = false,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (isPressed && !isBusy) 14.dp else 26.dp,
        animationSpec = if (reducedMotion) snap() else MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "quick_action_corner"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !isBusy && !reducedMotion) 0.97f else 1f,
        animationSpec = if (reducedMotion) snap() else MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "quick_action_scale"
    )
    val tileShape = RoundedCornerShape(corner)
    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(tileShape)
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                enabled = !isBusy,
                onClick = onClick
            )
            .testTag(testTag),
        shape = tileShape,
        color = containerColor,
        border = amoledCardBorder(0.65f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = iconBadgeShape,
                    color = contentColor.copy(alpha = 0.16f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = contentColor
                            )
                        } else {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.55f),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = AppIcons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = contentColor.copy(alpha = 0.78f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun ThemePreviewGrid(
    options: List<Pair<ThemeMode, String>>,
    selectedMode: ThemeMode,
    onSelectTheme: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val useSingleRow = maxWidth >= 560.dp && fontScale <= 1.25f
        if (useSingleRow) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                options.forEach { (mode, label) ->
                    ThemePreviewCard(
                        mode = mode,
                        label = label,
                        selected = selectedMode == mode,
                        onClick = { onSelectTheme(mode) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            val rows = options.chunked(2)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rows.forEach { rowOptions ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowOptions.forEach { (mode, label) ->
                            ThemePreviewCard(
                                mode = mode,
                                label = label,
                                selected = selectedMode == mode,
                                onClick = { onSelectTheme(mode) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewCard(
    mode: ThemeMode,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        },
        animationSpec = tween(DeviceInfoMotion.DURATION_FAST_MS),
        label = "themeBorderColor"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 2.dp else 0.75.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "themeBorderWidth"
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = tween(DeviceInfoMotion.DURATION_FAST_MS),
        label = "themeContainerColor"
    )

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .minimumInteractiveComponentSize()
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick
            )
            .testTag("theme_option_${mode.name.lowercase()}"),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(borderWidth, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ThemeMiniWindowPreview(mode = mode)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (selected) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeMiniWindowPreview(mode: ThemeMode) {
    val outline = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    Surface(
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.75.dp, outline),
        color = when (mode) {
            ThemeMode.SYSTEM -> BackgroundLight
            ThemeMode.LIGHT -> BackgroundLight
            ThemeMode.DARK -> BackgroundDark
            ThemeMode.AMOLED -> BackgroundAmoled
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
    ) {
        if (mode == ThemeMode.SYSTEM) {
            Row(modifier = Modifier.fillMaxSize()) {
                MiniPreviewHalf(
                    bg = BackgroundLight,
                    card = SurfaceContainerHighLight,
                    accent = PrimaryLight,
                    bar = Color(0xFF93A3A8),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                MiniPreviewHalf(
                    bg = BackgroundDark,
                    card = SurfaceContainerHighDark,
                    accent = PrimaryDark,
                    bar = Color(0xFF51636A),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        } else {
            val (bg, card, accent, bar) = when (mode) {
                ThemeMode.LIGHT -> Quad(BackgroundLight, SurfaceContainerHighLight, PrimaryLight, Color(0xFF93A3A8))
                ThemeMode.DARK -> Quad(BackgroundDark, SurfaceContainerHighDark, PrimaryDark, Color(0xFF51636A))
                else -> Quad(BackgroundAmoled, Color(0xFF101518), PrimaryDark, Color(0xFF4F5D64))
            }
            Canvas(modifier = Modifier.fillMaxSize().background(bg)) {
                val pad = size.width * 0.08f
                val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                // Top accent pill
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(pad, pad * 0.9f),
                    size = Size(size.width * 0.34f, size.height * 0.14f),
                    cornerRadius = corner
                )
                // Mini card 1
                drawRoundRect(
                    color = card,
                    topLeft = Offset(pad, size.height * 0.34f),
                    size = Size(size.width - pad * 2, size.height * 0.24f),
                    cornerRadius = corner
                )
                // Mini card 2
                drawRoundRect(
                    color = card,
                    topLeft = Offset(pad, size.height * 0.66f),
                    size = Size((size.width - pad * 2) * 0.62f, size.height * 0.20f),
                    cornerRadius = corner
                )
                // Subtle dot on card 1
                drawCircle(
                    color = bar,
                    radius = size.height * 0.055f,
                    center = Offset(size.width - pad * 1.9f, size.height * 0.46f)
                )
            }
        }
    }
}

private data class Quad(val a: Color, val b: Color, val c: Color, val d: Color)

@Composable
private fun MiniPreviewHalf(
    bg: Color,
    card: Color,
    accent: Color,
    bar: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.background(bg)) {
        val pad = size.width * 0.14f
        val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        drawRoundRect(
            color = accent,
            topLeft = Offset(pad, size.height * 0.15f),
            size = Size(size.width * 0.55f, size.height * 0.14f),
            cornerRadius = corner
        )
        drawRoundRect(
            color = card,
            topLeft = Offset(pad, size.height * 0.36f),
            size = Size(size.width - pad * 1.5f, size.height * 0.24f),
            cornerRadius = corner
        )
        drawRoundRect(
            color = bar.copy(alpha = 0.55f),
            topLeft = Offset(pad, size.height * 0.68f),
            size = Size(size.width * 0.68f, size.height * 0.16f),
            cornerRadius = corner
        )
    }
}

@Composable
internal fun ThemeModeSummaryStrip(themeMode: ThemeMode) {
    val description = when (themeMode) {
        ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_preview_system_desc)
        ThemeMode.LIGHT -> stringResource(R.string.settings_theme_preview_light_desc)
        ThemeMode.DARK -> stringResource(R.string.settings_theme_preview_dark_desc)
        ThemeMode.AMOLED -> stringResource(R.string.settings_theme_preview_amoled_desc)
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        AnimatedContent(
            targetState = description,
            transitionSpec = {
                fadeIn(tween(DeviceInfoMotion.DURATION_FAST_MS)) togetherWith
                    fadeOut(tween(DeviceInfoMotion.DURATION_FAST_MS))
            },
            label = "themeSummaryTransition"
        ) { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
internal fun SettingsSocialLinksBar(
    onOpenGitHub: () -> Unit,
    onOpenInstagram: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 6.dp)
            .testTag("settings_social_links"),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsSocialPillButton(
            iconRes = R.drawable.ic_brand_github,
            label = stringResource(R.string.social_github),
            contentDescription = stringResource(R.string.cd_social_github),
            onClick = onOpenGitHub,
            testTag = "settings_social_github"
        )
        SettingsSocialPillButton(
            iconRes = R.drawable.ic_brand_instagram,
            label = stringResource(R.string.social_instagram),
            contentDescription = stringResource(R.string.cd_social_instagram),
            onClick = onOpenInstagram,
            testTag = "settings_social_instagram"
        )
    }
}

@Composable
private fun SettingsSocialPillButton(
    iconRes: Int,
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .clip(CircleShape)
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
