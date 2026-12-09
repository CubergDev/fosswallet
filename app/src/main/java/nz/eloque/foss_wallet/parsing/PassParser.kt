package nz.eloque.foss_wallet.parsing

import android.content.Context
import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.toColorInt
import com.google.zxing.BarcodeFormat
import nz.eloque.foss_wallet.model.BarCode
import nz.eloque.foss_wallet.model.Pass
import nz.eloque.foss_wallet.model.PassBeacon
import nz.eloque.foss_wallet.model.PassColors
import nz.eloque.foss_wallet.model.PassImages
import nz.eloque.foss_wallet.model.PassLink
import nz.eloque.foss_wallet.model.PassLocation
import nz.eloque.foss_wallet.model.PassRelevantDate
import nz.eloque.foss_wallet.model.PassType
import nz.eloque.foss_wallet.model.TransitType
import nz.eloque.foss_wallet.model.decodeBitmap
import nz.eloque.foss_wallet.model.field.PassField
import nz.eloque.foss_wallet.persistence.loader.InvalidPassException
import nz.eloque.foss_wallet.utils.Hash
import nz.eloque.foss_wallet.utils.doubleOrNull
import nz.eloque.foss_wallet.utils.map
import org.json.JSONException
import org.json.JSONObject
import java.nio.charset.Charset
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeParseException
import java.util.UUID

class PassParser(
    val context: Context? = null,
    private val onBarcodeFormatFallback: (String) -> Unit = {},
) {
    fun parse(
        passJson: JSONObject,
        overridingId: String? = null,
        images: PassImages,
        addedAt: Instant = Instant.now(),
        deviceId: UUID = UUID.randomUUID(),
    ): Pass {
        if (!passJson.has("description")) {
            Log.w(TAG, "Pass has no description.")
            throw InvalidPassException()
        }
        val description = passJson.getString("description")
        val passVersion = passJson.optInt("formatVersion")
        if (passVersion != 1) {
            Log.w(TAG, "Pass has invalid formatVersion $passVersion")
            throw InvalidPassException()
        }
        if (!passJson.has("organizationName")) {
            Log.w(TAG, "Pass is missing organizationName.")
            throw InvalidPassException()
        }
        val organizationName = passJson.getString("organizationName")
        if (!passJson.has("serialNumber")) {
            Log.w(TAG, "Pass is missing serialNumber.")
            throw InvalidPassException()
        }
        val serialNumber = passJson.getString("serialNumber")
        val type =
            when {
                passJson.has(PassType.EVENT) -> PassType.Event
                passJson.has(PassType.BOARDING) -> {
                    val boardingJson = passJson.getJSONObject(PassType.BOARDING)
                    val transitType =
                        if (boardingJson.has("transitType")) {
                            TransitType.fromName(boardingJson.getString("transitType"))
                        } else {
                            TransitType.GENERIC
                        }
                    PassType.Boarding(transitType)
                }
                passJson.has(PassType.COUPON) -> PassType.Coupon
                passJson.has(PassType.STORE_CARD) -> PassType.StoreCard
                else -> PassType.Generic
            }

        val locations = passJson.optJSONArray("locations")?.map { PassLocation.fromJson(it) } ?: listOf()

        // A style key this parser does not know yet still holds the fields, so they are taken from it.
        val fieldContainer = passJson.optJSONObject(type.jsonKey) ?: passJson.firstFieldContainer()

        return Pass(
            id = overridingId ?: Hash.sha256(passJson.toString()),
            description = description,
            formatVersion = passVersion,
            organization = organizationName,
            serialNumber = serialNumber,
            type = type,
            colors = parsePassColors(passJson) ?: images.first("logo")?.decodeBitmap(LOGO_DECODE_SIDE).derivePassColors(),
            barCodes = parseBarcodes(passJson),
            addedAt = addedAt,
            deviceId = deviceId,
            relevantDates = parseRelevantDates(passJson),
            expirationDate = parseExpiration(passJson),
            voided = passJson.optBoolean("voided"),
            logoText = passJson.stringOrNull("logoText") ?: passJson.stringOrNull("eventLogoText"),
            authToken = passJson.stringOrNull("authenticationToken"),
            webServiceUrl = passJson.stringOrNull("webServiceURL"),
            passTypeIdentifier = passJson.stringOrNull("passTypeIdentifier"),
            locations = locations,
            beacons = parseBeacons(passJson),
            maxDistance = passJson.doubleOrNull("maxDistance"),
            links = PassLink.entries.mapNotNull { link -> passJson.stringOrNull(link.key)?.let { link.key to it } }.toMap(),
            headerFields = fieldContainer?.collectFields("headerFields") ?: listOf(),
            primaryFields = fieldContainer?.collectFields("primaryFields") ?: listOf(),
            secondaryFields = fieldContainer?.collectFields("secondaryFields") ?: listOf(),
            auxiliaryFields = fieldContainer?.collectFields("auxiliaryFields") ?: listOf(),
            backFields = fieldContainer?.collectFields("backFields") ?: listOf(),
            additionalInfoFields = fieldContainer?.collectFields("additionalInfoFields") ?: listOf(),
        ).withImages(images)
    }

    private fun parseBeacons(passJson: JSONObject): List<PassBeacon> =
        passJson
            .optJSONArray("beacons")
            ?.map { beaconJson ->
                try {
                    PassBeacon.fromJson(beaconJson)
                } catch (e: JSONException) {
                    Log.w(TAG, "Skipping invalid beacon: $e")
                    null
                }
            }?.filterNotNull()
            ?: listOf()

    private fun parseRelevantDate(passJson: JSONObject): PassRelevantDate? =
        try {
            if (passJson.has("relevantDate")) {
                passJson.stringOrNull("relevantDate")?.let { TimeParser.parseAbsoluteOrNull(it) }?.let { PassRelevantDate.Date(it) }
            } else {
                null
            }
        } catch (e: DateTimeParseException) {
            Log.w(TAG, "Failed parsing relevantDate: $e")
            null
        }

    private fun parseRelevantDates(passJson: JSONObject): List<PassRelevantDate> {
        val relevantDates =
            try {
                if (passJson.has("relevantDates")) {
                    passJson
                        .getJSONArray("relevantDates")
                        .map { relevantDateJson ->
                            parseRelevantDateElement(relevantDateJson)
                        }.filterNotNull()
                } else {
                    listOf()
                }
            } catch (e: JSONException) {
                Log.w(TAG, "Failed parsing relevantDates: $e")
                listOf()
            }

        return relevantDates.ifEmpty {
            parseRelevantDate(passJson)?.let { listOf(it) } ?: listOf()
        }
    }

    private fun parseRelevantDateElement(relevantDateJson: JSONObject): PassRelevantDate? =
        if (relevantDateJson.has("startDate") && relevantDateJson.has("endDate")) {
            val start = TimeParser.parseAbsoluteOrNull(relevantDateJson.getString("startDate"))
            val end = TimeParser.parseAbsoluteOrNull(relevantDateJson.getString("endDate"))
            if (start != null && end != null) PassRelevantDate.DateInterval(start, end) else null
        } else if (relevantDateJson.has("date")) {
            TimeParser.parseAbsoluteOrNull(relevantDateJson.getString("date"))?.let { PassRelevantDate.Date(it) }
        } else {
            null
        }

    private fun parseExpiration(passJson: JSONObject): ZonedDateTime? =
        try {
            if (passJson.has("expirationDate")) {
                passJson.stringOrNull("expirationDate")?.let { TimeParser.parseAbsoluteOrNull(it) }
            } else {
                null
            }
        } catch (e: DateTimeParseException) {
            Log.w(TAG, "Failed parsing expirationDate: $e")
            null
        }

    private fun parseBarcodes(passJson: JSONObject): Set<BarCode> {
        val barcodes: MutableSet<BarCode> = LinkedHashSet()
        // Each barcode is parsed on its own, so one broken entry does not lose the others.
        passJson.optJSONArray("barcodes")?.let { codes ->
            for (i in 0 until codes.length()) {
                codes.optJSONObject(i)?.let { parseBarCodeOrNull(it) }?.let { barcodes.add(it) }
            }
        }
        if (barcodes.isEmpty()) {
            passJson.optJSONObject("barcode")?.let { parseBarCodeOrNull(it) }?.let { barcodes.add(it) }
        }
        return barcodes
    }

    private fun parseBarCodeOrNull(barcodeJSON: JSONObject): BarCode? =
        try {
            parseBarCode(barcodeJSON)
        } catch (e: JSONException) {
            Log.w(TAG, "Skipping invalid barcode: $e")
            null
        }

    private fun parseBarCode(barcodeJSON: JSONObject): BarCode? {
        val barcodeFormatString = barcodeJSON.stringOrNull("type") ?: barcodeJSON.stringOrNull("format")
        return if (barcodeFormatString == null) {
            // No Toast here: parsing runs on a background thread, where Toast.makeText throws and failed the whole pass.
            Log.w(TAG, "Skipping barcode without a format")
            null
        } else {
            val barcodeFormat = BarCode.formatFromString(barcodeFormatString)
            if (barcodeFormat == null) {
                onBarcodeFormatFallback(barcodeFormatString)
            }
            BarCode(
                barcodeFormat ?: BarcodeFormat.QR_CODE,
                barcodeJSON.getString("message"),
                runCatching { Charset.forName(barcodeJSON.optString("messageEncoding", BarCode.FALLBACK_CHARSET.toString())) }
                    .getOrDefault(BarCode.FALLBACK_CHARSET),
                barcodeJSON.stringOrNull("altText"),
            )
        }
    }

    private fun parsePassColors(passJson: JSONObject): PassColors? {
        val background = parseColor("backgroundColor", passJson)
        val foreground = parseColor("foregroundColor", passJson)
        val label = parseColor("labelColor", passJson) ?: foreground
        return if (background != null && foreground != null && label != null) {
            PassColors(background, foreground, label)
        } else {
            null
        }
    }

    private fun parseColor(
        key: String,
        passJson: JSONObject,
    ): Color? {
        return if (passJson.has(key)) {
            val representation = passJson.getString(key).filterNot { it.isWhitespace() }
            val regexResult = "rgba?\\((\\d+),(\\d+),(\\d+)(?:,([\\d.]+))?\\)".toRegex().find((representation))
            if (regexResult != null) {
                val (red, green, blue, alpha) = regexResult.destructured
                val parsedAlpha = alpha.ifEmpty { "1.0" }.toDoubleOrNull() ?: return null
                return Color(red.toInt(), green.toInt(), blue.toInt(), (parsedAlpha * 255.0).toInt())
            } else {
                try {
                    Color(representation.toColorInt())
                } catch (_: IllegalArgumentException) {
                    null
                }
            }
        } else {
            null
        }
    }

    private fun JSONObject.firstFieldContainer(): JSONObject? =
        keys().asSequence().mapNotNull { optJSONObject(it) }.firstOrNull { container ->
            FIELD_GROUPS.any { container.optJSONArray(it) != null }
        }

    /** The valid fields of group [name], skipping broken ones; null if the pass has no such group. */
    private fun JSONObject.collectFields(name: String): List<PassField>? {
        val fields = this.optJSONArray(name) ?: return null
        return (0 until fields.length()).mapNotNull { i ->
            try {
                FieldParser.parse(fields.getJSONObject(i))
            } catch (e: Exception) {
                Log.w(TAG, "Skipping invalid field in $name: $e")
                null
            }
        }
    }

    private fun JSONObject.stringOrNull(key: String): String? =
        if (this.has(key)) {
            this.getString(key)
        } else {
            null
        }

    companion object {
        private const val TAG = "PassParser"

        private val FIELD_GROUPS =
            listOf("headerFields", "primaryFields", "secondaryFields", "auxiliaryFields", "backFields", "additionalInfoFields")

        /** Colors are derived from the logo's edges, so a scaled-down copy is enough and bounds the memory. */
        private const val LOGO_DECODE_SIDE = 512

        /** Bump when the parser reads new data, so stored passes are re-parsed from their originals on the next start. */
        const val VERSION = 2
    }
}
