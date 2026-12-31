@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.RoundedPolygon
import com.example.BuildConfig
import com.example.R
import com.example.model.RootStatusInfo
import com.example.model.ShizukuConnectionState
import com.example.model.ShizukuStatusInfo
import com.example.model.StatusTone
import com.example.model.ThemeMode
import com.example.ui.components.BonnetMaterialShapes
import com.example.ui.components.ExpressiveHeroBloomBackdrop
import com.example.ui.components.MaterialShapeBadge
import com.example.ui.components.NoticeBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.amoledCardBorder
import com.example.ui.theme.BackgroundAmoled
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.DeviceInfoMotion
import com.example.ui.theme.ExpressiveGroupShapes
import com.example.ui.theme.LocalIsAmoledTheme
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.PrimaryDark
import com.example.ui.theme.PrimaryLight
import com.example.ui.theme.rememberReducedMotionEnabled
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import com.example.ui.theme.AppIcons
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.shape.CircleShape

private const val WELCOME_PAGE_COUNT = 5

@Immutable
data class WelcomePermissionsState(
    val shizuku: ShizukuStatusInfo? = null,
    val root: RootStatusInfo? = null,
    val isVerifyingRoot: Boolean = false,
    val hasNotificationPermission: Boolean = false,
    val canInstallPackages: Boolean = false
)

@Composable
fun WelcomeScreen(
    themeMode: ThemeMode,
    dynamicColor: Boolean,
    onSelectTheme: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onFinish: () -> Unit,
    isReplay: Boolean = false,
    versionName: String = BuildConfig.VERSION_NAME,
    permissionsState: WelcomePermissionsState = WelcomePermissionsState(),
    onRequestShizukuPermission: () -> Unit = {},
    onReconnectShizuku: () -> Unit = {},
    onOpenShizukuApp: (String) -> Unit = {},
    onVerifyRootAccess: () -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    onRequestInstallPermission: () -> Unit = {},
    permissionFeedbackMessage: String? = null,
    onDismissPermissionFeedback: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(pageCount = { WELCOME_PAGE_COUNT })
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotionEnabled()
    val isAmoled = LocalIsAmoledTheme.current
    val scheme = MaterialTheme.colorScheme

    val primaryGlow = scheme.primary
    val secondaryGlow = scheme.secondary
    val backgroundColor = scheme.background

    BackHandler(enabled = pagerState.currentPage > 0) {
        scope.launch {
            val target = (pagerState.currentPage - 1).coerceAtLeast(0)
            if (reducedMotion) pagerState.scrollToPage(target) else pagerState.animateScrollToPage(target)
        }
    }

    val isLastPage = pagerState.currentPage == WELCOME_PAGE_COUNT - 1

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("welcome_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        ExpressiveHeroBloomBackdrop(
            primaryBloomColor = primaryGlow,
            secondaryBloomColor = if (isAmoled) primaryGlow else scheme.tertiary,
            dotColor = scheme.onBackground.copy(alpha = if (isAmoled) 0.055f else 0.065f),
            modifier = Modifier.fillMaxSize()
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Top Brand & Skip Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = scheme.surfaceContainerHigh,
                    border = amoledCardBorder(0.75f),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WelcomeMiniIconMark(modifier = Modifier.size(20.dp))
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = scheme.primaryContainer
                        ) {
                            Text(
                                text = stringResource(R.string.welcome_badge_version, versionName),
                                style = MonoCaptionStyle.copy(fontSize = 11.sp),
                                color = scheme.onPrimaryContainer,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                AnimatedVisibility(
                    visible = !isLastPage || isReplay,
                    enter = fadeIn(tween(if (reducedMotion) 0 else DeviceInfoMotion.DURATION_FAST_MS)),
                    exit = fadeOut(tween(if (reducedMotion) 0 else DeviceInfoMotion.DURATION_FAST_MS))
                ) {
                    TextButton(
                        onClick = onFinish,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("welcome_skip_button")
                    ) {
                        Text(
                            text = stringResource(R.string.welcome_skip),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Main Pager Content
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("welcome_pager")
            ) { page ->
                when (page) {
                    0 -> WelcomeDiagnosticsPage(reducedMotion = reducedMotion)
                    1 -> WelcomePowerToolsPage()
                    2 -> WelcomeAtlasAiPage()
                    3 -> WelcomePermissionsPage(
                        permissionsState = permissionsState,
                        onRequestShizukuPermission = onRequestShizukuPermission,
                        onReconnectShizuku = onReconnectShizuku,
                        onOpenShizukuApp = onOpenShizukuApp,
                        onVerifyRootAccess = onVerifyRootAccess,
                        onRequestNotificationPermission = onRequestNotificationPermission,
                        onRequestInstallPermission = onRequestInstallPermission,
                        feedbackMessage = permissionFeedbackMessage,
                        onDismissFeedback = onDismissPermissionFeedback
                    )
                    else -> WelcomeThemeAndPrivacyPage(
                        themeMode = themeMode,
                        dynamicColor = dynamicColor,
                        onSelectTheme = onSelectTheme,
                        onToggleDynamicColor = onToggleDynamicColor
                    )
                }
            }

            // Bottom Indicators & Primary Action Bar (stacked so Next/Get Started is never pushed off-screen)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    repeat(WELCOME_PAGE_COUNT) { index ->
                        val selected = pagerState.currentPage == index
                        val dotWidth by animateDpAsState(
                            targetValue = if (selected) 24.dp else 8.dp,
                            animationSpec = if (reducedMotion) tween(0) else DeviceInfoMotion.snappySpring(),
                            label = "welcome_indicator_width_$index"
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (selected) scheme.primary else scheme.outlineVariant,
                            animationSpec = tween(if (reducedMotion) 0 else DeviceInfoMotion.DURATION_FAST_MS),
                            label = "welcome_indicator_color_$index"
                        )
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    scope.launch {
                                        if (reducedMotion) {
                                            pagerState.scrollToPage(index)
                                        } else {
                                            pagerState.animateScrollToPage(index)
                                        }
                                    }
                                }
                                .padding(horizontal = 4.dp, vertical = 12.dp)
                                .testTag("welcome_page_indicator_$index"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(dotWidth)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(dotColor)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (pagerState.currentPage > 0) {
                        FilledTonalIconButton(
                            onClick = {
                                scope.launch {
                                    val prev = (pagerState.currentPage - 1).coerceAtLeast(0)
                                    if (reducedMotion) {
                                        pagerState.scrollToPage(prev)
                                    } else {
                                        pagerState.animateScrollToPage(prev)
                                    }
                                }
                            },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = scheme.surfaceContainerHigh,
                                contentColor = scheme.onSurface
                            ),
                            modifier = Modifier.testTag("welcome_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.welcome_back)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }

                    Button(
                        onClick = {
                            if (isLastPage) {
                                onFinish()
                            } else {
                                scope.launch {
                                    val next = (pagerState.currentPage + 1).coerceAtMost(WELCOME_PAGE_COUNT - 1)
                                    if (reducedMotion) {
                                        pagerState.scrollToPage(next)
                                    } else {
                                        pagerState.animateScrollToPage(next)
                                    }
                                }
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = scheme.primary,
                            contentColor = scheme.onPrimary
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag(if (isLastPage) "welcome_get_started_button" else "welcome_next_button")
                    ) {
                        Text(
                            text = when {
                                isLastPage && isReplay -> stringResource(R.string.welcome_done)
                                isLastPage -> stringResource(R.string.welcome_get_started)
                                else -> stringResource(R.string.welcome_next)
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = if (isLastPage) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WelcomeDiagnosticsPage(
    reducedMotion: Boolean
) {
    val scheme = MaterialTheme.colorScheme
    val entryAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            entryAlpha.animateTo(1f, tween(DeviceInfoMotion.DURATION_MEDIUM_MS, easing = DeviceInfoMotion.EmphasizedDecelerate))
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = entryAlpha.value }
    ) {
        val compactHeight = maxHeight < 640.dp
        val heroSize = if (compactHeight) 144.dp else 184.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(vertical = if (compactHeight) 8.dp else 16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = if (compactHeight) 6.dp else 14.dp),
                contentAlignment = Alignment.Center
            ) {
                WelcomeTelemetryHeroGraphic(
                    reducedMotion = reducedMotion,
                    modifier = Modifier.size(heroSize)
                )
            }

            Spacer(modifier = Modifier.height(if (compactHeight) 12.dp else 20.dp))

            Text(
                text = stringResource(R.string.welcome_page1_eyebrow),
                style = MaterialTheme.typography.labelMedium.copy(
                    letterSpacing = 1.4.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = scheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.welcome_page1_title),
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = scheme.onBackground
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.welcome_page1_body),
                style = MaterialTheme.typography.bodyLarge,
                color = scheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(20.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WelcomeCapabilityChip(
                    icon = AppIcons.Outlined.Memory,
                    label = stringResource(R.string.welcome_page1_pill_telemetry),
                    containerColor = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer
                )
                WelcomeCapabilityChip(
                    icon = AppIcons.Outlined.Sensors,
                    label = stringResource(R.string.welcome_page1_pill_sensors),
                    containerColor = scheme.secondaryContainer,
                    contentColor = scheme.onSecondaryContainer
                )
                WelcomeCapabilityChip(
                    icon = AppIcons.Outlined.PictureAsPdf,
                    label = stringResource(R.string.welcome_page1_pill_pdf),
                    containerColor = scheme.tertiaryContainer,
                    contentColor = scheme.onTertiaryContainer
                )
            }
        }
    }
}

@Composable
private fun WelcomePowerToolsPage() {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MaterialShapeBadge(
                polygon = BonnetMaterialShapes.Clover4,
                containerColor = scheme.secondaryContainer,
                size = 54.dp,
                rotationDegrees = 18f
            ) {
                Icon(
                    imageVector = AppIcons.Outlined.AdminPanelSettings,
                    contentDescription = null,
                    tint = scheme.onSecondaryContainer,
                    modifier = Modifier.size(26.dp)
                )
            }
            MaterialShapeBadge(
                polygon = BonnetMaterialShapes.Cookie9,
                containerColor = scheme.tertiaryContainer,
                size = 42.dp,
                rotationDegrees = 10f
            ) {
                Icon(
                    imageVector = AppIcons.Outlined.Apps,
                    contentDescription = null,
                    tint = scheme.onTertiaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.welcome_page2_eyebrow),
            style = MaterialTheme.typography.labelMedium.copy(
                letterSpacing = 1.4.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = scheme.secondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.welcome_page2_title),
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
            color = scheme.onBackground
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.welcome_page2_body),
            style = MaterialTheme.typography.bodyLarge,
            color = scheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(20.dp))

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            WelcomeFeatureCard(
                icon = AppIcons.Outlined.AdminPanelSettings,
                title = stringResource(R.string.welcome_page2_feat1_title),
                description = stringResource(R.string.welcome_page2_feat1_desc),
                containerColor = scheme.primaryContainer,
                onContainerColor = scheme.onPrimaryContainer,
                badgePolygon = BonnetMaterialShapes.Cookie9,
                cardShape = ExpressiveGroupShapes.Top
            )
            WelcomeFeatureCard(
                icon = AppIcons.Outlined.Apps,
                title = stringResource(R.string.welcome_page2_feat2_title),
                description = stringResource(R.string.welcome_page2_feat2_desc),
                containerColor = scheme.secondaryContainer,
                onContainerColor = scheme.onSecondaryContainer,
                badgePolygon = BonnetMaterialShapes.Clover4,
                cardShape = ExpressiveGroupShapes.Middle
            )
            WelcomeFeatureCard(
                icon = AppIcons.Outlined.DashboardCustomize,
                title = stringResource(R.string.welcome_page2_feat3_title),
                description = stringResource(R.string.welcome_page2_feat3_desc),
                containerColor = scheme.tertiaryContainer,
                onContainerColor = scheme.onTertiaryContainer,
                badgePolygon = BonnetMaterialShapes.SoftBurst,
                cardShape = ExpressiveGroupShapes.Bottom
            )
        }
    }
}

@Composable
private fun WelcomeAtlasAiPage() {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.Center
    ) {
        MaterialShapeBadge(
            polygon = BonnetMaterialShapes.SoftBurst,
            containerColor = scheme.primaryContainer,
            size = 58.dp,
            rotationDegrees = 10f
        ) {
            Icon(
                imageVector = AppIcons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = scheme.onPrimaryContainer,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.welcome_page3_eyebrow),
            style = MaterialTheme.typography.labelMedium.copy(
                letterSpacing = 1.4.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = scheme.primary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.welcome_page3_title),
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
            color = scheme.onBackground
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.welcome_page3_body),
            style = MaterialTheme.typography.bodyLarge,
            color = scheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(20.dp))

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            WelcomeFeatureCard(
                icon = AppIcons.Outlined.Key,
                title = stringResource(R.string.welcome_page3_feat1_title),
                description = stringResource(R.string.welcome_page3_feat1_desc),
                containerColor = scheme.primaryContainer,
                onContainerColor = scheme.onPrimaryContainer,
                badgePolygon = BonnetMaterialShapes.Diamond,
                cardShape = ExpressiveGroupShapes.Top
            )
            WelcomeFeatureCard(
                icon = AppIcons.Outlined.Memory,
                title = stringResource(R.string.welcome_page3_feat2_title),
                description = stringResource(R.string.welcome_page3_feat2_desc),
                containerColor = scheme.secondaryContainer,
                onContainerColor = scheme.onSecondaryContainer,
                badgePolygon = BonnetMaterialShapes.Arch,
                cardShape = ExpressiveGroupShapes.Middle
            )
            WelcomeFeatureCard(
                icon = AppIcons.Outlined.AutoAwesome,
                title = stringResource(R.string.welcome_page3_feat3_title),
                description = stringResource(R.string.welcome_page3_feat3_desc),
                containerColor = scheme.tertiaryContainer,
                onContainerColor = scheme.onTertiaryContainer,
                badgePolygon = BonnetMaterialShapes.Cookie7,
                cardShape = ExpressiveGroupShapes.Bottom
            )
        }
    }
}

@Composable
private fun WelcomePermissionsPage(
    permissionsState: WelcomePermissionsState,
    onRequestShizukuPermission: () -> Unit,
    onReconnectShizuku: () -> Unit,
    onOpenShizukuApp: (String) -> Unit,
    onVerifyRootAccess: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestInstallPermission: () -> Unit,
    feedbackMessage: String?,
    onDismissFeedback: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var showRootConfirmDialog by rememberSaveable { mutableStateOf(false) }

    if (showRootConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showRootConfirmDialog = false },
            icon = { Icon(AppIcons.Outlined.AdminPanelSettings, contentDescription = null) },
            title = { Text("Verify Root Access?") },
            text = {
                Text(
                    "Bonnet will run a single read-only command ('su -c id') to confirm whether superuser (uid=0) access is granted. Your root manager may display a prompt. No system files are modified."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRootConfirmDialog = false
                        onVerifyRootAccess()
                    },
                    modifier = Modifier.testTag("welcome_confirm_verify_root_button")
                ) {
                    Text("Run Check")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRootConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 10.dp)
            .testTag("welcome_permissions_page"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.welcome_perm_eyebrow),
            style = MaterialTheme.typography.labelMedium.copy(
                letterSpacing = 1.4.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = scheme.primary
        )
        Text(
            text = stringResource(R.string.welcome_perm_title),
            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
            color = scheme.onBackground
        )
        Text(
            text = stringResource(R.string.welcome_perm_body),
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant
        )

        if (!feedbackMessage.isNullOrBlank()) {
            NoticeBanner(
                text = feedbackMessage,
                tone = StatusTone.INFO,
                icon = Icons.Outlined.Info,
                modifier = Modifier
                    .clickable(onClick = onDismissFeedback)
                    .testTag("welcome_permission_feedback_banner")
            )
        }

        // 1. Shizuku / Sui
        val shizuku = permissionsState.shizuku
        val shizukuImplLabel = shizuku?.implementationName?.takeIf { it.isNotBlank() }
        val (shizukuBadgeText, shizukuTone) = when (shizuku?.state) {
            ShizukuConnectionState.CONNECTED -> {
                val label = if (shizukuImplLabel.equals("Sui", ignoreCase = true)) {
                    "Sui Connected"
                } else {
                    "Connected"
                }
                label to StatusTone.POSITIVE
            }
            ShizukuConnectionState.PERMISSION_REQUIRED -> "Permission Needed" to StatusTone.WARNING
            ShizukuConnectionState.CONNECTING -> "Connecting…" to StatusTone.INFO
            ShizukuConnectionState.NOT_RUNNING -> "Stopped" to StatusTone.WARNING
            ShizukuConnectionState.CONNECTION_FAILED -> "Unavailable" to StatusTone.WARNING
            ShizukuConnectionState.NOT_INSTALLED, null -> "Optional" to StatusTone.NEUTRAL
        }

        val shizukuActions: (@Composable () -> Unit)? = when (shizuku?.state) {
            ShizukuConnectionState.PERMISSION_REQUIRED -> {
                {
                    Button(
                        onClick = onRequestShizukuPermission,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("welcome_perm_shizuku_button")
                    ) {
                        Text(stringResource(R.string.welcome_perm_authorize))
                    }
                    shizuku.managerPackageName?.let { pkg ->
                        OutlinedButton(
                            onClick = { onOpenShizukuApp(pkg) },
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("welcome_perm_shizuku_open_button")
                        ) {
                            Text(stringResource(R.string.welcome_perm_open_app))
                        }
                    }
                }
            }
            ShizukuConnectionState.NOT_RUNNING,
            ShizukuConnectionState.CONNECTION_FAILED,
            ShizukuConnectionState.NOT_INSTALLED,
            null -> {
                {
                    FilledTonalButton(
                        onClick = onReconnectShizuku,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("welcome_perm_shizuku_button")
                    ) {
                        Text(stringResource(R.string.welcome_perm_reconnect))
                    }
                    shizuku?.managerPackageName?.let { pkg ->
                        OutlinedButton(
                            onClick = { onOpenShizukuApp(pkg) },
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("welcome_perm_shizuku_open_button")
                        ) {
                            Text(stringResource(R.string.welcome_perm_open_app))
                        }
                    }
                }
            }
            ShizukuConnectionState.CONNECTED,
            ShizukuConnectionState.CONNECTING -> null
        }

        WelcomePermissionCard(
            icon = AppIcons.Outlined.Terminal,
            title = stringResource(R.string.welcome_perm_shizuku_title),
            description = stringResource(R.string.welcome_perm_shizuku_desc),
            statusText = shizukuBadgeText,
            statusTone = shizukuTone,
            containerColor = scheme.primaryContainer,
            onContainerColor = scheme.onPrimaryContainer,
            modifier = Modifier.testTag("welcome_perm_shizuku_card"),
            actions = shizukuActions
        )

        // 2. Root Access (su)
        val root = permissionsState.root
        val hasRootHints = root != null && (
            root.suBinaryFound ||
                root.installedManagers.isNotEmpty() ||
                (root.detectedRootManager != "Not Detected" && root.detectedRootManager != "None")
            )
        val (rootBadgeText, rootTone) = when {
            root?.rootAccessVerified == true -> "Verified" to StatusTone.POSITIVE
            hasRootHints -> {
                val mgr = root.detectedRootManager
                    .takeIf { it != "Not Detected" && it != "None" && it.isNotBlank() }
                    ?: "su"
                "$mgr Detected" to StatusTone.WARNING
            }
            else -> "Not Detected" to StatusTone.NEUTRAL
        }

        val rootActions: (@Composable () -> Unit)? = if (root?.rootAccessVerified != true) {
            {
                FilledTonalButton(
                    onClick = { showRootConfirmDialog = true },
                    enabled = !permissionsState.isVerifyingRoot,
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("welcome_perm_root_button")
                ) {
                    if (permissionsState.isVerifyingRoot) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.welcome_perm_verifying))
                    } else {
                        Text(stringResource(R.string.welcome_perm_verify))
                    }
                }
            }
        } else {
            null
        }

        WelcomePermissionCard(
            icon = AppIcons.Outlined.Security,
            title = stringResource(R.string.welcome_perm_root_title),
            description = stringResource(R.string.welcome_perm_root_desc),
            statusText = rootBadgeText,
            statusTone = rootTone,
            containerColor = scheme.secondaryContainer,
            onContainerColor = scheme.onSecondaryContainer,
            badgePolygon = BonnetMaterialShapes.Arch,
            modifier = Modifier.testTag("welcome_perm_root_card"),
            actions = rootActions
        )

        // 3. Update Notifications (POST_NOTIFICATIONS on Android 13+)
        val notificationsRequiredRuntime = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        val (notifBadgeText, notifTone) = when {
            !notificationsRequiredRuntime -> "Enabled" to StatusTone.POSITIVE
            permissionsState.hasNotificationPermission -> "Allowed" to StatusTone.POSITIVE
            else -> "Not Allowed" to StatusTone.WARNING
        }

        val notifActions: (@Composable () -> Unit)? =
            if (notificationsRequiredRuntime && !permissionsState.hasNotificationPermission) {
                {
                    Button(
                        onClick = onRequestNotificationPermission,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("welcome_perm_notifications_button")
                    ) {
                        Text(stringResource(R.string.welcome_perm_allow))
                    }
                }
            } else {
                null
            }

        WelcomePermissionCard(
            icon = AppIcons.Outlined.NotificationsActive,
            title = stringResource(R.string.welcome_perm_notif_title),
            description = stringResource(R.string.welcome_perm_notif_desc),
            statusText = notifBadgeText,
            statusTone = notifTone,
            containerColor = scheme.tertiaryContainer,
            onContainerColor = scheme.onTertiaryContainer,
            badgePolygon = BonnetMaterialShapes.Sunny,
            modifier = Modifier.testTag("welcome_perm_notifications_card"),
            actions = notifActions
        )

        // 4. Install App Updates (REQUEST_INSTALL_PACKAGES)
        val (installBadgeText, installTone) = if (permissionsState.canInstallPackages) {
            "Allowed" to StatusTone.POSITIVE
        } else {
            "Optional" to StatusTone.NEUTRAL
        }

        val installActions: (@Composable () -> Unit)? = if (!permissionsState.canInstallPackages) {
            {
                FilledTonalButton(
                    onClick = onRequestInstallPermission,
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("welcome_perm_install_button")
                ) {
                    Text(stringResource(R.string.welcome_perm_allow))
                }
            }
        } else {
            null
        }

        WelcomePermissionCard(
            icon = AppIcons.Outlined.InstallMobile,
            title = stringResource(R.string.welcome_perm_install_title),
            description = stringResource(R.string.welcome_perm_install_desc),
            statusText = installBadgeText,
            statusTone = installTone,
            containerColor = scheme.surfaceContainerHighest,
            onContainerColor = scheme.onSurface,
            badgePolygon = BonnetMaterialShapes.Diamond,
            modifier = Modifier.testTag("welcome_perm_install_card"),
            actions = installActions
        )

        Text(
            text = stringResource(R.string.welcome_perm_footer_note),
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = 6.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WelcomePermissionCard(
    icon: ImageVector,
    title: String,
    description: String,
    statusText: String,
    statusTone: StatusTone,
    containerColor: Color,
    onContainerColor: Color,
    modifier: Modifier = Modifier,
    badgePolygon: RoundedPolygon = BonnetMaterialShapes.Cookie9,
    cardShape: Shape = RoundedCornerShape(24.dp),
    actions: (@Composable () -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = cardShape,
        color = scheme.surfaceContainerLow,
        border = amoledCardBorder(0.75f),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MaterialShapeBadge(
                    polygon = badgePolygon,
                    containerColor = containerColor,
                    size = 44.dp
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = onContainerColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(text = statusText, tone = statusTone)
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )

            if (actions != null) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    actions()
                }
            }
        }
    }
}

@Composable
private fun WelcomeThemeAndPrivacyPage(
    themeMode: ThemeMode,
    dynamicColor: Boolean,
    onSelectTheme: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val dynamicColorSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.Center
    ) {
        MaterialShapeBadge(
            polygon = BonnetMaterialShapes.Arch,
            containerColor = scheme.primaryContainer,
            size = 62.dp
        ) {
            Icon(
                imageVector = AppIcons.Outlined.Shield,
                contentDescription = null,
                tint = scheme.onPrimaryContainer,
                modifier = Modifier.size(28.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.welcome_page4_eyebrow),
            style = MaterialTheme.typography.labelMedium.copy(
                letterSpacing = 1.4.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = scheme.primary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.welcome_page4_title),
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
            color = scheme.onBackground
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.welcome_page4_body),
            style = MaterialTheme.typography.bodyLarge,
            color = scheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(20.dp))

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = scheme.surfaceContainerLow,
            border = amoledCardBorder(0.8f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.welcome_theme_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurface
                )

                val themeOptions = listOf(
                    Triple(ThemeMode.SYSTEM, stringResource(R.string.settings_theme_system), BackgroundDark to PrimaryDark),
                    Triple(ThemeMode.LIGHT, stringResource(R.string.settings_theme_light), BackgroundLight to PrimaryLight),
                    Triple(ThemeMode.DARK, stringResource(R.string.settings_theme_dark), BackgroundDark to PrimaryDark),
                    Triple(ThemeMode.AMOLED, stringResource(R.string.settings_theme_amoled), BackgroundAmoled to PrimaryDark)
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    themeOptions.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { (mode, label, swatch) ->
                                val selected = themeMode == mode
                                WelcomeThemeTile(
                                    label = label,
                                    bgSwatch = swatch.first,
                                    accentSwatch = swatch.second,
                                    isSystem = mode == ThemeMode.SYSTEM,
                                    selected = selected,
                                    onClick = { onSelectTheme(mode) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("welcome_theme_option_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                if (dynamicColorSupported) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = scheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = scheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.welcome_dynamic_color_label),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = scheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.welcome_dynamic_color_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = dynamicColor,
                                onCheckedChange = onToggleDynamicColor,
                                modifier = Modifier.testTag("welcome_dynamic_color_switch")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeThemeTile(
    label: String,
    bgSwatch: Color,
    accentSwatch: Color,
    isSystem: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) scheme.primaryContainer else scheme.surfaceContainer,
        border = if (selected) {
            BorderStroke(1.5.dp, scheme.primary)
        } else {
            amoledCardBorder(0.45f)
        },
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Canvas(modifier = Modifier.size(22.dp)) {
                val radius = size.minDimension / 2f
                if (isSystem) {
                    drawArc(
                        color = BackgroundLight,
                        startAngle = 90f,
                        sweepAngle = 180f,
                        useCenter = true
                    )
                    drawArc(
                        color = BackgroundDark,
                        startAngle = 270f,
                        sweepAngle = 180f,
                        useCenter = true
                    )
                    drawCircle(
                        color = accentSwatch,
                        radius = radius * 0.34f
                    )
                } else {
                    drawCircle(color = bgSwatch, radius = radius)
                    drawCircle(color = accentSwatch, radius = radius * 0.38f)
                }
                drawCircle(
                    color = if (selected) scheme.primary else scheme.outlineVariant,
                    radius = radius,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun WelcomeCapabilityChip(
    icon: ImageVector,
    label: String,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        shape = CircleShape,
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor
            )
        }
    }
}

@Composable
private fun WelcomeFeatureCard(
    icon: ImageVector,
    title: String,
    description: String,
    containerColor: Color,
    onContainerColor: Color,
    badgePolygon: RoundedPolygon = BonnetMaterialShapes.Cookie9,
    cardShape: Shape = RoundedCornerShape(24.dp)
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = cardShape,
        color = scheme.surfaceContainerLow,
        border = amoledCardBorder(0.7f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            MaterialShapeBadge(
                polygon = badgePolygon,
                containerColor = containerColor,
                size = 50.dp
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = onContainerColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun WelcomeTelemetryHeroGraphic(
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val rotationDeg = if (reducedMotion) {
        0f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "welcome_telemetry_rings")
        val angle by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "welcome_ring_angle"
        )
        angle
    }

    Box(
        modifier = modifier.semantics { contentDescription = "Bonnet precision diagnostics emblem" },
        contentAlignment = Alignment.Center
    ) {
        MaterialShapeBadge(
            polygon = BonnetMaterialShapes.Cookie9,
            containerColor = scheme.primaryContainer.copy(alpha = 0.34f),
            size = 160.dp,
            rotationDegrees = rotationDeg * 0.25f
        ) {}
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = minDim * 0.46f
            val innerRadius = minDim * 0.35f

            drawCircle(
                color = scheme.outlineVariant.copy(alpha = 0.35f),
                radius = outerRadius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawCircle(
                color = scheme.primary.copy(alpha = 0.14f),
                radius = innerRadius,
                center = center
            )

            val arcDiameter = outerRadius * 2f
            val arcTopLeft = Offset(center.x - outerRadius, center.y - outerRadius)
            drawArc(
                color = scheme.primary,
                startAngle = rotationDeg - 65f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = Size(arcDiameter, arcDiameter),
                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = scheme.tertiary,
                startAngle = rotationDeg + 135f,
                sweepAngle = 80f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = Size(arcDiameter, arcDiameter),
                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
            )

            val nodeRad = Math.toRadians((rotationDeg - 65f).toDouble())
            val nodePos = Offset(
                x = center.x + (outerRadius * cos(nodeRad)).toFloat(),
                y = center.y + (outerRadius * sin(nodeRad)).toFloat()
            )
            drawCircle(
                color = scheme.primary,
                radius = 5.5.dp.toPx(),
                center = nodePos
            )
            drawCircle(
                color = scheme.surface,
                radius = 2.2.dp.toPx(),
                center = nodePos
            )
        }

        WelcomeMiniIconMark(
            modifier = Modifier
                .fillMaxSize(0.46f)
                .clip(RoundedCornerShape(percent = 28))
        )
    }
}

@Composable
private fun WelcomeMiniIconMark(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(percent = 26)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_background),
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.42f
                    scaleY = 1.42f
                }
        )
    }
}
