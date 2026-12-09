package nz.eloque.foss_wallet.parsing

import android.content.Context
import nz.eloque.foss_wallet.model.PassImages
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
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

    private fun barcode(message: String): JSONObject = JSONObject().put("format", "PKBarcodeFormatQR").put("message", message)

    private fun passJson(barcodes: JSONArray): JSONObject =
        JSONObject()
            .put("formatVersion", 1)
            .put("description", "Example card")
            .put("organizationName", "Example library")
            .put("serialNumber", "barcode-test")
            .put("barcodes", barcodes)
}
