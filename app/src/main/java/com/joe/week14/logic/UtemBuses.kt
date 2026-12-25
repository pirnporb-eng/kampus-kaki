package com.joe.week14.logic

import com.joe.week14.data.Bus
import java.time.DayOfWeek
import java.time.LocalTime

// The UTeM bus times for Semester 1 2026/2027, from the schedule updated on 27 September 2026.
// When UTeM changes the schedule, change the times here.

const val BUS_SCHEDULE_NAME = "UTeM bus times for Semester 1 2026/2027, updated 27 Sep 2026. No buses on weekends."

private const val SATRIA = "Satria"
private const val AL_JAZARI = "Al-Jazari"
private const val KT = "Kampus Teknologi"
private const val KI = "Kampus Induk"
private const val EMERALD = "Emerald Park"
private const val SPORTS = "Sports complex (KSU)"
private const val SPORTS_AND_FACULTY = "Sports complex (KSU) and faculties"

/** The kinds of UTeM bus, as in the official schedule. */
enum class BusType(val label: String, val about: String) {
    KAMPUS_TEKNOLOGI("Kampus Teknologi bus", "Goes only to and from Kampus Teknologi."),
    HOP_ON("Hop On Campus bus", "Goes around the main campus only. Hop on and off along the way."),
    EMERALD_PARK("Emerald Park bus", "For students who live outside. Goes to Kampus Teknologi, then Kampus Induk."),
}

/** One direction of a route. "0715-0830" means that buses come and go during that time. */
private class Timetable(
    val from: String,
    val to: String,
    val mondayToThursday: String,
    val friday: String,
    val notes: Map<String, String> = emptyMap(),
)

/** A route with both of its directions. */
class BusRoute private constructor(val name: String, val type: BusType, private val timetables: List<Timetable>) {

    /** Makes one Bus for each time. A time that is the same on Friday becomes one Mon to Fri bus. */
    fun buses(): List<Bus> = timetables.flatMap { table ->
        val early = table.mondayToThursday.split(" ")
        val friday = table.friday.split(" ").filter { it.isNotEmpty() }
        (early + friday).distinct().sorted().map { time ->
            val days = mutableSetOf<DayOfWeek>()
            if (time in early) days += DayOfWeek.entries.take(4)
            if (time in friday) days += DayOfWeek.FRIDAY
            Bus(
                id = 0,
                stop = table.from,
                goingTo = table.to,
                days = days,
                time = toTime(time.take(4)),
                until = if ("-" in time) toTime(time.takeLast(4)) else null,
                note = table.notes[time] ?: "",
                remindMe = false,
            )
        }
    }

    private fun toTime(text: String) = LocalTime.of(text.take(2).toInt(), text.takeLast(2).toInt())

    companion object {
        val all = listOf(
            BusRoute(
                "$SATRIA and $KT",
                BusType.KAMPUS_TEKNOLOGI,
                listOf(
                    Timetable(SATRIA, KT, "0715-0830 0930 1000 1300 1400", "0715-0830 0930 1430"),
                    Timetable(KT, SATRIA, "1130 1230 1330 1630 1730 1830", "1130 1230 1730 1830"),
                ),
            ),
            BusRoute(
                "$AL_JAZARI and $KI",
                BusType.HOP_ON,
                listOf(
                    Timetable(
                        AL_JAZARI, KI, "0730 0830 0930 1330 1430 1700", "0730 0830 0930 1245 1430 1700",
                        notes = mapOf("1700" to SPORTS),
                    ),
                    Timetable(
                        KI, AL_JAZARI, "1100 1200 1300 1600 1700 1900", "1130 1230 1400 1730 1900",
                        notes = mapOf("1900" to SPORTS_AND_FACULTY),
                    ),
                ),
            ),
            BusRoute(
                "$SATRIA and $KI",
                BusType.HOP_ON,
                listOf(
                    Timetable(
                        SATRIA, KI, "0715-0830 0830 0930 1330 1430 1700", "0715-0830 0830 0930 1430 1700",
                        notes = mapOf("1700" to SPORTS),
                    ),
                    Timetable(
                        KI, SATRIA, "1100 1200 1300 1600 1700 1900", "1130 1230 1730 1900",
                        notes = mapOf("1900" to SPORTS_AND_FACULTY),
                    ),
                ),
            ),
            BusRoute(
                "$AL_JAZARI and $KT",
                BusType.KAMPUS_TEKNOLOGI,
                listOf(
                    Timetable(AL_JAZARI, KT, "0730 0830 0930 1000 1300 1400", "0730 0830 0930 1430"),
                    Timetable(KT, AL_JAZARI, "1130 1230 1330 1630 1730 1830", "1130 1230 1730 1830"),
                ),
            ),
            BusRoute(
                "$EMERALD and $KI",
                BusType.EMERALD_PARK,
                listOf(
                    Timetable(EMERALD, KI, "0715 0900 1300", "0715 0900 1430"),
                    Timetable(KI, EMERALD, "1400 1800", "1230 1800"),
                ),
            ),
            BusRoute(
                "Dewan Kuliah (KDK) and $KT",
                BusType.KAMPUS_TEKNOLOGI,
                listOf(Timetable("Dewan Kuliah (KDK)", KT, "1015", "")),
            ),
        )
    }
}

/** The name of the route a bus belongs to. Both directions share one name. */
fun routeName(bus: Bus): String {
    val known = BusRoute.all.find { route ->
        route.name == "${bus.stop} and ${bus.goingTo}" || route.name == "${bus.goingTo} and ${bus.stop}"
    }
    return known?.name ?: if (bus.goingTo.isBlank()) bus.stop else "${bus.stop} and ${bus.goingTo}"
}

/** The kind of bus, or null for a bus the student added. */
fun busTypeOf(routeName: String): BusType? = BusRoute.all.find { it.name == routeName }?.type

/** Adds all the buses of a route, or removes them. */
fun withRoute(buses: List<Bus>, route: BusRoute, isOn: Boolean): List<Bus> {
    val others = buses.filter { routeName(it) != route.name }
    if (!isOn) return others
    val firstNewId = (buses.maxOfOrNull { it.id } ?: 0) + 1
    return others + route.buses().mapIndexed { index, bus -> bus.copy(id = firstNewId + index) }
}

/** The two routes the app starts with. Only the morning bus from Satria has its reminder on. */
fun startBuses(): List<Bus> {
    val twoRoutes = withRoute(withRoute(emptyList(), BusRoute.all[0], true), BusRoute.all[1], true)
    return twoRoutes.map { bus ->
        if (bus.stop == SATRIA && bus.until != null) bus.copy(remindMe = true) else bus
    }
}
