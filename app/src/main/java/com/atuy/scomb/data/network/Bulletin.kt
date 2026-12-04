package com.atuy.scomb.data.network

import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.util.Base64

data class BulletinLink(val title: String, val url: String)

data class Bulletin(
    val id: String,
    val title: String,
    val description: String?,
    val date: String?,
    val imageIdentifier: String?,
    val links: List<BulletinLink>,
    val category: String? = null,
    val group: String? = null,
    val startDate: String? = null,
    val endDate: String? = null,
    val bannerImageIdentifier: String? = null,
    val bodyImageIdentifier: String? = null
)

/**
 * Parses GET /bulletin_list responses.
 * Confirmed fields use `bi_*` keys with unpadded standard Base64 UTF-8 text and
 * `<hash>/<file>` image identifiers; legacy fallback keys are kept for compatibility.
 */
object BulletinParser {
    private val imageSegmentPattern = Regex("[A-Za-z0-9._-]+")

    private fun Map<*, *>.text(vararg keys: String): String? = keys.firstNotNullOfOrNull { key ->
        (this[key] as? String)?.takeIf { it.isNotBlank() }
    }

    private fun Map<*, *>.base64Text(vararg keys: String): String? =
        text(*keys)?.let(::decodeBase64Utf8)?.takeIf { it.isNotBlank() }

    private fun Map<*, *>.identifier(vararg keys: String): String? = keys.firstNotNullOfOrNull { key ->
        when (val value = this[key]) {
            is String -> value.takeIf { it.isNotBlank() }
            is Double -> if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
            is Float -> if (value % 1.0f == 0.0f) value.toLong().toString() else value.toString()
            is Number -> value.toLong().toString()
            else -> null
        }
    }

    internal fun decodeBase64Utf8(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return trimmed
        return try {
            val bytes = Base64.getDecoder().decode(trimmed)
            val decoder = Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
            decoder.decode(ByteBuffer.wrap(bytes)).toString()
        } catch (_: Exception) {
            raw
        }
    }

    fun sanitizeImageIdentifier(raw: String?): String? {
        val value = raw?.takeIf { it.isNotBlank() } ?: return null
        if (value.length > 200 || value.startsWith("/") || value.endsWith("/") || value.contains("\\")) {
            return null
        }
        val segments = value.split("/")
        if (segments.isEmpty() || segments.size > 4) return null
        if (segments.any { it.isEmpty() || it == "." || it == ".." || !imageSegmentPattern.matches(it) }) {
            return null
        }
        return value
    }

    private fun link(value: Any?): BulletinLink? {
        val url = when (value) {
            is String -> value.trim()
            is Map<*, *> -> value.text("url", "link")?.trim()
            else -> null
        } ?: return null
        val uri = runCatching { java.net.URI(url) }.getOrNull() ?: return null
        if (uri.scheme?.lowercase() !in setOf("http", "https") || uri.host.isNullOrBlank()) return null
        val title = (value as? Map<*, *>)?.text("linkname", "name", "title") ?: url
        return BulletinLink(title, url)
    }

    private fun formatDateRange(startDate: String?, endDate: String?, fallbackDate: String?): String? = when {
        !startDate.isNullOrBlank() && !endDate.isNullOrBlank() -> "$startDate 〜 $endDate"
        !startDate.isNullOrBlank() -> startDate
        !endDate.isNullOrBlank() -> endDate
        else -> fallbackDate
    }

    fun parse(payload: Any): List<Bulletin> {
        val entries = when (payload) {
            is List<*> -> payload
            is Map<*, *> -> (payload["bulletin_list"] ?: payload["bulletins"] ?: payload["bulletin"]) as? List<*>
            else -> null
        } ?: throw IllegalArgumentException("Unexpected bulletin response")

        return entries.map { value ->
            val entry = value as? Map<*, *> ?: throw IllegalArgumentException("Invalid bulletin entry")
            val id = entry.identifier("bi_idx", "identifier", "id", "bulletinId")
                ?: throw IllegalArgumentException("Bulletin identifier missing")

            val title = entry.base64Text("bi_title") ?: entry.text("title") ?: ""
            val description = entry.base64Text("bi_desc") ?: entry.text("description")
            val category = entry.base64Text("bi_category") ?: entry.text("category")
            val group = entry.base64Text("bi_group") ?: entry.text("group")

            val startDate = entry.text("bi_start_date")
            val endDate = entry.text("bi_end_date")
            val date = formatDateRange(startDate, endDate, entry.text("date", "created_at"))

            val bannerImage = sanitizeImageIdentifier(entry.identifier("bi_banner_image_id"))
            val bodyImage = sanitizeImageIdentifier(
                entry.identifier("bi_body_image_url", "image_identifier", "imageIdentifier", "image", "img")
                    ?: (entry["image"] as? Map<*, *>)?.identifier("identifier", "id")
            )
            val primaryImage = bodyImage ?: bannerImage

            val biUrlLink = entry.base64Text("bi_url")?.let(::link)
            val legacyLinks = when (val raw = entry["linklist"] ?: entry["links"] ?: entry["link"]) {
                is List<*> -> raw.mapNotNull(::link)
                else -> listOfNotNull(link(raw))
            }
            val links = (listOfNotNull(biUrlLink) + legacyLinks).distinctBy { it.url }

            Bulletin(
                id = id,
                title = title,
                description = description,
                date = date,
                imageIdentifier = primaryImage,
                links = links,
                category = category,
                group = group,
                startDate = startDate,
                endDate = endDate,
                bannerImageIdentifier = bannerImage,
                bodyImageIdentifier = bodyImage
            )
        }.distinctBy { it.id }
    }
}
