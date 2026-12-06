package com.v2ray.ang.fmt

import com.v2ray.ang.AppConfig
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.util.LogUtil
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test

/**
 * Unit tests for SingBoxFmt (sing-box JSON "outbounds" parsing).
 */
class SingBoxFmtTest {

    @Test
    fun parsesVlessRealityWithWsTransport() {
        val json = """
            {"outbounds":[{
              "type": "vless",
              "tag": "VLESS-REALITY",
              "server": "vless.example.com",
              "server_port": 443,
              "uuid": "2674f178-dfb7-4b52-bab4-fc1b1687b701",
              "flow": "xtls-rprx-vision",
              "tls": {
                "enabled": true,
                "server_name": "www.microsoft.com",
                "utls": {"enabled": true, "fingerprint": "chrome"},
                "reality": {"enabled": true, "public_key": "PUBKEY", "short_id": "ab12"}
              },
              "transport": {"type": "ws", "path": "/ws", "headers": {"Host": "cdn.example.com"}}
            }]}
        """.trimIndent()

        val result = SingBoxFmt.parse(json)

        assertEquals(1, result.size)
        val config = result[0]
        assertEquals(EConfigType.VLESS, config.configType)
        assertEquals("VLESS-REALITY", config.remarks)
        assertEquals("vless.example.com", config.server)
        assertEquals("443", config.serverPort)
        assertEquals("2674f178-dfb7-4b52-bab4-fc1b1687b701", config.password)
        assertEquals("xtls-rprx-vision", config.flow)
        assertEquals(AppConfig.REALITY, config.security)
        assertEquals("PUBKEY", config.publicKey)
        assertEquals("ab12", config.shortId)
        assertEquals("www.microsoft.com", config.sni)
        assertEquals("chrome", config.fingerPrint)
        assertEquals("ws", config.network)
        assertEquals("/ws", config.path)
        assertEquals("cdn.example.com", config.host)
    }

    @Test
    fun parsesVlessTlsWithGrpcTransport() {
        val json = """
            {"outbounds":[{
              "type": "vless",
              "tag": "GRPC",
              "server": "grpc.example.com",
              "server_port": 443,
              "uuid": "uuid-1",
              "tls": {"enabled": true, "server_name": "grpc.example.com", "insecure": true,
                      "alpn": ["h2"]},
              "transport": {"type": "grpc", "service_name": "my-service"}
            }]}
        """.trimIndent()

        val result = SingBoxFmt.parse(json)

        assertEquals(1, result.size)
        val config = result[0]
        assertEquals(AppConfig.TLS, config.security)
        assertEquals(true, config.insecure)
        assertEquals("h2", config.alpn)
        assertEquals("grpc", config.network)
        assertEquals("my-service", config.serviceName)
    }

    @Test
    fun parsesVmessAndTrojan() {
        val json = """
            {"outbounds":[
              {"type": "vmess", "tag": "VM", "server": "vm.example.com", "server_port": 10086,
               "uuid": "uuid-2", "security": "aes-128-gcm",
               "transport": {"type": "http", "host": ["h.example.com"], "path": "/h"}},
              {"type": "trojan", "tag": "TJ", "server": "tj.example.com", "server_port": 443,
               "password": "trojan-pass",
               "tls": {"enabled": true, "server_name": "tj.example.com"}}
            ]}
        """.trimIndent()

        val result = SingBoxFmt.parse(json)

        assertEquals(2, result.size)
        val vmess = result[0]
        assertEquals(EConfigType.VMESS, vmess.configType)
        assertEquals("uuid-2", vmess.password)
        assertEquals("aes-128-gcm", vmess.method)
        assertEquals("http", vmess.network)
        assertEquals("h.example.com", vmess.host)
        assertEquals("/h", vmess.path)
        val trojan = result[1]
        assertEquals(EConfigType.TROJAN, trojan.configType)
        assertEquals("trojan-pass", trojan.password)
        assertEquals(AppConfig.TLS, trojan.security)
        assertEquals("tj.example.com", trojan.sni)
    }

    @Test
    fun parsesShadowsocksWithObfsPlugin() {
        val json = """
            {"outbounds":[{
              "type": "shadowsocks", "tag": "SS", "server": "ss.example.com", "server_port": 8388,
              "method": "2022-blake3-aes-128-gcm", "password": "ss-pass",
              "plugin": "obfs-local", "plugin_opts": "obfs=http;obfs-host=cdn.example.com"
            }]}
        """.trimIndent()

        val result = SingBoxFmt.parse(json)

        assertEquals(1, result.size)
        val config = result[0]
        assertEquals(EConfigType.SHADOWSOCKS, config.configType)
        assertEquals("2022-blake3-aes-128-gcm", config.method)
        assertEquals("ss-pass", config.password)
        assertEquals("http", config.headerType)
        assertEquals("cdn.example.com", config.host)
    }

    @Test
    fun parsesHysteria2WithObfs() {
        val json = """
            {"outbounds":[{
              "type": "hysteria2", "tag": "HY2", "server": "hy.example.com", "server_port": 443,
              "password": "hy-pass", "up_mbps": 30, "down_mbps": 100,
              "obfs": {"type": "salamander", "password": "obfs-pass"},
              "tls": {"enabled": true, "server_name": "hy.example.com", "insecure": false}
            }]}
        """.trimIndent()

        val result = SingBoxFmt.parse(json)

        assertEquals(1, result.size)
        val config = result[0]
        assertEquals(EConfigType.HYSTERIA2, config.configType)
        assertEquals("hy-pass", config.password)
        assertEquals("hysteria", config.network)
        assertEquals(AppConfig.TLS, config.security)
        assertEquals("salamander", config.obfs)
        assertEquals("obfs-pass", config.obfsPassword)
        assertEquals("30", config.bandwidthUp)
        assertEquals("100", config.bandwidthDown)
    }

    @Test
    fun parsesWireguard() {
        val json = """
            {"outbounds":[{
              "type": "wireguard", "tag": "WG",
              "local_address": ["172.16.0.2/32", "fd00::2/128"],
              "private_key": "PRIVKEY",
              "mtu": 1280,
              "peers": [{
                "server": "wg.example.com", "server_port": 51820,
                "public_key": "PUBKEY", "pre_shared_key": "PSK",
                "reserved": [1, 2, 3]
              }]
            }]}
        """.trimIndent()

        val result = SingBoxFmt.parse(json)

        assertEquals(1, result.size)
        val config = result[0]
        assertEquals(EConfigType.WIREGUARD, config.configType)
        assertEquals("PRIVKEY", config.secretKey)
        assertEquals("172.16.0.2/32,fd00::2/128", config.localAddress)
        assertEquals(1280, config.mtu)
        assertEquals("wg.example.com", config.server)
        assertEquals("51820", config.serverPort)
        assertEquals("PUBKEY", config.publicKey)
        assertEquals("PSK", config.preSharedKey)
        assertEquals("1,2,3", config.reserved)
    }

    @Test
    fun parsesSocksAndHttp() {
        val json = """
            {"outbounds":[
              {"type": "socks", "tag": "S5", "server": "socks.example.com", "server_port": 1080,
               "username": "user", "password": "pass"},
              {"type": "http", "tag": "HP", "server": "http.example.com", "server_port": 8080,
               "username": "user2", "tls": {"enabled": true, "server_name": "http.example.com"}}
            ]}
        """.trimIndent()

        val result = SingBoxFmt.parse(json)

        assertEquals(2, result.size)
        assertEquals(EConfigType.SOCKS, result[0].configType)
        assertEquals("user", result[0].username)
        assertEquals("pass", result[0].password)
        assertEquals(EConfigType.HTTP, result[1].configType)
        assertEquals(AppConfig.TLS, result[1].security)
    }

    @Test
    fun skipsGroupAndNonProxyOutbounds() {
        val json = """
            {"outbounds":[
              {"type": "selector", "tag": "PROXY", "outbounds": ["a", "b"]},
              {"type": "urltest", "tag": "AUTO", "outbounds": ["a"]},
              {"type": "direct", "tag": "DIRECT"},
              {"type": "block", "tag": "REJECT"},
              {"type": "vless", "tag": "OK", "server": "ok.example.com", "server_port": 443,
               "uuid": "uuid-3"}
            ]}
        """.trimIndent()

        val result = SingBoxFmt.parse(json)

        assertEquals(1, result.size)
        assertEquals("OK", result[0].remarks)
    }

    @Test
    fun returnsEmptyForNonSingBoxDocuments() {
        assertTrue(SingBoxFmt.parse("{}").isEmpty())
        assertTrue(SingBoxFmt.parse("""{"servers":[]}""").isEmpty())
        assertTrue(SingBoxFmt.parse("not json").isEmpty())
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
