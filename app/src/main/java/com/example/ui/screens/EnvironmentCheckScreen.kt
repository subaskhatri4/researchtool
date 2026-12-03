package com.example.ui.screens

import android.text.format.Formatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemSecurityUpdateGood
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CheckStatus
import com.example.model.EnvironmentReport
import com.example.model.ReadinessCheckItem
import com.example.ui.SysPulseUiState
import com.example.ui.components.ReadinessScoreGauge
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryRow
import com.example.ui.components.TelemetrySectionCard
import com.example.ui.components.UsageBarMetric
import com.example.ui.components.statusColor
import com.example.ui.theme.CyanBright
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.SlateVoid
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EnvironmentCheckScreen(
    uiState: SysPulseUiState,
    onRunCheck: () -> Unit,
    onShareReport: () -> Unit,
    onNavigateToUpdates: () -> Unit,
    modifier: Modifier = Modifier
) {
    val report = uiState.report

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 680.dp

        Box(
            modifier = Modifier.fillMaxSize(),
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
                    HeroDiagnosticCard(
                        report = report,
                        isScanning = uiState.isScanning,
                        scanProgress = uiState.scanProgress,
                        scanStageLabel = uiState.scanStageLabel,
                        onRunCheck = onRunCheck,
                        onShareReport = onShareReport,
                        onNavigateToUpdates = onNavigateToUpdates
                    )
                }

                if (report != null) {
                    item {
                        ReadinessChecklistSection(items = report.readinessChecklist)
                    }

                    if (isWide) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                OsEnvironmentCard(
                                    report = report,
                                    modifier = Modifier.weight(1f)
                                )
                                StorageMemoryCard(
                                    report = report,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                PowerThermalCard(
                                    report = report,
                                    modifier = Modifier.weight(1f)
                                )
                                NetworkSecurityCard(
                                    report = report,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        item { OsEnvironmentCard(report = report) }
                        item { StorageMemoryCard(report = report) }
                        item { PowerThermalCard(report = report) }
                        item { NetworkSecurityCard(report = report) }
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun HeroDiagnosticCard(
    report: EnvironmentReport?,
    isScanning: Boolean,
    scanProgress: Float,
    scanStageLabel: String,
    onRunCheck: () -> Unit,
    onShareReport: () -> Unit,
    onNavigateToUpdates: () -> Unit
) {
    val score = report?.overallScore ?: 0
    val status = report?.overallStatus ?: CheckStatus.OPTIMAL
    val lastScanText = report?.let {
        SimpleDateFormat("MMM d, HH:mm:ss", Locale.getDefault()).format(Date(it.scannedAtMs))
    } ?: "Pending initial scan"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_diagnostic_card"),
        shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(1.dp, SlateBorder),
        colors = CardDefaults.cardColors(containerColor = SlateVoid)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_env_hero),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.42f,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                SlateVoid.copy(alpha = 0.72f),
                                SlateVoid.copy(alpha = 0.92f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (report != null) {
                                "${report.hardwareInfo.manufacturer} ${report.hardwareInfo.model}"
                            } else {
                                "Device Environment"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = SlateTextPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Last checked: $lastScanText",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateTextSecondary
                        )
                    }
                    if (report != null && !isScanning) {
                        StatusBadge(status = status)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    ReadinessScoreGauge(
                        score = score,
                        status = status,
                        isScanning = isScanning,
                        scanProgress = scanProgress
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val passed = report?.readinessChecklist?.count {
                            it.status == CheckStatus.OPTIMAL
                        } ?: 0
                        val total = report?.readinessChecklist?.size ?: 7

                        Text(
                            text = when {
                                isScanning -> scanStageLabel
                                status == CheckStatus.OPTIMAL -> "Environment Ready for Updates"
                                status == CheckStatus.ATTENTION -> "Minor Pre-Update Checks Flagged"
                                else -> "Resolve Critical Checks Before Updating"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = SlateTextPrimary
                        )
                        Text(
                            text = if (isScanning) {
                                "Probing kernel, storage, thermal, and runtime packages…"
                            } else {
                                "$passed of $total system readiness checks passed."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateTextSecondary
                        )

                        AnimatedVisibility(
                            visible = isScanning,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            LinearProgressIndicator(
                                progress = { scanProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = CyanBright,
                                trackColor = Color.White.copy(alpha = 0.14f)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onRunCheck,
                            enabled = !isScanning,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanBright,
                                contentColor = SlateVoid
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("run_environment_check_button")
                        ) {
                            Icon(
                                imageVector = if (report == null) Icons.Filled.PlayArrow else Icons.Filled.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when {
                                    isScanning -> "Scanning…"
                                    report == null -> stringResource(R.string.run_check)
                                    else -> stringResource(R.string.recheck)
                                },
                                maxLines = 1
                            )
                        }

                        FilledTonalIconButton(
                            onClick = onShareReport,
                            enabled = report != null && !isScanning,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = Color.White.copy(alpha = 0.12f),
                                contentColor = SlateTextPrimary
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("share_report_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = stringResource(R.string.share_report)
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onNavigateToUpdates,
                        border = BorderStroke(1.dp, CyanBright.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanBright),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("go_to_updates_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SystemSecurityUpdateGood,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Software Update Center", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadinessChecklistSection(items: List<ReadinessCheckItem>) {
    TelemetrySectionCard(
        title = "Update Pre-Flight Checklist",
        subtitle = "7 live environment gates verified locally",
        icon = Icons.Filled.SystemSecurityUpdateGood
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items.forEach { item ->
                val tint = statusColor(item.status)
                val icon = when (item.status) {
                    CheckStatus.OPTIMAL -> Icons.Filled.CheckCircle
                    CheckStatus.ATTENTION -> Icons.Filled.Warning
                    CheckStatus.CRITICAL -> Icons.Filled.Error
                }

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checklist_item_${item.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = item.status.name,
                            tint = tint,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = item.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                text = item.category.uppercase(Locale.US),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OsEnvironmentCard(
    report: EnvironmentReport,
    modifier: Modifier = Modifier
) {
    val os = report.osInfo
    TelemetrySectionCard(
        title = "OS & Security Baseline",
        subtitle = "Android ${os.androidVersion} • API ${os.apiLevel}",
        icon = Icons.Filled.Security,
        status = os.securityPatchStatus,
        modifier = modifier
    ) {
        TelemetryRow("Android Release", "${os.androidVersion} (${os.codename})")
        TelemetryRow("API Level", "SDK ${os.apiLevel}")
        TelemetryRow("Security Patch", os.securityPatch)
        TelemetryRow("Build ID", os.buildId)
        TelemetryRow("CPU ABIs", os.supportedAbis)
        TelemetryRow("Kernel", os.kernelVersion)
        TelemetryRow("Bootloader", os.bootloader)
    }
}

@Composable
private fun StorageMemoryCard(
    report: EnvironmentReport,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sm = report.storageMemory
    val combinedStatus = when {
        sm.storageStatus == CheckStatus.CRITICAL || sm.memoryStatus == CheckStatus.CRITICAL ->
            CheckStatus.CRITICAL
        sm.storageStatus == CheckStatus.ATTENTION || sm.memoryStatus == CheckStatus.ATTENTION ->
            CheckStatus.ATTENTION
        else -> CheckStatus.OPTIMAL
    }

    TelemetrySectionCard(
        title = "Storage & Memory",
        subtitle = if (sm.isLowMemory) "Low memory flag active" else "Capacity healthy",
        icon = Icons.Filled.Memory,
        status = combinedStatus,
        modifier = modifier
    ) {
        UsageBarMetric(
            title = "Internal Storage",
            usedLabel = "${Formatter.formatShortFileSize(context, sm.usedStorageBytes)} used of ${
                Formatter.formatShortFileSize(context, sm.totalStorageBytes)
            }",
            freeLabel = "${Formatter.formatShortFileSize(context, sm.availableStorageBytes)} free",
            usedRatio = sm.storageUsedRatio,
            status = sm.storageStatus
        )
        Spacer(modifier = Modifier.height(4.dp))
        UsageBarMetric(
            title = "System RAM",
            usedLabel = "${Formatter.formatShortFileSize(context, sm.usedRamBytes)} active of ${
                Formatter.formatShortFileSize(context, sm.totalRamBytes)
            }",
            freeLabel = "${Formatter.formatShortFileSize(context, sm.availableRamBytes)} free",
            usedRatio = sm.ramUsedRatio,
            status = sm.memoryStatus
        )
    }
}

@Composable
private fun PowerThermalCard(
    report: EnvironmentReport,
    modifier: Modifier = Modifier
) {
    val pt = report.powerThermal
    TelemetrySectionCard(
        title = "Power & Thermal",
        subtitle = "${pt.batteryLevel}% • ${pt.chargeSource}",
        icon = Icons.Filled.BatteryChargingFull,
        status = pt.powerStatus,
        modifier = modifier
    ) {
        TelemetryRow("Battery Level", "${pt.batteryLevel}% (${if (pt.isCharging) "Charging" else "Discharging"})")
        TelemetryRow("Power Source", pt.chargeSource)
        TelemetryRow("Battery Health", pt.batteryHealth)
        TelemetryRow("Temperature", String.format(Locale.US, "%.1f °C", pt.temperatureCelsius))
        TelemetryRow("Voltage", if (pt.voltageMv > 0) "${pt.voltageMv} mV" else "N/A")
        TelemetryRow("Thermal State", pt.thermalStatusLabel)
    }
}

@Composable
private fun NetworkSecurityCard(
    report: EnvironmentReport,
    modifier: Modifier = Modifier
) {
    val ns = report.networkSecurity
    val bandwidthLabel = when {
        !ns.isConnected || ns.downstreamKbps <= 0 -> "N/A"
        ns.downstreamKbps >= 1000 -> String.format(Locale.US, "%.1f Mbps", ns.downstreamKbps / 1000.0)
        else -> "${ns.downstreamKbps} Kbps"
    }
    TelemetrySectionCard(
        title = "Network & Security",
        subtitle = ns.transportLabel,
        icon = Icons.Filled.NetworkCheck,
        status = ns.networkStatus,
        modifier = modifier
    ) {
        TelemetryRow("Transport", ns.transportLabel)
        TelemetryRow("Internet Validated", if (!ns.isConnected) "Offline" else if (ns.isValidated) "Verified" else "Unverified")
        TelemetryRow("Metered Link", if (!ns.isConnected) "N/A" else if (ns.isMetered) "Metered" else "Unmetered")
        TelemetryRow("Downlink Cap", bandwidthLabel)
        TelemetryRow("VPN Tunnel", if (ns.vpnActive) "Active" else "Inactive")
        TelemetryRow("Device Lock", if (ns.isDeviceSecure) "Protected" else "Unprotected")
        TelemetryRow("USB Debugging", if (ns.isAdbEnabled) "Enabled" else "Disabled")
    }
}
