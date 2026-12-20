package com.wunderhand.app.features.shop

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.wunderhand.core.DatedHours
import com.wunderhand.core.DatedHoursWords
import com.wunderhand.core.HoursResponse
import com.wunderhand.design.ConfirmDialog
import com.wunderhand.design.DashedButton
import com.wunderhand.design.Hint
import com.wunderhand.design.SwitchRow
import com.wunderhand.design.WHCard
import com.wunderhand.design.WHColors
import com.wunderhand.design.WHField
import com.wunderhand.design.WHType
import com.wunderhand.design.WordsButton
import java.time.LocalDate

// Different hours on some dates (chairtime `lib/shop/dated-hours.ts`, the web's
// Shop → Working hours → Add different hours): open 08:00 to 18:00 for the
// fortnight before Christmas and back to the usual afternoons after, without
// anybody having to remember to change the week back.
//
// Two pieces, both on Working hours and both under its model (HoursViewModel):
// the list under the week, and the form that takes the screen.

/**
 * Under the week: the periods running or still to come, and the way to add
 * one. A row opens its form; taking one away is in there, as on the web.
 *
 * @param bringIntoView the form was just left, so this — at the foot of a long
 *   screen that opens at its top — is where somebody was.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DatedHoursSection(dated: DatedHours, notice: String?, bringIntoView: Boolean, onShown: () -> Unit, onAdd: () -> Unit, onChange: (String) -> Unit) {
    val intoView = remember { BringIntoViewRequester() }
    LaunchedEffect(bringIntoView) { if (bringIntoView) { intoView.bringIntoView(); onShown() } }
    Column(Modifier.padding(top = 26.dp).bringIntoViewRequester(intoView).testTag("datedHours-list")) {
        Text(DatedHoursWords.HEADING, Modifier.padding(start = 4.dp).semantics { heading() }.testTag("datedHeading"), style = WHType.Semi14, color = WHColors.Neutral700)
        Text(DatedHoursWords.INTRO, Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp).widthIn(max = 520.dp), style = WHType.Body, color = WHColors.Neutral800)
        Notice(notice, "datedNotice")
        if (dated.periods.isNotEmpty()) Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (period in dated.periods) PeriodCard(period) { onChange(period.id) }
        }
        DashedButton(DatedHoursWords.ADD, onAdd, Modifier.padding(top = 14.dp).testTag("datedAdd"))
    }
}

/** The dates, then what they are and the week in a line. The whole card is the way in. */
@Composable
private fun PeriodCard(period: DatedHours.Period, onOpen: () -> Unit) {
    WHCard(Modifier.testTag("datedPeriod-${period.id}")) {
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = DatedHoursWords.TITLE_CHANGE, onClick = onOpen).padding(horizontal = 16.dp, vertical = 12.dp).semantics(mergeDescendants = true) { },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(DatedHoursWords.whenLine(period), style = WHType.RowName, color = WHColors.Ink)
                Text(DatedHoursWords.whatLine(period), style = WHType.Meta, color = WHColors.Neutral700)
            }
            // What pressing it does is already the row's click label; said twice it is noise.
            Text(DatedHoursWords.CHANGE, Modifier.clearAndSetSemantics { }, style = WHType.BarAction, color = WHColors.Accent)
        }
    }
}

/** The time being picked: a day's, or — with no day — one of the two that go to every working day. */
private data class ClockPick(val weekday: Int?, val isOpening: Boolean)

/**
 * The form: the dates, what they are for, and a week of rows — the same rows
 * as the usual week, of which only the days the dates reach are drawn.
 *
 * A page and not a panel under the list, as Time off has: seven rows and a
 * save button want the screen. It is this screen's and not a route of its
 * own, so the week behind it is not read again on the way back and nothing
 * half changed there is lost.
 *
 * @param fallbackName whose week it replaces, should chairtime name nobody.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DatedHoursEditor(model: HoursViewModel, hours: HoursResponse, form: DatedForm, fallbackName: String) {
    val draft = form.draft
    val person = hours.person?.name ?: fallbackName
    val firstName = person.substringBefore(' ')
    /** Named only where there is more than one: "here" would not say which. */
    val outletName = hours.outlet?.name?.takeIf { hours.outlets.size > 1 }
    /** The day being picked: true for the first, false for the last. */
    var pickingDay by remember { mutableStateOf<Boolean?>(null) }
    var pickingTime by remember { mutableStateOf<ClockPick?>(null) }
    var removing by remember { mutableStateOf(false) }
    val problemIntoView = remember { BringIntoViewRequester() }
    // A refusal arrives at the top of a form whose button is at its foot.
    LaunchedEffect(form.problem) { if (form.problem != null) problemIntoView.bringIntoView() }

    BackHandler { model.closeDated() }
    SettingPage(
        if (draft.isNew) DatedHoursWords.TITLE_NEW else DatedHoursWords.TITLE_CHANGE, "datedHours", onBack = { model.closeDated() },
        intro = listOfNotNull(person, outletName).joinToString(" · "), eyebrow = "Working hours", closeLabel = "Back to working hours",
        save = if (draft.isNew) DatedHoursWords.SAVE_NEW else DatedHoursWords.SAVE_CHANGE, onSave = { model.saveDated() }, isSaving = form.isSaving,
    ) {
        Text(DatedHoursWords.about(firstName), Modifier.padding(top = 8.dp).widthIn(max = 520.dp), style = WHType.Body, color = WHColors.Neutral800)
        Box(Modifier.bringIntoViewRequester(problemIntoView)) { Problem(form.problem, "datedProblem") }

        Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DayField(DatedHoursWords.FIRST_DAY, draft.from, form.problem?.field == "from", Modifier.testTag("field-datedFrom")) { pickingDay = true }
            DayField(DatedHoursWords.LAST_DAY, draft.to, form.problem?.field == "to", Modifier.testTag("field-datedTo")) { pickingDay = false }
            WHField(DatedHoursWords.WHAT_FOR, draft.note, { v -> model.editDated { it.withNote(v) } }, inputModifier = Modifier.testTag("field-datedNote"),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done), isProblem = form.problem?.field == "note", placeholder = DatedHoursWords.WHAT_FOR_EXAMPLE)
            Hint(DatedHoursWords.WHAT_FOR_HINT)
        }

        // One day's hours need no "every day".
        if (draft.showing.size > 1) WHCard(Modifier.padding(top = 16.dp).testTag("datedSame")) {
            Column(Modifier.padding(horizontal = 16.dp).padding(top = 14.dp, bottom = 6.dp)) {
                Text(DatedHoursWords.SAME_EVERY_DAY, style = WHType.Semi14, color = WHColors.Ink)
                Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TimeBox(draft.everyOpens, "Opens at ${draft.everyOpens}, every day", false, Modifier.testTag("datedAllOpens")) { pickingTime = ClockPick(null, true) }
                    Text("to", Modifier.clearAndSetSemantics { }, style = WHType.Meta, color = WHColors.Neutral700)
                    TimeBox(draft.everyCloses, "Closes at ${draft.everyCloses}, every day", false, Modifier.testTag("datedAllCloses")) { pickingTime = ClockPick(null, false) }
                }
                WordsButton(DatedHoursWords.USE_FOR_EVERY_DAY, { model.editDated { it.useForEveryWorkingDay() } }, Modifier.padding(top = 4.dp).testTag("datedUseForAll"), color = WHColors.Accent)
            }
        }

        DayHoursCard(
            draft.showing, { w -> draft.row(w).let { DayRow(it.isOn, it.opens, it.closes) } }, form.problemWeekday, Modifier.padding(top = 16.dp), tags = "dated-",
            onSwitch = { weekday, on -> model.editDated { d -> d.edit(weekday) { it.copy(isOn = on) } } }, onPick = { weekday, isOpening -> pickingTime = ClockPick(weekday, isOpening) },
        )

        if (draft.isNew && hours.dated?.mayDoEveryone == true) WHCard(Modifier.padding(top = 16.dp)) {
            SwitchRow(
                DatedHoursWords.EVERYONE, draft.everyone, { on -> model.editDated { it.copy(everyone = on) } }, Modifier.padding(horizontal = 16.dp, vertical = 8.dp).testTag("datedEveryone"),
                hint = DatedHoursWords.everyoneHint(outletName),
            )
        }

        Hint(DatedHoursWords.FOOTNOTE, Modifier.padding(top = 14.dp))

        if (!draft.isNew) WordsButton(DatedHoursWords.REMOVE, { removing = true }, Modifier.padding(top = 10.dp).testTag("datedRemove"), color = WHColors.Accent, enabled = !form.isSaving, loading = form.isRemoving)
    }

    if (removing) ConfirmDialog(
        title = "${DatedHoursWords.REMOVE}?", message = DatedHoursWords.removeMessage(firstName),
        confirm = DatedHoursWords.REMOVE_CONFIRM, onConfirm = { model.removeDated() }, onDismiss = { removing = false },
    )

    pickingDay?.let { first ->
        // Today is the outlet's, as chairtime said it. A period that began last week keeps its first day pickable.
        val today = remember { runCatching { LocalDate.parse(hours.dated?.today.orEmpty()) }.getOrNull() ?: LocalDate.now() }
        val from = runCatching { LocalDate.parse(draft.from) }.getOrNull() ?: today
        val earliest = if (from.isBefore(today)) from else today
        // The last day is never before the first, nor further off than chairtime takes in one go.
        DayPickerDialog(
            shown = if (first) from else runCatching { LocalDate.parse(draft.to) }.getOrNull() ?: from,
            floor = if (first) earliest else from, ceiling = if (first) null else from.plusDays((hours.dated?.maxDays ?: 366) - 1L), years = earliest.year..today.year + 3,
            onChoose = { day -> model.editDated { if (first) it.withFrom(day) else it.withTo(day) } }, onDismiss = { pickingDay = null },
        )
    }

    pickingTime?.let { pick ->
        val weekday = pick.weekday
        val row = weekday?.let(draft::row)
        ClockDialog(
            "${weekday?.let(HoursResponse::dayName) ?: "Every working day"} ${if (pick.isOpening) "opens" else "closes"} at",
            if (pick.isOpening) row?.opens ?: draft.everyOpens else row?.closes ?: draft.everyCloses,
            onChoose = { chosen ->
                model.editDated { d ->
                    when {
                        weekday != null -> d.edit(weekday) { if (pick.isOpening) it.copy(opens = chosen) else it.copy(closes = chosen) }
                        pick.isOpening -> d.copy(everyOpens = chosen)
                        else -> d.copy(everyCloses = chosen)
                    }
                }
            },
            onDismiss = { pickingTime = null },
        )
    }
}
