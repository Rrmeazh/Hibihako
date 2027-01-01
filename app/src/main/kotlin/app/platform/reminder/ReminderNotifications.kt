package io.hibihako.app.platform.reminder

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import io.hibihako.app.MainActivity
import io.hibihako.app.R
import io.hibihako.app.data.database.ScheduledAnniversary
import io.hibihako.app.data.preferences.AppPreferences
import io.hibihako.app.ui.text.AppLanguage
import io.hibihako.app.ui.text.ChineseConverter
import io.hibihako.app.ui.text.dayQuantity
import java.time.LocalDate
import java.time.MonthDay
import kotlinx.coroutines.flow.first
import kotlin.math.abs

internal const val reminderChannelId = "event_reminders"
internal const val reminderEventId = "io.hibihako.app.reminder.eventId"

internal fun Context.remindersAllowed(): Boolean {
    val manager = getSystemService(NotificationManager::class.java)
    return manager.areNotificationsEnabled() &&
        manager.getNotificationChannel(reminderChannelId)?.importance != NotificationManager.IMPORTANCE_NONE
}

internal class ReminderNotifications(app: Context) {
    private val context = ContextCompat.getContextForLanguage(app)
    private val manager = context.getSystemService(NotificationManager::class.java)
    private var convertName: ((String) -> String)? = null

    init {
        manager.createNotificationChannel(
            NotificationChannel(reminderChannelId, context.getString(R.string.event_reminder), NotificationManager.IMPORTANCE_HIGH),
        )
    }

    private suspend fun nameConverter(): (String) -> String {
        val locale = context.getString(R.string.resource_locale)
        if (locale != AppLanguage.English.tag && AppPreferences(context).appearance.first().convertChinese) {
            val converter = ChineseConverter { context.assets.open(it) }
            return if (locale == AppLanguage.TraditionalChinese.tag) converter::toTraditional else converter::toSimplified
        }
        return { it }
    }

    suspend fun post(record: ScheduledAnniversary, today: LocalDate): Boolean {
        if (!context.remindersAllowed()) return false
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false

        val convert = convertName ?: nameConverter().also { convertName = it }
        val open = Intent(context, MainActivity::class.java).apply {
            data = "hibihako://reminder/${record.id}".toUri()
            putExtra(reminderEventId, record.id)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context, 0, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = Notification.Builder(context, reminderChannelId)
            .setSmallIcon(R.drawable.ic_reminder)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentTitle(convert(record.name))
            .setContentText(message(record, today))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        manager.notify(record.id.toString(), R.drawable.ic_reminder, notification)
        return true
    }

    private fun message(record: ScheduledAnniversary, today: LocalDate): String {
        val event = LocalDate.ofEpochDay(record.epochDay)
        val days = today.toEpochDay() - record.epochDay
        val settings = record.reminder
        if (days == 0L) return context.getString(R.string.date_today)
        val years = today.year - event.year
        val anniversary = settings.yearly && years > 0 && MonthDay.from(event) == MonthDay.from(today)
        val dayMatch = (settings.milestones && days > 0 && days % 100 == 0L) ||
            (settings.customEnabled && settings.customDays.any { it.toLong() == days })
        val elapsed = context.resources.getQuantityString(
            if (days < 0) R.plurals.countdown_future else R.plurals.countdown_past, days.dayQuantity(), abs(days).toString(),
        )
        if (!anniversary) return elapsed
        val annual = context.resources.getQuantityString(R.plurals.reminder_anniversary, years, years)
        return if (dayMatch) context.getString(R.string.reminder_combined, annual, elapsed) else annual
    }
}
