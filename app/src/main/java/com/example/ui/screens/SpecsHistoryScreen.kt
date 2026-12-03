package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppPreferences
import com.example.model.CheckStatus
import com.example.model.DisplayHardwareInfo
import com.example.model.ScanSnapshot
import com.example.ui.SysPulseUiState
import com.example.ui.components.TelemetryRow
import com.example.ui.components.TelemetrySectionCard
import com.example.ui.components.statusColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SpecsHistoryScreen(
    uiState: SysPulseUiState,
    onUpdatePreferences: (AppPreferences) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hardware = uiState.report?.hardwareInfo

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 980.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ScanHistoryCard(
                    snapshots = uiState.scanHistory,
                    onClearHistory = onClearHistory
                )
            }

            if (hardware != null) {
                item {
                    HardwareSpecsCard(hardware = hardware)
                }
            }

            item {
                EnvironmentPreferencesCard(
                    preferences = uiState.preferences,
                    onUpdatePreferences = onUpdatePreferences
                )
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ScanHistoryCard(
    snapshots: List<ScanSnapshot>,
    onClearHistory: () -> Unit
) {
    TelemetrySectionCard(
        title = "Environment Check History",
        subtitle = if (snapshots.isEmpty()) "No saved snapshots yet" else "Last ${snapshots.size} diagnostic runs",
        icon = Icons.Filled.History
    ) {
        if (snapshots.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "No saved scan history",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Run an environment check on the first tab to record device health snapshots over time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                snapshots.take(8).forEach { snap ->
                    val status = when {
                        snap.score >= 85 -> CheckStatus.OPTIMAL
                        snap.score >= 60 -> CheckStatus.ATTENTION
                        else -> CheckStatus.CRITICAL
                    }
                    val dateStr = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
                        .format(Date(snap.timestampMs))
                    val badgeColor = statusColor(status)

                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$dateStr • Android ${snap.osVersion}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "%.1f GB storage free • %.1f GB RAM free • %d%% battery • %d/%d checks",
                                        snap.freeStorageGb,
                                        snap.availableRamGb,
                                        snap.batteryLevel,
                                        snap.passedChecks,
                                        snap.totalChecks
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = badgeColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "${snap.score}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = badgeColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onClearHistory,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("clear_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = " ${stringResource(R.string.clear_history)}",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HardwareSpecsCard(hardware: DisplayHardwareInfo) {
    TelemetrySectionCard(
        title = "Hardware & Display Matrix",
        subtitle = "${hardware.manufacturer} ${hardware.model}",
        icon = Icons.Filled.DeveloperBoard
    ) {
        TelemetryRow("Manufacturer", hardware.manufacturer)
        TelemetryRow("Model / Brand", "${hardware.model} (${hardware.brand})")
        TelemetryRow("Board / Hardware", "${hardware.board} / ${hardware.hardware}")
        TelemetryRow("CPU Cores", "${hardware.cpuCores} logical cores")
        TelemetryRow("Display Resolution", "${hardware.screenWidthPx} × ${hardware.screenHeightPx} px")
        TelemetryRow("Density / Refresh", "${hardware.densityDpi} dpi • ${hardware.refreshRateHz.toInt()} Hz")

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            modifier = Modifier.padding(vertical = 4.dp)
        )

        Text(
            text = "Hardware Capabilities",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            hardware.systemFeatures.forEach { feat ->
                val container = if (feat.available) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                }
                val content = if (feat.available) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = container,
                    border = BorderStroke(
                        1.dp,
                        if (feat.available) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (feat.available) Icons.Filled.Check else Icons.Filled.Close,
                            contentDescription = null,
                            tint = content,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = feat.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = content
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EnvironmentPreferencesCard(
    preferences: AppPreferences,
    onUpdatePreferences: (AppPreferences) -> Unit
) {
    val storageOptions = listOf(1, 2, 5)

    TelemetrySectionCard(
        title = "Diagnostic Thresholds & Theme",
        subtitle = "Saved locally on device",
        icon = Icons.Filled.Tune
    ) {
        PreferenceToggleRow(
            title = "Auto-Check on Launch",
            description = "Run a full environment readiness scan automatically when SysPulse opens.",
            checked = preferences.autoScanOnLaunch,
            testTag = "pref_auto_scan_switch",
            onCheckedChange = {
                onUpdatePreferences(preferences.copy(autoScanOnLaunch = it))
            }
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Minimum Free Storage Target for Updates",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Flags storage readiness if free space falls below this threshold.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                storageOptions.forEachIndexed { index, gb ->
                    SegmentedButton(
                        selected = preferences.minFreeStorageGb == gb,
                        onClick = {
                            onUpdatePreferences(preferences.copy(minFreeStorageGb = gb))
                        },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = storageOptions.size
                        ),
                        modifier = Modifier.testTag("storage_threshold_${gb}gb")
                    ) {
                        Text("$gb GB")
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        PreferenceToggleRow(
            title = "Flag Legacy Target SDK Apps",
            description = "Highlight installed apps targeting Android API 32 or lower in the Software Audit.",
            checked = preferences.flagLegacyTargetSdk,
            testTag = "pref_flag_legacy_switch",
            onCheckedChange = {
                onUpdatePreferences(preferences.copy(flagLegacyTargetSdk = it))
            }
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        PreferenceToggleRow(
            title = "Dynamic Wallpaper Colors",
            description = "Use Android 12+ system wallpaper palette instead of SysPulse Telemetry colors.",
            checked = preferences.useDynamicColor,
            testTag = "pref_dynamic_color_switch",
            onCheckedChange = {
                onUpdatePreferences(preferences.copy(useDynamicColor = it))
            }
        )
    }
}

@Composable
private fun PreferenceToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
