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
}

enum class FileKind(val badge: String) {
    VIDEO("VIDEO"),
    IMAGE("PHOTO"),
    AUDIO("AUDIO"),
    PDF("PDF"),
    HTML("HTML"),
    MARKDOWN("MD"),
    JSON("JSON"),
    TEXT("TEXT"),
    BINARY("FILE"),
}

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
