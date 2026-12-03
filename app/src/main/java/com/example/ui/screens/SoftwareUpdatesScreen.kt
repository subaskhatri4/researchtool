package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shop
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppUpdateFilter
import com.example.model.CheckStatus
import com.example.model.CoreComponentInfo
import com.example.model.InstalledAppInfo
import com.example.ui.SysPulseUiState
import com.example.ui.components.AppIconThumbnail
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetrySectionCard
import com.example.ui.components.statusColor
import com.example.ui.util.IntentActions
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SoftwareUpdatesScreen(
    uiState: SysPulseUiState,
    onSearchQueryChange: (String) -> Unit,
    onFilterSelected: (AppUpdateFilter) -> Unit,
    onRefreshApps: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val report = uiState.report
    val filteredApps = uiState.filteredApps
    val attentionCount = uiState.installedApps.count { it.needsAttention }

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
                SystemOsUpdateCard(
                    androidVersion = report?.osInfo?.androidVersion ?: "—",
                    apiLevel = report?.osInfo?.apiLevel ?: 0,
                    securityPatch = report?.osInfo?.securityPatch ?: "Unknown",
                    patchStatus = report?.osInfo?.securityPatchStatus ?: CheckStatus.OPTIMAL,
                    onCheckOsUpdate = {
                        val msg = IntentActions.openSystemUpdateSettings(context)
                        if (msg != null) onShowMessage(msg)
                    },
                    onOpenPlayUpdates = {
                        val msg = IntentActions.openPlayStoreMyApps(context)
                        if (msg != null) onShowMessage(msg)
                    }
                )
            }

            if (report != null) {
                item {
                    CoreRuntimesCard(
                        components = report.coreComponents,
                        onOpenStore = { pkg ->
                            val msg = IntentActions.openPlayStoreAppPage(context, pkg)
                            if (msg != null) onShowMessage(msg)
                        },
                        onOpenAppInfo = { pkg ->
                            val msg = IntentActions.openAppDetailsSettings(context, pkg)
                            if (msg != null) onShowMessage(msg)
                        }
                    )
                }
            }

            item {
                AppsAuditHeader(
                    totalCount = uiState.installedApps.size,
                    attentionCount = attentionCount,
                    searchQuery = uiState.searchQuery,
                    selectedFilter = uiState.selectedAppFilter,
                    isLoading = uiState.isLoadingApps,
                    onSearchQueryChange = onSearchQueryChange,
                    onFilterSelected = onFilterSelected,
                    onRefresh = onRefreshApps
                )
            }

            if (uiState.isLoadingApps) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else if (filteredApps.isEmpty()) {
                item {
                    EmptyAppsCard(
                        hasSearchOrFilter = uiState.searchQuery.isNotBlank() ||
                            uiState.selectedAppFilter != AppUpdateFilter.ALL,
                        onResetFilters = {
                            onSearchQueryChange("")
                            onFilterSelected(AppUpdateFilter.ALL)
                        }
                    )
                }
            } else {
                items(
                    items = filteredApps,
                    key = { it.packageName }
                ) { app ->
                    InstalledAppAuditCard(
                        app = app,
                        onCheckStore = {
                            val msg = IntentActions.openPlayStoreAppPage(context, app.packageName)
                            if (msg != null) onShowMessage(msg)
                        },
                        onOpenInfo = {
                            val msg = IntentActions.openAppDetailsSettings(context, app.packageName)
                            if (msg != null) onShowMessage(msg)
                        }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun SystemOsUpdateCard(
    androidVersion: String,
    apiLevel: Int,
    securityPatch: String,
    patchStatus: CheckStatus,
    onCheckOsUpdate: () -> Unit,
    onOpenPlayUpdates: () -> Unit
) {
    TelemetrySectionCard(
        title = "System & Play Update Center",
        subtitle = "Android $androidVersion (API $apiLevel) • Patch $securityPatch",
        icon = Icons.Filled.SystemUpdate,
        status = patchStatus
    ) {
        Text(
            text = "Jump directly to Android's System Update service or Google Play's update manager to fetch available OS patches and app releases.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onCheckOsUpdate,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("check_os_update_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.SystemUpdate,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("OS Update", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            OutlinedButton(
                onClick = onOpenPlayUpdates,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("open_play_updates_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Shop,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Play Updates", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun CoreRuntimesCard(
    components: List<CoreComponentInfo>,
    onOpenStore: (String) -> Unit,
    onOpenAppInfo: (String) -> Unit
) {
    TelemetrySectionCard(
        title = "Core Platform Runtimes",
        subtitle = "Play Services, Store, WebView & Engine versions",
        icon = Icons.Filled.Verified
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            components.forEachIndexed { index, component ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppIconThumbnail(
                        packageName = component.packageName,
                        contentDescription = "${component.name} icon"
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = component.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (component.isInstalled) {
                                "v${component.versionName} (${component.versionCode})"
                            } else {
                                "Not installed on device"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = component.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (component.isInstalled) {
                        Row {
                            IconButton(
                                onClick = { onOpenStore(component.packageName) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Check ${component.name} in store",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = { onOpenAppInfo(component.packageName) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = "Open ${component.name} info",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        StatusBadge(status = component.status, textOverride = "Missing")
                    }
                }
                if (index < components.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
    }
}

@Composable
private fun AppsAuditHeader(
    totalCount: Int,
    attentionCount: Int,
    searchQuery: String,
    selectedFilter: AppUpdateFilter,
    isLoading: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onFilterSelected: (AppUpdateFilter) -> Unit,
    onRefresh: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Installed Software Audit",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "$totalCount launcher apps • $attentionCount flagged for update review",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onRefresh,
                enabled = !isLoading,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("refresh_apps_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Refresh installed apps"
                )
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Search apps or package name…") },
            leadingIcon = {
                Icon(imageVector = Icons.Filled.Search, contentDescription = null)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(imageVector = Icons.Filled.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("apps_search_input")
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AppUpdateFilter.entries) { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { onFilterSelected(filter) },
                    label = { Text(filter.label) },
                    modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                )
            }
        }
    }
}

@Composable
private fun InstalledAppAuditCard(
    app: InstalledAppInfo,
    onCheckStore: () -> Unit,
    onOpenInfo: () -> Unit
) {
    val updatedStr = if (app.lastUpdateTimeMs > 0L) {
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(app.lastUpdateTimeMs))
    } else {
        "Unknown"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("app_audit_card_${app.packageName}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(
            1.dp,
            if (app.needsAttention) {
                statusColor(CheckStatus.ATTENTION).copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppIconThumbnail(
                    packageName = app.packageName,
                    contentDescription = "${app.appName} icon"
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = app.appName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (app.isSystemApp) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = "SYS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "v${app.versionName} • Target API ${app.targetSdk} • Updated $updatedStr",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (app.needsAttention && app.attentionReason != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusColor(CheckStatus.ATTENTION).copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = app.attentionReason,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor(CheckStatus.ATTENTION),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onOpenInfo,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.open_app_info))
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onCheckStore,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.open_play_store))
                }
            }
        }
    }
}

@Composable
private fun EmptyAppsCard(
    hasSearchOrFilter: Boolean,
    onResetFilters: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Apps,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = if (hasSearchOrFilter) "No matching apps found" else "No launcher apps detected",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = if (hasSearchOrFilter) {
                    "Try clearing your search query or switching filter tabs."
                } else {
                    "Tap refresh to query installed launcher packages."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (hasSearchOrFilter) {
                TextButton(onClick = onResetFilters) {
                    Text("Reset Filters")
                }
            }
        }
    }
}
