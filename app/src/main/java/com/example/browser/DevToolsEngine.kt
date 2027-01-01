package com.example.browser

import com.example.model.NetworkLogEntry

enum class DevViewportPreset(val label: String, val widthDp: Int?) {
    FULL("Full", null),
    COMPACT_360("360px", 360),
    PHONE_390("390px", 390),
    TABLET_768("768px", 768),
    DESKTOP_1024("1024px", 1024),
    WIDE_1280("1280px", 1280),
}

data class DevResourceStat(
    val name: String,
    val type: String,
    val durationMs: Int,
    val transferBytes: Long,
)

data class DevA11yIssue(
    val severity: String,
    val title: String,
    val count: Int,
    val detail: String,
)

data class DevVitalsReport(
    val url: String = "",
    val ttfbMs: Int = 0,
    val fcpMs: Int = 0,
    val domInteractiveMs: Int = 0,
    val loadCompleteMs: Int = 0,
    val totalTransferBytes: Long = 0L,
    val resourceCount: Int = 0,
    val domNodeCount: Int = 0,
    val jsHeapUsedMb: Double = 0.0,
    val slowestResources: List<DevResourceStat> = emptyList(),
    val a11yIssues: List<DevA11yIssue> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

object DevToolsEngine {

    private const val GRID_STYLE_ID = "__blood_dev_layout_grid"
    private const val A11Y_STYLE_ID = "__blood_dev_a11y_overlay"
    private const val A11Y_ATTR = "data-blood-a11y"

    fun buildLayoutGridJs(enabled: Boolean): String {
        val idQ = PageDbEditorJs.quoteJs(GRID_STYLE_ID)
        if (!enabled) {
            return "(function(){var el=document.getElementById($idQ);if(el&&el.parentNode)el.parentNode.removeChild(el);return 'OFF';})();"
        }
        val css = listOf(
            "*:not(html):not(body) { outline: 1px solid rgba(56, 189, 248, 0.38) !important; outline-offset: -1px !important; }",
            "header, nav, main, section, article, aside, footer { outline: 2px dashed rgba(244, 63, 94, 0.72) !important; outline-offset: -2px !important; }",
            "a, button, input, select, textarea, [role='button'] { outline: 1.5px solid rgba(250, 204, 21, 0.78) !important; }",
            "img, video, svg, canvas { outline: 1.5px dashed rgba(52, 211, 153, 0.85) !important; }",
        ).joinToString(" ")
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
                return 'ON';
            })();
        """.trimIndent()
    }

    fun buildA11yHighlightJs(enabled: Boolean): String {
        val idQ = PageDbEditorJs.quoteJs(A11Y_STYLE_ID)
        val attrQ = PageDbEditorJs.quoteJs(A11Y_ATTR)
        if (!enabled) {
            return """
                (function(){
                    var s = document.getElementById($idQ);
                    if (s && s.parentNode) s.parentNode.removeChild(s);
                    document.querySelectorAll('[' + $attrQ + ']').forEach(function(e){ e.removeAttribute($attrQ); });
                    return 'OFF:0';
                })();
            """.trimIndent()
        }
        val css = "[$A11Y_ATTR] { outline: 3px solid #F43F5E !important; outline-offset: 2px !important; box-shadow: 0 0 0 4px rgba(244,63,94,0.22) !important; }"
        val cssQ = PageDbEditorJs.quoteJs(css)
        return """
            (function(){
                var s = document.getElementById($idQ);
                if (!s) {
                    s = document.createElement('style');
                    s.id = $idQ;
                    (document.head || document.documentElement).appendChild(s);
                }
                s.textContent = $cssQ;
                document.querySelectorAll('[' + $attrQ + ']').forEach(function(e){ e.removeAttribute($attrQ); });
                var flagged = 0;
                document.querySelectorAll('img').forEach(function(img){
                    var alt = img.getAttribute('alt');
                    if (alt === null || alt.trim() === '') {
                        img.setAttribute($attrQ, 'missing-alt');
                        flagged++;
                    }
                });
                document.querySelectorAll('button, [role="button"]').forEach(function(btn){
                    var label = (btn.getAttribute('aria-label') || btn.textContent || btn.getAttribute('title') || '').trim();
                    if (!label) {
                        btn.setAttribute($attrQ, 'unlabeled-button');
                        flagged++;
                    }
                });
                document.querySelectorAll('input:not([type="hidden"]), textarea, select').forEach(function(inp){
                    var id = inp.id;
                    var hasLabel = (inp.getAttribute('aria-label') || inp.getAttribute('aria-labelledby') || inp.getAttribute('title') || '').trim().length > 0;
                    if (!hasLabel && id) {
                        hasLabel = !!document.querySelector('label[for="' + id.replace(/"/g, '\\"') + '"]');
                    }
                    if (!hasLabel && !inp.closest('label')) {
                        inp.setAttribute($attrQ, 'unlabeled-input');
                        flagged++;
                    }
                });
                document.querySelectorAll('a[href]').forEach(function(a){
                    var txt = (a.getAttribute('aria-label') || a.textContent || a.getAttribute('title') || '').trim();
                    var imgAlt = a.querySelector('img[alt]:not([alt=""])');
                    if (!txt && !imgAlt) {
                        a.setAttribute($attrQ, 'empty-link');
                        flagged++;
                    }
                });
                return 'ON:' + flagged;
            })();
        """.trimIndent()
    }

    fun buildCollectVitalsJs(): String = """
        (function(){
            try {
                var nav = (performance.getEntriesByType && performance.getEntriesByType('navigation')[0]) || null;
                var paints = (performance.getEntriesByType && performance.getEntriesByType('paint')) || [];
                var fcpEntry = paints.find(function(p){ return p.name === 'first-contentful-paint'; });
                var resources = (performance.getEntriesByType && performance.getEntriesByType('resource')) || [];

                var ttfb = nav ? Math.max(0, Math.round(nav.responseStart - nav.requestStart)) : 0;
                var domInt = nav ? Math.max(0, Math.round(nav.domInteractive)) : 0;
                var loadDone = nav ? Math.max(0, Math.round(nav.loadEventEnd || nav.domComplete || 0)) : 0;
                var fcp = fcpEntry ? Math.max(0, Math.round(fcpEntry.startTime)) : 0;

                var totalBytes = nav ? (nav.transferSize || 0) : 0;
                resources.forEach(function(r){ totalBytes += (r.transferSize || r.encodedBodySize || 0); });
                var domNodes = document.querySelectorAll('*').length;
                var heapMb = (performance.memory && performance.memory.usedJSHeapSize)
                    ? (performance.memory.usedJSHeapSize / (1024 * 1024)).toFixed(1)
                    : '0.0';

                var out = [
                    'URL=' + (location.href || ''),
                    'TTFB=' + ttfb,
                    'FCP=' + fcp,
                    'DOMINT=' + domInt,
                    'LOAD=' + loadDone,
                    'BYTES=' + Math.round(totalBytes),
                    'RESCOUNT=' + resources.length,
                    'DOMNODES=' + domNodes,
                    'HEAP=' + heapMb
                ];

                var sorted = resources.slice().sort(function(a, b){ return (b.duration || 0) - (a.duration || 0); }).slice(0, 8);
                sorted.forEach(function(r){
                    var name = String(r.name || '').split('?')[0];
                    if (name.length > 72) name = '...' + name.slice(-69);
                    name = name.replace(/[\t\r\n]/g, ' ');
                    var type = String(r.initiatorType || 'other').replace(/[\t\r\n]/g, '');
                    var dur = Math.max(0, Math.round(r.duration || 0));
                    var sz = Math.round(r.transferSize || r.encodedBodySize || 0);
                    out.push('RES=' + name + '\t' + type + '\t' + dur + '\t' + sz);
                });

                var missingAlt = 0;
                document.querySelectorAll('img').forEach(function(img){
                    var alt = img.getAttribute('alt');
                    if (alt === null || alt.trim() === '') missingAlt++;
                });
                if (missingAlt > 0) out.push('A11Y=HIGH\tImages missing alt text\t' + missingAlt + '\tAdd descriptive alt attributes for screen readers.');

                var unlabBtn = 0;
                document.querySelectorAll('button, [role="button"]').forEach(function(btn){
                    var l = (btn.getAttribute('aria-label') || btn.textContent || btn.getAttribute('title') || '').trim();
                    if (!l) unlabBtn++;
                });
                if (unlabBtn > 0) out.push('A11Y=HIGH\tUnlabeled buttons\t' + unlabBtn + '\tAdd text or aria-label so controls are accessible.');

                var unlabInp = 0;
                document.querySelectorAll('input:not([type="hidden"]), textarea, select').forEach(function(inp){
                    var id = inp.id;
                    var ok = (inp.getAttribute('aria-label') || inp.getAttribute('aria-labelledby') || inp.getAttribute('title') || '').trim().length > 0;
                    if (!ok && id) ok = !!document.querySelector('label[for="' + id.replace(/"/g, '\\"') + '"]');
                    if (!ok && !inp.closest('label')) unlabInp++;
                });
                if (unlabInp > 0) out.push('A11Y=MED\tForm inputs without labels\t' + unlabInp + '\tAssociate inputs with <label> or aria-label.');

                var emptyLinks = 0;
                document.querySelectorAll('a[href]').forEach(function(a){
                    var txt = (a.getAttribute('aria-label') || a.textContent || a.getAttribute('title') || '').trim();
                    var imgAlt = a.querySelector('img[alt]:not([alt=""])');
                    if (!txt && !imgAlt) emptyLinks++;
                });
                if (emptyLinks > 0) out.push('A11Y=MED\tEmpty links\t' + emptyLinks + '\tProvide descriptive link text or aria-label.');

                if (!document.documentElement.getAttribute('lang')) {
                    out.push('A11Y=LOW\tMissing <html lang>\t1\tSet lang attribute (e.g. lang="en") on <html>.');
                }
                if (!document.querySelector('meta[name="viewport"]')) {
                    out.push('A11Y=LOW\tMissing viewport meta\t1\tAdd responsive viewport meta tag for mobile scaling.');
                }

                return out.join('\n');
            } catch (e) {
                return 'ERR=' + (e.message || String(e));
            }
        })();
    """.trimIndent()

    fun parseVitalsReport(rawText: String): DevVitalsReport {
        val text = rawText.trim()
        if (text.isEmpty()) {
            return DevVitalsReport(errorMessage = "No performance data returned.")
        }
        if (text.startsWith("ERR=")) {
            return DevVitalsReport(errorMessage = text.removePrefix("ERR=").ifBlank { "Unable to collect metrics." })
        }

        var url = ""
        var ttfb = 0
        var fcp = 0
        var domInt = 0
        var loadDone = 0
        var bytes = 0L
        var resCount = 0
        var domNodes = 0
        var heapMb = 0.0
        val resources = mutableListOf<DevResourceStat>()
        val issues = mutableListOf<DevA11yIssue>()

        text.lineSequence().forEach { line ->
            val idx = line.indexOf('=')
            if (idx <= 0) return@forEach
            val key = line.substring(0, idx)
            val value = line.substring(idx + 1)
            when (key) {
                "URL" -> url = value
                "TTFB" -> ttfb = value.toIntOrNull() ?: 0
                "FCP" -> fcp = value.toIntOrNull() ?: 0
                "DOMINT" -> domInt = value.toIntOrNull() ?: 0
                "LOAD" -> loadDone = value.toIntOrNull() ?: 0
                "BYTES" -> bytes = value.toLongOrNull() ?: 0L
                "RESCOUNT" -> resCount = value.toIntOrNull() ?: 0
                "DOMNODES" -> domNodes = value.toIntOrNull() ?: 0
                "HEAP" -> heapMb = value.toDoubleOrNull() ?: 0.0
                "RES" -> {
                    val cols = value.split('\t')
                    if (cols.size >= 4) {
                        resources += DevResourceStat(
                            name = cols[0],
                            type = cols[1],
                            durationMs = cols[2].toIntOrNull() ?: 0,
                            transferBytes = cols[3].toLongOrNull() ?: 0L,
                        )
                    }
                }
                "A11Y" -> {
                    val cols = value.split('\t')
                    if (cols.size >= 4) {
                        issues += DevA11yIssue(
                            severity = cols[0],
                            title = cols[1],
                            count = cols[2].toIntOrNull() ?: 1,
                            detail = cols[3],
                        )
                    }
                }
            }
        }

        return DevVitalsReport(
            url = url,
            ttfbMs = ttfb,
            fcpMs = fcp,
            domInteractiveMs = domInt,
            loadCompleteMs = loadDone,
            totalTransferBytes = bytes,
            resourceCount = resCount,
            domNodeCount = domNodes,
            jsHeapUsedMb = heapMb,
            slowestResources = resources,
            a11yIssues = issues,
            isLoading = false,
            errorMessage = null,
        )
    }

    fun buildCurlCommand(
        url: String,
        method: String = "GET",
        userAgent: String? = null,
    ): String {
        val parts = mutableListOf("curl", "-i", "-X", method.uppercase())
        if (!userAgent.isNullOrBlank()) {
            parts += "-H"
            parts += shellSingleQuote("User-Agent: $userAgent")
        }
        parts += shellSingleQuote(url.trim())
        return parts.joinToString(" ")
    }

    fun buildFetchSnippet(url: String, method: String = "GET"): String {
        val escapedUrl = jsonEscape(url.trim())
        val upper = method.uppercase()
        return if (upper == "GET") {
            "fetch(\"$escapedUrl\").then(r => r.text()).then(console.log);"
        } else {
            "fetch(\"$escapedUrl\", { method: \"$upper\" }).then(r => r.text()).then(console.log);"
        }
    }

    fun buildNetworkJsonExport(logs: List<NetworkLogEntry>): String {
        val sb = StringBuilder()
        sb.append("[\n")
        logs.forEachIndexed { i, entry ->
            sb.append("  {\n")
            sb.append("    \"url\": \"${jsonEscape(entry.url)}\",\n")
            sb.append("    \"host\": \"${jsonEscape(entry.host)}\",\n")
            sb.append("    \"type\": \"${jsonEscape(entry.type)}\",\n")
            sb.append("    \"blocked\": ${entry.blocked},\n")
            sb.append("    \"timestampMs\": ${entry.timestampMs}\n")
            sb.append("  }")
            if (i < logs.lastIndex) sb.append(',')
            sb.append('\n')
        }
        sb.append(']')
        return sb.toString()
    }

    fun formatVitalsReportText(report: DevVitalsReport): String = buildString {
        appendLine("# Blood Browser Performance & A11y Audit")
        if (report.url.isNotBlank()) appendLine("URL: ${report.url}")
        appendLine("TTFB: ${report.ttfbMs}ms")
        appendLine("FCP: ${report.fcpMs}ms")
        appendLine("DOM Interactive: ${report.domInteractiveMs}ms")
        appendLine("Load Complete: ${report.loadCompleteMs}ms")
        appendLine("Total Transfer: ${PageExtractors.formatBytes(report.totalTransferBytes.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())}")
        appendLine("Resources: ${report.resourceCount} | DOM Nodes: ${report.domNodeCount}")
        if (report.jsHeapUsedMb > 0.0) appendLine("JS Heap: ${report.jsHeapUsedMb} MB")
        if (report.slowestResources.isNotEmpty()) {
            appendLine("\n## Slowest Resources")
            report.slowestResources.forEach { r ->
                appendLine("- [${r.type.uppercase()}] ${r.durationMs}ms | ${PageExtractors.formatBytes(r.transferBytes.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())} | ${r.name}")
            }
        }
        appendLine("\n## Accessibility Issues")
        if (report.a11yIssues.isEmpty()) {
            appendLine("- No automated issues detected.")
        } else {
            report.a11yIssues.forEach { a ->
                appendLine("- [${a.severity}] ${a.title} (${a.count}): ${a.detail}")
            }
        }
    }

    private fun shellSingleQuote(value: String): String = "'" + value.replace("'", "'\"'\"'") + "'"

    fun jsonEscape(value: String): String {
        val sb = StringBuilder(value.length + 8)
        value.forEach { ch ->
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                else -> if (ch.code < 0x20) {
                    sb.append("\\u").append(ch.code.toString(16).padStart(4, '0'))
                } else {
                    sb.append(ch)
                }
            }
        }
        return sb.toString()
    }
}
