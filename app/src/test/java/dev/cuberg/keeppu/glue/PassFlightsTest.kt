package dev.cuberg.keeppu.glue

import nz.eloque.foss_wallet.model.Pass
import nz.eloque.foss_wallet.model.PassType
import nz.eloque.foss_wallet.model.TransitType
import nz.eloque.foss_wallet.model.field.PassContent
import nz.eloque.foss_wallet.model.field.PassDateTime
import nz.eloque.foss_wallet.model.field.PassField
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.FormatStyle

// Synthetic passes only: public airports, made-up flights and references.
class PassFlightsTest {
    private fun plain(
        key: String,
        label: String,
        value: String,
    ) = PassField(key, label, PassContent.Plain(value))

    private fun pass(
        primary: List<PassField> = emptyList(),
        secondary: List<PassField> = emptyList(),
        auxiliary: List<PassField> = emptyList(),
        back: List<PassField> = emptyList(),
        transit: TransitType = TransitType.AIR,
    ) = Pass(
        id = "test",
        description = "",
        formatVersion = 1,
        organization = "",
        serialNumber = "",
        type = PassType.Boarding(transit),
        barCodes = emptySet(),
        addedAt = Instant.EPOCH,
        primaryFields = primary,
        secondaryFields = secondary,
        auxiliaryFields = auxiliary,
        backFields = back,
    )

    /** The shape ScanViewModel.saveBcbpPass gives a scanned boarding pass. */
    private fun bcbpPass(): Pass {
        val ref = "ZZ0000"
        return pass(
            primary = listOf(plain("from", "From", "LHR"), plain("to", "To", "JFK")),
            secondary = listOf(plain("passenger", "Passenger", "DOE/JANE"), plain("class", "Class", "Y")),
            auxiliary =
                listOf(
                    plain("flight", "Flight", "XX 0012"),
                    PassField(
                        "date",
                        "Date",
                        PassContent.Date(
                            PassDateTime.Floating(LocalDateTime.of(2027, 1, 15, 0, 0)),
                            FormatStyle.MEDIUM,
                            false,
                        ),
                    ),
                ),
            back = listOf(plain("bookingId", "Booking reference", ref), plain("seat", "Seat", "012A")),
        )
    }

    @Test
    fun `reads a scanned boarding pass`() {
        val leg = bcbpPass().flightLeg()!!
        assertEquals("LHR", leg.from)
        assertEquals("JFK", leg.to)
        assertEquals("XX 12", leg.flightCode)
        assertEquals(LocalDate.of(2027, 1, 15), leg.date)
        assertEquals("ZZ0000", leg.bookingReference)
    }

    @Test
    fun `no card for passes that are not flights`() {
        assertNull(bcbpPass().copy(type = PassType.Boarding(TransitType.TRAIN)).flightLeg())
        assertNull(bcbpPass().copy(type = PassType.Generic).flightLeg())
    }

    @Test
    fun `three-letter words outside the route fields are not airports`() {
        val p =
            pass(
                primary = listOf(plain("gate", "Gate", "B12")),
                secondary = listOf(plain("class", "Cabin", "BUS"), plain("note", "Note", "AND")),
                auxiliary = listOf(plain("x", "Terminal", "SYD")),
            )
        assertNull(p.flightLeg())
    }

    @Test
    fun `seats and references are not flight numbers`() {
        val p =
            pass(
                primary = listOf(plain("origin", "Origin", "SIN"), plain("destination", "Destination", "SYD")),
                auxiliary = listOf(plain("seat", "Seat", "012A"), plain("ref", "Reference", "AB1234")),
            )
        val leg = p.flightLeg()!!
        assertNull(leg.number)
        assertNull(leg.carrier)
    }

    @Test
    fun `departure time wins over boarding time`() {
        val zone = ZoneId.of("Asia/Singapore")

        fun at(hour: Int) =
            PassContent.DateTime(
                PassDateTime.Absolute(ZonedDateTime.of(2027, 3, 1, hour, 0, 0, 0, zone)),
                FormatStyle.SHORT,
                false,
            )
        val p =
            pass(
                primary = listOf(plain("origin", "Origin", "SIN"), plain("destination", "Destination", "SYD")),
                auxiliary =
                    listOf(
                        PassField("boarding", "Boarding", at(8)),
                        PassField("departure", "Departure", at(9)),
                    ),
            )
        assertEquals(9, p.flightLeg()!!.departure!!.hour)
    }
}
