package com.joe.week14

import com.joe.week14.data.AppData
import com.joe.week14.data.Bus
import com.joe.week14.data.Semester
import com.joe.week14.logic.busCountdownText
import com.joe.week14.logic.BusRoute
import com.joe.week14.logic.BusType
import com.joe.week14.logic.busTypeOf
import com.joe.week14.logic.nextReminders
import com.joe.week14.logic.busSentence
import com.joe.week14.logic.busTimeText
import com.joe.week14.logic.busesOn
import com.joe.week14.logic.busesToRemind
import com.joe.week14.logic.nextBus
import com.joe.week14.logic.nextBusReminder
import com.joe.week14.logic.routeName
import com.joe.week14.logic.startBuses
import com.joe.week14.logic.withRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class BusTest {
    private val monday = LocalDate.of(2027, 1, 4)
    private val friday = LocalDate.of(2027, 1, 8)
    private val data = AppData(semester = Semester(monday), buses = startBuses())

    private fun times(from: String, to: String, date: LocalDate): String =
        busesOn(startBuses(), date)
            .filter { it.bus.stop == from && it.bus.goingTo == to }
            .sortedBy { it.leavesAt }
            .joinToString(" ") { it.bus.time.toString().replace(":", "") }

    @Test
    fun timesMatchTheUtemSchedule() {
        assertEquals("0715 0930 1000 1300 1400", times("Satria", "Kampus Teknologi", monday))
        assertEquals("0715 0930 1430", times("Satria", "Kampus Teknologi", friday))
        assertEquals("1130 1230 1330 1630 1730 1830", times("Kampus Teknologi", "Satria", monday))
        assertEquals("1130 1230 1730 1830", times("Kampus Teknologi", "Satria", friday))
        assertEquals("0730 0830 0930 1330 1430 1700", times("Al-Jazari", "Kampus Induk", monday))
        assertEquals("0730 0830 0930 1245 1430 1700", times("Al-Jazari", "Kampus Induk", friday))
        assertEquals("1100 1200 1300 1600 1700 1900", times("Kampus Induk", "Al-Jazari", monday))
        assertEquals("1130 1230 1400 1730 1900", times("Kampus Induk", "Al-Jazari", friday))
        assertEquals("", times("Satria", "Kampus Teknologi", friday.plusDays(1)))
    }

    @Test
    fun theMorningTimeIsARange() {
        val satria = startBuses().filter { it.stop == "Satria" }
        val duringRange = nextBus(satria, monday.atTime(8, 0))!!
        assertEquals("7:15 AM to 8:30 AM", busTimeText(duringRange.bus))
        assertEquals(LocalTime.of(9, 30), nextBus(satria, monday.atTime(8, 30))!!.bus.time)
    }

    @Test
    fun afterTheLastFridayBusTheNextIsOnMonday() {
        assertEquals(monday.plusWeeks(1).atTime(7, 15), nextBus(data.buses, friday.atTime(20, 0))!!.leavesAt)
    }

    @Test
    fun onlyTheBellBusRemindsAndItRemindsTwice() {
        val first = nextBusReminder(data, monday.atTime(5, 0))!!
        val second = nextBusReminder(data, first)!!
        assertEquals(monday.atTime(6, 45), first)
        assertEquals(monday.atTime(7, 0), second)
        assertEquals(monday.plusDays(1).atTime(6, 45), nextBusReminder(data, second))
        val upcoming = busesToRemind(data, first.minusMinutes(1), first).single()
        assertEquals("Buses start in 30 minutes, 7:15 AM, until 8:30 AM", busSentence(upcoming, first))
    }

    @Test
    fun noBusRemindersAfterWeekFourteen() {
        assertNull(nextBusReminder(data, LocalDateTime.of(2027, 4, 11, 12, 0)))
    }

    @Test
    fun aBusJustAfterMidnightRemindsTheEveningBefore() {
        val lateBus = Bus(1, "Satria", "", setOf(DayOfWeek.TUESDAY), LocalTime.of(0, 5))
        val lateData = data.copy(buses = listOf(lateBus))
        assertEquals(monday.atTime(23, 35), nextBusReminder(lateData, monday.atTime(12, 0)))
        assertEquals(1, busesToRemind(lateData, monday.atTime(23, 0), monday.atTime(23, 35)).size)
    }

    @Test
    fun routesCanBeTurnedOnAndOff() {
        val route = BusRoute.all[2]
        val withMore = withRoute(startBuses(), route, isOn = true)
        assertEquals(withMore.size, withMore.map { it.id }.toSet().size) // every id is different
        assertEquals(3, withMore.map { routeName(it) }.toSet().size)
        assertEquals(startBuses(), withRoute(withMore, route, isOn = false))
    }

    @Test
    fun busCountdownShowsHoursAndMinutes() {
        val leavesAt = LocalDateTime.of(2026, 10, 5, 7, 15)
        assertEquals("1 h 29 min", busCountdownText(leavesAt.minusMinutes(89), leavesAt))
        assertEquals("2 h", busCountdownText(leavesAt.minusHours(2), leavesAt))
        assertEquals("15 min", busCountdownText(leavesAt.minusMinutes(15), leavesAt))
        assertEquals("Tomorrow", busCountdownText(leavesAt.minusHours(12), leavesAt))
    }

    @Test
    fun hopOnAndKampusTeknologiBusesAreDifferentTypes() {
        assertEquals(BusType.KAMPUS_TEKNOLOGI, busTypeOf("Satria and Kampus Teknologi"))
        assertEquals(BusType.HOP_ON, busTypeOf("Al-Jazari and Kampus Induk"))
        assertEquals(BusType.HOP_ON, busTypeOf("Satria and Kampus Induk"))
        assertNull(busTypeOf("My own stop"))
    }

    @Test
    fun theRealTestUsesTheNextBusReminder() {
        val next = nextReminders(data, monday.atTime(5, 0))
        assertEquals(monday.atTime(6, 45), next.bus!!.second)
        assertEquals("Satria", next.bus!!.first.bus.stop)
        assertNull(next.deadlines)
        assertNull(next.classes)
    }
}
