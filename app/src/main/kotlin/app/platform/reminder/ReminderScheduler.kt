package io.hibihako.app.platform.reminder

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import io.hibihako.app.data.database.AnniversaryDatabase
import io.hibihako.app.data.database.dataMutex
import io.hibihako.app.data.reminder.atTime
import io.hibihako.app.data.reminder.nextDate
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal fun Context.exactRemindersAllowed(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S || getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

private const val deliverReminders = "io.hibihako.app.DELIVER_REMINDERS"

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            deliverReminders, Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> Unit
            else -> return
        }
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ReminderScheduler.refresh(context.applicationContext)
            } finally {
                pending.finish()
            }
        }
    }
}

// All entry points re-read the same database. A stale broadcast cannot deliver a deleted event.
internal object ReminderScheduler {
    suspend fun refresh(context: Context, restored: Boolean = false) = withContext(Dispatchers.IO) {
        try {
            dataMutex.withLock {
                if (restored) {
                    val manager = context.getSystemService(NotificationManager::class.java)
                    manager.activeNotifications.filter { it.notification.channelId == reminderChannelId }
                        .forEach { manager.cancel(it.tag, it.id) }
                }
                schedule(context, ZonedDateTime.now())
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e("Hibihako", "Could not refresh event reminders", error)
        }
    }

    private suspend fun schedule(context: Context, now: ZonedDateTime) {
        val dao = AnniversaryDatabase.open(context).anniversaries()
        val today = now.toLocalDate()
        val notifications by lazy { ReminderNotifications(context) }
        var earliest: ZonedDateTime? = null
        for (record in dao.scheduledAnniversaries()) {
            val event = LocalDate.ofEpochDay(record.epochDay)
            val settings = record.reminder
            var sent = record.lastReminderDay
            var next = settings.nextDate(event, today, sent)?.let { settings.atTime(it, now.zone) }
            if (next != null && !next.isAfter(now)) {
                val delivered = try {
                    notifications.post(record, today)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    Log.w("Hibihako", "Could not post event reminder", error)
                    false
                }
                if (delivered) {
                    sent = today.toEpochDay()
                    next = settings.nextDate(event, today, sent)?.let { settings.atTime(it, now.zone) }
                } else {
                    // Keep today's reminder available if access is granted later. Avoid a retry loop.
                    next = today.plusDays(1).atStartOfDay(now.zone)
                }
            }
            if (sent != record.lastReminderDay || next == null) dao.recordReminder(record.id, sent, next != null)
            if (next != null && (earliest == null || next.isBefore(earliest))) earliest = next
        }
        setAlarm(context, earliest)
    }

    private fun setAlarm(context: Context, next: ZonedDateTime?) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val intent = PendingIntent.getBroadcast(
            context, 0, Intent(context, ReminderReceiver::class.java).setAction(deliverReminders),
            PendingIntent.FLAG_IMMUTABLE,
        )
        if (next == null) {
            alarms.cancel(intent)
            return
        }
        val trigger = next.toInstant().toEpochMilli()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
            try {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, intent)
                return
            } catch (error: SecurityException) {
                Log.w("Hibihako", "Exact alarms unavailable", error)
            }
        }
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, intent)
    }
}
