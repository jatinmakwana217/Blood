package com.example.browser

import com.example.model.CodebaseFileKind
import com.example.model.ConsoleLanguage

/**
 * Safe client-side multi-language injector and file helper for Blood Browser.
 * Supports executing/injecting every native browser language (HTML, CSS, JS, SVG,
 * Markdown-to-HTML, JSON, XML, GLSL shader tags, and Web Workers) directly into the
 * loaded webpage, while clearly flagging server-only languages (.py, .php, .go, .rs, etc.)
 * as editable workspace files that require a backend runtime to execute.
 */
object MultiLangCodeInjector {

    val newFilePresets: List<Triple<String, String, CodebaseFileKind>> = listOf(
        Triple("script.js", "JS", CodebaseFileKind.JS),
        Triple("styles.css", "CSS", CodebaseFileKind.CSS),
        Triple("fragment.html", "HTML", CodebaseFileKind.HTML),
        Triple("graphic.svg", "SVG", CodebaseFileKind.SVG),
        Triple("notes.md", "MD", CodebaseFileKind.MARKDOWN),
        Triple("data.json", "JSON", CodebaseFileKind.JSON),
        Triple("schema.xml", "XML", CodebaseFileKind.XML),
        Triple("shader.glsl", "GLSL", CodebaseFileKind.GLSL),
        Triple("types.ts", "TS", CodebaseFileKind.CUSTOM),
        Triple("server.py", "PY", CodebaseFileKind.CUSTOM),
        Triple("api.php", "PHP", CodebaseFileKind.CUSTOM),
        Triple("query.sql", "SQL", CodebaseFileKind.CUSTOM),
    )

    fun detectLanguageFromFileName(fileName: String): Pair<CodebaseFileKind, String> {
        val ext = fileName.trim().substringAfterLast('.', "").lowercase()
        val kind = when (ext) {
            "html", "htm" -> CodebaseFileKind.HTML
            "css", "scss", "less" -> CodebaseFileKind.CSS
            "js", "mjs", "cjs", "jsx" -> CodebaseFileKind.JS
            "svg" -> CodebaseFileKind.SVG
            "json", "webmanifest" -> CodebaseFileKind.JSON
            "xml", "rss", "atom", "xsl" -> CodebaseFileKind.XML
            "md", "markdown" -> CodebaseFileKind.MARKDOWN
            "glsl", "frag", "vert", "wgsl" -> CodebaseFileKind.GLSL
            "png", "jpg", "jpeg", "webp", "gif", "ico", "woff", "woff2", "mp4", "mp3" -> CodebaseFileKind.ASSET
            else -> CodebaseFileKind.CUSTOM
        }
        return kind to ext
    }

    fun isBrowserExecutable(fileName: String, kind: CodebaseFileKind): Boolean {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when (kind) {
            CodebaseFileKind.HTML,
            CodebaseFileKind.CSS,
            CodebaseFileKind.JS,
            CodebaseFileKind.SVG,
            CodebaseFileKind.JSON,
            CodebaseFileKind.XML,
            CodebaseFileKind.MARKDOWN,
            CodebaseFileKind.GLSL,
            -> ext != "scss" && ext != "less" && ext != "jsx"
            CodebaseFileKind.CUSTOM, CodebaseFileKind.ASSET -> false
        }
    }

    fun runtimeLabel(fileName: String, kind: CodebaseFileKind): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when {
            ext == "ts" || ext == "tsx" -> "TypeScript (needs bundler/build to run in browser)"
            ext == "py" -> "Python (server/WASM runtime needed)"
            ext == "php" -> "PHP (server-side language)"
            ext == "go" -> "Go (compiled server/WASM language)"
            ext == "rs" -> "Rust (compiled server/WASM language)"
            ext == "sql" -> "SQL (use DB Console for IndexedDB/Storage)"
            ext == "java" || ext == "kt" -> "JVM language (server-side)"
            kind == CodebaseFileKind.CUSTOM -> "Custom code buffer (edit & export)"
            isBrowserExecutable(fileName, kind) -> "Runs live in browser"
            else -> "Static asset"
        }
    }

    fun starterCodeFor(kind: CodebaseFileKind, fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when (kind) {
            CodebaseFileKind.JS -> """
                // Live JavaScript injected into ${'$'}{location.host}
                console.log('[Blood IDE] Running $fileName on', location.href);
            """.trimIndent().replace("\${location.host}", "page")
            CodebaseFileKind.CSS -> """
                /* Live CSS override */
                body {
                    /* background: #0B0B0F !important; */
                }
            """.trimIndent()
            CodebaseFileKind.HTML -> """
                <div style="padding:12px;border:1px solid #F43F5E;border-radius:10px;background:#16161D;color:#F4F4F5;">
                    <strong>Injected HTML</strong> from $fileName
                </div>
            """.trimIndent()
            CodebaseFileKind.SVG -> """
                <svg xmlns="http://www.w3.org/2000/svg" width="120" height="40" viewBox="0 0 120 40">
                    <rect width="120" height="40" rx="8" fill="#F43F5E"/>
                    <text x="60" y="25" font-size="14" font-family="monospace" fill="#FFFFFF" text-anchor="middle">BLOOD</text>
                </svg>
            """.trimIndent()
            CodebaseFileKind.MARKDOWN -> """
                # Injected Note
                Rendered from **$fileName** directly into the page.
                - Live edit anytime
                - Export or copy cleanly
            """.trimIndent()
            CodebaseFileKind.JSON -> "{\n  \"source\": \"$fileName\",\n  \"enabled\": true\n}"
            CodebaseFileKind.XML -> "<config source=\"$fileName\">\n  <enabled>true</enabled>\n</config>"
            CodebaseFileKind.GLSL -> """
                precision mediump float;
                uniform vec2 u_resolution;
                void main() {
                    vec2 uv = gl_FragCoord.xy / u_resolution;
                    gl_FragColor = vec4(uv.x, 0.25, 0.37, 1.0);
                }
            """.trimIndent()
            CodebaseFileKind.CUSTOM -> when (ext) {
                "py" -> "# Python workspace file (export to run on server)\ndef hello():\n    return \"Hello from $fileName\"\n"
                "php" -> "<?php\n// PHP workspace file (export to run on server)\necho \"Hello from $fileName\";\n"
                "ts", "tsx" -> "// TypeScript workspace file\ninterface Item {\n    id: string;\n    name: string;\n}\n"
                "sql" -> "-- SQL draft (for browser storage, use DB Editor query console)\nSELECT * FROM items LIMIT 25;\n"
                else -> "// Custom file: $fileName\n"
            }
            CodebaseFileKind.ASSET -> ""
        }
    }

    fun quickSnippetsFor(lang: ConsoleLanguage): List<String> = when (lang) {
        ConsoleLanguage.JS -> listOf(
            "document.title",
            "location.href",
            "document.querySelectorAll('a').length",
            "Object.keys(localStorage)",
        )
        ConsoleLanguage.HTML -> listOf(
            "<div style='padding:10px;background:#F43F5E;color:#fff;border-radius:8px'>Hello</div>",
            "<button onclick=\"alert('Blood!')\">Click Me</button>",
        )
        ConsoleLanguage.CSS -> listOf(
            "body { background: #0B0B0F !important; color: #F4F4F5 !important; }",
            "a { outline: 1px dashed #F43F5E !important; }",
            "img { border-radius: 12px !important; }",
        )
        ConsoleLanguage.SVG -> listOf(
            "<svg width='80' height='80' viewBox='0 0 80 80'><circle cx='40' cy='40' r='32' fill='#F43F5E'/></svg>",
        )
        ConsoleLanguage.MARKDOWN -> listOf(
            "# Note\nInjected **Markdown** overlay!",
            "## Checklist\n- Item A\n- Item B",
        )
        ConsoleLanguage.JSON -> listOf(
            "{\"debug\":true,\"note\":\"injected\"}",
        )
        ConsoleLanguage.XML -> listOf(
            "<blood><status>active</status></blood>",
        )
        ConsoleLanguage.GLSL -> listOf(
            "precision mediump float; void main(){ gl_FragColor=vec4(0.95,0.25,0.37,1.0); }",
        )
        ConsoleLanguage.WORKER -> listOf(
            "postMessage({ time: Date.now(), msg: 'Worker alive' });",
        )
    }

    fun escapeHtml(raw: String): String = buildString(raw.length) {
        for (ch in raw) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&#39;")
                else -> append(ch)
            }
        }
    }

    fun markdownToHtml(md: String): String {
        val lines = md.replace("\r\n", "\n").split('\n')
        val out = StringBuilder()
        var inCode = false
        var inList = false
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("```")) {
                if (inList) { out.append("</ul>\n"); inList = false }
                if (!inCode) {
                    out.append("<pre style=\"background:#111118;padding:10px;border-radius:8px;overflow:auto;\"><code>")
                    inCode = true
                } else {
                    out.append("</code></pre>\n")
                    inCode = false
                }
                continue
            }
            if (inCode) {
                out.append(escapeHtml(line)).append('\n')
                continue
            }
            if (trimmed.isEmpty()) {
                if (inList) { out.append("</ul>\n"); inList = false }
                continue
            }
            when {
                trimmed.startsWith("### ") -> {
                    if (inList) { out.append("</ul>\n"); inList = false }
                    out.append("<h3>").append(inlineMd(trimmed.substring(4))).append("</h3>\n")
                }
                trimmed.startsWith("## ") -> {
                    if (inList) { out.append("</ul>\n"); inList = false }
                    out.append("<h2>").append(inlineMd(trimmed.substring(3))).append("</h2>\n")
                }
                trimmed.startsWith("# ") -> {
                    if (inList) { out.append("</ul>\n"); inList = false }
                    out.append("<h1>").append(inlineMd(trimmed.substring(2))).append("</h1>\n")
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    if (!inList) { out.append("<ul>\n"); inList = true }
                    out.append("<li>").append(inlineMd(trimmed.substring(2))).append("</li>\n")
                }
                trimmed.startsWith("> ") -> {
                    if (inList) { out.append("</ul>\n"); inList = false }
                    out.append("<blockquote style=\"border-left:3px solid #F43F5E;padding-left:10px;opacity:0.85;\">")
                        .append(inlineMd(trimmed.substring(2))).append("</blockquote>\n")
                }
                else -> {
                    if (inList) { out.append("</ul>\n"); inList = false }
                    out.append("<p>").append(inlineMd(trimmed)).append("</p>\n")
                }
            }
        }
        if (inList) out.append("</ul>\n")
        if (inCode) out.append("</code></pre>\n")
        return out.toString()
    }

    private fun inlineMd(text: String): String {
        var s = escapeHtml(text)
        s = s.replace(Regex("`([^`]+)`"), "<code style=\"background:#22222E;padding:1px 4px;border-radius:4px;\">$1</code>")
        s = s.replace(Regex("\\*\\*([^*]+)\\*\\*"), "<strong>$1</strong>")
        s = s.replace(Regex("\\*([^*]+)\\*"), "<em>$1</em>")
        s = s.replace(Regex("\\[([^]]+)]\\((https?://[^)\\s]+)\\)"), "<a href=\"$2\" style=\"color:#F43F5E;\">$1</a>")
        return s
    }

    fun buildInjectSnippetJs(
        lang: ConsoleLanguage,
        code: String,
        idSuffix: String = "console",
    ): String {
        val safeSuffix = idSuffix.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "custom" }
        val qCode = PageDbEditorJs.quoteJs(code)
        return when (lang) {
            ConsoleLanguage.JS -> """
                (function(){
                    try {
                        var __r = (0, eval)($qCode);
                        if (__r === undefined) return 'OK (undefined)';
                        try { return typeof __r === 'object' ? JSON.stringify(__r, null, 2).slice(0, 4000) : String(__r); } catch (_) { return String(__r); }
                    } catch (e) {
                        return 'ERR:' + (e.message || String(e));
                    }
                })();
            """.trimIndent()

            ConsoleLanguage.CSS -> {
                val idQ = PageDbEditorJs.quoteJs("__blood_inject_css_$safeSuffix")
                """
                    (function(){
                        try {
                            var s = document.getElementById($idQ);
                            if (!s) {
                                s = document.createElement('style');
                                s.id = $idQ;
                                (document.head || document.documentElement).appendChild(s);
                            }
                            s.textContent = $qCode;
                            return 'OK: Injected CSS (' + s.textContent.length + ' chars)';
                        } catch (e) {
                            return 'ERR:' + (e.message || String(e));
                        }
                    })();
                """.trimIndent()
            }

            ConsoleLanguage.HTML, ConsoleLanguage.SVG -> {
                val idQ = PageDbEditorJs.quoteJs("__blood_inject_${lang.name.lowercase()}_$safeSuffix")
                """
                    (function(){
                        try {
                            var host = document.getElementById($idQ);
                            if (!host) {
                                host = document.createElement('div');
                                host.id = $idQ;
                                host.setAttribute('data-blood-injected', '${lang.name.lowercase()}');
                                (document.body || document.documentElement).appendChild(host);
                            }
                            host.innerHTML = $qCode;
                            return 'OK: Injected ${lang.label} into page DOM';
                        } catch (e) {
                            return 'ERR:' + (e.message || String(e));
                        }
                    })();
                """.trimIndent()
            }

            ConsoleLanguage.MARKDOWN -> {
                val html = "<article style=\"font-family:system-ui,sans-serif;background:#111118;color:#F4F4F5;padding:16px;margin:12px;border-radius:12px;border:1px solid #F43F5E;\">${markdownToHtml(code)}</article>"
                val htmlQ = PageDbEditorJs.quoteJs(html)
                val idQ = PageDbEditorJs.quoteJs("__blood_inject_md_$safeSuffix")
                """
                    (function(){
                        try {
                            var host = document.getElementById($idQ);
                            if (!host) {
                                host = document.createElement('div');
                                host.id = $idQ;
                                (document.body || document.documentElement).appendChild(host);
                            }
                            host.innerHTML = $htmlQ;
                            return 'OK: Rendered Markdown & injected into page';
                        } catch (e) {
                            return 'ERR:' + (e.message || String(e));
                        }
                    })();
                """.trimIndent()
            }

            ConsoleLanguage.JSON -> {
                val idQ = PageDbEditorJs.quoteJs("__blood_data_json_$safeSuffix")
                """
                    (function(){
                        try {
                            var parsed = JSON.parse($qCode);
                            var el = document.getElementById($idQ);
                            if (!el) {
                                el = document.createElement('script');
                                el.id = $idQ;
                                el.type = 'application/json';
                                (document.head || document.documentElement).appendChild(el);
                            }
                            el.textContent = JSON.stringify(parsed, null, 2);
                            window.__bloodData = window.__bloodData || {};
                            window.__bloodData[$idQ] = parsed;
                            return 'OK: Valid JSON stored in window.__bloodData[' + $idQ + ']';
                        } catch (e) {
                            return 'ERR:Invalid JSON — ' + (e.message || String(e));
                        }
                    })();
                """.trimIndent()
            }

            ConsoleLanguage.XML -> {
                val idQ = PageDbEditorJs.quoteJs("__blood_data_xml_$safeSuffix")
                """
                    (function(){
                        try {
                            var doc = new DOMParser().parseFromString($qCode, 'application/xml');
                            var parseErr = doc.querySelector('parsererror');
                            if (parseErr) return 'ERR:Invalid XML — ' + parseErr.textContent.slice(0, 120);
                            var el = document.getElementById($idQ);
                            if (!el) {
                                el = document.createElement('script');
                                el.id = $idQ;
                                el.type = 'application/xml';
                                (document.head || document.documentElement).appendChild(el);
                            }
                            el.textContent = $qCode;
                            return 'OK: Valid XML injected into <head>';
                        } catch (e) {
                            return 'ERR:' + (e.message || String(e));
                        }
                    })();
                """.trimIndent()
            }

            ConsoleLanguage.GLSL -> {
                val idQ = PageDbEditorJs.quoteJs("__blood_shader_$safeSuffix")
                """
                    (function(){
                        try {
                            var el = document.getElementById($idQ);
                            if (!el) {
                                el = document.createElement('script');
                                el.id = $idQ;
                                el.type = 'x-shader/x-fragment';
                                (document.head || document.documentElement).appendChild(el);
                            }
                            el.textContent = $qCode;
                            return 'OK: GLSL shader injected into <head>';
                        } catch (e) {
                            return 'ERR:' + (e.message || String(e));
                        }
                    })();
                """.trimIndent()
            }

            ConsoleLanguage.WORKER -> """
                (function(){
                    try {
                        var blob = new Blob([$qCode], { type: 'application/javascript' });
                        var url = URL.createObjectURL(blob);
                        var w = new Worker(url);
                        w.onmessage = function(ev) { console.log('[Blood Worker]', JSON.stringify(ev.data)); };
                        w.onerror = function(err) { console.error('[Blood Worker Error]', err.message || err); };
                        window.__bloodLastWorker = w;
                        return 'OK: Web Worker started (check console for messages)';
                    } catch (e) {
                        return 'ERR:' + (e.message || String(e));
                    }
                })();
            """.trimIndent()
        }
    }

    fun buildReplaceSvgJs(svgIndex: Int, newSvgMarkup: String): String {
        val qSvg = PageDbEditorJs.quoteJs(newSvgMarkup)
        return """
            (function(){
                try {
                    var svgs = document.querySelectorAll('svg');
                    var target = svgs[$svgIndex];
                    if (!target) return 'ERR:SVG element not found on page';
                    var tmp = document.createElement('div');
                    tmp.innerHTML = $qSvg.trim();
                    var replacement = tmp.querySelector('svg');
                    if (!replacement) return 'ERR:Markup must contain an <svg> element';
                    target.parentNode.replaceChild(replacement, target);
                    return 'OK: Replaced SVG #$svgIndex';
                } catch (e) {
                    return 'ERR:' + (e.message || String(e));
                }
            })();
        """.trimIndent()
    }
}
