package dev.cuberg.keeppu.core

import java.time.ZoneId
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** An airport with an IATA code, from the bundled airportsdata table (scripts/data/airports.py). */
data class Airport(
    val iata: String,
    val name: String,
    val city: String,
    val country: String,
    val zone: ZoneId,
    val lat: Double,
    val lon: Double,
) {
    /** The city, or the IATA code when the table has no city (small airfields). */
    val place: String get() = city.ifBlank { iata }

    /** Great-circle distance in kilometres. */
    fun distanceKm(other: Airport): Int {
        val r = 6371.0
        val p1 = Math.toRadians(lat)
        val p2 = Math.toRadians(other.lat)
        val dp = p2 - p1
        val dl = Math.toRadians(other.lon - lon)
        val h = sin(dp / 2).pow(2) + cos(p1) * cos(p2) * sin(dl / 2).pow(2)
        return (2 * r * asin(sqrt(h))).roundToInt()
    }
}

/** Offline lookup of about 8,000 airports by IATA code. The table loads once, on first use: call it off the main thread. */
object Airports {
    private const val RESOURCE = "/dev/cuberg/keeppu/core/airports.tsv"

    private val byCode: Map<String, Airport> by lazy { load() }

    fun byIata(code: String?): Airport? =
        code
            ?.trim()
            ?.uppercase()
            ?.takeIf { it.length == 3 }
            ?.let { byCode[it] }

    private fun load(): Map<String, Airport> {
        val stream = Airports::class.java.getResourceAsStream(RESOURCE) ?: return emptyMap()
        return stream.bufferedReader().useLines { lines ->
            lines
                .filterNot { it.startsWith("#") || it.isBlank() }
                .mapNotNull { parse(it) }
                .associateBy { it.iata }
        }
    }

    private fun parse(line: String): Airport? {
        val f = line.split('\t')
        if (f.size < 7) return null
        val zone = runCatching { ZoneId.of(f[4]) }.getOrNull() ?: return null
        val lat = f[5].toDoubleOrNull() ?: return null
        val lon = f[6].toDoubleOrNull() ?: return null
        return Airport(f[0], f[1], f[2], f[3], zone, lat, lon)
    }
}
