package com.v2ray.ang.core

import com.google.gson.JsonParser
import com.v2ray.ang.fmt.TrojanFmt
import com.v2ray.ang.fmt.VlessFmt
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.util.JsonUtil
import com.v2ray.ang.util.LogUtil
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mockObject

/**
 * Regression test for the "connected but no traffic" bug: panels hand out
 * uTLS fingerprints the bundled Xray-core cannot complete a REALITY
 * handshake with (qq, ios, edge, random, ...). The profile then connects
 * (core is up) but every handshake is rejected by the server. The builder
 * must normalize those to chrome and pass the working set through.
 */
class CoreOutboundBuilderFingerprintTest {

    private fun realityLink(fp: String?): String {
        val fpPart = if (fp == null) "" else "&fp=$fp"
        return "vless://2674f178-dfb7-4b52-bab4-fc1b1687b701@43.249.174.201:443" +
            "?encryption=none&flow=xtls-rprx-vision&security=reality&sni=www.microsoft.com" +
            "$fpPart&pbk=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA&sid=ab12&type=tcp&headerType=none#node"
    }

    private fun realityFingerprintOf(link: String): String? {
        val outbound = CoreOutboundBuilder.convert(VlessFmt.parse(link)!!)
        val json = JsonParser.parseString(JsonUtil.toJson(outbound)).asJsonObject
        val reality = json.getAsJsonObject("streamSettings").getAsJsonObject("realitySettings")
        return if (reality.has("fingerprint")) reality.get("fingerprint").asString else null
    }

    @Test
    fun qqFingerprintIsNormalizedToChrome() {
        assertEquals("chrome", realityFingerprintOf(realityLink("qq")))
    }

    @Test
    fun iosFingerprintIsNormalizedToChrome() {
        assertEquals("chrome", realityFingerprintOf(realityLink("ios")))
    }

    @Test
    fun edgeAndRandomFingerprintsAreNormalizedToChrome() {
        assertEquals("chrome", realityFingerprintOf(realityLink("edge")))
        assertEquals("chrome", realityFingerprintOf(realityLink("random")))
    }

    @Test
    fun workingFingerprintsPassThrough() {
        assertEquals("chrome", realityFingerprintOf(realityLink("chrome")))
        assertEquals("firefox", realityFingerprintOf(realityLink("firefox")))
        assertEquals("safari", realityFingerprintOf(realityLink("safari")))
    }

    @Test
    fun fingerprintMatchingIsCaseInsensitive() {
        assertEquals("chrome", realityFingerprintOf(realityLink("Chrome")))
        assertEquals("firefox", realityFingerprintOf(realityLink("FireFox")))
    }

    @Test
    fun missingFingerprintStaysUnset() {
        assertNull(realityFingerprintOf(realityLink(null)))
    }

    @Test
    fun visionFlowAndDisabledMuxSurviveNormalization() {
        val outbound = CoreOutboundBuilder.convert(VlessFmt.parse(realityLink("qq"))!!)
        val json = JsonParser.parseString(JsonUtil.toJson(outbound)).asJsonObject
        assertEquals(
            "xtls-rprx-vision",
            json.getAsJsonObject("settings").get("flow").asString
        )
        assertFalse(json.getAsJsonObject("mux").get("enabled").asBoolean)
    }

    @Test
    fun tlsFingerprintIsNormalizedToo() {
        val link = "trojan://secret@example.com:443?security=tls&sni=example.com&fp=qq&type=tcp#t"
        val outbound = CoreOutboundBuilder.convert(TrojanFmt.parse(link)!!)
        val json = JsonParser.parseString(JsonUtil.toJson(outbound)).asJsonObject
        val tls = json.getAsJsonObject("streamSettings").getAsJsonObject("tlsSettings")
        assertEquals("chrome", tls.get("fingerprint").asString)
    }

    companion object {
        @BeforeAll
        @JvmStatic
        fun setup() {
            LogUtil::class.java.getDeclaredField("cachedMinPriority").apply { isAccessible = true }.set(null, Int.MAX_VALUE)
            mockObject(MmkvManager) {
                on { decodeSettingsBool(any(), any()) } doAnswer { it.getArgument<Boolean>(1) }
                on { decodeSettingsBool(any()) } doReturn false
                on { decodeSettingsString(any()) } doReturn null
                on { decodeSettingsString(any(), any<String>()) } doAnswer { it.getArgument<String?>(1) }
            }
        }
    }
}
