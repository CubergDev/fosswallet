package nz.eloque.foss_wallet.parsing

import nz.eloque.foss_wallet.model.PassImages
import nz.eloque.foss_wallet.model.PassType
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class FieldGroupsTest {
    @Test
    fun `fields under an unknown style key are kept`() {
        val style =
            JSONObject()
                .put("primaryFields", JSONArray().put(field("event")))
                .put("backFields", JSONArray().put(field("terms")))
        val pass = parse(passJson().put("futureStyle", style))

        assertEquals(PassType.Generic, pass.type)
        assertEquals(listOf("event"), pass.primaryFields.map { it.key })
        assertEquals(listOf("terms"), pass.backFields.map { it.key })
    }

    @Test
    fun `a broken field does not drop the rest of its group`() {
        val back = JSONArray().put(field("first")).put(JSONObject().put("value", "no key")).put(field("third"))
        val pass = parse(passJson().put("eventTicket", JSONObject().put("backFields", back)))

        assertEquals(listOf("first", "third"), pass.backFields.map { it.key })
    }

    @Test
    fun `a missing group stays empty`() {
        val pass = parse(passJson().put("eventTicket", JSONObject().put("primaryFields", JSONArray().put(field("event")))))

        assertEquals(listOf("event"), pass.primaryFields.map { it.key })
        assertEquals(emptyList<String>(), pass.backFields.map { it.key })
    }

    private fun parse(json: JSONObject) = PassParser().parse(json, images = PassImages(emptyMap()))

    private fun field(key: String): JSONObject = JSONObject().put("key", key).put("label", "Label").put("value", "Value")

    private fun passJson(): JSONObject =
        JSONObject()
            .put("formatVersion", 1)
            .put("description", "Example ticket")
            .put("organizationName", "Example venue")
            .put("serialNumber", "fields-test")
}
