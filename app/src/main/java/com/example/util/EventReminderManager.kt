package com.example.util

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.MainActivity
import com.example.R
import com.example.data.model.ActionEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.eventReminderDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "repreceipts_event_reminders"
)

object EventReminderManager {

    const val CHANNEL_ID = "repreceipts_event_reminders"
    const val EXTRA_EVENT_ID = "extra_event_id"
    const val EXTRA_EVENT_TITLE = "extra_event_title"
    const val EXTRA_EVENT_SUBTITLE = "extra_event_subtitle"

    private val KEY_REMINDED_IDS = stringSetPreferencesKey("reminded_event_ids")

    fun observeRemindedEventIds(context: Context): Flow<Set<String>> {
        return context.applicationContext.eventReminderDataStore.data.map { prefs ->
            prefs[KEY_REMINDED_IDS].orEmpty()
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

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Civic Event Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Local reminders for upcoming community town halls, hearings, and meetups."
            }
            manager.createNotificationChannel(channel)
        }
    }

    suspend fun toggleReminder(
        context: Context,
        event: ActionEvent,
        currentlyReminded: Boolean
    ): Boolean {
        val appContext = context.applicationContext
        val enable = !currentlyReminded
        appContext.eventReminderDataStore.edit { prefs ->
            val updated = prefs[KEY_REMINDED_IDS].orEmpty().toMutableSet()
            if (enable) {
                updated.add(event.id)
            } else {
                updated.remove(event.id)
            }
            prefs[KEY_REMINDED_IDS] = updated
        }

        if (enable) {
            scheduleLocalReminderAlarm(appContext, event)
            if (hasNotificationPermission(appContext)) {
                showInstantConfirmationNotification(appContext, event)
            }
        } else {
            cancelLocalReminderAlarm(appContext, event.id)
        }
        return enable
    }

    private fun scheduleLocalReminderAlarm(context: Context, event: ActionEvent) {
        ensureNotificationChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val oneHourBefore = event.scheduledEpochMs - 60 * 60 * 1000L
        val now = System.currentTimeMillis()
        if (oneHourBefore <= now) return

        val pendingIntent = buildReminderPendingIntent(
            context = context,
            eventId = event.id,
            title = "Starting soon: ${event.title}",
            subtitle = "${event.groupName} · ${event.dateLabel} at ${event.locationName}"
        )
        runCatching {
            alarmManager.set(AlarmManager.RTC_WAKEUP, oneHourBefore, pendingIntent)
        }
    }

    private fun cancelLocalReminderAlarm(context: Context, eventId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildReminderPendingIntent(
            context = context,
            eventId = eventId,
            title = "",
            subtitle = ""
        )
        runCatching { alarmManager.cancel(pendingIntent) }
    }

    private fun showInstantConfirmationNotification(context: Context, event: ActionEvent) {
        ensureNotificationChannel(context)
        if (!hasNotificationPermission(context)) return

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            event.id.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setContentTitle("Reminder saved: ${event.title}")
            .setContentText("${event.dateLabel} · ${event.locationName}")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(event.id.hashCode(), notification)
        }
    }

    private fun buildReminderPendingIntent(
        context: Context,
        eventId: String,
        title: String,
        subtitle: String
    ): PendingIntent {
        val intent = Intent(context, EventReminderReceiver::class.java).apply {
            putExtra(EXTRA_EVENT_ID, eventId)
            putExtra(EXTRA_EVENT_TITLE, title)
            putExtra(EXTRA_EVENT_SUBTITLE, subtitle)
        }
        return PendingIntent.getBroadcast(
            context,
            eventId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class EventReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!EventReminderManager.hasNotificationPermission(context)) return
        EventReminderManager.ensureNotificationChannel(context)

        val eventId = intent.getStringExtra(EventReminderManager.EXTRA_EVENT_ID).orEmpty()
        val title = intent.getStringExtra(EventReminderManager.EXTRA_EVENT_TITLE)
            ?.takeIf { it.isNotBlank() } ?: "Upcoming Civic Event"
        val subtitle = intent.getStringExtra(EventReminderManager.EXTRA_EVENT_SUBTITLE)
            ?.takeIf { it.isNotBlank() } ?: "Open RepReceipts Action Hub for event details."

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            eventId.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, EventReminderManager.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setStyle(NotificationCompat.BigTextStyle().bigText(subtitle))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(eventId.hashCode() + 17, notification)
        }
    }
}
