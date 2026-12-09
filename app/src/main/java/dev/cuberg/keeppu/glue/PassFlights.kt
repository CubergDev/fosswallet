package dev.cuberg.keeppu.glue

import dev.cuberg.keeppu.core.Airports
import dev.cuberg.keeppu.core.FlightLeg
import nz.eloque.foss_wallet.model.Pass
import nz.eloque.foss_wallet.model.PassType
import nz.eloque.foss_wallet.model.TransitType
import nz.eloque.foss_wallet.model.field.PassContent
import nz.eloque.foss_wallet.model.field.PassDateTime
import nz.eloque.foss_wallet.model.field.PassField
import java.time.ZonedDateTime

// Keeppu glue: reads a flight leg out of an upstream Pass, for boarding passes built from a BCBP scan and for
// airline .pkpass files alike. Field keys vary by airline, so it goes by field keys and labels ("flight",
// "booking"...) and by the shape of the values (airport codes, flight codes, dates).

private val FLIGHT_CODE = Regex("""([A-Z0-9]{2}[A-Z]?)\s?0*(\d{1,4}[A-Z]?)""")
private val AIRPORT_CODE = Regex("""[A-Z]{3}""")

fun Pass.flightLeg(): FlightLeg? {
    val boarding = type as? PassType.Boarding ?: return null
    if (boarding.transitType != TransitType.AIR && boarding.transitType != TransitType.GENERIC) return null
    val fields = headerFields + primaryFields + secondaryFields + auxiliaryFields + backFields

    // Primary fields first: origin and destination are there on most passes, in that order.
    val airports =
        (primaryFields + fields)
            .mapNotNull { it.plainText()?.takeIf { v -> AIRPORT_CODE.matches(v) && Airports.byIata(v) != null } }
            .distinct()
    if (airports.size < 2) return null

    val flight =
        fields.firstNotNullOfOrNull { f -> f.plainText()?.takeIf { f.mentions("flight") }?.let { FLIGHT_CODE.matchEntire(it) } }
            ?: fields.firstNotNullOfOrNull { f -> f.plainText()?.let { FLIGHT_CODE.matchEntire(it) } }

    val departure = fields.firstNotNullOfOrNull { it.absoluteDateTime() }
    val date =
        departure?.toLocalDate()
            ?: fields.firstNotNullOfOrNull { it.wallClockDate() }
            ?: relevantDates.firstOrNull()?.startDate()?.toLocalDate()

    val booking =
        fields.firstNotNullOfOrNull { f ->
            f.plainText()?.takeIf { f.mentions("booking", "confirmation", "pnr", "record locator") }
        }

    return FlightLeg(
        carrier = flight?.groupValues?.get(1) ?: organization.takeIf { it.length in 2..3 },
        number = flight?.groupValues?.get(2),
        from = airports[0],
        to = airports[1],
        date = date,
        departure = departure,
        bookingReference = booking,
    )
}

private fun PassField.plainText(): String? =
    (content as? PassContent.Plain)
        ?.text
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null }

private fun PassField.mentions(vararg words: String): Boolean {
    val text = "${key.lowercase()} ${label.orEmpty().lowercase()}"
    return words.any { it in text }
}

private fun PassField.absoluteDateTime(): ZonedDateTime? =
    when (val c = content) {
        is PassContent.DateTime -> (c.dateTime as? PassDateTime.Absolute)?.value
        else -> null
    }

private fun PassField.wallClockDate() =
    when (val c = content) {
        is PassContent.Date -> c.date.wallClock()
        is PassContent.DateTime -> c.dateTime.wallClock()
        else -> null
    }

private fun PassDateTime.wallClock() =
    when (this) {
        is PassDateTime.Absolute -> value.toLocalDate()
        is PassDateTime.Floating -> value.toLocalDate()
    }
