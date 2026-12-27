package to.appy.sdk.internal

import org.json.JSONObject
import java.util.UUID

internal data class AdvertisingConsent(
    val userData: Boolean,
    val personalization: Boolean,
    val advertisingId: String?,
    val tracking: Boolean,
    val revision: Long,
) {
    private fun flags() = JSONObject()
        .put("userData", userData)
        .put("personalization", personalization)
        .put("revision", revision)

    fun applyTo(body: JSONObject): JSONObject = body
        .put("trackingEnabled", tracking)
        .put("adConsent", flags())
        .putOpt("advertisingId", advertisingId)

    fun stored(): String = flags().put("tracking", tracking).putOpt("advertisingId", advertisingId).toString()

    companion object {
        fun read(value: String?): AdvertisingConsent? = value?.let {
            runCatching {
                val json = JSONObject(it)
                AdvertisingConsent(
                    json.getBoolean("userData"), json.getBoolean("personalization"),
                    json.optString("advertisingId").ifBlank { null },
                    json.getBoolean("tracking"), json.getLong("revision"),
                )
            }.getOrNull()
        }

        fun validId(value: String?): String? {
            if (value?.length != 36) return null
            val id = runCatching { UUID.fromString(value) }.getOrNull() ?: return null
            return id.toString().takeIf { id != UUID(0, 0) && it.equals(value, ignoreCase = true) }
        }
    }
}
