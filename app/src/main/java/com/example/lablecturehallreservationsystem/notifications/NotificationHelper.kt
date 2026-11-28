package com.example.lablecturehallreservationsystem.notifications

import android.Manifest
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
import com.example.lablecturehallreservationsystem.MainActivity
import com.example.lablecturehallreservationsystem.R
import com.example.lablecturehallreservationsystem.model.Reservation

/**
 * Handles local reservation reminder and confirmation notifications.
 */
object NotificationHelper {

    private const val CHANNEL_ID = "reservation_reminders"
    private const val CHANNEL_NAME = "Reservation Reminders"
    private const val CHANNEL_DESCRIPTION = "Notifications for confirmed reservations and class reminders"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = CHANNEL_DESCRIPTION
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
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

    fun showReservationNotification(
        context: Context,
        title: String,
        body: String,
        notificationId: Int
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_calendar_clock)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
        return true
    }

    fun showReminderForReservation(context: Context, reservation: Reservation): Boolean {
        val title = "Reminder: ${reservation.courseCode} in ${reservation.venueCode}"
        val body = "${reservation.courseTitle} • ${reservation.dateIso} (${reservation.timeSlotLabel}) at ${reservation.venueName}, ${reservation.building}."
        return showReservationNotification(
            context = context,
            title = title,
            body = body,
            notificationId = reservation.id.toInt()
        )
    }
}
