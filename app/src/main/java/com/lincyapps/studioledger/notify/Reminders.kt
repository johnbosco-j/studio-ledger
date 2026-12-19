package com.lincyapps.studioledger.notify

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
import com.lincyapps.studioledger.App
import com.lincyapps.studioledger.MainActivity
import com.lincyapps.studioledger.data.AppData
import com.lincyapps.studioledger.data.BookingStatus
import com.lincyapps.studioledger.domain.Dates
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Local reminders via inexact AlarmManager alarms (no exact-alarm permission needed):
 *  - each upcoming booking event: 1 day before at 09:00, and 2 hours before its start time;
 *  - a daily 08:00 agenda of today's events;
 *  - a backup reminder at 19:00 once data hasn't been backed up for settings.backupReminderDays days,
 *    repeated weekly until a backup is made (independent of the booking-reminder switch).
 * Request codes are stable hashes of (eventId + kind); the scheduled set is kept in
 * SharedPreferences so stale alarms can be cancelled on every reschedule.
 */
object Reminders {
    const val CHANNEL = "reminders"
    private const val PREFS = "reminders"
    private const val KEY_CODES = "codes"
    private const val AGENDA_CODE = 0x5A6E_0008
    private const val BACKUP_CODE = 0x5A6E_0010
    internal const val BACKUP_NOTIFICATION_ID = 0x5A6E_0011
    internal const val AGENDA_NOTIFICATION_ID = 0x5A6E_0009
    private const val DAY_MS = 86_400_000L
    private const val MAX_ALARMS = 400
    private const val HORIZON_DAYS = 120L

    internal const val ACTION_EVENT = "com.lincyapps.studioledger.action.EVENT_REMINDER"
    internal const val ACTION_AGENDA = "com.lincyapps.studioledger.action.DAILY_AGENDA"
    internal const val ACTION_BACKUP = "com.lincyapps.studioledger.action.BACKUP_REMINDER"
    const val BACKUP_CHANNEL = "backup"
    internal const val EXTRA_TITLE = "title"
    internal const val EXTRA_TEXT = "text"
    internal const val EXTRA_ID = "nid"

    fun createChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val ch = NotificationChannel(CHANNEL, "Booking reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Reminders a day before and 2 hours before each booking, plus a morning agenda."
        }
        nm.createNotificationChannel(ch)
        nm.createNotificationChannel(
            NotificationChannel(BACKUP_CHANNEL, "Backup reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "A weekly nudge to back up when your data hasn't been saved off this phone for a while."
            },
        )
    }

    fun rescheduleAll(context: Context, data: AppData) {
        val ctx = context.applicationContext
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        // cancel everything we scheduled before
        prefs.getStringSet(KEY_CODES, emptySet()).orEmpty().forEach { s ->
            s.toIntOrNull()?.let { cancel(ctx, am, ACTION_EVENT, it) }
        }
        cancel(ctx, am, ACTION_AGENDA, AGENDA_CODE)
        scheduleBackup(ctx, data)

        if (!data.settings.remindersEnabled) {
            prefs.edit().putStringSet(KEY_CODES, emptySet()).apply()
            return
        }

        val zone = ZoneId.systemDefault()
        val now = System.currentTimeMillis()
        val horizon = now + HORIZON_DAYS * 86_400_000L
        val clients = data.clients.associateBy { it.id }

        data class Pending(val code: Int, val at: Long, val title: String, val text: String)
        val pending = ArrayList<Pending>()
        data.bookings.filter { it.status != BookingStatus.CANCELLED && it.status != BookingStatus.COMPLETED }.forEach { b ->
            val who = clients[b.clientId]?.name ?: "Client"
            b.events.forEach { e ->
                val date = LocalDate.ofEpochDay(e.date)
                val label = "${e.occasion.ifBlank { "Booking" }} – $who"
                val detail = listOf(Dates.timeRange(e.startMin, e.endMin), e.venue).filter { it.isNotBlank() }.joinToString(" · ")
                    .ifBlank { Dates.day(e.date) }

                val dayBefore = date.minusDays(1).atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
                if (dayBefore > now && dayBefore < horizon) {
                    pending += Pending(codeOf(e.id, "day"), dayBefore, "Tomorrow: $label", detail)
                }
                val start = e.startMin
                if (start != null) {
                    val at = LocalDateTime.of(date, LocalTime.MIDNIGHT).plusMinutes(start.toLong()).minusHours(2)
                        .atZone(zone).toInstant().toEpochMilli()
                    if (at > now && at < horizon) {
                        pending += Pending(codeOf(e.id, "2h"), at, "In 2 hours: $label", detail)
                    }
                }
            }
        }

        val codes = HashSet<String>()
        pending.sortedBy { it.at }.take(MAX_ALARMS).forEach { p ->
            val intent = Intent(ctx, ReminderReceiver::class.java).setAction(ACTION_EVENT)
                .putExtra(EXTRA_TITLE, p.title).putExtra(EXTRA_TEXT, p.text).putExtra(EXTRA_ID, p.code)
            val pi = PendingIntent.getBroadcast(ctx, p.code, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            try {
                am.set(AlarmManager.RTC_WAKEUP, p.at, pi)
                codes += p.code.toString()
            } catch (_: Exception) { /* alarm limit or security issue: skip */ }
        }

        // daily agenda at 08:00
        var next = LocalDate.now(zone).atTime(8, 0).atZone(zone)
        if (next.toInstant().toEpochMilli() <= now) next = next.plusDays(1)
        val agenda = PendingIntent.getBroadcast(
            ctx, AGENDA_CODE, Intent(ctx, ReminderReceiver::class.java).setAction(ACTION_AGENDA),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        try {
            am.setInexactRepeating(AlarmManager.RTC_WAKEUP, next.toInstant().toEpochMilli(), AlarmManager.INTERVAL_DAY, agenda)
        } catch (_: Exception) { }

        prefs.edit().putStringSet(KEY_CODES, codes).apply()
    }

    /** True when a backup reminder should show now: reminders on, there is data, and the last backup is too old. */
    internal fun backupDue(data: AppData, now: Long = System.currentTimeMillis()): Boolean {
        val days = data.settings.backupReminderDays
        if (days <= 0) return false
        val hasData = data.bills.isNotEmpty() || data.bookings.isNotEmpty() || data.clients.isNotEmpty() || data.expenses.isNotEmpty()
        return hasData && now - data.settings.lastBackupAt >= days * DAY_MS
    }

    /**
     * Schedules the next backup check (inexact, one-shot) at 19:00 on the day the backup becomes due,
     * or [afterNag] days later when we have just reminded. Cancels it when backup reminders are off.
     */
    internal fun scheduleBackup(context: Context, data: AppData, afterNag: Boolean = false) {
        val ctx = context.applicationContext
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        cancel(ctx, am, ACTION_BACKUP, BACKUP_CODE)
        val days = data.settings.backupReminderDays
        if (days <= 0) return
        val zone = ZoneId.systemDefault()
        val now = System.currentTimeMillis()
        val dueAt = if (afterNag) now + 7 * DAY_MS else maxOf(data.settings.lastBackupAt + days * DAY_MS, now)
        var at = java.time.Instant.ofEpochMilli(dueAt).atZone(zone).toLocalDate().atTime(19, 0).atZone(zone)
        if (at.toInstant().toEpochMilli() <= now) at = at.plusDays(1)
        val pi = PendingIntent.getBroadcast(
            ctx, BACKUP_CODE, Intent(ctx, ReminderReceiver::class.java).setAction(ACTION_BACKUP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        try {
            am.set(AlarmManager.RTC_WAKEUP, at.toInstant().toEpochMilli(), pi)
        } catch (_: Exception) { }
    }

    private fun codeOf(eventId: String, kind: String): Int {
        val h = (eventId + "#" + kind).hashCode()
        // Also steer clear of the fixed notification ids so an event never replaces the agenda or backup notice.
        return if (h == AGENDA_CODE || h == BACKUP_CODE || h == AGENDA_NOTIFICATION_ID || h == BACKUP_NOTIFICATION_ID) h + 4 else h
    }

    private fun cancel(ctx: Context, am: AlarmManager, action: String, code: Int) {
        val pi = PendingIntent.getBroadcast(
            ctx, code, Intent(ctx, ReminderReceiver::class.java).setAction(action),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        am.cancel(pi)
        pi.cancel()
    }

    internal fun post(ctx: Context, id: Int, title: String, text: String, lines: List<String> = emptyList(), channel: String = CHANNEL) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val nm = NotificationManagerCompat.from(ctx)
        if (!nm.areNotificationsEnabled()) return
        createChannel(ctx)
        val open = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val b = NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(text)
            .setColor(0xFFB03A5B.toInt())
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(open)
            .setAutoCancel(true)
        if (lines.isNotEmpty()) {
            val style = NotificationCompat.InboxStyle().setBigContentTitle(title)
            lines.take(6).forEach { style.addLine(it) }
            if (lines.size > 6) style.setSummaryText("+${lines.size - 6} more")
            b.setStyle(style)
        } else {
            b.setStyle(NotificationCompat.BigTextStyle().bigText(text))
        }
        try {
            nm.notify(id, b.build())
        } catch (_: SecurityException) { }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val repo = (context.applicationContext as? App)?.repo ?: return
        val data = repo.data.value
        if (intent.action == Reminders.ACTION_BACKUP) {
            if (Reminders.backupDue(data)) {
                val last = data.settings.lastBackupAt
                val days = ((System.currentTimeMillis() - last) / 86_400_000L).coerceAtLeast(0)
                val ago = when (days) { 0L -> "today"; 1L -> "1 day ago"; else -> "$days days ago" }
                val text = if (last <= 0L) "Your data lives only on this phone. Save a copy to Drive or another phone."
                else "Last backup $ago. Your data lives only on this phone, so save a fresh copy."
                Reminders.post(context, Reminders.BACKUP_NOTIFICATION_ID, "Back up your data", text, channel = Reminders.BACKUP_CHANNEL)
                Reminders.scheduleBackup(context, data, afterNag = true)
            } else {
                Reminders.scheduleBackup(context, data)
            }
            return
        }
        if (!data.settings.remindersEnabled) return
        when (intent.action) {
            Reminders.ACTION_EVENT -> {
                val title = intent.getStringExtra(Reminders.EXTRA_TITLE) ?: return
                val text = intent.getStringExtra(Reminders.EXTRA_TEXT).orEmpty()
                Reminders.post(context, intent.getIntExtra(Reminders.EXTRA_ID, title.hashCode()), title, text)
            }
            Reminders.ACTION_AGENDA -> {
                val today = Dates.today()
                val clients = data.clients.associateBy { it.id }
                val items = data.bookings
                    .filter { it.status != BookingStatus.CANCELLED }
                    .flatMap { b -> b.events.filter { it.date == today }.map { b to it } }
                    .sortedBy { it.second.startMin ?: Int.MAX_VALUE }
                if (items.isEmpty()) return
                val lines = items.map { (b, e) ->
                    val t = Dates.time(e.startMin).ifBlank { "Any time" }
                    "$t  ${e.occasion.ifBlank { "Booking" }} – ${clients[b.clientId]?.name ?: "Client"}" + if (e.venue.isNotBlank()) " · ${e.venue}" else ""
                }
                val n = items.size
                Reminders.post(
                    context, Reminders.AGENDA_NOTIFICATION_ID,
                    "Today: $n booking" + if (n > 1) "s" else "",
                    lines.first() + if (n > 1) " and ${n - 1} more" else "",
                    lines,
                )
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val app = context.applicationContext as? App ?: return
        Reminders.rescheduleAll(context, app.repo.data.value)
    }
}
