package com.example.browser

import android.net.Uri
import android.webkit.WebResourceRequest

object TrackerShield {
    private val blockedHosts = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "google-analytics.com",
        "googletagmanager.com",
        "googletagservices.com",
        "adservice.google.com",
        "pagead2.googlesyndication.com",
        "analytics.google.com",
        "connect.facebook.net",
        "pixel.facebook.com",
        "graph.facebook.com",
        "an.facebook.com",
        "ads.twitter.com",
        "analytics.twitter.com",
        "static.ads-twitter.com",
        "ads.linkedin.com",
        "snap.licdn.com",
        "bat.bing.com",
        "clarity.ms",
        "hotjar.com",
        "static.hotjar.com",
        "mixpanel.com",
        "cdn.mxpnl.com",
        "api.segment.io",
        "cdn.segment.com",
        "amplitude.com",
        "api.amplitude.com",
        "fullstory.com",
        "rs.fullstory.com",
        "taboola.com",
        "cdn.taboola.com",
        "outbrain.com",
        "widgets.outbrain.com",
        "criteo.com",
        "criteo.net",
        "pubmatic.com",
        "rubiconproject.com",
        "adnxs.com",
        "amazon-adsystem.com",
        "scorecardresearch.com",
        "quantserve.com",
        "newrelic.com",
        "js-agent.newrelic.com",
        "sentry-cdn.com",
        "ads-api.tiktok.com",
        "analytics.tiktok.com",
        "mc.yandex.ru",
    )

    fun isBlocked(host: String): Boolean {
        if (host.isBlank()) return false
        val normalized = host.lowercase().trimEnd('.')
        var candidate = normalized
        while (candidate.contains('.')) {
            if (candidate in blockedHosts) return true
            val dotIndex = candidate.indexOf('.')
            if (dotIndex == -1) break
            candidate = candidate.substring(dotIndex + 1)
        }
        return false
    }

    fun classifyResource(request: WebResourceRequest, uri: Uri): String {
        if (request.isForMainFrame) return "document"
        val path = uri.path.orEmpty().lowercase()
        val accept = request.requestHeaders["Accept"].orEmpty().lowercase()
        return when {
            path.endsWith(".js") || path.endsWith(".mjs") || "javascript" in accept -> "script"
            path.endsWith(".css") || "text/css" in accept -> "style"
            path.endsWith(".png") || path.endsWith(".jpg") || path.endsWith(".jpeg") ||
                path.endsWith(".webp") || path.endsWith(".gif") || path.endsWith(".svg") ||
                path.endsWith(".ico") || "image/" in accept -> "image"
            path.endsWith(".woff2") || path.endsWith(".woff") || path.endsWith(".ttf") -> "font"
            path.endsWith(".mp4") || path.endsWith(".webm") || path.endsWith(".mp3") -> "media"
            path.endsWith(".json") || "application/json" in accept -> "fetch"
            "text/html" in accept -> "document"
            else -> "other"
        }
    }
}
