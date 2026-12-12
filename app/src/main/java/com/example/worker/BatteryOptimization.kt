package com.example.worker

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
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
     * Opens the system "allow background activity" dialog for this app, or the battery
     * optimization list if a device does not support the direct dialog.
     */
    @SuppressLint("BatteryLife")
    fun requestExemption(context: Context) {
        val direct = Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(direct)
        } catch (_: ActivityNotFoundException) {
            try {
                context.startActivity(
                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: ActivityNotFoundException) {
                // No battery settings screen on this device; nothing more to offer.
            }
        }
    }
}
