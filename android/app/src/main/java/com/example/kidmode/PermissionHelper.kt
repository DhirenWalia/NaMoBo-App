package com.example.kidmode

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.time.Clock

enum class DeviceBrand(val displayName: String) {
    XIAOMI("Xiaomi / Redmi / POCO"),
    VIVO("Vivo / iQOO"),
    OPPO("Oppo / Realme / OnePlus"),
    SAMSUNG("Samsung"),
    OTHER("Motorola / Other")
}

data class PermissionSnapshot(
    val usageAccessGranted: Boolean,
    val overlayGranted: Boolean,
    val notificationsGranted: Boolean,
    val microphoneGranted: Boolean,
    val brand: DeviceBrand,
    val usageStatsSampleCount: Int = 0
) {
    val requiredReady: Boolean get() = usageAccessGranted && overlayGranted
}

object PermissionHelper {

    fun snapshot(context: Context, clock: Clock): PermissionSnapshot {
        val usageGranted = hasUsageAccess(context)
        val sampleCount = if (usageGranted) {
            runCatching {
                val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
                val end = clock.millis()
                val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, end - 3600_000L, end)
                stats?.size ?: 0
            }.getOrDefault(0)
        } else 0

        return PermissionSnapshot(
            usageAccessGranted = usageGranted,
            overlayGranted = hasOverlayPermission(context),
            notificationsGranted = hasNotificationPermission(context),
            microphoneGranted = hasMicrophonePermission(context),
            brand = detectBrand(),
            usageStatsSampleCount = sampleCount
        )
    }

    /** Accurately checks PACKAGE_USAGE_STATS via AppOpsManager (handles API 26..36+ safely). */
    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            }
        }.getOrDefault(AppOpsManager.MODE_DEFAULT)

        return when (mode) {
            AppOpsManager.MODE_ALLOWED -> true
            AppOpsManager.MODE_DEFAULT -> {
                context.checkCallingOrSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) ==
                    PackageManager.PERMISSION_GRANTED
            }
            else -> false
        }
    }

    fun hasOverlayPermission(context: Context): Boolean {
        return Settings.canDrawOverlays(context)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun hasMicrophonePermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun openUsageAccessSettings(context: Context) {
        val withPackage = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val fallback = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val appDetails = appDetailsIntent(context)
        tryStart(context, listOf(withPackage, fallback, appDetails))
    }

    fun openOverlaySettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        tryStart(context, listOf(intent, appDetailsIntent(context)))
    }

    fun openTtsSettings(context: Context) {
        val intent = Intent("com.android.settings.TTS_SETTINGS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        tryStart(context, listOf(intent, Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)))
    }

    fun openDndSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        tryStart(context, listOf(intent, Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)))
    }

    fun openBrandAutoStartSettings(context: Context) {
        val candidates = when (detectBrand()) {
            DeviceBrand.XIAOMI -> listOf(
                Intent().setComponent(ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")),
                Intent().setComponent(ComponentName("com.miui.securitycenter", "com.miui.powercenter.PowerSettings"))
            )
            DeviceBrand.VIVO -> listOf(
                Intent().setComponent(ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity")),
                Intent().setComponent(ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"))
            )
            DeviceBrand.OPPO -> listOf(
                Intent().setComponent(ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity")),
                Intent().setComponent(ComponentName("com.oplus.safecenter", "com.oplus.safecenter.permission.startup.StartupAppListActivity"))
            )
            DeviceBrand.SAMSUNG -> listOf(
                Intent().setComponent(ComponentName("com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity"))
            )
            DeviceBrand.OTHER -> emptyList()
        }.map { it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) } + appDetailsIntent(context)
        tryStart(context, candidates)
    }

    fun appDetailsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun detectBrand(): DeviceBrand {
        val m = Build.MANUFACTURER.lowercase()
        return when {
            m.contains("xiaomi") || m.contains("redmi") || m.contains("poco") -> DeviceBrand.XIAOMI
            m.contains("vivo") || m.contains("iqoo") -> DeviceBrand.VIVO
            m.contains("oppo") || m.contains("realme") || m.contains("oneplus") -> DeviceBrand.OPPO
            m.contains("samsung") -> DeviceBrand.SAMSUNG
            else -> DeviceBrand.OTHER
        }
    }

    private fun tryStart(context: Context, intents: List<Intent>) {
        for (intent in intents) {
            val started = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (started) return
        }
    }
}
