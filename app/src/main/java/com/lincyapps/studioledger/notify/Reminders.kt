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
 *  - a daily 08:00 agenda of today's events.
 * Request codes are stable hashes of (eventId + kind); the scheduled set is kept in
 * SharedPreferences so stale alarms can be cancelled on every reschedule.
 */
object Reminders {
    const val CHANNEL = "reminders"
    private const val PREFS = "reminders"
    private const val KEY_CODES = "codes"
    private const val AGENDA_CODE = 0x5A6E_0008
    private const val MAX_ALARMS = 400
    private const val HORIZON_DAYS = 120L

    internal const val ACTION_EVENT = "com.lincyapps.studioledger.action.EVENT_REMINDER"
    internal const val ACTION_AGENDA = "com.lincyapps.studioledger.action.DAILY_AGENDA"
    internal const val EXTRA_TITLE = "title"
    internal const val EXTRA_TEXT = "text"
    internal const val EXTRA_ID = "nid"

    fun createChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val ch = NotificationChannel(CHANNEL, "Booking reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Reminders a day before and 2 hours before each booking, plus a morning agenda."
        }
        nm.createNotificationChannel(ch)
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
                val label = "${e.occasion} – $who"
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

    private fun codeOf(eventId: String, kind: String): Int {
        val h = (eventId + "#" + kind).hashCode()
        return if (h == AGENDA_CODE) h + 1 else h
    }

    private fun cancel(ctx: Context, am: AlarmManager, action: String, code: Int) {
        val pi = PendingIntent.getBroadcast(
            ctx, code, Intent(ctx, ReminderReceiver::class.java).setAction(action),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        am.cancel(pi)
        pi.cancel()
    }

    internal fun post(ctx: Context, id: Int, title: String, text: String, lines: List<String> = emptyList()) {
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
        val b = NotificationCompat.Builder(ctx, CHANNEL)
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
                    "$t  ${e.occasion} – ${clients[b.clientId]?.name ?: "Client"}" + if (e.venue.isNotBlank()) " · ${e.venue}" else ""
                }
                val n = items.size
                Reminders.post(
                    context, 0x5A6E_0009,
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
