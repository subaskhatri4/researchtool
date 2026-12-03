package com.example.model

import kotlinx.serialization.Serializable

enum class CheckStatus {
    OPTIMAL,
    ATTENTION,
    CRITICAL
}

enum class AppUpdateFilter(val label: String) {
    ALL("All Apps"),
    ATTENTION("Needs Review"),
    USER_APPS("User Apps"),
    PLAY_INSTALLED("Play Managed"),
    SYSTEM("System")
}

data class ReadinessCheckItem(
    val id: String,
    val title: String,
    val detail: String,
    val status: CheckStatus,
    val category: String
)

data class OsEnvironmentInfo(
    val androidVersion: String,
    val apiLevel: Int,
    val codename: String,
    val securityPatch: String,
    val buildId: String,
    val buildFingerprint: String,
    val supportedAbis: String,
    val kernelVersion: String,
    val bootloader: String,
    val securityPatchStatus: CheckStatus
)

data class StorageMemoryInfo(
    val totalStorageBytes: Long,
    val availableStorageBytes: Long,
    val totalRamBytes: Long,
    val availableRamBytes: Long,
    val isLowMemory: Boolean,
    val storageStatus: CheckStatus,
    val memoryStatus: CheckStatus
) {
    val usedStorageBytes: Long get() = (totalStorageBytes - availableStorageBytes).coerceAtLeast(0L)
    val usedRamBytes: Long get() = (totalRamBytes - availableRamBytes).coerceAtLeast(0L)
    val storageUsedRatio: Float
        get() = if (totalStorageBytes > 0) usedStorageBytes.toFloat() / totalStorageBytes else 0f
    val ramUsedRatio: Float
        get() = if (totalRamBytes > 0) usedRamBytes.toFloat() / totalRamBytes else 0f
}

data class PowerThermalInfo(
    val batteryLevel: Int,
    val isCharging: Boolean,
    val chargeSource: String,
    val batteryHealth: String,
    val temperatureCelsius: Float,
    val voltageMv: Int,
    val thermalStatusLabel: String,
    val powerStatus: CheckStatus
)

data class NetworkSecurityInfo(
    val isConnected: Boolean,
    val transportLabel: String,
    val isValidated: Boolean,
    val isMetered: Boolean,
    val downstreamKbps: Int,
    val vpnActive: Boolean,
    val isDeviceSecure: Boolean,
    val isAdbEnabled: Boolean,
    val networkStatus: CheckStatus
)

data class HardwareFeature(
    val name: String,
    val available: Boolean
)

data class DisplayHardwareInfo(
    val manufacturer: String,
    val model: String,
    val brand: String,
    val hardware: String,
    val board: String,
    val product: String,
    val cpuCores: Int,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val densityDpi: Int,
    val refreshRateHz: Float,
    val systemFeatures: List<HardwareFeature>
)

data class CoreComponentInfo(
    val name: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val targetSdk: Int,
    val isInstalled: Boolean,
    val status: CheckStatus,
    val summary: String
)

data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val versionCode: Long,
    val targetSdk: Int,
    val lastUpdateTimeMs: Long,
    val isSystemApp: Boolean,
    val installerPackage: String?,
    val needsAttention: Boolean,
    val attentionReason: String?
)

data class EnvironmentReport(
    val overallScore: Int,
    val overallStatus: CheckStatus,
    val scannedAtMs: Long,
    val osInfo: OsEnvironmentInfo,
    val storageMemory: StorageMemoryInfo,
    val powerThermal: PowerThermalInfo,
    val networkSecurity: NetworkSecurityInfo,
    val hardwareInfo: DisplayHardwareInfo,
    val readinessChecklist: List<ReadinessCheckItem>,
    val coreComponents: List<CoreComponentInfo>
)

@Serializable
data class ScanSnapshot(
    val id: Long,
    val timestampMs: Long,
    val score: Int,
    val freeStorageGb: Double,
    val availableRamGb: Double,
    val batteryLevel: Int,
    val osVersion: String,
    val securityPatch: String,
    val passedChecks: Int,
    val totalChecks: Int
)

data class AppPreferences(
    val autoScanOnLaunch: Boolean = true,
    val minFreeStorageGb: Int = 2,
    val flagLegacyTargetSdk: Boolean = true,
    val useDynamicColor: Boolean = false
)
