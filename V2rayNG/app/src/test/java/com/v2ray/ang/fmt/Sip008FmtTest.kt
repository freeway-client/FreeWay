package com.v2ray.ang.fmt

import com.v2ray.ang.AppConfig
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.util.LogUtil
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test

/**
 * Unit tests for ShadowsocksFmt.parseSip008 (SIP008 JSON subscriptions).
 */
class Sip008FmtTest {

    @Test
    fun parsesBasicServers() {
        val json = """
            {
              "version": 1,
              "servers": [
                {
                  "id": "1",
                  "remarks": "HK Node",
                  "server": "hk.example.com",
                  "server_port": 8388,
                  "password": "secret1",
                  "method": "aes-256-gcm"
                },
                {
                  "id": "2",
                  "remarks": "JP Node",
                  "server": "jp.example.com",
                  "server_port": "443",
                  "password": "secret2",
                  "method": "chacha20-ietf-poly1305"
                }
              ]
            }
        """.trimIndent()

        val result = ShadowsocksFmt.parseSip008(json)

        assertEquals(2, result.size)
        val first = result[0]
        assertEquals(EConfigType.SHADOWSOCKS, first.configType)
        assertEquals("HK Node", first.remarks)
        assertEquals("hk.example.com", first.server)
        assertEquals("8388", first.serverPort)
        assertEquals("aes-256-gcm", first.method)
        assertEquals("secret1", first.password)
        val second = result[1]
        assertEquals("443", second.serverPort)
        assertEquals("chacha20-ietf-poly1305", second.method)
    }

    @Test
    fun remarksFallsBackToServerHost() {
        val json = """{"servers":[{"server":"a.example.com","server_port":8388,"password":"p","method":"aes-128-gcm"}]}"""

        val result = ShadowsocksFmt.parseSip008(json)

        assertEquals(1, result.size)
        assertEquals("a.example.com", result[0].remarks)
    }

    @Test
    fun parsesObfsPlugin() {
        val json = """
            {"servers":[{
              "remarks": "Obfs",
              "server": "obfs.example.com",
              "server_port": 8388,
              "password": "p",
              "method": "aes-256-gcm",
              "plugin": "obfs-local",
              "plugin_opts": "obfs=http;obfs-host=cdn.example.com"
            }]}
        """.trimIndent()

        val result = ShadowsocksFmt.parseSip008(json)

        assertEquals(1, result.size)
        assertEquals("http", result[0].headerType)
        assertEquals("cdn.example.com", result[0].host)
    }

    @Test
    fun parsesV2rayPluginWithTls() {
        val json = """
            {"servers":[{
              "remarks": "WS",
              "server": "ws.example.com",
              "server_port": 443,
              "password": "p",
              "method": "aes-256-gcm",
              "plugin": "v2ray-plugin",
              "plugin_opts": "tls;host=cdn.example.com;path=/ws"
            }]}
        """.trimIndent()

        val result = ShadowsocksFmt.parseSip008(json)

        assertEquals(1, result.size)
        assertEquals("ws", result[0].network)
        assertEquals(AppConfig.TLS, result[0].security)
        assertEquals("cdn.example.com", result[0].host)
        assertEquals("/ws", result[0].path)
    }

    @Test
    fun skipsInvalidEntriesAndKeepsValidOnes() {
        val json = """
            {"servers":[
              {"server":"","server_port":8388,"password":"p","method":"aes-256-gcm"},
              {"server":"no-method.example.com","server_port":8388,"password":"p"},
              {"server":"ok.example.com","server_port":8388,"password":"p","method":"aes-256-gcm"}
            ]}
        """.trimIndent()

        val result = ShadowsocksFmt.parseSip008(json)

        assertEquals(1, result.size)
        assertEquals("ok.example.com", result[0].server)
    }

    @Test
    fun returnsEmptyForNonSip008Documents() {
        assertTrue(ShadowsocksFmt.parseSip008("{}").isEmpty())
        assertTrue(ShadowsocksFmt.parseSip008("""{"outbounds":[]}""").isEmpty())
        assertTrue(ShadowsocksFmt.parseSip008("not json").isEmpty())
    }

    companion object {
        @BeforeAll
        @JvmStatic
        fun setup() {
            // Silence LogUtil without touching MMKV storage.
            LogUtil::class.java.getDeclaredField("cachedMinPriority")
                .apply { isAccessible = true }.set(null, Int.MAX_VALUE)
        }
    }
}
