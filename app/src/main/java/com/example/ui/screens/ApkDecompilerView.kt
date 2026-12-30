package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ApkEntryCategory
import com.example.model.DecompiledApkEntry
import com.example.model.DecompiledApkResult
import com.example.model.DecompiledClassSource
import com.example.model.DecompiledDexClassSummary
import com.example.model.DecompiledEntryPreview
import com.example.model.DecompilerTab
import com.example.model.InstalledAppSummary
import com.example.model.StatusTone
import com.example.ui.components.BonnetMaterialShapes
import com.example.ui.components.DiagnosticCard
import com.example.ui.components.ExpressiveHeroBloomBackdrop
import com.example.ui.components.ExpressiveWavyLinearProgress
import com.example.ui.components.MaterialShapeBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.amoledCardBorder
import com.example.ui.theme.AppIcons
import com.example.ui.theme.ExpressiveGroupShapes
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.MonoValueStyle
import com.example.util.FormatUtils
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.foundation.background

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DecompileApksSectionCard(
    isDecompiling: Boolean,
    hasInstalledApps: Boolean,
    onPickApkToDecompile: () -> Unit,
    onPickInstalledAppToDecompile: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("decompile_apks_section_card"),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = amoledCardBorder(0.75f)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            ExpressiveHeroBloomBackdrop(
                primaryBloomColor = MaterialTheme.colorScheme.primary,
                secondaryBloomColor = MaterialTheme.colorScheme.tertiary,
                dotColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                modifier = Modifier.matchParentSize()
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MaterialShapeBadge(
                        polygon = BonnetMaterialShapes.SoftBurst,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        size = 48.dp
                    ) {
                        Icon(
                            imageVector = AppIcons.Outlined.Code,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.decompile_apks_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.decompile_apks_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        text = if (isDecompiling) "Decompiling…" else "Fast Engine",
                        tone = if (isDecompiling) StatusTone.INFO else StatusTone.POSITIVE,
                        icon = AppIcons.Outlined.Bolt
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(R.string.decompile_apks_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (isDecompiling) {
                    Spacer(modifier = Modifier.height(12.dp))
                    ExpressiveWavyLinearProgress(
                        progress = 0.65f,
                        accentColor = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        strokeWidth = 5.dp,
                        amplitude = 3.dp,
                        wavelength = 24.dp,
                        animateWave = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("decompile_progress_indicator")
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Unpacking DEX bytecode, binary manifest & resources...",
                        style = MonoCaptionStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onPickApkToDecompile,
                        enabled = !isDecompiling,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("decompile_pick_apk_button")
                    ) {
                        Icon(AppIcons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Select .apk", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    FilledTonalButton(
                        onClick = onPickInstalledAppToDecompile,
                        enabled = !isDecompiling && hasInstalledApps,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("decompile_pick_installed_button")
                    ) {
                        Icon(AppIcons.Outlined.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Installed App", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun InstalledAppDecompilePickerDialog(
    apps: List<InstalledAppSummary>,
    onSelectApp: (InstalledAppSummary) -> Unit,
    onDismiss: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(apps, query) {
        if (query.isBlank()) {
            apps
        } else {
            apps.filter {
                it.appName.contains(query, ignoreCase = true) ||
                    it.packageName.contains(query, ignoreCase = true)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(30.dp),
        icon = { Icon(AppIcons.Outlined.Code, contentDescription = null) },
        title = { Text("Select App to Decompile") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search installed apps...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("decompile_installed_search")
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    itemsIndexed(filtered, key = { _, it -> it.packageName }) { idx, app ->
                        val shape = ExpressiveGroupShapes.forIndex(idx, filtered.size)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .minimumInteractiveComponentSize()
                                .clickable { onSelectApp(app) }
                                .testTag("decompile_picker_app_${app.packageName}"),
                            shape = shape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.titleSmall,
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
                                }
                                Icon(
                                    imageVector = AppIcons.Rounded.ChevronRight,
                                    contentDescription = "Decompile ${app.appName}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DecompiledApkWorkspaceView(
    result: DecompiledApkResult,
    selectedClassSource: DecompiledClassSource?,
    isDecompilingClass: Boolean,
    selectedEntryPreview: DecompiledEntryPreview?,
    isLoadingEntryPreview: Boolean,
    searchedStrings: List<String>,
    isExportingZip: Boolean,
    onOpenClass: (DecompiledDexClassSummary) -> Unit,
    onCloseClass: () -> Unit,
    onOpenEntry: (DecompiledApkEntry) -> Unit,
    onCloseEntry: () -> Unit,
    onSearchStrings: (String) -> Unit,
    onExportZip: () -> Unit,
    onCopy: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (selectedClassSource != null) {
        BackHandler { onCloseClass() }
        DecompiledClassViewer(
            source = selectedClassSource,
            onBack = onCloseClass,
            onCopy = onCopy,
            modifier = modifier
        )
        return
    }

    if (selectedEntryPreview != null) {
        BackHandler { onCloseEntry() }
        DecompiledEntryPreviewViewer(
            preview = selectedEntryPreview,
            onBack = onCloseEntry,
            onCopy = onCopy,
            modifier = modifier
        )
        return
    }

    var activeTab by rememberSaveable(result.sessionId) { mutableStateOf(DecompilerTab.MANIFEST) }
    var classQuery by rememberSaveable(result.sessionId) { mutableStateOf("") }
    var appClassesOnly by rememberSaveable(result.sessionId) { mutableStateOf(false) }
    var fileQuery by rememberSaveable(result.sessionId) { mutableStateOf("") }
    var selectedCategory by rememberSaveable(result.sessionId) { mutableStateOf<ApkEntryCategory?>(null) }
    var stringQuery by rememberSaveable(result.sessionId) { mutableStateOf("") }

    val appPkgPrefix = remember(result.packageName) {
        val parts = result.packageName.split('.')
        if (parts.size >= 2) "${parts[0]}.${parts[1]}" else result.packageName
    }

    val filteredClasses by produceState(
        initialValue = if (result.classes.size <= 500) {
            filterClasses(result.classes, classQuery, appClassesOnly, appPkgPrefix)
        } else {
            emptyList()
        },
        result.classes,
        classQuery,
        appClassesOnly,
        appPkgPrefix
    ) {
        if (result.classes.size <= 500) {
            value = filterClasses(result.classes, classQuery, appClassesOnly, appPkgPrefix)
        } else {
            if (classQuery.isNotBlank()) delay(45L)
            value = withContext(Dispatchers.Default) {
                filterClasses(result.classes, classQuery, appClassesOnly, appPkgPrefix)
            }
        }
    }

    val filteredEntries by produceState(
        initialValue = if (result.entries.size <= 500) {
            filterEntries(result.entries, fileQuery, selectedCategory)
        } else {
            emptyList()
        },
        result.entries,
        fileQuery,
        selectedCategory
    ) {
        if (result.entries.size <= 500) {
            value = filterEntries(result.entries, fileQuery, selectedCategory)
        } else {
            if (fileQuery.isNotBlank()) delay(45L)
            value = withContext(Dispatchers.Default) {
                filterEntries(result.entries, fileQuery, selectedCategory)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("decompiler_workspace")
    ) {
        if (isDecompilingClass || isLoadingEntryPreview || isExportingZip) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        // Expressive Summary Banner
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = amoledCardBorder(0.75f),
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("decompiler_summary_banner")
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                ExpressiveHeroBloomBackdrop(
                    primaryBloomColor = MaterialTheme.colorScheme.primary,
                    secondaryBloomColor = MaterialTheme.colorScheme.secondary,
                    dotColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.055f),
                    modifier = Modifier.matchParentSize()
                )
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = result.packageName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${result.sourceLabel} · v${result.versionName} · ${FormatUtils.formatBytesBinary(result.apkSizeBytes)}",
                                style = MonoCaptionStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusPill(
                            text = "${result.elapsedMillis} ms",
                            tone = StatusTone.POSITIVE,
                            icon = AppIcons.Outlined.Bolt
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(text = "${result.dexSummaries.size} DEX", tone = StatusTone.INFO, icon = null)
                        StatusPill(text = "${result.classes.size} classes", tone = StatusTone.NEUTRAL, icon = null)
                        StatusPill(text = "${result.totalMethodCount} methods", tone = StatusTone.NEUTRAL, icon = null)
                        StatusPill(text = "${result.entries.size} files", tone = StatusTone.NEUTRAL, icon = null)
                        if (result.nativeAbis.isNotEmpty()) {
                            StatusPill(
                                text = result.nativeAbis.joinToString(", "),
                                tone = StatusTone.WARNING,
                                icon = null
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = onExportZip,
                        enabled = !isExportingZip,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("decompiler_export_zip_button")
                    ) {
                        if (isExportingZip) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(AppIcons.Outlined.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isExportingZip) "Exporting Decompiled .zip..." else "Export Decompiled Files (.zip)")
                    }
                }
            }
        }

        // Full-pill M3 Expressive segmented tab bar
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = amoledCardBorder(0.65f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DecompilerTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Surface(
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(CircleShape)
                            .clickable { activeTab = tab }
                            .testTag("decompiler_tab_${tab.name.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        when (activeTab) {
            DecompilerTab.MANIFEST -> {
                ManifestTabContent(
                    result = result,
                    onCopy = onCopy
                )
            }

            DecompilerTab.CLASSES -> {
                ClassesTabContent(
                    classes = filteredClasses,
                    totalClasses = result.classes.size,
                    query = classQuery,
                    appClassesOnly = appClassesOnly,
                    appPkgPrefix = appPkgPrefix,
                    onQueryChange = { classQuery = it },
                    onToggleAppOnly = { appClassesOnly = !appClassesOnly },
                    onOpenClass = onOpenClass
                )
            }

            DecompilerTab.FILES -> {
                FilesTabContent(
                    entries = filteredEntries,
                    query = fileQuery,
                    selectedCategory = selectedCategory,
                    onQueryChange = { fileQuery = it },
                    onSelectCategory = { selectedCategory = it },
                    onOpenEntry = onOpenEntry
                )
            }

            DecompilerTab.STRINGS -> {
                StringsTabContent(
                    strings = searchedStrings,
                    totalStringCount = result.totalStringCount,
                    query = stringQuery,
                    onQueryChange = {
                        stringQuery = it
                        onSearchStrings(it)
                    },
                    onCopy = onCopy
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManifestTabContent(
    result: DecompiledApkResult,
    onCopy: (String, String) -> Unit
) {
    val highlights = result.manifestHighlights
    val manifestChunks = remember(result.manifestXml) { chunkTextByLines(result.manifestXml, 40) }
    val horizontalScrollState = rememberScrollState()
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("decompiler_manifest_tab"),
        contentPadding = PaddingValues(16.dp)
    ) {
        item(key = "manifest_highlights") {
            DiagnosticCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Decoded AndroidManifest.xml",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    )
                    FilledTonalButton(
                        onClick = { onCopy("AndroidManifest.xml", result.manifestXml) },
                        modifier = Modifier.testTag("copy_manifest_xml_button")
                    ) {
                        Icon(AppIcons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy XML")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    highlights.minSdk?.let { StatusPill(text = "minSdk $it", tone = StatusTone.NEUTRAL, icon = null) }
                    highlights.targetSdk?.let { StatusPill(text = "targetSdk $it", tone = StatusTone.INFO, icon = null) }
                    StatusPill(text = "${highlights.permissions.size} permissions", tone = StatusTone.WARNING, icon = null)
                    StatusPill(text = "${highlights.activities.size} activities", tone = StatusTone.POSITIVE, icon = null)
                    StatusPill(text = "${highlights.services.size} services", tone = StatusTone.NEUTRAL, icon = null)
                    StatusPill(text = "${highlights.receivers.size} receivers", tone = StatusTone.NEUTRAL, icon = null)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        itemsIndexed(
            items = manifestChunks,
            key = { idx, _ -> "manifest_chunk_$idx" },
            contentType = { _, _ -> "code_chunk" }
        ) { idx, chunk ->
            Surface(
                shape = when {
                    manifestChunks.size == 1 -> RoundedCornerShape(16.dp)
                    idx == 0 -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                    idx == manifestChunks.lastIndex -> RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
                    else -> RoundedCornerShape(0.dp)
                },
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(horizontalScrollState)
                        .padding(
                            start = 14.dp,
                            end = 14.dp,
                            top = if (idx == 0) 14.dp else 0.dp,
                            bottom = if (idx == manifestChunks.lastIndex) 14.dp else 0.dp
                        )
                ) {
                    SelectionContainer {
                        Text(
                            text = chunk,
                            style = MonoValueStyle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassesTabContent(
    classes: List<DecompiledDexClassSummary>,
    totalClasses: Int,
    query: String,
    appClassesOnly: Boolean,
    appPkgPrefix: String,
    onQueryChange: (String) -> Unit,
    onToggleAppOnly: () -> Unit,
    onOpenClass: (DecompiledDexClassSummary) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search class or package...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Outlined.Clear, contentDescription = "Clear class search")
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("decompiler_class_search")
            )
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = appClassesOnly,
                    onClick = onToggleAppOnly,
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    label = {
                        Text(
                            text = "App pkg ($appPkgPrefix.*)",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("decompiler_filter_app_classes")
                )
                Text(
                    text = "${classes.size} / $totalClasses",
                    style = MonoCaptionStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val shownClasses = remember(classes) { classes.take(800) }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("decompiler_classes_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            itemsIndexed(
                items = shownClasses,
                key = { idx, it -> "${it.dexFileName}:${it.descriptor}_$idx" },
                contentType = { _, _ -> "decompiled_class" }
            ) { idx, cls ->
                val rowShape = ExpressiveGroupShapes.forIndex(idx, shownClasses.size)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape)
                        .minimumInteractiveComponentSize()
                        .clickable { onOpenClass(cls) }
                        .testTag("decompiled_class_${cls.simpleName}"),
                    shape = rowShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = amoledCardBorder(0.5f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cls.simpleName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = cls.packageName,
                                style = MonoCaptionStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusPill(text = cls.dexFileName, tone = StatusTone.NEUTRAL, icon = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = AppIcons.Rounded.ChevronRight,
                            contentDescription = "Decompile ${cls.simpleName}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (classes.size > 800) {
                item(key = "classes_cap_note") {
                    Text(
                        text = "Showing first 800 matching classes. Refine search to narrow results.",
                        style = MonoCaptionStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FilesTabContent(
    entries: List<DecompiledApkEntry>,
    query: String,
    selectedCategory: ApkEntryCategory?,
    onQueryChange: (String) -> Unit,
    onSelectCategory: (ApkEntryCategory?) -> Unit,
    onOpenEntry: (DecompiledApkEntry) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search APK files (res/, lib/, .xml)...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Outlined.Clear, contentDescription = "Clear file search")
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("decompiler_file_search")
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { onSelectCategory(null) },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        label = { Text("All") }
                    )
                }
                items(ApkEntryCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { onSelectCategory(if (selectedCategory == cat) null else cat) },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        label = { Text(cat.label) }
                    )
                }
            }
        }

        val shownEntries = remember(entries) { entries.take(800) }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("decompiler_files_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            itemsIndexed(
                items = shownEntries,
                key = { idx, it -> "${it.path}_$idx" },
                contentType = { _, _ -> "decompiled_entry" }
            ) { idx, entry ->
                val rowShape = ExpressiveGroupShapes.forIndex(idx, shownEntries.size)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape)
                        .minimumInteractiveComponentSize()
                        .clickable { onOpenEntry(entry) }
                        .testTag("decompiled_entry_${entry.path.substringAfterLast('/')}"),
                    shape = rowShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = amoledCardBorder(0.5f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AppIcons.Outlined.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.path,
                                style = MonoCaptionStyle,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${entry.category.label} · ${FormatUtils.formatBytesBinary(entry.uncompressedSize)} (zip ${FormatUtils.formatBytesBinary(entry.compressedSize)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = AppIcons.Rounded.ChevronRight,
                            contentDescription = "Inspect ${entry.path}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StringsTabContent(
    strings: List<String>,
    totalStringCount: Int,
    query: String,
    onQueryChange: (String) -> Unit,
    onCopy: (String, String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search $totalStringCount DEX strings (URLs, keys, tags)...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Outlined.Clear, contentDescription = "Clear string search")
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("decompiler_string_search")
            )
            Text(
                text = "Showing ${strings.size} of $totalStringCount DEX strings · Tap to copy",
                style = MonoCaptionStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("decompiler_strings_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            itemsIndexed(
                items = strings,
                key = { idx, value -> "${idx}_$value" },
                contentType = { _, _ -> "dex_string" }
            ) { idx, value ->
                val rowShape = ExpressiveGroupShapes.forIndex(idx, strings.size)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape)
                        .minimumInteractiveComponentSize()
                        .clickable { onCopy("DEX String", value) },
                    shape = rowShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = amoledCardBorder(0.5f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = value,
                            style = MonoCaptionStyle,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = AppIcons.Outlined.ContentCopy,
                            contentDescription = "Copy string",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DecompiledClassViewer(
    source: DecompiledClassSource,
    onBack: () -> Unit,
    onCopy: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSmali by rememberSaveable(source.summary.descriptor) { mutableStateOf(false) }
    val codeText = if (showSmali) source.smaliCode else source.javaPseudocode

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("decompiled_class_viewer"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("close_decompiled_class_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to classes")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = source.summary.simpleName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${source.summary.packageName} · ${source.methods.size} methods · ${source.fields.size} fields",
                    style = MonoCaptionStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = { onCopy(source.summary.simpleName, codeText) },
                modifier = Modifier.testTag("copy_decompiled_class_button")
            ) {
                Icon(AppIcons.Outlined.ContentCopy, contentDescription = "Copy class source")
            }
        }

        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = !showSmali,
                onClick = { showSmali = false },
                shape = CircleShape,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                label = { Text("Java Pseudocode") },
                modifier = Modifier.testTag("class_mode_java")
            )
            FilterChip(
                selected = showSmali,
                onClick = { showSmali = true },
                shape = CircleShape,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                label = { Text("Dalvik Smali") },
                modifier = Modifier.testTag("class_mode_smali")
            )
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = amoledCardBorder(0.6f),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            ChunkedCodeViewerBody(text = codeText)
        }
    }
}

@Composable
private fun DecompiledEntryPreviewViewer(
    preview: DecompiledEntryPreview,
    onBack: () -> Unit,
    onCopy: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("decompiled_entry_viewer"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("close_entry_preview_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to files")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = preview.path.substringAfterLast('/'),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = preview.path,
                    style = MonoCaptionStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = { onCopy(preview.path, preview.content) },
                modifier = Modifier.testTag("copy_entry_preview_button")
            ) {
                Icon(AppIcons.Outlined.ContentCopy, contentDescription = "Copy file content")
            }
        }

        if (preview.isDecodedXml || preview.truncated) {
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (preview.isDecodedXml) {
                    StatusPill(text = "Decoded Binary XML", tone = StatusTone.POSITIVE, icon = null)
                }
                if (preview.truncated) {
                    StatusPill(text = "Preview Truncated", tone = StatusTone.WARNING, icon = null)
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = amoledCardBorder(),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            ChunkedCodeViewerBody(text = preview.content)
        }
    }
}

@Composable
private fun ChunkedCodeViewerBody(
    text: String,
    modifier: Modifier = Modifier
) {
    val chunks = remember(text) { chunkTextByLines(text, 40) }
    val horizontalScrollState = rememberScrollState()
    Box(
        modifier = modifier
            .fillMaxSize()
            .horizontalScroll(horizontalScrollState)
    ) {
        SelectionContainer {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp)
            ) {
                itemsIndexed(
                    items = chunks,
                    key = { idx, _ -> idx },
                    contentType = { _, _ -> "code_chunk" }
                ) { _, chunk ->
                    Text(
                        text = chunk,
                        style = MonoValueStyle,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

private fun filterClasses(
    classes: List<DecompiledDexClassSummary>,
    query: String,
    appClassesOnly: Boolean,
    appPkgPrefix: String
): List<DecompiledDexClassSummary> {
    if (!appClassesOnly && query.isBlank()) return classes
    return classes.filter { cls ->
        val matchesScope = !appClassesOnly || cls.className.startsWith(appPkgPrefix)
        val matchesQuery = query.isBlank() ||
            cls.className.contains(query, ignoreCase = true) ||
            cls.dexFileName.contains(query, ignoreCase = true)
        matchesScope && matchesQuery
    }
}

private fun filterEntries(
    entries: List<DecompiledApkEntry>,
    query: String,
    selectedCategory: ApkEntryCategory?
): List<DecompiledApkEntry> {
    if (selectedCategory == null && query.isBlank()) return entries
    return entries.filter { entry ->
        val matchesCat = selectedCategory == null || entry.category == selectedCategory
        val matchesQuery = query.isBlank() || entry.path.contains(query, ignoreCase = true)
        matchesCat && matchesQuery
    }
}

private fun chunkTextByLines(text: String, linesPerChunk: Int): List<String> {
    if (text.isEmpty()) return listOf("")
    val chunks = mutableListOf<String>()
    val sb = StringBuilder(2048)
    var lineCount = 0
    var start = 0
    while (start < text.length) {
        val nl = text.indexOf('\n', start)
        if (nl == -1) {
            sb.append(text, start, text.length)
            start = text.length
        } else {
            sb.append(text, start, nl + 1)
            start = nl + 1
        }
        lineCount++
        if (lineCount >= linesPerChunk && start < text.length) {
            chunks.add(sb.toString().trimEnd('\n'))
            sb.setLength(0)
            lineCount = 0
        }
    }
    if (sb.isNotEmpty() || chunks.isEmpty()) {
        chunks.add(sb.toString().trimEnd('\n'))
    }
    return chunks
}
