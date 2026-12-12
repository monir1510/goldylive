package com.example.worker

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

/**
 * Battery optimization exemption for the background price monitor.
 *
 * Without the exemption, Android's App Standby Buckets can move SonarDor to the RARE bucket
 * after a few hours of not being opened, and WorkManager's periodic check then runs only a
 * few times a day, so price moves are missed until the app is opened. Exempt apps are not
 * throttled this way.
 */
object BatteryOptimization {

    fun isExempt(context: Context): Boolean {
        val powerManager = context.getSystemService(PowerManager::class.java) ?: return true
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    /**
     * Opens a system screen where the user can turn off battery optimization for this app.
     *
     * The direct ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS dialog needs the
     * REQUEST_IGNORE_BATTERY_OPTIMIZATIONS permission, which Google Play restricts to a few app
     * categories, so the app sends the user to a settings screen instead. On Android 12+ the
     * App info screen has a Battery entry ("Unrestricted"); older versions use the battery
     * optimization list.
     */
    fun requestExemption(context: Context) {
        val appInfo = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val optimizationList = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val attempts = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(appInfo, optimizationList)
        } else {
            listOf(optimizationList, appInfo)
        }
        for (intent in attempts) {
            try {
                context.startActivity(intent)
                return
            } catch (_: ActivityNotFoundException) {
                // Try the next screen.
            }
        }
    }
}
