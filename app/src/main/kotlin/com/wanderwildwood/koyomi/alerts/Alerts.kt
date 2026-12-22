package com.wanderwildwood.koyomi.alerts

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.provider.CalendarContract.CalendarAlerts
import android.util.Log
import androidx.core.app.NotificationCompat
import com.wanderwildwood.koyomi.R
import com.wanderwildwood.koyomi.data.AllDayKind
import com.wanderwildwood.koyomi.data.CalendarStore
import com.wanderwildwood.koyomi.data.Settings
import com.wanderwildwood.koyomi.ui.Dates
import java.time.ZoneId
import kotlin.concurrent.thread

/**
 * Reminders, the way Etar does them: the phone's calendar store keeps a table of alerts
 * (`CalendarAlerts`), fills it from every event's reminders — the ones Nextcloud sent as much
 * as the ones set here — and broadcasts `EVENT_REMINDER` when one falls due. This app shows
 * the due ones and marks each row fired, so a row is shown once however many times the
 * broadcast arrives.
 *
 * The table is shared. Another calendar app that hears the same broadcast (Etar, which is
 * KompaktOS's own calendar) marks the same rows, and when it is first the row is fired before
 * this app has looked. So a fired row that is still fresh counts as due too, and what this app
 * has shown is kept in a record of its own ([AlertRecord]), as Etar keeps one.
 *
 * There is also an alarm of this app's own for the next due row, which is Etar's belt to the
 * provider's braces. Both paths run the same [check], and the record makes the second one a
 * no-op, so neither can double an alert.
 *
 * An event with no reminders makes no alert at all. Nothing extra fires at the start time.
 */
object Alerts {
    const val CHANNEL = "reminders_light"

    // A channel's settings are frozen once it exists, the light among them, so the one made
    // before the light was asked for moves to a new id (LightChannel).
    private const val CHANNEL_NO_LIGHT = "reminders"
    private const val TAG = "Alerts"

    const val ACTION_CHECK = "com.wanderwildwood.koyomi.CHECK"
    const val ACTION_SNOOZE = "com.wanderwildwood.koyomi.SNOOZE"
    const val ACTION_DISMISS = "com.wanderwildwood.koyomi.DISMISS"
    const val EXTRA_EVENT = "event_id"
    const val EXTRA_BEGIN = "begin"
    const val EXTRA_END = "end"

    /** Set on a reminder this app made itself for an all-day event; see [AllDayKind]. */
    const val EXTRA_KIND = "all_day_kind"

    /** The key such a reminder is kept by ([com.wanderwildwood.koyomi.data.AllDayPlan.keys]), which outlives its row id. */
    const val EXTRA_ALL_DAY_KEY = "all_day_key"

    const val SNOOZE_MINUTES = 10

    fun createChannel(context: Context) {
        if (android.os.Build.VERSION.SDK_INT < 26) return   // no channels before Android 8
        val channel = NotificationChannel(
            CHANNEL,
            context.getString(R.string.alert_channel),
            NotificationManager.IMPORTANCE_HIGH,
        )
        LightChannel.ensure(context.getSystemService(NotificationManager::class.java), CHANNEL_NO_LIGHT, channel)
    }

    /**
     * Shows every due alert and sets this app's own alarm for the next one. One at a time: the
     * provider's broadcast and this app's own alarm can come together, and two checks at once
     * would each show the same reminder.
     */
    @Synchronized
    fun check(context: Context) {
        val store = CalendarStore(context)
        if (!store.canRead()) return
        val now = System.currentTimeMillis()
        val resolver = context.contentResolver
        val due = mutableListOf<Due>()
        val read = runCatching {
            resolver.query(
                CalendarAlerts.CONTENT_URI,
                arrayOf(
                    CalendarAlerts._ID,
                    CalendarAlerts.EVENT_ID,
                    CalendarAlerts.BEGIN,
                    CalendarAlerts.END,
                    CalendarAlerts.TITLE,
                    CalendarAlerts.EVENT_LOCATION,
                    CalendarAlerts.ALL_DAY,
                    CalendarAlerts.ALARM_TIME,
                    CalendarAlerts.STATE,
                ),
                "(${CalendarAlerts.STATE} = ? AND ${CalendarAlerts.ALARM_TIME} <= ?) OR ${CalendarAlerts.STATE} = ?",
                arrayOf(
                    CalendarAlerts.STATE_SCHEDULED.toString(),
                    now.toString(),
                    CalendarAlerts.STATE_FIRED.toString(),
                ),
                "${CalendarAlerts.ALARM_TIME} ASC",
            )?.use { c ->
                while (c.moveToNext()) {
                    due += Due(
                        id = c.getLong(0),
                        eventId = c.getLong(1),
                        begin = c.getLong(2),
                        end = c.getLong(3),
                        title = c.getString(4).orEmpty(),
                        location = c.getString(5)?.takeIf { it.isNotBlank() },
                        allDay = c.getInt(6) == 1,
                        alarmTime = c.getLong(7),
                        fired = c.getInt(8) == CalendarAlerts.STATE_FIRED,
                    )
                }
                true
            } ?: false
        }.onFailure { Log.w(TAG, "Could not read the alert table", it) }.getOrDefault(false)

        val record = AlertRecord(context)
        // The first look after an install or an update from a version with no record: what has
        // fired by now has been seen, or is old. It is written down, not shown.
        if (read && !record.begun) record.save(due.filter { it.fired }.map { it.key }.toSet(), now)
        // Begun only on a table read whole, or the fired rows it missed would count as new the
        // next time. Until then only the waiting rows ring, and their state alone marks them.
        val begun = record.begun
        if (!begun) due.removeAll { it.fired }
        val shown = record.shown().toMutableSet()

        for (alert in due) {
            when (AlertRecord.decide(alert.fired, alert.key in shown, alert.alarmTime, now)) {
                AlertRecord.Act.LEAVE -> continue
                AlertRecord.Act.MARK -> {
                    setState(context, alert.id, CalendarAlerts.STATE_FIRED)
                    continue
                }
                AlertRecord.Act.SHOW -> Unit
            }
            // An occurrence deleted or moved since the alert was made, or one already over,
            // has nothing left to remind anyone of.
            // An all-day event ends at a UTC midnight, which west of Greenwich is the evening
            // of its last day: a reminder set for 8 PM on the day would be taken for one that
            // came too late. It is over when its last day is, on the phone's own clock.
            val end = if (alert.allDay) {
                val zone = ZoneId.systemDefault()
                CalendarStore.toLocal(alert.end, true, zone).atZone(zone).toInstant().toEpochMilli()
            } else {
                alert.end
            }
            val stale = cameTooLate(end, alert.alarmTime, now) || !store.occurrenceExists(alert.eventId, alert.begin)
            if (!stale) {
                // Written down before it is shown: if this dies halfway, a reminder is missed rather than doubled.
                shown += alert.key
                if (begun) record.save(shown, now)
            }
            // A row another app marked is left as that app has it.
            if (!alert.fired) {
                setState(context, alert.id, if (stale) CalendarAlerts.STATE_DISMISSED else CalendarAlerts.STATE_FIRED)
            }
            if (!stale) notify(context, alert)
        }
        askForTheNext(context)
        scheduleNext(context, now)
        // The all-day reminders this app keeps for itself ride along on every check.
        AllDayReminders.check(context)
    }

    /**
     * Has the calendar store look for the next reminder. It writes down only the nearest one, and
     * is meant to look again when that one's broadcast comes round. From Android 14 on it never
     * hears that broadcast: its receiver is not exported, and an implicit intent no longer reaches
     * one that is not, its own included. A second reminder of the day then waited for the store's
     * check every six hours, or for a change to the calendar, and could be missed.
     *
     * An update to a reminder that does not exist changes nothing, and the store looks again after
     * every such update.
     */
    private fun askForTheNext(context: Context) {
        if (android.os.Build.VERSION.SDK_INT < 34) return
        runCatching {
            context.contentResolver.update(
                ContentUris.withAppendedId(CalendarContract.Reminders.CONTENT_URI, 0),
                ContentValues().apply { put(CalendarContract.Reminders.MINUTES, 0) },
                null,
                null,
            )
        }.onFailure { Log.w(TAG, "Could not ask for the next reminder", it) }
    }

    /** Marks a row still waiting; one another app has marked since it was read keeps that mark. */
    private fun setState(context: Context, rowId: Long, state: Int) {
        runCatching {
            context.contentResolver.update(
                CalendarAlerts.CONTENT_URI,
                ContentValues().apply { put(CalendarAlerts.STATE, state) },
                "${CalendarAlerts._ID} = ? AND ${CalendarAlerts.STATE} = ?",
                arrayOf(rowId.toString(), CalendarAlerts.STATE_SCHEDULED.toString()),
            )
        }.onFailure { Log.w(TAG, "Could not mark alert $rowId", it) }
    }

    /** Marks every fired alert for one occurrence dismissed, and takes its notification away. */
    @Synchronized
    fun dismiss(context: Context, eventId: Long, begin: Long, kind: AllDayKind? = null, allDayKey: String? = null) {
        // A reminder this app made for an all-day event has no row in the store to mark.
        if (kind != null) {
            context.getSystemService(NotificationManager::class.java).cancel(notificationId(eventId, begin, kind, allDayKey))
            return
        }
        runCatching {
            context.contentResolver.update(
                CalendarAlerts.CONTENT_URI,
                ContentValues().apply { put(CalendarAlerts.STATE, CalendarAlerts.STATE_DISMISSED) },
                "${CalendarAlerts.STATE} = ? AND ${CalendarAlerts.EVENT_ID} = ? AND ${CalendarAlerts.BEGIN} = ?",
                arrayOf(CalendarAlerts.STATE_FIRED.toString(), eventId.toString(), begin.toString()),
            )
        }.onFailure { Log.w(TAG, "Could not dismiss $eventId", it) }
        context.getSystemService(NotificationManager::class.java).cancel(notificationId(eventId, begin))
    }

    /** A new alert row, [SNOOZE_MINUTES] from now, which [check] will show like any other. */
    @Synchronized
    fun snooze(context: Context, eventId: Long, begin: Long, end: Long, kind: AllDayKind? = null, allDayKey: String? = null) {
        dismiss(context, eventId, begin, kind, allDayKey)
        if (kind != null) {
            AllDayReminders.snooze(context, eventId, begin, kind, allDayKey)
            return
        }
        val now = System.currentTimeMillis()
        val at = now + SNOOZE_MINUTES * 60_000L
        runCatching {
            context.contentResolver.insert(
                CalendarAlerts.CONTENT_URI,
                ContentValues().apply {
                    put(CalendarAlerts.EVENT_ID, eventId)
                    put(CalendarAlerts.BEGIN, begin)
                    put(CalendarAlerts.END, end)
                    put(CalendarAlerts.ALARM_TIME, at)
                    put(CalendarAlerts.CREATION_TIME, now)
                    put(CalendarAlerts.RECEIVED_TIME, 0)
                    put(CalendarAlerts.NOTIFY_TIME, 0)
                    put(CalendarAlerts.STATE, CalendarAlerts.STATE_SCHEDULED)
                    put(CalendarAlerts.MINUTES, 0)
                },
            )
        }.onFailure { Log.w(TAG, "Could not snooze $eventId", it) }
        setAlarm(context, at)
    }

    private fun scheduleNext(context: Context, now: Long) {
        var next: Long? = null
        runCatching {
            context.contentResolver.query(
                CalendarAlerts.CONTENT_URI,
                arrayOf(CalendarAlerts.ALARM_TIME),
                "${CalendarAlerts.STATE} = ? AND ${CalendarAlerts.ALARM_TIME} > ?",
                arrayOf(CalendarAlerts.STATE_SCHEDULED.toString(), now.toString()),
                "${CalendarAlerts.ALARM_TIME} ASC LIMIT 1",
            )?.use { c -> if (c.moveToFirst()) next = c.getLong(0) }
        }
        next?.let { setAlarm(context, it) }
    }

    private fun setAlarm(context: Context, at: Long) {
        val am = context.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(
            context, 0,
            Intent(context, AlertReceiver::class.java).setAction(ACTION_CHECK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (exactAlarmsAllowed(am)) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    /** Exact alarms need the person's leave from Android 12; before that every app may set them. */
    fun exactAlarmsAllowed(am: AlarmManager): Boolean =
        android.os.Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()

    /** An all-day reminder with a key is numbered by it, so one shown again replaces itself. */
    fun notificationId(eventId: Long, begin: Long, kind: AllDayKind? = null, allDayKey: String? = null): Int =
        if (kind != null && allDayKey != null) {
            allDayKey.hashCode()
        } else {
            (eventId * 31 + begin / 60_000).hashCode().let { if (kind == null) it else it * 31 + kind.code }
        }

    /** "Tomorrow: Bins" and "Today: Bins" for a reminder this app made; the plain title otherwise. */
    fun titleFor(context: Context, title: String, kind: AllDayKind?): String {
        val name = title.ifBlank { context.getString(R.string.untitled) }
        return when (kind) {
            AllDayKind.EVENING -> context.getString(R.string.alert_tomorrow, name)
            AllDayKind.MORNING -> context.getString(R.string.alert_today, name)
            null -> name
        }
    }

    internal fun notify(context: Context, alert: Due, kind: AllDayKind? = null, allDayKey: String? = null) {
        val id = notificationId(alert.eventId, alert.begin, kind, allDayKey)
        val zone = ZoneId.systemDefault()
        val start = CalendarStore.toLocal(alert.begin, alert.allDay, zone)
        val finish = CalendarStore.toLocal(alert.end, alert.allDay, zone)
        val `when` = Dates.span(context, start, finish, alert.allDay)
        val text = listOfNotNull(`when`, alert.location).joinToString("  ·  ")
        val title = titleFor(context, alert.title, kind)

        fun extras(i: Intent) = i.putExtra(EXTRA_EVENT, alert.eventId)
            .putExtra(EXTRA_BEGIN, alert.begin)
            .putExtra(EXTRA_END, alert.end)
            .also { if (kind != null) it.putExtra(EXTRA_KIND, kind.code) }
            .also { if (kind != null && allDayKey != null) it.putExtra(EXTRA_ALL_DAY_KEY, allDayKey) }

        val open = PendingIntent.getActivity(
            context, id,
            extras(Intent(context, OpenReminderActivity::class.java)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val snooze = PendingIntent.getBroadcast(
            context, id,
            extras(Intent(context, AlertActionReceiver::class.java).setAction(ACTION_SNOOZE)),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val dismiss = PendingIntent.getBroadcast(
            context, id,
            extras(Intent(context, AlertActionReceiver::class.java).setAction(ACTION_DISMISS)),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        // The phone's own lock-screen setting decides what a locked phone shows: everything, or
        // only this, which says a reminder is due and when, without the event's name or place.
        val hidden = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.alert_hidden))
            .setContentText(`when`)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        val builder = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(hidden)
            .setContentIntent(open)
            .setDeleteIntent(dismiss)
            .setAutoCancel(true)
            .addAction(0, context.getString(R.string.alert_snooze, SNOOZE_MINUTES), snooze)
            .addAction(0, context.getString(R.string.alert_dismiss), dismiss)

        // On a phone with no light and no colour, a notification alone is easy to miss, so a
        // reminder can bring the event up on the screen itself.
        if (Settings(context).wakeScreen) {
            val full = PendingIntent.getActivity(
                context, id,
                extras(Intent(context, AlertActivity::class.java)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.setFullScreenIntent(full, true)
        }

        runCatching {
            context.getSystemService(NotificationManager::class.java).notify(id, builder.build())
        }.onFailure { Log.w(TAG, "Could not post the reminder for ${alert.eventId}", it) }
    }

    internal data class Due(
        val id: Long,
        val eventId: Long,
        val begin: Long,
        val end: Long,
        val title: String,
        val location: String?,
        val allDay: Boolean,
        val alarmTime: Long = 0L,
        /** The row was marked fired when it was read, by this app or by another calendar app. */
        val fired: Boolean = false,
    ) {
        /** What [AlertRecord] knows this reminder by. */
        val key: String get() = AlertRecord.key(eventId, begin, alarmTime)
    }

    /**
     * A reminder that was due while its event was still on, and is only being seen now that the
     * event is over (the phone was off): there is nothing left to remind anyone of. One due at
     * or after the end - "at start" on an event with no length, or a snooze past the end - is
     * what was asked for, and rings, but only while it is fresh: one seen more than [LATE_MS] after
     * it was due, with the event over by then, is days-old news after the phone was off.
     * A reminder for an event still to come rings however late it is seen.
     */
    internal fun cameTooLate(end: Long, alarmTime: Long, now: Long): Boolean =
        end < now && (alarmTime < end || now - alarmTime > LATE_MS)

    /** How late a reminder due at or after its event's end may still ring. */
    internal const val LATE_MS = 2 * 60 * 60_000L
}

/**
 * The provider's reminder broadcast, this app's own alarm and a boot. It is exported, for the
 * calendar store's broadcast, so whatever any app sends it does no more than a check.
 */
class AlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext
        thread(name = "alerts") {
            try {
                when (intent.action) {
                    AllDayReminders.ACTION -> AllDayReminders.check(app)
                    else -> Alerts.check(app)
                }
            } finally {
                pending.finish()
            }
        }
    }
}

/** Snooze and Dismiss on a reminder: not exported, so only the app's own notifications reach it. */
class AlertActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext
        thread(name = "alerts") {
            try {
                val eventId = intent.getLongExtra(Alerts.EXTRA_EVENT, -1)
                val begin = intent.getLongExtra(Alerts.EXTRA_BEGIN, -1)
                val end = intent.getLongExtra(Alerts.EXTRA_END, -1)
                val kind = AllDayKind.of(intent.getIntExtra(Alerts.EXTRA_KIND, 0))
                val key = intent.getStringExtra(Alerts.EXTRA_ALL_DAY_KEY)
                when (intent.action) {
                    Alerts.ACTION_SNOOZE -> Alerts.snooze(app, eventId, begin, end, kind, key)
                    Alerts.ACTION_DISMISS -> Alerts.dismiss(app, eventId, begin, kind, key)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
