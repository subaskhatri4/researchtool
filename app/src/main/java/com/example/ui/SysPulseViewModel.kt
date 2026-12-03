package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DeviceTelemetryRepository
import com.example.data.PreferencesRepository
import com.example.model.AppPreferences
import com.example.model.AppUpdateFilter
import com.example.model.CheckStatus
import com.example.model.EnvironmentReport
import com.example.model.InstalledAppInfo
import com.example.model.ScanSnapshot
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SysPulseUiState(
    val isScanning: Boolean = true,
    val scanProgress: Float = 0f,
    val scanStageLabel: String = "Initializing diagnostics…",
    val report: EnvironmentReport? = null,
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val isLoadingApps: Boolean = true,
    val searchQuery: String = "",
    val selectedAppFilter: AppUpdateFilter = AppUpdateFilter.ALL,
    val scanHistory: List<ScanSnapshot> = emptyList(),
    val preferences: AppPreferences = AppPreferences()
) {
    val filteredApps: List<InstalledAppInfo>
        get() {
            val q = searchQuery.trim().lowercase()
            return installedApps.filter { app ->
                val matchesQuery = q.isEmpty() ||
                    app.appName.lowercase().contains(q) ||
                    app.packageName.lowercase().contains(q)
                val matchesFilter = when (selectedAppFilter) {
                    AppUpdateFilter.ALL -> true
                    AppUpdateFilter.ATTENTION -> app.needsAttention
                    AppUpdateFilter.USER_APPS -> !app.isSystemApp
                    AppUpdateFilter.PLAY_INSTALLED -> app.installerPackage == "com.android.vending"
                    AppUpdateFilter.SYSTEM -> app.isSystemApp
                }
                matchesQuery && matchesFilter
            }
        }
}

class SysPulseViewModel(application: Application) : AndroidViewModel(application) {

    private val telemetryRepo = DeviceTelemetryRepository(application)
    private val prefsRepo = PreferencesRepository(application)

    private val _uiState = MutableStateFlow(SysPulseUiState())
    val uiState: StateFlow<SysPulseUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            launch {
                prefsRepo.preferencesFlow.collect { prefs ->
                    _uiState.update { it.copy(preferences = prefs) }
                }
            }
            launch {
                prefsRepo.scanHistoryFlow.collect { history ->
                    _uiState.update { it.copy(scanHistory = history) }
                }
            }
            val initialPrefs = prefsRepo.preferencesFlow.first()
            if (initialPrefs.autoScanOnLaunch) {
                runEnvironmentCheck(saveSnapshot = true, prefsOverride = initialPrefs)
            } else {
                _uiState.update {
                    it.copy(
                        isScanning = false,
                        scanProgress = 0f,
                        scanStageLabel = "Ready to run environment check"
                    )
                }
            }
            refreshInstalledApps(initialPrefs.flagLegacyTargetSdk)
        }
    }

    fun runEnvironmentCheck(
        saveSnapshot: Boolean = true,
        prefsOverride: AppPreferences? = null
    ) {
        viewModelScope.launch {
            val prefs = prefsOverride ?: _uiState.value.preferences
            _uiState.update {
                it.copy(
                    isScanning = true,
                    scanProgress = 0.12f,
                    scanStageLabel = "Inspecting OS & Security Patch…"
                )
            }
            val osInfo = telemetryRepo.collectOsEnvironment()
            delay(140)

            _uiState.update {
                it.copy(
                    scanProgress = 0.34f,
                    scanStageLabel = "Measuring Storage & Memory…"
                )
            }
            val storageMemory = telemetryRepo.collectStorageAndMemory(prefs.minFreeStorageGb)
            delay(140)

            _uiState.update {
                it.copy(
                    scanProgress = 0.56f,
                    scanStageLabel = "Checking Power & Thermal Sensors…"
                )
            }
            val powerThermal = telemetryRepo.collectPowerAndThermal()
            delay(140)

            _uiState.update {
                it.copy(
                    scanProgress = 0.78f,
                    scanStageLabel = "Validating Network & Runtime Stack…"
                )
            }
            val networkSecurity = telemetryRepo.collectNetworkAndSecurity()
            val hardwareInfo = telemetryRepo.collectDisplayAndHardware()
            val coreComponents = telemetryRepo.collectCoreComponents()
            delay(140)

            val report = telemetryRepo.buildEnvironmentReport(
                osInfo = osInfo,
                storageMemory = storageMemory,
                powerThermal = powerThermal,
                networkSecurity = networkSecurity,
                hardwareInfo = hardwareInfo,
                coreComponents = coreComponents,
                preferences = prefs
            )

            _uiState.update {
                it.copy(
                    isScanning = false,
                    scanProgress = 1f,
                    scanStageLabel = "Diagnostic complete",
                    report = report
                )
            }

            if (saveSnapshot) {
                val passed = report.readinessChecklist.count { it.status == CheckStatus.OPTIMAL }
                val snapshot = ScanSnapshot(
                    id = report.scannedAtMs,
                    timestampMs = report.scannedAtMs,
                    score = report.overallScore,
                    freeStorageGb = storageMemory.availableStorageBytes / (1024.0 * 1024.0 * 1024.0),
                    availableRamGb = storageMemory.availableRamBytes / (1024.0 * 1024.0 * 1024.0),
                    batteryLevel = powerThermal.batteryLevel,
                    osVersion = osInfo.androidVersion,
                    securityPatch = osInfo.securityPatch,
                    passedChecks = passed,
                    totalChecks = report.readinessChecklist.size
                )
                prefsRepo.appendSnapshot(snapshot)
            }
        }
    }

    fun refreshInstalledApps(flagLegacy: Boolean = _uiState.value.preferences.flagLegacyTargetSdk) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            val apps = telemetryRepo.collectInstalledLauncherApps(flagLegacy)
            _uiState.update { it.copy(installedApps = apps, isLoadingApps = false) }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun updateAppFilter(filter: AppUpdateFilter) {
        _uiState.update { it.copy(selectedAppFilter = filter) }
    }

    fun updatePreferences(newPrefs: AppPreferences) {
        viewModelScope.launch {
            val legacyChanged = newPrefs.flagLegacyTargetSdk != _uiState.value.preferences.flagLegacyTargetSdk
            val storageChanged = newPrefs.minFreeStorageGb != _uiState.value.preferences.minFreeStorageGb
            prefsRepo.updatePreferences(newPrefs)
            if (legacyChanged) {
                refreshInstalledApps(newPrefs.flagLegacyTargetSdk)
            }
            if (storageChanged) {
                runEnvironmentCheck(saveSnapshot = false, prefsOverride = newPrefs)
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            prefsRepo.clearHistory()
        }
    }

    fun buildShareText(): String? {
        val report = _uiState.value.report ?: return null
        return telemetryRepo.formatShareReport(report)
    }
}
