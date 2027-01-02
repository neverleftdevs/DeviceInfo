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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.AppAbiFilter
import com.example.model.AppAnalyzerFilterState
import com.example.model.AppAnalyzerListUiState
import com.example.model.AppDetailedInspection
import com.example.model.AppFilterMode
import com.example.model.AppPermissionEntry
import com.example.model.AppSigningCertificateInfo
import com.example.model.AppSortMode
import com.example.model.AppTargetSdkFilter
import com.example.model.CopyMode
import com.example.model.InstalledAppSummary
import com.example.model.PermissionProtectionCategory
import com.example.model.SpecRow
import com.example.model.StatusTone
import com.example.ui.components.BonnetMaterialShapes
import com.example.ui.components.DiagnosticCard
import com.example.ui.components.ExpressiveHeroBloomBackdrop
import com.example.ui.components.ExpressiveSpecGroup
import com.example.ui.components.ExpressiveWavyLinearProgress
import com.example.ui.components.LocalCopyMode
import com.example.ui.components.MaterialShapeBadge
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.amoledCardBorder
import com.example.ui.theme.AppIcons
import com.example.ui.theme.DeviceInfoMotion
import com.example.ui.theme.ExpressiveGroupShapes
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.rememberReducedMotionEnabled
import com.example.util.FormatUtils
import com.example.viewmodel.AppAnalyzerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.foundation.layout.heightIn

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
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
    val decompiledApk by viewModel.decompiledApk.collectAsStateWithLifecycle()
    val isDecompilingApk by viewModel.isDecompilingApk.collectAsStateWithLifecycle()
    val selectedClassSource by viewModel.selectedClassSource.collectAsStateWithLifecycle()
    val isDecompilingClass by viewModel.isDecompilingClass.collectAsStateWithLifecycle()
    val selectedEntryPreview by viewModel.selectedEntryPreview.collectAsStateWithLifecycle()
    val isLoadingEntryPreview by viewModel.isLoadingEntryPreview.collectAsStateWithLifecycle()
    val searchedStrings by viewModel.searchedStrings.collectAsStateWithLifecycle()
    val isExportingDecompiledZip by viewModel.isExportingDecompiledZip.collectAsStateWithLifecycle()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterMode by rememberSaveable { mutableStateOf(AppFilterMode.ALL) }
    var targetSdkFilter by rememberSaveable { mutableStateOf(AppTargetSdkFilter.ALL) }
    var abiFilter by rememberSaveable { mutableStateOf(AppAbiFilter.ALL) }
    var splitApksOnly by rememberSaveable { mutableStateOf(false) }
    var highRiskOnly by rememberSaveable { mutableStateOf(false) }
    var sortMode by rememberSaveable { mutableStateOf(AppSortMode.NAME) }
    var showAdvancedFilters by rememberSaveable { mutableStateOf(false) }
    var shizukuPromptPerm by remember { mutableStateOf<Pair<String, AppPermissionEntry>?>(null) }
    var confirmDeletePkg by remember { mutableStateOf<InstalledAppSummary?>(null) }
    var showInstalledDecompilePicker by rememberSaveable { mutableStateOf(false) }
    var awaitSystemReturn by rememberSaveable { mutableStateOf(false) }

    val filterState = remember(
        filterMode,
        targetSdkFilter,
        abiFilter,
        splitApksOnly,
        highRiskOnly,
        sortMode
    ) {
        AppAnalyzerFilterState(
            ownership = filterMode,
            targetSdk = targetSdkFilter,
            abi = abiFilter,
            splitApksOnly = splitApksOnly,
            highRiskOnly = highRiskOnly,
            sortMode = sortMode
        )
    }

    val shizukuConnected = (listState as? AppAnalyzerListUiState.Ready)?.shizukuConnected == true

    // Re-sync installed app list & open detail after user returns from App Info or Uninstall prompt
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val forceSync = awaitSystemReturn
                awaitSystemReturn = false
                viewModel.syncOnResume(force = forceSync)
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

    val pickApkToDecompileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.decompileExternalApk(uri) { err ->
                onShowMessage(err)
            }
        }
    }

    val exportDecompiledZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { destUri ->
        if (destUri == null) {
            onShowMessage("Decompiled export cancelled")
        } else {
            viewModel.exportDecompiledZip(destUri) { res ->
                res.fold(
                    onSuccess = { count ->
                        onShowMessage("Exported $count decompiled files to .zip")
                    },
                    onFailure = { err ->
                        onShowMessage(err.message ?: "Failed to export decompiled .zip")
                    }
                )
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

    if (decompiledApk != null && selectedClassSource == null && selectedEntryPreview == null) {
        BackHandler { viewModel.closeDecompiler() }
    } else if (selectedInspection != null && decompiledApk == null) {
        BackHandler { viewModel.closeDetail() }
    }

    if (showInstalledDecompilePicker) {
        val installedApps = (listState as? AppAnalyzerListUiState.Ready)?.apps.orEmpty()
        InstalledAppDecompilePickerDialog(
            apps = installedApps,
            onSelectApp = { app ->
                showInstalledDecompilePicker = false
                viewModel.decompileInstalledApp(app) { err ->
                    onShowMessage(err)
                }
            },
            onDismiss = { showInstalledDecompilePicker = false }
        )
    }

    shizukuPromptPerm?.let { (pkgName, entry) ->
        AlertDialog(
            onDismissRequest = { shizukuPromptPerm = null },
            icon = { Icon(AppIcons.Outlined.Security, contentDescription = null) },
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
                        awaitSystemReturn = true
                        runCatching {
                            context.startActivity(viewModel.buildAppInfoIntent(pkgName))
                        }.onFailure {
                            awaitSystemReturn = false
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
            icon = { Icon(AppIcons.Outlined.DeleteOutline, contentDescription = null) },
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
                        awaitSystemReturn = true
                        runCatching {
                            context.startActivity(viewModel.buildDeleteAppIntent(appSummary.packageName))
                        }.onFailure {
                            awaitSystemReturn = false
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
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = decompiledApk?.let { "Decompiled: ${it.sourceLabel}" }
                            ?: selectedInspection?.summary?.appName
                            ?: stringResource(R.string.screen_apps_analyzer),
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            when {
                                selectedClassSource != null -> viewModel.closeDecompiledClass()
                                selectedEntryPreview != null -> viewModel.closeEntryPreview()
                                decompiledApk != null -> viewModel.closeDecompiler()
                                selectedInspection != null -> viewModel.closeDetail()
                                else -> onBack()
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
                    if (selectedInspection == null && decompiledApk == null) {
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
                                imageVector = AppIcons.Outlined.FileOpen,
                                contentDescription = "Analyze external APK file"
                            )
                        }
                        IconButton(
                            onClick = { viewModel.refreshApps() },
                            modifier = Modifier.testTag("apps_refresh_button")
                        ) {
                            Icon(
                                imageVector = AppIcons.Outlined.RestartAlt,
                                contentDescription = "Refresh apps"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val activeDecompile = decompiledApk
            val detail = selectedInspection
            if (activeDecompile != null) {
                DecompiledApkWorkspaceView(
                    result = activeDecompile,
                    selectedClassSource = selectedClassSource,
                    isDecompilingClass = isDecompilingClass,
                    selectedEntryPreview = selectedEntryPreview,
                    isLoadingEntryPreview = isLoadingEntryPreview,
                    searchedStrings = searchedStrings,
                    isExportingZip = isExportingDecompiledZip,
                    onOpenClass = { cls ->
                        viewModel.openDecompiledClass(cls) { err -> onShowMessage(err) }
                    },
                    onCloseClass = { viewModel.closeDecompiledClass() },
                    onOpenEntry = { entry ->
                        viewModel.openEntryPreview(entry.path) { err -> onShowMessage(err) }
                    },
                    onCloseEntry = { viewModel.closeEntryPreview() },
                    onSearchStrings = { q -> viewModel.searchDecompiledStrings(q) },
                    onExportZip = {
                        runCatching {
                            exportDecompiledZipLauncher.launch(viewModel.suggestedDecompileExportName())
                        }.onFailure {
                            onShowMessage("No file saver available.")
                        }
                    },
                    onCopy = onCopy
                )
            } else if (detail != null) {
                AppDetailInspectionView(
                    detail = detail,
                    shizukuConnected = shizukuConnected,
                    busyPermissionName = busyPermissionName,
                    isExtractingApk = isExtractingApk,
                    isDecompilingApk = isDecompilingApk,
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
                        awaitSystemReturn = true
                        runCatching {
                            context.startActivity(viewModel.buildAppInfoIntent(detail.summary.packageName))
                        }.onFailure {
                            awaitSystemReturn = false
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
                    onDecompileApk = {
                        viewModel.decompileCurrentDetail { err -> onShowMessage(err) }
                    },
                    onDeleteApp = {
                        confirmDeletePkg = detail.summary
                    },
                    onCopy = onCopy
                )
            } else {
                when (val state = listState) {
                    AppAnalyzerListUiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            DiagnosticCard {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    MaterialShapeBadge(
                                        polygon = BonnetMaterialShapes.Cookie9,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        size = 76.dp
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(30.dp),
                                            strokeWidth = 3.dp,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    Text(
                                        text = "Scanning installed apps",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Reading package metadata, signatures & permissions...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    ExpressiveWavyLinearProgress(
                                        progress = 0.62f,
                                        accentColor = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        strokeWidth = 5.dp,
                                        amplitude = 3.dp,
                                        wavelength = 24.dp,
                                        animateWave = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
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
                            DiagnosticCard {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    MaterialShapeBadge(
                                        polygon = BonnetMaterialShapes.SoftBurst,
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        size = 72.dp
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Outlined.ErrorOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                    Text(
                                        text = "Could not load apps",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Button(
                                        onClick = { viewModel.refreshApps() },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Retry")
                                    }
                                }
                            }
                        }
                    }

                    is AppAnalyzerListUiState.Ready -> {
                        AppAnalyzerListContent(
                            apps = state.apps,
                            shizukuConnected = state.shizukuConnected,
                            isDecompilingApk = isDecompilingApk,
                            searchQuery = searchQuery,
                            filterState = filterState,
                            showAdvancedFilters = showAdvancedFilters,
                            onSearchQueryChange = { searchQuery = it },
                            onFilterModeChange = { filterMode = it },
                            onTargetSdkFilterChange = { targetSdkFilter = it },
                            onAbiFilterChange = { abiFilter = it },
                            onToggleSplitApksOnly = { splitApksOnly = !splitApksOnly },
                            onToggleHighRiskOnly = { highRiskOnly = !highRiskOnly },
                            onSortModeChange = { sortMode = it },
                            onToggleAdvancedFilters = { showAdvancedFilters = !showAdvancedFilters },
                            onResetAdvancedFilters = {
                                targetSdkFilter = AppTargetSdkFilter.ALL
                                abiFilter = AppAbiFilter.ALL
                                splitApksOnly = false
                                highRiskOnly = false
                                sortMode = AppSortMode.NAME
                            },
                            onAppClick = { viewModel.openInstalledApp(it) },
                            onPickExternalApk = {
                                runCatching {
                                    pickApkLauncher.launch(arrayOf("application/vnd.android.package-archive", "*/*"))
                                }.onFailure {
                                    onShowMessage("No document picker available.")
                                }
                            },
                            onPickApkToDecompile = {
                                runCatching {
                                    pickApkToDecompileLauncher.launch(arrayOf("application/vnd.android.package-archive", "*/*"))
                                }.onFailure {
                                    onShowMessage("No document picker available.")
                                }
                            },
                            onPickInstalledAppToDecompile = {
                                showInstalledDecompilePicker = true
                            }
                        )
                    }
                }
            }

            if (isLoadingDetail || isDecompilingApk) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppAnalyzerListContent(
    apps: List<InstalledAppSummary>,
    shizukuConnected: Boolean,
    isDecompilingApk: Boolean,
    searchQuery: String,
    filterState: AppAnalyzerFilterState,
    showAdvancedFilters: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onFilterModeChange: (AppFilterMode) -> Unit,
    onTargetSdkFilterChange: (AppTargetSdkFilter) -> Unit,
    onAbiFilterChange: (AppAbiFilter) -> Unit,
    onToggleSplitApksOnly: () -> Unit,
    onToggleHighRiskOnly: () -> Unit,
    onSortModeChange: (AppSortMode) -> Unit,
    onToggleAdvancedFilters: () -> Unit,
    onResetAdvancedFilters: () -> Unit,
    onAppClick: (InstalledAppSummary) -> Unit,
    onPickExternalApk: () -> Unit,
    onPickApkToDecompile: () -> Unit,
    onPickInstalledAppToDecompile: () -> Unit
) {
    val filteredApps = remember(apps, searchQuery, filterState) {
        filterState.apply(apps, searchQuery)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("apps_analyzer_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "decompile_apks_section", contentType = "decompiler_section") {
            DecompileApksSectionCard(
                isDecompiling = isDecompilingApk,
                hasInstalledApps = apps.isNotEmpty(),
                onPickApkToDecompile = onPickApkToDecompile,
                onPickInstalledAppToDecompile = onPickInstalledAppToDecompile
            )
        }

        item(key = "header_controls", contentType = "controls") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NoticeBanner(
                    text = if (shizukuConnected) {
                        "Shizuku connected: Full package inventory and live runtime permission revoke toggles are enabled."
                    } else {
                        "Showing launcher apps. Connect Shizuku in Access to unlock all system packages & one-tap permission revoke toggles, or pick an APK file."
                    },
                    tone = if (shizukuConnected) StatusTone.POSITIVE else StatusTone.INFO,
                    icon = AppIcons.Outlined.Apps
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search app name, package, ABI, or perm...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Outlined.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("apps_search_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppFilterMode.entries.forEach { mode ->
                            FilterChip(
                                selected = filterState.ownership == mode,
                                onClick = { onFilterModeChange(mode) },
                                label = { Text(mode.label, maxLines = 1) },
                                shape = RoundedCornerShape(6.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.testTag("apps_filter_${mode.name.lowercase()}")
                            )
                        }
                        val activeAdvanced = filterState.activeAdvancedFilterCount
                        FilterChip(
                            selected = showAdvancedFilters || activeAdvanced > 0,
                            onClick = onToggleAdvancedFilters,
                            leadingIcon = {
                                Icon(
                                    imageVector = AppIcons.Lucide.Filter,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = if (activeAdvanced > 0) "Filters ($activeAdvanced)" else "Filters",
                                    maxLines = 1
                                )
                            },
                            shape = RoundedCornerShape(6.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("apps_advanced_filters_toggle")
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = "${filteredApps.size} apps",
                            style = MonoCaptionStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = showAdvancedFilters) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = amoledCardBorder(0.65f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apps_advanced_filters_panel")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "SDK, ABI, Split & Risk Filters",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (filterState.activeAdvancedFilterCount > 0) {
                                    TextButton(
                                        onClick = onResetAdvancedFilters,
                                        modifier = Modifier.testTag("apps_filters_reset_button")
                                    ) {
                                        Text("Reset")
                                    }
                                }
                            }

                            Text(
                                text = "Target SDK",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AppTargetSdkFilter.entries.forEach { sdkFilter ->
                                    FilterChip(
                                        selected = filterState.targetSdk == sdkFilter,
                                        onClick = { onTargetSdkFilterChange(sdkFilter) },
                                        label = { Text(sdkFilter.label, maxLines = 1) },
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.testTag("apps_sdk_filter_${sdkFilter.name.lowercase()}")
                                    )
                                }
                            }

                            Text(
                                text = "Native ABI",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AppAbiFilter.entries.forEach { abiFilter ->
                                    FilterChip(
                                        selected = filterState.abi == abiFilter,
                                        onClick = { onAbiFilterChange(abiFilter) },
                                        label = { Text(abiFilter.label, maxLines = 1) },
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.testTag("apps_abi_filter_${abiFilter.name.lowercase()}")
                                    )
                                }
                            }

                            Text(
                                text = "APK Traits & Sort",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FilterChip(
                                    selected = filterState.splitApksOnly,
                                    onClick = onToggleSplitApksOnly,
                                    label = { Text("Split APKs", maxLines = 1) },
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.testTag("apps_filter_split_only")
                                )
                                FilterChip(
                                    selected = filterState.highRiskOnly,
                                    onClick = onToggleHighRiskOnly,
                                    label = { Text("Sensitive Perms", maxLines = 1) },
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.testTag("apps_filter_high_risk")
                                )
                                AppSortMode.entries.forEach { sort ->
                                    FilterChip(
                                        selected = filterState.sortMode == sort,
                                        onClick = { onSortModeChange(sort) },
                                        label = { Text("Sort: ${sort.label}", maxLines = 1) },
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.testTag("apps_sort_${sort.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onPickExternalApk,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .testTag("apps_pick_external_apk_cta")
                ) {
                    Icon(AppIcons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Inspect .apk File Certificate & Permissions")
                }
            }
        }

        if (filteredApps.isEmpty()) {
            item(key = "empty_apps_state", contentType = "empty_state") {
                DiagnosticCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MaterialShapeBadge(
                            polygon = BonnetMaterialShapes.Clover4,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            size = 64.dp
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Text(
                            text = if (searchQuery.isNotBlank()) "No matching apps" else "No apps found",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (searchQuery.isNotBlank()) {
                                "Try another name, package prefix, or switch filters above."
                            } else {
                                "Connect Shizuku for full package inventory or inspect an external .apk file."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            itemsIndexed(
                items = filteredApps,
                key = { _, it -> it.packageName },
                contentType = { _, _ -> "app_row" }
            ) { idx, app ->
                InstalledAppRowCard(
                    app = app,
                    shape = ExpressiveGroupShapes.forIndex(idx, filteredApps.size),
                    onClick = { onAppClick(app) }
                )
            }
        }

        item(key = "bottom_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun InstalledAppRowCard(
    app: InstalledAppSummary,
    shape: Shape = RoundedCornerShape(22.dp),
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag("app_item_${app.packageName}"),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = amoledCardBorder(0.65f)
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
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "v${app.versionName}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${app.grantedPermissionsCount}/${app.totalPermissionsCount} perms",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                    if (app.targetSdk > 0) {
                        Text(
                            text = "SDK ${app.targetSdk}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    app.primaryAbi?.let { abi ->
                        Text(
                            text = abi,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1
                        )
                    }
                    if (app.isSplitApk) {
                        Text(
                            text = "Split (${app.splitApkCount})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            maxLines = 1
                        )
                    }
                    if (app.highRiskPermissionsCount > 0) {
                        Text(
                            text = "${app.highRiskPermissionsCount} sensitive",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 1
                        )
                    }
                    if (app.isSystemApp) {
                        Text(
                            text = "System",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            maxLines = 1
                        )
                    }
                }
            }
            Icon(
                imageVector = AppIcons.Rounded.ChevronRight,
                contentDescription = "Inspect ${app.appName}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppDetailInspectionView(
    detail: AppDetailedInspection,
    shizukuConnected: Boolean,
    busyPermissionName: String?,
    isExtractingApk: Boolean,
    isDecompilingApk: Boolean,
    isSelfPackage: Boolean,
    onTogglePermission: (AppPermissionEntry, Boolean) -> Unit,
    onOpenAppInfo: () -> Unit,
    onExtractApk: () -> Unit,
    onDecompileApk: () -> Unit,
    onDeleteApp: () -> Unit,
    onCopy: (String, String) -> Unit
) {
    val reducedMotion = rememberReducedMotionEnabled()
    var runtimeOnlyFilter by rememberSaveable { mutableStateOf(false) }
    var certsExpanded by rememberSaveable(detail.summary.packageName) { mutableStateOf(true) }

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
        // Summary + Quick Actions Hero Card
        item(key = "summary_actions", contentType = "summary") {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = com.example.ui.components.beszelCardBorder(0.72f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_detail_summary_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!detail.isExternalApk) {
                            AppPackageIcon(
                                packageName = detail.summary.packageName,
                                contentDescription = "${detail.summary.appName} icon",
                                modifier = Modifier.size(52.dp)
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = androidx.compose.foundation.BorderStroke(
                                    0.75.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                ),
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = AppIcons.Outlined.Android,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = detail.summary.appName,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = detail.summary.packageName,
                                style = MonoCaptionStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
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

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onDecompileApk,
                        enabled = !isDecompilingApk && (detail.isExternalApk || !detail.summary.sourceApkPath.isNullOrBlank()),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                            .testTag("app_detail_decompile_button")
                    ) {
                        Icon(AppIcons.Outlined.Code, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isDecompilingApk) "Decompiling APK..." else "Decompile APK (DEX, Manifest & Resources)")
                    }

                    if (!detail.isExternalApk) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onOpenAppInfo,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp)
                                    .testTag("app_detail_open_info_button")
                            ) {
                                Icon(Icons.Outlined.Info, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("App Info", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            FilledTonalButton(
                                onClick = onExtractApk,
                                enabled = !isExtractingApk && !detail.summary.sourceApkPath.isNullOrBlank(),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp)
                                    .testTag("app_detail_extract_apk_button")
                            ) {
                                Icon(AppIcons.Outlined.Download, null, modifier = Modifier.size(16.dp))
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
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp)
                                .testTag("app_detail_delete_button")
                        ) {
                            Icon(AppIcons.Outlined.DeleteOutline, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isSelfPackage) "Cannot Uninstall Bonnet" else "Uninstall / Delete App")
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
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
                            if (detail.summary.supportedAbis.isNotEmpty()) {
                                add(SpecRow("Native ABIs", detail.summary.supportedAbis.joinToString(", "), isMonospace = true))
                            }
                            if (detail.summary.highRiskPermissions.isNotEmpty()) {
                                add(
                                    SpecRow(
                                        "Sensitive Perms",
                                        detail.summary.highRiskPermissions.joinToString(", "),
                                        tone = StatusTone.WARNING
                                    )
                                )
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
                    ExpressiveSpecGroup(rows = metaRows, onCopy = onCopy)
                }
            }
        }

        // Signing Certificates Card
        item(key = "certificates", contentType = "certificates") {
            val chevronRotation by animateFloatAsState(
                targetValue = if (certsExpanded) 180f else 0f,
                animationSpec = if (reducedMotion) snap() else MaterialTheme.motionScheme.fastSpatialSpec(),
                label = "cert_expand_chevron"
            )
            DiagnosticCard(modifier = Modifier.testTag("app_detail_certificates_card")) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .minimumInteractiveComponentSize()
                        .clickable { certsExpanded = !certsExpanded },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MaterialShapeBadge(
                        polygon = BonnetMaterialShapes.Clover4,
                        containerColor = if (detail.certificates.isNotEmpty()) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer
                        },
                        size = 44.dp,
                        rotationDegrees = 18f
                    ) {
                        Icon(
                            imageVector = AppIcons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = if (detail.certificates.isNotEmpty()) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "APK Signing Certificates",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when {
                                detail.certificates.isEmpty() -> "No readable signing certificate"
                                detail.hasMultipleSigners -> "${detail.certificates.size} active signers"
                                detail.hasSigningHistory -> "Rotated signing history (${detail.certificates.size})"
                                else -> "Single X.509 signing certificate"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        text = if (detail.certificates.isNotEmpty()) "Signed" else "Unsigned",
                        tone = if (detail.certificates.isNotEmpty()) StatusTone.POSITIVE else StatusTone.WARNING
                    )
                    Icon(
                        imageVector = AppIcons.Rounded.ExpandMore,
                        contentDescription = if (certsExpanded) "Collapse certificates" else "Expand certificates",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(chevronRotation)
                    )
                }
                AnimatedVisibility(
                    visible = certsExpanded,
                    enter = DeviceInfoMotion.expandEnter(reducedMotion),
                    exit = DeviceInfoMotion.expandExit(reducedMotion)
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(12.dp))
                        if (detail.certificates.isEmpty()) {
                            Text(
                                text = "No X.509 signing certificate could be read from this package.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                detail.certificates.forEachIndexed { index, cert ->
                                    key("${cert.sha256Fingerprint}_$index") {
                                        CertificateBlock(
                                            index = index,
                                            cert = cert,
                                            onCopy = onCopy
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Permissions Header Card + Virtualized Permission Items
        item(key = "permissions_header", contentType = "permissions_header") {
            DiagnosticCard(modifier = Modifier.testTag("app_detail_permissions_card")) {
                SectionHeader(
                    title = "Permissions Used",
                    subtitle = "${detail.summary.grantedPermissionsCount} granted of ${detail.summary.totalPermissionsCount} requested",
                    icon = AppIcons.Outlined.Security,
                    iconShape = BonnetMaterialShapes.Arch.toShape(),
                    iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    iconTint = MaterialTheme.colorScheme.onTertiaryContainer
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
                        shape = RoundedCornerShape(6.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            selectedLabelColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.testTag("perm_filter_all")
                    )
                    FilterChip(
                        selected = runtimeOnlyFilter,
                        onClick = { runtimeOnlyFilter = true },
                        label = { Text("Runtime (${detail.summary.runtimePermissionsCount})") },
                        shape = RoundedCornerShape(6.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            selectedLabelColor = MaterialTheme.colorScheme.onSurface
                        ),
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
                if (displayedPermissions.isEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No permissions in this category.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        }

        if (displayedPermissions.isNotEmpty()) {
            itemsIndexed(
                items = displayedPermissions,
                key = { idx, perm -> "${perm.name}_$idx" },
                contentType = { _, _ -> "permission_row" }
            ) { idx, perm ->
                Surface(
                    shape = ExpressiveGroupShapes.forIndex(idx, displayedPermissions.size),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = amoledCardBorder(0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    PermissionRowItem(
                        permission = perm,
                        isBusy = busyPermissionName == perm.name,
                        onToggle = { targetGranted -> onTogglePermission(perm, targetGranted) },
                        onCopy = onCopy,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }

        item(key = "bottom_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(16.dp)) }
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
            Spacer(modifier = Modifier.height(6.dp))
        }
        ExpressiveSpecGroup(rows = rows, onCopy = onCopy)
    }
}

@Composable
private fun PermissionRowItem(
    permission: AppPermissionEntry,
    isBusy: Boolean,
    onToggle: (Boolean) -> Unit,
    onCopy: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val canCopy = LocalCopyMode.current == CopyMode.ALL
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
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
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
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
                    imageVector = AppIcons.Outlined.Apps,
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
