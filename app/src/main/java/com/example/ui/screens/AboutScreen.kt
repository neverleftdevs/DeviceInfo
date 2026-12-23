package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.annotation.DrawableRes
import com.example.BuildConfig
import com.example.R
import com.example.model.SpecRow
import com.example.model.StatusTone
import com.example.ui.components.DiagnosticCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SpecRowItem
import com.example.ui.components.StatusPill
import com.example.ui.theme.MonoCaptionStyle
import com.example.util.ClipboardUtils
import com.example.util.ExternalLinkOpener
import com.example.util.InstalledAppVersionReader
import com.example.util.UpiSupportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object NeverleftLinks {
    const val ORGANIZATION_URL = "https://github.com/neverleftdevs"
    const val REPOSITORY_URL = ExternalLinkOpener.GITHUB_URL
    const val INSTAGRAM_URL = ExternalLinkOpener.INSTAGRAM_URL
    const val ISSUES_URL = "https://github.com/neverleftdevs/DeviceInfo/issues"
    const val FEATURE_REQUESTS_URL = "https://github.com/neverleftdevs/DeviceInfo/issues/new"
    const val LICENSE_URL = "https://github.com/neverleftdevs/DeviceInfo/blob/main/LICENSE"
}

@OptIn(ExperimentalMaterial3Api::class)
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
                    containerColor = MaterialTheme.colorScheme.surface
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
                val appIconBitmap by produceState<ImageBitmap?>(
                    initialValue = null,
                    key1 = context,
                    key2 = R.drawable.ic_deviceinfo_mark_1796660230747
                ) {
                    value = withContext(Dispatchers.IO) {
                        runCatching {
                            val res = context.resources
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
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val iconModifier = Modifier
                            .size(78.dp)
                            .clip(RoundedCornerShape(22.dp))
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
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = iconModifier.semantics {
                                    contentDescription = "Bonnet App Icon"
                                }
                            ) {}
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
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
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "v${installedVersion.versionName} (Code ${installedVersion.versionCode}) · ${BuildConfig.BUILD_TYPE}",
                            style = MonoCaptionStyle,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            // Build & Identity Details
            item(key = "build_details", contentType = "about_card") {
                DiagnosticCard {
                    SectionHeader(
                        title = "Application Identity",
                        subtitle = "Developer & installed package metadata",
                        icon = Icons.Outlined.Info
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
                            SpecRow("Build Type", BuildConfig.BUILD_TYPE, isMonospace = true),
                            SpecRow("License", "Apache License 2.0")
                        )
                    }
                    rows.forEachIndexed { idx, row ->
                        key(row.label) {
                            SpecRowItem(row = row, onCopy = onCopy, showDivider = idx < rows.lastIndex)
                        }
                    }
                }
            }

            // Support (UPI) & Changelog
            item(key = "support_changelog", contentType = "about_card") {
                DiagnosticCard(modifier = Modifier.testTag("about_support_card")) {
                    SectionHeader(
                        title = stringResource(R.string.about_support_section),
                        subtitle = stringResource(R.string.about_support_section_desc),
                        icon = Icons.Outlined.FavoriteBorder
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("about_open_upi_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountBalanceWallet,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.support_open_upi),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                FilledTonalButton(
                                    onClick = onOpenSupport,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("about_show_qr_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.QrCode2,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.about_show_qr),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    ClipboardUtils.copyText(context, "UPI ID", UpiSupportHelper.UPI_ID)
                                    onLinkOpenFailed(context.getString(R.string.support_copied_upi))
                                },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("about_copy_upi_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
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
                                imageVector = Icons.Outlined.AutoAwesome,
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
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Open changelog",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Introduction & Purpose
            item(key = "about_content", contentType = "about_card") {
                DiagnosticCard {
                    SectionHeader(
                        title = "About Bonnet",
                        subtitle = "Open-source native Android diagnostics",
                        icon = Icons.Outlined.Code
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
                DiagnosticCard {
                    SectionHeader(
                        title = "Project & Social Links",
                        subtitle = "Never Left · neverleftdevs",
                        icon = Icons.Outlined.Groups
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    val links = remember {
                        listOf(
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
                                icon = Icons.Outlined.Groups,
                                title = "neverleftdevs GitHub Organization",
                                subtitle = NeverleftLinks.ORGANIZATION_URL.removePrefix("https://"),
                                url = NeverleftLinks.ORGANIZATION_URL,
                                preferredPackage = ExternalLinkOpener.GITHUB_PACKAGE,
                                testTag = "about_link_org"
                            ),
                            AboutLinkEntry(
                                icon = Icons.Outlined.BugReport,
                                title = "Report an Issue",
                                subtitle = NeverleftLinks.ISSUES_URL.removePrefix("https://"),
                                url = NeverleftLinks.ISSUES_URL,
                                preferredPackage = ExternalLinkOpener.GITHUB_PACKAGE,
                                testTag = "about_link_issues"
                            ),
                            AboutLinkEntry(
                                icon = Icons.Outlined.Lightbulb,
                                title = "Request a Feature",
                                subtitle = NeverleftLinks.FEATURE_REQUESTS_URL.removePrefix("https://"),
                                url = NeverleftLinks.FEATURE_REQUESTS_URL,
                                preferredPackage = ExternalLinkOpener.GITHUB_PACKAGE,
                                testTag = "about_link_features"
                            ),
                            AboutLinkEntry(
                                icon = Icons.Outlined.Description,
                                title = "Apache License 2.0",
                                subtitle = NeverleftLinks.LICENSE_URL.removePrefix("https://"),
                                url = NeverleftLinks.LICENSE_URL,
                                preferredPackage = ExternalLinkOpener.GITHUB_PACKAGE,
                                testTag = "about_link_license"
                            )
                        )
                    }
                    links.forEachIndexed { idx, entry ->
                        key(entry.testTag) {
                            ExternalLinkRow(
                                icon = entry.icon,
                                drawableRes = entry.drawableRes,
                                title = entry.title,
                                subtitle = entry.subtitle,
                                onClick = { openExternal(entry.url, entry.preferredPackage) },
                                testTag = entry.testTag
                            )
                            if (idx < links.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                )
                            }
                        }
                    }
                }
            }

            // Privacy Statement
            item(key = "privacy", contentType = "about_card") {
                DiagnosticCard {
                    SectionHeader(
                        title = "Privacy Statement",
                        subtitle = "Local-first diagnostics",
                        icon = Icons.Outlined.PrivacyTip
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.privacy_statement_full),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Third-Party Acknowledgements
            item(key = "acknowledgements", contentType = "about_card") {
                DiagnosticCard {
                    SectionHeader(
                        title = "Third-Party Acknowledgements",
                        subtitle = "Libraries & open-source components",
                        icon = Icons.Outlined.Description
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val libs = remember {
                        listOf(
                            "Jetpack Compose & Material 3" to "UI toolkit & Material You components (Apache 2.0)",
                            "AndroidX Navigation, Lifecycle & DataStore" to "Navigation, state lifecycle & preferences (Apache 2.0)",
                            "Kotlin & Coroutines" to "Language runtime & structured concurrency (Apache 2.0)",
                            "Shizuku API (RikkaApps)" to "Official Shizuku binder integration (MIT / Apache 2.0)",
                            "Retrofit, OkHttp & Moshi" to "GitHub Releases networking & JSON parsing (Apache 2.0)",
                            "Space Grotesk, Plus Jakarta Sans & JetBrains Mono" to "Typography families (SIL OFL 1.1)"
                        )
                    }
                    libs.forEachIndexed { idx, (name, desc) ->
                        key(name) {
                            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (idx < libs.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                )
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
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            when {
                drawableRes != null -> Icon(
                    painter = painterResource(id = drawableRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                icon != null -> Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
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
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = "Open $title",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}
