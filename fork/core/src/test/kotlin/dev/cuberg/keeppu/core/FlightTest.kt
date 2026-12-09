package dev.cuberg.keeppu.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime

// Synthetic data only: public airports and made-up flights, no real booking.
class FlightTest {
    @Test
    fun `airports load and resolve case-insensitively`() {
        val lhr = Airports.byIata("lhr")
        assertNotNull(lhr)
        assertEquals("GB", lhr!!.country)
        assertEquals(ZoneId.of("Europe/London"), lhr.zone)
        assertNull(Airports.byIata("ZZZ"))
        assertNull(Airports.byIata(null))
        // Anaa has no city in the table: the code stands in for it.
        assertEquals("AAA", Airports.byIata("AAA")!!.place)
    }

    @Test
    fun `distance and zone shift are computed offline`() {
        val leg = FlightLeg("XX", "0012", "LHR", "JFK", LocalDate.of(2027, 1, 15))
        val facts = FlightFacts.of(leg)
        assertEquals(5540.0, facts.distanceKm!!.toDouble(), 30.0)
        assertEquals(Duration.ofHours(-5), facts.zoneShift)
    }

    @Test
    fun `departure is shown in the origin zone and counts down`() {
        val dep = ZonedDateTime.of(2027, 1, 15, 10, 0, 0, 0, ZoneOffset.UTC)
        val facts = FlightFacts.of(FlightLeg("XX", "12", "SIN", "LHR", dep.toLocalDate(), departure = dep))
        assertEquals(ZoneId.of("Asia/Singapore"), facts.departure!!.zone)
        assertEquals(Duration.ofHours(1), facts.untilDeparture(dep.minusHours(1).toInstant()))
        assertNull(facts.untilDeparture(dep.plusMinutes(1).toInstant()))
    }

    @Test
    fun `flight code drops zero padding`() {
        assertEquals("XX 12", FlightLeg("XX", "0012", "LHR", "JFK", null).flightCode)
        assertEquals("XX 0", FlightLeg("XX", "0000", "LHR", "JFK", null).flightCode)
        assertEquals("XX", FlightLeg("XX", null, "LHR", "JFK", null).flightCode)
    }

    @Test
    fun `day starts in the departure airport zone`() {
        val leg = FlightLeg("XX", "1", "SIN", "LHR", LocalDate.of(2027, 3, 1))
        assertEquals(ZoneId.of("Asia/Singapore"), leg.dayStart()!!.zone)
    }

    @Test
    fun `identity key separates legs that BCBP would give the same serial`() {
        val ref = "ABC123"
        val a = FlightLeg("XX", "1", "LHR", "JFK", LocalDate.of(2027, 1, 1), bookingReference = ref)
        val b = a.copy(number = "2", from = "JFK", to = "SFO")
        assertNotEquals(a.identityKey("DOE/JANE"), b.identityKey("DOE/JANE"))
        assertEquals(a.identityKey("doe/jane"), a.copy(number = "0001").identityKey("DOE/JANE"))
    }

    @Test
    fun `connections chain arrival to departure`() {
        val a = FlightLeg("XX", "1", "LHR", "SIN", LocalDate.of(2027, 1, 1))
        val b = FlightLeg("YY", "2", "SIN", "SYD", LocalDate.of(2027, 1, 2))
        val c = FlightLeg("ZZ", "3", "MEL", "AKL", LocalDate.of(2027, 1, 9))
        val connections = Trips.connections(listOf(c, b, a))
        assertEquals(1, connections.size)
        assertEquals("SIN", connections[0].second.code)
        assertEquals(1, connections[0].second.days)
    }
}
