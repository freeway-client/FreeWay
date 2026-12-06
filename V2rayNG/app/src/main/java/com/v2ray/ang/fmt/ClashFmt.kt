package com.v2ray.ang.fmt

import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.enums.NetworkType
import com.v2ray.ang.util.LogUtil

/**
 * Parses Clash / Mihomo YAML configuration ("proxies" list) into
 * ProfileItems.
 *
 * The project has no YAML library, so documents are read with the small
 * built-in subset parser below. It covers the block mappings, block
 * sequences and flow values Clash proxy entries use in practice.
 *
 * TUIC entries are skipped: EConfigType has no TUIC value because the
 * bundled Xray core cannot run TUIC outbounds.
 */
object ClashFmt : FmtBase() {

    /**
     * Checks whether a document looks like a Clash configuration.
     *
     * @param str the document to check
     * @return true when a top-level "proxies:" key is present and the
     * document is not JSON
     */
    fun looksLikeClash(str: String): Boolean {
        val trimmed = str.trimStart()
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) return false
        return str.lineSequence().any { it.trimStart().startsWith("proxies:") }
    }

    /**
     * Parses a Clash YAML document into ProfileItem objects.
     *
     * @param str the Clash YAML string to parse
     * @return the parsed ProfileItem objects; unsupported or invalid entries are skipped
     */
    fun parse(str: String): List<ProfileItem> {
        val root = MiniYaml.parse(str) as? Map<*, *> ?: return emptyList()
        val proxies = root["proxies"] as? List<*> ?: return emptyList()

        val configs = mutableListOf<ProfileItem>()
        for (entry in proxies) {
            val proxy = entry as? Map<*, *> ?: continue
            toProfile(proxy)?.let { configs.add(it) }
        }
        return configs
    }

    private fun toProfile(proxy: Map<*, *>): ProfileItem? {
        val server = proxy.s("server")?.takeIf { it.isNotEmpty() } ?: return null
        val port = proxy.s("port")?.takeIf { it.isNotEmpty() } ?: return null
        return when (proxy.s("type")?.lowercase()) {
            "vless" -> parseVless(proxy, server, port)
            "vmess" -> parseVmess(proxy, server, port)
            "trojan" -> parseTrojan(proxy, server, port)
            "ss" -> parseShadowsocks(proxy, server, port)
            "hysteria2" -> parseHysteria2(proxy, server, port)
            "wireguard" -> parseWireguard(proxy)
            "socks5" -> parseSocks(proxy, server, port)
            "http" -> parseHttp(proxy, server, port)
            "tuic" -> {
                LogUtil.w(AppConfig.TAG, "Clash import: TUIC is not supported by the Xray core, skipped")
                null
            }

            else -> null
        }
    }

    private fun baseProfile(proxy: Map<*, *>, type: EConfigType, server: String, port: String): ProfileItem {
        val config = ProfileItem.create(type)
        config.remarks = proxy.s("name")?.takeIf { it.isNotEmpty() } ?: server
        config.server = server
        config.serverPort = port
        return config
    }

    private fun parseVless(proxy: Map<*, *>, server: String, port: String): ProfileItem {
        val config = baseProfile(proxy, EConfigType.VLESS, server, port)
        config.password = proxy.s("uuid")
        config.flow = proxy.s("flow")
        config.method = "none"
        applyCommonTls(proxy, config)
        applyTransport(proxy, config)
        return config
    }

    private fun parseVmess(proxy: Map<*, *>, server: String, port: String): ProfileItem {
        val config = baseProfile(proxy, EConfigType.VMESS, server, port)
        config.password = proxy.s("uuid")
        config.method = proxy.s("cipher") ?: AppConfig.DEFAULT_SECURITY
        config.network = NetworkType.TCP.type
        applyCommonTls(proxy, config)
        applyTransport(proxy, config)
        return config
    }

    private fun parseTrojan(proxy: Map<*, *>, server: String, port: String): ProfileItem {
        val config = baseProfile(proxy, EConfigType.TROJAN, server, port)
        config.password = proxy.s("password")
        config.security = AppConfig.TLS
        config.sni = proxy.s("sni")
        config.insecure = proxy.b("skip-cert-verify")
        config.fingerPrint = proxy.s("client-fingerprint")
        proxy.list("alpn")?.let { config.alpn = it.joinToString(",") }
        applyTransport(proxy, config)
        return config
    }

    private fun parseShadowsocks(proxy: Map<*, *>, server: String, port: String): ProfileItem {
        val config = baseProfile(proxy, EConfigType.SHADOWSOCKS, server, port)
        config.method = proxy.s("cipher")
        config.password = proxy.s("password")
        val opts = proxy.sub("plugin-opts")
        when (proxy.s("plugin")?.lowercase()) {
            "obfs" -> {
                if (opts?.s("mode") == "http") {
                    config.network = NetworkType.TCP.type
                    config.headerType = "http"
                    config.host = opts.s("host")
                }
            }

            "v2ray-plugin" -> {
                config.network = NetworkType.WS.type
                config.host = opts?.s("host")
                config.path = opts?.s("path") ?: "/"
                if (opts?.b("tls") == true) {
                    config.security = AppConfig.TLS
                }
            }
        }
        return config
    }

    private fun parseHysteria2(proxy: Map<*, *>, server: String, port: String): ProfileItem {
        val config = baseProfile(proxy, EConfigType.HYSTERIA2, server, port)
        config.password = proxy.s("password")
        config.network = NetworkType.HYSTERIA.type
        config.security = AppConfig.TLS
        config.sni = proxy.s("sni")
        config.insecure = proxy.b("skip-cert-verify")
        config.pinnedCA256 = proxy.s("fingerprint")
        proxy.list("alpn")?.let { config.alpn = it.joinToString(",") }
        val obfs = proxy.s("obfs")
        if (!obfs.isNullOrEmpty() && !obfs.equals("none", ignoreCase = true)) {
            config.obfs = obfs
            config.obfsPassword = proxy.s("obfs-password")
        }
        config.portHopping = proxy.s("ports")
        config.bandwidthUp = proxy.s("up")
        config.bandwidthDown = proxy.s("down")
        return config
    }

    private fun parseWireguard(proxy: Map<*, *>): ProfileItem? {
        val server = proxy.s("server")?.takeIf { it.isNotEmpty() } ?: return null
        val port = proxy.s("port")?.takeIf { it.isNotEmpty() } ?: return null
        val config = baseProfile(proxy, EConfigType.WIREGUARD, server, port)
        config.secretKey = proxy.s("private-key")
        config.publicKey = proxy.s("public-key")
        config.preSharedKey = proxy.s("pre-shared-key")
        val addresses = listOfNotNull(proxy.s("ip"), proxy.s("ipv6"))
        config.localAddress = addresses.joinToString(",")
        config.mtu = proxy.s("mtu")?.toIntOrNull()
        proxy.list("reserved")?.let { config.reserved = it.joinToString(",") }
        if (config.secretKey.isNullOrEmpty()) return null
        return config
    }

    private fun parseSocks(proxy: Map<*, *>, server: String, port: String): ProfileItem {
        val config = baseProfile(proxy, EConfigType.SOCKS, server, port)
        config.username = proxy.s("username")
        config.password = proxy.s("password")
        return config
    }

    private fun parseHttp(proxy: Map<*, *>, server: String, port: String): ProfileItem {
        val config = baseProfile(proxy, EConfigType.HTTP, server, port)
        config.username = proxy.s("username")
        config.password = proxy.s("password")
        if (proxy.b("tls")) {
            config.security = AppConfig.TLS
            config.sni = proxy.s("sni")
            config.insecure = proxy.b("skip-cert-verify")
        }
        return config
    }

    /**
     * Maps the TLS / REALITY fields shared by Clash vless and vmess
     * entries ("tls", "reality-opts", "servername", "client-fingerprint").
     */
    private fun applyCommonTls(proxy: Map<*, *>, config: ProfileItem) {
        val realityOpts = proxy.sub("reality-opts")
        if (realityOpts != null) {
            config.security = AppConfig.REALITY
            config.publicKey = realityOpts.s("public-key")
            config.shortId = realityOpts.s("short-id")
        } else if (proxy.b("tls")) {
            config.security = AppConfig.TLS
        }
        config.sni = proxy.s("servername") ?: proxy.s("sni")
        config.fingerPrint = proxy.s("client-fingerprint")
        config.insecure = proxy.b("skip-cert-verify")
        proxy.list("alpn")?.let { config.alpn = it.joinToString(",") }
    }

    /**
     * Maps the Clash transport selection ("network" plus the matching
     * "*-opts" block) onto the profile's network fields.
     */
    private fun applyTransport(proxy: Map<*, *>, config: ProfileItem) {
        when (proxy.s("network")?.lowercase()) {
            "ws" -> {
                config.network = NetworkType.WS.type
                val opts = proxy.sub("ws-opts")
                config.path = opts?.s("path") ?: "/"
                config.host = opts?.sub("headers")?.s("Host") ?: opts?.sub("headers")?.s("host")
            }

            "grpc" -> {
                config.network = NetworkType.GRPC.type
                config.serviceName = proxy.sub("grpc-opts")?.s("grpc-service-name")
            }

            "h2" -> {
                config.network = NetworkType.H2.type
                val opts = proxy.sub("h2-opts")
                config.host = opts?.list("host")?.firstOrNull()?.toString() ?: opts?.s("host")
                config.path = opts?.s("path")
            }

            "http" -> {
                config.network = NetworkType.HTTP.type
                val opts = proxy.sub("http-opts")
                config.host = opts?.list("host")?.firstOrNull()?.toString() ?: opts?.s("host")
                config.path = opts?.list("path")?.firstOrNull()?.toString() ?: opts?.s("path")
            }

            "xhttp" -> {
                config.network = NetworkType.XHTTP.type
                val opts = proxy.sub("xhttp-opts")
                config.host = opts?.s("host")
                config.path = opts?.s("path")
                config.xhttpMode = opts?.s("mode")
            }

            "httpupgrade" -> {
                config.network = NetworkType.HTTP_UPGRADE.type
                val opts = proxy.sub("ws-opts")
                config.host = opts?.s("host")
                config.path = opts?.s("path")
            }

            else -> config.network = NetworkType.TCP.type
        }
    }

    private fun Map<*, *>.s(key: String): String? {
        return when (val value = this[key]) {
            is String -> value
            is Number, is Boolean -> value.toString()
            else -> null
        }
    }

    private fun Map<*, *>.b(key: String): Boolean = this[key] as? Boolean ?: false

    private fun Map<*, *>.sub(key: String): Map<*, *>? = this[key] as? Map<*, *>

    private fun Map<*, *>.list(key: String): List<*>? = this[key] as? List<*>
}

/**
 * Minimal YAML reader for the subset Clash configurations use: block
 * mappings, block sequences (including the compact form where a sequence
 * sits at the same indent as its key) and flow values (quoted or plain
 * scalars, flow sequences and flow mappings). Block scalars and anchors
 * are not supported.
 */
private object MiniYaml {

    private data class Line(val indent: Int, val text: String)

    private class Cursor(val lines: MutableList<Line>) {
        var pos: Int = 0
    }

    fun parse(text: String): Any? {
        val lines = mutableListOf<Line>()
        for (raw in text.replace("\t", "  ").lines()) {
            val content = stripComment(raw)
            if (content.isBlank()) continue
            val indent = content.takeWhile { it == ' ' }.length
            lines.add(Line(indent, content.trim()))
        }
        if (lines.isEmpty()) return null
        val cursor = Cursor(lines)
        return parseBlock(cursor, lines.first().indent)
    }

    private fun parseBlock(cursor: Cursor, indent: Int): Any? {
        val line = cursor.lines.getOrNull(cursor.pos) ?: return null
        return when {
            line.text == "-" || line.text.startsWith("- ") -> parseSequence(cursor, indent)
            findKeyColon(line.text) != null -> parseMapping(cursor, indent)
            else -> {
                cursor.pos++
                parseFlow(line.text)
            }
        }
    }

    private fun parseMapping(cursor: Cursor, indent: Int): Map<String, Any?> {
        val map = LinkedHashMap<String, Any?>()
        while (cursor.pos < cursor.lines.size) {
            val line = cursor.lines[cursor.pos]
            if (line.indent != indent) break
            if (line.text == "-" || line.text.startsWith("- ")) break
            val colon = findKeyColon(line.text) ?: break
            val key = parseFlow(line.text.substring(0, colon).trim()).toString()
            val rest = line.text.substring(colon + 1).trim()
            cursor.pos++
            map[key] = when {
                rest.isNotEmpty() -> parseFlow(rest)
                cursor.pos < cursor.lines.size && cursor.lines[cursor.pos].indent > indent ->
                    parseBlock(cursor, cursor.lines[cursor.pos].indent)

                cursor.pos < cursor.lines.size && cursor.lines[cursor.pos].indent == indent &&
                    (cursor.lines[cursor.pos].text == "-" ||
                        cursor.lines[cursor.pos].text.startsWith("- ")) ->
                    parseSequence(cursor, indent)

                else -> null
            }
        }
        return map
    }

    private fun parseSequence(cursor: Cursor, indent: Int): List<Any?> {
        val list = mutableListOf<Any?>()
        while (cursor.pos < cursor.lines.size) {
            val line = cursor.lines[cursor.pos]
            if (line.indent != indent) break
            if (line.text != "-" && !line.text.startsWith("- ")) break
            val itemText = if (line.text == "-") "" else line.text.substring(2).trim()
            when {
                itemText.isEmpty() -> {
                    cursor.pos++
                    list.add(
                        if (cursor.pos < cursor.lines.size &&
                            cursor.lines[cursor.pos].indent > indent
                        ) {
                            parseBlock(cursor, cursor.lines[cursor.pos].indent)
                        } else {
                            null
                        }
                    )
                }

                !itemText.startsWith("[") && !itemText.startsWith("{") &&
                    findKeyColon(itemText) != null -> {
                    // "- key: value" opens a mapping whose keys live two
                    // columns right of the dash; rewrite the line in place.
                    cursor.lines[cursor.pos] = Line(indent + 2, itemText)
                    list.add(parseMapping(cursor, indent + 2))
                }

                else -> {
                    cursor.pos++
                    list.add(parseFlow(itemText))
                }
            }
        }
        return list
    }

    /**
     * Finds the index of the colon that separates a mapping key from its
     * value (a colon followed by a space or the end of the text), ignoring
     * colons inside quotes and flow collections. Returns null when the text
     * is not a mapping entry.
     */
    private fun findKeyColon(text: String): Int? {
        var depth = 0
        var quote: Char? = null
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            when {
                quote == '"' -> {
                    if (ch == '\\') i++
                    else if (ch == '"') quote = null
                }

                quote == '\'' -> {
                    if (ch == '\'' && text.getOrNull(i + 1) == '\'') i++
                    else if (ch == '\'') quote = null
                }

                ch == '"' || ch == '\'' -> quote = ch
                ch == '[' || ch == '{' -> depth++
                ch == ']' || ch == '}' -> depth--
                ch == ':' && depth == 0 &&
                    (i == text.lastIndex || text[i + 1] == ' ') -> return i
            }
            i++
        }
        return null
    }

    /** Parses a flow value: flow collection, quoted scalar or plain scalar. */
    private fun parseFlow(text: String): Any? {
        val value = text.trim()
        if (value.isEmpty()) return null
        return when (value.first()) {
            '[' -> splitTopLevel(value.drop(1).dropLastWhile { it != ']' }.dropLast(1))
                .map { parseFlow(it) }

            '{' -> {
                val map = LinkedHashMap<String, Any?>()
                for (part in splitTopLevel(value.drop(1).dropLastWhile { it != '}' }.dropLast(1))) {
                    val colon = findKeyColon(part.trim()) ?: continue
                    val key = parseFlow(part.trim().substring(0, colon).trim()).toString()
                    map[key] = parseFlow(part.trim().substring(colon + 1).trim())
                }
                map
            }

            '"', '\'' -> parseQuotedScalar(value)
            else -> parsePlainScalar(value)
        }
    }

    /** Parses a quoted scalar, resolving escapes in double-quoted strings. */
    private fun parseQuotedScalar(value: String): String {
        if (value.length < 2) return value
        if (value.first() == '\'') {
            return value.drop(1).dropLastWhile { it != '\'' }.dropLast(1)
                .replace("''", "'")
        }
        val body = value.drop(1).dropLastWhile { it != '"' }.dropLast(1)
        val out = StringBuilder()
        var i = 0
        while (i < body.length) {
            val ch = body[i]
            if (ch == '\\' && i + 1 < body.length) {
                when (val esc = body[i + 1]) {
                    'n' -> out.append('\n')
                    't' -> out.append('\t')
                    'r' -> out.append('\r')
                    'u' -> {
                        val hex = body.substring(i + 2, minOf(i + 6, body.length))
                        hex.toIntOrNull(16)?.let { out.append(it.toChar()) }
                        i += 2 + hex.length
                        continue
                    }

                    else -> out.append(esc)
                }
                i += 2
            } else {
                out.append(ch)
                i++
            }
        }
        return out.toString()
    }

    /** Splits a flow collection body on top-level commas. */
    private fun splitTopLevel(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        val parts = mutableListOf<String>()
        var depth = 0
        var quote: Char? = null
        var start = 0
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            when {
                quote == '"' -> {
                    if (ch == '\\') i++
                    else if (ch == '"') quote = null
                }

                quote == '\'' -> {
                    if (ch == '\'' && text.getOrNull(i + 1) == '\'') i++
                    else if (ch == '\'') quote = null
                }

                ch == '"' || ch == '\'' -> quote = ch
                ch == '[' || ch == '{' -> depth++
                ch == ']' || ch == '}' -> depth--
                ch == ',' && depth == 0 -> {
                    parts.add(text.substring(start, i).trim())
                    start = i + 1
                }
            }
            i++
        }
        parts.add(text.substring(start).trim())
        return parts.filter { it.isNotEmpty() }
    }

    private fun parsePlainScalar(value: String): Any? {
        return when (value) {
            "null", "Null", "NULL", "~" -> null
            "true", "True", "TRUE" -> true
            "false", "False", "FALSE" -> false
            else -> value.toLongOrNull()
                ?: value.toDoubleOrNull()?.takeIf {
                    value.contains('.') || value.contains('e') || value.contains('E')
                }
                ?: value
        }
    }

    /** Removes a trailing " #..." comment that sits outside any quotes. */
    private fun stripComment(line: String): String {
        var quote: Char? = null
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                quote == '"' -> {
                    if (ch == '\\') i++
                    else if (ch == '"') quote = null
                }

                quote == '\'' -> {
                    if (ch == '\'' && line.getOrNull(i + 1) == '\'') i++
                    else if (ch == '\'') quote = null
                }

                ch == '"' || ch == '\'' -> quote = ch
                ch == '#' && (i == 0 || line[i - 1] == ' ' || line[i - 1] == '\t') ->
                    return line.substring(0, i)
            }
            i++
        }
        return line
    }
}
