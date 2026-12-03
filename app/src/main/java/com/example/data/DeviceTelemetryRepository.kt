package com.example.data

import android.app.ActivityManager
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.hardware.display.DisplayManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.provider.Settings
import android.view.Display
import android.webkit.WebView
import androidx.core.content.pm.PackageInfoCompat
import com.example.model.AppPreferences
import com.example.model.CheckStatus
import com.example.model.CoreComponentInfo
import com.example.model.DisplayHardwareInfo
import com.example.model.EnvironmentReport
import com.example.model.HardwareFeature
import com.example.model.InstalledAppInfo
import com.example.model.NetworkSecurityInfo
import com.example.model.OsEnvironmentInfo
import com.example.model.PowerThermalInfo
import com.example.model.ReadinessCheckItem
import com.example.model.StorageMemoryInfo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DeviceTelemetryRepository(private val context: Context) {

    suspend fun collectOsEnvironment(): OsEnvironmentInfo = withContext(Dispatchers.IO) {
        val patch = Build.VERSION.SECURITY_PATCH ?: "Unknown"
        val patchStatus = evaluateSecurityPatchStatus(patch)
        OsEnvironmentInfo(
            androidVersion = Build.VERSION.RELEASE ?: "Unknown",
            apiLevel = Build.VERSION.SDK_INT,
            codename = Build.VERSION.CODENAME ?: "REL",
            securityPatch = patch,
            buildId = Build.ID ?: "Unknown",
            buildFingerprint = Build.FINGERPRINT ?: "Unknown",
            supportedAbis = Build.SUPPORTED_ABIS.joinToString(", ").ifBlank { "Unknown" },
            kernelVersion = System.getProperty("os.version") ?: "Unknown",
            bootloader = Build.BOOTLOADER ?: "Unknown",
            securityPatchStatus = patchStatus
        )
    }

    suspend fun collectStorageAndMemory(minFreeStorageGb: Int): StorageMemoryInfo =
        withContext(Dispatchers.IO) {
            val (totalStorage, availableStorage) = try {
                val stat = StatFs(Environment.getDataDirectory().path)
                val total = stat.blockCountLong * stat.blockSizeLong
                val avail = stat.availableBlocksLong * stat.blockSizeLong
                total to avail
            } catch (_: Exception) {
                0L to 0L
            }

            val memInfo = ActivityManager.MemoryInfo()
            try {
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                am?.getMemoryInfo(memInfo)
            } catch (_: Exception) {
                // Ignore fallback to 0
            }

            val availGb = availableStorage / (1024.0 * 1024.0 * 1024.0)
            val storageStatus = when {
                availGb < (minFreeStorageGb * 0.5).coerceAtLeast(0.5) -> CheckStatus.CRITICAL
                availGb < minFreeStorageGb -> CheckStatus.ATTENTION
                else -> CheckStatus.OPTIMAL
            }

            val ramRatioFree = if (memInfo.totalMem > 0) {
                memInfo.availMem.toDouble() / memInfo.totalMem.toDouble()
            } else 1.0
            val memoryStatus = when {
                memInfo.lowMemory || ramRatioFree < 0.10 -> CheckStatus.CRITICAL
                ramRatioFree < 0.20 -> CheckStatus.ATTENTION
                else -> CheckStatus.OPTIMAL
            }

            StorageMemoryInfo(
                totalStorageBytes = totalStorage,
                availableStorageBytes = availableStorage,
                totalRamBytes = memInfo.totalMem,
                availableRamBytes = memInfo.availMem,
                isLowMemory = memInfo.lowMemory,
                storageStatus = storageStatus,
                memoryStatus = memoryStatus
            )
        }

    suspend fun collectPowerAndThermal(): PowerThermalInfo = withContext(Dispatchers.IO) {
        val batteryIntent = try {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        } catch (_: Exception) {
            null
        }

        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) {
            ((level * 100f) / scale).roundToInt().coerceIn(0, 100)
        } else 100

        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val plugged = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val chargeSource = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC Adapter"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB Port"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless Pad"
            else -> if (isCharging) "External Power" else "Battery"
        }

        val healthInt = batteryIntent?.getIntExtra(
            BatteryManager.EXTRA_HEALTH,
            BatteryManager.BATTERY_HEALTH_UNKNOWN
        ) ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val batteryHealth = when (healthInt) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Degraded"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Nominal"
        }

        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 250) ?: 250
        val tempC = tempTenths / 10f
        val voltageMv = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0

        val thermalLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            when (pm?.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> "Nominal"
                PowerManager.THERMAL_STATUS_LIGHT -> "Light Warmth"
                PowerManager.THERMAL_STATUS_MODERATE -> "Moderate Load"
                PowerManager.THERMAL_STATUS_SEVERE -> "Severe Thermal"
                PowerManager.THERMAL_STATUS_CRITICAL -> "Critical Thermal"
                PowerManager.THERMAL_STATUS_EMERGENCY,
                PowerManager.THERMAL_STATUS_SHUTDOWN -> "Thermal Limit"
                else -> "Nominal"
            }
        } else {
            if (tempC >= 43f) "Warm" else "Nominal"
        }

        val powerStatus = when {
            healthInt == BatteryManager.BATTERY_HEALTH_OVERHEAT || tempC >= 45f -> CheckStatus.CRITICAL
            batteryPct < 15 && !isCharging -> CheckStatus.CRITICAL
            batteryPct < 25 && !isCharging -> CheckStatus.ATTENTION
            else -> CheckStatus.OPTIMAL
        }

        PowerThermalInfo(
            batteryLevel = batteryPct,
            isCharging = isCharging,
            chargeSource = chargeSource,
            batteryHealth = batteryHealth,
            temperatureCelsius = tempC,
            voltageMv = voltageMv,
            thermalStatusLabel = thermalLabel,
            powerStatus = powerStatus
        )
    }

    suspend fun collectNetworkAndSecurity(): NetworkSecurityInfo = withContext(Dispatchers.IO) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }

        val isConnected = caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val isValidated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        val isMetered = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) != true
        val vpnActive = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        val downstreamKbps = caps?.linkDownstreamBandwidthKbps ?: 0

        val transportLabel = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN Tunnel"
            else -> "Connected"
        }

        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isDeviceSecure = km?.isDeviceSecure == true

        val isAdbEnabled = try {
            Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1
        } catch (_: Exception) {
            false
        }

        val networkStatus = when {
            !isConnected -> CheckStatus.CRITICAL
            !isValidated || isMetered -> CheckStatus.ATTENTION
            else -> CheckStatus.OPTIMAL
        }

        NetworkSecurityInfo(
            isConnected = isConnected,
            transportLabel = transportLabel,
            isValidated = isValidated,
            isMetered = isMetered,
            downstreamKbps = downstreamKbps,
            vpnActive = vpnActive,
            isDeviceSecure = isDeviceSecure,
            isAdbEnabled = isAdbEnabled,
            networkStatus = networkStatus
        )
    }

    suspend fun collectDisplayAndHardware(): DisplayHardwareInfo = withContext(Dispatchers.IO) {
        val dm = context.resources.displayMetrics
        val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val refreshRate = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate ?: 60f

        val pm = context.packageManager
        val featureChecks = listOf(
            "Biometric / Fingerprint" to PackageManager.FEATURE_FINGERPRINT,
            "Bluetooth LE" to PackageManager.FEATURE_BLUETOOTH_LE,
            "NFC Radio" to PackageManager.FEATURE_NFC,
            "Wi-Fi Direct" to PackageManager.FEATURE_WIFI_DIRECT,
            "USB Host" to PackageManager.FEATURE_USB_HOST,
            "Camera Autofocus" to PackageManager.FEATURE_CAMERA_AUTOFOCUS,
            "Vulkan Hardware" to PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL,
            "Location GPS" to PackageManager.FEATURE_LOCATION_GPS
        ).map { (label, featureKey) ->
            HardwareFeature(name = label, available = pm.hasSystemFeature(featureKey))
        }

        DisplayHardwareInfo(
            manufacturer = Build.MANUFACTURER.replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
            },
            model = Build.MODEL ?: "Unknown",
            brand = Build.BRAND ?: "Unknown",
            hardware = Build.HARDWARE ?: "Unknown",
            board = Build.BOARD ?: "Unknown",
            product = Build.PRODUCT ?: "Unknown",
            cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
            screenWidthPx = dm.widthPixels,
            screenHeightPx = dm.heightPixels,
            densityDpi = dm.densityDpi,
            refreshRateHz = refreshRate,
            systemFeatures = featureChecks
        )
    }

    suspend fun collectCoreComponents(): List<CoreComponentInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val results = mutableListOf<CoreComponentInfo>()

        // 1. Google Play Store
        results += inspectCorePackage(
            pm = pm,
            displayName = "Google Play Store",
            packageName = "com.android.vending",
            recommendedMinTargetSdk = 33
        )

        // 2. Google Play Services
        results += inspectCorePackage(
            pm = pm,
            displayName = "Google Play Services",
            packageName = "com.google.android.gms",
            recommendedMinTargetSdk = 33
        )

        // 3. Android System WebView (prefer live active WebView provider on API 26+)
        val webViewPkg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                WebView.getCurrentWebViewPackage()
            } catch (_: Throwable) {
                null
            }
        } else {
            null
        }
        if (webViewPkg != null) {
            val targetSdk = webViewPkg.applicationInfo?.targetSdkVersion ?: 0
            results += CoreComponentInfo(
                name = "System WebView",
                packageName = webViewPkg.packageName,
                versionName = webViewPkg.versionName ?: "Unknown",
                versionCode = PackageInfoCompat.getLongVersionCode(webViewPkg),
                targetSdk = targetSdk,
                isInstalled = true,
                status = if (targetSdk >= 33) CheckStatus.OPTIMAL else CheckStatus.ATTENTION,
                summary = "Active Web runtime provider"
            )
        } else {
            results += inspectCorePackage(
                pm = pm,
                displayName = "Android System WebView",
                packageName = "com.google.android.webview",
                recommendedMinTargetSdk = 33
            )
        }

        // 4. Google Chrome
        results += inspectCorePackage(
            pm = pm,
            displayName = "Google Chrome",
            packageName = "com.android.chrome",
            recommendedMinTargetSdk = 33
        )

        // 5. SysPulse Self Runtime
        results += inspectCorePackage(
            pm = pm,
            displayName = "SysPulse Diagnostic Engine",
            packageName = context.packageName,
            recommendedMinTargetSdk = 34
        )

        results
    }

    suspend fun collectInstalledLauncherApps(flagLegacyTargetSdk: Boolean): List<InstalledAppInfo> =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val activities: List<ResolveInfo> = queryIntentActivitiesCompat(pm, launcherIntent)
            val seenPackages = HashSet<String>()
            val nowMs = System.currentTimeMillis()
            val staleThresholdMs = TimeUnit.DAYS.toMillis(365)

            activities.mapNotNull { resolveInfo ->
                val pkgName = resolveInfo.activityInfo?.packageName ?: return@mapNotNull null
                if (!seenPackages.add(pkgName)) return@mapNotNull null

                val pkgInfo = getPackageInfoCompat(pm, pkgName) ?: return@mapNotNull null
                val appInfo = pkgInfo.applicationInfo ?: return@mapNotNull null
                val label = try {
                    resolveInfo.loadLabel(pm).toString().ifBlank { pkgName }
                } catch (_: Exception) {
                    pkgName
                }
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val installer = getInstallerCompat(pm, pkgName)
                val targetSdk = appInfo.targetSdkVersion
                val lastUpdate = pkgInfo.lastUpdateTime
                val ageMs = nowMs - lastUpdate

                val attentionReason = when {
                    flagLegacyTargetSdk && targetSdk in 1..32 ->
                        "Targets API $targetSdk (legacy SDK)"
                    !isSystem && lastUpdate > 0L && ageMs > staleThresholdMs ->
                        "Not updated in over 1 year"
                    else -> null
                }

                InstalledAppInfo(
                    packageName = pkgName,
                    appName = label,
                    versionName = pkgInfo.versionName ?: "1.0",
                    versionCode = PackageInfoCompat.getLongVersionCode(pkgInfo),
                    targetSdk = targetSdk,
                    lastUpdateTimeMs = lastUpdate,
                    isSystemApp = isSystem,
                    installerPackage = installer,
                    needsAttention = attentionReason != null,
                    attentionReason = attentionReason
                )
            }.sortedWith(
                compareByDescending<InstalledAppInfo> { it.needsAttention }
                    .thenBy { it.appName.lowercase(Locale.getDefault()) }
            )
        }

    fun buildEnvironmentReport(
        osInfo: OsEnvironmentInfo,
        storageMemory: StorageMemoryInfo,
        powerThermal: PowerThermalInfo,
        networkSecurity: NetworkSecurityInfo,
        hardwareInfo: DisplayHardwareInfo,
        coreComponents: List<CoreComponentInfo>,
        preferences: AppPreferences
    ): EnvironmentReport {
        val availGb = storageMemory.availableStorageBytes / (1024.0 * 1024.0 * 1024.0)
        val availRamMb = storageMemory.availableRamBytes / (1024L * 1024L)
        val playReady = coreComponents.any {
            it.packageName == "com.android.vending" && it.isInstalled
        }
        val webViewReady = coreComponents.any {
            it.name.contains("WebView", ignoreCase = true) && it.isInstalled
        }

        val checklist = listOf(
            ReadinessCheckItem(
                id = "storage_headroom",
                title = "Update Storage Headroom",
                detail = String.format(
                    Locale.US,
                    "%.2f GB free (minimum target: %d GB)",
                    availGb,
                    preferences.minFreeStorageGb
                ),
                status = storageMemory.storageStatus,
                category = "Storage"
            ),
            ReadinessCheckItem(
                id = "memory_headroom",
                title = "System Memory Availability",
                detail = if (storageMemory.isLowMemory) {
                    "System reports low memory pressure ($availRamMb MB free)"
                } else {
                    "$availRamMb MB RAM immediately available"
                },
                status = storageMemory.memoryStatus,
                category = "Memory"
            ),
            ReadinessCheckItem(
                id = "power_readiness",
                title = "Power & Thermal Stability",
                detail = if (powerThermal.isCharging) {
                    "${powerThermal.batteryLevel}% (${powerThermal.chargeSource}) • ${powerThermal.temperatureCelsius}°C"
                } else {
                    "${powerThermal.batteryLevel}% on battery • Thermal: ${powerThermal.thermalStatusLabel}"
                },
                status = powerThermal.powerStatus,
                category = "Power"
            ),
            ReadinessCheckItem(
                id = "network_readiness",
                title = "Download Transport Readiness",
                detail = when {
                    !networkSecurity.isConnected -> "No active internet transport detected"
                    networkSecurity.isMetered -> "${networkSecurity.transportLabel} (Metered — Wi-Fi recommended for large updates)"
                    !networkSecurity.isValidated -> "${networkSecurity.transportLabel} connected, awaiting validation"
                    else -> "${networkSecurity.transportLabel} validated & unmetered"
                },
                status = networkSecurity.networkStatus,
                category = "Network"
            ),
            ReadinessCheckItem(
                id = "security_patch",
                title = "OS Security Patch Baseline",
                detail = "Android ${osInfo.androidVersion} (API ${osInfo.apiLevel}) • Patch ${osInfo.securityPatch}",
                status = osInfo.securityPatchStatus,
                category = "OS"
            ),
            ReadinessCheckItem(
                id = "runtime_stack",
                title = "Play & WebView Runtime Stack",
                detail = when {
                    playReady && webViewReady -> "Play Store & System WebView runtimes active"
                    webViewReady -> "System WebView active; Play Store package not present"
                    else -> "Core runtime packages partially unavailable"
                },
                status = when {
                    playReady && webViewReady -> CheckStatus.OPTIMAL
                    webViewReady -> CheckStatus.ATTENTION
                    else -> CheckStatus.CRITICAL
                },
                category = "Runtime"
            ),
            ReadinessCheckItem(
                id = "device_lock",
                title = "Lock Screen & Debug Posture",
                detail = buildString {
                    append(if (networkSecurity.isDeviceSecure) "Screen lock active" else "No secure screen lock set")
                    if (networkSecurity.isAdbEnabled) append(" • USB Debugging enabled")
                },
                status = when {
                    !networkSecurity.isDeviceSecure -> CheckStatus.ATTENTION
                    else -> CheckStatus.OPTIMAL
                },
                category = "Security"
            )
        )

        var score = 100
        checklist.forEach { item ->
            when (item.status) {
                CheckStatus.OPTIMAL -> Unit
                CheckStatus.ATTENTION -> score -= 10
                CheckStatus.CRITICAL -> score -= 22
            }
        }
        val clampedScore = score.coerceIn(15, 100)
        val overallStatus = when {
            clampedScore >= 85 -> CheckStatus.OPTIMAL
            clampedScore >= 60 -> CheckStatus.ATTENTION
            else -> CheckStatus.CRITICAL
        }

        return EnvironmentReport(
            overallScore = clampedScore,
            overallStatus = overallStatus,
            scannedAtMs = System.currentTimeMillis(),
            osInfo = osInfo,
            storageMemory = storageMemory,
            powerThermal = powerThermal,
            networkSecurity = networkSecurity,
            hardwareInfo = hardwareInfo,
            readinessChecklist = checklist,
            coreComponents = coreComponents
        )
    }

    fun formatShareReport(report: EnvironmentReport): String {
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            .format(Date(report.scannedAtMs))
        val freeStorageGb = report.storageMemory.availableStorageBytes / (1024.0 * 1024.0 * 1024.0)
        val totalStorageGb = report.storageMemory.totalStorageBytes / (1024.0 * 1024.0 * 1024.0)
        val freeRamGb = report.storageMemory.availableRamBytes / (1024.0 * 1024.0 * 1024.0)
        val totalRamGb = report.storageMemory.totalRamBytes / (1024.0 * 1024.0 * 1024.0)

        return buildString {
            appendLine("SysPulse Environment & Update Diagnostic")
            appendLine("Generated: $dateStr")
            appendLine("Device: ${report.hardwareInfo.manufacturer} ${report.hardwareInfo.model}")
            appendLine("Readiness Score: ${report.overallScore}/100 (${report.overallStatus})")
            appendLine()
            appendLine("--- OS & Security ---")
            appendLine("Android: ${report.osInfo.androidVersion} (API ${report.osInfo.apiLevel})")
            appendLine("Security Patch: ${report.osInfo.securityPatch}")
            appendLine("Build ID: ${report.osInfo.buildId}")
            appendLine("ABIs: ${report.osInfo.supportedAbis}")
            appendLine()
            appendLine("--- Storage & Memory ---")
            appendLine(String.format(Locale.US, "Storage Free: %.2f / %.2f GB", freeStorageGb, totalStorageGb))
            appendLine(String.format(Locale.US, "RAM Free: %.2f / %.2f GB", freeRamGb, totalRamGb))
            appendLine()
            appendLine("--- Power & Network ---")
            appendLine("Battery: ${report.powerThermal.batteryLevel}% (${report.powerThermal.chargeSource}), ${report.powerThermal.temperatureCelsius}°C")
            appendLine("Network: ${report.networkSecurity.transportLabel} (Validated=${report.networkSecurity.isValidated}, Metered=${report.networkSecurity.isMetered})")
            appendLine()
            appendLine("--- Readiness Checklist ---")
            report.readinessChecklist.forEach { item ->
                appendLine("[${item.status.name}] ${item.title}: ${item.detail}")
            }
        }
    }

    private fun inspectCorePackage(
        pm: PackageManager,
        displayName: String,
        packageName: String,
        recommendedMinTargetSdk: Int
    ): CoreComponentInfo {
        val info = getPackageInfoCompat(pm, packageName)
        return if (info != null) {
            val targetSdk = info.applicationInfo?.targetSdkVersion ?: 0
            CoreComponentInfo(
                name = displayName,
                packageName = packageName,
                versionName = info.versionName ?: "Unknown",
                versionCode = PackageInfoCompat.getLongVersionCode(info),
                targetSdk = targetSdk,
                isInstalled = true,
                status = if (targetSdk >= recommendedMinTargetSdk) CheckStatus.OPTIMAL else CheckStatus.ATTENTION,
                summary = "Installed • Target API $targetSdk"
            )
        } else {
            CoreComponentInfo(
                name = displayName,
                packageName = packageName,
                versionName = "Not Installed",
                versionCode = 0L,
                targetSdk = 0,
                isInstalled = false,
                status = CheckStatus.ATTENTION,
                summary = "Package unavailable on this build"
            )
        }
    }

    private fun evaluateSecurityPatchStatus(patch: String): CheckStatus {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val parsed = sdf.parse(patch) ?: return CheckStatus.ATTENTION
            val ageDays = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - parsed.time)
            when {
                ageDays <= 180 -> CheckStatus.OPTIMAL
                ageDays <= 400 -> CheckStatus.ATTENTION
                else -> CheckStatus.CRITICAL
            }
        } catch (_: Exception) {
            CheckStatus.ATTENTION
        }
    }

    @Suppress("DEPRECATION")
    private fun getPackageInfoCompat(pm: PackageManager, packageName: String): PackageInfo? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                pm.getPackageInfo(packageName, 0)
            }
        } catch (_: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun queryIntentActivitiesCompat(pm: PackageManager, intent: Intent): List<ResolveInfo> {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                pm.queryIntentActivities(intent, 0)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Suppress("DEPRECATION")
    private fun getInstallerCompat(pm: PackageManager, packageName: String): String? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pm.getInstallSourceInfo(packageName).installingPackageName
            } else {
                pm.getInstallerPackageName(packageName)
            }
        } catch (_: Exception) {
            null
        }
    }
}
