package c2cw.bymusic.feature.kugou.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Read explicit audio fields only. The caller already validated the provider status; URLs
 * still go through the existing playback URL policy before use. Cleartext links are upgraded
 * to HTTPS here because the policy only accepts public HTTPS media. */
internal fun kugouStreamCandidates(response: String): List<String> {
    val root = Json.parseToJsonElement(response) as? JsonObject ?: return emptyList()
    val envelopes = listOfNotNull(root, root["data"] as? JsonObject)
    fun stringValue(value: Any?): String? =
        (value as? JsonPrimitive)?.takeIf { it.isString }?.content

    return envelopes.flatMap { envelope ->
        listOf("url", "play_url", "backup_url").flatMap { field ->
            when (val value = envelope[field]) {
                is JsonArray -> value.take(32).mapNotNull(::stringValue)
                else -> listOfNotNull(stringValue(value))
            }
        }
    }.map(String::trim).filter(String::isNotEmpty).distinct().map(::upgradeKugouStreamUrl)
}

/** KuGou's `/v5/url` can return cleartext CDN links. Upgrade only the scheme, keeping the
 * signed query byte-identical; the playback URL policy still validates host, credentials
 * and length, so no cleartext host is silently trusted. */
internal fun upgradeKugouStreamUrl(raw: String): String =
    if (raw.startsWith("http://", ignoreCase = true)) "https:" + raw.substringAfter(':') else raw
