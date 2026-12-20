package com.wunderhand.network

import com.wunderhand.core.DatedHoursChange
import com.wunderhand.core.DatedHoursWrite
import com.wunderhand.core.HoursResponse
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Different hours on some dates: set, changed and taken away. Each answers with the Working hours screen. */
class DatedHoursCallsTest {
    private val server = MockWebServer()
    @Before fun start() = server.start()
    @After fun stop() = server.close()

    private fun fixture(name: String) = checkNotNull(javaClass.getResourceAsStream("/$name.json")).bufferedReader().use { it.readText() }
    private fun client() = ApiClient(server.url("/").toString(), InMemoryTokenStore("a-token"), build = "1.0", wait = {}, log = {})
    private fun reply(code: Int, body: String) = server.enqueue(MockResponse.Builder().code(code).body(body).build())
    private fun sent() = server.takeRequest()

    private val week = listOf(HoursResponse.Day(1, "08:00", "18:00"), HoursResponse.Day(2, "08:00", "18:00"))

    @Test fun `the hours screen carries the periods, and they are read with it`() = runTest {
        reply(200, fixture("hours-dated"))
        val hours = client().hours()
        assertEquals("Summer", hours.dated?.periods?.single()?.note)
        sent().let { assertEquals("GET", it.method); assertEquals("/api/v1/shop/hours", it.url.encodedPath) }
    }

    @Test fun `a period is set for one person at one outlet, or for everyone there`() = runTest {
        reply(200, fixture("hours-dated")); reply(200, fixture("hours-dated"))
        val client = client()

        val answer = client.addDatedHours(DatedHoursWrite("s1", "o1", from = "2027-07-05", to = "2027-07-18", note = "Summer", days = week))
        assertEquals(1, answer.dated?.periods?.size)
        sent().let {
            assertEquals("POST", it.method); assertEquals("/api/v1/shop/hours/dates", it.url.encodedPath)
            assertEquals(
                """{"staffId":"s1","outletId":"o1","everyone":false,"from":"2027-07-05","to":"2027-07-18","note":"Summer","days":[{"weekday":1,"opensAt":"08:00","closesAt":"18:00"},{"weekday":2,"opensAt":"08:00","closesAt":"18:00"}]}""",
                it.body!!.utf8(),
            )
        }

        client.addDatedHours(DatedHoursWrite("s1", "o1", everyone = true, from = "2027-07-05", to = "2027-07-05", days = week.take(1)))
        assertEquals(
            """{"staffId":"s1","outletId":"o1","everyone":true,"from":"2027-07-05","to":"2027-07-05","days":[{"weekday":1,"opensAt":"08:00","closesAt":"18:00"}]}""",
            sent().body!!.utf8(),
        )
    }

    @Test fun `a period is changed and taken away by its id`() = runTest {
        reply(200, fixture("hours-dated")); reply(200, """{"staff":[],"outlets":[],"days":[],"dated":{"today":"2027-01-01","maxDays":366,"mayDoEveryone":false,"periods":[]}}""")
        val client = client()

        client.changeDatedHours("p1", DatedHoursChange("2027-07-05", "2027-07-11", "Summer", week))
        sent().let {
            assertEquals("PUT", it.method); assertEquals("/api/v1/shop/hours/dates/p1", it.url.encodedPath)
            assertEquals(
                """{"from":"2027-07-05","to":"2027-07-11","note":"Summer","days":[{"weekday":1,"opensAt":"08:00","closesAt":"18:00"},{"weekday":2,"opensAt":"08:00","closesAt":"18:00"}]}""",
                it.body!!.utf8(),
            )
        }

        val after = client.removeDatedHours("p1")
        assertTrue(after.dated?.periods?.isEmpty() == true)
        sent().let { assertEquals("DELETE", it.method); assertEquals("/api/v1/shop/hours/dates/p1", it.url.encodedPath) }
    }

    @Test fun `a refused day is named by the row it was sent in, in chairtime's words`() = runTest {
        reply(422, """{"error":{"code":"validation","message":"Tuesday closes before it opens.","field":"days.1.closesAt"}}""")
        val error = runCatching { client().addDatedHours(DatedHoursWrite("s1", "o1", from = "2027-07-05", to = "2027-07-18", days = week)) }.exceptionOrNull() as ApiError.Validation
        assertEquals("days.1.closesAt", error.field)
        assertEquals("Tuesday closes before it opens.", error.message)
    }

    @Test fun `dates somebody already has hours for are refused against the first day`() = runTest {
        reply(422, """{"error":{"code":"validation","message":"Kit already has different hours for Mon 5 Jul 2027 – Sun 18 Jul 2027. Change or remove those first","field":"from"}}""")
        val error = runCatching { client().changeDatedHours("p2", DatedHoursChange("2027-07-06", "2027-07-07", null, week)) }.exceptionOrNull() as ApiError.Validation
        assertEquals("from", error.field)
    }

    @Test fun `a colleague's period is an owner's, and one already gone is not found`() = runTest {
        reply(403, """{"error":{"code":"not_owner","message":"That is for an owner of the shop."}}""")
        reply(404, """{"error":{"code":"not_found","message":"That is not here any more."}}""")
        val client = client()
        assertTrue(runCatching { client.addDatedHours(DatedHoursWrite("s2", "o1", from = "2027-07-05", to = "2027-07-05", days = week)) }.exceptionOrNull() is ApiError)
        assertTrue(runCatching { client.removeDatedHours("p1") }.exceptionOrNull() is ApiError)
    }
}
