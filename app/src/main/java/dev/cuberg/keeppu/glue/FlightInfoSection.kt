package dev.cuberg.keeppu.glue

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.cuberg.keeppu.core.FlightFacts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import nz.eloque.foss_wallet.R
import nz.eloque.foss_wallet.model.Pass
import java.time.Duration
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.abs

/**
 * Keeppu: a flight card under a boarding pass, from what the pass itself says plus the bundled airport table
 * (no network): route with city names, departure day in the departure airport's zone, distance, time shift,
 * the destination's clock now and a countdown when the departure time is known.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlightInfoSection(
    pass: Pass,
    modifier: Modifier = Modifier,
) {
    // Reading the leg loads the airport table (~8,000 rows) on first use: off the main thread. Keyed on the
    // whole pass, so an updated pass (same id, new fields) is read again.
    val facts by produceState<FlightFacts?>(null, pass) {
        value = withContext(Dispatchers.Default) { pass.flightLeg()?.let { FlightFacts.of(it) } }
    }
    val f = facts ?: return
    // Ticks the countdown and the destination clock.
    val now by produceState(Instant.now()) {
        while (true) {
            delay(30_000)
            value = Instant.now()
        }
    }
    // Locals: FlightFacts lives in another module, so its properties do not smart-cast.
    val origin = f.origin
    val destination = f.destination
    val departure = f.departure

    ElevatedCard(modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            f.leg.flightCode?.let {
                Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(f.leg.from.uppercase(), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                Text(f.leg.to.uppercase(), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            }
            if (origin != null && destination != null) {
                Text(
                    stringResource(R.string.keeppu_route, origin.place, destination.place),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            (departure ?: f.dayStart)?.let { day ->
                val formatter =
                    if (departure != null) {
                        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
                    } else {
                        DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)
                    }
                Text(
                    stringResource(R.string.keeppu_departure_local, day.format(formatter), origin?.place ?: f.leg.from),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            f.untilDeparture(now)?.takeIf { it < Duration.ofDays(2) }?.let { left ->
                Text(
                    stringResource(R.string.keeppu_departs_in, hoursMinutes(left)),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                f.distanceKm?.let { InfoChip(stringResource(R.string.keeppu_distance_km, it)) }
                f.zoneShift?.takeUnless { it.isZero }?.let { InfoChip(stringResource(R.string.keeppu_time_shift, signedHours(it))) }
                destination?.let { d ->
                    val there = now.atZone(d.zone).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
                    InfoChip(stringResource(R.string.keeppu_local_time_at, d.place, there))
                }
            }
            if (origin != null && destination != null) {
                Text(
                    stringResource(R.string.keeppu_route, origin.name, destination.name),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** A read-only fact shown as a chip. */
@Composable
private fun InfoChip(text: String) {
    AssistChip(onClick = {}, label = { Text(text) })
}

/** "5:07". Not Duration.toMinutesPart(): that needs API 31, and minSdk is 28. */
private fun hoursMinutes(d: Duration): String = "%d:%02d".format(d.toHours(), d.toMinutes() % 60)

/** "+1", "−5:30": the unit is in the string resource. */
private fun signedHours(d: Duration): String {
    val minutes = d.toMinutes()
    val sign = if (minutes < 0) "−" else "+"
    val h = abs(minutes) / 60
    val m = abs(minutes) % 60
    return if (m == 0L) "$sign$h" else "$sign$h:%02d".format(m)
}
