package com.wanderwildwood.koyomi.repeat

import java.time.DayOfWeek
import java.time.LocalDate

/** A rule being set, as plain strings, so it outlives a turn of the phone. [unpackRule] reads it back. */
fun packRule(rule: RepeatRule): List<String> = listOf(
    rule.freq.name,
    rule.interval.toString(),
    rule.weekdays.joinToString(",") { it.name },
    rule.monthly.name,
    rule.nth.toString(),
    rule.end.name,
    rule.until?.toString().orEmpty(),
    rule.count.toString(),
)

fun unpackRule(saved: List<String>): RepeatRule = RepeatRule(
    freq = RepeatRule.Freq.valueOf(saved[0]),
    interval = saved[1].toInt(),
    weekdays = saved[2].split(",").filter { it.isNotEmpty() }.map { DayOfWeek.valueOf(it) }.toSet(),
    monthly = RepeatRule.Monthly.valueOf(saved[3]),
    nth = saved[4].toInt(),
    end = RepeatRule.End.valueOf(saved[5]),
    until = saved[6].takeIf { it.isNotEmpty() }?.let { LocalDate.parse(it) },
    count = saved[7].toInt(),
)
