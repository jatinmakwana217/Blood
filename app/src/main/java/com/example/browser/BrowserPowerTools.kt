package com.example.browser

import java.net.URI

enum class PageFilterMode(val label: String, val cssFilter: String) {
    NORMAL("Normal", ""),
    SEPIA("Sepia", "sepia(0.82) contrast(0.96)"),
    GRAYSCALE("Gray", "grayscale(1)"),
    HIGH_CONTRAST("Contrast", "contrast(1.35) brightness(1.04)"),
    WARM("Warm", "sepia(0.32) hue-rotate(-10deg) brightness(0.95)"),
    INVERT("Invert", "invert(1) hue-rotate(180deg)"),
}

enum class UserAgentPreset(val label: String, val uaString: String?) {
    DEFAULT("Android Mobile", null),
    DESKTOP_CHROME("Desktop Chrome", "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36"),
    SAFARI_IOS("iPhone Safari", "Mozilla/5.0 (iPhone; CPU iPhone OS 17_5 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.5 Mobile/15E148 Safari/604.1"),
    FIREFOX_LINUX("Desktop Firefox", "Mozilla/5.0 (X11; Linux x86_64; rv:129.0) Gecko/20100101 Firefox/129.0"),
}

object BrowserPowerTools {

    private val trackingParams = setOf(
        "fbclid", "gclid", "dclid", "gbraid", "wbraid", "msclkid", "yclid",
        "twclid", "ttclid", "igshid", "mc_cid", "mc_eid", "mkt_tok",
        "_hsenc", "_hsmi", "hsctatracking", "vero_id", "oly_enc_id",
        "oly_anon_id", "s_kwcid", "si", "ref_src", "ref_url", "spm",
        "cmpid", "ncid", "icid", "feature", "mbid", "sr_share",
    )

    fun stripTrackingParams(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return ""
        val hashIdx = trimmed.indexOf('#')
        val fragment = if (hashIdx >= 0) trimmed.substring(hashIdx) else ""
        val withoutHash = if (hashIdx >= 0) trimmed.substring(0, hashIdx) else trimmed
        val qIdx = withoutHash.indexOf('?')
        if (qIdx < 0) return trimmed

        val base = withoutHash.substring(0, qIdx)
        val query = withoutHash.substring(qIdx + 1)
        val kept = query.split('&')
            .filter { it.isNotBlank() }
            .filterNot { pair ->
                val key = pair.substringBefore('=').lowercase()
                key.startsWith("utm_") || key in trackingParams
            }
        return if (kept.isEmpty()) {
            base + fragment
        } else {
            "$base?${kept.joinToString("&")}$fragment"
        }
    }

    fun removedTrackingCount(rawUrl: String): Int {
        val qIdx = rawUrl.indexOf('?')
        if (qIdx < 0) return 0
        val query = rawUrl.substring(qIdx + 1).substringBefore('#')
        if (query.isBlank()) return 0
        return query.split('&')
            .filter { it.isNotBlank() }
            .count { pair ->
                val key = pair.substringBefore('=').lowercase()
                key.startsWith("utm_") || key in trackingParams
            }
    }

    fun estimateReadingTimeMinutes(wordCount: Int): Int {
        if (wordCount <= 0) return 0
        return ((wordCount + 199) / 200).coerceAtLeast(1)
    }

    fun buildPageFilterJs(mode: PageFilterMode): String {
        val idQ = PageDbEditorJs.quoteJs("__blood_visual_filter")
        if (mode == PageFilterMode.NORMAL || mode.cssFilter.isBlank()) {
            return "(function(){var el=document.getElementById($idQ);if(el&&el.parentNode)el.parentNode.removeChild(el);return 'OK';})();"
        }
        val css = if (mode == PageFilterMode.INVERT) {
            "html { filter: ${mode.cssFilter} !important; background: #0B0B0F !important; } img, video, picture { filter: invert(1) hue-rotate(180deg) !important; }"
        } else {
            "html { filter: ${mode.cssFilter} !important; }"
        }
        val cssQ = PageDbEditorJs.quoteJs(css)
        return """
            (function(){
                var el = document.getElementById($idQ);
                if (!el) {
                    el = document.createElement('style');
                    el.id = $idQ;
                    (document.head || document.documentElement).appendChild(el);
                }
                el.textContent = $cssQ;
                return 'OK';
            })();
        """.trimIndent()
    }

    fun buildAutoScrollJs(speedPxPerTick: Int): String {
        if (speedPxPerTick <= 0) {
            return "(function(){if(window.__bloodScrollTimer){clearInterval(window.__bloodScrollTimer);window.__bloodScrollTimer=null;}return 'STOPPED';})();"
        }
        val step = speedPxPerTick.coerceIn(1, 24)
        return """
            (function(){
                if (window.__bloodScrollTimer) clearInterval(window.__bloodScrollTimer);
                window.__bloodScrollTimer = setInterval(function(){
                    var maxY = Math.max(0, (document.documentElement.scrollHeight || 0) - window.innerHeight);
                    if (window.scrollY >= maxY - 2) {
                        clearInterval(window.__bloodScrollTimer);
                        window.__bloodScrollTimer = null;
                        return;
                    }
                    window.scrollBy(0, $step);
                }, 32);
                return 'RUNNING:$step';
            })();
        """.trimIndent()
    }

    fun buildMuteMediaJs(muted: Boolean): String {
        val m = if (muted) "true" else "false"
        return """
            (function(){
                var els = document.querySelectorAll('audio, video');
                var count = 0;
                els.forEach(function(e){
                    e.muted = $m;
                    count++;
                });
                return 'OK:' + count;
            })();
        """.trimIndent()
    }

    fun buildCaptureOfflineHtmlJs(): String = """
        (function(){
            try {
                var html = '<!DOCTYPE html>\n' + (document.documentElement ? document.documentElement.outerHTML : '');
                if (html.length > 400000) html = html.slice(0, 400000) + '\n<!-- truncated at 400 KB -->';
                return html;
            } catch (e) {
                return 'ERR:' + (e.message || String(e));
            }
        })();
    """.trimIndent()
}
