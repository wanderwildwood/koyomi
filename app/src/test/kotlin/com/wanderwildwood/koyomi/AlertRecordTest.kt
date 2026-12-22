package com.wanderwildwood.koyomi

import com.wanderwildwood.koyomi.alerts.AlertRecord
import com.wanderwildwood.koyomi.alerts.AlertRecord.Act
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertRecordTest {
    private val minute = 60_000L
    private val hour = 60 * minute
    private val due = 1_800_000_000_000L

    private fun decide(fired: Boolean, shown: Boolean, late: Long) =
        AlertRecord.decide(fired, shown, alarmTime = due, now = due + late)

    @Test
    fun `a waiting row is shown, however late`() {
        assertEquals(Act.SHOW, decide(fired = false, shown = false, late = 0))
        assertEquals(Act.SHOW, decide(fired = false, shown = false, late = 48 * hour))
    }

    @Test
    fun `a row another app marked first is shown`() {
        assertEquals(Act.SHOW, decide(fired = true, shown = false, late = 50))
    }

    @Test
    fun `a second look shows nothing, whoever marked the row`() {
        assertEquals(Act.LEAVE, decide(fired = true, shown = true, late = 50))
    }

    @Test
    fun `a row the store wrote anew is marked and not shown again`() {
        assertEquals(Act.MARK, decide(fired = false, shown = true, late = 5 * minute))
    }

    @Test
    fun `a restart brings back the last two hours and not yesterday`() {
        assertEquals(Act.SHOW, decide(fired = true, shown = false, late = 2 * hour + 5 * minute))
        assertEquals(Act.LEAVE, decide(fired = true, shown = false, late = AlertRecord.TAKEN_MS + 1))
        assertEquals(Act.LEAVE, decide(fired = true, shown = false, late = 24 * hour))
    }

    @Test
    fun `a fired row still to come, after the clock was set back, waits`() {
        assertEquals(Act.LEAVE, decide(fired = true, shown = false, late = -hour))
    }

    @Test
    fun `a snooze, another reminder and another occurrence are each their own`() {
        val begin = due + 10 * minute
        val first = AlertRecord.key(7, begin, due)
        assertEquals(first, AlertRecord.key(7, begin, due))
        assertNotEquals(first, AlertRecord.key(7, begin, due + 10 * minute))
        assertNotEquals(first, AlertRecord.key(7, begin + 24 * hour, due))
        assertNotEquals(first, AlertRecord.key(8, begin, due))
    }

    @Test
    fun `a reminder outlasts its row in the store, then is forgotten`() {
        val key = AlertRecord.key(7, due + 10 * minute, due)
        assertTrue(key in AlertRecord.kept(setOf(key), due + 7 * 24 * hour))
        assertFalse(key in AlertRecord.kept(setOf(key), due + AlertRecord.KEEP_MS + 1))
    }

    @Test
    fun `an occurrence with its begin far off is kept by when it was due`() {
        val key = AlertRecord.key(7, due + 300 * 24 * hour, due)
        assertTrue(AlertRecord.kept(setOf(key), due + AlertRecord.KEEP_MS + 1).isEmpty())
    }

    @Test
    fun `a clock set back forgets nothing`() {
        val key = AlertRecord.key(7, due, due)
        assertEquals(setOf(key), AlertRecord.kept(setOf(key), due - 400 * 24 * hour))
    }
}
