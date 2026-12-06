package com.v2ray.ang.fmt

import com.google.gson.JsonObject
import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.enums.NetworkType
import com.v2ray.ang.extension.idnHost
import com.v2ray.ang.util.JsonUtil
import com.v2ray.ang.util.LogUtil
import com.v2ray.ang.util.Utils
import java.net.URI

object ShadowsocksFmt : FmtBase() {
    /**
     * Parses a Shadowsocks URI string into a ProfileItem object.
     *
     * @param str the Shadowsocks URI string to parse
     * @return the parsed ProfileItem object, or null if parsing fails
     */
    fun parse(str: String): ProfileItem? {
        return parseSip002(str) ?: parseLegacy(str)
    }

    /**
     * Parses a SIP002 Shadowsocks URI string into a ProfileItem object.
     *
     * @param str the SIP002 Shadowsocks URI string to parse
     * @return the parsed ProfileItem object, or null if parsing fails
     */
    fun parseSip002(str: String): ProfileItem? {
        val config = ProfileItem.create(EConfigType.SHADOWSOCKS)

        val uri = URI(Utils.fixIllegalUrl(str))
        if (uri.idnHost.isEmpty()) return null
        if (uri.port <= 0) return null
        if (uri.userInfo.isNullOrEmpty()) return null

        config.remarks = Utils.decodeURIComponent(uri.fragment.orEmpty()).let { it.ifEmpty { "none" } }
        config.server = uri.idnHost
        config.serverPort = uri.port.toString()

        val result = if (uri.userInfo.contains(":")) {
            uri.userInfo.split(":", limit = 2)
        } else {
            Utils.decode(uri.userInfo).split(":", limit = 2)
        }
        if (result.count() == 2) {
            config.method = result.first()
            config.password = result.last()
        }

        if (!uri.rawQuery.isNullOrEmpty()) {
            val queryParam = getQueryParam(uri)
            if (queryParam["plugin"]?.contains("obfs=http") == true) {
                val queryPairs = HashMap<String, String>()
                for (pair in queryParam["plugin"]?.split(";") ?: listOf()) {
                    val idx = pair.split("=")
                    if (idx.count() == 2) {
                        queryPairs.put(idx.first(), idx.last())
                    }
                }
                config.network = NetworkType.TCP.type
                config.headerType = "http"
                config.host = queryPairs["obfs-host"]
                config.path = queryPairs["path"]
            }
        }

        return config
    }

    /**
     * Parses a legacy Shadowsocks URI string into a ProfileItem object.
     *
     * @param str the legacy Shadowsocks URI string to parse
     * @return the parsed ProfileItem object, or null if parsing fails
     */
    fun parseLegacy(str: String): ProfileItem? {
        val config = ProfileItem.create(EConfigType.SHADOWSOCKS)
        var result = str.replace(EConfigType.SHADOWSOCKS.protocolScheme, "")
        val indexSplit = result.indexOf("#")
        if (indexSplit > 0) {
            try {
                config.remarks =
                    Utils.decodeURIComponent(result.substring(indexSplit + 1, result.length))
            } catch (e: Exception) {
                LogUtil.e(AppConfig.TAG, "Failed to decode remarks in SS legacy URL", e)
            }

            result = result.substring(0, indexSplit)
        }

        //part decode
        val indexS = result.indexOf("@")
        result = if (indexS > 0) {
            Utils.decode(result.substring(0, indexS)) + result.substring(
                indexS,
                result.length
            )
        } else {
            Utils.decode(result)
        }

        val legacyPattern = "^(.+?):(.*)@(.+?):(\\d+?)/?$".toRegex()
        val match = legacyPattern.matchEntire(result) ?: return null

        config.server = match.groupValues[3].removeSurrounding("[", "]")
        config.serverPort = match.groupValues[4]
        config.password = match.groupValues[2]
        config.method = match.groupValues[1].lowercase()

        return config
    }

    /**
     * Parses a SIP008 JSON document into ProfileItem objects.
     *
     * SIP008 is the Shadowsocks subscription format: a JSON object with a
     * "servers" array whose entries carry server, server_port, password,
     * method and optional plugin / plugin_opts fields.
     *
     * @param str the SIP008 JSON string to parse
     * @return the parsed ProfileItem objects; entries that fail to parse are skipped
     */
    fun parseSip008(str: String): List<ProfileItem> {
        val root = JsonUtil.parseString(str) ?: return emptyList()
        val servers = root.get("servers")?.takeIf { it.isJsonArray }?.asJsonArray
            ?: return emptyList()

        val configs = mutableListOf<ProfileItem>()
        for (entry in servers) {
            if (!entry.isJsonObject) continue
            parseSip008Server(entry.asJsonObject)?.let { configs.add(it) }
        }
        return configs
    }

    private fun parseSip008Server(server: JsonObject): ProfileItem? {
        val host = server.get("server")?.takeIf { it.isJsonPrimitive }?.asString
            ?.takeIf { it.isNotEmpty() } ?: return null
        val port = server.get("server_port")?.takeIf { it.isJsonPrimitive }?.asString
            ?.takeIf { it.isNotEmpty() } ?: return null
        val method = server.get("method")?.takeIf { it.isJsonPrimitive }?.asString
            ?.takeIf { it.isNotEmpty() } ?: return null

        val config = ProfileItem.create(EConfigType.SHADOWSOCKS)
        config.remarks = server.get("remarks")?.takeIf { it.isJsonPrimitive }?.asString
            ?.takeIf { it.isNotEmpty() } ?: host
        config.server = host
        config.serverPort = port
        config.method = method
        config.password = server.get("password")?.takeIf { it.isJsonPrimitive }?.asString

        val plugin = server.get("plugin")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
        val pluginOpts = server.get("plugin_opts")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
        if (plugin.isNotEmpty()) {
            applyPlugin(config, plugin, pluginOpts)
        }

        return config
    }

    /**
     * Applies a Shadowsocks plugin (obfs-local / v2ray-plugin) described by a
     * plugin name and its ";" separated options string, as used by both
     * SIP002 plugin URIs and SIP008 plugin / plugin_opts fields.
     */
    internal fun applyPlugin(config: ProfileItem, plugin: String, pluginOpts: String) {
        val opts = HashMap<String, String>()
        var obfsMode: String? = null
        for (pair in pluginOpts.split(";")) {
            val idx = pair.split("=", limit = 2)
            if (idx.count() == 2) {
                opts[idx.first().trim()] = idx.last().trim()
            } else if (pair.isNotBlank()) {
                obfsMode = pair.trim()
            }
        }

        when {
            plugin.contains("obfs") -> {
                if ((opts["obfs"] ?: obfsMode) == "http") {
                    config.network = NetworkType.TCP.type
                    config.headerType = "http"
                    config.host = opts["obfs-host"]
                    config.path = opts["path"]
                }
            }

            plugin.contains("v2ray-plugin") -> {
                config.network = NetworkType.WS.type
                config.host = opts["host"]
                config.path = opts["path"] ?: "/"
                if (opts.containsKey("tls") || obfsMode == "tls") {
                    config.security = AppConfig.TLS
                }
            }
        }
    }

    /**
     * Converts a ProfileItem object to a URI string.
     *
     * @param config the ProfileItem object to convert
     * @return the converted URI string
     */
    fun toUri(config: ProfileItem): String {
        val pw = "${config.method}:${config.password}"

        return toUri(config, Utils.encode(pw, true), null)
    }
}