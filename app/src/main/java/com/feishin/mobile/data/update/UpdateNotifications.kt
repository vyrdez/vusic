package com.feishin.mobile.data.update

import android.Manifest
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
import com.feishin.mobile.MainActivity
import com.feishin.mobile.R
import java.io.File

/** Notification channel and builders for in-app update availability, progress, and install readiness. */
object UpdateNotifications {

    const val CHANNEL_ID = "vusic_updates"
    const val NOTIFICATION_ID = 0x0E0E
    const val EXTRA_OPEN_ABOUT = "extra_open_about"
    const val ACTION_INSTALL = "com.feishin.mobile.action.UPDATE_INSTALL"

    fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = ctx.getSystemService(NotificationManager::class.java) ?: return
        if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
            mgr.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "App updates", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "New Vusic releases and download status"
                    setShowBadge(true)
                },
            )
        }
    }

    fun postAvailable(ctx: Context, update: AvailableUpdate) {
        ensureChannel(ctx)
        val notification = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_vusic)
            .setContentTitle("Update available: v${update.versionName}")
            .setContentText("Tap to view release notes and update Vusic")
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAboutIntent(ctx, requestCode = 10, action = null))
            .build()
        post(ctx, notification)
    }

    fun postProgress(ctx: Context, update: AvailableUpdate, percent: Int) {
        ensureChannel(ctx)
        val clamped = percent.coerceIn(0, 100)
        val notification = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle("Downloading Vusic v${update.versionName}")
            .setContentText("$clamped%")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, clamped, false)
            .setContentIntent(openAboutIntent(ctx, requestCode = 11, action = null))
            .build()
        post(ctx, notification)
    }

    fun postReady(ctx: Context, update: AvailableUpdate, apkFile: File) {
        ensureChannel(ctx)
        val tapIntent = openAboutIntent(ctx, requestCode = 12, action = ACTION_INSTALL)
        val builder = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_vusic)
            .setContentTitle("Vusic v${update.versionName} ready to install")
            .setContentText("Tap to install the verified update")
            .setAutoCancel(true)
            .setOngoing(false)
            .setProgress(0, 0, false)
            .setContentIntent(tapIntent)
        if (apkFile.exists()) {
            builder.addAction(0, "Install", tapIntent)
        }
        post(ctx, builder.build())
    }

    fun cancel(ctx: Context) {
        runCatching { NotificationManagerCompat.from(ctx).cancel(NOTIFICATION_ID) }
    }

    private fun openAboutIntent(ctx: Context, requestCode: Int, action: String?): PendingIntent {
        val intent = Intent(ctx, MainActivity::class.java).apply {
            if (action != null) this.action = action
            putExtra(EXTRA_OPEN_ABOUT, true)
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        return PendingIntent.getActivity(
            ctx,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun post(ctx: Context, notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                ctx,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        runCatching { NotificationManagerCompat.from(ctx).notify(NOTIFICATION_ID, notification) }
    }
}
