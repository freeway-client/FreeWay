package com.v2ray.ang.freeway

/**
 * FreeWay remote configuration.
 *
 * The config lives ONLY on public, third-party hosting (a GitHub repo and a
 * public Telegram channel) so it can be edited without shipping an app update
 * and without any project-operated server. Every switch defaults to off:
 * when no source is reachable, or a field is missing, the app behaves exactly
 * like a plain client and shows nothing extra.
 */
data class RemoteConfig(
    val promoEnabled: Boolean = false,
    val promoTitle: String = "",
    val promoText: String = "",
    val promoUrl: String = "",
    val announcementEnabled: Boolean = false,
    val announcementId: String = "",
    val announcementTitle: String = "",
    val announcementContent: String = "",
    val footerEnabled: Boolean = false,
    val footerText: String = "",
    val footerUrl: String = "",
    val footerContact: String = ""
) {
    companion object {
        /** Built-in fallback: everything off. */
        val EMPTY = RemoteConfig()
    }
}
