package com.namazwaqt.live.utils

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.namazwaqt.live.MainActivity
import com.namazwaqt.live.R

object NotificationHelper {

    @JvmStatic
    fun showPrayerNotification(context: Context, prayerName: String, prayerTime: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, Constants.CHANNEL_PRAYER)
            .setSmallIcon(R.drawable.ic_crescent_logo)
            .setContentTitle("🕌 $prayerName Prayer Time")
            .setContentText("It's time for $prayerName prayer ($prayerTime)")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setVibrate(longArrayOf(0, 500, 200, 500))
            .setColor(context.getColor(R.color.gold))

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(Constants.NOTIFICATION_ID_PRAYER + prayerName.hashCode(), builder.build())
    }

    @JvmStatic
    fun showLiveNotification(context: Context, mosqueName: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, Constants.CHANNEL_LIVE)
            .setSmallIcon(R.drawable.ic_live)
            .setContentTitle("🔴 Live Broadcast")
            .setContentText("$mosqueName is now broadcasting live")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setColor(context.getColor(R.color.live_red))

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(Constants.NOTIFICATION_ID_LIVE, builder.build())
    }
}
