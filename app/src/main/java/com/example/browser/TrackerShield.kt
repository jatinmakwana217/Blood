package com.example.browser

import android.net.Uri
import android.webkit.WebResourceRequest
import com.example.model.BrowserSettings

object TrackerShield {
    private val blockedHosts = setOf(
        // Google / Alphabet ads & tracking
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "google-analytics.com",
        "googletagmanager.com",
        "googletagservices.com",
        "adservice.google.com",
        "pagead2.googlesyndication.com",
        "tpc.googlesyndication.com",
        "fundingchoicesmessages.google.com",
        "analytics.google.com",
        "2mdn.net",
        "admob.com",
        // Social trackers & ad pixels
        "connect.facebook.net",
        "pixel.facebook.com",
        "graph.facebook.com",
        "an.facebook.com",
        "ads.twitter.com",
        "analytics.twitter.com",
        "static.ads-twitter.com",
        "ads.linkedin.com",
        "snap.licdn.com",
        "px.ads.linkedin.com",
        "ads-api.tiktok.com",
        "analytics.tiktok.com",
        "ads.pinterest.com",
        "ct.pinterest.com",
        "sc-static.net",
        "tr.snapchat.com",
        "ads.reddit.com",
        "events.redditmedia.com",
        // Microsoft / Yahoo / Amazon
        "bat.bing.com",
        "clarity.ms",
        "amazon-adsystem.com",
        "advertising.com",
        "adserver.yahoo.com",
        "ads.yahoo.com",
        // Major ad networks, SSPs, DSPs, popunders
        "taboola.com",
        "cdn.taboola.com",
        "outbrain.com",
        "widgets.outbrain.com",
        "criteo.com",
        "criteo.net",
        "pubmatic.com",
        "rubiconproject.com",
        "adnxs.com",
        "openx.net",
        "casalemedia.com",
        "indexww.com",
        "sharethrough.com",
        "teads.tv",
        "3lift.com",
        "lijit.com",
        "sovrn.com",
        "smartadserver.com",
        "yieldmo.com",
        "gumgum.com",
        "media.net",
        "revcontent.com",
        "mgid.com",
        "zergnet.com",
        "adroll.com",
        "adsrvr.org",
        "rlcdn.com",
        "adform.net",
        "adcolony.com",
        "applovin.com",
        "unityads.unity3d.com",
        "ironsrc.com",
        "supersonicads.com",
        "inmobi.com",
        "vungle.com",
        "chartboost.com",
        "mopub.com",
        "popads.net",
        "popcash.net",
        "propellerads.com",
        "adsterra.com",
        "highperformanceformat.com",
        "effectivegatecpm.com",
        "exoclick.com",
        "exosrv.com",
        "trafficjunky.net",
        "juicyads.com",
        "clickadu.com",
        "adcash.com",
        "bidswitch.net",
        "serving-sys.com",
        "moatads.com",
        "adsafeprotected.com",
        "doubleverify.com",
        // Analytics & session replay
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
        "scorecardresearch.com",
        "quantserve.com",
        "newrelic.com",
        "js-agent.newrelic.com",
        "sentry-cdn.com",
        "mc.yandex.ru",
        "statcounter.com",
        "histats.com",
        "branch.io",
        "appsflyer.com",
        "adjust.com",
        "braze.com",
        "onesignal.com",
    )

    private val adPathRegex = Regex(
        """/(pagead|adserver|adservice|ads/banner|ads/video|ads/js|popunder|prebid|gpt\.js|adsbygoogle\.js|show_ads\.js|sponsored_ads)(/|\?|\.|$)""",
        RegexOption.IGNORE_CASE,
    )

    fun builtInRuleCount(): Int = blockedHosts.size

    fun normalizeDomain(raw: String): String {
        val trimmed = raw.trim().lowercase()
        if (trimmed.isEmpty()) return ""
        val withoutScheme = trimmed
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("//")
        val hostOnly = withoutScheme
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
            .substringBefore(':')
            .removePrefix("www.")
            .trim('.')
        return if (hostOnly.contains('.') && !hostOnly.contains(' ')) hostOnly else ""
    }

    fun isHostAllowlisted(pageHost: String, allowlist: Set<String>): Boolean {
        if (pageHost.isBlank() || allowlist.isEmpty()) return false
        return matchesDomainSet(pageHost, allowlist)
    }

    fun isBlocked(host: String, customBlocked: Set<String> = emptySet()): Boolean {
        if (host.isBlank()) return false
        if (matchesDomainSet(host, blockedHosts)) return true
        if (customBlocked.isNotEmpty() && matchesDomainSet(host, customBlocked)) return true
        return false
    }

    fun shouldBlockRequest(
        url: String,
        requestHost: String,
        pageHost: String,
        isMainFrame: Boolean,
        settings: BrowserSettings,
    ): Boolean {
        if (!settings.trackerShieldEnabled || isMainFrame || requestHost.isBlank()) return false
        if (isHostAllowlisted(pageHost, settings.adBlockAllowlist)) return false
        if (isBlocked(requestHost, settings.customBlockedDomains)) return true
        // Heuristic path blocking for third-party ad requests only
        val normReq = requestHost.lowercase().removePrefix("www.")
        val normPage = pageHost.lowercase().removePrefix("www.")
        val isThirdParty = normPage.isNotBlank() && normReq != normPage && !normReq.endsWith(".$normPage")
        if (isThirdParty && adPathRegex.containsMatchIn(url)) return true
        return false
    }

    private fun matchesDomainSet(host: String, domainSet: Set<String>): Boolean {
        val normalized = host.lowercase().trimEnd('.')
        var candidate = normalized
        while (candidate.contains('.')) {
            if (candidate in domainSet) return true
            val dotIndex = candidate.indexOf('.')
            if (dotIndex == -1) break
            candidate = candidate.substring(dotIndex + 1)
        }
        return false
    }

    fun buildCosmeticAdBlockScript(enabled: Boolean): String {
        val css = listOf(
            "ins.adsbygoogle",
            ".adsbygoogle",
            "[id^=\"google_ads_\"]",
            "[id^=\"div-gpt-ad\"]",
            "[data-ad-slot]",
            "[data-ad-unit]",
            "[data-ad-client]",
            "[aria-label=\"Advertisement\"]",
            "[aria-label=\"Sponsored\"]",
            ".taboola-widget",
            ".OUTBRAIN",
            ".ad-banner",
            ".ad-container",
            ".ad-wrapper",
            ".ad-slot",
            ".ad-box",
            ".ads-box",
            ".advertisement",
            ".sponsored-content",
            ".sponsored-post",
            "iframe[src*=\"doubleclick.net\"]",
            "iframe[src*=\"googlesyndication.com\"]",
            "iframe[src*=\"taboola.com\"]",
            "iframe[src*=\"outbrain.com\"]",
        ).joinToString(",")

        return if (enabled) {
            """
            (function() {
                var id = '__blood_cosmetic_adblock__';
                var css = '$css { display: none !important; visibility: hidden !important; height: 0 !important; min-height: 0 !important; max-height: 0 !important; overflow: hidden !important; margin: 0 !important; padding: 0 !important; pointer-events: none !important; }';
                var existing = document.getElementById(id);
                if (existing) { existing.textContent = css; return; }
                var style = document.createElement('style');
                style.id = id;
                style.textContent = css;
                (document.head || document.documentElement).appendChild(style);
            })();
            """.trimIndent()
        } else {
            """
            (function() {
                var el = document.getElementById('__blood_cosmetic_adblock__');
                if (el && el.parentNode) el.parentNode.removeChild(el);
            })();
            """.trimIndent()
        }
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
