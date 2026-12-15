package com.calcfloat

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat

fun Context.formatAppVersionNameAndCode(): String {
    val buildName = BuildConfig.VERSION_NAME.takeIf { it.isNotBlank() } ?: "1.0"
    val buildCode = BuildConfig.VERSION_CODE.toLong()
    return try {
        val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(
                packageName,
                PackageManager.PackageInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0)
        }
        val installedCode = PackageInfoCompat.getLongVersionCode(packageInfo)
        val installedName = packageInfo.versionName?.takeIf { it.isNotBlank() }
        if (installedCode >= buildCode && installedName != null) {
            "v$installedName ($installedCode)"
        } else {
            "v$buildName ($buildCode)"
        }
    } catch (_: Exception) {
        "v$buildName ($buildCode)"
    }
}
