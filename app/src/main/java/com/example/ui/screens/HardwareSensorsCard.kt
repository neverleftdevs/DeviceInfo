package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.SensorDetail
import com.example.model.SpecRow
import com.example.model.StatusTone
import com.example.ui.components.DiagnosticCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SpecRowItem
import com.example.ui.components.StatusPill
import com.example.ui.components.amoledCardBorder
import com.example.ui.theme.AnimatedExpandChevron
import com.example.ui.theme.DeviceInfoMotion
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.pressableScale
import com.example.ui.theme.rememberReducedMotionEnabled
import java.util.Locale

@Composable
fun SensorsSectionCard(
    totalCount: Int,
    filteredSensors: List<SensorDetail>,
    sensorQuery: String,
    onSensorQueryChange: (String) -> Unit,
    onCopy: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()

    DiagnosticCard(
        modifier = modifier
            .animateContentSize(DeviceInfoMotion.expandSizeSpec())
            .testTag("hardware_sensors_card")
    ) {
        SectionHeader(
            title = "Sensors",
            subtitle = "$totalCount hardware & composite sensors detected",
            icon = Icons.Outlined.Sensors,
            trailing = {
                StatusPill(
                    text = "$totalCount total",
                    tone = StatusTone.INFO
                )
            }
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = sensorQuery,
            onValueChange = onSensorQueryChange,
            placeholder = { Text("Filter by sensor name, type, or vendor") },
            leadingIcon = {
                Icon(imageVector = Icons.Outlined.Search, contentDescription = null)
            },
            trailingIcon = {
                AnimatedVisibility(
                    visible = sensorQuery.isNotEmpty(),
                    enter = fadeIn() + scaleIn(initialScale = 0.8f),
                    exit = fadeOut() + scaleOut(targetScale = 0.8f)
                ) {
                    IconButton(onClick = { onSensorQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Clear sensor search"
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sensor_search_input")
        )
        Spacer(modifier = Modifier.height(12.dp))
        if (filteredSensors.isEmpty()) {
            Text(
                text = if (sensorQuery.isBlank()) {
                    "No sensors reported by Android SensorManager."
                } else {
                    "No sensors match \"$sensorQuery\"."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                filteredSensors.forEachIndexed { index, sensor ->
                    val stableKey = "${sensor.rawType}_${sensor.rawName}_${sensor.isWakeUp}_$index"
                    key(stableKey) {
                        SensorEntryCard(
                            sensor = sensor,
                            onCopy = onCopy,
                            itemKey = stableKey
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SensorEntryCard(
    sensor: SensorDetail,
    onCopy: (String, String) -> Unit,
    itemKey: String = "${sensor.rawType}_${sensor.rawName}_${sensor.isWakeUp}"
) {
    val reducedMotion = rememberReducedMotionEnabled()
    var detailsExpanded by rememberSaveable(itemKey) { mutableStateOf(false) }
    val toggleInteractionSource = remember { MutableInteractionSource() }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sensor_entry_card"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = amoledCardBorder(0.55f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Text(
                text = sensor.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = sensor.vendor,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SensorMetaChip(text = "v${sensor.version}")
                SensorMetaChip(text = String.format(Locale.US, "%.2f mA", sensor.powerMa))
                if (sensor.isWakeUp) {
                    SensorMetaChip(
                        text = "Wake-up",
                        highlighted = true
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pressableScale(interactionSource = toggleInteractionSource, pressedScale = 0.99f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(
                        interactionSource = toggleInteractionSource,
                        indication = ripple(),
                        onClick = { detailsExpanded = !detailsExpanded }
                    )
                    .minimumInteractiveComponentSize()
                    .padding(horizontal = 4.dp, vertical = 6.dp)
                    .testTag("sensor_technical_details_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Technical details",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                AnimatedExpandChevron(
                    expanded = detailsExpanded,
                    contentDescription = if (detailsExpanded) {
                        "Hide technical details for ${sensor.displayName}"
                    } else {
                        "Show technical details for ${sensor.displayName}"
                    },
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(
                visible = detailsExpanded,
                enter = DeviceInfoMotion.expandEnter(reducedMotion),
                exit = DeviceInfoMotion.expandExit(reducedMotion)
            ) {
                val detailRows = remember(sensor) {
                    listOf(
                        SpecRow("Raw Name", sensor.rawName, isMonospace = true),
                        SpecRow(
                            "String Type",
                            sensor.stringType ?: "Unavailable",
                            isMonospace = sensor.stringType != null
                        ),
                        SpecRow("Type ID", sensor.rawType.toString(), isMonospace = true),
                        SpecRow(
                            "Resolution",
                            formatSensorMetric(sensor.resolution),
                            isMonospace = true
                        ),
                        SpecRow(
                            "Max Range",
                            formatSensorMetric(sensor.maxRange),
                            isMonospace = true
                        )
                    )
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = amoledCardBorder(0.55f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        detailRows.forEachIndexed { idx, row ->
                            SpecRowItem(
                                row = row,
                                onCopy = onCopy,
                                showDivider = idx < detailRows.lastIndex
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SensorMetaChip(
    text: String,
    highlighted: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        }
    ) {
        Text(
            text = text,
            style = MonoCaptionStyle,
            color = if (highlighted) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

private fun formatSensorMetric(value: Float): String {
    return if (value == value.toLong().toFloat()) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.4g", value)
    }
}
