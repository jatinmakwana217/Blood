package com.example.browser

import com.example.model.CodebaseFileEntry
import com.example.model.CodebaseFileKind
import com.example.model.CodebaseState
import org.json.JSONArray
import org.json.JSONObject

/**
 * Discovers every client-side file delivered to the browser (HTML, external/inline JS,
 * external/inline CSS, JSON-LD/manifest, and media/font assets) and provides live in-page
 * patch/revert scripts. Backend server source code is never sent to a browser.
 */
object SiteCodebaseEngine {

    val DISCOVER_CODEBASE_JS = """
        (function() {
            try {
                var files = [];
                var seenUrls = {};
                function addUniqueUrl(u) {
                    if (!u || seenUrls[u]) return false;
                    seenUrls[u] = true;
                    return true;
                }
                function pathFromUrl(u, fallback) {
                    try {
                        var parsed = new URL(u, location.href);
                        var p = (parsed.host === location.host ? '' : parsed.host) + (parsed.pathname || '/');
                        if (p.length > 1 && p.charAt(0) === '/') p = p.slice(1);
                        return p || fallback;
                    } catch (_) {
                        return fallback;
                    }
                }
                function fileNameOf(p, fallback) {
                    var clean = (p || '').split('?')[0].split('#')[0];
                    var seg = clean.split('/').pop();
                    return seg && seg.length > 0 ? seg.slice(0, 60) : fallback;
                }

                // Resource sizes map
                var sizeMap = {};
                try {
                    if (window.performance && performance.getEntriesByType) {
                        performance.getEntriesByType('resource').forEach(function(e) {
                            if (e.name) sizeMap[e.name] = Math.round(e.decodedBodySize || e.encodedBodySize || e.transferSize || 0);
                        });
                    }
                } catch (_) {}

                // 1. Live index.html
                var fullHtml = '';
                try {
                    fullHtml = '<!DOCTYPE html>\n' + (document.documentElement ? document.documentElement.outerHTML : '');
                    fullHtml = fullHtml.replace(/\s*__blood_el_selected__\s*/g, ' ').replace(/\s*__blood_el_hover__\s*/g, ' ');
                } catch (_) {}
                if (fullHtml.length > 220000) fullHtml = fullHtml.slice(0, 220000) + '\n<!-- truncated at 220 KB -->';
                files.push({
                    id: 'html:index',
                    path: 'index.html',
                    name: 'index.html',
                    kind: 'HTML',
                    url: location.href,
                    isInline: true,
                    inlineIndex: 0,
                    sizeBytes: fullHtml.length,
                    isLoaded: true,
                    content: fullHtml
                });

                // 2. Stylesheets (external <link> and inline <style>)
                var links = Array.prototype.slice.call(document.querySelectorAll('link[rel="stylesheet"][href], link[rel="preload"][as="style"][href]'), 0, 80);
                links.forEach(function(l, idx) {
                    var href = l.href || l.getAttribute('href') || '';
                    if (!addUniqueUrl(href)) return;
                    var p = pathFromUrl(href, 'styles/style-' + (idx + 1) + '.css');
                    files.push({
                        id: 'css:ext:' + idx,
                        path: p,
                        name: fileNameOf(p, 'style-' + (idx + 1) + '.css'),
                        kind: 'CSS',
                        url: href,
                        isInline: false,
                        inlineIndex: -1,
                        sizeBytes: sizeMap[href] || 0,
                        isLoaded: false,
                        content: ''
                    });
                });

                var styleTags = Array.prototype.slice.call(document.querySelectorAll('style'), 0, 40);
                styleTags.forEach(function(st, idx) {
                    if (st.id && st.id.indexOf('__blood_') === 0) return;
                    var txt = st.textContent || '';
                    if (!txt.trim()) return;
                    files.push({
                        id: 'css:inline:' + idx,
                        path: 'styles/inline-style-' + (idx + 1) + '.css',
                        name: 'inline-style-' + (idx + 1) + '.css',
                        kind: 'CSS',
                        url: '',
                        isInline: true,
                        inlineIndex: idx,
                        sizeBytes: txt.length,
                        isLoaded: true,
                        content: txt.slice(0, 120000)
                    });
                });

                // 3. JavaScript & JSON-LD scripts
                var scripts = Array.prototype.slice.call(document.querySelectorAll('script'), 0, 120);
                var inlineJsIdx = 0;
                var jsonLdIdx = 0;
                scripts.forEach(function(sc, rawIdx) {
                    var src = sc.src || '';
                    var type = (sc.getAttribute('type') || '').toLowerCase();
                    if (src) {
                        if (!addUniqueUrl(src)) return;
                        var p = pathFromUrl(src, 'js/script-' + (rawIdx + 1) + '.js');
                        files.push({
                            id: 'js:ext:' + rawIdx,
                            path: p,
                            name: fileNameOf(p, 'script-' + (rawIdx + 1) + '.js'),
                            kind: type.indexOf('json') !== -1 ? 'JSON' : 'JS',
                            url: src,
                            isInline: false,
                            inlineIndex: -1,
                            sizeBytes: sizeMap[src] || 0,
                            isLoaded: false,
                            content: ''
                        });
                    } else {
                        var body = sc.textContent || '';
                        if (!body.trim()) return;
                        if (type.indexOf('json') !== -1) {
                            jsonLdIdx++;
                            files.push({
                                id: 'json:inline:' + rawIdx,
                                path: 'data/inline-' + jsonLdIdx + '.json',
                                name: 'inline-' + jsonLdIdx + '.json',
                                kind: 'JSON',
                                url: '',
                                isInline: true,
                                inlineIndex: rawIdx,
                                sizeBytes: body.length,
                                isLoaded: true,
                                content: body.slice(0, 120000)
                            });
                        } else if (type.indexOf('shader') !== -1 || type.indexOf('glsl') !== -1) {
                            files.push({
                                id: 'glsl:inline:' + rawIdx,
                                path: 'shaders/shader-' + (rawIdx + 1) + '.glsl',
                                name: 'shader-' + (rawIdx + 1) + '.glsl',
                                kind: 'GLSL',
                                url: '',
                                isInline: true,
                                inlineIndex: rawIdx,
                                sizeBytes: body.length,
                                isLoaded: true,
                                content: body.slice(0, 60000)
                            });
                        } else if (type.indexOf('xml') !== -1) {
                            files.push({
                                id: 'xml:inline:' + rawIdx,
                                path: 'data/inline-' + (rawIdx + 1) + '.xml',
                                name: 'inline-' + (rawIdx + 1) + '.xml',
                                kind: 'XML',
                                url: '',
                                isInline: true,
                                inlineIndex: rawIdx,
                                sizeBytes: body.length,
                                isLoaded: true,
                                content: body.slice(0, 120000)
                            });
                        } else {
                            inlineJsIdx++;
                            files.push({
                                id: 'js:inline:' + rawIdx,
                                path: 'js/inline-' + inlineJsIdx + '.js',
                                name: 'inline-' + inlineJsIdx + '.js',
                                kind: 'JS',
                                url: '',
                                isInline: true,
                                inlineIndex: rawIdx,
                                sizeBytes: body.length,
                                isLoaded: true,
                                content: body.slice(0, 120000)
                            });
                        }
                    }
                });

                // 3b. Inline SVG vector graphics
                var svgs = Array.prototype.slice.call(document.querySelectorAll('svg'), 0, 30);
                svgs.forEach(function(svg, idx) {
                    var markup = svg.outerHTML || '';
                    if (markup.length < 30) return;
                    files.push({
                        id: 'svg:inline:' + idx,
                        path: 'svg/vector-' + (idx + 1) + '.svg',
                        name: 'vector-' + (idx + 1) + '.svg',
                        kind: 'SVG',
                        url: '',
                        isInline: true,
                        inlineIndex: idx,
                        sizeBytes: markup.length,
                        isLoaded: true,
                        content: markup.slice(0, 60000)
                    });
                });

                // 4. Manifest / JSON API resources
                var manifests = Array.prototype.slice.call(document.querySelectorAll('link[rel="manifest"][href]'), 0, 5);
                manifests.forEach(function(m, idx) {
                    var href = m.href || '';
                    if (!addUniqueUrl(href)) return;
                    files.push({
                        id: 'json:manifest:' + idx,
                        path: pathFromUrl(href, 'manifest.json'),
                        name: fileNameOf(href, 'manifest.json'),
                        kind: 'JSON',
                        url: href,
                        isInline: false,
                        inlineIndex: -1,
                        sizeBytes: sizeMap[href] || 0,
                        isLoaded: false,
                        content: ''
                    });
                });

                // 5. Images / Fonts / Media / Wasm / XML feeds
                var assetEls = Array.prototype.slice.call(document.querySelectorAll('img[src], video[src], video source[src], audio[src], link[rel*="icon"][href], link[type*="xml"][href], link[rel="preload"][href], object[data], embed[src]'), 0, 100);
                assetEls.forEach(function(el, idx) {
                    var u = el.currentSrc || el.src || el.href || el.getAttribute('data') || '';
                    if (!u || u.indexOf('data:') === 0 || !addUniqueUrl(u)) return;
                    var p = pathFromUrl(u, 'assets/asset-' + (idx + 1));
                    var lowerUrl = u.toLowerCase().split('?')[0];
                    var kind = lowerUrl.endsWith('.xml') || lowerUrl.endsWith('.rss') || lowerUrl.endsWith('.atom') ? 'XML'
                        : lowerUrl.endsWith('.svg') ? 'SVG'
                        : lowerUrl.endsWith('.json') ? 'JSON'
                        : lowerUrl.endsWith('.wasm') ? 'CUSTOM'
                        : 'ASSET';
                    files.push({
                        id: 'asset:' + idx,
                        path: (kind === 'ASSET' ? 'assets/' : '') + p,
                        name: fileNameOf(p, 'asset-' + (idx + 1)),
                        kind: kind,
                        url: u,
                        isInline: false,
                        inlineIndex: -1,
                        sizeBytes: sizeMap[u] || 0,
                        isLoaded: kind === 'ASSET',
                        content: kind === 'ASSET' ? u : ''
                    });
                });

                return JSON.stringify({
                    url: location.href,
                    title: document.title || location.hostname,
                    files: files
                });
            } catch (e) {
                return JSON.stringify({ url: location.href, title: document.title || '', files: [], error: String(e) });
            }
        })();
    """.trimIndent()

    fun parseCodebase(rawJsResult: String?): CodebaseState? {
        val decoded = PageExtractors.decodeJsString(rawJsResult)
        if (decoded.isBlank()) return null
        return runCatching {
            val obj = JSONObject(decoded)
            val arr = obj.optJSONArray("files") ?: JSONArray()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val kindStr = item.optString("kind", "ASSET").uppercase()
                    val kind = CodebaseFileKind.entries.find { it.name == kindStr } ?: CodebaseFileKind.ASSET
                    val content = item.optString("content", "")
                    add(
                        CodebaseFileEntry(
                            id = item.optString("id", "file:$i"),
                            path = item.optString("path", "file-$i"),
                            name = item.optString("name", "file-$i"),
                            kind = kind,
                            url = item.optString("url", ""),
                            isInline = item.optBoolean("isInline", false),
                            inlineIndex = item.optInt("inlineIndex", -1),
                            sizeBytes = item.optLong("sizeBytes", 0L),
                            isLoaded = item.optBoolean("isLoaded", false),
                            originalContent = content,
                            content = content,
                        ),
                    )
                }
            }
            CodebaseState(
                siteUrl = obj.optString("url", ""),
                siteTitle = obj.optString("title", ""),
                isDiscovering = false,
                files = list,
                selectedFileId = list.firstOrNull()?.id,
            )
        }.getOrNull()
    }

    private fun overrideStyleId(fileId: String): String {
        val safe = fileId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return "__blood_override_$safe"
    }

    fun applyHtmlPatchJs(newHtml: String): String {
        val htmlQ = PageDbEditorJs.quoteJs(newHtml)
        return """
            (function(){
                try {
                    var parser = new DOMParser();
                    var doc = parser.parseFromString($htmlQ, 'text/html');
                    if (!doc || !doc.body) return 'ERR:Invalid HTML document';
                    // Swap body safely so WebView & JS bridges stay alive
                    if (doc.head) {
                        var keep = Array.prototype.slice.call(document.head.querySelectorAll('style[id^="__blood_"]'));
                        document.head.innerHTML = doc.head.innerHTML;
                        keep.forEach(function(k) { document.head.appendChild(k); });
                    }
                    document.body.innerHTML = doc.body.innerHTML;
                    if (doc.title) document.title = doc.title;
                    return 'OK';
                } catch (e) {
                    return 'ERR:' + (e.message || 'HTML patch failed');
                }
            })();
        """.trimIndent()
    }

    fun applyCssPatchJs(
        fileId: String,
        sourceUrl: String,
        isInline: Boolean,
        inlineIndex: Int,
        newCss: String,
    ): String {
        val idQ = PageDbEditorJs.quoteJs(overrideStyleId(fileId))
        val cssQ = PageDbEditorJs.quoteJs(newCss)
        val urlQ = PageDbEditorJs.quoteJs(sourceUrl)
        val disableOrig = if (isInline && inlineIndex >= 0) {
            "var st = document.querySelectorAll('style')[$inlineIndex]; if (st && (!st.id || st.id.indexOf('__blood_') !== 0)) { st.disabled = true; st.setAttribute('data-blood-orig-css', '1'); }"
        } else if (sourceUrl.isNotBlank()) {
            "Array.prototype.slice.call(document.querySelectorAll('link[rel=\"stylesheet\"], link[as=\"style\"]')).forEach(function(l){ if ((l.href||'') === $urlQ) l.disabled = true; });"
        } else {
            ""
        }
        return """
            (function(){
                try {
                    $disableOrig
                    var existing = document.getElementById($idQ);
                    if (!existing) {
                        existing = document.createElement('style');
                        existing.id = $idQ;
                        (document.head || document.documentElement).appendChild(existing);
                    }
                    existing.textContent = $cssQ;
                    return 'OK';
                } catch (e) {
                    return 'ERR:' + (e.message || 'CSS patch failed');
                }
            })();
        """.trimIndent()
    }

    fun revertCssPatchJs(
        fileId: String,
        sourceUrl: String,
        isInline: Boolean,
        inlineIndex: Int,
    ): String {
        val idQ = PageDbEditorJs.quoteJs(overrideStyleId(fileId))
        val urlQ = PageDbEditorJs.quoteJs(sourceUrl)
        val enableOrig = if (isInline && inlineIndex >= 0) {
            "var st = document.querySelectorAll('style')[$inlineIndex]; if (st) st.disabled = false;"
        } else if (sourceUrl.isNotBlank()) {
            "Array.prototype.slice.call(document.querySelectorAll('link[rel=\"stylesheet\"], link[as=\"style\"]')).forEach(function(l){ if ((l.href||'') === $urlQ) l.disabled = false; });"
        } else {
            ""
        }
        return """
            (function(){
                try {
                    $enableOrig
                    var existing = document.getElementById($idQ);
                    if (existing && existing.parentNode) existing.parentNode.removeChild(existing);
                    return 'OK';
                } catch (e) {
                    return 'ERR:' + (e.message || 'Revert failed');
                }
            })();
        """.trimIndent()
    }

    fun applyJsPatchJs(newJs: String): String {
        val jsQ = PageDbEditorJs.quoteJs(newJs)
        return """
            (function(){
                try {
                    var fn = new Function($jsQ);
                    fn();
                    return 'OK';
                } catch (e) {
                    return 'ERR:' + (e.message || String(e));
                }
            })();
        """.trimIndent()
    }

    fun prettifyCode(kind: CodebaseFileKind, source: String): String {
        return when (kind) {
            CodebaseFileKind.JSON -> PageDbEditorJs.prettyPrintJsonIfValid(source)
            CodebaseFileKind.JS -> SiteReverseEngineer.prettifyJs(source)
            CodebaseFileKind.CSS -> prettifyCss(source)
            CodebaseFileKind.HTML, CodebaseFileKind.SVG, CodebaseFileKind.XML -> prettifyHtml(source)
            CodebaseFileKind.MARKDOWN, CodebaseFileKind.GLSL, CodebaseFileKind.CUSTOM, CodebaseFileKind.ASSET -> source
        }
    }

    internal fun prettifyCss(raw: String): String {
        if (raw.length > 100_000) return raw
        val sb = StringBuilder(raw.length + raw.length / 4)
        var indent = 0
        for (ch in raw) {
            when (ch) {
                '{' -> {
                    sb.append(" {\n")
                    indent++
                    repeat(indent.coerceAtMost(8)) { sb.append("  ") }
                }
                '}' -> {
                    indent = (indent - 1).coerceAtLeast(0)
                    sb.append('\n')
                    repeat(indent.coerceAtMost(8)) { sb.append("  ") }
                    sb.append("}\n")
                    repeat(indent.coerceAtMost(8)) { sb.append("  ") }
                }
                ';' -> {
                    sb.append(";\n")
                    repeat(indent.coerceAtMost(8)) { sb.append("  ") }
                }
                else -> sb.append(ch)
            }
        }
        return sb.toString().replace(Regex("\n{3,}"), "\n\n").trim()
    }

    internal fun prettifyHtml(raw: String): String {
        if (raw.length > 100_000) return raw
        return raw.replace(Regex(">\\s*<"), ">\n<").trim()
    }
}
