package com.example.browser

import com.example.data.local.SiteOverrideEntity
import java.net.URI

data class OverrideTemplate(
    val name: String,
    val kind: String, // "CSS" or "JS"
    val hostPattern: String,
    val content: String,
)

object SiteOverridesInjector {

    val starterTemplates: List<OverrideTemplate> = listOf(
        OverrideTemplate(
            name = "Force Dark Obsidian",
            kind = "CSS",
            hostPattern = "*",
            content = """
                html, body {
                    background: #0B0B0F !important;
                    color: #E4E4E7 !important;
                }
                a { color: #F43F5E !important; }
                img, video { opacity: 0.92; }
            """.trimIndent(),
        ),
        OverrideTemplate(
            name = "Unlock Text Selection",
            kind = "CSS",
            hostPattern = "*",
            content = """
                *, *::before, *::after {
                    -webkit-user-select: text !important;
                    user-select: text !important;
                }
            """.trimIndent(),
        ),
        OverrideTemplate(
            name = "Kill Sticky Overlays",
            kind = "CSS",
            hostPattern = "*",
            content = """
                [style*="position: fixed"],
                [style*="position:fixed"],
                .modal-backdrop,
                .cookie-banner,
                [class*="paywall" i] {
                    display: none !important;
                }
                body, html {
                    overflow: auto !important;
                }
            """.trimIndent(),
        ),
        OverrideTemplate(
            name = "Highlight External Links",
            kind = "JS",
            hostPattern = "*",
            content = """
                document.querySelectorAll('a[href^="http"]').forEach(a => {
                    try {
                        if (new URL(a.href).host !== location.host) {
                            a.style.outline = '1px dashed #F43F5E';
                            a.style.outlineOffset = '2px';
                        }
                    } catch (_) {}
                });
            """.trimIndent(),
        ),
        OverrideTemplate(
            name = "Log Fetch Requests",
            kind = "JS",
            hostPattern = "*",
            content = """
                if (!window.__bloodFetchLogged) {
                    window.__bloodFetchLogged = true;
                    const orig = window.fetch;
                    window.fetch = function(...args) {
                        console.log('[Blood Override fetch]', args[0]);
                        return orig.apply(this, args);
                    };
                }
            """.trimIndent(),
        ),
    )

    fun extractHost(urlOrHost: String): String {
        val raw = urlOrHost.trim()
        if (raw.isEmpty()) return ""
        if (raw == "*") return "*"
        val withScheme = if (raw.contains("://")) raw else "https://$raw"
        return runCatching {
            URI(withScheme).host?.lowercase()?.removePrefix("www.") ?: ""
        }.getOrElse {
            raw.lowercase()
                .removePrefix("https://")
                .removePrefix("http://")
                .removePrefix("www.")
                .substringBefore('/')
                .substringBefore(':')
        }
    }

    fun normalizePattern(raw: String): String {
        val trimmed = raw.trim().lowercase()
        if (trimmed.isEmpty() || trimmed == "*") return "*"
        if (trimmed.startsWith("*.")) {
            return "*." + extractHost(trimmed.removePrefix("*."))
        }
        return extractHost(trimmed).ifBlank { "*" }
    }

    fun matchesHost(pattern: String, pageHost: String): Boolean {
        val cleanPattern = pattern.trim().lowercase()
        if (cleanPattern.isEmpty() || cleanPattern == "*") return true
        val cleanHost = extractHost(pageHost)
        if (cleanHost.isEmpty()) return false
        val normalized = if (cleanPattern.startsWith("*.")) {
            cleanPattern.removePrefix("*.")
        } else {
            extractHost(cleanPattern)
        }
        if (normalized.isEmpty()) return false
        return cleanHost == normalized || cleanHost.endsWith(".$normalized")
    }

    fun buildInjectOverridesJs(overrides: List<SiteOverrideEntity>): String {
        if (overrides.isEmpty()) return ""
        val sb = StringBuilder()
        sb.append("(function(){")
        overrides.forEach { rule ->
            if (!rule.enabled || rule.content.isBlank()) return@forEach
            val kindUpper = rule.kind.uppercase()
            val safeId = "__blood_persist_${kindUpper.lowercase()}_${rule.id}"
            if (kindUpper == "CSS") {
                val quotedId = PageDbEditorJs.quoteJs(safeId)
                val quotedCss = PageDbEditorJs.quoteJs(rule.content)
                sb.append(
                    "try{" +
                        "var s=document.getElementById($quotedId);" +
                        "if(!s){s=document.createElement('style');s.id=$quotedId;s.setAttribute('data-blood-rule',$quotedId);(document.head||document.documentElement).appendChild(s);}" +
                        "s.textContent=$quotedCss;" +
                        "}catch(e){console.error('[Blood CSS Rule]',${PageDbEditorJs.quoteJs(rule.name)},e);}",
                )
            } else {
                val quotedName = PageDbEditorJs.quoteJs(rule.name)
                val quotedCode = PageDbEditorJs.quoteJs(rule.content)
                sb.append(
                    "try{new Function($quotedCode)();}catch(e){console.error('[Blood JS Rule]',$quotedName,e);}",
                )
            }
        }
        sb.append("})();")
        return sb.toString()
    }
}
