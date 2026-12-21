package com.example.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.OverviewCustomizationConfig
import com.example.model.SystemInfo
import com.example.ui.components.DraggableVerticalCardSlot
import com.example.ui.components.ExpandableDiagnosticCard
import com.example.ui.components.SpecRowItem
import com.example.ui.components.amoledCardBorder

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

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("system_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        itemsIndexed(
            items = orderedKeys,
            key = { _, key -> key },
            contentType = { _, key -> if (key == "apps_analyzer_entry") "apps_entry" else "system_category" }
        ) { index, key ->
            val orderIdx = systemCategoryOrder.indexOf(key).takeIf { it >= 0 } ?: index
            if (key == "apps_analyzer_entry" && onOpenAppsAnalyzer != null) {
                DraggableVerticalCardSlot(
                    itemKey = "system_apps_analyzer",
                    label = stringResource(R.string.screen_apps_analyzer),
                    index = orderIdx,
                    itemCount = systemCategoryOrder.size,
                    isEditMode = isEditMode,
                    onEnterEditMode = onEnterEditMode,
                    onMove = onReorderSystemCategory,
                    spacingDp = 14.dp,
                    modifier = if (isEditMode) Modifier.animateItem() else Modifier
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.large)
                            .clickable(onClick = onOpenAppsAnalyzer)
                            .minimumInteractiveComponentSize()
                            .testTag("system_apps_analyzer_card"),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        border = amoledCardBorder()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Apps,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.screen_apps_analyzer),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Permissions, revoke toggles, APK certificates & extraction",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = stringResource(R.string.screen_apps_analyzer),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                val category = categoryById[key] ?: return@itemsIndexed
                DraggableVerticalCardSlot(
                    itemKey = "system_${category.id}",
                    label = category.title,
                    index = orderIdx,
                    itemCount = systemCategoryOrder.size,
                    isEditMode = isEditMode,
                    onEnterEditMode = onEnterEditMode,
                    onMove = onReorderSystemCategory,
                    spacingDp = 14.dp,
                    modifier = if (isEditMode) Modifier.animateItem() else Modifier
                ) {
                    ExpandableDiagnosticCard(
                        title = category.title,
                        subtitle = category.subtitle,
                        icon = iconForSystemCategory(category.id),
                        initiallyExpanded = index < 2,
                        testTag = "system_category_${category.id}"
                    ) {
                        category.items.forEachIndexed { rowIdx, row ->
                            SpecRowItem(
                                row = row,
                                onCopy = onCopy,
                                showDivider = rowIdx < category.items.lastIndex
                            )
                        }
                    }
                }
            }
        }

        item(key = "bottom_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

private fun iconForSystemCategory(id: String): ImageVector = when (id) {
    "os_build" -> Icons.Outlined.Android
    "device_identity" -> Icons.Outlined.Devices
    "kernel_boot" -> Icons.Outlined.Build
    "google_services" -> Icons.Outlined.CloudQueue
    else -> Icons.Outlined.Android
}
