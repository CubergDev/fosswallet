package nz.eloque.foss_wallet.ui.screens.scan

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class BcbpExpirationTest {
    @Test
    fun `expires at the end of the second day after the flight`() {
        val zone = ZoneId.of("Europe/Berlin")

        val expiration = bcbpExpiration(LocalDate.of(2025, 1, 30), zone)

        assertEquals(ZonedDateTime.of(LocalDate.of(2025, 2, 1), LocalTime.MAX, zone), expiration)
    }
}
