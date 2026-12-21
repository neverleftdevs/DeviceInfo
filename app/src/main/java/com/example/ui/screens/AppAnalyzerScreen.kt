package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.AppAnalyzerListUiState
import com.example.model.AppDetailedInspection
import com.example.model.AppFilterMode
import com.example.model.AppPermissionEntry
import com.example.model.AppSigningCertificateInfo
import com.example.model.InstalledAppSummary
import com.example.model.PermissionProtectionCategory
import com.example.model.SpecRow
import com.example.model.StatusTone
import com.example.model.CopyMode
import com.example.ui.components.DiagnosticCard
import com.example.ui.components.LocalCopyMode
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.SpecRowItem
import com.example.ui.components.StatusPill
import com.example.ui.components.amoledCardBorder
import com.example.ui.theme.MonoCaptionStyle
import com.example.util.FormatUtils
import com.example.viewmodel.AppAnalyzerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppAnalyzerScreen(
    viewModel: AppAnalyzerViewModel,
    onCopy: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val listState by viewModel.listState.collectAsStateWithLifecycle()
    val selectedInspection by viewModel.selectedInspection.collectAsStateWithLifecycle()
    val isLoadingDetail by viewModel.isLoadingDetail.collectAsStateWithLifecycle()
    val busyPermissionName by viewModel.busyPermissionName.collectAsStateWithLifecycle()
    val isExtractingApk by viewModel.isExtractingApk.collectAsStateWithLifecycle()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterMode by rememberSaveable { mutableStateOf(AppFilterMode.ALL) }
    var shizukuPromptPerm by remember { mutableStateOf<Pair<String, AppPermissionEntry>?>(null) }
    var confirmDeletePkg by remember { mutableStateOf<InstalledAppSummary?>(null) }

    val shizukuConnected = (listState as? AppAnalyzerListUiState.Ready)?.shizukuConnected == true

    // Re-sync installed app list & open detail after user returns from App Info or Uninstall prompt
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshApps()
                val current = viewModel.selectedInspection.value
                if (current != null && !current.isExternalApk) {
                    viewModel.openInstalledApp(current.summary)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val pickApkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectExternalApk(uri) { err ->
                onShowMessage(err)
            }
        }
    }

    val extractApkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { destUri ->
        if (destUri == null) {
            viewModel.clearPendingExtraction()
            onShowMessage("APK export cancelled")
        } else {
            viewModel.completeApkExtraction(destUri) { res ->
                res.fold(
                    onSuccess = { bytes ->
                        onShowMessage("Extracted APK (${FormatUtils.formatBytesBinary(bytes)})")
                    },
                    onFailure = { err ->
                        onShowMessage(err.message ?: "Failed to extract APK")
                    }
                )
            }
        }
    }

    if (selectedInspection != null) {
        BackHandler { viewModel.closeDetail() }
    }

    shizukuPromptPerm?.let { (pkgName, entry) ->
        AlertDialog(
            onDismissRequest = { shizukuPromptPerm = null },
            icon = { Icon(Icons.Outlined.Security, contentDescription = null) },
            title = { Text("Revoke or Manage Permission") },
            text = {
                Text(
                    "Silent permission toggling uses Shizuku when connected. Since Shizuku is not authorized right now, you can open ${entry.shortName} inside Android App Info to revoke it directly."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        shizukuPromptPerm = null
                        runCatching {
                            context.startActivity(viewModel.buildAppInfoIntent(pkgName))
                        }.onFailure {
                            onShowMessage("Unable to open App Info settings.")
                        }
                    }
                ) {
                    Text("Open App Info")
                }
            },
            dismissButton = {
                TextButton(onClick = { shizukuPromptPerm = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    confirmDeletePkg?.let { appSummary ->
        AlertDialog(
            onDismissRequest = { confirmDeletePkg = null },
            icon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
            title = { Text("Delete ${appSummary.appName}?") },
            text = {
                Text(
                    if (shizukuConnected) {
                        "Choose Android's standard uninstall dialog or uninstall directly for the current user via Shizuku (${appSummary.packageName})."
                    } else {
                        "Open Android's system uninstall prompt for ${appSummary.packageName}."
                    }
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        confirmDeletePkg = null
                        runCatching {
                            context.startActivity(viewModel.buildDeleteAppIntent(appSummary.packageName))
                        }.onFailure {
                            onShowMessage("Unable to launch Android uninstall dialog.")
                        }
                    },
                    modifier = Modifier.testTag("confirm_system_delete_button")
                ) {
                    Text("System Uninstall")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (shizukuConnected) {
                        TextButton(
                            onClick = {
                                confirmDeletePkg = null
                                viewModel.uninstallViaShizuku(appSummary.packageName) { res ->
                                    res.fold(
                                        onSuccess = { onShowMessage("Uninstalled ${appSummary.appName}") },
                                        onFailure = { err ->
                                            onShowMessage(err.message ?: "Shizuku uninstall failed")
                                        }
                                    )
                                }
                            },
                            modifier = Modifier.testTag("confirm_shizuku_delete_button")
                        ) {
                            Text("Shizuku")
                        }
                    }
                    TextButton(onClick = { confirmDeletePkg = null }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = selectedInspection?.summary?.appName
                            ?: stringResource(R.string.screen_apps_analyzer),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (selectedInspection != null) {
                                viewModel.closeDetail()
                            } else {
                                onBack()
                            }
                        },
                        modifier = Modifier.testTag("apps_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    if (selectedInspection == null) {
                        IconButton(
                            onClick = {
                                runCatching {
                                    pickApkLauncher.launch(arrayOf("application/vnd.android.package-archive", "*/*"))
                                }.onFailure {
                                    onShowMessage("No document picker available.")
                                }
                            },
                            modifier = Modifier.testTag("apps_pick_apk_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FileOpen,
                                contentDescription = "Analyze external APK file"
                            )
                        }
                        IconButton(
                            onClick = { viewModel.refreshApps() },
                            modifier = Modifier.testTag("apps_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Refresh apps"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val detail = selectedInspection
            if (detail != null) {
                AppDetailInspectionView(
                    detail = detail,
                    shizukuConnected = shizukuConnected,
                    busyPermissionName = busyPermissionName,
                    isExtractingApk = isExtractingApk,
                    isSelfPackage = detail.summary.packageName == context.packageName,
                    onTogglePermission = { perm, grant ->
                        viewModel.togglePermission(
                            packageName = detail.summary.packageName,
                            permissionName = perm.name,
                            targetGranted = grant,
                            onRequireAppInfoFallback = {
                                shizukuPromptPerm = detail.summary.packageName to perm
                            },
                            onResultMessage = onShowMessage
                        )
                    },
                    onOpenAppInfo = {
                        runCatching {
                            context.startActivity(viewModel.buildAppInfoIntent(detail.summary.packageName))
                        }.onFailure {
                            onShowMessage("Unable to open Android App Info.")
                        }
                    },
                    onExtractApk = {
                        val suggested = viewModel.prepareApkExtraction(
                            sourceApkPath = detail.summary.sourceApkPath,
                            packageName = detail.summary.packageName,
                            versionName = detail.summary.versionName
                        )
                        if (suggested == null) {
                            onShowMessage("APK path is unavailable for extraction.")
                        } else {
                            runCatching {
                                extractApkLauncher.launch(suggested)
                            }.onFailure {
                                viewModel.clearPendingExtraction()
                                onShowMessage("No file saver available.")
                            }
                        }
                    },
                    onDeleteApp = {
                        confirmDeletePkg = detail.summary
                    },
                    onCopy = onCopy
                )
            } else {
                when (val state = listState) {
                    AppAnalyzerListUiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    text = "Scanning installed apps & permissions...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    is AppAnalyzerListUiState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Button(onClick = { viewModel.refreshApps() }) {
                                    Text("Retry")
                                }
                            }
                        }
                    }

                    is AppAnalyzerListUiState.Ready -> {
                        AppAnalyzerListContent(
                            apps = state.apps,
                            shizukuConnected = state.shizukuConnected,
                            searchQuery = searchQuery,
                            filterMode = filterMode,
                            onSearchQueryChange = { searchQuery = it },
                            onFilterModeChange = { filterMode = it },
                            onAppClick = { viewModel.openInstalledApp(it) },
                            onPickExternalApk = {
                                runCatching {
                                    pickApkLauncher.launch(arrayOf("application/vnd.android.package-archive", "*/*"))
                                }.onFailure {
                                    onShowMessage("No document picker available.")
                                }
                            }
                        )
                    }
                }
            }

            if (isLoadingDetail) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                )
            }
        }
    }
}

@Composable
private fun AppAnalyzerListContent(
    apps: List<InstalledAppSummary>,
    shizukuConnected: Boolean,
    searchQuery: String,
    filterMode: AppFilterMode,
    onSearchQueryChange: (String) -> Unit,
    onFilterModeChange: (AppFilterMode) -> Unit,
    onAppClick: (InstalledAppSummary) -> Unit,
    onPickExternalApk: () -> Unit
) {
    val filteredApps = remember(apps, searchQuery, filterMode) {
        apps.filter { app ->
            val matchesFilter = when (filterMode) {
                AppFilterMode.ALL -> true
                AppFilterMode.USER -> !app.isSystemApp
                AppFilterMode.SYSTEM -> app.isSystemApp
            }
            val matchesQuery = searchQuery.isBlank() ||
                app.appName.contains(searchQuery, ignoreCase = true) ||
                app.packageName.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("apps_analyzer_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header_controls", contentType = "controls") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NoticeBanner(
                    text = if (shizukuConnected) {
                        "Shizuku connected: Full package inventory and live runtime permission revoke toggles are enabled."
                    } else {
                        "Showing launcher apps. Connect Shizuku in Access to unlock all system packages & one-tap permission revoke toggles, or pick an APK file."
                    },
                    tone = if (shizukuConnected) StatusTone.POSITIVE else StatusTone.INFO,
                    icon = Icons.Outlined.Apps
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search app name or package...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Outlined.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("apps_search_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppFilterMode.entries.forEach { mode ->
                        FilterChip(
                            selected = filterMode == mode,
                            onClick = { onFilterModeChange(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("apps_filter_${mode.name.lowercase()}")
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "${filteredApps.size} apps",
                        style = MonoCaptionStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedButton(
                    onClick = onPickExternalApk,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("apps_pick_external_apk_cta")
                ) {
                    Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Inspect .apk File Certificate & Permissions")
                }
            }
        }

        items(
            items = filteredApps,
            key = { it.packageName },
            contentType = { "app_row" }
        ) { app ->
            InstalledAppRowCard(
                app = app,
                onClick = { onAppClick(app) }
            )
        }

        item(key = "bottom_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun InstalledAppRowCard(
    app: InstalledAppSummary,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .testTag("app_item_${app.packageName}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = amoledCardBorder()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppPackageIcon(
                packageName = app.packageName,
                contentDescription = "${app.appName} icon",
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = app.packageName,
                    style = MonoCaptionStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "v${app.versionName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = "${app.grantedPermissionsCount}/${app.totalPermissionsCount} perms",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (app.isSystemApp) {
                        Text(
                            text = "System",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Inspect ${app.appName}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AppDetailInspectionView(
    detail: AppDetailedInspection,
    shizukuConnected: Boolean,
    busyPermissionName: String?,
    isExtractingApk: Boolean,
    isSelfPackage: Boolean,
    onTogglePermission: (AppPermissionEntry, Boolean) -> Unit,
    onOpenAppInfo: () -> Unit,
    onExtractApk: () -> Unit,
    onDeleteApp: () -> Unit,
    onCopy: (String, String) -> Unit
) {
    var runtimeOnlyFilter by rememberSaveable { mutableStateOf(false) }

    val displayedPermissions = remember(detail.permissions, runtimeOnlyFilter) {
        if (runtimeOnlyFilter) {
            detail.permissions.filter { it.category == PermissionProtectionCategory.RUNTIME }
        } else {
            detail.permissions
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("app_detail_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Summary + Quick Actions Card
        item(key = "summary_actions", contentType = "summary") {
            DiagnosticCard(modifier = Modifier.testTag("app_detail_summary_card")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!detail.isExternalApk) {
                        AppPackageIcon(
                            packageName = detail.summary.packageName,
                            contentDescription = "${detail.summary.appName} icon",
                            modifier = Modifier.size(54.dp)
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Android,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = detail.summary.appName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = detail.summary.packageName,
                            style = MonoCaptionStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(
                                text = if (detail.isExternalApk) {
                                    "External APK"
                                } else if (detail.summary.isSystemApp) {
                                    "System App"
                                } else {
                                    "User App"
                                },
                                tone = if (detail.summary.isSystemApp) StatusTone.WARNING else StatusTone.INFO
                            )
                            StatusPill(
                                text = "SDK ${detail.summary.minSdk}–${detail.summary.targetSdk}",
                                tone = StatusTone.NEUTRAL
                            )
                        }
                    }
                }

                if (!detail.isExternalApk) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onOpenAppInfo,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("app_detail_open_info_button")
                        ) {
                            Icon(Icons.Outlined.Info, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("App Info", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        FilledTonalButton(
                            onClick = onExtractApk,
                            enabled = !isExtractingApk && !detail.summary.sourceApkPath.isNullOrBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("app_detail_extract_apk_button")
                        ) {
                            Icon(Icons.Outlined.Download, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (isExtractingApk) "Saving..." else "Extract APK",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onDeleteApp,
                        enabled = !isSelfPackage,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_detail_delete_button")
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isSelfPackage) "Cannot Uninstall Bonnet" else "Uninstall / Delete App")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                val metaRows = remember(detail) {
                    buildList {
                        add(SpecRow("Package Name", detail.summary.packageName, isMonospace = true))
                        add(SpecRow("Version", "${detail.summary.versionName} (${detail.summary.versionCode})", isMonospace = true))
                        if (detail.summary.apkSizeBytes > 0L) {
                            add(SpecRow("APK Size", FormatUtils.formatBytesBinary(detail.summary.apkSizeBytes), isMonospace = true))
                        }
                        detail.installerPackage?.let { installer ->
                            add(SpecRow("Installer", installer, isMonospace = true))
                        }
                        if (detail.splitApkCount > 0) {
                            add(SpecRow("Split APKs", "${detail.splitApkCount} split config APKs"))
                        }
                        detail.summary.sourceApkPath?.let { path ->
                            if (!detail.isExternalApk) {
                                add(SpecRow("APK Path", path, isMonospace = true))
                            }
                        }
                        detail.apkSha256?.let { sha ->
                            add(SpecRow("APK SHA-256", sha, isMonospace = true, tone = StatusTone.INFO))
                        }
                    }
                }
                metaRows.forEachIndexed { idx, row ->
                    SpecRowItem(row = row, onCopy = onCopy, showDivider = idx < metaRows.lastIndex)
                }
            }
        }

        // Signing Certificates Card
        item(key = "certificates", contentType = "certificates") {
            DiagnosticCard(modifier = Modifier.testTag("app_detail_certificates_card")) {
                SectionHeader(
                    title = "APK Signing Certificates",
                    subtitle = when {
                        detail.certificates.isEmpty() -> "No readable signing certificate"
                        detail.hasMultipleSigners -> "${detail.certificates.size} active signers"
                        detail.hasSigningHistory -> "Rotated signing history (${detail.certificates.size})"
                        else -> "Single X.509 signing certificate"
                    },
                    icon = Icons.Outlined.VerifiedUser,
                    trailing = {
                        StatusPill(
                            text = if (detail.certificates.isNotEmpty()) "Signed" else "Unsigned",
                            tone = if (detail.certificates.isNotEmpty()) StatusTone.POSITIVE else StatusTone.WARNING
                        )
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (detail.certificates.isEmpty()) {
                    Text(
                        text = "No X.509 signing certificate could be read from this package.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    detail.certificates.forEachIndexed { index, cert ->
                        CertificateBlock(
                            index = index,
                            cert = cert,
                            onCopy = onCopy
                        )
                        if (index < detail.certificates.lastIndex) {
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }
            }
        }

        // Permissions Card
        item(key = "permissions_header", contentType = "permissions_header") {
            DiagnosticCard(modifier = Modifier.testTag("app_detail_permissions_card")) {
                SectionHeader(
                    title = "Permissions Used",
                    subtitle = "${detail.summary.grantedPermissionsCount} granted of ${detail.summary.totalPermissionsCount} requested",
                    icon = Icons.Outlined.Security
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !runtimeOnlyFilter,
                        onClick = { runtimeOnlyFilter = false },
                        label = { Text("All (${detail.permissions.size})") },
                        modifier = Modifier.testTag("perm_filter_all")
                    )
                    FilterChip(
                        selected = runtimeOnlyFilter,
                        onClick = { runtimeOnlyFilter = true },
                        label = { Text("Runtime (${detail.summary.runtimePermissionsCount})") },
                        modifier = Modifier.testTag("perm_filter_runtime")
                    )
                }
                if (!detail.isExternalApk && !shizukuConnected) {
                    Spacer(modifier = Modifier.height(10.dp))
                    NoticeBanner(
                        text = "Toggle any runtime permission to jump to App Info, or authorize Shizuku in Access for instant one-tap revoke.",
                        tone = StatusTone.INFO,
                        icon = Icons.Outlined.Info
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (displayedPermissions.isEmpty()) {
                    Text(
                        text = "No permissions in this category.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    displayedPermissions.forEachIndexed { idx, perm ->
                        PermissionRowItem(
                            permission = perm,
                            isBusy = busyPermissionName == perm.name,
                            onToggle = { targetGranted -> onTogglePermission(perm, targetGranted) },
                            onCopy = onCopy
                        )
                        if (idx < displayedPermissions.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }

        item(key = "bottom_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun CertificateBlock(
    index: Int,
    cert: AppSigningCertificateInfo,
    onCopy: (String, String) -> Unit
) {
    val rows = remember(cert) {
        buildList {
            add(SpecRow("SHA-256 Fingerprint", cert.sha256Fingerprint, isMonospace = true, tone = StatusTone.POSITIVE))
            add(SpecRow("SHA-1 Fingerprint", cert.sha1Fingerprint, isMonospace = true))
            add(SpecRow("Subject", cert.subjectDn, isMonospace = true))
            add(SpecRow("Issuer", cert.issuerDn, isMonospace = true))
            add(SpecRow("Signature Algorithm", cert.signatureAlgorithm, isMonospace = true))
            add(
                SpecRow(
                    "Public Key",
                    buildString {
                        append(cert.publicKeyAlgorithm)
                        cert.publicKeyBits?.let { append(" ($it-bit)") }
                    },
                    isMonospace = true
                )
            )
            add(SpecRow("Serial Number", cert.serialNumberHex, isMonospace = true))
            add(
                SpecRow(
                    "Validity Window",
                    "${FormatUtils.formatTimestamp(cert.validFromMillis)} -> ${FormatUtils.formatTimestamp(cert.validUntilMillis)}",
                    isMonospace = true
                )
            )
        }
    }
    Column {
        if (index > 0) {
            Text(
                text = "Certificate #${index + 1}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
        rows.forEachIndexed { rIdx, row ->
            SpecRowItem(row = row, onCopy = onCopy, showDivider = rIdx < rows.lastIndex)
        }
    }
}

@Composable
private fun PermissionRowItem(
    permission: AppPermissionEntry,
    isBusy: Boolean,
    onToggle: (Boolean) -> Unit,
    onCopy: (String, String) -> Unit
) {
    val canCopy = LocalCopyMode.current == CopyMode.ALL
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (canCopy) Modifier.clickable { onCopy(permission.shortName, permission.name) } else Modifier)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        ) {
            Text(
                text = permission.label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = permission.name,
                style = MonoCaptionStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(
                    text = permission.category.label,
                    tone = when (permission.category) {
                        PermissionProtectionCategory.RUNTIME -> StatusTone.WARNING
                        PermissionProtectionCategory.NORMAL -> StatusTone.NEUTRAL
                        PermissionProtectionCategory.SIGNATURE_OR_SPECIAL -> StatusTone.INFO
                    }
                )
                StatusPill(
                    text = if (permission.isGranted) "Granted" else "Denied",
                    tone = if (permission.isGranted) StatusTone.POSITIVE else StatusTone.CRITICAL
                )
            }
        }
        if (permission.isRevocable) {
            if (isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Switch(
                    checked = permission.isGranted,
                    onCheckedChange = onToggle,
                    modifier = Modifier.testTag("perm_toggle_${permission.shortName}")
                )
            }
        }
    }
}

private object AppIconCache {
    private val cache = LruCache<String, ImageBitmap>(120)

    fun get(packageName: String): ImageBitmap? = cache.get(packageName)

    fun put(packageName: String, icon: ImageBitmap) {
        cache.put(packageName, icon)
    }
}

@Composable
private fun AppPackageIcon(
    packageName: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cachedIcon = remember(packageName) { AppIconCache.get(packageName) }
    val bitmap by produceState<ImageBitmap?>(initialValue = cachedIcon, context, packageName) {
        if (value != null) return@produceState
        value = withContext(Dispatchers.IO) {
            AppIconCache.get(packageName) ?: runCatching {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                drawableToScaledBitmap(drawable, targetPx = 96).asImageBitmap().also {
                    AppIconCache.put(packageName, it)
                }
            }.getOrNull()
        }
    }

    val loaded = bitmap
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = contentDescription,
            modifier = modifier.clip(RoundedCornerShape(12.dp))
        )
    } else {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = modifier
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Apps,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

private fun drawableToScaledBitmap(drawable: Drawable, targetPx: Int): Bitmap {
    if (drawable is BitmapDrawable) {
        val existing = drawable.bitmap
        if (existing != null) {
            return if (existing.width == targetPx && existing.height == targetPx) {
                existing
            } else {
                existing.scale(targetPx, targetPx)
            }
        }
    }
    val bmp = createBitmap(targetPx, targetPx)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bmp
}
