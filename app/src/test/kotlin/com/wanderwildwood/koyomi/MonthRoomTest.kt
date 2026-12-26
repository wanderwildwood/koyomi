package com.wanderwildwood.koyomi

import com.wanderwildwood.koyomi.ui.monthRoom
import com.wanderwildwood.koyomi.ui.monthRows
import org.junit.Assert.assertEquals
import org.junit.Test

class MonthRoomTest {
    // A cell holds its number row and then whole 13 dp lines.
    @Test fun wholeLinesUnderTheNumber() {
        assertEquals(0, monthRoom(16f, 17f, 13f))
        assertEquals(1, monthRoom(30f, 17f, 13f))
        assertEquals(2, monthRoom(43f, 17f, 13f))
        assertEquals(4, monthRoom(70f, 17f, 13f))
    }

    // The screen on its side is 366 dp tall on a Kompakt, less an 18 dp gesture bar; the status
    // bar is hidden there. One 48 dp header line and a short weekday row leave five weeks three
    // lines each and six weeks two; with the status bar it was two and one, and with the old top
    // bar, tab row and foot (about 180 dp) none.
    @Test fun fiveWeeksOnTheSideHoldThreeLines() {
        val hidden = 366f - 18f - 48f - 15f
        // The week's dashed rule takes 1 dp of each row; the day number row is 15 dp there.
        assertEquals(3, monthRoom(hidden / 5 - 1f, 15f, 13f))
        assertEquals(2, monthRoom(hidden / 6 - 1f, 15f, 13f))
        val shown = hidden - 24f
        assertEquals(2, monthRoom(shown / 5 - 1f, 17f, 13f))
        val before = 366f - 42f - 180f - 20f
        assertEquals(0, monthRoom(before / 5, 17f, 13f))
    }

    /** A Kompakt at a text size of 1.3, five weeks: 80 dp a week, a 19 dp number row and 16 dp lines grown by as much. */
    @Test
    fun aCellJustShortOfALineMakesRoomForIt() {
        assertEquals(2, monthRoom(80f, 24.7f, 20.8f))
        val rows = monthRows(80f, 24.7f, 20.8f)
        assertEquals(3, rows.room)
        assertEquals(80f, rows.number + 3 * rows.line, 0.01f)
        // Never tighter than the letters stand.
        assert(rows.number >= 24.7f * 0.74f && rows.line >= 20.8f * 0.92f)
    }

    /** From Android 14 on 14sp at 1.3 is 18.8 dp, not 18.2, and the same cell is shorter of the line. */
    @Test
    fun andOnANewerAndroidToo() {
        val grown = 18.8f / 14f
        assertEquals(2, monthRoom(80f, 19f * grown, 16f * grown))
        assertEquals(3, monthRows(80f, 19f * grown, 16f * grown).room)
    }

    @Test
    fun aCellFarFromAnotherLineStaysAsItWas() {
        val rows = monthRows(70f, 24.7f, 20.8f)
        assertEquals(2, rows.room)
        assertEquals(24.7f, rows.number, 0f)
        assertEquals(20.8f, rows.line, 0f)
    }

    @Test
    fun noMoreLinesThanAreWanted() {
        assertEquals(2, monthRows(80f, 24.7f, 20.8f, 2).room)
        assertEquals(24.7f, monthRows(80f, 24.7f, 20.8f, 2).number, 0f)
        assertEquals(1, monthRows(80f, 24.7f, 20.8f, 1).room)
        assertEquals(0, monthRows(80f, 24.7f, 20.8f, 0).room)
        // Two are wanted and only the closer lines give them.
        assertEquals(2, monthRows(62f, 24.7f, 20.8f, 2).room)
    }
}
