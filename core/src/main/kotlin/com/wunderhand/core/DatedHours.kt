package com.wunderhand.core

import kotlinx.serialization.Serializable
import java.time.LocalDate

// Different hours on some dates (chairtime `lib/shop/dated-hours.ts`, the web's
// Shop → Working hours → Add different hours): from a first day to a last day
// one person at one outlet works a week of its own. On a day it covers, those
// are the hours and the usual week is not read; afterwards the usual week is
// back without anybody changing anything.
//
// Not time off: time off takes days away, this says what the hours are.
// Anybody's for their own; an owner's for somebody else's, or everyone's.

/** `dated` on `GET /api/v1/shop/hours`: the periods of one person at one outlet, and what a new one may be. */
@Serializable
data class DatedHours(
    /** The outlet's calendar date now: where a new period starts. */
    val today: String,
    /** The longest one period runs, in days. */
    val maxDays: Int = 366,
    /** An owner, at an outlet more than one person works at. */
    val mayDoEveryone: Boolean = false,
    /** Running now or still to come, soonest first. */
    val periods: List<Period> = emptyList(),
) {
    @Serializable
    data class Period(
        val id: String,
        /** The first and last day, as the outlet's calendar dates. */
        val from: String,
        val to: String,
        /** What it is for: "Christmas". */
        val note: String? = null,
        /** Today falls inside it. */
        val current: Boolean = false,
        /** The weekdays worked while it runs. One not listed is a day off. */
        val days: List<HoursResponse.Day> = emptyList(),
        /** The week in a line, as chairtime words it: "Mon–Sat 08:00–18:00". */
        val summary: String = "",
    )
}

/** `POST /api/v1/shop/hours/dates`. [everyone] gives the same hours to everybody who works at the outlet, one period each. */
@Serializable
data class DatedHoursWrite(
    val staffId: String,
    val outletId: String,
    val everyone: Boolean = false,
    val from: String,
    val to: String,
    val note: String? = null,
    val days: List<HoursResponse.Day>,
)

/** `PUT /api/v1/shop/hours/dates/{id}`: the dates, the name and the week. Whose it is and where stay. */
@Serializable
data class DatedHoursChange(val from: String, val to: String, val note: String? = null, val days: List<HoursResponse.Day>)

/**
 * The form: the first and last day, what it is for, and a week of rows.
 *
 * Every weekday has a row, shown or not. A run of dates shorter than a week
 * shows only the weekdays it reaches — hours for Christmas Eve are one
 * Thursday's hours — and the rest keep what they had, so stretching the dates
 * later brings them back as they were and not as days off. A row switched on
 * is sent whether it is showing or not, as the web's form sends it.
 */
data class DatedHoursDraft(
    /** The period being changed; null for a new one. */
    val id: String? = null,
    val from: String,
    val to: String,
    val note: String = "",
    val rows: Map<Int, Day> = emptyMap(),
    /** New only: the same hours for everybody at the outlet. */
    val everyone: Boolean = false,
    /** "The same hours every day?": the two times the button gives to every working day. */
    val everyOpens: String = OPENS,
    val everyCloses: String = CLOSES,
) {
    data class Day(val isOn: Boolean = false, val opens: String = OPENS, val closes: String = CLOSES)

    /** What cannot be saved as it stands, and the day it is about. */
    data class Refusal(val message: String, val weekday: Int? = null)

    val isNew: Boolean get() = id == null

    fun row(weekday: Int): Day = rows[weekday] ?: Day()

    /** The weekdays the dates reach, Monday first: the rows on screen. */
    val showing: List<Int> get() = DatedHoursWords.weekdaysIn(from, to).let { reached -> HoursResponse.weekOrder.filter { it in reached } }

    /** The last day is never before the first: moving the first past it takes it along. */
    fun withFrom(day: String): DatedHoursDraft = copy(from = day, to = if (to < day) day else to)
    fun withTo(day: String): DatedHoursDraft = copy(to = if (day < from) from else day)

    fun withNote(text: String): DatedHoursDraft = copy(note = text.take(NOTE_LENGTH))

    fun edit(weekday: Int, change: (Day) -> Day): DatedHoursDraft = copy(rows = rows + (weekday to change(row(weekday))))

    /** Every day switched on, among the ones showing, takes the two times. */
    fun useForEveryWorkingDay(): DatedHoursDraft {
        val reached = showing.toSet()
        return copy(rows = rows.mapValues { (weekday, day) -> if (weekday in reached && day.isOn) day.copy(opens = everyOpens, closes = everyCloses) else day })
    }

    /** The rows switched on, Monday first: what is sent. */
    fun days(): List<HoursResponse.Day> =
        HoursResponse.weekOrder.mapNotNull { w -> rows[w]?.takeIf { it.isOn }?.let { HoursResponse.Day(w, it.opens, it.closes) } }

    /** Said before anything is sent, in chairtime's own words, against the row it is about. */
    fun refusal(): Refusal? {
        days().firstOrNull { it.closesAt <= it.opensAt }?.let { return Refusal(DatedHoursWords.closesBeforeOpens(it.weekday), it.weekday) }
        if (showing.none { row(it).isOn }) return Refusal(DatedHoursWords.NONE_ON)
        return null
    }

    private val said: String? get() = note.trim().ifEmpty { null }

    fun write(staffId: String, outletId: String): DatedHoursWrite = DatedHoursWrite(staffId, outletId, everyone, from, to, said, days())
    fun change(): DatedHoursChange = DatedHoursChange(from, to, said, days())

    companion object {
        const val OPENS = "09:00"
        const val CLOSES = "18:00"
        const val NOTE_LENGTH = 80

        private fun helper(draft: DatedHoursDraft): DatedHoursDraft {
            val first = HoursResponse.weekOrder.map(draft::row).firstOrNull { it.isOn }
            return draft.copy(everyOpens = first?.opens ?: OPENS, everyCloses = first?.closes ?: CLOSES)
        }

        /**
         * A new period: today, one day, and the person's usual week — so the
         * common case, the same days but longer, is a change to the times and
         * nothing else. Null where chairtime sent no `dated` to start from.
         */
        fun fresh(hours: HoursResponse): DatedHoursDraft? {
            val today = hours.dated?.today ?: return null
            val rows = (0..6).associateWith { w -> hours.day(w)?.let { Day(true, it.opensAt, it.closesAt) } ?: Day() }
            return helper(DatedHoursDraft(from = today, to = today, rows = rows))
        }

        /** A period as it stands. A day it does not work starts from the usual week's times, switched off. */
        fun of(period: DatedHours.Period, hours: HoursResponse): DatedHoursDraft {
            val rows = (0..6).associateWith { w ->
                period.days.firstOrNull { it.weekday == w }?.let { Day(true, it.opensAt, it.closesAt) }
                    ?: hours.day(w)?.let { Day(false, it.opensAt, it.closesAt) }
                    ?: Day()
            }
            return helper(DatedHoursDraft(id = period.id, from = period.from, to = period.to, note = period.note.orEmpty(), rows = rows))
        }
    }
}

object DatedHoursWords {
    const val HEADING = "Different hours on some dates"
    const val INTRO = "Longer days before Christmas, a short week in August. They replace the week above for the dates you pick, and the week comes back by itself afterwards."
    const val ADD = "Add different hours"
    const val ON_NOW = "On now"
    const val CHANGE = "Change"

    const val TITLE_NEW = "Different hours"
    const val TITLE_CHANGE = "Change these hours"
    const val FIRST_DAY = "First day"
    const val LAST_DAY = "Last day"
    const val WHAT_FOR = "What for"
    const val WHAT_FOR_EXAMPLE = "Christmas, late nights in December"
    const val WHAT_FOR_HINT = "Optional. Only the team sees it."
    const val SAME_EVERY_DAY = "The same hours every day?"
    const val USE_FOR_EVERY_DAY = "Use for every working day"
    const val EVERYONE = "Set these for everyone"
    const val FOOTNOTE = "A day switched off is a day off for these dates. Bookings already made are not moved: the diary shows them, so you can ring the client."
    const val SAVE_NEW = "Save these hours"
    const val SAVE_CHANGE = "Save changes"
    const val REMOVE = "Remove these hours"
    const val REMOVE_CONFIRM = "Remove them"
    const val NONE_ON = "No day in those dates is switched on. For days off, use Time off instead"

    /** Said once on Working hours, as the web's toasts say them. */
    const val SAVED = "Hours saved"
    const val CHANGED = "Hours changed"
    const val REMOVED = "Hours removed"

    fun about(firstName: String): String =
        "For the dates you pick, these hours replace $firstName’s usual week. Afterwards the usual hours come back by themselves."

    /** @param outletName given only where the shop has more than one, so "here" would not say which. */
    fun everyoneHint(outletName: String?): String =
        "Everyone who works ${outletName?.let { "at $it" } ?: "here"} gets these hours for these dates."

    fun removeMessage(firstName: String): String =
        "These dates go back to $firstName’s usual working hours straight away. Bookings already made stay where they are."

    fun closesBeforeOpens(weekday: Int): String = "${HoursResponse.dayName(weekday)} closes before it opens."

    /** A row's first line: the dates, as Time off writes them. */
    fun whenLine(period: DatedHours.Period, thisYear: Int = LocalDate.now().year): String = TimeOffWords.range(period.from, period.to, thisYear)

    /** A row's second line: "On now · Christmas · Mon–Sat 08:00–18:00", each part only when there is one. */
    fun whatLine(period: DatedHours.Period): String = listOfNotNull(
        ON_NOW.takeIf { period.current },
        period.note?.takeIf { it.isNotBlank() },
        period.summary.takeIf { it.isNotBlank() },
    ).joinToString(" · ")

    /**
     * The weekdays (0 = Sunday) between two calendar dates, both counted:
     * every one once the run is a week long. Dates that cannot be read reach
     * them all, so nothing is hidden by a mistake.
     */
    fun weekdaysIn(from: String, to: String): Set<Int> {
        val all = (0..6).toSet()
        val first = runCatching { LocalDate.parse(from) }.getOrNull() ?: return all
        val last = runCatching { LocalDate.parse(to) }.getOrNull() ?: return all
        val reached = mutableSetOf<Int>()
        var day = first
        while (!day.isAfter(last) && reached.size < 7) {
            reached += day.dayOfWeek.value % 7
            day = day.plusDays(1)
        }
        return reached
    }
}
