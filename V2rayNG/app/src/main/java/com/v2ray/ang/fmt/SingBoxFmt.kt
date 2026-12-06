package com.v2ray.ang.fmt

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.enums.NetworkType
import com.v2ray.ang.util.JsonUtil

/**
 * Parses sing-box configuration JSON ("outbounds" array) into ProfileItems.
 *
 * sing-box outbounds are discriminated by a "type" field (unlike Xray
 * outbounds, which use "protocol"). Group types (selector, urltest) and
 * non-proxy types (direct, block, dns) carry no server and are skipped.
 */
object SingBoxFmt : FmtBase() {

    /**
     * Parses a sing-box JSON document into ProfileItem objects.
     *
     * @param str the sing-box JSON string to parse
     * @return the parsed ProfileItem objects; unsupported or invalid entries are skipped
     */
    fun parse(str: String): List<ProfileItem> {
        val root = JsonUtil.parseString(str) ?: return emptyList()
        val outbounds = root.get("outbounds")?.takeIf { it.isJsonArray }?.asJsonArray
            ?: return emptyList()

        val configs = mutableListOf<ProfileItem>()
        for (entry in outbounds) {
            if (!entry.isJsonObject) continue
            parseOutbound(entry.asJsonObject)?.let { configs.add(it) }
        }
        return configs
    }

    private fun parseOutbound(outbound: JsonObject): ProfileItem? {
        return when (outbound.str("type")?.lowercase()) {
            "vless" -> parseVless(outbound)
            "vmess" -> parseVmess(outbound)
            "trojan" -> parseTrojan(outbound)
            "shadowsocks" -> parseShadowsocks(outbound)
            "hysteria2" -> parseHysteria2(outbound)
            "wireguard" -> parseWireguard(outbound)
            "socks" -> parseSocks(outbound)
            "http" -> parseHttp(outbound)
            else -> null
        }
    }

    private fun baseProfile(outbound: JsonObject, type: EConfigType): ProfileItem {
        val config = ProfileItem.create(type)
        config.remarks = outbound.str("tag")?.takeIf { it.isNotEmpty() }
            ?: outbound.str("server") ?: type.name
        config.server = outbound.str("server")
        config.serverPort = outbound.portString("server_port")
        return config
    }

    private fun parseVless(outbound: JsonObject): ProfileItem? {
        if (outbound.str("server").isNullOrEmpty()) return null
        val config = baseProfile(outbound, EConfigType.VLESS)
        config.password = outbound.str("uuid")
        config.flow = outbound.str("flow")
        config.method = "none"
        applyTransport(config, outbound.obj("transport"))
        applyTls(config, outbound.obj("tls"))
        return config
    }

    private fun parseVmess(outbound: JsonObject): ProfileItem? {
        if (outbound.str("server").isNullOrEmpty()) return null
        val config = baseProfile(outbound, EConfigType.VMESS)
        config.password = outbound.str("uuid")
        config.method = outbound.str("security") ?: AppConfig.DEFAULT_SECURITY
        config.network = NetworkType.TCP.type
        applyTransport(config, outbound.obj("transport"))
        applyTls(config, outbound.obj("tls"))
        return config
    }

    private fun parseTrojan(outbound: JsonObject): ProfileItem? {
        if (outbound.str("server").isNullOrEmpty()) return null
        val config = baseProfile(outbound, EConfigType.TROJAN)
        config.password = outbound.str("password")
        config.security = AppConfig.TLS
        applyTransport(config, outbound.obj("transport"))
        applyTls(config, outbound.obj("tls"))
        if (config.security == null) config.security = AppConfig.TLS
        return config
    }

    private fun parseShadowsocks(outbound: JsonObject): ProfileItem? {
        if (outbound.str("server").isNullOrEmpty()) return null
        val config = baseProfile(outbound, EConfigType.SHADOWSOCKS)
        config.method = outbound.str("method")
        config.password = outbound.str("password")
        val plugin = outbound.str("plugin").orEmpty()
        if (plugin.isNotEmpty()) {
            ShadowsocksFmt.applyPlugin(config, plugin, outbound.str("plugin_opts").orEmpty())
        }
        return config
    }

    private fun parseHysteria2(outbound: JsonObject): ProfileItem? {
        if (outbound.str("server").isNullOrEmpty()) return null
        val config = baseProfile(outbound, EConfigType.HYSTERIA2)
        config.password = outbound.str("password")
        config.network = NetworkType.HYSTERIA.type
        config.security = AppConfig.TLS
        outbound.obj("obfs")?.let { obfs ->
            val obfsType = obfs.str("type")
            if (!obfsType.isNullOrEmpty() && !obfsType.equals("none", ignoreCase = true)) {
                config.obfs = obfsType
                config.obfsPassword = obfs.str("password")
                config.minPacketSize = obfs.portString("min_packet_size")
                config.maxPacketSize = obfs.portString("max_packet_size")
            }
        }
        outbound.intValue("up_mbps")?.let { config.bandwidthUp = it.toString() }
        outbound.intValue("down_mbps")?.let { config.bandwidthDown = it.toString() }
        applyTls(config, outbound.obj("tls"))
        if (config.security == null) config.security = AppConfig.TLS
        return config
    }

    private fun parseWireguard(outbound: JsonObject): ProfileItem? {
        val config = ProfileItem.create(EConfigType.WIREGUARD)
        config.secretKey = outbound.str("private_key")
        val addresses = outbound.get("local_address")
        config.localAddress = when {
            addresses != null && addresses.isJsonArray ->
                addresses.asJsonArray.joinToString(",") { it.asString }
            addresses != null && addresses.isJsonPrimitive -> addresses.asString
            else -> ""
        }
        config.mtu = outbound.intValue("mtu")
        val peer = outbound.get("peers")?.takeIf { it.isJsonArray }?.asJsonArray
            ?.firstOrNull { it.isJsonObject }?.asJsonObject
        config.server = outbound.str("server") ?: peer?.str("address") ?: peer?.str("server")
        config.serverPort = outbound.portString("server_port")
            ?: peer?.portString("port") ?: peer?.portString("server_port")
        config.publicKey = peer?.str("public_key")
        config.preSharedKey = peer?.str("pre_shared_key")
        val reserved = peer?.get("reserved")?.takeIf { it.isJsonArray }?.asJsonArray
        config.reserved = reserved?.joinToString(",") { it.asInt.toString() } ?: "0,0,0"
        config.remarks = outbound.str("tag")?.takeIf { it.isNotEmpty() }
            ?: config.server ?: EConfigType.WIREGUARD.name
        if (config.secretKey.isNullOrEmpty() || config.server.isNullOrEmpty()) return null
        return config
    }

    private fun parseSocks(outbound: JsonObject): ProfileItem? {
        if (outbound.str("server").isNullOrEmpty()) return null
        val config = baseProfile(outbound, EConfigType.SOCKS)
        config.username = outbound.str("username")
        config.password = outbound.str("password")
        return config
    }

    private fun parseHttp(outbound: JsonObject): ProfileItem? {
        if (outbound.str("server").isNullOrEmpty()) return null
        val config = baseProfile(outbound, EConfigType.HTTP)
        config.username = outbound.str("username")
        config.password = outbound.str("password")
        applyTls(config, outbound.obj("tls"))
        return config
    }

    /**
     * Maps a sing-box "tls" object onto the profile: REALITY wins over plain
     * TLS, utls fingerprint and ALPN are carried over.
     */
    private fun applyTls(config: ProfileItem, tls: JsonObject?) {
        if (tls == null) return
        val reality = tls.obj("reality")
        if (reality != null && reality.boolValue("enabled") == true) {
            config.security = AppConfig.REALITY
            config.publicKey = reality.str("public_key")
            config.shortId = reality.str("short_id")
        } else if (tls.boolValue("enabled") == true) {
            config.security = AppConfig.TLS
        }
        config.sni = tls.str("server_name") ?: config.sni
        tls.boolValue("insecure")?.let { config.insecure = it }
        tls.strList("alpn")?.let { config.alpn = it.joinToString(",") }
        config.fingerPrint = tls.obj("utls")?.str("fingerprint") ?: config.fingerPrint
    }

    /**
     * Maps a sing-box "transport" object (ws / http / httpupgrade / grpc)
     * onto the profile's network fields.
     */
    private fun applyTransport(config: ProfileItem, transport: JsonObject?) {
        if (transport == null) return
        when (transport.str("type")?.lowercase()) {
            "ws" -> {
                config.network = NetworkType.WS.type
                config.path = transport.str("path") ?: "/"
                config.host = transport.obj("headers")?.str("Host")
                    ?: transport.obj("headers")?.str("host")
            }

            "http" -> {
                config.network = NetworkType.HTTP.type
                config.host = transport.strList("host")?.firstOrNull()
                config.path = transport.str("path")
            }

            "httpupgrade" -> {
                config.network = NetworkType.HTTP_UPGRADE.type
                config.host = transport.str("host")
                config.path = transport.str("path")
            }

            "grpc" -> {
                config.network = NetworkType.GRPC.type
                config.serviceName = transport.str("service_name")
            }

            else -> config.network = NetworkType.TCP.type
        }
    }

    private fun JsonObject.str(key: String): String? {
        val element = get(key) ?: return null
        return if (element.isJsonPrimitive) element.asString else null
    }

    private fun JsonObject.obj(key: String): JsonObject? {
        val element = get(key) ?: return null
        return if (element.isJsonObject) element.asJsonObject else null
    }

    private fun JsonObject.boolValue(key: String): Boolean? {
        val element = get(key) ?: return null
        return if (element.isJsonPrimitive && element.asJsonPrimitive.isBoolean) {
            element.asBoolean
        } else {
            null
        }
    }

    private fun JsonObject.intValue(key: String): Int? {
        val element = get(key) ?: return null
        return if (element.isJsonPrimitive && element.asJsonPrimitive.isNumber) {
            element.asInt
        } else {
            null
        }
    }

    private fun JsonObject.portString(key: String): String? {
        val element = get(key) ?: return null
        return if (element.isJsonPrimitive) element.asString else null
    }

    private fun JsonObject.strList(key: String): List<String>? {
        val element: JsonElement = get(key) ?: return null
        return when {
            element.isJsonArray -> element.asJsonArray.mapNotNull {
                if (it.isJsonPrimitive) it.asString else null
            }
            element.isJsonPrimitive -> listOf(element.asString)
            else -> null
        }
    }
}
