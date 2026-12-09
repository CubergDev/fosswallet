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
// "booking"...) and by the shape of the values (airport codes, flight codes, dates). It prefers showing no card
// to showing a wrong one: values are only taken from fields whose position or label says what they are.

private val FLIGHT_CODE = Regex("""([A-Z0-9]{2}[A-Z]?)\s?0*(\d{1,4}[A-Z]?)""")
private val AIRPORT_CODE = Regex("""[A-Z]{3}""")

fun Pass.flightLeg(): FlightLeg? {
    val boarding = type as? PassType.Boarding ?: return null
    if (boarding.transitType != TransitType.AIR && boarding.transitType != TransitType.GENERIC) return null
    val fields = headerFields + primaryFields + secondaryFields + auxiliaryFields + backFields

    // Origin and destination: the primary fields on Apple's boarding-pass layout (in that order), else fields
    // labelled as such. Not any three-letter word on the pass: many are also airport codes.
    val airports =
        (primaryFields + fields.filter { it.mentions("origin", "destination", "depart", "arriv", "from") })
            .mapNotNull { it.plainText()?.takeIf { v -> AIRPORT_CODE.matches(v) && Airports.byIata(v) != null } }
            .distinct()
    if (airports.size < 2) return null

    // Only a field labelled "flight", and the carrier code has a letter: seats ("012A") and booking references
    // have the same shape.
    val flight =
        fields.firstNotNullOfOrNull { f ->
            f
                .plainText()
                ?.takeIf { f.mentions("flight") }
                ?.let { FLIGHT_CODE.matchEntire(it) }
                ?.takeIf { m -> m.groupValues[1].any { it.isLetter() } }
        }

    // The departure time, not boarding or gate closing, which airlines also put on the pass.
    val timed = fields.sortedByDescending { it.mentions("depart") }.filterNot { it.mentions("board", "gate", "closing", "closure") }
    val departure = timed.firstNotNullOfOrNull { it.absoluteDateTime() }
    val date =
        departure?.toLocalDate()
            ?: timed.firstNotNullOfOrNull { it.wallClockDate() }
            ?: relevantDates.firstOrNull()?.startDate()?.toLocalDate()

    val booking =
        fields.firstNotNullOfOrNull { f ->
            f.plainText()?.takeIf { f.mentions("booking", "confirmation", "pnr", "record locator") }
        }

    return FlightLeg(
        carrier = flight?.groupValues?.get(1),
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
