package com.example

import com.example.model.AppUpdateFilter
import com.example.model.CheckStatus
import com.example.model.InstalledAppInfo
import com.example.model.StorageMemoryInfo
import com.example.ui.SysPulseUiState
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun storageMemoryInfo_calculatesUsedAndRatiosSafely() {
        val info = StorageMemoryInfo(
            totalStorageBytes = 100L,
            availableStorageBytes = 40L,
            totalRamBytes = 200L,
            availableRamBytes = 50L,
            isLowMemory = false,
            storageStatus = CheckStatus.OPTIMAL,
            memoryStatus = CheckStatus.OPTIMAL
        )
        assertEquals(60L, info.usedStorageBytes)
        assertEquals(150L, info.usedRamBytes)
        assertEquals(0.6f, info.storageUsedRatio, 0.001f)
        assertEquals(0.75f, info.ramUsedRatio, 0.001f)
    }

    @Test
    fun uiState_filtersAppsByCategoryAndSearch() {
        val apps = listOf(
            InstalledAppInfo(
                packageName = "com.example.user",
                appName = "User Utility",
                versionName = "2.1",
                versionCode = 21L,
                targetSdk = 35,
                lastUpdateTimeMs = 1000L,
                isSystemApp = false,
                installerPackage = "com.android.vending",
                needsAttention = false,
                attentionReason = null
            ),
            InstalledAppInfo(
                packageName = "com.android.settings",
                appName = "System Settings",
                versionName = "15",
                versionCode = 35L,
                targetSdk = 30,
                lastUpdateTimeMs = 1000L,
                isSystemApp = true,
                installerPackage = null,
                needsAttention = true,
                attentionReason = "Targets API 30 (legacy SDK)"
            )
        )

        val stateUser = SysPulseUiState(
            installedApps = apps,
            selectedAppFilter = AppUpdateFilter.USER_APPS
        )
        assertEquals(1, stateUser.filteredApps.size)
        assertEquals("com.example.user", stateUser.filteredApps.first().packageName)

        val stateAttention = SysPulseUiState(
            installedApps = apps,
            selectedAppFilter = AppUpdateFilter.ATTENTION,
            searchQuery = "settings"
        )
        assertEquals(1, stateAttention.filteredApps.size)
        assertEquals("com.android.settings", stateAttention.filteredApps.first().packageName)
    }
}
