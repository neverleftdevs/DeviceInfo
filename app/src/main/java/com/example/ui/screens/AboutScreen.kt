package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.model.SpecRow
import com.example.model.StatusTone
import com.example.ui.components.DiagnosticCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SpecRowItem
import com.example.ui.components.StatusPill
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.pressableScale

object NeverleftLinks {
    const val ORGANIZATION_URL = "https://github.com/neverleftdevs"
    const val REPOSITORY_URL = "https://github.com/neverleftdevs/DeviceInfo"
    const val ISSUES_URL = "https://github.com/neverleftdevs/DeviceInfo/issues"
    const val FEATURE_REQUESTS_URL = "https://github.com/neverleftdevs/DeviceInfo/issues/new"
    const val LICENSE_URL = "https://github.com/neverleftdevs/DeviceInfo/blob/main/LICENSE"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    onCopy: (String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    fun openExternal(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.screen_about)) },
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
            item(key = "hero_identity") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(),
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
                        Image(
                            painter = painterResource(id = R.drawable.ic_deviceinfo_mark_1796660230747),
                            contentDescription = "DeviceInfo App Icon",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(78.dp)
                                .clip(RoundedCornerShape(22.dp))
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        StatusPill(
                            text = "by ${stringResource(R.string.developer_name)}",
                            tone = StatusTone.INFO
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE}) · ${BuildConfig.BUILD_TYPE}",
                            style = MonoCaptionStyle,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            // Build & Identity Details
            item(key = "build_details") {
                DiagnosticCard(modifier = Modifier.animateItem()) {
                    SectionHeader(
                        title = "Application Identity",
                        subtitle = "Developer & build metadata",
                        icon = Icons.Outlined.Info
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val rows = remember {
                        listOf(
                            SpecRow("Application", "DeviceInfo"),
                            SpecRow("Developer / Organization", "neverleftdevs"),
                            SpecRow("Version Name", BuildConfig.VERSION_NAME, isMonospace = true),
                            SpecRow("Version Code", BuildConfig.VERSION_CODE.toString(), isMonospace = true),
                            SpecRow("Package Name", BuildConfig.APPLICATION_ID, isMonospace = true),
                            SpecRow("Build Type", BuildConfig.BUILD_TYPE, isMonospace = true),
                            SpecRow("License", "Apache License 2.0")
                        )
                    }
                    rows.forEachIndexed { idx, row ->
                        SpecRowItem(row = row, onCopy = onCopy, showDivider = idx < rows.lastIndex)
                    }
                }
            }

            // Introduction & Purpose
            item(key = "about_content") {
                DiagnosticCard(modifier = Modifier.animateItem()) {
                    SectionHeader(
                        title = "About DeviceInfo",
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

            // GitHub Links
            item(key = "links") {
                DiagnosticCard(modifier = Modifier.animateItem()) {
                    SectionHeader(
                        title = "Project Links",
                        subtitle = "neverleftdevs on GitHub",
                        icon = Icons.Outlined.Groups
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    val links = remember {
                        listOf(
                            Triple(Icons.Outlined.Groups, "neverleftdevs GitHub Organization", NeverleftLinks.ORGANIZATION_URL),
                            Triple(Icons.Outlined.Code, "DeviceInfo Repository", NeverleftLinks.REPOSITORY_URL),
                            Triple(Icons.Outlined.BugReport, "Report an Issue", NeverleftLinks.ISSUES_URL),
                            Triple(Icons.Outlined.Lightbulb, "Request a Feature", NeverleftLinks.FEATURE_REQUESTS_URL),
                            Triple(Icons.Outlined.Description, "Apache License 2.0", NeverleftLinks.LICENSE_URL)
                        )
                    }
                    links.forEachIndexed { idx, (icon, label, url) ->
                        ExternalLinkRow(
                            icon = icon,
                            title = label,
                            subtitle = url.removePrefix("https://"),
                            onClick = { openExternal(url) },
                            testTag = "about_link_$idx"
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

            // Privacy Statement
            item(key = "privacy") {
                DiagnosticCard(modifier = Modifier.animateItem()) {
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
            item(key = "acknowledgements") {
                DiagnosticCard(modifier = Modifier.animateItem()) {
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
                            "Google Play Integrity API" to "Official Play Integrity SDK",
                            "Retrofit, OkHttp & Moshi" to "GitHub Releases networking & JSON parsing (Apache 2.0)",
                            "Space Grotesk, Plus Jakarta Sans & JetBrains Mono" to "Typography families (SIL OFL 1.1)"
                        )
                    }
                    libs.forEachIndexed { idx, (name, desc) ->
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

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ExternalLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressableScale(interactionSource)
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
            .minimumInteractiveComponentSize()
            .padding(vertical = 12.dp, horizontal = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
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
