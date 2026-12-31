package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.OverviewCustomizationConfig
import com.example.model.SystemInfo
import com.example.ui.components.BonnetMaterialShapes
import com.example.ui.components.DiagnosticActionCard
import com.example.ui.components.DraggableVerticalCardSlot
import com.example.ui.components.ExpandableDiagnosticCard
import com.example.ui.components.ExpressiveSpecGroup
import com.example.ui.components.ProvideVerticalReorderState
import com.example.ui.components.verticalReorderContainer
import com.example.ui.theme.AppIcons
import com.example.ui.theme.LocalIsAmoledTheme

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SystemScreen(
    system: SystemInfo,
    onCopy: (String, String) -> Unit,
    onOpenAppsAnalyzer: (() -> Unit)? = null,
    isEditMode: Boolean = false,
    onEnterEditMode: () -> Unit = {},
    systemCategoryOrder: List<String> = OverviewCustomizationConfig.DEFAULT_SYSTEM_CATEGORY_ORDER,
    onReorderSystemCategory: (from: Int, to: Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val categoryById = remember(system.categories) { system.categories.associateBy { it.id } }
    val orderedKeys = remember(systemCategoryOrder, system.categories, onOpenAppsAnalyzer) {
        val known = buildList {
            if (onOpenAppsAnalyzer != null) add("apps_analyzer_entry")
            system.categories.forEach { add(it.id) }
        }
        val merged = systemCategoryOrder.filter { it in known }.toMutableList()
        known.forEach { if (it !in merged) merged.add(it) }
        merged
    }

    val listState = rememberLazyListState()
    ProvideVerticalReorderState(listState = listState) { verticalReorderState ->
        LazyColumn(
            state = listState,
            userScrollEnabled = !verticalReorderState.isDragging,
            modifier = modifier
                .fillMaxSize()
                .verticalReorderContainer(verticalReorderState)
                .testTag("system_screen_list"),
            contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        itemsIndexed(
            items = orderedKeys,
            key = { _, key -> key },
            contentType = { _, key -> if (key == "apps_analyzer_entry") "apps_entry" else "system_category" }
        ) { index, key ->
            val mappedMove: (Int, Int) -> Unit = remember(orderedKeys, systemCategoryOrder, onReorderSystemCategory) {
                { fromIdx, toIdx ->
                    val fromKey = orderedKeys.getOrNull(fromIdx)
                    val toKey = orderedKeys.getOrNull(toIdx)
                    val targetFrom = if (fromKey != null) systemCategoryOrder.indexOf(fromKey) else -1
                    val targetTo = if (toKey != null) systemCategoryOrder.indexOf(toKey) else -1
                    if (targetFrom >= 0 && targetTo >= 0) {
                        onReorderSystemCategory(targetFrom, targetTo)
                    } else {
                        onReorderSystemCategory(fromIdx, toIdx)
                    }
                }
            }
            if (key == "apps_analyzer_entry" && onOpenAppsAnalyzer != null) {
                val scheme = MaterialTheme.colorScheme
                val isAmoled = LocalIsAmoledTheme.current
                DraggableVerticalCardSlot(
                    itemKey = "system_apps_analyzer",
                    label = stringResource(R.string.screen_apps_analyzer),
                    index = index,
                    itemCount = orderedKeys.size,
                    isEditMode = isEditMode,
                    onEnterEditMode = onEnterEditMode,
                    onMove = mappedMove,
                    spacingDp = 14.dp
                ) {
                    val appsTitle = stringResource(R.string.screen_apps_analyzer)
                    DiagnosticActionCard(
                        title = appsTitle,
                        subtitle = "Permissions, revoke toggles, APK certificates & decompiler",
                        icon = AppIcons.Outlined.Apps,
                        containerColor = if (isAmoled) scheme.surfaceContainerLow else scheme.primaryContainer.copy(alpha = 0.48f),
                        iconShape = BonnetMaterialShapes.SoftBurst.toShape(),
                        iconContainerColor = scheme.primaryContainer,
                        iconTint = scheme.onPrimaryContainer,
                        onClick = onOpenAppsAnalyzer,
                        testTag = "system_apps_analyzer_card",
                        trailing = {
                            Icon(
                                imageVector = AppIcons.Rounded.ChevronRight,
                                contentDescription = appsTitle,
                                tint = scheme.onSurfaceVariant
                            )
                        }
                    )
                }
            } else {
                val category = categoryById[key] ?: return@itemsIndexed
                val scheme = MaterialTheme.colorScheme
                val (badgeShape, badgeBg, badgeFg) = when (category.id) {
                    "os_build" -> Triple(BonnetMaterialShapes.Cookie9.toShape(), scheme.primaryContainer, scheme.onPrimaryContainer)
                    "device_identity" -> Triple(BonnetMaterialShapes.Clover4.toShape(), scheme.secondaryContainer, scheme.onSecondaryContainer)
                    "kernel_boot" -> Triple(BonnetMaterialShapes.Sunny.toShape(), scheme.tertiaryContainer, scheme.onTertiaryContainer)
                    else -> Triple(BonnetMaterialShapes.Arch.toShape(), scheme.secondaryContainer, scheme.onSecondaryContainer)
                }
                DraggableVerticalCardSlot(
                    itemKey = "system_${category.id}",
                    label = category.title,
                    index = index,
                    itemCount = orderedKeys.size,
                    isEditMode = isEditMode,
                    onEnterEditMode = onEnterEditMode,
                    onMove = mappedMove,
                    spacingDp = 14.dp
                ) {
                    ExpandableDiagnosticCard(
                        title = category.title,
                        subtitle = category.subtitle,
                        icon = iconForSystemCategory(category.id),
                        iconShape = badgeShape,
                        iconContainerColor = badgeBg,
                        iconTint = badgeFg,
                        initiallyExpanded = index < 2,
                        testTag = "system_category_${category.id}"
                    ) {
                        ExpressiveSpecGroup(
                            rows = category.items,
                            onCopy = onCopy,
                            tileColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    }
                }
            }
        }

            item(key = "bottom_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

private fun iconForSystemCategory(id: String): ImageVector = when (id) {
    "os_build" -> AppIcons.Outlined.Android
    "device_identity" -> AppIcons.Outlined.Devices
    "kernel_boot" -> Icons.Outlined.Build
    "google_services" -> AppIcons.Outlined.CloudQueue
    else -> AppIcons.Outlined.Android
}
