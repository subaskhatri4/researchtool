package com.example.ui.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

object IntentActions {

    private const val ACTION_SYSTEM_UPDATE = "android.settings.SYSTEM_UPDATE_SETTINGS"

    fun openSystemUpdateSettings(context: Context): String? {
        val candidates = listOf(
            Intent(ACTION_SYSTEM_UPDATE) to null,
            Intent(Settings.ACTION_DEVICE_INFO_SETTINGS) to
                "Opened Device Info (direct OS update screen restricted by OEM).",
            Intent(Settings.ACTION_SETTINGS) to
                "Opened System Settings (direct OS update screen unavailable)."
        )

        for ((intent, notice) in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(intent)
                return notice
            } catch (_: SecurityException) {
                // OEM or OS restricts direct system update activity; try next fallback.
            } catch (_: ActivityNotFoundException) {
                // Activity not present on this device; try next fallback.
            } catch (_: Exception) {
                // Unexpected launch error; try next fallback.
            }
        }
        return "System settings could not be opened on this device."
    }

    fun openPlayStoreAppPage(context: Context, packageName: String): String? {
        if (packageName == context.packageName) {
            return "SysPulse is running the latest local build."
        }

        val hasPlayStore = isPackageInstalled(context, "com.android.vending")
        if (hasPlayStore) {
            val marketIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("market://details?id=$packageName")
            ).apply {
                setPackage("com.android.vending")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(marketIntent)
                return null
            } catch (_: Exception) {
                // Fall back to generic market/web view below.
            }
        }

        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(webIntent)
            null
        } catch (_: Exception) {
            "No app store or browser available to inspect $packageName."
        }
    }

    fun openPlayStoreMyApps(context: Context): String? {
        if (!isPackageInstalled(context, "com.android.vending")) {
            return "Google Play Store is not installed on this device."
        }

        val playUpdatesIntent = Intent("com.google.android.finsky.VIEW_MY_DOWNLOADS").apply {
            setPackage("com.android.vending")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(playUpdatesIntent)
            return null
        } catch (_: Exception) {
            // Fall back to launching Play Store home.
        }

        val launchPlay = context.packageManager.getLaunchIntentForPackage("com.android.vending")?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (launchPlay != null) {
            return try {
                context.startActivity(launchPlay)
                null
            } catch (_: Exception) {
                "Could not open Google Play Store."
            }
        }
        return "Google Play Store is unavailable on this device."
    }

    fun openAppDetailsSettings(context: Context, packageName: String): String? {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            null
        } catch (_: Exception) {
            "Unable to open App Info for $packageName."
        }
    }

    fun shareDiagnosticReport(context: Context, reportText: String): String? {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "SysPulse Device Environment Report")
            putExtra(Intent.EXTRA_TEXT, reportText)
        }
        val chooser = Intent.createChooser(sendIntent, "Share Environment Report").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(chooser)
            null
        } catch (_: Exception) {
            "No app available to share the diagnostic report."
        }
    }

    private fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (_: Exception) {
            false
        }
    }
}
