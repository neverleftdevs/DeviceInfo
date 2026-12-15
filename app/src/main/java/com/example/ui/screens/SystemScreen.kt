package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.SystemInfo
import com.example.ui.components.ExpandableDiagnosticCard
import com.example.ui.components.SpecRowItem

@Composable
fun SystemScreen(
    system: SystemInfo,
    onCopy: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("system_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        itemsIndexed(
            items = system.categories,
            key = { _, cat -> cat.id },
            contentType = { _, _ -> "system_category" }
        ) { index, category ->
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
