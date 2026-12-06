package com.v2ray.ang.fmt

import com.v2ray.ang.AppConfig
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.util.LogUtil
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test

/**
 * Unit tests for ClashFmt (Clash / Mihomo YAML "proxies" parsing).
 */
class ClashFmtTest {

    @Test
    fun looksLikeClashDetectsYamlAndRejectsJson() {
        assertTrue(ClashFmt.looksLikeClash("proxies:\n  - name: a\n"))
        assertTrue(ClashFmt.looksLikeClash("port: 7890\nproxies:\n  - name: a\n"))
        assertFalse(ClashFmt.looksLikeClash("""{"proxies": []}"""))
        assertFalse(ClashFmt.looksLikeClash("""{"outbounds": []}"""))
        assertFalse(ClashFmt.looksLikeClash("vless://uuid@example.com:443#x"))
    }

    @Test
    fun parsesVlessRealityWithWsOpts() {
        val yaml = """
            proxies:
              - name: "VLESS-REALITY"
                type: vless
                server: vless.example.com
                port: 443
                uuid: 2674f178-dfb7-4b52-bab4-fc1b1687b701
                flow: xtls-rprx-vision
                tls: true
                servername: www.microsoft.com
                client-fingerprint: chrome
                reality-opts:
                  public-key: PUBKEY
                  short-id: ab12
                network: ws
                ws-opts:
                  path: /ws
                  headers:
                    Host: cdn.example.com
        """.trimIndent()

        val result = ClashFmt.parse(yaml)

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
    fun parsesVmessTlsWithGrpcOpts() {
        val yaml = """
            proxies:
              - name: VM-GRPC
                type: vmess
                server: vm.example.com
                port: 443
                uuid: uuid-1
                cipher: aes-128-gcm
                tls: true
                servername: vm.example.com
                skip-cert-verify: true
                network: grpc
                grpc-opts:
                  grpc-service-name: my-service
        """.trimIndent()

        val result = ClashFmt.parse(yaml)

        assertEquals(1, result.size)
        val config = result[0]
        assertEquals(EConfigType.VMESS, config.configType)
        assertEquals("uuid-1", config.password)
        assertEquals("aes-128-gcm", config.method)
        assertEquals(AppConfig.TLS, config.security)
        assertEquals(true, config.insecure)
        assertEquals("grpc", config.network)
        assertEquals("my-service", config.serviceName)
    }

    @Test
    fun parsesTrojanWithAlpnList() {
        val yaml = """
            proxies:
              - name: TJ
                type: trojan
                server: tj.example.com
                port: 443
                password: "p#ss word"
                sni: tj.example.com
                alpn:
                  - h2
                  - http/1.1
        """.trimIndent()

        val result = ClashFmt.parse(yaml)

        assertEquals(1, result.size)
        val config = result[0]
        assertEquals(EConfigType.TROJAN, config.configType)
        assertEquals("p#ss word", config.password)
        assertEquals(AppConfig.TLS, config.security)
        assertEquals("h2,http/1.1", config.alpn)
    }

    @Test
    fun parsesShadowsocksWithObfsPluginOpts() {
        val yaml = """
            proxies:
              - name: SS-OBFS # trailing comment
                type: ss
                server: ss.example.com
                port: 8388
                cipher: chacha20-ietf-poly1305
                password: ss-pass
                plugin: obfs
                plugin-opts:
                  mode: http
                  host: cdn.example.com
        """.trimIndent()

        val result = ClashFmt.parse(yaml)

        assertEquals(1, result.size)
        val config = result[0]
        assertEquals(EConfigType.SHADOWSOCKS, config.configType)
        assertEquals("chacha20-ietf-poly1305", config.method)
        assertEquals("ss-pass", config.password)
        assertEquals("http", config.headerType)
        assertEquals("cdn.example.com", config.host)
    }

    @Test
    fun parsesHysteria2() {
        val yaml = """
            proxies:
              - name: HY2
                type: hysteria2
                server: hy.example.com
                port: 443
                password: hy-pass
                obfs: salamander
                obfs-password: obfs-pass
                sni: hy.example.com
                skip-cert-verify: true
                ports: 443,8443
                up: 30 Mbps
                down: 100 Mbps
        """.trimIndent()

        val result = ClashFmt.parse(yaml)

        assertEquals(1, result.size)
        val config = result[0]
        assertEquals(EConfigType.HYSTERIA2, config.configType)
        assertEquals("hy-pass", config.password)
        assertEquals("salamander", config.obfs)
        assertEquals("obfs-pass", config.obfsPassword)
        assertEquals("443,8443", config.portHopping)
        assertEquals("30 Mbps", config.bandwidthUp)
        assertEquals("100 Mbps", config.bandwidthDown)
        assertEquals(true, config.insecure)
    }

    @Test
    fun parsesWireguard() {
        val yaml = """
            proxies:
              - name: WG
                type: wireguard
                server: wg.example.com
                port: 51820
                ip: 172.16.0.2
                ipv6: fd00::2
                private-key: PRIVKEY
                public-key: PUBKEY
                pre-shared-key: PSK
                reserved: [1, 2, 3]
                mtu: 1280
                udp: true
        """.trimIndent()

        val result = ClashFmt.parse(yaml)

        assertEquals(1, result.size)
        val config = result[0]
        assertEquals(EConfigType.WIREGUARD, config.configType)
        assertEquals("PRIVKEY", config.secretKey)
        assertEquals("PUBKEY", config.publicKey)
        assertEquals("PSK", config.preSharedKey)
        assertEquals("172.16.0.2,fd00::2", config.localAddress)
        assertEquals("1,2,3", config.reserved)
        assertEquals(1280, config.mtu)
    }

    @Test
    fun parsesFlowStyleEntriesAndSkipsTuic() {
        val yaml = """
            proxies:
              - {name: FLOW-SS, type: ss, server: flow.example.com, port: 8388, cipher: aes-256-gcm, password: flow-pass}
              - name: TUIC-NODE
                type: tuic
                server: tuic.example.com
                port: 443
                uuid: uuid-9
                password: tuic-pass
              - name: S5
                type: socks5
                server: socks.example.com
                port: 1080
                username: user
                password: pass
        """.trimIndent()

        val result = ClashFmt.parse(yaml)

        assertEquals(2, result.size)
        assertEquals("FLOW-SS", result[0].remarks)
        assertEquals("aes-256-gcm", result[0].method)
        assertEquals("flow-pass", result[0].password)
        assertEquals(EConfigType.SOCKS, result[1].configType)
        assertEquals("user", result[1].username)
    }

    @Test
    fun parsesSequenceAtSameIndentAsKey() {
        val yaml = """
            proxies:
            - name: FLAT
              type: vless
              server: flat.example.com
              port: 443
              uuid: uuid-flat
        """.trimIndent()

        val result = ClashFmt.parse(yaml)

        assertEquals(1, result.size)
        assertEquals("FLAT", result[0].remarks)
        assertEquals("flat.example.com", result[0].server)
    }

    @Test
    fun ignoresOtherTopLevelSections() {
        val yaml = """
            port: 7890
            mode: rule
            proxies:
              - name: ONLY
                type: vless
                server: only.example.com
                port: 443
                uuid: uuid-only
            proxy-groups:
              - name: PROXY
                type: select
                proxies:
                  - ONLY
            rules:
              - DOMAIN-SUFFIX,google.com,PROXY
              - MATCH,PROXY
        """.trimIndent()

        val result = ClashFmt.parse(yaml)

        assertEquals(1, result.size)
        assertEquals("ONLY", result[0].remarks)
    }

    @Test
    fun returnsEmptyForNonClashDocuments() {
        assertTrue(ClashFmt.parse("").isEmpty())
        assertTrue(ClashFmt.parse("""{"outbounds":[]}""").isEmpty())
        assertTrue(ClashFmt.parse("just some text").isEmpty())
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
