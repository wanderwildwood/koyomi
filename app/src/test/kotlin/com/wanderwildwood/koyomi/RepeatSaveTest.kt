package com.wanderwildwood.koyomi

import com.wanderwildwood.koyomi.repeat.RepeatRule
import com.wanderwildwood.koyomi.repeat.packRule
import com.wanderwildwood.koyomi.repeat.unpackRule
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class RepeatSaveTest {
    @Test
    fun aRuleComesBackAsItWas() {
        val rules = listOf(
            RepeatRule(),
            RepeatRule(
                freq = RepeatRule.Freq.MONTHLY,
                interval = 3,
                weekdays = setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY),
                monthly = RepeatRule.Monthly.BY_WEEKDAY,
                nth = -1,
                end = RepeatRule.End.DATE,
                until = LocalDate.of(2027, 3, 1),
                count = 42,
            ),
        )
        for (rule in rules) assertEquals(rule, unpackRule(packRule(rule)))
    }
}
