package com.wunderhand.app

import com.wunderhand.app.features.shop.DayRow
import com.wunderhand.app.features.shop.HoursViewModel
import com.wunderhand.app.support.StubApi
import com.wunderhand.core.ChairtimeJson
import com.wunderhand.core.DatedHoursChange
import com.wunderhand.core.DatedHoursWrite
import com.wunderhand.core.HoursResponse
import com.wunderhand.core.HoursWrite
import com.wunderhand.network.ApiError
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Shop → Working hours → different hours on some dates: the list under the week, and the form that takes the screen. */
@OptIn(ExperimentalCoroutinesApi::class)
class DatedHoursTest {
    @Before fun main() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun reset() = Dispatchers.resetMain()

    private fun text(name: String) = checkNotNull(javaClass.getResourceAsStream("/$name.json")).bufferedReader().use { it.readText() }
    private inline fun <reified T> fixture(name: String): T = ChairtimeJson.decodeFromString(text(name))
    /** Kit at Hackney Road, Tuesday to Saturday, with no different hours set. */
    private val plain: HoursResponse = fixture("hours")
    /** The same, with a fortnight of summer hours to come. */
    private val withSummer: HoursResponse = fixture("hours-dated")
    private val summer = checkNotNull(withSummer.dated).periods.single()

    private open inner class Shop(private val first: HoursResponse = plain) : StubApi() {
        var added: DatedHoursWrite? = null
        var changed: Pair<String, DatedHoursChange>? = null
        override suspend fun hours(staffId: String?, outletId: String?): HoursResponse { calls += "hours"; return first }
        override suspend fun saveHours(write: HoursWrite): HoursResponse { calls += "saveHours"; return first.copy(days = write.days) }
        override suspend fun addDatedHours(write: DatedHoursWrite): HoursResponse { calls += "add"; added = write; return withSummer }
        override suspend fun changeDatedHours(id: String, change: DatedHoursChange): HoursResponse { calls += "change $id"; changed = id to change; return withSummer }
        override suspend fun removeDatedHours(id: String): HoursResponse { calls += "remove $id"; return plain }
    }

    private fun model(api: StubApi) = HoursViewModel(api, handle = {}).apply { enter(1) }

    @Test fun `the form opens on today with the usual week, and closing it forgets it`() {
        val api = Shop()
        val model = model(api)
        assertNull(model.state.value.dated)
        model.addDated()
        val draft = checkNotNull(model.state.value.dated).draft
        assertTrue(draft.isNew)
        assertEquals(plain.dated?.today, draft.from); assertEquals(draft.from, draft.to)
        assertEquals(plain.days.map { it.weekday }.toSet(), draft.rows.filterValues { it.isOn }.keys)

        model.closeDated()
        assertNull(model.state.value.dated)
        // Nothing was asked of chairtime but the screen.
        assertEquals(listOf("hours"), api.calls)
    }

    @Test fun `a period is saved for the person and outlet on screen, and the list is the answer's`() {
        val api = Shop()
        val model = model(api)
        model.addDated()
        model.editDated { it.withFrom("2027-07-05").withTo("2027-07-18").withNote("Summer").copy(everyOpens = "08:00", everyCloses = "18:00").useForEveryWorkingDay() }
        checkNotNull(model.saveDated())

        val sent = checkNotNull(api.added)
        assertEquals(plain.staffId, sent.staffId); assertEquals(plain.outletId, sent.outletId)
        assertFalse(sent.everyone)
        assertEquals("2027-07-05" to "2027-07-18", sent.from to sent.to)
        assertEquals("Summer", sent.note)
        assertEquals(plain.days.map { HoursResponse.Day(it.weekday, "08:00", "18:00") }, sent.days)

        val now = model.state.value
        assertNull(now.dated)
        assertEquals("Hours saved", now.datedNotice)
        assertEquals(listOf(summer), now.response?.dated?.periods)
        assertEquals(listOf("hours", "add"), api.calls)
    }

    /** The answer is the whole screen as chairtime has it; the week on this one may be half changed. */
    @Test fun `a week changed and not yet saved is still changed after the form has saved`() {
        val api = Shop()
        val model = model(api)
        val day = plain.days.first().weekday
        model.edit(day) { it.copy(opens = "11:00") }
        model.edit(0) { DayRow(true, "10:00", "14:00") }

        model.addDated()
        model.editDated { it.withFrom("2027-07-05").withTo("2027-07-18") }
        model.saveDated()

        val now = model.state.value
        assertEquals("11:00", now.rows[day]?.opens)
        assertEquals(DayRow(true, "10:00", "14:00"), now.rows[0])
        // And the week chairtime knows is the one it had: only the list moved on.
        assertEquals(plain.days, now.response?.days)
        assertEquals(1, now.response?.dated?.periods?.size)
    }

    @Test fun `set for everyone is sent as asked`() {
        val api = Shop()
        val model = model(api)
        model.addDated()
        model.editDated { it.withFrom("2027-07-05").withTo("2027-07-18").copy(everyone = true) }
        model.saveDated()
        assertTrue(checkNotNull(api.added).everyone)
    }

    @Test fun `a period opens as it stands and is changed by its id`() {
        val api = Shop(withSummer)
        val model = model(api)
        model.changeDated("not-a-period")
        assertNull(model.state.value.dated)

        model.changeDated(summer.id)
        val draft = checkNotNull(model.state.value.dated).draft
        assertEquals(summer.id, draft.id)
        assertEquals("Summer", draft.note)
        assertEquals(summer.days.map { it.weekday }.toSet(), draft.rows.filterValues { it.isOn }.keys)

        model.editDated { d -> d.withTo("2027-07-11").edit(6) { it.copy(opens = "09:00", closes = "14:00") } }
        checkNotNull(model.saveDated())
        val (id, change) = checkNotNull(api.changed)
        assertEquals(summer.id, id)
        assertEquals("2027-07-05" to "2027-07-11", change.from to change.to)
        assertEquals(HoursResponse.Day(6, "09:00", "14:00"), change.days.last())
        assertEquals("Hours changed", model.state.value.datedNotice)
        assertNull(model.state.value.dated)
        assertEquals(listOf("hours", "change ${summer.id}"), api.calls)
    }

    @Test fun `a day that closes before it opens is said against its row, and nothing is sent`() {
        val api = Shop()
        val model = model(api)
        model.addDated()
        model.editDated { d -> d.withFrom("2027-07-05").withTo("2027-07-18").edit(3) { it.copy(isOn = true, opens = "18:00", closes = "09:00") } }
        assertNull(model.saveDated())
        val form = checkNotNull(model.state.value.dated)
        assertEquals("Wednesday closes before it opens.", form.problem?.text)
        assertEquals(3, form.problemWeekday)
        assertEquals(listOf("hours"), api.calls)

        // Putting it right is a new try.
        model.editDated { d -> d.edit(3) { it.copy(closes = "19:00") } }
        assertNull(model.state.value.dated?.problem)
        assertNull(model.state.value.dated?.problemWeekday)
    }

    @Test fun `dates with no working day in them are sent to Time off, not to chairtime`() {
        val api = Shop()
        val model = model(api)
        model.addDated()
        // A Monday, at a shop that does not work Mondays.
        model.editDated { it.withFrom("2027-07-05").withTo("2027-07-05") }
        assertNull(model.saveDated())
        assertEquals("No day in those dates is switched on. For days off, use Time off instead", model.state.value.dated?.problem?.text)
        assertEquals(listOf("hours"), api.calls)
    }

    @Test fun `chairtime names the row it was sent, and the form names the day`() {
        val api = object : Shop() {
            override suspend fun addDatedHours(write: DatedHoursWrite) = throw ApiError.Validation("Wednesday closes before it opens.", "days.1.closesAt")
        }
        val model = model(api)
        model.addDated()
        model.editDated { it.withFrom("2027-07-05").withTo("2027-07-18") }
        model.saveDated()
        val form = checkNotNull(model.state.value.dated)
        // The second day sent, Monday first: the fixture's week starts on Tuesday.
        assertEquals(HoursResponse.weekOrder.filter { w -> plain.days.any { it.weekday == w } }[1], form.problemWeekday)
        assertEquals("Wednesday closes before it opens.", form.problem?.text)
        assertFalse(form.isSaving)
        assertNull(model.state.value.datedNotice)
    }

    @Test fun `dates already taken are said against the first day, and the form stays as it was typed`() {
        val api = object : Shop() {
            override suspend fun addDatedHours(write: DatedHoursWrite) = throw ApiError.Validation("Kit already has different hours for Mon 5 Jul 2027 – Sun 18 Jul 2027. Change or remove those first", "from")
        }
        val model = model(api)
        model.addDated()
        model.editDated { it.withFrom("2027-07-06").withTo("2027-07-07").withNote("Late nights") }
        model.saveDated()
        val form = checkNotNull(model.state.value.dated)
        assertEquals("from", form.problem?.field)
        assertNull(form.problemWeekday)
        assertEquals("Late nights", form.draft.note)
    }

    @Test fun `a period is taken away by its id, and the list is the answer's`() {
        val api = Shop(withSummer)
        val model = model(api)
        // A new period has nothing to take away.
        model.addDated()
        assertNull(model.removeDated())
        model.closeDated()

        model.changeDated(summer.id)
        checkNotNull(model.removeDated())
        val now = model.state.value
        assertNull(now.dated)
        assertEquals("Hours removed", now.datedNotice)
        assertTrue(now.response?.dated?.periods?.isEmpty() == true)
        assertEquals(listOf("hours", "remove ${summer.id}"), api.calls)
    }

    @Test fun `one already taken away is said, with the form left open`() {
        val api = object : Shop(withSummer) {
            override suspend fun removeDatedHours(id: String) = throw ApiError.NotFound("That is not here any more.")
        }
        val model = model(api)
        model.changeDated(summer.id)
        model.removeDated()
        val form = checkNotNull(model.state.value.dated)
        assertEquals("That is not here any more.", form.problem?.text)
        assertFalse(form.isRemoving)
    }

    @Test fun `nothing can be typed, sent twice or closed while it is being sent`() {
        val gate = CompletableDeferred<HoursResponse>()
        val api = object : Shop() {
            override suspend fun addDatedHours(write: DatedHoursWrite): HoursResponse { calls += "add"; return gate.await() }
        }
        val model = model(api)
        model.addDated()
        model.editDated { it.withFrom("2027-07-05").withTo("2027-07-18") }
        model.saveDated()
        assertTrue(model.state.value.dated?.isSaving == true)

        assertNull(model.saveDated())
        model.editDated { it.withNote("too late") }
        model.closeDated()
        assertEquals("", model.state.value.dated?.draft?.note)

        gate.complete(withSummer)
        assertNull(model.state.value.dated)
        assertEquals(listOf("hours", "add"), api.calls)
    }

    /** A chairtime from before this sends no `dated`: there is nothing to start a form from, and no section to press. */
    @Test fun `with no list from chairtime there is no form`() {
        val model = model(Shop(plain.copy(dated = null)))
        model.addDated()
        assertNull(model.state.value.dated)
    }

    @Test fun `somebody else's week, or the notice once read, starts the screen again`() {
        val api = Shop()
        val model = model(api)
        model.addDated()
        model.editDated { it.withFrom("2027-07-05").withTo("2027-07-18") }
        model.saveDated()
        assertEquals("Hours saved", model.state.value.datedNotice)
        // Opening the form again is a new piece of work: what the last one did has been said.
        model.addDated()
        assertNull(model.state.value.datedNotice)
        model.closeDated()
        model.show(plain.staff.first().id, plain.outletId)
        assertNull(model.state.value.dated)
        assertNull(model.state.value.datedNotice)
    }
}
