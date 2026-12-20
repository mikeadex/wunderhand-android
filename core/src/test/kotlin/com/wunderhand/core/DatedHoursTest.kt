package com.wunderhand.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Different hours on some dates, decoded from chairtime's own responses. */
class DatedHoursContractTest {
    private val plain = ChairtimeJson.decodeFromString(HoursResponse.serializer(), Fixtures.text("hours"))
    private val dated = ChairtimeJson.decodeFromString(HoursResponse.serializer(), Fixtures.text("hours-dated"))

    @Test fun `the hours screen says what a new period may be, with none set`() {
        val about = checkNotNull(plain.dated)
        assertEquals(10, about.today.length)
        assertEquals(366, about.maxDays)
        assertTrue(about.mayDoEveryone)
        assertTrue(about.periods.isEmpty())
        // The week is still the week.
        assertEquals("Kit Alvarez", plain.person?.name)
        assertTrue(plain.days.isNotEmpty())
    }

    @Test fun `a period decodes with its dates, its week and chairtime's line for it`() {
        val period = checkNotNull(dated.dated).periods.single()
        assertEquals("2027-07-05", period.from); assertEquals("2027-07-18", period.to)
        assertEquals("Summer", period.note)
        assertFalse(period.current)
        assertEquals(listOf(1, 2, 3, 4, 5, 6), period.days.map { it.weekday })
        assertEquals(HoursResponse.Day(1, "08:00", "18:00"), period.days.first())
        assertEquals("Mon–Sat 08:00–18:00", period.summary)
    }

    /** An app in somebody's pocket may meet a chairtime from before this, or one with nobody to show. */
    @Test fun `hours without the key, or with it null, are hours with no list`() {
        assertNull(ChairtimeJson.decodeFromString(HoursResponse.serializer(), """{"staff":[],"outlets":[],"days":[]}""").dated)
        assertNull(ChairtimeJson.decodeFromString(HoursResponse.serializer(), """{"staff":[],"outlets":[],"staffId":null,"outletId":null,"days":[],"dated":null}""").dated)
        assertNull(DatedHoursDraft.fresh(HoursResponse()))
    }
}

class DatedHoursDraftTest {
    private val hours = ChairtimeJson.decodeFromString(HoursResponse.serializer(), Fixtures.text("hours"))
    private val summer = ChairtimeJson.decodeFromString(HoursResponse.serializer(), Fixtures.text("hours-dated")).let { checkNotNull(it.dated).periods.single() }
    private fun fresh() = checkNotNull(DatedHoursDraft.fresh(hours))

    // 2026-12-24 is a Thursday.
    @Test fun `the weekdays a run of dates reaches, all of them once it is a week long`() {
        assertEquals(setOf(4), DatedHoursWords.weekdaysIn("2026-12-24", "2026-12-24"))
        assertEquals(setOf(4, 5, 6), DatedHoursWords.weekdaysIn("2026-12-24", "2026-12-26"))
        // Saturday to Monday crosses the week's end: Sunday is 0.
        assertEquals(setOf(6, 0, 1), DatedHoursWords.weekdaysIn("2026-12-26", "2026-12-28"))
        assertEquals((0..6).toSet(), DatedHoursWords.weekdaysIn("2026-12-24", "2026-12-30"))
        assertEquals((0..6).toSet(), DatedHoursWords.weekdaysIn("2026-12-21", "2027-01-03"))
        // Six days are not a week.
        assertEquals(6, DatedHoursWords.weekdaysIn("2026-12-24", "2026-12-29").size)
        // Nothing is hidden by a date that cannot be read.
        assertEquals((0..6).toSet(), DatedHoursWords.weekdaysIn("", "2026-12-24"))
        assertEquals((0..6).toSet(), DatedHoursWords.weekdaysIn("2026-02-30", "2026-03-02"))
    }

    @Test fun `a new period starts today, for a day, from the usual week`() {
        val draft = fresh()
        assertTrue(draft.isNew)
        assertEquals(hours.dated?.today, draft.from); assertEquals(draft.from, draft.to)
        assertEquals("", draft.note)
        assertFalse(draft.everyone)
        // The fixture's week: Tuesday to Saturday, 09:00 to 18:00.
        assertEquals(hours.days.map { it.weekday }.toSet(), draft.rows.filterValues { it.isOn }.keys)
        assertEquals(DatedHoursDraft.Day(true, "09:00", "18:00"), draft.row(2))
        assertEquals(DatedHoursDraft.Day(false, "09:00", "18:00"), draft.row(1))
        assertEquals(7, draft.rows.size)
        assertEquals("09:00" to "18:00", draft.everyOpens to draft.everyCloses)
        // One day's dates show one row.
        assertEquals(1, draft.showing.size)
    }

    @Test fun `a period opens as it stands, and its days off start from the usual week's times`() {
        val draft = DatedHoursDraft.of(summer, hours)
        assertFalse(draft.isNew)
        assertEquals(summer.id, draft.id)
        assertEquals("Summer", draft.note)
        assertEquals(DatedHoursDraft.Day(true, "08:00", "18:00"), draft.row(1))
        assertEquals(DatedHoursDraft.Day(false), draft.row(0))
        assertEquals("08:00" to "18:00", draft.everyOpens to draft.everyCloses)
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 0), draft.showing)

        // Mondays only, at a shop whose usual Tuesday is 10:00 to 16:00: Tuesday is off, with those times ready.
        val usual = hours.copy(days = listOf(HoursResponse.Day(2, "10:00", "16:00")))
        val mondays = DatedHoursDraft.of(summer.copy(days = listOf(HoursResponse.Day(1, "07:00", "12:00"))), usual)
        assertEquals(DatedHoursDraft.Day(false, "10:00", "16:00"), mondays.row(2))
        assertEquals("07:00" to "12:00", mondays.everyOpens to mondays.everyCloses)
    }

    @Test fun `the last day is never before the first`() {
        val draft = fresh().withFrom("2026-12-24").withTo("2026-12-26")
        assertEquals("2026-12-28", draft.withFrom("2026-12-28").to)
        assertEquals("2026-12-26", draft.withFrom("2026-12-22").to)
        assertEquals("2026-12-24", draft.withTo("2026-12-20").to)
    }

    @Test fun `only the days the dates reach are shown, Monday first, and a hidden day switched on is still sent`() {
        // Thursday to Saturday.
        val draft = fresh().withFrom("2026-12-24").withTo("2026-12-26")
        assertEquals(listOf(4, 5, 6), draft.showing)
        // The usual week's Tuesday and Wednesday are not showing, and go as they are.
        assertEquals(listOf(2, 3, 4, 5, 6), draft.days().map { it.weekday })
        // A fortnight shows the week, Sunday last.
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 0), draft.withTo("2027-01-06").showing)
    }

    @Test fun `the same hours go to every working day showing, and to no other`() {
        val draft = fresh().withFrom("2026-12-24").withTo("2026-12-26").edit(5) { it.copy(isOn = false) }
            .copy(everyOpens = "08:00", everyCloses = "20:00").useForEveryWorkingDay()
        assertEquals(DatedHoursDraft.Day(true, "08:00", "20:00"), draft.row(4))
        assertEquals(DatedHoursDraft.Day(true, "08:00", "20:00"), draft.row(6))
        // Friday is switched off, Tuesday is not showing: both as they were.
        assertEquals(DatedHoursDraft.Day(false, "09:00", "18:00"), draft.row(5))
        assertEquals(DatedHoursDraft.Day(true, "09:00", "18:00"), draft.row(2))
    }

    @Test fun `a day that closes before it opens is refused by name, before anything is sent`() {
        val draft = fresh().withFrom("2026-12-21").withTo("2027-01-03")
        assertNull(draft.refusal())
        val refused = draft.edit(2) { it.copy(opens = "15:00", closes = "09:00") }.refusal()
        assertEquals("Tuesday closes before it opens.", refused?.message)
        assertEquals(2, refused?.weekday)
        // The same time twice is not a day either.
        assertEquals(3, draft.edit(3) { it.copy(opens = "09:00", closes = "09:00") }.refusal()?.weekday)
        // Switched off, it is nobody's problem.
        assertNull(draft.edit(2) { it.copy(isOn = false, opens = "15:00", closes = "09:00") }.refusal())
    }

    @Test fun `dates with no working day in them are time off by another name`() {
        // The usual week has no Monday; 2026-12-21 is one.
        val monday = fresh().withFrom("2026-12-21").withTo("2026-12-21")
        val refused = monday.refusal()
        assertEquals("No day in those dates is switched on. For days off, use Time off instead", refused?.message)
        assertNull(refused?.weekday)
        assertNull(monday.edit(1) { it.copy(isOn = true) }.refusal())
    }

    @Test fun `what is sent is the dates, the name if there is one, and the days switched on`() {
        val draft = fresh().withFrom("2026-12-24").withTo("2026-12-24").withNote("  Christmas Eve ")
            .copy(rows = mapOf(4 to DatedHoursDraft.Day(true, "08:00", "13:00"), 5 to DatedHoursDraft.Day(false, "08:00", "13:00")))
        assertEquals(
            """{"staffId":"s1","outletId":"o1","everyone":false,"from":"2026-12-24","to":"2026-12-24","note":"Christmas Eve","days":[{"weekday":4,"opensAt":"08:00","closesAt":"13:00"}]}""",
            ChairtimeJson.encodeToString(DatedHoursWrite.serializer(), draft.write("s1", "o1")),
        )
        assertEquals(
            """{"staffId":"s1","outletId":"o1","everyone":true,"from":"2026-12-24","to":"2026-12-24","days":[{"weekday":4,"opensAt":"08:00","closesAt":"13:00"}]}""",
            ChairtimeJson.encodeToString(DatedHoursWrite.serializer(), draft.withNote("   ").copy(everyone = true).write("s1", "o1")),
        )
        assertEquals(
            """{"from":"2026-12-24","to":"2026-12-24","note":"Christmas Eve","days":[{"weekday":4,"opensAt":"08:00","closesAt":"13:00"}]}""",
            ChairtimeJson.encodeToString(DatedHoursChange.serializer(), draft.change()),
        )
    }

    @Test fun `what it is for is kept to the length chairtime takes`() {
        assertEquals(80, fresh().withNote("x".repeat(200)).note.length)
    }
}

class DatedHoursWordsTest {
    private val period = DatedHours.Period("p1", "2026-12-21", "2027-01-03", "Christmas", current = true, summary = "Mon–Sat 08:00–18:00")

    @Test fun `a row says its dates, then what it is and the week in a line`() {
        assertEquals("Mon 21 Dec – Sun 3 Jan 2027", DatedHoursWords.whenLine(period, thisYear = 2026))
        assertEquals("Thu 24 Dec", DatedHoursWords.whenLine(period.copy(from = "2026-12-24", to = "2026-12-24"), thisYear = 2026))
        assertEquals("On now · Christmas · Mon–Sat 08:00–18:00", DatedHoursWords.whatLine(period))
        assertEquals("Christmas · Mon–Sat 08:00–18:00", DatedHoursWords.whatLine(period.copy(current = false)))
        assertEquals("Mon–Sat 08:00–18:00", DatedHoursWords.whatLine(period.copy(current = false, note = null)))
        assertEquals("On now · Mon–Sat 08:00–18:00", DatedHoursWords.whatLine(period.copy(note = " ")))
    }

    @Test fun `the form's sentences name whose week it is, and where only when that needs saying`() {
        assertEquals("For the dates you pick, these hours replace Kit’s usual week. Afterwards the usual hours come back by themselves.", DatedHoursWords.about("Kit"))
        assertEquals("Everyone who works here gets these hours for these dates.", DatedHoursWords.everyoneHint(null))
        assertEquals("Everyone who works at Hackney Road gets these hours for these dates.", DatedHoursWords.everyoneHint("Hackney Road"))
        assertEquals("These dates go back to Kit’s usual working hours straight away. Bookings already made stay where they are.", DatedHoursWords.removeMessage("Kit"))
        assertEquals("Sunday closes before it opens.", DatedHoursWords.closesBeforeOpens(0))
    }

    /** No exclamation marks, and 24-hour times: the house rules, held for every sentence here. */
    @Test fun `nothing here shouts`() {
        val said = listOf(
            DatedHoursWords.HEADING, DatedHoursWords.INTRO, DatedHoursWords.ADD, DatedHoursWords.TITLE_NEW, DatedHoursWords.TITLE_CHANGE, DatedHoursWords.WHAT_FOR_EXAMPLE,
            DatedHoursWords.WHAT_FOR_HINT, DatedHoursWords.SAME_EVERY_DAY, DatedHoursWords.USE_FOR_EVERY_DAY, DatedHoursWords.EVERYONE, DatedHoursWords.FOOTNOTE, DatedHoursWords.SAVE_NEW,
            DatedHoursWords.SAVE_CHANGE, DatedHoursWords.REMOVE, DatedHoursWords.REMOVE_CONFIRM, DatedHoursWords.NONE_ON, DatedHoursWords.SAVED, DatedHoursWords.CHANGED, DatedHoursWords.REMOVED,
        )
        for (sentence in said) { assertNotNull(sentence); assertFalse(sentence, "!" in sentence) }
    }
}
