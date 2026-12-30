package com.example.browser

import android.util.Log
import com.example.model.PageTelemetry
import org.json.JSONObject
import org.json.JSONTokener

object PageExtractors {
    private const val TAG = "PageExtractors"

    val HTML_EXTRACTOR_JS = """
        (function() {
            try {
                var doctype = document.doctype ? '<!DOCTYPE ' + document.doctype.name + '>\n' : '';
                return doctype + document.documentElement.outerHTML;
            } catch (e) {
                return '<!-- Error extracting HTML: ' + e.message + ' -->';
            }
        })();
    """.trimIndent()

    val MARKDOWN_EXTRACTOR_JS = """
        (function() {
            try {
                var skip = { SCRIPT: 1, STYLE: 1, NOSCRIPT: 1, SVG: 1, PATH: 1, IFRAME: 1, META: 1, LINK: 1, TEMPLATE: 1 };
                function clean(s) {
                    return (s || '').replace(/\s+/g, ' ');
                }
                function walk(node, depth) {
                    if (!node || depth > 40) return '';
                    if (node.nodeType === 3) return node.nodeValue.replace(/\s+/g, ' ');
                    if (node.nodeType !== 1) return '';
                    var tag = node.tagName;
                    if (skip[tag]) return '';
                    if (node.hidden || (node.getAttribute && node.getAttribute('aria-hidden') === 'true')) return '';
                    var style = window.getComputedStyle(node);
                    if (style && (style.display === 'none' || style.visibility === 'hidden')) return '';

                    if (tag === 'BR') return '\n';
                    if (tag === 'HR') return '\n\n---\n\n';
                    if (tag === 'IMG') {
                        var alt = clean(node.getAttribute('alt') || 'image').trim();
                        var src = node.currentSrc || node.getAttribute('src') || '';
                        return src ? ('![' + alt + '](' + src + ')') : '';
                    }
                    if (tag === 'PRE') {
                        var codeText = (node.innerText || node.textContent || '').replace(/\n+$/, '');
                        return '\n\n```\n' + codeText + '\n```\n\n';
                    }
                    if (tag === 'CODE' && (!node.parentElement || node.parentElement.tagName !== 'PRE')) {
                        var inline = (node.textContent || '').trim();
                        return inline ? ('`' + inline + '`') : '';
                    }
                    if (tag === 'TABLE') {
                        var rows = Array.prototype.slice.call(node.querySelectorAll('tr')).slice(0, 40);
                        if (!rows.length) return '';
                        var tableOut = '\n\n';
                        rows.forEach(function(row, idx) {
                            var cells = Array.prototype.slice.call(row.querySelectorAll('th,td')).map(function(c) {
                                return clean(c.innerText || c.textContent).trim().replace(/\|/g, '\\|');
                            });
                            if (cells.length) {
                                tableOut += '| ' + cells.join(' | ') + ' |\n';
                                if (idx === 0) {
                                    tableOut += '| ' + cells.map(function() { return '---'; }).join(' | ') + ' |\n';
                                }
                            }
                        });
                        return tableOut + '\n';
                    }

                    var inner = '';
                    for (var i = 0; i < node.childNodes.length; i++) {
                        inner += walk(node.childNodes[i], depth + 1);
                    }
                    var trimmed = inner.trim();

                    switch (tag) {
                        case 'H1': return trimmed ? '\n\n# ' + trimmed + '\n\n' : '';
                        case 'H2': return trimmed ? '\n\n## ' + trimmed + '\n\n' : '';
                        case 'H3': return trimmed ? '\n\n### ' + trimmed + '\n\n' : '';
                        case 'H4': return trimmed ? '\n\n#### ' + trimmed + '\n\n' : '';
                        case 'H5': return trimmed ? '\n\n##### ' + trimmed + '\n\n' : '';
                        case 'H6': return trimmed ? '\n\n###### ' + trimmed + '\n\n' : '';
                        case 'P': return trimmed ? '\n\n' + trimmed + '\n\n' : '';
                        case 'BLOCKQUOTE':
                            if (!trimmed) return '';
                            return '\n\n' + trimmed.split('\n').map(function(l) { return '> ' + l; }).join('\n') + '\n\n';
                        case 'LI': return trimmed ? '\n- ' + trimmed.replace(/\n+/g, ' ') : '';
                        case 'UL':
                        case 'OL': return trimmed ? '\n' + inner.trim() + '\n\n' : '';
                        case 'STRONG':
                        case 'B': return trimmed ? '**' + trimmed + '**' : '';
                        case 'EM':
                        case 'I': return trimmed ? '_' + trimmed + '_' : '';
                        case 'A':
                            var href = node.href || node.getAttribute('href') || '';
                            if (!trimmed) return '';
                            if (!href || href.indexOf('javascript:') === 0) return trimmed;
                            return '[' + trimmed.replace(/\n+/g, ' ') + '](' + href + ')';
                        case 'ARTICLE':
                        case 'SECTION':
                        case 'DIV':
                        case 'MAIN':
                        case 'HEADER':
                        case 'FOOTER':
                            return inner ? '\n' + inner + '\n' : '';
                        default:
                            return inner;
                    }
                }

                var root = document.querySelector('main, article, [role="main"]') || document.body;
                var header = '# ' + (document.title || location.hostname) + '\n\n'
                    + '> Source: ' + location.href + '\n\n---\n\n';
                var bodyMd = walk(root, 0)
                    .replace(/[ \t]+\n/g, '\n')
                    .replace(/\n{3,}/g, '\n\n')
                    .trim();
                return header + bodyMd;
            } catch (e) {
                return 'Error extracting Markdown: ' + e.message;
            }
        })();
    """.trimIndent()

    val JSON_EXTRACTOR_JS = """
        (function() {
            try {
                function meta(name) {
                    var el = document.querySelector('meta[name="' + name + '"], meta[property="' + name + '"]');
                    return el ? (el.getAttribute('content') || '') : null;
                }
                var headings = Array.prototype.slice.call(document.querySelectorAll('h1,h2,h3,h4'))
                    .slice(0, 60)
                    .map(function(h) {
                        return { level: h.tagName.toLowerCase(), text: (h.innerText || h.textContent || '').trim().replace(/\s+/g, ' ') };
                    })
                    .filter(function(h) { return h.text.length > 0; });

                var seenLinks = {};
                var links = [];
                var anchors = document.querySelectorAll('a[href]');
                for (var i = 0; i < anchors.length && links.length < 80; i++) {
                    var href = anchors[i].href;
                    var text = (anchors[i].innerText || anchors[i].textContent || '').trim().replace(/\s+/g, ' ').slice(0, 120);
                    if (href && href.indexOf('http') === 0 && !seenLinks[href]) {
                        seenLinks[href] = 1;
                        links.push({ text: text, href: href });
                    }
                }

                var images = Array.prototype.slice.call(document.querySelectorAll('img[src]'))
                    .slice(0, 40)
                    .map(function(img) {
                        return {
                            alt: (img.getAttribute('alt') || '').trim(),
                            src: img.currentSrc || img.src,
                            width: img.naturalWidth || 0,
                            height: img.naturalHeight || 0
                        };
                    });

                var bodyText = document.body ? (document.body.innerText || '').trim() : '';
                var words = bodyText ? bodyText.split(/\s+/).filter(Boolean).length : 0;
                var canonicalEl = document.querySelector('link[rel="canonical"]');

                var data = {
                    title: document.title || '',
                    url: location.href,
                    origin: location.origin,
                    canonical: canonicalEl ? canonicalEl.href : null,
                    lang: document.documentElement.lang || null,
                    charset: document.characterSet || 'UTF-8',
                    description: meta('description') || meta('og:description'),
                    openGraph: {
                        title: meta('og:title'),
                        type: meta('og:type'),
                        image: meta('og:image'),
                        siteName: meta('og:site_name')
                    },
                    stats: {
                        domNodes: document.getElementsByTagName('*').length,
                        wordCount: words,
                        htmlBytes: document.documentElement.outerHTML.length,
                        links: anchors.length,
                        images: document.querySelectorAll('img').length,
                        scripts: document.querySelectorAll('script').length,
                        stylesheets: document.querySelectorAll('link[rel="stylesheet"], style').length,
                        forms: document.querySelectorAll('form').length
                    },
                    headings: headings,
                    links: links,
                    images: images
                };
                return JSON.stringify(data, null, 2);
            } catch (e) {
                return JSON.stringify({ error: e.message }, null, 2);
            }
        })();
    """.trimIndent()

    val TEXT_EXTRACTOR_JS = """
        (function() {
            try {
                var root = document.querySelector('main, article, [role="main"]') || document.body;
                var title = document.title || location.hostname;
                var text = root ? (root.innerText || root.textContent || '') : '';
                text = text.replace(/\r/g, '').replace(/[ \t]+\n/g, '\n').replace(/\n{3,}/g, '\n\n').trim();
                return title + '\n' + location.href + '\n' + '—'.repeat(32) + '\n\n' + text;
            } catch (e) {
                return 'Error extracting text: ' + e.message;
            }
        })();
    """.trimIndent()

    val TELEMETRY_JS = """
        (function() {
            try {
                var bodyText = document.body ? (document.body.innerText || '').trim() : '';
                var words = bodyText ? bodyText.split(/\s+/).filter(Boolean).length : 0;
                return JSON.stringify({
                    domNodes: document.getElementsByTagName('*').length,
                    htmlBytes: document.documentElement.outerHTML.length,
                    wordCount: words,
                    linkCount: document.querySelectorAll('a[href]').length,
                    imageCount: document.querySelectorAll('img').length,
                    scriptCount: document.querySelectorAll('script').length
                });
            } catch (e) {
                return '{}';
            }
        })();
    """.trimIndent()

    fun buildDarkCssScript(enabled: Boolean): String {
        return if (enabled) {
            """
            (function() {
                var id = '__blood_force_dark__';
                if (document.getElementById(id)) return;
                var style = document.createElement('style');
                style.id = id;
                style.textContent = 'html { filter: invert(0.92) hue-rotate(180deg) !important; background: #111 !important; } img, video, picture, canvas, svg image { filter: invert(1) hue-rotate(180deg) !important; }';
                (document.head || document.documentElement).appendChild(style);
            })();
            """.trimIndent()
        } else {
            """
            (function() {
                var el = document.getElementById('__blood_force_dark__');
                if (el && el.parentNode) el.parentNode.removeChild(el);
            })();
            """.trimIndent()
        }
    }

    /**
     * WebView.evaluateJavascript returns a JSON-encoded string literal (e.g. "\"hello\\nworld\"").
     * This safely decodes it into the raw string without corrupting escapes or unicode.
     */
    fun decodeJsString(rawResult: String?): String {
        if (rawResult.isNullOrEmpty() || rawResult == "null") return ""
        return try {
            val parsed = JSONTokener(rawResult).nextValue()
            parsed?.toString().orEmpty()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to decode JS result", e)
            rawResult.trim('"')
        }
    }

    fun parseTelemetry(rawResult: String?, existing: PageTelemetry): PageTelemetry {
        val jsonText = decodeJsString(rawResult)
        if (jsonText.isBlank()) return existing
        return try {
            val obj = JSONObject(jsonText)
            existing.copy(
                domNodes = obj.optInt("domNodes", existing.domNodes),
                htmlBytes = obj.optInt("htmlBytes", existing.htmlBytes),
                wordCount = obj.optInt("wordCount", existing.wordCount),
                linkCount = obj.optInt("linkCount", existing.linkCount),
                imageCount = obj.optInt("imageCount", existing.imageCount),
                scriptCount = obj.optInt("scriptCount", existing.scriptCount),
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse telemetry JSON", e)
            existing
        }
    }

    fun formatBytes(bytes: Int): String {
        return when {
            bytes < 1024 -> "${bytes} B"
            bytes < 1024 * 1024 -> String.format("%.1f KB", bytes / 1024f)
            else -> String.format("%.2f MB", bytes / (1024f * 1024f))
        }
    }
}
