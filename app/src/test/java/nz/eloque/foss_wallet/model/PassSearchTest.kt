package nz.eloque.foss_wallet.model

import com.google.zxing.BarcodeFormat
import nz.eloque.foss_wallet.model.field.PassContent
import nz.eloque.foss_wallet.model.field.PassField
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class PassSearchTest {
    private fun pass(
        organization: String = "Example Air",
        altText: String? = null,
        primaryFields: List<PassField> = listOf(),
    ): Pass =
        Pass(
            id = "pass-1",
            description = "desc",
            formatVersion = 1,
            organization = organization,
            serialNumber = "serial",
            type = PassType.Generic,
            barCodes = setOf(BarCode(BarcodeFormat.QR_CODE, "message", BarCode.FALLBACK_CHARSET, altText)),
            addedAt = Instant.ofEpochMilli(0),
            primaryFields = primaryFields,
        )

    @Test
    fun `matches the organization`() {
        assertTrue(pass().contains("example air"))
    }

    @Test
    fun `does not match the organization of passes made in the app`() {
        assertFalse(pass(organization = PassCreator.ORGANIZATION).contains("wallet"))
    }

    @Test
    fun `matches barcode altText`() {
        assertTrue(pass(altText = "Ticket 0042").contains("0042"))
    }

    @Test
    fun `matches localized text, not only the key`() {
        val pass = pass(primaryFields = listOf(PassField("gate", "label1", PassContent.Plain("B12"))))
        val localized =
            PassWithLocalization(
                pass = pass,
                localizations = listOf(PassLocalization("pass-1", "en", "label1", "Gate")),
            ).applyLocalization("en")

        assertFalse(pass.contains("Gate"))
        assertTrue(localized.contains("Gate"))
    }
}
