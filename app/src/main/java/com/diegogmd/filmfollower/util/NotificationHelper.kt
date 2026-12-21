package com.diegogmd.filmfollower.util

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.diegogmd.filmfollower.MainActivity
import com.diegogmd.filmfollower.R

object NotificationPrefs {
    private const val FILE = "notification_prefs"
    private const val KEY = "enabled"

    fun isEnabled(ctx: Context) =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY, true) // on by default

    fun setEnabled(ctx: Context, value: Boolean) =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY, value).apply()
}

object NotificationHelper {
    private const val CHANNEL_ID = "releases"
    const val EXTRA_ROUTE = "open_route"

    fun createChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val channel = NotificationChannel(CHANNEL_ID, "New releases", NotificationManager.IMPORTANCE_DEFAULT)
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    // Pending: Once you click the notification open the content's ContentScreen
    @SuppressLint("MissingPermission")
    fun show(ctx: Context, title: String, text: String, route: String): Boolean {
        if (!NotificationManagerCompat.from(ctx).areNotificationsEnabled()) {
            Log.w("ReleaseCheck", "Notifications disabled"); return false
        }

        val intent = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ROUTE, route)
        }
        val pi = PendingIntent.getActivity(
            ctx, route.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.filmfollower_minimal_logo)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(ctx).notify(route.hashCode(), n)
        return true
    }
}