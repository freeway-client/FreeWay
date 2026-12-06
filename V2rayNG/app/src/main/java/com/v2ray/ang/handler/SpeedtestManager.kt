package com.v2ray.ang.handler

import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.IPAPIInfo
import com.v2ray.ang.dto.UrlContentRequest
import com.v2ray.ang.util.HttpUtil
import com.v2ray.ang.util.JsonUtil
import com.v2ray.ang.util.LogUtil
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.Socket
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.Request

object SpeedtestManager {

    data class RemoteEndpointInfo(
        val country: String?,
        val ipAddress: String?,
    )

    /**
     * Measures the time taken to establish a TCP connection to a given URL and port.
     *
     * @param url The URL to connect to.
     * @param port The port to connect to.
     * @return The connection time in milliseconds, or -1 if the connection failed.
     */
    fun socketConnectTime(url: String, port: Int, timeoutMs: Int = 1500): Long {
        var socket: Socket? = null
        val start = System.currentTimeMillis()

        try {
            socket = Socket()
            socket.connect(InetSocketAddress(url, port), timeoutMs)

            return System.currentTimeMillis() - start
        } catch (e: UnknownHostException) {
            LogUtil.e(AppConfig.TAG, "Unknown host: $url", e)
        } catch (e: IOException) {
            LogUtil.e(AppConfig.TAG, "socketConnectTime IOException: ${e.message}")
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "Failed to establish socket connection to $url:$port", e)
        } finally {
            socket?.let { s ->
                try {
                    if (!s.isClosed) {
                        s.close()
                    }
                } catch (closeEx: IOException) {
                }
            }
        }
        return -1
    }

    fun getRemoteIPInfo(): RemoteEndpointInfo? {
        val url = MmkvManager.decodeSettingsString(AppConfig.PREF_IP_API_URL)
            .takeIf { !it.isNullOrBlank() } ?: AppConfig.IP_API_URL

        val proxyUsername = SettingsManager.getSocksUsername()
        val proxyPassword = SettingsManager.getSocksPassword()
        val httpPort = SettingsManager.getHttpPort()
        if (httpPort == 0) return null
        val content = HttpUtil.getUrlContent(
            UrlContentRequest(
                url = url,
                timeout = 5000,
                httpPort = httpPort,
                proxyUsername = proxyUsername,
                proxyPassword = proxyPassword
            )
        ) ?: return null
        val ipInfo = JsonUtil.fromJsonSafe(content, IPAPIInfo::class.java) ?: return null

        val ip = listOf(
            ipInfo.ip,
            ipInfo.clientIp,
            ipInfo.ip_addr,
            ipInfo.query
        ).firstOrNull { !it.isNullOrBlank() }

        val country = listOf(
            ipInfo.country_code,
            ipInfo.country,
            ipInfo.countryCode,
            ipInfo.location?.country_code
        ).firstOrNull { !it.isNullOrBlank() }

        return RemoteEndpointInfo(
            country = country,
            ipAddress = ip,
        )
    }

    /** Result of a download throughput measurement. */
    data class DownloadSpeedResult(
        val bytesRead: Long,
        val durationMs: Long,
        val throughProxy: Boolean,
        val error: String? = null
    ) {
        val mbps: Double
            get() = computeMbps(bytesRead, durationMs)
    }

    /** Pure throughput math, kept separate so it is unit-testable. */
    fun computeMbps(bytes: Long, durationMs: Long): Double {
        if (bytes <= 0 || durationMs <= 0) return 0.0
        return bytes * 8.0 / (durationMs / 1000.0) / 1_000_000.0
    }

    private fun downloadClient(throughProxy: Boolean): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
        if (throughProxy) {
            val httpPort = SettingsManager.getHttpPort()
            if (httpPort != 0) {
                builder.proxy(Proxy(Proxy.Type.HTTP, InetSocketAddress(AppConfig.LOOPBACK, httpPort)))
            }
        } else {
            builder.proxy(Proxy.NO_PROXY)
        }
        return builder.build()
    }

    /**
     * Downloads a test payload and measures the real throughput. When the
     * service is up ([throughProxy] and a local HTTP port exists) the traffic
     * goes through the proxy, otherwise it is a direct download. Blocking;
     * call off the main thread.
     */
    fun measureDownloadSpeed(
        throughProxy: Boolean,
        maxBytes: Long = 5_000_000,
        deadlineMs: Long = 20_000
    ): DownloadSpeedResult {
        val useProxy = throughProxy && SettingsManager.getHttpPort() != 0
        val url = "https://speed.cloudflare.com/__down?bytes=$maxBytes"
        val start = System.currentTimeMillis()
        var read = 0L
        try {
            val request = Request.Builder().url(url).header("User-Agent", "FreeWay").build()
            downloadClient(useProxy).newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return DownloadSpeedResult(0, 0, useProxy, "HTTP ${response.code}")
                }
                val body = response.body ?: return DownloadSpeedResult(0, 0, useProxy, "Empty body")
                val buffer = ByteArray(16 * 1024)
                body.byteStream().use { input ->
                    while (true) {
                        val n = input.read(buffer)
                        if (n <= 0) break
                        read += n
                        if (read >= maxBytes) break
                        if (System.currentTimeMillis() - start >= deadlineMs) break
                    }
                }
            }
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "Download speed test failed: ${e.message}")
            return DownloadSpeedResult(read, System.currentTimeMillis() - start, useProxy, e.message)
        }
        return DownloadSpeedResult(read, System.currentTimeMillis() - start, useProxy)
    }

    /**
     * Resolves [host] through the system DNS. Returns elapsed milliseconds,
     * or -1 on failure. Blocking; call off the main thread.
     */
    fun checkDns(host: String = "www.google.com"): Long {
        val start = System.currentTimeMillis()
        return try {
            InetAddress.getByName(host)
            System.currentTimeMillis() - start
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "DNS check failed for $host: ${e.message}")
            -1
        }
    }

    /**
     * Fetches a generate_204 endpoint, optionally through the local proxy.
     * Returns elapsed milliseconds, or -1 on failure. Blocking; call off
     * the main thread.
     */
    fun checkHttp204(throughProxy: Boolean): Long {
        val useProxy = throughProxy && SettingsManager.getHttpPort() != 0
        val start = System.currentTimeMillis()
        return try {
            val request = Request.Builder()
                .url("https://www.google.com/generate_204")
                .header("User-Agent", "FreeWay")
                .build()
            downloadClient(useProxy).newCall(request).execute().use { response ->
                if (response.code == 204) System.currentTimeMillis() - start else -1
            }
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "HTTP 204 check failed (proxy=$useProxy): ${e.message}")
            -1
        }
    }
}
