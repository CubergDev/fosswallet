package nz.eloque.foss_wallet.parsing

import android.content.Context
import nz.eloque.foss_wallet.model.BarCode
import nz.eloque.foss_wallet.model.PassImages
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock

class BarcodeParsingTest {
    @Test
    fun `a barcode without a format is skipped and the pass still parses`() {
        val pass =
            PassParser(mock(Context::class.java)).parse(
                passJson(JSONArray().put(JSONObject().put("message", "no-format")).put(barcode("123456"))),
                images = PassImages(emptyMap()),
            )

        assertEquals(listOf("123456"), pass.barCodes.map { it.message })
    }

    @Test
    fun `a barcode without a message does not lose the others`() {
        val noMessage = JSONObject().put("format", "PKBarcodeFormatQR")
        val pass = parse(passJson(JSONArray().put(barcode("first")).put(noMessage).put(barcode("third"))))

        assertEquals(listOf("first", "third"), pass.barCodes.map { it.message })
    }

    @Test
    fun `a broken barcodes array without a legacy barcode still parses the pass`() {
        val pass = parse(passJson(JSONArray().put(JSONObject().put("format", "PKBarcodeFormatQR"))))

        assertTrue(pass.barCodes.isEmpty())
    }

    @Test
    fun `falls back to the legacy barcode when no entry of barcodes is usable`() {
        val json = passJson(JSONArray().put(JSONObject().put("format", "PKBarcodeFormatQR"))).put("barcode", barcode("legacy"))

        assertEquals(listOf("legacy"), parse(json).barCodes.map { it.message })
    }

    @Test
    fun `an unknown message encoding falls back to the default charset`() {
        val pass = parse(passJson(JSONArray().put(barcode("123456").put("messageEncoding", "x-no-such-charset"))))

        assertEquals(BarCode.FALLBACK_CHARSET, pass.barCodes.single().encoding)
    }

    private fun parse(json: JSONObject) = PassParser().parse(json, images = PassImages(emptyMap()))

    private fun barcode(message: String): JSONObject = JSONObject().put("format", "PKBarcodeFormatQR").put("message", message)

    private fun passJson(barcodes: JSONArray): JSONObject =
        JSONObject()
            .put("formatVersion", 1)
            .put("description", "Example card")
            .put("organizationName", "Example library")
            .put("serialNumber", "barcode-test")
            .put("barcodes", barcodes)
}
