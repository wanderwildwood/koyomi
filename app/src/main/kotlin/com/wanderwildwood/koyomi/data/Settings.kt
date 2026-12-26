package com.wanderwildwood.koyomi.data

import android.content.Context
import java.time.DayOfWeek
import java.time.temporal.WeekFields
import java.util.Locale

/** Which of the four views the app shows. */
enum class View { MONTH, WEEK, DAY, AGENDA }

/** The handful of choices this app remembers, in plain SharedPreferences. */
class Settings(private val context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var openOn: View
        get() = runCatching { View.valueOf(prefs.getString(OPEN_ON, null)!!) }.getOrDefault(View.MONTH)
        set(v) = prefs.edit().putString(OPEN_ON, v.name).apply()

    /** Unset means the phone's own first day of the week. */
    var weekStart: DayOfWeek
        get() = prefs.getInt(WEEK_START, 0).takeIf { it in 1..7 }?.let { DayOfWeek.of(it) }
            ?: WeekFields.of(Locale.getDefault()).firstDayOfWeek
        set(v) = prefs.edit().putInt(WEEK_START, v.value).apply()

    var weekNumbers: Boolean
        get() = prefs.getBoolean(WEEK_NUMBERS, false)
        set(v) = prefs.edit().putBoolean(WEEK_NUMBERS, v).apply()

    /** What a day of the month view says of its events. */
    var monthShows: MonthShows
        get() = runCatching { MonthShows.valueOf(prefs.getString(MONTH_SHOWS, null)!!) }.getOrDefault(MonthShows.FIT)
        set(v) = prefs.edit().putString(MONTH_SHOWS, v.name).apply()

    var defaultCalendar: Long
        get() = prefs.getLong(DEFAULT_CALENDAR, -1)
        set(v) = prefs.edit().putLong(DEFAULT_CALENDAR, v).apply()

    /** Minutes before a new event; -1 for none. */
    var defaultReminder: Int
        get() = prefs.getInt(DEFAULT_REMINDER, 10)
        set(v) = prefs.edit().putInt(DEFAULT_REMINDER, v).apply()

    /**
     * The reminder of a new all-day event, as [AllDayReminder] counts it; null for none. Until
     * it is chosen it is what it was before there was a choice: the day before at 9:00, or
     * none while [defaultReminder] is none.
     */
    var defaultAllDayReminder: Int?
        get() = when {
            prefs.contains(DEFAULT_ALL_DAY_REMINDER) ->
                prefs.getInt(DEFAULT_ALL_DAY_REMINDER, AllDayReminder.DEFAULT).takeIf { it != NO_REMINDER }
            defaultReminder < 0 -> null
            else -> AllDayReminder.DEFAULT
        }
        set(v) = prefs.edit().putInt(DEFAULT_ALL_DAY_REMINDER, v ?: NO_REMINDER).apply()

    /**
     * Whether the views turn sideways when the phone does. The Kompakt's own settings have no
     * auto-rotate switch and it starts off, so following the phone alone left landscape out of
     * reach for nearly everyone.
     */
    var turnWithPhone: Boolean
        get() = prefs.getBoolean(TURN_WITH_PHONE, true)
        set(v) = prefs.edit().putBoolean(TURN_WITH_PHONE, v).apply()

    /** Whether a reminder lights the screen with the event, rather than only notifying. */
    var wakeScreen: Boolean
        get() = prefs.getBoolean(WAKE_SCREEN, true)
        set(v) = prefs.edit().putBoolean(WAKE_SCREEN, v).apply()

    /**
     * Whether today's events are handed to Glance for the lock screen. Off for a new install,
     * since 0.1.41; on for an install from before then, which had it on without ever saving
     * the choice and would otherwise have lost its events from the lock screen with the update.
     */
    var lockScreen: Boolean
        get() = prefs.getBoolean(LOCK_SCREEN, lockScreenDefault(firstInstall()))
        set(v) = prefs.edit().putBoolean(LOCK_SCREEN, v).apply()

    private fun firstInstall(): Long = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime
    }.getOrDefault(Long.MAX_VALUE)

    /**
     * Whether the lock screen, once today has nothing left, names the next event to come.
     * Off until switched on: it puts what is coming on a screen anyone can pick up.
     */
    var lockScreenNext: Boolean
        get() = prefs.getBoolean(LOCK_SCREEN_NEXT, false)
        set(v) = prefs.edit().putBoolean(LOCK_SCREEN_NEXT, v).apply()

    /** Said to be switched on in DuraSpeed's list, which no app can read; see DuraSpeed. */
    var duraSpeedAllowed: Boolean
        get() = prefs.getBoolean(DURASPEED_ALLOWED, false)
        set(v) = prefs.edit().putBoolean(DURASPEED_ALLOWED, v).apply()

    /** The newest system stop already looked at. */
    var duraSpeedStopSeen: Long
        get() = prefs.getLong(DURASPEED_STOP_SEEN, 0)
        set(v) = prefs.edit().putLong(DURASPEED_STOP_SEEN, v).apply()

    /** What a calendar does about its all-day events; off until chosen. */
    fun allDay(calendarId: Long): AllDaySetting = AllDaySetting.decode(prefs.getString("$ALL_DAY$calendarId", null))

    fun setAllDay(calendarId: Long, setting: AllDaySetting) {
        prefs.edit().apply {
            if (setting.mode == AllDayMode.OFF) remove("$ALL_DAY$calendarId") else putString("$ALL_DAY$calendarId", setting.encode())
        }.apply()
    }

    /** Every calendar that reminds, by id. */
    fun allDayOn(): Map<Long, AllDaySetting> = prefs.all.keys
        .filter { it.startsWith(ALL_DAY) }
        .mapNotNull { key ->
            val id = key.removePrefix(ALL_DAY).toLongOrNull() ?: return@mapNotNull null
            val setting = allDay(id)
            if (setting.mode == AllDayMode.OFF) null else id to setting
        }
        .toMap()

    private companion object {
        const val ALL_DAY = "all_day_"

        const val DURASPEED_ALLOWED = "duraspeed_allowed"
        const val DURASPEED_STOP_SEEN = "duraspeed_stop_seen"
        const val LOCK_SCREEN = "lock_screen"
        const val LOCK_SCREEN_NEXT = "lock_screen_next"
        const val OPEN_ON = "open_on"
        const val WEEK_START = "week_start"
        const val WEEK_NUMBERS = "week_numbers"
        const val MONTH_SHOWS = "month_shows"
        const val DEFAULT_CALENDAR = "default_calendar"
        const val DEFAULT_REMINDER = "default_reminder"

        // Not "all_day_…": every key that starts so is taken for a calendar's own setting.
        const val DEFAULT_ALL_DAY_REMINDER = "default_all_day_reminder"

        /** Stored for "none": any ordinary number, negative ones too, is a real reminder. */
        const val NO_REMINDER = Int.MIN_VALUE
        const val WAKE_SCREEN = "wake_screen"
        const val TURN_WITH_PHONE = "turn_with_phone"
    }
}

/** The names of a day's events in the month view, [most] of them at most, or only a [DOT] that there are any. */
enum class MonthShows(val most: Int) { FIT(Int.MAX_VALUE), TWO(2), ONE(1), DOT(0) }

/** When 0.1.41, the first with lock-screen events off until switched on, was released. */
internal const val LOCK_SCREEN_OFF_SINCE = 1_793_370_921_000L // 2026-10-30T14:35:21Z

/** The lock-screen switch while it has never been touched, by when the app was installed. */
internal fun lockScreenDefault(firstInstall: Long): Boolean = firstInstall < LOCK_SCREEN_OFF_SINCE
