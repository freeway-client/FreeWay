package com.v2ray.ang.freeway

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RemoteConfigParserTest {

    private val fullJson = """
        {
          "promo_enabled": true,
          "promo_title": "FreeWay Premium",
          "promo_text": "Faster lines, more regions",
          "promo_url": "https://example.com/offer",
          "announcement_enabled": true,
          "announcement_id": "2026-01-news",
          "announcement_title": "News",
          "announcement_content": "Version 2 is out",
          "footer_enabled": true,
          "footer_text": "Support subscriptions",
          "footer_url": "https://example.com/support",
          "footer_contact": "TG: @freeway_support"
        }
    """.trimIndent()

    @Test
    fun parse_fullConfig_mapsAllFields() {
        val config = RemoteConfigParser.parse(fullJson)!!
        assertTrue(config.promoEnabled)
        assertEquals("FreeWay Premium", config.promoTitle)
        assertEquals("Faster lines, more regions", config.promoText)
        assertEquals("https://example.com/offer", config.promoUrl)
        assertTrue(config.announcementEnabled)
        assertEquals("2026-01-news", config.announcementId)
        assertEquals("News", config.announcementTitle)
        assertEquals("Version 2 is out", config.announcementContent)
        assertTrue(config.footerEnabled)
        assertEquals("Support subscriptions", config.footerText)
        assertEquals("https://example.com/support", config.footerUrl)
        assertEquals("TG: @freeway_support", config.footerContact)
    }

    @Test
    fun parse_emptyObject_returnsNull() {
        assertNull(RemoteConfigParser.parse("{}"))
    }

    @Test
    fun parse_garbage_returnsNull() {
        assertNull(RemoteConfigParser.parse("not json at all"))
        assertNull(RemoteConfigParser.parse("[1,2,3]"))
        assertNull(RemoteConfigParser.parse(""))
    }

    @Test
    fun parse_partialConfig_usesDefaultsElsewhere() {
        val config = RemoteConfigParser.parse("""{"promo_enabled": true}""")!!
        assertTrue(config.promoEnabled)
        assertEquals("", config.promoTitle)
        assertFalse(config.announcementEnabled)
        assertFalse(config.footerEnabled)
        assertEquals("", config.footerContact)
    }

    @Test
    fun parse_wrongTypes_fallBackToDefaults() {
        val config = RemoteConfigParser.parse(
            """{"promo_enabled": "yes", "promo_title": 42, "footer_enabled": 1}"""
        )!!
        assertFalse(config.promoEnabled)
        assertEquals("", config.promoTitle)
        assertFalse(config.footerEnabled)
    }

    @Test
    fun findJsonObject_extractsBalancedObjectFromText() {
        val text = "check this out {\"a\": {\"b\": 1}, \"c\": \"x}y\"} trailing"
        assertEquals("""{"a": {"b": 1}, "c": "x}y"}""", RemoteConfigParser.findJsonObject(text))
    }

    @Test
    fun findJsonObject_noObject_returnsNull() {
        assertNull(RemoteConfigParser.findJsonObject("plain text, no braces"))
        assertNull(RemoteConfigParser.findJsonObject("{ unbalanced"))
    }

    private fun telegramHtml(vararg messages: String): String {
        val divs = messages.joinToString("\n") { text ->
            """<div class="tgme_widget_message_text js-message_text" dir="auto">$text</div>"""
        }
        return "<html><body>$divs</body></html>"
    }

    @Test
    fun extractFromTelegramHtml_newestMessageWins() {
        val older = "{&quot;promo_enabled&quot;:true,&quot;promo_title&quot;:&quot;Old&quot;,&quot;promo_text&quot;:&quot;t&quot;,&quot;promo_url&quot;:&quot;https://old.example&quot;}"
        val newer = "{&quot;promo_enabled&quot;:true,&quot;promo_title&quot;:&quot;New&quot;,&quot;promo_text&quot;:&quot;t&quot;,&quot;promo_url&quot;:&quot;https://new.example&quot;}"
        val config = RemoteConfigParser.extractFromTelegramHtml(telegramHtml(older, newer))!!
        assertEquals("New", config.promoTitle)
        assertEquals("https://new.example", config.promoUrl)
    }

    @Test
    fun extractFromTelegramHtml_fallsBackToOlderWhenNewestHasNoConfig() {
        val older = "{&quot;footer_enabled&quot;:true,&quot;footer_text&quot;:&quot;Support&quot;}"
        val html = telegramHtml(older, "just a normal channel post")
        val config = RemoteConfigParser.extractFromTelegramHtml(html)!!
        assertTrue(config.footerEnabled)
        assertEquals("Support", config.footerText)
    }

    @Test
    fun extractFromTelegramHtml_noConfig_returnsNull() {
        assertNull(RemoteConfigParser.extractFromTelegramHtml(telegramHtml("hello", "world")))
        assertNull(RemoteConfigParser.extractFromTelegramHtml("<html></html>"))
    }

    @Test
    fun shouldShowPromo_requiresEnabledFieldsAndNotDismissed() {
        val config = RemoteConfigParser.parse(fullJson)!!
        assertTrue(RemoteConfigParser.shouldShowPromo(config, dismissedKey = null))
        assertTrue(RemoteConfigParser.shouldShowPromo(config, dismissedKey = "other|key"))
        assertFalse(
            RemoteConfigParser.shouldShowPromo(
                config,
                dismissedKey = RemoteConfigParser.promoKey(config)
            )
        )
        assertFalse(RemoteConfigParser.shouldShowPromo(config.copy(promoEnabled = false), null))
        assertFalse(RemoteConfigParser.shouldShowPromo(config.copy(promoUrl = ""), null))
        assertFalse(RemoteConfigParser.shouldShowPromo(config.copy(promoText = "  "), null))
    }

    @Test
    fun promoKey_combinesUrlAndTitle() {
        val config = RemoteConfigParser.parse(fullJson)!!
        assertEquals("https://example.com/offer|FreeWay Premium", RemoteConfigParser.promoKey(config))
    }

    @Test
    fun shouldShowAnnouncement_oncePerId() {
        val config = RemoteConfigParser.parse(fullJson)!!
        assertTrue(RemoteConfigParser.shouldShowAnnouncement(config, lastShownId = null))
        assertTrue(RemoteConfigParser.shouldShowAnnouncement(config, lastShownId = "older-id"))
        assertFalse(RemoteConfigParser.shouldShowAnnouncement(config, lastShownId = "2026-01-news"))
        assertFalse(
            RemoteConfigParser.shouldShowAnnouncement(config.copy(announcementEnabled = false), null)
        )
        assertFalse(
            RemoteConfigParser.shouldShowAnnouncement(config.copy(announcementContent = ""), null)
        )
    }

    @Test
    fun shouldShowFooter_requiresEnabledAndText() {
        val config = RemoteConfigParser.parse(fullJson)!!
        assertTrue(RemoteConfigParser.shouldShowFooter(config))
        assertFalse(RemoteConfigParser.shouldShowFooter(config.copy(footerEnabled = false)))
        assertFalse(RemoteConfigParser.shouldShowFooter(config.copy(footerText = "")))
        assertFalse(RemoteConfigParser.shouldShowFooter(RemoteConfig.EMPTY))
    }
}
