package com.example.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.SystemInfo
import com.example.ui.components.ExpandableDiagnosticCard
import com.example.ui.components.SpecRowItem
import com.example.ui.theme.pressableScale

@Composable
fun SystemScreen(
    system: SystemInfo,
    onCopy: (String, String) -> Unit,
    onNavigateToIntegrity: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("system_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Dedicated Android Integrity Check Entry Card
        item(key = "integrity_entry", contentType = "integrity_entry") {
            val integrityInteraction = remember { MutableInteractionSource() }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem()
                    .pressableScale(interactionSource = integrityInteraction)
                    .clip(MaterialTheme.shapes.extraLarge)
                    .clickable(
                        interactionSource = integrityInteraction,
                        indication = ripple(),
                        onClick = onNavigateToIntegrity
                    )
                    .minimumInteractiveComponentSize()
                    .testTag("system_integrity_card"),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Android Integrity Check",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Inspect Play Protect, Mainline, Verified Boot, Bootloader & Play Integrity API",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Open Android Integrity Check",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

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
