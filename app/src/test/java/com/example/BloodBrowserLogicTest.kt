package com.example

import com.example.browser.OmniboxAction
import com.example.browser.TrackerShield
import com.example.browser.UrlAndCommandParser
import com.example.model.AppScreen
import com.example.model.OutputMode
import com.example.model.SearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BloodBrowserLogicTest {

    @Test
    fun parsesBloodCliExtractCommands() {
        assertEquals(
            OmniboxAction.Navigate("https://example.com", OutputMode.MARKDOWN),
            UrlAndCommandParser.parse("md example.com", SearchEngine.DUCKDUCKGO),
        )
        assertEquals(
            OmniboxAction.Navigate("https://github.com/context-dot-dev/blood-browser", OutputMode.JSON),
            UrlAndCommandParser.parse("blood json github.com/context-dot-dev/blood-browser", SearchEngine.DUCKDUCKGO),
        )
        assertEquals(
            OmniboxAction.SwitchMode(OutputMode.HTML),
            UrlAndCommandParser.parse("html", SearchEngine.DUCKDUCKGO),
        )
        assertEquals(
            OmniboxAction.SwitchMode(OutputMode.TEXT),
            UrlAndCommandParser.parse("read", SearchEngine.DUCKDUCKGO),
        )
    }

    @Test
    fun parsesUtilityCommands() {
        assertEquals(OmniboxAction.ExportPdf, UrlAndCommandParser.parse("pdf", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.TakeScreenshot, UrlAndCommandParser.parse("shot", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.SetShield(false), UrlAndCommandParser.parse("shield off", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.OpenScreen(AppScreen.NETWORK), UrlAndCommandParser.parse("net", SearchEngine.DUCKDUCKGO))
    }

    @Test
    fun resolvesUrlsAndSearchQueries() {
        assertEquals("https://example.com", UrlAndCommandParser.resolveUrlOrSearch("example.com", SearchEngine.DUCKDUCKGO))
        assertEquals("http://localhost:8080", UrlAndCommandParser.resolveUrlOrSearch("localhost:8080", SearchEngine.DUCKDUCKGO))
        assertEquals(
            "https://duckduckgo.com/?q=kotlin+compose",
            UrlAndCommandParser.resolveUrlOrSearch("kotlin compose", SearchEngine.DUCKDUCKGO),
        )
    }

    @Test
    fun blocksKnownTrackersAndSubdomains() {
        assertTrue(TrackerShield.isBlocked("www.google-analytics.com"))
        assertTrue(TrackerShield.isBlocked("stats.g.doubleclick.net"))
        assertTrue(TrackerShield.isBlocked("connect.facebook.net"))
        assertFalse(TrackerShield.isBlocked("example.com"))
        assertFalse(TrackerShield.isBlocked("github.com"))
    }

    @Test
    fun classifiesAllSupportedFileKinds() {
        assertEquals(com.example.model.FileKind.VIDEO, com.example.files.FileInspector.classifyKind("video/mp4", "mp4"))
        assertEquals(com.example.model.FileKind.IMAGE, com.example.files.FileInspector.classifyKind("image/jpeg", "jpg"))
        assertEquals(com.example.model.FileKind.AUDIO, com.example.files.FileInspector.classifyKind("audio/mpeg", "mp3"))
        assertEquals(com.example.model.FileKind.PDF, com.example.files.FileInspector.classifyKind("application/pdf", "pdf"))
        assertEquals(com.example.model.FileKind.HTML, com.example.files.FileInspector.classifyKind("text/html", "html"))
        assertEquals(com.example.model.FileKind.JSON, com.example.files.FileInspector.classifyKind("application/json", "json"))
        assertEquals(com.example.model.FileKind.MARKDOWN, com.example.files.FileInspector.classifyKind("text/plain", "md"))
        assertEquals(com.example.model.FileKind.ARCHIVE, com.example.files.FileInspector.classifyKind("application/zip", "zip"))
        assertEquals(com.example.model.FileKind.BINARY, com.example.files.FileInspector.classifyKind("application/octet-stream", "bin"))
    }

    @Test
    fun parsesMediaAndFileCommands() {
        assertEquals(OmniboxAction.PickAnyFile, UrlAndCommandParser.parse("file", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.PickVideo, UrlAndCommandParser.parse("video", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.PickPhoto, UrlAndCommandParser.parse("photo", SearchEngine.DUCKDUCKGO))
    }

    @Test
    fun parsesPowerUserUpgradeCommands() {
        assertEquals(OmniboxAction.OpenScreen(AppScreen.CONSOLE), UrlAndCommandParser.parse("console", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.OpenScreen(AppScreen.CONSOLE), UrlAndCommandParser.parse("devtools", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.OpenScreen(AppScreen.DOWNLOADS), UrlAndCommandParser.parse("dl", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.OpenScreen(AppScreen.DOWNLOADS), UrlAndCommandParser.parse("downloads", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.SpeakPage, UrlAndCommandParser.parse("speak", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.SpeakPage, UrlAndCommandParser.parse("tts", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.TranslatePage, UrlAndCommandParser.parse("translate", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.OpenWayback, UrlAndCommandParser.parse("archive", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.ReopenClosedTab, UrlAndCommandParser.parse("reopen", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.DuplicateTab, UrlAndCommandParser.parse("dup", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.ScrollPage(true), UrlAndCommandParser.parse("top", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.ScrollPage(false), UrlAndCommandParser.parse("bottom", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.FullPageScreenshot, UrlAndCommandParser.parse("fullshot", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.SetZoom(125), UrlAndCommandParser.parse("zoom 125", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.SetZoom(200), UrlAndCommandParser.parse("zoom 500%", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.SetZoom(75), UrlAndCommandParser.parse("zoom 20", SearchEngine.DUCKDUCKGO))
    }

    @Test
    fun parsesAdBlockerAndPageEditorCommands() {
        assertEquals(OmniboxAction.OpenScreen(AppScreen.AD_BLOCKER), UrlAndCommandParser.parse("adblock", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.OpenScreen(AppScreen.AD_BLOCKER), UrlAndCommandParser.parse("ads", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.SetShield(false), UrlAndCommandParser.parse("ads off", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.SetShield(true), UrlAndCommandParser.parse("ads on", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.ToggleSiteAllowlist, UrlAndCommandParser.parse("allow", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.ToggleEditMode, UrlAndCommandParser.parse("edit", SearchEngine.DUCKDUCKGO))
    }

    @Test
    fun adBlockerHandlesCustomRulesAllowlistAndPaths() {
        assertEquals("ads.example.com", TrackerShield.normalizeDomain("https://www.ads.example.com/banner.js"))
        assertEquals("", TrackerShield.normalizeDomain("not a domain"))
        val settings = com.example.model.BrowserSettings(
            trackerShieldEnabled = true,
            customBlockedDomains = setOf("spamnet.test"),
            adBlockAllowlist = setOf("trusted.example"),
        )
        assertTrue(TrackerShield.shouldBlockRequest("https://sub.spamnet.test/ad.js", "sub.spamnet.test", "news.com", false, settings))
        assertTrue(TrackerShield.shouldBlockRequest("https://cdn.other.net/ads/banner/1.js", "cdn.other.net", "news.com", false, settings))
        assertFalse(TrackerShield.shouldBlockRequest("https://doubleclick.net/pixel", "doubleclick.net", "trusted.example", false, settings))
        assertFalse(TrackerShield.shouldBlockRequest("https://news.com/ads/banner/1.js", "news.com", "news.com", false, settings))
        assertFalse(TrackerShield.shouldBlockRequest("https://doubleclick.net/", "doubleclick.net", "news.com", true, settings))
    }

    @Test
    fun parsesReverseEngineerCommands() {
        listOf("reverse", "xray", "re", "analyze", "blueprint").forEach { cmd ->
            assertEquals(
                OmniboxAction.OpenScreen(AppScreen.REVERSE_ENGINEER),
                UrlAndCommandParser.parse(cmd, SearchEngine.DUCKDUCKGO),
            )
        }
    }

    @Test
    fun formatsSiteBlueprintMarkdownReport() {
        val bp = com.example.model.SiteBlueprint(
            url = "https://example.com",
            title = "Example App",
            origin = "https://example.com",
            charset = "UTF-8",
            lang = "en",
            techStack = listOf("React", "Tailwind CSS"),
            domNodes = 420,
            maxDepth = 12,
            htmlBytes = 15360,
            externalScripts = 5,
            inlineScripts = 2,
            stylesheetsCount = 2,
            imageCount = 8,
            svgCount = 4,
            iframeCount = 0,
            linkCount = 19,
            externalLinkCount = 3,
            colors = listOf("#0B0B0F", "#F43F5E"),
            fonts = listOf("Inter", "JetBrains Mono"),
            apiEndpoints = listOf("https://example.com/api/v1/items"),
            scripts = listOf("https://example.com/app.js"),
            headings = listOf("H1: Welcome"),
        )
        val report = com.example.browser.SiteReverseEngineer.toMarkdownReport(bp)
        assertTrue(report.contains("# Site Blueprint: Example App"))
        assertTrue(report.contains("React, Tailwind CSS"))
        assertTrue(report.contains("DOM Nodes: 420 (max depth 12)"))
        assertTrue(report.contains("#0B0B0F, #F43F5E"))
        assertTrue(report.contains("https://example.com/api/v1/items"))
        assertTrue(report.contains("H1: Welcome"))
    }

    @Test
    fun extractsJsInsightsAndPrettifiesSource() {
        val sample = """
            const apiUrl="https://api.example.com/v2/users";const ws="wss://rt.example.com/socket";
            function fetchOrders(){return fetch("/api/orders");}
            class SyncEngine{constructor(){localStorage.setItem("k","v");indexedDB.open("appdb");}}
            // uses firebase
        """.trimIndent()
        val insights = com.example.browser.SiteReverseEngineer.extractJsInsights(sample)
        assertTrue(insights.endpoints.contains("https://api.example.com/v2/users"))
        assertTrue(insights.endpoints.contains("/api/orders"))
        assertTrue(insights.webSockets.contains("wss://rt.example.com/socket"))
        assertTrue(insights.symbols.contains("fetchOrders"))
        assertTrue(insights.symbols.contains("SyncEngine"))
        assertTrue(insights.storageRefs.contains("localStorage"))
        assertTrue(insights.storageRefs.contains("IndexedDB"))
        assertTrue(insights.storageRefs.contains("fetch()"))
        assertTrue(insights.backendHints.contains("Firebase / Firestore"))

        val pretty = com.example.browser.SiteReverseEngineer.prettifyJs("function a(){const x=1;return x;}")
        assertTrue(pretty.contains("{\n"))
        assertTrue(pretty.contains(";\n"))
    }

    @Test
    fun parsesDbEditorCommandsAndFormatsJson() {
        listOf("db", "database", "storage").forEach { cmd ->
            assertEquals(
                OmniboxAction.OpenDbEditor,
                UrlAndCommandParser.parse(cmd, SearchEngine.DUCKDUCKGO),
            )
        }
        val pretty = com.example.browser.PageDbEditorJs.prettyPrintJsonIfValid("{\"a\":1,\"b\":[2,3]}")
        assertTrue(pretty.contains("\"a\": 1"))
        assertTrue(pretty.contains("\n"))
        val js = com.example.browser.PageDbEditorJs.setLocalStorageJs("user's", "val\"1")
        assertTrue(js.contains("localStorage.setItem"))
    }

    @Test
    fun sanitizesAndBuildsLiveCssPropertyJs() {
        assertEquals("margin-top", com.example.browser.PageEditorJs.sanitizeCssProperty(" Margin-Top "))
        assertEquals("", com.example.browser.PageEditorJs.sanitizeCssProperty("color:red;alert(1)"))
        val cssJs = com.example.browser.PageEditorJs.applyCssPropertyJs("padding-left", "16px", recordUndo = true)
        assertTrue(cssJs.contains("el.style.setProperty"))
        assertTrue(cssJs.contains("\"padding-left\""))
        assertTrue(cssJs.contains("\"16px\""))
        assertTrue(cssJs.contains("__bloodUndoStack"))
    }

    @Test
    fun detectsMagicSignaturesHashesAndApkCommands() {
        assertEquals(
            com.example.model.FileKind.APK,
            com.example.files.FileInspector.classifyKind("application/octet-stream", "apk"),
        )
        assertEquals(
            com.example.model.FileKind.ARCHIVE,
            com.example.files.FileInspector.classifyKind("application/zip", "zip"),
        )
        val mzSig = com.example.files.FileIntegrityAndApkInspector.detectMagicSignature(byteArrayOf(0x4D, 0x5A, 0x90.toByte(), 0x00))
        assertTrue(mzSig.startsWith("Windows PE"))
        assertTrue(
            com.example.files.FileIntegrityAndApkInspector.checkSignatureMismatch("jpg", mzSig).contains("Warning"),
        )
        val zipSig = com.example.files.FileIntegrityAndApkInspector.detectMagicSignature(byteArrayOf(0x50, 0x4B, 0x03, 0x04))
        assertTrue(zipSig.startsWith("ZIP / APK"))
        assertEquals("", com.example.files.FileIntegrityAndApkInspector.checkSignatureMismatch("apk", zipSig))
        val info = com.example.files.FileIntegrityAndApkInspector.computeIntegrity(
            java.io.ByteArrayInputStream(byteArrayOf(0x25, 0x50, 0x44, 0x46, 0x2D)),
            "pdf",
        )
        assertEquals("PDF Document", info.detectedSignature)
        assertEquals("", info.signatureWarning)
        assertEquals(64, info.sha256.length)
        listOf("scan", "check", "checker", "links", "apk", "deep", "scanner").forEach { cmd ->
            assertEquals(OmniboxAction.OpenSiteScanner, UrlAndCommandParser.parse(cmd, SearchEngine.DUCKDUCKGO))
        }
    }

    @Test
    fun buildsFullDatabaseManipulationAndDomEditJs() {
        val createJs = com.example.browser.PageDbEditorJs.createIndexedDbJs("myDb", "users", "id", true)
        assertTrue(createJs.contains("createObjectStore"))
        assertTrue(createJs.contains("\"myDb\""))
        assertTrue(createJs.contains("\"users\""))
        assertTrue(createJs.contains("autoIncrement"))

        val putOutOfLine = com.example.browser.PageDbEditorJs.putIndexedDbRecordJs("myDb", "kv", "{\"a\":1}", "\"k1\"")
        assertTrue(putOutOfLine.contains("store.put(val, explicitKey)"))

        val delRow = com.example.browser.PageDbEditorJs.deleteIndexedDbRecordJs("myDb", "kv", "\"k1\"")
        assertTrue(delRow.contains(".delete(k)"))

        val snap = com.example.browser.PageDbEditorJs.importStorageSnapshotJs("{\"localStorage\":{\"x\":\"1\"}}")
        assertTrue(snap.contains("localStorage.setItem"))

        val queryJs = com.example.browser.PageDbEditorJs.buildDbQueryJs("return 1 + 1;")
        assertTrue(queryJs.contains("onDbQueryResult"))
        assertTrue(queryJs.contains("async function"))

        val rmAttr = com.example.browser.PageEditorJs.removeAttrEditJs("disabled")
        assertTrue(rmAttr.contains("removeAttribute"))
        assertTrue(rmAttr.contains("el.disabled = false"))

        val insertJs = com.example.browser.PageEditorJs.insertAdjacentHtmlJs("afterend", "<div>hi</div>")
        assertTrue(insertJs.contains("insertBefore"))
        assertTrue(insertJs.contains("__bloodUndoStack"))

        val moveJs = com.example.browser.PageEditorJs.moveElementJs(true)
        assertTrue(moveJs.contains("previousElementSibling"))

        val inputValJs = com.example.browser.PageEditorJs.applyInputValueJs("hello")
        assertTrue(inputValJs.contains("dispatchEvent"))
    }

    @Test
    fun buildsCodebasePatchScriptsAndParsesCodeCommands() {
        listOf("code", "codebase", "ide", "src", "repo").forEach { cmd ->
            assertEquals(OmniboxAction.OpenCodebase, UrlAndCommandParser.parse(cmd, SearchEngine.DUCKDUCKGO))
        }
        val htmlPatch = com.example.browser.SiteCodebaseEngine.applyHtmlPatchJs("<html><body><h1>Hi</h1></body></html>")
        assertTrue(htmlPatch.contains("DOMParser"))
        assertTrue(htmlPatch.contains("document.body.innerHTML"))

        val cssPatch = com.example.browser.SiteCodebaseEngine.applyCssPatchJs(
            fileId = "css:ext:0",
            sourceUrl = "https://example.com/app.css",
            isInline = false,
            inlineIndex = -1,
            newCss = "body { color: #F43F5E; }",
        )
        assertTrue(cssPatch.contains("__blood_override_css_ext_0"))
        assertTrue(cssPatch.contains("l.disabled = true"))

        val cssRevert = com.example.browser.SiteCodebaseEngine.revertCssPatchJs(
            fileId = "css:ext:0",
            sourceUrl = "https://example.com/app.css",
            isInline = false,
            inlineIndex = -1,
        )
        assertTrue(cssRevert.contains("l.disabled = false"))

        val jsPatch = com.example.browser.SiteCodebaseEngine.applyJsPatchJs("window.__x = 42;")
        assertTrue(jsPatch.contains("new Function"))

        val prettyCss = com.example.browser.SiteCodebaseEngine.prettifyCss("body{color:red;margin:0;}")
        assertTrue(prettyCss.contains("{\n"))
        assertTrue(prettyCss.contains(";\n"))

        val prettyHtml = com.example.browser.SiteCodebaseEngine.prettifyHtml("<div><span>Hi</span></div>")
        assertTrue(prettyHtml.contains(">\n<"))
    }

    @Test
    fun overridesAndApiWorkbenchLogic() {
        listOf("api", "rest", "http", "postman").forEach { cmd ->
            assertEquals(OmniboxAction.OpenApiTester, UrlAndCommandParser.parse(cmd, SearchEngine.DUCKDUCKGO))
        }
        listOf("overrides", "userscripts", "rules").forEach { cmd ->
            assertEquals(OmniboxAction.OpenScreen(AppScreen.OVERRIDES), UrlAndCommandParser.parse(cmd, SearchEngine.DUCKDUCKGO))
        }

        assertTrue(com.example.browser.SiteOverridesInjector.matchesHost("*", "example.com"))
        assertTrue(com.example.browser.SiteOverridesInjector.matchesHost("example.com", "sub.example.com"))
        assertTrue(com.example.browser.SiteOverridesInjector.matchesHost("*.example.com", "www.example.com"))
        assertFalse(com.example.browser.SiteOverridesInjector.matchesHost("example.com", "notexample.com"))
        assertEquals("example.com", com.example.browser.SiteOverridesInjector.normalizePattern("https://www.Example.com/path"))

        val rules = listOf(
            com.example.data.local.SiteOverrideEntity(
                id = 1L,
                name = "Dark BG",
                hostPattern = "*",
                kind = "CSS",
                content = "body { background: #0B0B0F; }",
                enabled = true,
            ),
            com.example.data.local.SiteOverrideEntity(
                id = 2L,
                name = "Disabled JS",
                hostPattern = "*",
                kind = "JS",
                content = "window.__skip = 1;",
                enabled = false,
            ),
            com.example.data.local.SiteOverrideEntity(
                id = 3L,
                name = "Logger",
                hostPattern = "example.com",
                kind = "JS",
                content = "console.log('hi');",
                enabled = true,
            ),
        )
        val injected = com.example.browser.SiteOverridesInjector.buildInjectOverridesJs(rules)
        assertTrue(injected.contains("__blood_persist_css_1"))
        assertTrue(injected.contains("console.log('hi');"))
        assertFalse(injected.contains("__skip"))

        val headers = com.example.browser.ApiWorkbenchEngine.parseHeaders(
            "Accept: application/json\nAuthorization: Bearer abc:123\ninvalid-line\n  \nX-Test: 42",
        )
        assertEquals(3, headers.size)
        assertEquals("Authorization" to "Bearer abc:123", headers[1])
        assertEquals("https://api.example.com/v1", com.example.browser.ApiWorkbenchEngine.normalizeUrl("api.example.com/v1"))
    }

    @Test
    fun multiLanguageCodeInjectorWorks() {
        val (svgKind, svgExt) = com.example.browser.MultiLangCodeInjector.detectLanguageFromFileName("logo.svg")
        assertEquals(com.example.model.CodebaseFileKind.SVG, svgKind)
        assertEquals("svg", svgExt)
        assertTrue(com.example.browser.MultiLangCodeInjector.isBrowserExecutable("logo.svg", svgKind))

        val (pyKind, _) = com.example.browser.MultiLangCodeInjector.detectLanguageFromFileName("server.py")
        assertEquals(com.example.model.CodebaseFileKind.CUSTOM, pyKind)
        assertFalse(com.example.browser.MultiLangCodeInjector.isBrowserExecutable("server.py", pyKind))
        assertTrue(com.example.browser.MultiLangCodeInjector.runtimeLabel("server.py", pyKind).contains("Python"))

        val (mdKind, _) = com.example.browser.MultiLangCodeInjector.detectLanguageFromFileName("notes.md")
        assertEquals(com.example.model.CodebaseFileKind.MARKDOWN, mdKind)

        val mdHtml = com.example.browser.MultiLangCodeInjector.markdownToHtml("# Title\n- **Bold**\n<script>bad()</script>")
        assertTrue(mdHtml.contains("<h1>Title</h1>"))
        assertTrue(mdHtml.contains("<strong>Bold</strong>"))
        assertFalse(mdHtml.contains("<script>"))
        assertTrue(mdHtml.contains("&lt;script&gt;"))

        val cssJs = com.example.browser.MultiLangCodeInjector.buildInjectSnippetJs(
            com.example.model.ConsoleLanguage.CSS,
            "body { color: red; }",
        )
        assertTrue(cssJs.contains("__blood_inject_css_console"))

        val workerJs = com.example.browser.MultiLangCodeInjector.buildInjectSnippetJs(
            com.example.model.ConsoleLanguage.WORKER,
            "postMessage(1);",
        )
        assertTrue(workerJs.contains("new Worker"))

        val svgReplace = com.example.browser.MultiLangCodeInjector.buildReplaceSvgJs(0, "<svg></svg>")
        assertTrue(svgReplace.contains("replaceChild"))
    }

    @Test
    fun globalCssAutoSaverMergesAndRemovesRules() {
        var css = com.example.browser.GlobalCssAutoSaver.upsertProperty(
            existingCss = "",
            selector = "h1.hero",
            property = "color",
            value = "#F43F5E",
        )
        assertTrue(css.contains("h1.hero"))
        assertTrue(css.contains("color: #F43F5E !important;"))

        css = com.example.browser.GlobalCssAutoSaver.upsertProperty(
            existingCss = css,
            selector = "h1.hero",
            property = "font-size",
            value = "32px !important",
        )
        assertTrue(css.contains("font-size: 32px !important;"))
        assertFalse(css.contains("!important !important"))
        assertEquals(2, com.example.browser.GlobalCssAutoSaver.selectorRuleCount(css, "h1.hero"))

        css = com.example.browser.GlobalCssAutoSaver.upsertProperty(
            existingCss = css,
            selector = "nav",
            property = "display",
            value = "none",
        )
        assertEquals(2, com.example.browser.GlobalCssAutoSaver.countRules(css))

        val block = com.example.browser.GlobalCssAutoSaver.formatSelectorBlock("h1.hero", css)
        assertTrue(block.startsWith("h1.hero {"))
        assertTrue(block.contains("color: #F43F5E !important;"))

        css = com.example.browser.GlobalCssAutoSaver.removeSelector(css, "h1.hero")
        assertEquals(1, com.example.browser.GlobalCssAutoSaver.countRules(css))
        assertFalse(css.contains("h1.hero"))
        assertTrue(css.contains("nav"))
    }

    @Test
    fun browserPowerToolsAndCommandsWork() {
        val dirtyUrl = "https://example.com/article?id=42&utm_source=x&fbclid=abc123&gclid=xyz#section"
        assertEquals(
            "https://example.com/article?id=42#section",
            com.example.browser.BrowserPowerTools.stripTrackingParams(dirtyUrl),
        )
        assertEquals(3, com.example.browser.BrowserPowerTools.removedTrackingCount(dirtyUrl))

        val onlyTrackers = "https://example.com/post?utm_campaign=fall&si=token"
        assertEquals(
            "https://example.com/post",
            com.example.browser.BrowserPowerTools.stripTrackingParams(onlyTrackers),
        )
        assertEquals(2, com.example.browser.BrowserPowerTools.removedTrackingCount(onlyTrackers))

        assertEquals(0, com.example.browser.BrowserPowerTools.estimateReadingTimeMinutes(0))
        assertEquals(1, com.example.browser.BrowserPowerTools.estimateReadingTimeMinutes(150))
        assertEquals(3, com.example.browser.BrowserPowerTools.estimateReadingTimeMinutes(450))

        val sepiaJs = com.example.browser.BrowserPowerTools.buildPageFilterJs(
            com.example.browser.PageFilterMode.SEPIA,
        )
        assertTrue(sepiaJs.contains("__blood_visual_filter"))
        assertTrue(sepiaJs.contains("sepia("))

        val resetJs = com.example.browser.BrowserPowerTools.buildPageFilterJs(
            com.example.browser.PageFilterMode.NORMAL,
        )
        assertTrue(resetJs.contains("removeChild"))

        val scrollJs = com.example.browser.BrowserPowerTools.buildAutoScrollJs(4)
        assertTrue(scrollJs.contains("__bloodScrollTimer"))
        assertTrue(scrollJs.contains("RUNNING:4"))
        assertTrue(com.example.browser.BrowserPowerTools.buildAutoScrollJs(0).contains("STOPPED"))

        assertTrue(com.example.browser.BrowserPowerTools.buildMuteMediaJs(true).contains("e.muted = true"))
        assertTrue(com.example.browser.BrowserPowerTools.buildMuteMediaJs(false).contains("e.muted = false"))

        assertEquals(OmniboxAction.ToggleSplitView, UrlAndCommandParser.parse("split", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.ToggleSplitView, UrlAndCommandParser.parse("dual", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.OpenPageTools, UrlAndCommandParser.parse("tools", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.OpenPageTools, UrlAndCommandParser.parse("filters", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.CopyCleanUrl, UrlAndCommandParser.parse("clean", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.ToggleMuteMedia, UrlAndCommandParser.parse("mute", SearchEngine.DUCKDUCKGO))
    }

    @Test
    fun devToolsEngineAndCommandsWork() {
        val gridOn = com.example.browser.DevToolsEngine.buildLayoutGridJs(true)
        assertTrue(gridOn.contains("__blood_dev_layout_grid"))
        assertTrue(gridOn.contains("outline:"))
        assertTrue(com.example.browser.DevToolsEngine.buildLayoutGridJs(false).contains("OFF"))

        val a11yOn = com.example.browser.DevToolsEngine.buildA11yHighlightJs(true)
        assertTrue(a11yOn.contains("data-blood-a11y"))
        assertTrue(a11yOn.contains("missing-alt"))
        assertTrue(com.example.browser.DevToolsEngine.buildA11yHighlightJs(false).contains("OFF:0"))

        val sampleRaw = """
            URL=https://example.com/
            TTFB=120
            FCP=450
            DOMINT=520
            LOAD=890
            BYTES=102400
            RESCOUNT=12
            DOMNODES=340
            HEAP=14.5
            RES=https://example.com/app.js	script	240	48000
            A11Y=HIGH	Images missing alt text	2	Add alt attributes.
        """.trimIndent()
        val parsed = com.example.browser.DevToolsEngine.parseVitalsReport(sampleRaw)
        assertEquals("https://example.com/", parsed.url)
        assertEquals(120, parsed.ttfbMs)
        assertEquals(450, parsed.fcpMs)
        assertEquals(890, parsed.loadCompleteMs)
        assertEquals(102400L, parsed.totalTransferBytes)
        assertEquals(12, parsed.resourceCount)
        assertEquals(340, parsed.domNodeCount)
        assertEquals(1, parsed.slowestResources.size)
        assertEquals("script", parsed.slowestResources.first().type)
        assertEquals(1, parsed.a11yIssues.size)
        assertEquals("HIGH", parsed.a11yIssues.first().severity)
        assertEquals(2, parsed.a11yIssues.first().count)

        val curl = com.example.browser.DevToolsEngine.buildCurlCommand(
            url = "https://api.example.com/items?a=1&b='2'",
            method = "GET",
            userAgent = "BloodTest/1.0",
        )
        assertTrue(curl.startsWith("curl -i -X GET"))
        assertTrue(curl.contains("User-Agent: BloodTest/1.0"))
        assertTrue(curl.contains("'\"'\"'"))

        val fetch = com.example.browser.DevToolsEngine.buildFetchSnippet("https://api.example.com/\"test\"")
        assertTrue(fetch.contains("fetch(\"https://api.example.com/\\\"test\\\"\")"))

        val logs = listOf(
            com.example.model.NetworkLogEntry(url = "https://example.com/a\"b", host = "example.com", type = "fetch", blocked = false, timestampMs = 100L),
            com.example.model.NetworkLogEntry(url = "https://ads.example.com/x.js", host = "ads.example.com", type = "script", blocked = true, timestampMs = 200L),
        )
        val json = com.example.browser.DevToolsEngine.buildNetworkJsonExport(logs)
        assertTrue(json.contains("\"url\": \"https://example.com/a\\\"b\""))
        assertTrue(json.contains("\"blocked\": true"))

        assertEquals(OmniboxAction.OpenDevVitals, UrlAndCommandParser.parse("vitals", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.OpenDevVitals, UrlAndCommandParser.parse("perf", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.ToggleDevGrid, UrlAndCommandParser.parse("grid", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.ToggleDevA11y, UrlAndCommandParser.parse("a11y", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.CycleViewport, UrlAndCommandParser.parse("viewport", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.CopyPageCurl, UrlAndCommandParser.parse("curl", SearchEngine.DUCKDUCKGO))
    }
}
