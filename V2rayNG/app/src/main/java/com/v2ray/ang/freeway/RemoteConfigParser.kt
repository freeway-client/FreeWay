package com.v2ray.ang.freeway

import com.google.gson.JsonObject
import com.google.gson.JsonParser

/**
 * Pure-JVM parsing and visibility logic for [RemoteConfig]. No Android
 * dependencies, so all of it is covered by local unit tests.
 */
object RemoteConfigParser {

    private val KNOWN_KEYS = setOf(
        "promo_enabled", "promo_title", "promo_text", "promo_url",
        "announcement_enabled", "announcement_id", "announcement_title",
        "announcement_content",
        "footer_enabled", "footer_text", "footer_url", "footer_contact"
    )

    /**
     * Parses a config JSON document. Returns null when the text is not a JSON
     * object or contains none of the known keys; missing fields fall back to
     * the all-off defaults.
     */
    fun parse(json: String): RemoteConfig? {
        val root = try {
            JsonParser.parseString(json.trim())
        } catch (e: Exception) {
            return null
        }
        if (!root.isJsonObject) return null
        val obj = root.asJsonObject
        if (KNOWN_KEYS.none { obj.has(it) }) return null
        return RemoteConfig(
            promoEnabled = obj.bool("promo_enabled"),
            promoTitle = obj.str("promo_title"),
            promoText = obj.str("promo_text"),
            promoUrl = obj.str("promo_url"),
            announcementEnabled = obj.bool("announcement_enabled"),
            announcementId = obj.str("announcement_id"),
            announcementTitle = obj.str("announcement_title"),
            announcementContent = obj.str("announcement_content"),
            footerEnabled = obj.bool("footer_enabled"),
            footerText = obj.str("footer_text"),
            footerUrl = obj.str("footer_url"),
            footerContact = obj.str("footer_contact")
        )
    }

    private fun JsonObject.bool(key: String): Boolean {
        val el = get(key) ?: return false
        return try {
            el.isJsonPrimitive && el.asJsonPrimitive.isBoolean && el.asBoolean
        } catch (e: Exception) {
            false
        }
    }

    private fun JsonObject.str(key: String): String {
        val el = get(key) ?: return ""
        return try {
            if (el.isJsonPrimitive && el.asJsonPrimitive.isString) el.asString.trim() else ""
        } catch (e: Exception) {
            ""
        }
    }

    /**
     * Finds the first balanced JSON object inside arbitrary text, or null.
     * Braces inside string literals are ignored.
     */
    fun findJsonObject(text: String): String? {
        val start = text.indexOf('{')
        if (start < 0) return null
        var depth = 0
        var inString = false
        var escaped = false
        for (i in start until text.length) {
            val c = text[i]
            if (inString) {
                when {
                    escaped -> escaped = false
                    c == '\\' -> escaped = true
                    c == '"' -> inString = false
                }
                continue
            }
            when (c) {
                '"' -> inString = true
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return text.substring(start, i + 1)
                }
            }
        }
        return null
    }

    /**
     * Extracts a config from the public web preview of a Telegram channel
     * (https://t.me/s/<channel>). Message texts appear in document order,
     * oldest first, so they are scanned newest-first; the first message whose
     * text contains a parseable config object wins.
     */
    fun extractFromTelegramHtml(html: String): RemoteConfig? {
        val texts = MESSAGE_TEXT_REGEX.findAll(html).map { it.groupValues[1] }.toList()
        for (raw in texts.asReversed()) {
            val plain = unescapeHtml(stripTags(raw))
            val candidate = findJsonObject(plain) ?: continue
            parse(candidate)?.let { return it }
        }
        return null
    }

    private val MESSAGE_TEXT_REGEX =
        Regex("""tgme_widget_message_text[^>]*>(.*?)</div>""", RegexOption.DOT_MATCHES_ALL)
    private val TAG_REGEX = Regex("""<[^>]+>""")
    private val BR_REGEX = Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE)

    private fun stripTags(html: String): String =
        TAG_REGEX.replace(BR_REGEX.replace(html, "\n"), "")

    private fun unescapeHtml(text: String): String = text
        .replace("&quot;", "\"")
        .replace("&#34;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&amp;", "&")

    /** Identity of a promo for dismissal persistence. */
    fun promoKey(config: RemoteConfig): String = "${config.promoUrl}|${config.promoTitle}"

    fun shouldShowPromo(config: RemoteConfig, dismissedKey: String?): Boolean =
        config.promoEnabled &&
            config.promoTitle.isNotBlank() &&
            config.promoText.isNotBlank() &&
            config.promoUrl.isNotBlank() &&
            dismissedKey != promoKey(config)

    fun shouldShowAnnouncement(config: RemoteConfig, lastShownId: String?): Boolean =
        config.announcementEnabled &&
            config.announcementId.isNotBlank() &&
            config.announcementContent.isNotBlank() &&
            lastShownId != config.announcementId

    fun shouldShowFooter(config: RemoteConfig): Boolean =
        config.footerEnabled && config.footerText.isNotBlank()
}
