package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.annotation.DrawableRes
import com.example.R
import com.example.model.SpecRow
import com.example.model.StatusTone
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import com.example.ui.components.BonnetMaterialShapes
import com.example.ui.components.DiagnosticCard
import com.example.ui.components.ExpressiveHeroBloomBackdrop
import com.example.ui.components.ExpressiveSpecGroup
import com.example.ui.components.MaterialShapeBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AppIcons
import com.example.ui.theme.ExpressiveGroupShapes
import com.example.ui.theme.LocalIsAmoledTheme
import com.example.ui.theme.MonoCaptionStyle
import com.example.util.ClipboardUtils
import com.example.util.ExternalLinkOpener
import com.example.util.InstalledAppVersionReader
import com.example.util.UpiSupportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object NeverleftLinks {
    const val WEBSITE_URL = "https://neverleftdevs.github.io/neverleftdevs/"
    const val ORGANIZATION_URL = "https://github.com/neverleftdevs"
    const val REPOSITORY_URL = ExternalLinkOpener.GITHUB_URL
    const val INSTAGRAM_URL = ExternalLinkOpener.INSTAGRAM_URL
    const val ISSUES_URL = "https://github.com/neverleftdevs/DeviceInfo/issues"
    const val FEATURE_REQUESTS_URL = "https://github.com/neverleftdevs/DeviceInfo/issues/new"
    const val LICENSE_URL = "https://github.com/neverleftdevs/DeviceInfo/blob/main/LICENSE"
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class
)
@Composable
fun AboutScreen(
    onCopy: (String, String) -> Unit,
    onBack: () -> Unit,
    onLinkOpenFailed: (String) -> Unit = {},
    onOpenChangelog: () -> Unit = {},
    onOpenSupport: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val installedVersion = remember(context) { InstalledAppVersionReader.read(context) }

    fun openExternal(url: String, preferredAppPackage: String? = null) {
        val result = ExternalLinkOpener.openUrl(
            context = context,
            url = url,
            preferredAppPackage = preferredAppPackage
        )
        if (!result.launched) {
            onLinkOpenFailed(result.feedbackMessage ?: "No compatible app or browser found to open this link.")
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.screen_about),
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("about_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("about_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Developer & App Identity Card
            item(key = "hero_identity", contentType = "hero_identity") {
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
                            val targetPx = 256
                            while (bounds.outWidth / (sampleSize * 2) >= targetPx &&
                                bounds.outHeight / (sampleSize * 2) >= targetPx
                            ) {
                                sampleSize *= 2
                            }
                            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                            BitmapFactory.decodeResource(res, resId, decodeOpts)?.asImageBitmap()
                        }.getOrNull()
                    }
                }
                val scheme = MaterialTheme.colorScheme
                val isAmoled = LocalIsAmoledTheme.current
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(32.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isAmoled) scheme.surfaceContainerLow else scheme.primaryContainer
                    )
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        ExpressiveHeroBloomBackdrop(
                            primaryBloomColor = scheme.primary,
                            secondaryBloomColor = scheme.tertiary,
                            dotColor = (if (isAmoled) scheme.onSurface else scheme.onPrimaryContainer).copy(alpha = 0.14f),
                            modifier = Modifier.matchParentSize()
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 22.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                MaterialShapeBadge(
                                    polygon = BonnetMaterialShapes.SoftBurst,
                                    containerColor = scheme.primary.copy(alpha = if (isAmoled) 0.16f else 0.14f),
                                    size = 96.dp,
                                    rotationDegrees = 10f
                                ) {}
                                MaterialShapeBadge(
                                    polygon = BonnetMaterialShapes.Cookie9,
                                    containerColor = scheme.surfaceContainerLowest.copy(alpha = 0.94f),
                                    size = 80.dp,
                                    rotationDegrees = 10f
                                ) {
                                val iconModifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                val decoded = appIconBitmap
                                if (decoded != null) {
                                    Image(
                                        bitmap = decoded,
                                        contentDescription = "Bonnet App Icon",
                                        contentScale = ContentScale.Crop,
                                        modifier = iconModifier
                                    )
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = iconModifier.semantics {
                                            contentDescription = "Bonnet App Icon"
                                        }
                                    ) {}
                                }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (isAmoled) scheme.onSurface else scheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            StatusPill(
                                text = "by ${stringResource(R.string.developer_display_name)}",
                                tone = StatusTone.INFO
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.app_tagline),
                                style = MaterialTheme.typography.bodySmall,
                                color = (if (isAmoled) scheme.onSurfaceVariant else scheme.onPrimaryContainer).copy(alpha = 0.85f)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "v${installedVersion.versionName} (Code ${installedVersion.versionCode})",
                                style = MonoCaptionStyle,
                                color = (if (isAmoled) scheme.onSurfaceVariant else scheme.onPrimaryContainer).copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }

            // Build & Identity Details
            item(key = "build_details", contentType = "about_card") {
                val scheme = MaterialTheme.colorScheme
                DiagnosticCard {
                    SectionHeader(
                        title = "Application Identity",
                        subtitle = "Developer & installed package metadata",
                        icon = Icons.Outlined.Info,
                        iconShape = BonnetMaterialShapes.Diamond.toShape(),
                        iconContainerColor = scheme.secondaryContainer,
                        iconTint = scheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val developerDisplayName = stringResource(R.string.developer_display_name)
                    val organizationName = stringResource(R.string.developer_name)
                    val appName = stringResource(R.string.app_name)
                    val rows = remember(installedVersion, context.packageName, developerDisplayName, organizationName, appName) {
                        listOf(
                            SpecRow("Application", appName),
                            SpecRow("Developer", developerDisplayName),
                            SpecRow("Organization", organizationName),
                            SpecRow("Installed Version", installedVersion.versionName, isMonospace = true),
                            SpecRow("Version Code", installedVersion.versionCode.toString(), isMonospace = true),
                            SpecRow("Package Name", context.packageName, isMonospace = true),
                            SpecRow("License", "Apache License 2.0")
                        )
                    }
                    ExpressiveSpecGroup(rows = rows, onCopy = onCopy)
                }
            }

            // Support (UPI) & Changelog
            item(key = "support_changelog", contentType = "about_card") {
                val scheme = MaterialTheme.colorScheme
                DiagnosticCard(modifier = Modifier.testTag("about_support_card")) {
                    SectionHeader(
                        title = stringResource(R.string.about_support_section),
                        subtitle = stringResource(R.string.about_support_section_desc),
                        icon = Icons.Outlined.FavoriteBorder,
                        iconShape = BonnetMaterialShapes.Clover4.toShape(),
                        iconContainerColor = scheme.tertiaryContainer,
                        iconTint = scheme.onTertiaryContainer
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.support_subtitle),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = UpiSupportHelper.UPI_ID,
                                        style = MonoCaptionStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(text = "UPI", tone = StatusTone.INFO)
                            }
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val res = UpiSupportHelper.launchUpiApp(context)
                                        if (!res.launched) {
                                            onLinkOpenFailed(
                                                res.feedbackMessage
                                                    ?: "No UPI app found. Copy ${UpiSupportHelper.UPI_ID} or scan QR."
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("about_open_upi_button")
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Rounded.AccountBalanceWallet,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.support_open_upi),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                FilledTonalButton(
                                    onClick = onOpenSupport,
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("about_show_qr_button")
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Rounded.QrCode2,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.about_show_qr),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            val copiedUpiMessage = stringResource(R.string.support_copied_upi)
                            OutlinedButton(
                                onClick = {
                                    ClipboardUtils.copyText(context, "UPI ID", UpiSupportHelper.UPI_ID)
                                    onLinkOpenFailed(copiedUpiMessage)
                                },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("about_copy_upi_button")
                            ) {
                                Icon(
                                    imageVector = AppIcons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.support_copy_upi))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onOpenChangelog)
                            .padding(vertical = 12.dp, horizontal = 4.dp)
                            .testTag("about_changelog_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = AppIcons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.changelog_row_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.changelog_row_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = AppIcons.Rounded.ChevronRight,
                            contentDescription = "Open changelog",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Privacy Commitment Card
            item(key = "privacy_commitment", contentType = "about_card") {
                val scheme = MaterialTheme.colorScheme
                DiagnosticCard(modifier = Modifier.testTag("about_privacy_card")) {
                    SectionHeader(
                        title = "Privacy Commitment",
                        subtitle = "Local-first diagnostics with zero telemetry",
                        icon = AppIcons.Outlined.PrivacyTip,
                        iconShape = BonnetMaterialShapes.Arch.toShape(),
                        iconContainerColor = scheme.secondaryContainer,
                        iconTint = scheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Bonnet processes all device hardware telemetry, sensor data, and system diagnostics strictly on-device. We collect zero analytics, tracking data, or personal records, and require no account logins or cloud telemetry servers.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "When exporting PDF diagnostic reports, IP addresses are masked by default to safeguard your network privacy.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Support Development Card
            item(key = "support_development", contentType = "about_card") {
                val scheme = MaterialTheme.colorScheme
                DiagnosticCard(modifier = Modifier.testTag("about_support_dev_card")) {
                    SectionHeader(
                        title = "Support Development",
                        subtitle = "Fund open-source tooling by neverleftdevs",
                        icon = AppIcons.Outlined.Lightbulb,
                        iconShape = BonnetMaterialShapes.Sunny.toShape(),
                        iconContainerColor = scheme.tertiaryContainer,
                        iconTint = scheme.onTertiaryContainer
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Bonnet is proudly built as an independent, ad-free, and tracker-free open-source diagnostic suite. Your contributions and support directly sustain continued maintenance, root/Shizuku enhancements, and new hardware diagnostic modules.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onOpenSupport,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("about_support_dev_button")
                    ) {
                        Icon(
                            imageVector = AppIcons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Support neverleftdevs via UPI / GitHub")
                    }
                }
            }

            // Introduction & Purpose
            item(key = "about_content", contentType = "about_card") {
                val scheme = MaterialTheme.colorScheme
                DiagnosticCard {
                    SectionHeader(
                        title = "About Bonnet",
                        subtitle = "Open-source native Android diagnostics",
                        icon = AppIcons.Outlined.Code,
                        iconShape = BonnetMaterialShapes.SoftBurst.toShape(),
                        iconContainerColor = scheme.primaryContainer,
                        iconTint = scheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.about_intro),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.about_purpose),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Project & Social Links
            item(key = "links", contentType = "about_card") {
                val scheme = MaterialTheme.colorScheme
                DiagnosticCard {
                    SectionHeader(
                        title = "Project & Social Links",
                        subtitle = "Never Left · neverleftdevs",
                        icon = AppIcons.Outlined.Groups,
                        iconShape = BonnetMaterialShapes.Arch.toShape(),
                        iconContainerColor = scheme.secondaryContainer,
                        iconTint = scheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    val links = remember {
                        listOf(
                            AboutLinkEntry(
                                icon = AppIcons.Outlined.Public,
                                title = "neverleftdevs Website",
                                subtitle = NeverleftLinks.WEBSITE_URL.removePrefix("https://"),
                                url = NeverleftLinks.WEBSITE_URL,
                                testTag = "about_link_website"
                            ),
                            AboutLinkEntry(
                                drawableRes = R.drawable.ic_brand_github,
                                title = "GitHub Repository",
                                subtitle = NeverleftLinks.REPOSITORY_URL.removePrefix("https://"),
                                url = NeverleftLinks.REPOSITORY_URL,
                                preferredPackage = ExternalLinkOpener.GITHUB_PACKAGE,
                                testTag = "about_link_github"
                            ),
                            AboutLinkEntry(
                                drawableRes = R.drawable.ic_brand_instagram,
                                title = "Instagram (@rather_jahanzeb)",
                                subtitle = NeverleftLinks.INSTAGRAM_URL.removePrefix("https://www."),
                                url = NeverleftLinks.INSTAGRAM_URL,
                                preferredPackage = ExternalLinkOpener.INSTAGRAM_PACKAGE,
                                testTag = "about_link_instagram"
                            ),
                            AboutLinkEntry(
                                icon = AppIcons.Outlined.Groups,
                                title = "neverleftdevs GitHub Organization",
                                subtitle = NeverleftLinks.ORGANIZATION_URL.removePrefix("https://"),
                                url = NeverleftLinks.ORGANIZATION_URL,
                                preferredPackage = ExternalLinkOpener.GITHUB_PACKAGE,
                                testTag = "about_link_org"
                            ),
                            AboutLinkEntry(
                                icon = AppIcons.Outlined.BugReport,
                                title = "Report an Issue",
                                subtitle = NeverleftLinks.ISSUES_URL.removePrefix("https://"),
                                url = NeverleftLinks.ISSUES_URL,
                                preferredPackage = ExternalLinkOpener.GITHUB_PACKAGE,
                                testTag = "about_link_issues"
                            ),
                            AboutLinkEntry(
                                icon = AppIcons.Outlined.Lightbulb,
                                title = "Request a Feature",
                                subtitle = NeverleftLinks.FEATURE_REQUESTS_URL.removePrefix("https://"),
                                url = NeverleftLinks.FEATURE_REQUESTS_URL,
                                preferredPackage = ExternalLinkOpener.GITHUB_PACKAGE,
                                testTag = "about_link_features"
                            ),
                            AboutLinkEntry(
                                icon = AppIcons.Outlined.Description,
                                title = "Apache License 2.0",
                                subtitle = NeverleftLinks.LICENSE_URL.removePrefix("https://"),
                                url = NeverleftLinks.LICENSE_URL,
                                preferredPackage = ExternalLinkOpener.GITHUB_PACKAGE,
                                testTag = "about_link_license"
                            )
                        )
                    }
                    val scheme = MaterialTheme.colorScheme
                    val badgeShapes = listOf(
                        BonnetMaterialShapes.Cookie9.toShape(),
                        BonnetMaterialShapes.Clover4.toShape(),
                        BonnetMaterialShapes.SoftBurst.toShape(),
                        BonnetMaterialShapes.Arch.toShape(),
                        BonnetMaterialShapes.Diamond.toShape()
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                        links.forEachIndexed { idx, entry ->
                            key(entry.testTag) {
                                val (badgeBg, badgeFg) = when (idx % 3) {
                                    0 -> scheme.primaryContainer to scheme.onPrimaryContainer
                                    1 -> scheme.secondaryContainer to scheme.onSecondaryContainer
                                    else -> scheme.tertiaryContainer to scheme.onTertiaryContainer
                                }
                                Surface(
                                    shape = ExpressiveGroupShapes.forIndex(idx, links.size),
                                    color = scheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    ExternalLinkRow(
                                        icon = entry.icon,
                                        drawableRes = entry.drawableRes,
                                        title = entry.title,
                                        subtitle = entry.subtitle,
                                        badgeShape = badgeShapes[idx % badgeShapes.size],
                                        badgeContainer = badgeBg,
                                        badgeTint = badgeFg,
                                        onClick = { openExternal(entry.url, entry.preferredPackage) },
                                        testTag = entry.testTag
                                    )
                                }
                            }
                        }
                    }
                }
            }



            item(key = "bottom_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

private data class AboutLinkEntry(
    val icon: ImageVector? = null,
    @DrawableRes val drawableRes: Int? = null,
    val title: String,
    val subtitle: String,
    val url: String,
    val preferredPackage: String? = null,
    val testTag: String
)

@Composable
private fun ExternalLinkRow(
    icon: ImageVector?,
    @DrawableRes drawableRes: Int?,
    title: String,
    subtitle: String,
    badgeShape: Shape,
    badgeContainer: Color,
    badgeTint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Surface(
                shape = badgeShape,
                color = badgeContainer,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    when {
                        drawableRes != null -> Icon(
                            painter = painterResource(id = drawableRes),
                            contentDescription = null,
                            tint = badgeTint,
                            modifier = Modifier.size(18.dp)
                        )
                        icon != null -> Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = badgeTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MonoCaptionStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Icon(
            imageVector = AppIcons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = "Open $title",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}
