package dev.cuberg.keeppu.core

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/** One flight leg as far as a boarding pass tells it. Times the pass does not carry stay null. */
data class FlightLeg(
    val carrier: String?,
    val number: String?,
    val from: String,
    val to: String,
    val date: LocalDate?,
    val departure: ZonedDateTime? = null,
    val bookingReference: String? = null,
) {
    val origin: Airport? get() = Airports.byIata(from)
    val destination: Airport? get() = Airports.byIata(to)

    /** Flight number without the zero padding BCBP uses: "0012" -> "12", "0000" -> "0". */
    private val plainNumber: String? get() = number?.trim()?.trimStart('0')?.ifEmpty { "0" }

    /** "XX 12": carrier code and flight number without the zero padding. */
    val flightCode: String?
        get() {
            val n = plainNumber ?: return carrier?.trim()
            return listOfNotNull(carrier?.trim()?.ifEmpty { null }, n).joinToString(" ")
        }

    /** Start of the flight day in the departure airport's zone, not the phone's (BCBP has a day, no time). */
    fun dayStart(): ZonedDateTime? = date?.atStartOfDay(origin?.zone ?: ZoneId.systemDefault())

    /**
     * Key that identifies this leg across re-scans: the same booking, flight, day and route. BCBP's own
     * "serial" (the e-ticket indicator) is one character and the same for almost every pass.
     */
    fun identityKey(passenger: String?): String =
        listOf("bcbp", bookingReference, carrier, plainNumber, date, from, to, passenger?.uppercase())
            .joinToString("|") { it?.toString()?.trim().orEmpty() }
}

/** What the app can say about a leg without any network. */
data class FlightFacts(
    val leg: FlightLeg,
    val origin: Airport?,
    val destination: Airport?,
    /** Departure time in the departure airport's zone, when the pass has one. */
    val departure: ZonedDateTime?,
    /** Start of the flight day in the departure airport's zone, when the pass has a day. */
    val dayStart: ZonedDateTime?,
    val distanceKm: Int?,
    /** Destination clock minus origin clock on the flight day, e.g. -5 h from London to New York. */
    val zoneShift: Duration?,
) {
    /** Time left until departure, when the departure time is known and still ahead. */
    fun untilDeparture(now: Instant = Instant.now()): Duration? = departure?.let { Duration.between(now, it) }?.takeUnless { it.isNegative }

    companion object {
        fun of(
            leg: FlightLeg,
            now: Instant = Instant.now(),
        ): FlightFacts {
            val o = leg.origin
            val d = leg.destination
            val departure = leg.departure?.let { dep -> o?.let { dep.withZoneSameInstant(it.zone) } ?: dep }
            val dayStart = leg.dayStart()
            var distance: Int? = null
            var shift: Duration? = null
            if (o != null && d != null) {
                val at = departure?.toInstant() ?: dayStart?.toInstant() ?: now
                distance = o.distanceKm(d)
                shift = Duration.ofSeconds(d.zone.offsetSeconds(at) - o.zone.offsetSeconds(at))
            }
            return FlightFacts(leg, o, d, departure, dayStart, distance, shift)
        }
    }
}

private fun ZoneId.offsetSeconds(at: Instant): Long = rules.getOffset(at).totalSeconds.toLong()

/** A change of planes between two legs of one trip. */
data class Connection(
    val airport: Airport?,
    val code: String,
    /** Calendar days between the two flight days (a boarding pass has no arrival time, so no exact layover). */
    val days: Long,
)

object Trips {
    /**
     * Connections in a list of legs: consecutive legs (by date) where one arrives where the next departs and that
     * are at most one calendar day apart or share a booking reference.
     */
    fun connections(legs: List<FlightLeg>): List<Pair<FlightLeg, Connection>> {
        val sorted = legs.filter { it.date != null }.sortedWith(compareBy({ it.date }, { it.departure }))
        return sorted.zipWithNext().mapNotNull { (a, b) ->
            val days = ChronoUnit.DAYS.between(a.date, b.date)
            val sameBooking = a.bookingReference != null && a.bookingReference == b.bookingReference
            if (!a.to.equals(b.from, ignoreCase = true) || (days !in 0..1 && !sameBooking)) return@mapNotNull null
            b to Connection(Airports.byIata(b.from), b.from.uppercase(), days)
        }
    }
}
