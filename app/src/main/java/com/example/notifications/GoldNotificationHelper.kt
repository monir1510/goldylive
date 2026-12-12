package com.example.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.format.BdtFormatter
import com.example.domain.model.AlertCondition
import com.example.domain.model.GoldCategory

class GoldNotificationHelper(private val context: Context) {

    fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val movementChannel = NotificationChannel(
                CHANNEL_MOVEMENT,
                context.getString(R.string.channel_movement_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_movement_desc)
                enableVibration(true)
            }

            val targetChannel = NotificationChannel(
                CHANNEL_TARGET,
                context.getString(R.string.channel_target_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_target_desc)
                enableVibration(true)
            }

            manager.createNotificationChannel(movementChannel)
            manager.createNotificationChannel(targetChannel)
        }
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun notifyPriceMovement(
        headlineCategory: GoldCategory,
        newPricePerVoriBdt: Long,
        deltaPerVoriBdt: Long,
        summaryLines: List<String>
    ) {
        if (!hasNotificationPermission()) return
        createNotificationChannels()

        val isUp = deltaPerVoriBdt > 0
        val arrow = if (isUp) "▲" else "▼"
        val directionWord = if (isUp) "Increased" else "Dropped"
        val title = "$arrow Gold Price $directionWord (${BdtFormatter.formatSignedDelta(deltaPerVoriBdt)}/Vori)"
        val shortBody = "${headlineCategory.displayName}: ${BdtFormatter.formatBdt(newPricePerVoriBdt)} / Vori"
        val expandedBody = if (summaryLines.isNotEmpty()) {
            summaryLines.joinToString("\n")
        } else {
            shortBody
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_MOVEMENT)
            .setSmallIcon(R.drawable.ic_gold_notification)
            .setContentTitle(title)
            .setContentText(shortBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(expandedBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(createOpenAppIntent())
            .build()

        safeNotify(NOTIFICATION_ID_MOVEMENT, notification)
    }

    fun notifyTargetReached(
        alertId: Long,
        category: GoldCategory,
        condition: AlertCondition,
        targetPricePerVoriBdt: Long,
        currentPricePerVoriBdt: Long,
        customLabel: String
    ) {
        if (!hasNotificationPermission()) return
        createNotificationChannels()

        val title = "Target Alert: ${category.shortLabel} Gold ${condition.symbol} ${BdtFormatter.formatBdt(targetPricePerVoriBdt)}"
        val notePrefix = if (customLabel.isNotBlank()) "$customLabel • " else ""
        val body = "${notePrefix}Live BAJUS rate is now ${BdtFormatter.formatBdt(currentPricePerVoriBdt)} / Vori."

        val notification = NotificationCompat.Builder(context, CHANNEL_TARGET)
            .setSmallIcon(R.drawable.ic_gold_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(createOpenAppIntent())
            .build()

        safeNotify(
            NOTIFICATION_ID_TARGET_BASE + (alertId % 10_000).toInt(),
            notification
        )
    }

    fun sendTestNotification(headlineRateBdt: Long?) {
        if (!hasNotificationPermission()) return
        createNotificationChannels()

        val rateText = if (headlineRateBdt != null && headlineRateBdt > 0L) {
            "Current 22K Gold: ${BdtFormatter.formatBdt(headlineRateBdt)} / Vori."
        } else {
            "You will receive alerts here when BAJUS gold prices rise, drop, or hit your targets."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_MOVEMENT)
            .setSmallIcon(R.drawable.ic_gold_notification)
            .setContentTitle("GoldyLive Gold Alerts Active")
            .setContentText(rateText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(createOpenAppIntent())
            .build()

        safeNotify(NOTIFICATION_ID_TEST, notification)
    }

    @SuppressLint("MissingPermission")
    private fun safeNotify(notificationId: Int, notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }

    private fun createOpenAppIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val CHANNEL_MOVEMENT = "gold_movement_alerts"
        const val CHANNEL_TARGET = "gold_target_alerts"
        private const val NOTIFICATION_ID_MOVEMENT = 1001
        private const val NOTIFICATION_ID_TEST = 1002
        private const val NOTIFICATION_ID_TARGET_BASE = 2000
    }
}
