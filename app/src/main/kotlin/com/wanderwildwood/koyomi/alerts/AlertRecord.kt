package com.wanderwildwood.koyomi.alerts

import android.content.Context

/**
 * What [Alerts] has shown, kept by this app itself: the calendar store's alert table is shared,
 * and a row marked fired there may have been marked by another calendar app that this one never
 * got to see. Etar keeps the same kind of record for the same reason.
 *
 * A reminder is known by its event, its occurrence and the time it was due. The time due is part
 * of it so that a second reminder for the same occurrence, or a snooze, is one of its own.
 */
internal class AlertRecord(context: Context) {
    private val file = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** Whether anything was ever written here, an empty record included. */
    val begun: Boolean get() = file.contains(SHOWN)

    fun shown(): Set<String> = file.getStringSet(SHOWN, emptySet()).orEmpty()

    /** commit, not apply: the reminder is shown next, and the process may not outlive it by much. */
    fun save(shown: Set<String>, now: Long) {
        file.edit().putStringSet(SHOWN, kept(shown, now)).commit()
    }

    enum class Act {
        /** Show it, unless its event is over or gone. */
        SHOW,

        /** Shown already, but the row is waiting again (the store wrote it anew): only mark it. */
        MARK,

        /** Nothing to do. */
        LEAVE,
    }

    companion object {
        private const val FILE = "alerts_shown"
        private const val SHOWN = "shown"

        /**
         * How long after it was due a row that another app marked still counts as news here. After
         * a restart the store brings back the last two hours' reminders; the third hour is room for
         * a slow start.
         */
        const val TAKEN_MS = 3 * 60 * 60_000L

        /**
         * How long a reminder is remembered: longer than the week the store keeps its rows, so
         * that a clock set wrong and then right again does not ring an old one.
         */
        const val KEEP_MS = 8 * 24 * 60 * 60_000L

        fun key(eventId: Long, begin: Long, alarmTime: Long): String = "$eventId/$begin/$alarmTime"

        /**
         * What to do with a row of the table, waiting or [fired], due at [alarmTime]. Dismissed
         * rows are never read, so they never get here. A waiting row rings however late it is
         * seen, as it always has; a fired one only while it is fresh.
         */
        fun decide(fired: Boolean, shown: Boolean, alarmTime: Long, now: Long): Act = when {
            shown -> if (fired) Act.LEAVE else Act.MARK
            !fired -> Act.SHOW
            // Still to come by a clock that has been set back.
            alarmTime > now -> Act.LEAVE
            now - alarmTime > TAKEN_MS -> Act.LEAVE
            else -> Act.SHOW
        }

        /** The record without what is too old to matter. */
        fun kept(shown: Set<String>, now: Long): Set<String> =
            shown.filterTo(mutableSetOf()) { (it.substringAfterLast('/').toLongOrNull() ?: 0L) >= now - KEEP_MS }
    }
}
