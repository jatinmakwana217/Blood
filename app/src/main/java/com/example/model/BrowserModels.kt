package com.example.model

import androidx.compose.ui.graphics.Color
import java.util.UUID

enum class OutputMode(val label: String, val cliVerb: String, val extension: String, val mimeType: String) {
    WEB("Web", "open", "html", "text/html"),
    MARKDOWN("MD", "md", "md", "text/markdown"),
    HTML("HTML", "html", "html", "text/html"),
    JSON("JSON", "json", "json", "application/json"),
    TEXT("Text", "text", "txt", "text/plain"),
}

enum class SearchEngine(val displayName: String, val queryUrlPrefix: String) {
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q="),
    GOOGLE("Google", "https://www.google.com/search?q="),
    BRAVE("Brave Search", "https://search.brave.com/search?q="),
    WIKIPEDIA("Wikipedia", "https://en.wikipedia.org/wiki/Special:Search?search="),
}

enum class ThemeMode(val displayName: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System"),
}

enum class AppScreen {
    BROWSER,
    TABS,
    BOOKMARKS,
    HISTORY,
    EXTRACTS,
    SETTINGS,
    NETWORK,
    FILE_VIEWER,
    CONSOLE,
    DOWNLOADS,
    AD_BLOCKER,
    REVERSE_ENGINEER,
    SITE_SCANNER,
    CODEBASE,
    OVERRIDES,
    API_TESTER,
}

enum class FileKind(val badge: String) {
    VIDEO("VIDEO"),
    IMAGE("PHOTO"),
    AUDIO("AUDIO"),
    PDF("PDF"),
    APK("APK"),
    ARCHIVE("ZIP"),
    HTML("HTML"),
    MARKDOWN("MD"),
    JSON("JSON"),
    TEXT("TEXT"),
    BINARY("FILE"),
}

data class ArchiveEntryInfo(
    val path: String,
    val sizeBytes: Long,
    val isDirectory: Boolean = false,
)

data class ApkMetadata(
    val packageName: String = "",
    val appLabel: String = "",
    val versionName: String = "",
    val versionCode: Long = 0L,
    val minSdk: Int = 0,
    val targetSdk: Int = 0,
    val permissions: List<String> = emptyList(),
    val activitiesCount: Int = 0,
    val servicesCount: Int = 0,
    val receiversCount: Int = 0,
    val providersCount: Int = 0,
    val dexCount: Int = 0,
    val nativeLibs: List<String> = emptyList(),
)

data class FileIntegrityInfo(
    val detectedSignature: String = "Unknown",
    val signatureWarning: String = "",
    val md5: String = "",
    val sha1: String = "",
    val sha256: String = "",
    val hashTruncated: Boolean = false,
)

data class OpenedFile(
    val uriString: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val kind: FileKind,
    val isRemote: Boolean = false,
    val textContent: String? = null,
    val hexPreview: String? = null,
    val errorMessage: String? = null,
    val isLoading: Boolean = false,
    val integrity: FileIntegrityInfo = FileIntegrityInfo(),
    val apkMetadata: ApkMetadata? = null,
    val archiveEntries: List<ArchiveEntryInfo> = emptyList(),
    val totalArchiveEntries: Int = 0,
)

data class DownloadLinkItem(
    val label: String,
    val url: String,
    val kind: String,
    val extension: String = "",
    val isButton: Boolean = false,
    val isInsecure: Boolean = false,
)

data class MediaCheckItem(
    val url: String,
    val mediaType: String,
    val alt: String = "",
    val dimensions: String = "",
    val isBroken: Boolean = false,
)

data class LinkCheckItem(
    val text: String,
    val url: String,
    val isExternal: Boolean = false,
    val isInsecure: Boolean = false,
    val missingNoOpener: Boolean = false,
)

data class SourceIssueItem(
    val severity: String,
    val title: String,
    val detail: String,
)

data class UrlCheckResult(
    val url: String,
    val isChecking: Boolean = false,
    val statusCode: Int = 0,
    val contentType: String = "",
    val contentLength: Long = -1L,
    val contentDisposition: String = "",
    val finalUrl: String = "",
    val error: String? = null,
)

data class SiteScanReport(
    val url: String = "",
    val title: String = "",
    val downloadItems: List<DownloadLinkItem> = emptyList(),
    val mediaItems: List<MediaCheckItem> = emptyList(),
    val linkItems: List<LinkCheckItem> = emptyList(),
    val sourceIssues: List<SourceIssueItem> = emptyList(),
    val htmlSource: String = "",
    val htmlTruncated: Boolean = false,
    val rawHtmlLength: Int = 0,
)

enum class CodebaseFileKind(val label: String, val extension: String) {
    HTML("HTML", "html"),
    JS("JS", "js"),
    CSS("CSS", "css"),
    SVG("SVG", "svg"),
    JSON("JSON", "json"),
    XML("XML", "xml"),
    MARKDOWN("MD", "md"),
    GLSL("GLSL", "glsl"),
    CUSTOM("CODE", "txt"),
    ASSET("ASSET", "txt"),
}

enum class ConsoleLanguage(val label: String, val placeholder: String) {
    JS("JS", "Evaluate JS in active tab…"),
    HTML("HTML", "Inject HTML snippet into body…"),
    CSS("CSS", "Inject CSS stylesheet rules…"),
    SVG("SVG", "Inject inline <svg> graphic…"),
    MARKDOWN("MD", "Render Markdown & inject into page…"),
    JSON("JSON", "Inject JSON data block into head…"),
    XML("XML", "Inject XML data block into head…"),
    GLSL("GLSL", "Inject shader script into head…"),
    WORKER("Worker", "Spawn Web Worker JS & log output…"),
}

enum class CssAutoSaveMode(val label: String, val shortLabel: String) {
    GLOBAL("Global CSS (*)", "Global *"),
    SITE("This Site CSS", "Site"),
    OFF("Off (Session Only)", "Off"),
}

data class CodebaseFileEntry(
    val id: String,
    val path: String,
    val name: String,
    val kind: CodebaseFileKind,
    val url: String = "",
    val isInline: Boolean = false,
    val inlineIndex: Int = -1,
    val sizeBytes: Long = 0L,
    val isLoaded: Boolean = false,
    val isLoading: Boolean = false,
    val isModified: Boolean = false,
    val isCreatedLocally: Boolean = false,
    val customExt: String = "",
    val originalContent: String = "",
    val content: String = "",
    val error: String? = null,
)

data class CodebaseState(
    val siteUrl: String = "",
    val siteTitle: String = "",
    val isDiscovering: Boolean = false,
    val files: List<CodebaseFileEntry> = emptyList(),
    val selectedFileId: String? = null,
)

data class ApiRequestState(
    val method: String = "GET",
    val url: String = "",
    val headersText: String = "Accept: application/json\nContent-Type: application/json",
    val body: String = "",
    val includeBrowserCookies: Boolean = true,
    val isSending: Boolean = false,
)

data class ApiResponseState(
    val statusCode: Int = 0,
    val statusMessage: String = "",
    val durationMs: Long = 0L,
    val contentType: String = "",
    val byteSize: Int = 0,
    val headers: List<KeyValueInfo> = emptyList(),
    val body: String = "",
    val truncated: Boolean = false,
    val error: String? = null,
)

enum class ConsoleLevel {
    LOG,
    INFO,
    WARN,
    ERROR,
    EVAL,
    RESULT,
}

data class ConsoleLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val level: ConsoleLevel,
    val message: String,
    val source: String = "",
    val lineNumber: Int = 0,
    val timestampMs: Long = System.currentTimeMillis(),
)

data class ClosedTabEntry(
    val url: String,
    val title: String,
    val isIncognito: Boolean,
)

data class SelectedDomElement(
    val tagName: String,
    val selector: String,
    val textContent: String,
    val outerHtml: String,
    val src: String = "",
    val href: String = "",
    val colorHex: String = "",
    val backgroundHex: String = "",
    val fontSizePx: Int = 16,
    val isHidden: Boolean = false,
    val computedCss: String = "",
    val rectSummary: String = "",
    val marginTopPx: Int = 0,
    val marginRightPx: Int = 0,
    val marginBottomPx: Int = 0,
    val marginLeftPx: Int = 0,
    val paddingTopPx: Int = 0,
    val paddingRightPx: Int = 0,
    val paddingBottomPx: Int = 0,
    val paddingLeftPx: Int = 0,
    val borderRadiusPx: Int = 0,
    val borderWidthPx: Int = 0,
    val borderColorHex: String = "",
    val opacity: Float = 1f,
    val fontWeight: String = "400",
    val display: String = "block",
    val inputValue: String = "",
    val isDisabled: Boolean = false,
    val attributes: List<KeyValueInfo> = emptyList(),
)

data class KeyValueInfo(
    val key: String,
    val value: String,
)

data class FormInfo(
    val action: String,
    val method: String,
    val inputCount: Int,
    val hasPassword: Boolean,
)

data class ObjectStoreInfo(
    val name: String,
    val keyPath: String = "",
    val autoIncrement: Boolean = false,
    val recordCount: Int = 0,
    val indexes: List<String> = emptyList(),
    val sampleRecords: List<String> = emptyList(),
)

data class IndexedDbRowEntry(
    val keyJson: String,
    val valueJson: String,
    val displayKey: String = keyJson,
)

data class IndexedDbStoreState(
    val dbName: String,
    val storeName: String,
    val keyPath: String = "",
    val autoIncrement: Boolean = false,
    val isLoading: Boolean = false,
    val rows: List<IndexedDbRowEntry> = emptyList(),
    val totalCount: Int = 0,
    val error: String? = null,
)

data class DbQueryState(
    val isRunning: Boolean = false,
    val output: String = "",
    val error: String? = null,
    val durationMs: Long = 0L,
)

data class IndexedDbInfo(
    val name: String,
    val version: Long = 0L,
    val stores: List<ObjectStoreInfo> = emptyList(),
    val error: String = "",
)

data class CacheStorageInfo(
    val name: String,
    val entryCount: Int = 0,
    val sampleUrls: List<String> = emptyList(),
)

data class ServiceWorkerInfo(
    val scope: String,
    val scriptUrl: String,
    val state: String,
)

data class NavigationTimingInfo(
    val protocol: String = "",
    val ttfbMs: Long = 0L,
    val domInteractiveMs: Long = 0L,
    val domContentLoadedMs: Long = 0L,
    val loadCompleteMs: Long = 0L,
    val redirectCount: Int = 0,
    val transferBytes: Long = 0L,
    val decodedBytes: Long = 0L,
)

data class JsFileInfo(
    val name: String,
    val url: String = "",
    val isInline: Boolean = false,
    val scriptType: String = "classic",
    val isAsync: Boolean = false,
    val isDefer: Boolean = false,
    val sizeBytes: Long = 0L,
    val preview: String = "",
    val inlineContent: String = "",
)

data class JsFileInsights(
    val endpoints: List<String> = emptyList(),
    val webSockets: List<String> = emptyList(),
    val symbols: List<String> = emptyList(),
    val storageRefs: List<String> = emptyList(),
    val backendHints: List<String> = emptyList(),
)

data class JsInspectionState(
    val file: JsFileInfo,
    val isLoading: Boolean = false,
    val source: String = "",
    val truncated: Boolean = false,
    val error: String? = null,
    val insights: JsFileInsights = JsFileInsights(),
)

data class ApiPreviewState(
    val url: String,
    val isLoading: Boolean = false,
    val statusCode: Int = 0,
    val contentType: String = "",
    val body: String = "",
    val truncated: Boolean = false,
    val error: String? = null,
)

data class SiteBlueprint(
    val url: String = "",
    val title: String = "",
    val origin: String = "",
    val doctype: String = "",
    val lang: String = "",
    val charset: String = "",
    val techStack: List<String> = emptyList(),
    val colors: List<String> = emptyList(),
    val fonts: List<String> = emptyList(),
    val domNodes: Int = 0,
    val maxDepth: Int = 0,
    val htmlBytes: Int = 0,
    val inlineScripts: Int = 0,
    val externalScripts: Int = 0,
    val stylesheetsCount: Int = 0,
    val iframeCount: Int = 0,
    val svgCount: Int = 0,
    val canvasCount: Int = 0,
    val shadowRootCount: Int = 0,
    val customElementsCount: Int = 0,
    val imageCount: Int = 0,
    val linkCount: Int = 0,
    val externalLinkCount: Int = 0,
    val landmarks: List<KeyValueInfo> = emptyList(),
    val headings: List<String> = emptyList(),
    val apiEndpoints: List<String> = emptyList(),
    val scripts: List<String> = emptyList(),
    val stylesheets: List<String> = emptyList(),
    val fontFiles: List<String> = emptyList(),
    val mediaUrls: List<String> = emptyList(),
    val localStorageKeys: List<KeyValueInfo> = emptyList(),
    val sessionStorageKeys: List<KeyValueInfo> = emptyList(),
    val metaTags: List<KeyValueInfo> = emptyList(),
    val forms: List<FormInfo> = emptyList(),
    val indexedDbs: List<IndexedDbInfo> = emptyList(),
    val cacheStorages: List<CacheStorageInfo> = emptyList(),
    val cookies: List<KeyValueInfo> = emptyList(),
    val webSqlSupported: Boolean = false,
    val serviceWorkers: List<ServiceWorkerInfo> = emptyList(),
    val navigationTiming: NavigationTimingInfo = NavigationTimingInfo(),
    val jsFiles: List<JsFileInfo> = emptyList(),
    val routePaths: List<String> = emptyList(),
    val backendHints: List<String> = emptyList(),
    val webSocketHints: List<String> = emptyList(),
    val eventSummary: List<KeyValueInfo> = emptyList(),
    val rawJson: String = "",
)

data class PageTelemetry(
    val loadTimeMs: Long = 0L,
    val domNodes: Int = 0,
    val htmlBytes: Int = 0,
    val wordCount: Int = 0,
    val linkCount: Int = 0,
    val imageCount: Int = 0,
    val scriptCount: Int = 0,
    val blockedCount: Int = 0,
    val totalRequests: Int = 0,
    val isSecure: Boolean = false,
)

data class NetworkLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val url: String,
    val host: String,
    val type: String,
    val blocked: Boolean,
    val timestampMs: Long = System.currentTimeMillis(),
)

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val url: String = "",
    val title: String = "New Tab",
    val isIncognito: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val outputMode: OutputMode = OutputMode.WEB,
    val desktopMode: Boolean = false,
    val errorMessage: String? = null,
    val telemetry: PageTelemetry = PageTelemetry(),
    val extractedContent: Map<OutputMode, String> = emptyMap(),
    val isExtracting: Boolean = false,
    val networkLogs: List<NetworkLogEntry> = emptyList(),
) {
    val isHome: Boolean get() = url.isBlank()
    val displayHost: String
        get() = if (url.isBlank()) {
            "blood://home"
        } else {
            runCatching {
                val uri = java.net.URI(url)
                uri.host?.removePrefix("www.") ?: url
            }.getOrDefault(url)
        }
}

data class BrowserSettings(
    val searchEngine: SearchEngine = SearchEngine.DUCKDUCKGO,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val trackerShieldEnabled: Boolean = true,
    val javaScriptEnabled: Boolean = true,
    val forceDarkWebPages: Boolean = false,
    val defaultDesktopMode: Boolean = false,
    val blockThirdPartyCookies: Boolean = true,
    val textZoomPercent: Int = 100,
    val cosmeticAdBlockEnabled: Boolean = true,
    val customBlockedDomains: Set<String> = emptySet(),
    val adBlockAllowlist: Set<String> = emptySet(),
)

data class SpeedDialSite(
    val title: String,
    val url: String,
    val shortCode: String,
    val accentHex: Long,
) {
    val accentColor: Color get() = Color(accentHex)
}

val DefaultSpeedDialSites = listOf(
    SpeedDialSite("Blood Repo", "https://github.com/context-dot-dev/blood-browser", "BL", 0xFFE11D48),
    SpeedDialSite("Example", "https://example.com", "EX", 0xFF6366F1),
    SpeedDialSite("Hacker News", "https://news.ycombinator.com", "HN", 0xFFF97316),
    SpeedDialSite("Wikipedia", "https://en.m.wikipedia.org", "WK", 0xFF10B981),
    SpeedDialSite("MDN Docs", "https://developer.mozilla.org", "MD", 0xFF3B82F6),
    SpeedDialSite("GitHub", "https://github.com", "GH", 0xFFA855F7),
    SpeedDialSite("DuckDuckGo", "https://duckduckgo.com", "DD", 0xFFEF4444),
    SpeedDialSite("StackOverflow", "https://stackoverflow.com", "SO", 0xFFF59E0B),
)
