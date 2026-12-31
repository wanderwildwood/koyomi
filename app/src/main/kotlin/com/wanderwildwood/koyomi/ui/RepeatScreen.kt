package com.wanderwildwood.koyomi.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import com.wanderwildwood.koyomi.repeat.packRule
import com.wanderwildwood.koyomi.repeat.unpackRule
import java.time.DayOfWeek
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.radio_button.RadioButtonMMD
import com.mudita.mmd.components.text.TextMMD
import com.wanderwildwood.koyomi.AppModel
import com.wanderwildwood.koyomi.R
import com.wanderwildwood.koyomi.repeat.RepeatRule
import com.wanderwildwood.koyomi.repeat.RepeatRule.End
import com.wanderwildwood.koyomi.repeat.RepeatRule.Freq
import com.wanderwildwood.koyomi.repeat.RepeatRule.Monthly
import com.wanderwildwood.koyomi.repeat.RepeatText
import java.time.format.TextStyle
import java.util.Locale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics

/**
 * How an event repeats: Etar's repeat picker. The rule said back in words is the large thing on
 * the page, how often is one tap under it, the weekdays of a weekly rule are under that, and the
 * rest are quiet rows that say what they are set to and open a short dialog.
 *
 * A rule this page cannot hold never gets here; the editor shows it and leaves it as it is.
 */
@Composable
fun RepeatScreen(model: AppModel) {
    val context = LocalContext.current
    val d = model.draft
    val start = d.startDate
    var repeats by rememberSaveable { mutableStateOf(d.rrule != null) }
    var rule by rememberSaveable(stateSaver = listSaver<RepeatRule, String>(save = { packRule(it) }, restore = { unpackRule(it) })) {
        mutableStateOf(d.rrule?.let { RepeatRule.from(it, start, d.allDay) } ?: RepeatRule.fresh(Freq.WEEKLY, start))
    }
    var open by rememberSaveable { mutableStateOf<Ask?>(null) }
    var pickingUntil by rememberSaveable { mutableStateOf(false) }

    fun done() {
        model.draft = model.draft.copy(
            rrule = if (repeats) rule.toRrule(start, d.allDay, model.settings.weekStart) else null,
        )
        model.pop()
    }

    val unit = when (rule.freq) {
        Freq.DAILY -> R.plurals.unit_days
        Freq.WEEKLY -> R.plurals.unit_weeks
        Freq.MONTHLY -> R.plurals.unit_months
        Freq.YEARLY -> R.plurals.unit_years
    }
    val howOften = pluralStringResource(unit, rule.interval, rule.interval)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBarMMD(
                title = { TextMMD(text = stringResource(R.string.event_repeats)) },
                navigationIcon = { BarButton(Icons.Close, stringResource(R.string.cd_discard)) { model.pop() } },
                actions = {
                    Box(Modifier.height(48.dp).clickable { done() }.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        TextMMD(text = stringResource(R.string.done), style = MaterialTheme.typography.bodyMedium)
                    }
                },
            )
        },
    ) { padding ->
        PagedColumn(Modifier.fillMaxSize().padding(padding), contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 12.dp), showCutRow = true) {
            item {
                TextMMD(
                    text = if (repeats) RepeatText.of(context.resources, rule, start) else stringResource(R.string.repeat_never),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 20.dp, bottom = 16.dp).semantics { heading() },
                )
            }
            item {
                Frequencies(if (repeats) rule.freq else null) { f ->
                    if (f == null) {
                        repeats = false
                    } else {
                        repeats = true
                        if (rule.freq != f) rule = rule.copy(freq = f)
                    }
                }
            }
            if (repeats) {
                if (rule.freq == Freq.WEEKLY) {
                    item {
                        Weekdays(model.settings.weekStart, rule.weekdays) { day ->
                            // Never none: a weekly rule with no day is not a rule.
                            val next = toggled(rule.weekdays, day)
                            if (next.isNotEmpty()) rule = rule.copy(weekdays = next)
                        }
                    }
                }
                item {
                    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                        DottedRule(start = 0.dp, end = 0.dp)
                        QuietRow(stringResource(R.string.repeat_how_often), howOften) { open = Ask.HOW_OFTEN }
                        DottedRule(start = 0.dp, end = 0.dp)
                    }
                }
                if (rule.freq == Freq.MONTHLY) {
                    item {
                        QuietRow(
                            stringResource(R.string.repeat_which_day),
                            if (rule.monthly == Monthly.BY_DATE) {
                                stringResource(R.string.repeat_on_day_long, start.dayOfMonth)
                            } else {
                                stringResource(R.string.repeat_on, RepeatText.nthWeekday(context.resources, rule.nth, start.dayOfWeek))
                            },
                        ) { open = Ask.WHICH_DAY }
                        DottedRule(start = 0.dp, end = 0.dp)
                    }
                }
                item {
                    QuietRow(
                        stringResource(R.string.repeat_ends),
                        when (rule.end) {
                            End.NEVER -> stringResource(R.string.repeat_end_never)
                            End.DATE -> stringResource(R.string.repeat_end_on, Dates.long(rule.until ?: start))
                            End.COUNT -> pluralStringResource(R.plurals.unit_times, rule.count, rule.count)
                        },
                    ) { open = Ask.ENDS }
                    DottedRule(start = 0.dp, end = 0.dp)
                }
            }
        }
    }

    val close = { open = null }
    when (open) {
        Ask.HOW_OFTEN -> RepeatDialog(
            stringResource(R.string.repeat_how_often),
            close,
            listOf({
                Stepper(
                    text = howOften,
                    onLess = { rule = rule.copy(interval = (rule.interval - 1).coerceAtLeast(1)) },
                    onMore = { rule = rule.copy(interval = (rule.interval + 1).coerceAtMost(99)) },
                )
            }),
        )

        Ask.WHICH_DAY -> {
            val nth = RepeatRule.nthOf(start)
            val rows = mutableListOf<@Composable () -> Unit>()
            rows.add {
                Radio(stringResource(R.string.repeat_on_day_long, start.dayOfMonth), rule.monthly == Monthly.BY_DATE) {
                    rule = rule.copy(monthly = Monthly.BY_DATE)
                    close()
                }
            }
            // A fifth weekday does not come every month, so it is offered only as "last".
            if (nth <= 4) {
                rows.add {
                    Radio(
                        stringResource(R.string.repeat_on, RepeatText.nthWeekday(context.resources, nth, start.dayOfWeek)),
                        rule.monthly == Monthly.BY_WEEKDAY && rule.nth == nth,
                    ) {
                        rule = rule.copy(monthly = Monthly.BY_WEEKDAY, nth = nth)
                        close()
                    }
                }
            }
            if (RepeatRule.isLastOfMonth(start)) {
                rows.add {
                    Radio(
                        stringResource(R.string.repeat_on, RepeatText.nthWeekday(context.resources, -1, start.dayOfWeek)),
                        rule.monthly == Monthly.BY_WEEKDAY && rule.nth == -1,
                    ) {
                        rule = rule.copy(monthly = Monthly.BY_WEEKDAY, nth = -1)
                        close()
                    }
                }
            }
            RepeatDialog(stringResource(R.string.repeat_which_day), close, rows)
        }

        Ask.ENDS -> {
            val rows = mutableListOf<@Composable () -> Unit>(
                {
                    Radio(stringResource(R.string.repeat_end_never), rule.end == End.NEVER) {
                        rule = rule.copy(end = End.NEVER)
                        close()
                    }
                },
                {
                    Radio(stringResource(R.string.repeat_end_on, Dates.long(rule.until ?: start)), rule.end == End.DATE) {
                        rule = rule.copy(end = End.DATE)
                        close()
                        pickingUntil = true
                    }
                },
                // Stays open, for the number to be set under it.
                { Radio(stringResource(R.string.repeat_end_after), rule.end == End.COUNT) { rule = rule.copy(end = End.COUNT) } },
            )
            if (rule.end == End.COUNT) {
                rows.add {
                    Stepper(
                        text = pluralStringResource(R.plurals.unit_times, rule.count, rule.count),
                        onLess = { rule = rule.copy(count = (rule.count - 1).coerceAtLeast(1)) },
                        onMore = { rule = rule.copy(count = (rule.count + 1).coerceAtMost(999)) },
                    )
                }
            }
            RepeatDialog(stringResource(R.string.repeat_ends), close, rows)
        }

        null -> Unit
    }

    if (pickingUntil) {
        DateDialog(
            initial = rule.until ?: start,
            onPick = { rule = rule.copy(until = if (it.isBefore(start)) start else it, end = End.DATE) },
            onDismiss = { pickingUntil = false },
        )
    }
}

/** Which of the quiet rows has its dialog up. */
private enum class Ask { HOW_OFTEN, WHICH_DAY, ENDS }

/** How often, one tap: null is not at all. A screen reader hears each in full. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Frequencies(chosen: Freq?, onPick: (Freq?) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        listOf(
            Triple(null, R.string.repeat_tab_never, R.string.repeat_never),
            Triple(Freq.DAILY, R.string.repeat_tab_day, R.string.repeat_pick_daily),
            Triple(Freq.WEEKLY, R.string.repeat_tab_week, R.string.repeat_pick_weekly),
            Triple(Freq.MONTHLY, R.string.repeat_tab_month, R.string.repeat_pick_monthly),
            Triple(Freq.YEARLY, R.string.repeat_tab_year, R.string.repeat_pick_yearly),
        ).forEach { (freq, label, spoken) ->
            val on = chosen == freq
            val said = stringResource(spoken)
            Box(
                Modifier
                    .heightIn(min = 48.dp)
                    .widthIn(min = 48.dp)
                    .selectable(selected = on, role = Role.RadioButton) { onPick(freq) }
                    .semantics { contentDescription = said },
                contentAlignment = Alignment.Center,
            ) {
                Chip(stringResource(label), on)
            }
        }
    }
}

/** The days of a weekly rule, in the week's own order, any number of them. */
@Composable
private fun Weekdays(first: DayOfWeek, chosen: Set<DayOfWeek>, onToggle: (DayOfWeek) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 16.dp)) {
        (0L..6L).map { first.plus(it) }.forEach { day ->
            val on = day in chosen
            val said = day.getDisplayName(TextStyle.FULL, Locale.getDefault())
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .toggleable(value = on, role = Role.Checkbox) { onToggle(day) }
                    .semantics { contentDescription = said },
                contentAlignment = Alignment.Center,
            ) {
                Chip(day.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2), on)
            }
        }
    }
}

/** A choice's word: white on black when chosen, bare when not. */
@Composable
private fun Chip(label: String, on: Boolean) {
    val ink = MaterialTheme.colorScheme.onSurface
    val paper = MaterialTheme.colorScheme.surface
    Box(
        Modifier
            .background(if (on) ink else paper, RoundedCornerShape(6.dp))
            .heightIn(min = 36.dp)
            .widthIn(min = 36.dp)
            .padding(horizontal = 4.dp)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        TextMMD(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (on) paper else ink,
            fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** A row that says what it is and, under that, what it is set to; a press changes it. */
@Composable
private fun QuietRow(title: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            TextMMD(text = title, style = MaterialTheme.typography.bodyMedium)
            TextMMD(text = value, style = MaterialTheme.typography.labelSmall)
        }
        Icon(
            imageVector = Icons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp),
        )
    }
}

/** A short dialog: its name, its rows (paged only if they do not fit), and Done. */
@Composable
private fun RepeatDialog(title: String, onClose: () -> Unit, rows: List<@Composable () -> Unit>) {
    EInkDialog(onDismiss = onClose) {
        TextMMD(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(6.dp))
        ShortOrPaged(Modifier.weight(1f, fill = false), rows)
        Spacer(Modifier.height(12.dp))
        HouseButton(stringResource(R.string.done), onClose, Modifier.fillMaxWidth())
    }
}

@Composable
private fun Radio(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().semantics { role = Role.RadioButton; this.selected = selected }.clickable(onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButtonMMD(selected = selected, onClick = null)
        Spacer(Modifier.width(8.dp))
        TextMMD(text = label, style = MaterialTheme.typography.bodyMedium)
    }
}

/** A number set by presses, one at a time: − 3 weeks +. */
@Composable
private fun Stepper(text: String, onLess: () -> Unit, onMore: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        StepButton("−", onLess)
        TextMMD(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
        )
        StepButton("+", onMore)
    }
}

@Composable
private fun StepButton(label: String, onClick: () -> Unit) {
    HouseButton(label, onClick, Modifier.size(48.dp), compact = true)
}
