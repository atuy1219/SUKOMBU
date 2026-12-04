package com.atuy.scomb.data.network

data class BulletinLink(val title: String, val url: String)

data class Bulletin(
    val id: String,
    val title: String,
    val description: String?,
    val date: String?,
    val imageIdentifier: String?,
    val links: List<BulletinLink>
)

/**
 * The bulletin API is not published. Parse the independently optional display
 * fields conservatively and fail visibly if the list structure is unexpected.
 */
object BulletinParser {
    private fun Map<*, *>.text(vararg keys: String): String? = keys.firstNotNullOfOrNull { key ->
        (this[key] as? String)?.takeIf { it.isNotBlank() }
    }

    private fun Map<*, *>.identifier(vararg keys: String): String? = keys.firstNotNullOfOrNull { key ->
        when (val value = this[key]) {
            is String -> value.takeIf { it.isNotBlank() }
            is Number -> value.toString().removeSuffix(".0")
            else -> null
        }
    }

    private fun link(value: Any?): BulletinLink? {
        val url = when (value) {
            is String -> value
            is Map<*, *> -> value.text("url", "link")
            else -> null
        } ?: return null
        val uri = runCatching { java.net.URI(url) }.getOrNull() ?: return null
        if (uri.scheme?.lowercase() !in setOf("http", "https") || uri.host.isNullOrBlank()) return null
        val title = (value as? Map<*, *>)?.text("linkname", "name", "title") ?: url
        return BulletinLink(title, url)
    }

    fun parse(payload: Any): List<Bulletin> {
        val entries = when (payload) {
            is List<*> -> payload
            is Map<*, *> -> (payload["bulletin_list"] ?: payload["bulletins"] ?: payload["bulletin"]) as? List<*>
            else -> null
        } ?: throw IllegalArgumentException("Unexpected bulletin response")
        return entries.map { value ->
            val entry = value as? Map<*, *> ?: throw IllegalArgumentException("Invalid bulletin entry")
            val id = entry.identifier("identifier", "id", "bulletinId")
                ?: throw IllegalArgumentException("Bulletin identifier missing")
            val image = entry.identifier("image_identifier", "imageIdentifier", "image", "img")
                ?: (entry["image"] as? Map<*, *>)?.identifier("identifier", "id")
            val links = (when (val raw = entry["linklist"] ?: entry["links"] ?: entry["link"]) {
                is List<*> -> raw.mapNotNull(::link)
                else -> listOfNotNull(link(raw))
            }).distinctBy { it.url }
            val safeImage = image?.takeIf { it.matches(Regex("[A-Za-z0-9._-]{1,200}")) && it != "." && it != ".." }
            Bulletin(id, entry.text("title") ?: "", entry.text("description"), entry.text("date", "created_at"), safeImage, links)
        }.distinctBy { it.id }
    }
}
