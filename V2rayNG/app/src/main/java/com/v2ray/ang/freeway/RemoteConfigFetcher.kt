package com.v2ray.ang.freeway

import com.v2ray.ang.AppConfig
import com.v2ray.ang.util.LogUtil
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Fetches the FreeWay remote config. Source priority:
 *  1. GitHub via jsDelivr CDN
 *  2. GitHub raw
 *  3. Public Telegram channel web preview (t.me/s/<channel>)
 *  4. Built-in all-off default ([RemoteConfig.EMPTY])
 *
 * Every failure is silent by design: an unreachable or malformed source just
 * moves on to the next one, and the app is never blocked or broken by it.
 */
object RemoteConfigFetcher {

    const val CONFIG_URL_PRIMARY =
        "https://cdn.jsdelivr.net/gh/freeway-client/freeway-config@main/config.json"
    const val CONFIG_URL_FALLBACK =
        "https://raw.githubusercontent.com/freeway-client/freeway-config/main/config.json"
    const val TELEGRAM_CHANNEL = "freewaycfg"
    const val TELEGRAM_PREVIEW_URL = "https://t.me/s/$TELEGRAM_CHANNEL"

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .writeTimeout(5, TimeUnit.SECONDS)
        .build()

    /** Blocking fetch; call off the main thread. Never throws. */
    fun fetch(): RemoteConfig {
        fetchText(CONFIG_URL_PRIMARY)?.let { body ->
            RemoteConfigParser.parse(body)?.let { return it }
        }
        fetchText(CONFIG_URL_FALLBACK)?.let { body ->
            RemoteConfigParser.parse(body)?.let { return it }
        }
        fetchText(TELEGRAM_PREVIEW_URL)?.let { html ->
            RemoteConfigParser.extractFromTelegramHtml(html)?.let { return it }
        }
        return RemoteConfig.EMPTY
    }

    private fun fetchText(url: String): String? {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "FreeWay")
                .build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) response.body?.string() else null
            }
        } catch (e: Exception) {
            LogUtil.d(AppConfig.TAG, "FreeWay remote config fetch failed for $url: ${e.message}")
            null
        }
    }
}
