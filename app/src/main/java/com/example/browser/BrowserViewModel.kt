package com.example.browser

import android.annotation.SuppressLint
import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.SslErrorHandler
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BrowserRepository
import com.example.data.local.BookmarkEntity
import com.example.data.local.DownloadEntity
import com.example.data.local.HistoryEntity
import com.example.data.local.SavedExtractEntity
import com.example.data.local.SiteOverrideEntity
import com.example.files.FileInspector
import com.example.model.ApiRequestState
import com.example.model.ApiResponseState
import com.example.model.AppScreen
import com.example.model.BrowserSettings
import com.example.model.BrowserTab
import com.example.model.ClosedTabEntry
import com.example.model.ConsoleLevel
import com.example.model.ConsoleLogEntry
import com.example.model.FileKind
import com.example.model.NetworkLogEntry
import com.example.model.OpenedFile
import com.example.model.OutputMode
import com.example.model.PageTelemetry
import com.example.model.SearchEngine
import com.example.model.SelectedDomElement
import com.example.model.SiteBlueprint
import com.example.model.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36 BloodBrowser/1.0"

class BrowserViewModel(
    private val repository: BrowserRepository,
) : ViewModel() {

    private val _tabs = MutableStateFlow(listOf(BrowserTab()))
    val tabs: StateFlow<List<BrowserTab>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow(_tabs.value.first().id)
    val activeTabId: StateFlow<String> = _activeTabId.asStateFlow()

    private val _activeScreen = MutableStateFlow(AppScreen.BROWSER)
    val activeScreen: StateFlow<AppScreen> = _activeScreen.asStateFlow()

    private val _findInPageVisible = MutableStateFlow(false)
    val findInPageVisible: StateFlow<Boolean> = _findInPageVisible.asStateFlow()

    private val _findQuery = MutableStateFlow("")
    val findQuery: StateFlow<String> = _findQuery.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    enum class PickerRequest { ANY_FILE, VIDEO, PHOTO, WEB_UPLOAD }

    private val _pickerRequests = MutableSharedFlow<PickerRequest>(extraBufferCapacity = 4)
    val pickerRequests = _pickerRequests.asSharedFlow()

    private val _openedFile = MutableStateFlow<OpenedFile?>(null)
    val openedFile: StateFlow<OpenedFile?> = _openedFile.asStateFlow()

    private val _fullscreenVideoView = MutableStateFlow<View?>(null)
    val fullscreenVideoView: StateFlow<View?> = _fullscreenVideoView.asStateFlow()

    private var fullscreenCustomCallback: WebChromeClient.CustomViewCallback? = null
    private var pendingUploadCallback: ValueCallback<Array<Uri>>? = null

    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarks.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    val history: StateFlow<List<HistoryEntity>> = repository.history.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    val recentHistory: StateFlow<List<HistoryEntity>> = repository.recentHistory.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    val savedExtracts: StateFlow<List<SavedExtractEntity>> = repository.savedExtracts.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    val downloads: StateFlow<List<DownloadEntity>> = repository.downloads.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    private val _consoleLogs = MutableStateFlow<Map<String, List<ConsoleLogEntry>>>(emptyMap())
    val consoleLogs: StateFlow<Map<String, List<ConsoleLogEntry>>> = _consoleLogs.asStateFlow()

    private val _closedTabs = MutableStateFlow<List<ClosedTabEntry>>(emptyList())
    val closedTabs: StateFlow<List<ClosedTabEntry>> = _closedTabs.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isEditMode = MutableStateFlow(false)
    val isEditMode: StateFlow<Boolean> = _isEditMode.asStateFlow()

    private val _isDesignMode = MutableStateFlow(false)
    val isDesignMode: StateFlow<Boolean> = _isDesignMode.asStateFlow()

    private val _selectedElement = MutableStateFlow<SelectedDomElement?>(null)
    val selectedElement: StateFlow<SelectedDomElement?> = _selectedElement.asStateFlow()

    private val _cssAutoSaveMode = MutableStateFlow(com.example.model.CssAutoSaveMode.GLOBAL)
    val cssAutoSaveMode: StateFlow<com.example.model.CssAutoSaveMode> = _cssAutoSaveMode.asStateFlow()

    private val _autoSavedCssCache = ConcurrentHashMap<String, String>()
    private var cssFlushJob: kotlinx.coroutines.Job? = null

    private val _totalBlockedAds = MutableStateFlow(0)
    val totalBlockedAds: StateFlow<Int> = _totalBlockedAds.asStateFlow()

    private val _siteBlueprint = MutableStateFlow<SiteBlueprint?>(null)
    val siteBlueprint: StateFlow<SiteBlueprint?> = _siteBlueprint.asStateFlow()

    private val _isAnalyzingSite = MutableStateFlow(false)
    val isAnalyzingSite: StateFlow<Boolean> = _isAnalyzingSite.asStateFlow()

    private val _jsPreviewState = MutableStateFlow<com.example.model.JsInspectionState?>(null)
    val jsPreviewState: StateFlow<com.example.model.JsInspectionState?> = _jsPreviewState.asStateFlow()

    private val _apiPreviewState = MutableStateFlow<com.example.model.ApiPreviewState?>(null)
    val apiPreviewState: StateFlow<com.example.model.ApiPreviewState?> = _apiPreviewState.asStateFlow()

    private val _reverseEngineerInitialTab = MutableStateFlow(0)
    val reverseEngineerInitialTab: StateFlow<Int> = _reverseEngineerInitialTab.asStateFlow()

    private val _siteScanReport = MutableStateFlow<com.example.model.SiteScanReport?>(null)
    val siteScanReport: StateFlow<com.example.model.SiteScanReport?> = _siteScanReport.asStateFlow()

    private val _isScanningSite = MutableStateFlow(false)
    val isScanningSite: StateFlow<Boolean> = _isScanningSite.asStateFlow()

    private val _urlCheckResults = MutableStateFlow<Map<String, com.example.model.UrlCheckResult>>(emptyMap())
    val urlCheckResults: StateFlow<Map<String, com.example.model.UrlCheckResult>> = _urlCheckResults.asStateFlow()

    private val _idbStoreState = MutableStateFlow<com.example.model.IndexedDbStoreState?>(null)
    val idbStoreState: StateFlow<com.example.model.IndexedDbStoreState?> = _idbStoreState.asStateFlow()

    private val _dbQueryState = MutableStateFlow(com.example.model.DbQueryState())
    val dbQueryState: StateFlow<com.example.model.DbQueryState> = _dbQueryState.asStateFlow()

    private val _codebaseState = MutableStateFlow(com.example.model.CodebaseState())
    val codebaseState: StateFlow<com.example.model.CodebaseState> = _codebaseState.asStateFlow()

    val siteOverrides: StateFlow<List<SiteOverrideEntity>> = repository.siteOverrides.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    private val _apiRequestState = MutableStateFlow(ApiRequestState())
    val apiRequestState: StateFlow<ApiRequestState> = _apiRequestState.asStateFlow()

    private val _apiResponseState = MutableStateFlow<ApiResponseState?>(null)
    val apiResponseState: StateFlow<ApiResponseState?> = _apiResponseState.asStateFlow()

    private val _splitTabId = MutableStateFlow<String?>(null)
    val splitTabId: StateFlow<String?> = _splitTabId.asStateFlow()

    private val _pageToolsVisible = MutableStateFlow(false)
    val pageToolsVisible: StateFlow<Boolean> = _pageToolsVisible.asStateFlow()

    private val _pageFilter = MutableStateFlow(PageFilterMode.NORMAL)
    val pageFilter: StateFlow<PageFilterMode> = _pageFilter.asStateFlow()

    private val _autoScrollSpeed = MutableStateFlow(0)
    val autoScrollSpeed: StateFlow<Int> = _autoScrollSpeed.asStateFlow()

    private val _isPageMuted = MutableStateFlow(false)
    val isPageMuted: StateFlow<Boolean> = _isPageMuted.asStateFlow()

    private val _userAgentPreset = MutableStateFlow(UserAgentPreset.DEFAULT)
    val userAgentPreset: StateFlow<UserAgentPreset> = _userAgentPreset.asStateFlow()

    private val _devGridEnabled = MutableStateFlow(false)
    val devGridEnabled: StateFlow<Boolean> = _devGridEnabled.asStateFlow()

    private val _devA11yEnabled = MutableStateFlow(false)
    val devA11yEnabled: StateFlow<Boolean> = _devA11yEnabled.asStateFlow()

    private val _devViewportPreset = MutableStateFlow(DevViewportPreset.FULL)
    val devViewportPreset: StateFlow<DevViewportPreset> = _devViewportPreset.asStateFlow()

    private val _devVitalsReport = MutableStateFlow<DevVitalsReport?>(null)
    val devVitalsReport: StateFlow<DevVitalsReport?> = _devVitalsReport.asStateFlow()

    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private var pendingSpeechText: String? = null

    val settings: StateFlow<BrowserSettings> = repository.settings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        BrowserSettings(),
    )

    private val webViews = ConcurrentHashMap<String, WebView>()
    private val loadStartTimes = ConcurrentHashMap<String, Long>()
    private val pendingModes = ConcurrentHashMap<String, OutputMode>()
    private val pendingLocalHtml = ConcurrentHashMap<String, String>()
    private val pendingNetworkLogs = ConcurrentHashMap<String, MutableList<NetworkLogEntry>>()
    private val pendingRequestDeltas = ConcurrentHashMap<String, Pair<Int, Int>>()
    private val lastFlushTimeMs = ConcurrentHashMap<String, Long>()
    private val lastRecordedUrlByTab = ConcurrentHashMap<String, String>()
    private val tabPageHosts = ConcurrentHashMap<String, String>()
    private var lastAppliedSettings: BrowserSettings? = null

    init {
        // Sync live settings changes to all active WebViews only when settings actually change
        viewModelScope.launch {
            settings.collect { currentSettings ->
                val prev = lastAppliedSettings
                lastAppliedSettings = currentSettings
                if (prev == currentSettings) return@collect
                webViews.forEach { (tabId, webView) ->
                    val tab = _tabs.value.find { it.id == tabId }
                    if (prev == null ||
                        prev.javaScriptEnabled != currentSettings.javaScriptEnabled ||
                        prev.blockThirdPartyCookies != currentSettings.blockThirdPartyCookies ||
                        prev.textZoomPercent != currentSettings.textZoomPercent
                    ) {
                        applySettingsToWebView(
                            webView,
                            currentSettings,
                            tab?.desktopMode ?: false,
                            tab?.isIncognito ?: false,
                        )
                    }
                    if (prev == null || prev.forceDarkWebPages != currentSettings.forceDarkWebPages) {
                        webView.evaluateJavascript(
                            PageExtractors.buildDarkCssScript(currentSettings.forceDarkWebPages),
                            null,
                        )
                    }
                    if (prev == null ||
                        prev.trackerShieldEnabled != currentSettings.trackerShieldEnabled ||
                        prev.cosmeticAdBlockEnabled != currentSettings.cosmeticAdBlockEnabled ||
                        prev.adBlockAllowlist != currentSettings.adBlockAllowlist
                    ) {
                        val pageHost = tabPageHosts[tabId].orEmpty()
                        val shouldHideAds = currentSettings.trackerShieldEnabled &&
                            currentSettings.cosmeticAdBlockEnabled &&
                            !TrackerShield.isHostAllowlisted(pageHost, currentSettings.adBlockAllowlist)
                        webView.evaluateJavascript(
                            TrackerShield.buildCosmeticAdBlockScript(shouldHideAds),
                            null,
                        )
                    }
                }
            }
        }
    }

    fun activeTab(): BrowserTab {
        return _tabs.value.find { it.id == _activeTabId.value } ?: _tabs.value.first()
    }

    fun getOrCreateWebView(context: Context, tab: BrowserTab): WebView {
        webViews[tab.id]?.let { existing ->
            // Do NOT detach from current parent here; AndroidView.update handles reparenting
            // only when the container actually changes (prevents flicker & lost gestures).
            return existing
        }
        val activityContext = findActivity(context) ?: context.applicationContext
        val wv = createConfiguredWebView(activityContext, tab.id, tab.isIncognito, tab.desktopMode)
        webViews[tab.id] = wv
        val queuedHtml = pendingLocalHtml.remove(tab.id)
        if (queuedHtml != null) {
            wv.loadDataWithBaseURL(null, queuedHtml, "text/html", "UTF-8", null)
        } else if (tab.url.isNotBlank() && !tab.url.startsWith("about:local/")) {
            loadStartTimes[tab.id] = System.currentTimeMillis()
            wv.loadUrl(tab.url)
        }
        return wv
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createConfiguredWebView(
        context: Context,
        tabId: String,
        isIncognito: Boolean,
        desktopMode: Boolean,
    ): WebView {
        return WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            setBackgroundColor(android.graphics.Color.parseColor("#0B0B0F"))
            applySettingsToWebView(this, this@BrowserViewModel.settings.value, desktopMode, isIncognito)
            addJavascriptInterface(EditorJsBridge(tabId), "BloodEditorBridge")

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val url = request?.url?.toString() ?: return false
                    return !(url.startsWith("http://") || url.startsWith("https://") || url.startsWith("about:"))
                }

                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): WebResourceResponse? {
                    val req = request ?: return null
                    val uri = req.url ?: return null
                    val host = uri.host.orEmpty()
                    val pageHost = tabPageHosts[tabId].orEmpty()
                    val isBlocked = TrackerShield.shouldBlockRequest(
                        url = uri.toString(),
                        requestHost = host,
                        pageHost = pageHost,
                        isMainFrame = req.isForMainFrame,
                        settings = this@BrowserViewModel.settings.value,
                    )
                    val resourceType = TrackerShield.classifyResource(req, uri)

                    if (host.isNotBlank()) {
                        recordNetworkEntry(
                            tabId = tabId,
                            entry = NetworkLogEntry(
                                url = uri.toString(),
                                host = host,
                                type = resourceType,
                                blocked = isBlocked,
                            ),
                        )
                    }

                    if (isBlocked) {
                        return WebResourceResponse(
                            "text/plain",
                            "utf-8",
                            ByteArrayInputStream(ByteArray(0)),
                        )
                    }
                    return super.shouldInterceptRequest(view, req)
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    val startedUrl = url ?: return
                    loadStartTimes[tabId] = System.currentTimeMillis()
                    runCatching { Uri.parse(startedUrl).host.orEmpty() }
                        .getOrNull()
                        ?.let { tabPageHosts[tabId] = it }
                    clearPendingNetworkBuffers(tabId)
                    clearConsoleForTab(tabId)
                    if (tabId == _activeTabId.value && _isEditMode.value) {
                        _isEditMode.value = false
                        _isDesignMode.value = false
                        _selectedElement.value = null
                    }
                    updateTab(tabId) {
                        it.copy(
                            url = startedUrl,
                            isLoading = true,
                            progress = 10,
                            errorMessage = null,
                            extractedContent = emptyMap(),
                            networkLogs = emptyList(),
                            canGoBack = view?.canGoBack() ?: false,
                            canGoForward = view?.canGoForward() ?: false,
                            telemetry = PageTelemetry(
                                isSecure = startedUrl.startsWith("https://"),
                            ),
                        )
                    }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    val finishedUrl = url ?: return
                    val wv = view ?: return
                    val startTime = loadStartTimes[tabId] ?: System.currentTimeMillis()
                    val loadMs = (System.currentTimeMillis() - startTime).coerceAtLeast(1L)
                    val pageTitle = wv.title?.takeIf { it.isNotBlank() } ?: finishedUrl

                    flushNetworkLogs(tabId, force = true)

                    updateTab(tabId) { tab ->
                        tab.copy(
                            url = finishedUrl,
                            title = pageTitle,
                            isLoading = false,
                            progress = 100,
                            canGoBack = wv.canGoBack(),
                            canGoForward = wv.canGoForward(),
                            telemetry = tab.telemetry.copy(
                                loadTimeMs = loadMs,
                                isSecure = finishedUrl.startsWith("https://"),
                            ),
                        )
                    }

                    val tab = _tabs.value.find { it.id == tabId }
                    val lastRecorded = lastRecordedUrlByTab[tabId]
                    if (tab != null && !tab.isIncognito && lastRecorded != finishedUrl) {
                        lastRecordedUrlByTab[tabId] = finishedUrl
                        viewModelScope.launch {
                            repository.recordVisit(finishedUrl, pageTitle)
                        }
                    }

                    val curSettings = this@BrowserViewModel.settings.value
                    val finishedHost = runCatching { Uri.parse(finishedUrl).host.orEmpty() }.getOrDefault("")
                    if (finishedHost.isNotBlank()) tabPageHosts[tabId] = finishedHost
                    val shouldHideAds = curSettings.trackerShieldEnabled &&
                        curSettings.cosmeticAdBlockEnabled &&
                        !TrackerShield.isHostAllowlisted(finishedHost, curSettings.adBlockAllowlist)
                    if (shouldHideAds) {
                        wv.evaluateJavascript(TrackerShield.buildCosmeticAdBlockScript(true), null)
                    }

                    if (curSettings.forceDarkWebPages) {
                        wv.evaluateJavascript(PageExtractors.buildDarkCssScript(true), null)
                    }

                    val activeFilter = _pageFilter.value
                    if (activeFilter != PageFilterMode.NORMAL) {
                        wv.evaluateJavascript(BrowserPowerTools.buildPageFilterJs(activeFilter), null)
                    }
                    if (_isPageMuted.value) {
                        wv.evaluateJavascript(BrowserPowerTools.buildMuteMediaJs(true), null)
                    }
                    if (_autoScrollSpeed.value > 0 && tabId == _activeTabId.value) {
                        wv.evaluateJavascript(BrowserPowerTools.buildAutoScrollJs(_autoScrollSpeed.value), null)
                    }
                    if (_devGridEnabled.value) {
                        wv.evaluateJavascript(DevToolsEngine.buildLayoutGridJs(true), null)
                    }
                    if (_devA11yEnabled.value) {
                        wv.evaluateJavascript(DevToolsEngine.buildA11yHighlightJs(true), null)
                    }

                    if (finishedUrl.startsWith("http://") || finishedUrl.startsWith("https://")) {
                        viewModelScope.launch {
                            val enabledRules = repository.getEnabledSiteOverrides()
                            val matching = enabledRules.filter {
                                SiteOverridesInjector.matchesHost(it.hostPattern, finishedHost)
                            }
                            if (matching.isNotEmpty()) {
                                val js = SiteOverridesInjector.buildInjectOverridesJs(matching)
                                if (js.isNotBlank()) {
                                    wv.evaluateJavascript(js, null)
                                }
                            }
                        }
                    }

                    // Collect live DOM telemetry
                    wv.evaluateJavascript(PageExtractors.TELEMETRY_JS) { raw ->
                        updateTab(tabId) { current ->
                            current.copy(telemetry = PageExtractors.parseTelemetry(raw, current.telemetry))
                        }
                    }

                    // If a CLI command requested a specific output mode, extract immediately!
                    val targetMode = pendingModes.remove(tabId) ?: tab?.outputMode ?: OutputMode.WEB
                    if (targetMode != OutputMode.WEB) {
                        updateTab(tabId) { it.copy(outputMode = targetMode) }
                        extractForTab(tabId, targetMode)
                    }
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?,
                ) {
                    if (request?.isForMainFrame == true) {
                        updateTab(tabId) {
                            it.copy(
                                isLoading = false,
                                errorMessage = error?.description?.toString() ?: "Unable to load page",
                            )
                        }
                    }
                }

                override fun onReceivedSslError(
                    view: WebView?,
                    handler: SslErrorHandler?,
                    error: SslError?,
                ) {
                    // Secure by default: cancel untrusted SSL connections
                    handler?.cancel()
                    updateTab(tabId) {
                        it.copy(
                            isLoading = false,
                            errorMessage = "SSL certificate error: connection blocked for security.",
                        )
                    }
                }
            }

            setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                if (url.isNullOrBlank()) return@setDownloadListener
                val guessedName = URLUtil.guessFileName(url, contentDisposition, mimeType)
                val ext = guessedName.substringAfterLast('.', "")
                val kind = FileInspector.classifyKind(mimeType.orEmpty(), ext)
                if (kind == FileKind.VIDEO || kind == FileKind.AUDIO || kind == FileKind.IMAGE) {
                    openRemoteMedia(url, guessedName, mimeType.orEmpty(), kind)
                } else {
                    enqueueDownload(context, url, userAgent, contentDisposition, mimeType, guessedName)
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    updateTab(tabId) {
                        it.copy(progress = newProgress, isLoading = newProgress < 100)
                    }
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    if (!title.isNullOrBlank()) {
                        updateTab(tabId) { it.copy(title = title) }
                    }
                }

                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    if (view == null) return
                    fullscreenCustomCallback?.onCustomViewHidden()
                    fullscreenCustomCallback = callback
                    _fullscreenVideoView.value = view
                }

                override fun onHideCustomView() {
                    _fullscreenVideoView.value = null
                    fullscreenCustomCallback?.onCustomViewHidden()
                    fullscreenCustomCallback = null
                }

                override fun onShowFileChooser(
                    webView: WebView?,
                    filePathCallback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?,
                ): Boolean {
                    pendingUploadCallback?.onReceiveValue(null)
                    pendingUploadCallback = filePathCallback
                    _pickerRequests.tryEmit(PickerRequest.WEB_UPLOAD)
                    return true
                }

                override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                    val msg = consoleMessage ?: return super.onConsoleMessage(null)
                    val level = when (msg.messageLevel()) {
                        ConsoleMessage.MessageLevel.ERROR -> ConsoleLevel.ERROR
                        ConsoleMessage.MessageLevel.WARNING -> ConsoleLevel.WARN
                        ConsoleMessage.MessageLevel.LOG,
                        ConsoleMessage.MessageLevel.DEBUG,
                        -> ConsoleLevel.LOG
                        ConsoleMessage.MessageLevel.TIP -> ConsoleLevel.INFO
                        null -> ConsoleLevel.LOG
                    }
                    val sourceShort = msg.sourceId()
                        ?.substringAfterLast('/')
                        ?.take(42)
                        .orEmpty()
                    appendConsoleEntry(
                        tabId = tabId,
                        entry = ConsoleLogEntry(
                            level = level,
                            message = msg.message().orEmpty(),
                            source = sourceShort,
                            lineNumber = msg.lineNumber(),
                        ),
                    )
                    return true
                }
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun applySettingsToWebView(
        webView: WebView,
        browserSettings: BrowserSettings,
        desktopMode: Boolean,
        isIncognito: Boolean,
    ) {
        webView.settings.apply {
            javaScriptEnabled = browserSettings.javaScriptEnabled
            domStorageEnabled = !isIncognito
            databaseEnabled = !isIncognito
            loadWithOverviewMode = true
            useWideViewPort = true
            builtInZoomControls = true
            displayZoomControls = false
            setSupportZoom(true)
            textZoom = browserSettings.textZoomPercent.coerceIn(75, 200)
            cacheMode = if (isIncognito) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            mediaPlaybackRequiresUserGesture = false
            allowContentAccess = true
            allowFileAccess = true
            val uaOverride = _userAgentPreset.value.uaString
            if (uaOverride != null) {
                userAgentString = uaOverride
            } else if (desktopMode) {
                userAgentString = DESKTOP_USER_AGENT
            } else {
                userAgentString = WebSettings.getDefaultUserAgent(webView.context)
            }
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(
            webView,
            !isIncognito && !browserSettings.blockThirdPartyCookies,
        )
    }

    private fun recordNetworkEntry(tabId: String, entry: NetworkLogEntry) {
        val list = pendingNetworkLogs.getOrPut(tabId) { mutableListOf() }
        synchronized(list) {
            list.add(0, entry)
            if (list.size > 120) list.removeAt(list.lastIndex)
        }
        pendingRequestDeltas.compute(tabId) { _, prev ->
            val total = (prev?.first ?: 0) + 1
            val blocked = (prev?.second ?: 0) + (if (entry.blocked) 1 else 0)
            total to blocked
        }
        flushNetworkLogs(tabId, force = false)
    }

    private fun flushNetworkLogs(tabId: String, force: Boolean) {
        val now = System.currentTimeMillis()
        val last = lastFlushTimeMs[tabId] ?: 0L
        if (!force && now - last < 300L) return
        val delta = pendingRequestDeltas.remove(tabId) ?: return
        val snapshot = pendingNetworkLogs[tabId]?.let { list ->
            synchronized(list) { list.toList() }
        } ?: return
        lastFlushTimeMs[tabId] = now
        if (delta.second > 0) {
            _totalBlockedAds.update { it + delta.second }
        }
        updateTab(tabId) { tab ->
            tab.copy(
                networkLogs = snapshot,
                telemetry = tab.telemetry.copy(
                    totalRequests = tab.telemetry.totalRequests + delta.first,
                    blockedCount = tab.telemetry.blockedCount + delta.second,
                ),
            )
        }
    }

    private fun clearPendingNetworkBuffers(tabId: String) {
        pendingNetworkLogs.remove(tabId)
        pendingRequestDeltas.remove(tabId)
        lastFlushTimeMs.remove(tabId)
    }

    fun submitOmnibox(rawInput: String, context: Context) {
        val action = UrlAndCommandParser.parse(rawInput, settings.value.searchEngine) ?: return
        when (action) {
            is OmniboxAction.Navigate -> {
                val targetTab = activeTab()
                if (action.outputMode != null) {
                    pendingModes[targetTab.id] = action.outputMode
                }
                navigate(action.url, action.outputMode)
            }
            is OmniboxAction.SwitchMode -> {
                switchOutputMode(action.mode)
                _activeScreen.value = AppScreen.BROWSER
            }
            is OmniboxAction.OpenScreen -> {
                if (action.screen == AppScreen.REVERSE_ENGINEER) {
                    openReverseEngineer()
                } else {
                    _activeScreen.value = action.screen
                }
            }
            is OmniboxAction.OpenDbEditor -> openDbEditor()
            is OmniboxAction.OpenSiteScanner -> openSiteScanner()
            is OmniboxAction.OpenCodebase -> openCodebase()
            is OmniboxAction.OpenApiTester -> openApiTester()
            is OmniboxAction.ExportPdf -> exportActiveTabPdf(context)
            is OmniboxAction.TakeScreenshot -> captureActiveTabScreenshot(context)
            is OmniboxAction.SetShield -> {
                setTrackerShield(action.enabled)
                emitToast(if (action.enabled) "Tracker shield enabled" else "Tracker shield paused")
            }
            is OmniboxAction.SetJavaScript -> {
                setJavaScript(action.enabled)
                emitToast(if (action.enabled) "JavaScript enabled" else "JavaScript disabled")
            }
            is OmniboxAction.ToggleDesktop -> toggleDesktopMode()
            is OmniboxAction.NewIncognitoTab -> createTab(isIncognito = true)
            is OmniboxAction.ClearHistory -> {
                clearHistory()
                emitToast("Browsing history cleared")
            }
            is OmniboxAction.GoHome -> goHome()
            is OmniboxAction.PickAnyFile -> requestPicker(PickerRequest.ANY_FILE)
            is OmniboxAction.PickVideo -> requestPicker(PickerRequest.VIDEO)
            is OmniboxAction.PickPhoto -> requestPicker(PickerRequest.PHOTO)
            is OmniboxAction.SpeakPage -> toggleSpeakPage(context)
            is OmniboxAction.TranslatePage -> translateActiveTab()
            is OmniboxAction.OpenWayback -> openWaybackForActiveTab()
            is OmniboxAction.ReopenClosedTab -> reopenLastClosedTab()
            is OmniboxAction.DuplicateTab -> duplicateTab(activeTab().id)
            is OmniboxAction.ScrollPage -> scrollActiveTab(action.toTop)
            is OmniboxAction.SetZoom -> setTextZoomPercent(action.percent)
            is OmniboxAction.FullPageScreenshot -> captureFullPageScreenshot(context)
            is OmniboxAction.ToggleEditMode -> toggleEditMode()
            is OmniboxAction.ToggleSiteAllowlist -> toggleAllowlistForActiveTab()
            is OmniboxAction.ToggleSplitView -> toggleSplitView()
            is OmniboxAction.OpenPageTools -> openPageTools()
            is OmniboxAction.CopyCleanUrl -> copyCleanActiveUrl(context)
            is OmniboxAction.ToggleMuteMedia -> toggleMuteMedia()
            is OmniboxAction.OpenDevVitals -> openDevVitals()
            is OmniboxAction.ToggleDevGrid -> toggleDevGrid()
            is OmniboxAction.ToggleDevA11y -> toggleDevA11y()
            is OmniboxAction.CycleViewport -> cycleDevViewportPreset()
            is OmniboxAction.CopyPageCurl -> copyActivePageCurl(context)
        }
    }

    fun requestPicker(request: PickerRequest) {
        _pickerRequests.tryEmit(request)
    }

    fun deliverWebUploadUris(uris: List<Uri>) {
        pendingUploadCallback?.onReceiveValue(if (uris.isEmpty()) null else uris.toTypedArray())
        pendingUploadCallback = null
    }

    fun dismissFullscreenVideo() {
        _fullscreenVideoView.value = null
        fullscreenCustomCallback?.onCustomViewHidden()
        fullscreenCustomCallback = null
    }

    fun openLocalFile(context: Context, uri: Uri) {
        _activeScreen.value = AppScreen.FILE_VIEWER
        _openedFile.value = OpenedFile(
            uriString = uri.toString(),
            displayName = "Opening file…",
            mimeType = "*/*",
            sizeBytes = -1L,
            kind = FileKind.BINARY,
            isLoading = true,
        )
        viewModelScope.launch {
            val inspected = FileInspector.inspectUri(context, uri)
            _openedFile.value = inspected
        }
    }

    fun openRemoteMedia(url: String, displayName: String, mimeType: String, kind: FileKind) {
        _openedFile.value = OpenedFile(
            uriString = url,
            displayName = displayName.ifBlank { url.substringAfterLast('/') },
            mimeType = mimeType.ifBlank { "*/*" },
            sizeBytes = -1L,
            kind = kind,
            isRemote = true,
            isLoading = false,
        )
        _activeScreen.value = AppScreen.FILE_VIEWER
    }

    fun renderHtmlContent(html: String, title: String) {
        val tab = activeTab()
        updateTab(tab.id) {
            it.copy(
                url = "about:local/$title",
                title = title,
                isLoading = false,
                progress = 100,
                outputMode = OutputMode.WEB,
                errorMessage = null,
            )
        }
        _activeScreen.value = AppScreen.BROWSER
        val existingWebView = webViews[tab.id]
        if (existingWebView != null) {
            existingWebView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
        } else {
            pendingLocalHtml[tab.id] = html
        }
    }

    private fun enqueueDownload(
        context: Context,
        url: String,
        userAgent: String?,
        contentDisposition: String?,
        mimeType: String?,
        fileName: String,
    ) {
        runCatching {
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val req = DownloadManager.Request(Uri.parse(url)).apply {
                setTitle(fileName)
                setDescription("Downloading via Blood Browser")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                if (!userAgent.isNullOrBlank()) addRequestHeader("User-Agent", userAgent)
                if (!mimeType.isNullOrBlank()) setMimeType(mimeType)
            }
            val dmId = dm.enqueue(req)
            viewModelScope.launch {
                repository.recordDownload(dmId, fileName, url, mimeType.orEmpty())
            }
            emitToast("Downloading $fileName")
        }.onFailure {
            emitToast("Could not start download")
        }
    }

    fun refreshDownloadStatuses(context: Context) {
        val snapshot = downloads.value
        if (snapshot.isEmpty()) return
        val appContext = context.applicationContext
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val dm = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                snapshot.forEach { entity ->
                    val query = DownloadManager.Query().setFilterById(entity.downloadManagerId)
                    runCatching {
                        dm.query(query)?.use { cursor ->
                            if (cursor.moveToFirst()) {
                                val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                                val statusCode = if (statusIdx >= 0) cursor.getInt(statusIdx) else DownloadManager.STATUS_RUNNING
                                val statusStr = when (statusCode) {
                                    DownloadManager.STATUS_SUCCESSFUL -> "COMPLETED"
                                    DownloadManager.STATUS_FAILED -> "FAILED"
                                    DownloadManager.STATUS_PAUSED -> "PAUSED"
                                    else -> "RUNNING"
                                }
                                val localUriIdx = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
                                val localUri = if (localUriIdx >= 0) cursor.getString(localUriIdx) else null
                                val sizeIdx = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                                val sizeBytes = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else entity.bytesTotal
                                repository.updateDownloadStatus(entity.downloadManagerId, statusStr, localUri, sizeBytes)
                            }
                        }
                    }
                }
            }
        }
    }

    fun openDownloadedFile(context: Context, entry: DownloadEntity) {
        val uriStr = entry.localUri
        if (!uriStr.isNullOrBlank()) {
            val uri = runCatching { Uri.parse(uriStr) }.getOrNull()
            if (uri != null) {
                openLocalFile(context, uri)
                return
            }
        }
        runCatching {
            val intent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            emitToast("Could not open downloads")
        }
    }

    fun deleteDownload(id: Long) {
        viewModelScope.launch { repository.deleteDownload(id) }
    }

    fun clearDownloads() {
        viewModelScope.launch { repository.clearDownloads() }
    }

    fun navigate(url: String, desiredMode: OutputMode? = null) {
        val tabId = _activeTabId.value
        val mode = desiredMode ?: OutputMode.WEB
        if (desiredMode != null) {
            pendingModes[tabId] = desiredMode
        }
        updateTab(tabId) {
            it.copy(
                url = url,
                title = url,
                isLoading = true,
                progress = 8,
                errorMessage = null,
                outputMode = mode,
                extractedContent = emptyMap(),
                networkLogs = emptyList(),
            )
        }
        _activeScreen.value = AppScreen.BROWSER
        loadStartTimes[tabId] = System.currentTimeMillis()
        webViews[tabId]?.loadUrl(url)
    }

    fun openInNewTab(url: String, isIncognito: Boolean = false) {
        val newTab = BrowserTab(
            url = url,
            title = url,
            isIncognito = isIncognito,
            desktopMode = settings.value.defaultDesktopMode,
        )
        _tabs.update { it + newTab }
        _activeTabId.value = newTab.id
        _activeScreen.value = AppScreen.BROWSER
    }

    fun createTab(isIncognito: Boolean = false) {
        val newTab = BrowserTab(
            isIncognito = isIncognito,
            desktopMode = settings.value.defaultDesktopMode,
        )
        _tabs.update { it + newTab }
        _activeTabId.value = newTab.id
        _activeScreen.value = AppScreen.BROWSER
    }

    fun selectTab(tabId: String) {
        if (_tabs.value.any { it.id == tabId }) {
            if (tabId != _activeTabId.value) exitEditMode()
            _activeTabId.value = tabId
            _activeScreen.value = AppScreen.BROWSER
        }
    }

    fun closeTab(tabId: String) {
        val target = _tabs.value.find { it.id == tabId }
        if (target != null && !target.isHome) {
            _closedTabs.update { list ->
                (listOf(ClosedTabEntry(target.url, target.title, target.isIncognito)) + list).take(15)
            }
        }
        val removedWebView = webViews.remove(tabId)
        removedWebView?.apply {
            (parent as? ViewGroup)?.removeView(this)
            stopLoading()
            destroy()
        }
        loadStartTimes.remove(tabId)
        pendingModes.remove(tabId)
        pendingLocalHtml.remove(tabId)
        clearPendingNetworkBuffers(tabId)
        clearConsoleForTab(tabId)
        lastRecordedUrlByTab.remove(tabId)
        tabPageHosts.remove(tabId)
        if (tabId == _activeTabId.value) exitEditMode()
        if (tabId == _splitTabId.value) _splitTabId.value = null

        val remaining = _tabs.value.filterNot { it.id == tabId }
        if (remaining.isEmpty()) {
            val fresh = BrowserTab(desktopMode = settings.value.defaultDesktopMode)
            _tabs.value = listOf(fresh)
            _activeTabId.value = fresh.id
            _splitTabId.value = null
        } else {
            _tabs.value = remaining
            if (_activeTabId.value == tabId) {
                _activeTabId.value = remaining.last().id
            }
            if (_splitTabId.value == _activeTabId.value) {
                _splitTabId.value = null
            }
        }
    }

    fun reopenLastClosedTab() {
        val stack = _closedTabs.value
        val last = stack.firstOrNull()
        if (last == null) {
            emitToast("No recently closed tabs")
            return
        }
        _closedTabs.value = stack.drop(1)
        openInNewTab(last.url, isIncognito = last.isIncognito)
        emitToast("Reopened ${last.title.take(28)}")
    }

    fun duplicateTab(tabId: String) {
        val source = _tabs.value.find { it.id == tabId } ?: return
        val copy = BrowserTab(
            url = source.url,
            title = source.title,
            isIncognito = source.isIncognito,
            desktopMode = source.desktopMode,
        )
        _tabs.update { it + copy }
        _activeTabId.value = copy.id
        _activeScreen.value = AppScreen.BROWSER
        emitToast("Duplicated tab")
    }

    fun bookmarkAllOpenTabs() {
        val openPages = _tabs.value.filter { !it.isHome && !it.isIncognito }
        if (openPages.isEmpty()) {
            emitToast("No regular web tabs to bookmark")
            return
        }
        viewModelScope.launch {
            openPages.forEach { tab ->
                repository.addBookmark(tab.url, tab.title)
            }
            emitToast("Bookmarked ${openPages.size} open tabs")
        }
    }

    fun closeAllTabs() {
        webViews.values.forEach { wv ->
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.stopLoading()
            wv.destroy()
        }
        webViews.clear()
        loadStartTimes.clear()
        pendingModes.clear()
        pendingLocalHtml.clear()
        pendingNetworkLogs.clear()
        pendingRequestDeltas.clear()
        lastFlushTimeMs.clear()
        lastRecordedUrlByTab.clear()
        tabPageHosts.clear()
        _consoleLogs.value = emptyMap()
        exitEditMode()
        val fresh = BrowserTab(desktopMode = settings.value.defaultDesktopMode)
        _tabs.value = listOf(fresh)
        _activeTabId.value = fresh.id
        _activeScreen.value = AppScreen.BROWSER
    }

    fun goHome() {
        val tabId = _activeTabId.value
        webViews[tabId]?.stopLoading()
        clearConsoleForTab(tabId)
        tabPageHosts.remove(tabId)
        exitEditMode()
        updateTab(tabId) {
            it.copy(
                url = "",
                title = "New Tab",
                isLoading = false,
                progress = 0,
                errorMessage = null,
                outputMode = OutputMode.WEB,
                extractedContent = emptyMap(),
                networkLogs = emptyList(),
                telemetry = PageTelemetry(),
            )
        }
        _activeScreen.value = AppScreen.BROWSER
    }

    fun goBack(): Boolean {
        if (_activeScreen.value != AppScreen.BROWSER) {
            _activeScreen.value = AppScreen.BROWSER
            return true
        }
        val tab = activeTab()
        if (tab.outputMode != OutputMode.WEB) {
            switchOutputMode(OutputMode.WEB)
            return true
        }
        val wv = webViews[tab.id]
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
            return true
        }
        if (!tab.isHome) {
            goHome()
            return true
        }
        return false
    }

    fun goForward() {
        val wv = webViews[_activeTabId.value]
        if (wv != null && wv.canGoForward()) {
            wv.goForward()
        }
    }

    fun reloadOrStop() {
        val tab = activeTab()
        val wv = webViews[tab.id] ?: return
        if (tab.isLoading) {
            wv.stopLoading()
            updateTab(tab.id) { it.copy(isLoading = false) }
        } else if (!tab.isHome) {
            updateTab(tab.id) { it.copy(extractedContent = emptyMap(), errorMessage = null) }
            wv.reload()
        }
    }

    fun switchOutputMode(mode: OutputMode) {
        val tab = activeTab()
        if (tab.isHome && mode != OutputMode.WEB) {
            emitToast("Open a webpage first to extract ${mode.label}")
            return
        }
        updateTab(tab.id) { it.copy(outputMode = mode) }
        if (mode != OutputMode.WEB) {
            extractForTab(tab.id, mode, forceRefresh = false)
        }
    }

    fun refreshExtraction() {
        val tab = activeTab()
        if (tab.outputMode != OutputMode.WEB && !tab.isHome) {
            extractForTab(tab.id, tab.outputMode, forceRefresh = true)
        }
    }

    private fun extractForTab(tabId: String, mode: OutputMode, forceRefresh: Boolean = false) {
        val tab = _tabs.value.find { it.id == tabId } ?: return
        if (!forceRefresh && tab.extractedContent.containsKey(mode)) return
        val wv = webViews[tabId] ?: return

        val script = when (mode) {
            OutputMode.HTML -> PageExtractors.HTML_EXTRACTOR_JS
            OutputMode.MARKDOWN -> PageExtractors.MARKDOWN_EXTRACTOR_JS
            OutputMode.JSON -> PageExtractors.JSON_EXTRACTOR_JS
            OutputMode.TEXT -> PageExtractors.TEXT_EXTRACTOR_JS
            OutputMode.WEB -> return
        }

        updateTab(tabId) { it.copy(isExtracting = true) }
        wv.evaluateJavascript(script) { raw ->
            val decoded = PageExtractors.decodeJsString(raw)
            val output = decoded.ifBlank { "No content could be extracted from this page." }
            updateTab(tabId) { current ->
                current.copy(
                    isExtracting = false,
                    extractedContent = current.extractedContent + (mode to output),
                )
            }
        }
    }

    fun toggleDesktopMode() {
        val tab = activeTab()
        val next = !tab.desktopMode
        updateTab(tab.id) { it.copy(desktopMode = next) }
        val wv = webViews[tab.id]
        if (wv != null) {
            applySettingsToWebView(wv, settings.value, next, tab.isIncognito)
            if (!tab.isHome) wv.reload()
        }
        emitToast(if (next) "Desktop site enabled" else "Mobile site enabled")
    }

    fun toggleFindInPage() {
        val next = !_findInPageVisible.value
        _findInPageVisible.value = next
        if (!next) {
            _findQuery.value = ""
            webViews[_activeTabId.value]?.clearMatches()
        }
    }

    fun updateFindQuery(query: String) {
        _findQuery.value = query
        val wv = webViews[_activeTabId.value] ?: return
        if (query.isBlank()) {
            wv.clearMatches()
        } else {
            wv.findAllAsync(query)
        }
    }

    fun findNext(forward: Boolean) {
        webViews[_activeTabId.value]?.findNext(forward)
    }

    fun openScreen(screen: AppScreen) {
        _activeScreen.value = screen
    }

    fun toggleBookmarkForActiveTab() {
        val tab = activeTab()
        if (tab.isHome) return
        viewModelScope.launch {
            val added = repository.toggleBookmark(tab.url, tab.title)
            emitToast(if (added) "Bookmarked page" else "Removed bookmark")
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { repository.deleteBookmark(id) }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { repository.deleteHistoryItem(id) }
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearHistory() }
    }

    fun saveCurrentExtract() {
        val tab = activeTab()
        val content = tab.extractedContent[tab.outputMode] ?: return
        viewModelScope.launch {
            repository.saveExtract(tab.url, tab.title, tab.outputMode, content)
            emitToast("Saved ${tab.outputMode.label} extract locally")
        }
    }

    fun deleteExtract(id: Long) {
        viewModelScope.launch { repository.deleteExtract(id) }
    }

    fun clearExtracts() {
        viewModelScope.launch { repository.clearExtracts() }
    }

    fun exportActiveTabPdf(context: Context) {
        val tab = activeTab()
        val wv = webViews[tab.id]
        if (tab.isHome || wv == null) {
            emitToast("Open a webpage first to export PDF")
            return
        }
        val ok = ExportUtils.exportToPdf(context, wv, tab.title)
        if (!ok) emitToast("Unable to launch PDF export")
    }

    fun captureActiveTabScreenshot(context: Context) {
        val tab = activeTab()
        val wv = webViews[tab.id]
        if (tab.isHome || wv == null) {
            emitToast("Open a webpage first to capture screenshot")
            return
        }
        val ok = ExportUtils.captureAndShareScreenshot(context, wv, tab.title)
        emitToast(if (ok) "Screenshot ready to share" else "Screenshot capture failed")
    }

    fun captureFullPageScreenshot(context: Context) {
        val tab = activeTab()
        val wv = webViews[tab.id]
        if (tab.isHome || wv == null) {
            emitToast("Open a webpage first to capture screenshot")
            return
        }
        val ok = ExportUtils.captureAndShareFullPageScreenshot(context, wv, tab.title)
        emitToast(if (ok) "Full-page screenshot ready" else "Screenshot capture failed")
    }

    fun scrollActiveTab(toTop: Boolean) {
        val wv = webViews[_activeTabId.value] ?: run {
            emitToast("Open a webpage first")
            return
        }
        if (toTop) {
            wv.pageUp(true)
            wv.scrollTo(0, 0)
        } else {
            wv.pageDown(true)
        }
    }

    fun translateActiveTab() {
        val tab = activeTab()
        if (tab.isHome || !tab.url.startsWith("http")) {
            emitToast("Open a webpage first to translate")
            return
        }
        val encoded = URLEncoder.encode(tab.url, "UTF-8")
        navigate("https://translate.google.com/translate?sl=auto&tl=en&u=$encoded")
    }

    fun openWaybackForActiveTab() {
        val tab = activeTab()
        if (tab.isHome || !tab.url.startsWith("http")) {
            emitToast("Open a webpage first to check archive")
            return
        }
        navigate("https://web.archive.org/web/*/${tab.url}")
    }

    fun runJsInActiveTab(code: String) {
        val trimmed = code.trim()
        if (trimmed.isEmpty()) return
        val tab = activeTab()
        appendConsoleEntry(tab.id, ConsoleLogEntry(level = ConsoleLevel.EVAL, message = trimmed))
        val wv = webViews[tab.id]
        if (wv == null || tab.isHome) {
            appendConsoleEntry(
                tab.id,
                ConsoleLogEntry(level = ConsoleLevel.WARN, message = "No active webpage loaded."),
            )
            return
        }
        if (!settings.value.javaScriptEnabled) {
            appendConsoleEntry(
                tab.id,
                ConsoleLogEntry(level = ConsoleLevel.ERROR, message = "JavaScript is disabled in settings."),
            )
            return
        }
        wv.evaluateJavascript(trimmed) { raw ->
            val decoded = PageExtractors.decodeJsString(raw).ifBlank { raw ?: "undefined" }
            appendConsoleEntry(tab.id, ConsoleLogEntry(level = ConsoleLevel.RESULT, message = decoded))
        }
    }

    fun runCodeSnippetInActiveTab(lang: com.example.model.ConsoleLanguage, code: String) {
        val trimmed = code.trim()
        if (trimmed.isEmpty()) return
        if (lang == com.example.model.ConsoleLanguage.JS) {
            runJsInActiveTab(trimmed)
            return
        }
        val tab = activeTab()
        appendConsoleEntry(
            tab.id,
            ConsoleLogEntry(level = ConsoleLevel.EVAL, message = "[${lang.label}] ${trimmed.take(200)}"),
        )
        val wv = webViews[tab.id]
        if (wv == null || tab.isHome) {
            appendConsoleEntry(
                tab.id,
                ConsoleLogEntry(level = ConsoleLevel.WARN, message = "No active webpage loaded."),
            )
            return
        }
        val script = MultiLangCodeInjector.buildInjectSnippetJs(lang, trimmed, idSuffix = "console")
        wv.evaluateJavascript(script) { raw ->
            val decoded = PageExtractors.decodeJsString(raw).ifBlank { raw ?: "OK" }
            val level = if (decoded.startsWith("ERR:")) ConsoleLevel.ERROR else ConsoleLevel.RESULT
            appendConsoleEntry(tab.id, ConsoleLogEntry(level = level, message = decoded))
            emitToast(decoded.take(80))
        }
    }

    fun clearConsoleForActiveTab() {
        clearConsoleForTab(_activeTabId.value)
    }

    private fun appendConsoleEntry(tabId: String, entry: ConsoleLogEntry) {
        _consoleLogs.update { map ->
            val existing = map[tabId].orEmpty()
            val updated = (existing + entry).takeLast(200)
            map + (tabId to updated)
        }
    }

    private fun clearConsoleForTab(tabId: String) {
        _consoleLogs.update { it - tabId }
    }

    fun getCookiesForActiveTab(): String {
        val tab = activeTab()
        if (tab.isHome) return ""
        return runCatching { CookieManager.getInstance().getCookie(tab.url).orEmpty() }.getOrDefault("")
    }

    fun clearCookiesForActiveTab() {
        val tab = activeTab()
        if (tab.isHome) return
        val cm = CookieManager.getInstance()
        val raw = runCatching { cm.getCookie(tab.url).orEmpty() }.getOrDefault("")
        if (raw.isNotBlank()) {
            raw.split(';').forEach { pair ->
                val name = pair.substringBefore('=').trim()
                if (name.isNotEmpty()) {
                    cm.setCookie(tab.url, "$name=; Max-Age=0; Path=/")
                }
            }
            cm.flush()
        }
        emitToast("Cleared cookies for ${tab.displayHost}")
    }

    fun toggleSpeakPage(context: Context) {
        if (_isSpeaking.value) {
            stopSpeaking()
            return
        }
        val tab = activeTab()
        if (tab.isHome) {
            emitToast("Open a webpage first to listen")
            return
        }
        val cachedText = tab.extractedContent[OutputMode.TEXT] ?: tab.extractedContent[OutputMode.MARKDOWN]
        if (!cachedText.isNullOrBlank()) {
            speakText(context, cachedText)
            return
        }
        val wv = webViews[tab.id] ?: return
        emitToast("Preparing audio readout…")
        wv.evaluateJavascript(PageExtractors.TEXT_EXTRACTOR_JS) { raw ->
            val decoded = PageExtractors.decodeJsString(raw)
            if (decoded.isBlank()) {
                emitToast("No readable text found")
            } else {
                speakText(context, decoded)
            }
        }
    }

    fun speakText(context: Context, text: String) {
        val cleaned = text.replace(Regex("[#*`_>\\-]+"), " ").replace(Regex("\\s+"), " ").trim()
        if (cleaned.isEmpty()) return
        if (tts == null) {
            pendingSpeechText = cleaned
            tts = TextToSpeech(context.applicationContext) { status ->
                ttsReady = (status == TextToSpeech.SUCCESS)
                if (ttsReady) {
                    tts?.language = Locale.getDefault()
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                        }
                        override fun onDone(utteranceId: String?) {
                            if (utteranceId?.endsWith("_last") == true) {
                                _isSpeaking.value = false
                            }
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
                        }
                    })
                    val pending = pendingSpeechText
                    pendingSpeechText = null
                    if (pending != null) enqueueSpeechChunks(pending)
                } else {
                    pendingSpeechText = null
                    emitToast("Text-to-Speech unavailable on this device")
                }
            }
        } else if (ttsReady) {
            enqueueSpeechChunks(cleaned)
        } else {
            pendingSpeechText = cleaned
        }
    }

    private fun enqueueSpeechChunks(text: String) {
        val engine = tts ?: return
        engine.stop()
        val maxLen = 3200
        val chunks = text.chunked(maxLen)
        if (chunks.isEmpty()) return
        _isSpeaking.value = true
        chunks.forEachIndexed { index, chunk ->
            val queueMode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val suffix = if (index == chunks.lastIndex) "_last" else "_$index"
            val id = "blood_tts_${UUID.randomUUID()}$suffix"
            engine.speak(chunk, queueMode, null, id)
        }
    }

    fun stopSpeaking() {
        pendingSpeechText = null
        tts?.stop()
        _isSpeaking.value = false
    }

    fun setTextZoomPercent(percent: Int) {
        val clamped = percent.coerceIn(75, 200)
        viewModelScope.launch { repository.setTextZoomPercent(clamped) }
    }

    fun clearCacheAndCookies() {
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
        WebStorage.getInstance().deleteAllData()
        webViews.values.forEach { it.clearCache(true) }
        emitToast("Cache, cookies, and web storage cleared")
    }

    fun setSearchEngine(engine: SearchEngine) {
        viewModelScope.launch { repository.setSearchEngine(engine) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setTrackerShield(enabled: Boolean) {
        viewModelScope.launch { repository.setTrackerShield(enabled) }
    }

    fun setJavaScript(enabled: Boolean) {
        viewModelScope.launch { repository.setJavaScript(enabled) }
    }

    fun setForceDarkWebPages(enabled: Boolean) {
        viewModelScope.launch { repository.setForceDarkWebPages(enabled) }
    }

    fun setDefaultDesktopMode(enabled: Boolean) {
        viewModelScope.launch { repository.setDefaultDesktopMode(enabled) }
    }

    fun setBlockThirdPartyCookies(enabled: Boolean) {
        viewModelScope.launch { repository.setBlockThirdPartyCookies(enabled) }
    }

    fun setCosmeticAdBlock(enabled: Boolean) {
        viewModelScope.launch { repository.setCosmeticAdBlock(enabled) }
    }

    fun addCustomBlockedDomain(rawDomain: String) {
        val normalized = TrackerShield.normalizeDomain(rawDomain)
        if (normalized.isEmpty()) {
            emitToast("Enter a valid domain (e.g. ads.example.com)")
            return
        }
        viewModelScope.launch {
            repository.addCustomBlockedDomain(normalized)
            emitToast("Blocked $normalized")
        }
    }

    fun removeCustomBlockedDomain(domain: String) {
        viewModelScope.launch {
            repository.removeCustomBlockedDomain(domain)
            emitToast("Removed $domain")
        }
    }

    fun toggleAllowlistForActiveTab() {
        val tab = activeTab()
        val host = TrackerShield.normalizeDomain(tab.displayHost)
        if (tab.isHome || host.isEmpty()) {
            emitToast("Open a website first to allowlist it")
            return
        }
        toggleAllowlistHost(host)
    }

    fun toggleAllowlistHost(rawHost: String) {
        val host = TrackerShield.normalizeDomain(rawHost)
        if (host.isEmpty()) return
        viewModelScope.launch {
            val allowed = repository.toggleAllowlistHost(host)
            emitToast(if (allowed) "Ad blocker paused on $host" else "Ad blocker active on $host")
        }
    }

    // ---- Live Screen Element Editor ----

    private inner class EditorJsBridge(private val tabId: String) {
        @JavascriptInterface
        fun onElementSelected(json: String) {
            if (tabId != _activeTabId.value) return
            val parsed = PageEditorJs.parseSelectedElement(json) ?: return
            mainHandler.post {
                _selectedElement.value = parsed
            }
        }

        @JavascriptInterface
        fun onSiteBlueprint(rawJson: String) {
            if (tabId != _activeTabId.value) return
            val parsed = SiteReverseEngineer.parseBlueprintJson(rawJson)
            mainHandler.post {
                _siteBlueprint.value = parsed
                _isAnalyzingSite.value = false
                if (parsed == null) emitToast("Could not analyze this page")
            }
        }

        @JavascriptInterface
        fun onIndexedDbRows(rawJson: String) {
            if (tabId != _activeTabId.value) return
            val parsed = PageDbEditorJs.parseIndexedDbRows(rawJson)
            mainHandler.post {
                if (parsed != null) _idbStoreState.value = parsed
            }
        }

        @JavascriptInterface
        fun onDbQueryResult(rawJson: String) {
            if (tabId != _activeTabId.value) return
            val parsed = PageDbEditorJs.parseDbQueryResult(rawJson)
            mainHandler.post {
                _dbQueryState.value = parsed
            }
        }
    }

    fun toggleEditMode() {
        if (_isEditMode.value) {
            exitEditMode()
            return
        }
        val tab = activeTab()
        if (tab.isHome || tab.outputMode != OutputMode.WEB) {
            emitToast("Open a webpage in Web mode to edit elements")
            return
        }
        val wv = webViews[tab.id] ?: return
        _isEditMode.value = true
        _isDesignMode.value = false
        _selectedElement.value = null
        _activeScreen.value = AppScreen.BROWSER
        wv.evaluateJavascript(PageEditorJs.ENABLE_EDIT_MODE_JS, null)
        emitToast("Edit mode on — tap any element on screen")
    }

    fun exitEditMode() {
        val tabId = _activeTabId.value
        webViews[tabId]?.evaluateJavascript(PageEditorJs.DISABLE_EDIT_MODE_JS, null)
        _isEditMode.value = false
        _isDesignMode.value = false
        _selectedElement.value = null
    }

    fun toggleDesignMode() {
        val next = !_isDesignMode.value
        _isDesignMode.value = next
        _selectedElement.value = null
        webViews[_activeTabId.value]?.evaluateJavascript(PageEditorJs.setDesignModeJs(next), null)
        emitToast(if (next) "Free-type mode: tap any text to type" else "Picker mode: tap any element to edit")
    }

    fun dismissSelectedElement() {
        _selectedElement.value = null
        webViews[_activeTabId.value]?.evaluateJavascript(PageEditorJs.CLEAR_SELECTION_JS, null)
    }

    fun applyElementText(newText: String) {
        webViews[_activeTabId.value]?.evaluateJavascript(PageEditorJs.applyTextEditJs(newText), null)
        _selectedElement.update { it?.copy(textContent = newText) }
        emitToast("Updated text")
    }

    fun applyElementHtml(newHtml: String) {
        webViews[_activeTabId.value]?.evaluateJavascript(PageEditorJs.applyHtmlEditJs(newHtml), null)
        _selectedElement.update { it?.copy(outerHtml = newHtml) }
        emitToast("Updated HTML")
    }

    fun applyElementAttr(attr: String, value: String) {
        val cleanAttr = attr.trim()
        if (cleanAttr.isEmpty()) return
        webViews[_activeTabId.value]?.evaluateJavascript(PageEditorJs.applyAttrEditJs(cleanAttr, value), null)
        _selectedElement.update { cur ->
            if (cur == null) return@update null
            val existingIdx = cur.attributes.indexOfFirst { it.key.equals(cleanAttr, ignoreCase = true) }
            val nextAttrs = if (existingIdx >= 0) {
                cur.attributes.toMutableList().apply { set(existingIdx, com.example.model.KeyValueInfo(cleanAttr, value)) }
            } else {
                cur.attributes + com.example.model.KeyValueInfo(cleanAttr, value)
            }
            cur.copy(
                src = if (cleanAttr.equals("src", ignoreCase = true)) value else cur.src,
                href = if (cleanAttr.equals("href", ignoreCase = true)) value else cur.href,
                inputValue = if (cleanAttr.equals("value", ignoreCase = true)) value else cur.inputValue,
                attributes = nextAttrs,
            )
        }
        emitToast("Updated $cleanAttr")
    }

    fun removeElementAttr(attr: String) {
        val cleanAttr = attr.trim()
        if (cleanAttr.isEmpty()) return
        webViews[_activeTabId.value]?.evaluateJavascript(PageEditorJs.removeAttrEditJs(cleanAttr), null)
        _selectedElement.update { cur ->
            cur?.copy(
                isDisabled = if (cleanAttr.equals("disabled", true) || cleanAttr.equals("readonly", true)) false else cur.isDisabled,
                attributes = cur.attributes.filterNot { it.key.equals(cleanAttr, ignoreCase = true) },
            )
        }
        emitToast("Removed $cleanAttr")
    }

    fun applyElementInputValue(newValue: String) {
        webViews[_activeTabId.value]?.evaluateJavascript(PageEditorJs.applyInputValueJs(newValue), null)
        _selectedElement.update { it?.copy(inputValue = newValue) }
        emitToast("Updated input value")
    }

    fun unlockSelectedElement() {
        webViews[_activeTabId.value]?.evaluateJavascript(PageEditorJs.UNLOCK_ELEMENT_JS, null)
        _selectedElement.update { cur ->
            cur?.copy(
                isDisabled = false,
                attributes = cur.attributes.filterNot {
                    it.key.equals("disabled", true) || it.key.equals("readonly", true) || it.key.equals("hidden", true)
                },
            )
        }
        emitToast("Unlocked element controls")
    }

    fun insertAdjacentHtml(position: String, html: String) {
        val wv = webViews[_activeTabId.value] ?: return
        wv.evaluateJavascript(PageEditorJs.insertAdjacentHtmlJs(position, html)) { raw ->
            val result = PageExtractors.decodeJsString(raw)
            emitToast(if (result == "OK") "Inserted new element (Undo to revert)" else "Could not parse HTML snippet")
        }
    }

    fun moveSelectedElement(up: Boolean) {
        val wv = webViews[_activeTabId.value] ?: return
        wv.evaluateJavascript(PageEditorJs.moveElementJs(up)) { raw ->
            val result = PageExtractors.decodeJsString(raw)
            if (result == "OK") {
                emitToast(if (up) "Moved element up" else "Moved element down")
            } else {
                emitToast(if (up) "Already first child" else "Already last child")
            }
        }
    }

    fun setCssAutoSaveMode(mode: com.example.model.CssAutoSaveMode) {
        _cssAutoSaveMode.value = mode
        emitToast(
            when (mode) {
                com.example.model.CssAutoSaveMode.GLOBAL -> "Auto-saving edits to Global CSS (*)"
                com.example.model.CssAutoSaveMode.SITE -> "Auto-saving edits to ${activeTab().displayHost} CSS"
                com.example.model.CssAutoSaveMode.OFF -> "Auto-save CSS off (session only)"
            },
        )
    }

    fun openSiteOverridesScreen() {
        _selectedElement.value = null
        _activeScreen.value = AppScreen.OVERRIDES
    }

    private fun resolveAutoSaveTarget(): Pair<String, String>? {
        return when (_cssAutoSaveMode.value) {
            com.example.model.CssAutoSaveMode.OFF -> null
            com.example.model.CssAutoSaveMode.GLOBAL -> "*" to GlobalCssAutoSaver.GLOBAL_RULE_NAME
            com.example.model.CssAutoSaveMode.SITE -> {
                val host = SiteOverridesInjector.extractHost(activeTab().url)
                if (host.isBlank()) null else host to GlobalCssAutoSaver.siteRuleName(host)
            }
        }
    }

    private fun autoSaveCssEdit(selector: String, property: String, value: String) {
        val cleanSel = selector.trim()
        if (cleanSel.isEmpty()) return
        val target = resolveAutoSaveTarget() ?: return
        val (hostPattern, ruleName) = target
        val existingRule = siteOverrides.value.find {
            it.name == ruleName && it.hostPattern == hostPattern && it.kind.equals("CSS", true)
        }
        val baseCss = _autoSavedCssCache[ruleName] ?: existingRule?.content.orEmpty()
        val updatedCss = GlobalCssAutoSaver.upsertProperty(
            existingCss = baseCss,
            selector = cleanSel,
            property = property,
            value = value,
            forceImportant = true,
        )
        _autoSavedCssCache[ruleName] = updatedCss
        scheduleFlushAutoCss(existingRule?.id ?: 0L, ruleName, hostPattern, updatedCss)
    }

    private fun scheduleFlushAutoCss(
        existingId: Long,
        ruleName: String,
        hostPattern: String,
        cssContent: String,
    ) {
        cssFlushJob?.cancel()
        cssFlushJob = viewModelScope.launch {
            kotlinx.coroutines.delay(250L)
            val resolvedId = if (existingId != 0L) {
                existingId
            } else {
                siteOverrides.value.find {
                    it.name == ruleName && it.hostPattern == hostPattern && it.kind.equals("CSS", true)
                }?.id ?: 0L
            }
            if (cssContent.isBlank()) {
                if (resolvedId != 0L) repository.deleteSiteOverride(resolvedId)
            } else {
                repository.upsertSiteOverride(
                    id = resolvedId,
                    name = ruleName,
                    hostPattern = hostPattern,
                    kind = "CSS",
                    content = cssContent,
                    enabled = true,
                )
            }
        }
    }

    fun clearSavedCssForSelectedElement() {
        val sel = _selectedElement.value?.selector?.trim().orEmpty()
        if (sel.isEmpty()) return
        val target = resolveAutoSaveTarget() ?: ("*" to GlobalCssAutoSaver.GLOBAL_RULE_NAME)
        val (hostPattern, ruleName) = target
        val existingRule = siteOverrides.value.find {
            it.name == ruleName && it.hostPattern == hostPattern && it.kind.equals("CSS", true)
        }
        val baseCss = _autoSavedCssCache[ruleName] ?: existingRule?.content.orEmpty()
        val updatedCss = GlobalCssAutoSaver.removeSelector(baseCss, sel)
        _autoSavedCssCache[ruleName] = updatedCss
        scheduleFlushAutoCss(existingRule?.id ?: 0L, ruleName, hostPattern, updatedCss)
        emitToast("Removed saved CSS rule for $sel")
    }

    fun getSavedCssBlockForElement(selector: String): String {
        val cleanSel = selector.trim()
        if (cleanSel.isEmpty()) return ""
        val target = resolveAutoSaveTarget() ?: ("*" to GlobalCssAutoSaver.GLOBAL_RULE_NAME)
        val (hostPattern, ruleName) = target
        val existingRule = siteOverrides.value.find {
            it.name == ruleName && it.hostPattern == hostPattern && it.kind.equals("CSS", true)
        }
        val css = _autoSavedCssCache[ruleName] ?: existingRule?.content.orEmpty()
        return GlobalCssAutoSaver.formatSelectorBlock(cleanSel, css)
    }

    fun applyElementStyle(colorHex: String?, backgroundHex: String?, fontSizePx: Int?) {
        val sel = _selectedElement.value?.selector.orEmpty()
        webViews[_activeTabId.value]?.evaluateJavascript(
            PageEditorJs.applyStyleJs(colorHex, backgroundHex, fontSizePx),
            null,
        )
        if (colorHex != null) autoSaveCssEdit(sel, "color", colorHex)
        if (backgroundHex != null) autoSaveCssEdit(sel, "background-color", backgroundHex)
        if (fontSizePx != null) autoSaveCssEdit(sel, "font-size", "${fontSizePx}px")
        _selectedElement.update { cur ->
            cur?.copy(
                colorHex = colorHex ?: cur.colorHex,
                backgroundHex = backgroundHex ?: cur.backgroundHex,
                fontSizePx = fontSizePx ?: cur.fontSizePx,
            )
        }
    }

    fun applyCssProperty(property: String, value: String, recordUndo: Boolean = true) {
        val prop = PageEditorJs.sanitizeCssProperty(property)
        if (prop.isEmpty()) {
            emitToast("Invalid CSS property name")
            return
        }
        val cleanVal = value.trim()
        val sel = _selectedElement.value?.selector.orEmpty()
        val wv = webViews[_activeTabId.value] ?: return
        wv.evaluateJavascript(PageEditorJs.applyCssPropertyJs(prop, cleanVal, recordUndo)) { raw ->
            val updatedCss = PageExtractors.decodeJsString(raw)
            if (updatedCss.isNotBlank()) {
                _selectedElement.update { cur -> cur?.copy(computedCss = updatedCss) }
            }
        }
        autoSaveCssEdit(sel, prop, cleanVal)
        val px = cleanVal.removeSuffix("px").trim().toIntOrNull()
        _selectedElement.update { cur ->
            if (cur == null) return@update null
            when (prop) {
                "margin-top" -> cur.copy(marginTopPx = px ?: cur.marginTopPx)
                "margin-right" -> cur.copy(marginRightPx = px ?: cur.marginRightPx)
                "margin-bottom" -> cur.copy(marginBottomPx = px ?: cur.marginBottomPx)
                "margin-left" -> cur.copy(marginLeftPx = px ?: cur.marginLeftPx)
                "margin" -> if (px != null) cur.copy(marginTopPx = px, marginRightPx = px, marginBottomPx = px, marginLeftPx = px) else cur
                "padding-top" -> cur.copy(paddingTopPx = px ?: cur.paddingTopPx)
                "padding-right" -> cur.copy(paddingRightPx = px ?: cur.paddingRightPx)
                "padding-bottom" -> cur.copy(paddingBottomPx = px ?: cur.paddingBottomPx)
                "padding-left" -> cur.copy(paddingLeftPx = px ?: cur.paddingLeftPx)
                "padding" -> if (px != null) cur.copy(paddingTopPx = px, paddingRightPx = px, paddingBottomPx = px, paddingLeftPx = px) else cur
                "font-size" -> cur.copy(fontSizePx = (px ?: cur.fontSizePx).coerceIn(8, 96))
                "font-weight" -> cur.copy(fontWeight = cleanVal.ifBlank { cur.fontWeight })
                "color" -> cur.copy(colorHex = cleanVal)
                "background-color" -> cur.copy(backgroundHex = cleanVal)
                "border-radius" -> cur.copy(borderRadiusPx = (px ?: cur.borderRadiusPx).coerceIn(0, 120))
                "border-width" -> cur.copy(borderWidthPx = (px ?: cur.borderWidthPx).coerceIn(0, 24))
                "border-color" -> cur.copy(borderColorHex = cleanVal)
                "opacity" -> cur.copy(opacity = cleanVal.toFloatOrNull()?.coerceIn(0f, 1f) ?: cur.opacity)
                "display" -> cur.copy(display = cleanVal.ifBlank { cur.display })
                else -> cur
            }
        }
    }

    fun hideSelectedElement() {
        val sel = _selectedElement.value?.selector.orEmpty()
        webViews[_activeTabId.value]?.evaluateJavascript(PageEditorJs.HIDE_SELECTED_JS, null)
        autoSaveCssEdit(sel, "display", "none")
        _selectedElement.value = null
        val savedNote = if (_cssAutoSaveMode.value != com.example.model.CssAutoSaveMode.OFF) {
            " & saved to ${_cssAutoSaveMode.value.shortLabel}"
        } else {
            ""
        }
        emitToast("Element hidden$savedNote (tap Undo to restore)")
    }

    fun deleteSelectedElement() {
        webViews[_activeTabId.value]?.evaluateJavascript(PageEditorJs.DELETE_SELECTED_JS, null)
        _selectedElement.value = null
        emitToast("Node deleted (tap Undo to restore)")
    }

    fun selectParentElement() {
        val wv = webViews[_activeTabId.value] ?: return
        wv.evaluateJavascript(PageEditorJs.SELECT_PARENT_JS) { raw ->
            val result = PageExtractors.decodeJsString(raw)
            if (result == "NONE") emitToast("Already at top-level element")
        }
    }

    fun duplicateSelectedElement() {
        webViews[_activeTabId.value]?.evaluateJavascript(PageEditorJs.DUPLICATE_SELECTED_JS, null)
        emitToast("Element duplicated")
    }

    fun undoPageEdit() {
        val wv = webViews[_activeTabId.value] ?: return
        wv.evaluateJavascript(PageEditorJs.UNDO_LAST_EDIT_JS) { raw ->
            val result = PageExtractors.decodeJsString(raw)
            emitToast(if (result == "OK") "Undid last edit" else "Nothing to undo")
        }
    }

    fun resetPageEdits() {
        exitEditMode()
        reloadOrStop()
        emitToast("Page reloaded to original")
    }

    // ---- Full Website Reverse Engineer / X-Ray ----

    fun openReverseEngineer(initialTab: Int = 0) {
        _selectedElement.value = null
        _reverseEngineerInitialTab.value = initialTab
        _activeScreen.value = AppScreen.REVERSE_ENGINEER
        analyzeActiveSite()
    }

    fun openDbEditor() {
        openReverseEngineer(initialTab = 2)
    }

    // ---- Full Client-Side Website Codebase Explorer & Live File Editor ----

    fun openCodebase() {
        _selectedElement.value = null
        _activeScreen.value = AppScreen.CODEBASE
        scanCodebase()
    }

    fun scanCodebase() {
        val tab = activeTab()
        val wv = webViews[tab.id]
        if (tab.isHome || wv == null) {
            _codebaseState.value = com.example.model.CodebaseState()
            return
        }
        _codebaseState.update { it.copy(siteUrl = tab.url, siteTitle = tab.title, isDiscovering = true) }
        wv.evaluateJavascript(SiteCodebaseEngine.DISCOVER_CODEBASE_JS) { raw ->
            val parsed = SiteCodebaseEngine.parseCodebase(raw)
            if (parsed != null) {
                _codebaseState.value = parsed
            } else {
                _codebaseState.update { it.copy(isDiscovering = false) }
                emitToast("Could not scan site codebase")
            }
        }
    }

    fun selectCodebaseFile(file: com.example.model.CodebaseFileEntry) {
        _codebaseState.update { it.copy(selectedFileId = file.id) }
        if (file.isLoaded || file.isLoading || file.isInline || file.kind == com.example.model.CodebaseFileKind.ASSET) {
            return
        }
        val url = file.url
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            _codebaseState.update { state ->
                state.copy(
                    files = state.files.map {
                        if (it.id == file.id) it.copy(error = "Unsupported URL scheme") else it
                    },
                )
            }
            return
        }
        val tab = activeTab()
        val referer = tab.url
        val userAgent = runCatching { webViews[tab.id]?.settings?.userAgentString }.getOrNull()
        _codebaseState.update { state ->
            state.copy(
                files = state.files.map {
                    if (it.id == file.id) it.copy(isLoading = true, error = null) else it
                },
            )
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val conn = (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply {
                        connectTimeout = 10_000
                        readTimeout = 10_000
                        instanceFollowRedirects = true
                        if (!userAgent.isNullOrBlank()) setRequestProperty("User-Agent", userAgent)
                        if (referer.isNotBlank()) setRequestProperty("Referer", referer)
                        val cookie = runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull()
                        if (!cookie.isNullOrBlank()) setRequestProperty("Cookie", cookie)
                    }
                    try {
                        val code = conn.responseCode
                        if (code >= 400) throw IllegalStateException("HTTP $code while loading ${file.name}")
                        val maxBytes = 320_000
                        val buf = ByteArray(8192)
                        val out = java.io.ByteArrayOutputStream()
                        conn.inputStream.use { stream ->
                            while (true) {
                                val read = stream.read(buf)
                                if (read == -1) break
                                val rem = maxBytes - out.size()
                                if (read > rem) {
                                    out.write(buf, 0, rem)
                                    break
                                }
                                out.write(buf, 0, read)
                            }
                        }
                        out.toString(Charsets.UTF_8.name())
                    } finally {
                        conn.disconnect()
                    }
                }
            }
            _codebaseState.update { state ->
                state.copy(
                    files = state.files.map { entry ->
                        if (entry.id != file.id) entry
                        else result.fold(
                            onSuccess = { text ->
                                entry.copy(
                                    isLoading = false,
                                    isLoaded = true,
                                    originalContent = text,
                                    content = text,
                                    sizeBytes = text.length.toLong(),
                                    error = null,
                                )
                            },
                            onFailure = { err ->
                                entry.copy(
                                    isLoading = false,
                                    error = err.message ?: "Failed to load file",
                                )
                            },
                        )
                    },
                )
            }
        }
    }

    fun updateCodebaseDraft(fileId: String, content: String) {
        _codebaseState.update { state ->
            state.copy(
                files = state.files.map {
                    if (it.id == fileId) it.copy(content = content) else it
                },
            )
        }
    }

    fun createCodebaseFile(
        fileName: String,
        kind: com.example.model.CodebaseFileKind,
        initialContent: String,
    ) {
        val safeName = fileName.trim().ifBlank { "custom.js" }
        val ext = safeName.substringAfterLast('.', kind.extension)
        val id = "custom:${System.currentTimeMillis()}:$safeName"
        val entry = com.example.model.CodebaseFileEntry(
            id = id,
            path = "custom/$safeName",
            name = safeName,
            kind = kind,
            isInline = true,
            isLoaded = true,
            isModified = true,
            isCreatedLocally = true,
            customExt = ext,
            sizeBytes = initialContent.toByteArray(Charsets.UTF_8).size.toLong(),
            originalContent = "",
            content = initialContent,
        )
        _codebaseState.update { state ->
            state.copy(
                files = listOf(entry) + state.files,
                selectedFileId = entry.id,
            )
        }
        emitToast("Created $safeName")
    }

    fun applyCodebaseFileLive(file: com.example.model.CodebaseFileEntry, editedContent: String) {
        val wv = webViews[_activeTabId.value] ?: return
        val js = when (file.kind) {
            com.example.model.CodebaseFileKind.HTML -> {
                if (file.isCreatedLocally) {
                    MultiLangCodeInjector.buildInjectSnippetJs(
                        com.example.model.ConsoleLanguage.HTML,
                        editedContent,
                        idSuffix = file.id,
                    )
                } else {
                    SiteCodebaseEngine.applyHtmlPatchJs(editedContent)
                }
            }
            com.example.model.CodebaseFileKind.CSS -> SiteCodebaseEngine.applyCssPatchJs(
                fileId = file.id,
                sourceUrl = file.url,
                isInline = file.isInline,
                inlineIndex = file.inlineIndex,
                newCss = editedContent,
            )
            com.example.model.CodebaseFileKind.JS -> SiteCodebaseEngine.applyJsPatchJs(editedContent)
            com.example.model.CodebaseFileKind.SVG -> {
                if (file.isInline && file.inlineIndex >= 0 && !file.isCreatedLocally) {
                    MultiLangCodeInjector.buildReplaceSvgJs(file.inlineIndex, editedContent)
                } else {
                    MultiLangCodeInjector.buildInjectSnippetJs(
                        com.example.model.ConsoleLanguage.SVG,
                        editedContent,
                        idSuffix = file.id,
                    )
                }
            }
            com.example.model.CodebaseFileKind.MARKDOWN -> MultiLangCodeInjector.buildInjectSnippetJs(
                com.example.model.ConsoleLanguage.MARKDOWN,
                editedContent,
                idSuffix = file.id,
            )
            com.example.model.CodebaseFileKind.JSON -> MultiLangCodeInjector.buildInjectSnippetJs(
                com.example.model.ConsoleLanguage.JSON,
                editedContent,
                idSuffix = file.id,
            )
            com.example.model.CodebaseFileKind.XML -> MultiLangCodeInjector.buildInjectSnippetJs(
                com.example.model.ConsoleLanguage.XML,
                editedContent,
                idSuffix = file.id,
            )
            com.example.model.CodebaseFileKind.GLSL -> MultiLangCodeInjector.buildInjectSnippetJs(
                com.example.model.ConsoleLanguage.GLSL,
                editedContent,
                idSuffix = file.id,
            )
            else -> {
                emitToast(MultiLangCodeInjector.runtimeLabel(file.name, file.kind))
                return
            }
        }
        wv.evaluateJavascript(js) { raw ->
            val result = PageExtractors.decodeJsString(raw)
            if (result.startsWith("ERR:")) {
                emitToast(result.removePrefix("ERR:"))
            } else {
                _codebaseState.update { state ->
                    state.copy(
                        files = state.files.map {
                            if (it.id == file.id) it.copy(content = editedContent, isModified = true) else it
                        },
                    )
                }
                emitToast(result.takeIf { it.startsWith("OK:") }?.removePrefix("OK:")?.trim() ?: "Applied ${file.name} live to website")
            }
        }
    }

    fun revertCodebaseFile(file: com.example.model.CodebaseFileEntry) {
        val wv = webViews[_activeTabId.value] ?: return
        val js = when (file.kind) {
            com.example.model.CodebaseFileKind.HTML -> SiteCodebaseEngine.applyHtmlPatchJs(file.originalContent)
            com.example.model.CodebaseFileKind.CSS -> SiteCodebaseEngine.revertCssPatchJs(
                fileId = file.id,
                sourceUrl = file.url,
                isInline = file.isInline,
                inlineIndex = file.inlineIndex,
            )
            com.example.model.CodebaseFileKind.JS -> null
            else -> null
        }
        if (js != null) {
            wv.evaluateJavascript(js, null)
        }
        _codebaseState.update { state ->
            state.copy(
                files = state.files.map {
                    if (it.id == file.id) it.copy(content = it.originalContent, isModified = false) else it
                },
            )
        }
        emitToast(if (file.kind == com.example.model.CodebaseFileKind.JS) "Draft reverted (reload page to reset executed JS)" else "Reverted ${file.name}")
    }

    // ---- Persistent Per-Site CSS & JS Overrides ----

    fun saveSiteOverride(
        id: Long = 0L,
        name: String,
        hostPattern: String,
        kind: String,
        content: String,
        enabled: Boolean = true,
    ) {
        val cleanHost = SiteOverridesInjector.normalizePattern(hostPattern)
        val cleanKind = if (kind.equals("JS", ignoreCase = true)) "JS" else "CSS"
        val cleanName = name.trim().ifBlank { "$cleanKind Rule ($cleanHost)" }
        viewModelScope.launch {
            repository.upsertSiteOverride(
                id = id,
                name = cleanName,
                hostPattern = cleanHost,
                kind = cleanKind,
                content = content,
                enabled = enabled,
            )
            emitToast("Saved rule \"$cleanName\" for $cleanHost")
            if (enabled) {
                applyOverridesToActiveTab(showToast = false)
            }
        }
    }

    fun toggleSiteOverride(id: Long, enabled: Boolean) {
        viewModelScope.launch {
            repository.setSiteOverrideEnabled(id, enabled)
            emitToast(if (enabled) "Rule enabled (applied on reload or Apply)" else "Rule paused (reload page to clear)")
        }
    }

    fun deleteSiteOverride(id: Long) {
        viewModelScope.launch {
            repository.deleteSiteOverride(id)
            emitToast("Rule deleted")
        }
    }

    fun applyOverridesToActiveTab(showToast: Boolean = true) {
        val tab = activeTab()
        val wv = webViews[tab.id] ?: return
        val host = tabPageHosts[tab.id] ?: SiteOverridesInjector.extractHost(tab.url)
        if (host.isBlank()) {
            if (showToast) emitToast("Open a webpage first")
            return
        }
        viewModelScope.launch {
            val matching = repository.getEnabledSiteOverrides().filter {
                SiteOverridesInjector.matchesHost(it.hostPattern, host)
            }
            if (matching.isEmpty()) {
                if (showToast) emitToast("No enabled rules match $host")
                return@launch
            }
            val js = SiteOverridesInjector.buildInjectOverridesJs(matching)
            if (js.isNotBlank()) {
                wv.evaluateJavascript(js, null)
                if (showToast) emitToast("Applied ${matching.size} rule(s) to $host")
            }
        }
    }

    fun saveCodebaseFileAsOverride(file: com.example.model.CodebaseFileEntry, content: String) {
        val kind = when (file.kind) {
            com.example.model.CodebaseFileKind.CSS -> "CSS"
            com.example.model.CodebaseFileKind.JS -> "JS"
            else -> {
                emitToast("Only CSS and JS files can be saved as auto-inject rules")
                return
            }
        }
        val tab = activeTab()
        val host = SiteOverridesInjector.extractHost(tab.url).ifBlank { "*" }
        saveSiteOverride(
            name = file.name.ifBlank { "$kind override" },
            hostPattern = host,
            kind = kind,
            content = content,
            enabled = true,
        )
    }

    // ---- Live API Workbench (REST / HTTP Tester) ----

    fun openApiTester(prefillUrl: String = "") {
        _apiPreviewState.value = null
        val target = prefillUrl.trim().ifBlank {
            _apiRequestState.value.url.ifBlank {
                val cur = activeTab().url
                if (cur.startsWith("http")) cur else ""
            }
        }
        _apiRequestState.update { it.copy(url = target) }
        _activeScreen.value = AppScreen.API_TESTER
    }

    fun updateApiRequest(updated: ApiRequestState) {
        _apiRequestState.value = updated
    }

    fun sendApiRequest() {
        val req = _apiRequestState.value
        if (req.url.isBlank() || req.isSending) return
        val tabId = _activeTabId.value
        val ua = webViews[tabId]?.settings?.userAgentString
        val normalizedUrl = ApiWorkbenchEngine.normalizeUrl(req.url)
        val cookieHeader = if (req.includeBrowserCookies) {
            runCatching { CookieManager.getInstance().getCookie(normalizedUrl) }.getOrNull()
        } else {
            null
        }
        _apiRequestState.update { it.copy(isSending = true) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                ApiWorkbenchEngine.executeRequest(
                    req = req,
                    userAgent = ua,
                    cookieHeader = cookieHeader,
                )
            }
            _apiResponseState.value = result
            _apiRequestState.update { it.copy(isSending = false) }
        }
    }

    // ---- All-in-One Website & File/APK Deep Scanner ----

    fun openSiteScanner() {
        _selectedElement.value = null
        _activeScreen.value = AppScreen.SITE_SCANNER
        scanActiveSite()
    }

    fun scanActiveSite() {
        val tab = activeTab()
        val wv = webViews[tab.id]
        if (tab.isHome || wv == null) {
            _siteScanReport.value = null
            _isScanningSite.value = false
            return
        }
        _isScanningSite.value = true
        _urlCheckResults.value = emptyMap()
        wv.evaluateJavascript(SiteDeepScanner.SCAN_SITE_JS) { raw ->
            val parsed = SiteDeepScanner.parseScanReport(raw)
            _siteScanReport.value = parsed
            _isScanningSite.value = false
            if (parsed == null) emitToast("Could not scan this page")
        }
    }

    fun checkUrlStatus(url: String) {
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            _urlCheckResults.update {
                it + (url to com.example.model.UrlCheckResult(url = url, error = "Unsupported scheme"))
            }
            return
        }
        val tab = activeTab()
        val referer = tab.url
        val userAgent = runCatching { webViews[tab.id]?.settings?.userAgentString }.getOrNull()
        _urlCheckResults.update {
            it + (url to com.example.model.UrlCheckResult(url = url, isChecking = true))
        }
        viewModelScope.launch {
            val result = kotlinx.coroutines.withContext(Dispatchers.IO) {
                runCatching {
                    fun requestWith(method: String): java.net.HttpURLConnection {
                        return (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply {
                            requestMethod = method
                            connectTimeout = 8_000
                            readTimeout = 8_000
                            instanceFollowRedirects = true
                            if (!userAgent.isNullOrBlank()) setRequestProperty("User-Agent", userAgent)
                            if (referer.isNotBlank()) setRequestProperty("Referer", referer)
                            val cookie = runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull()
                            if (!cookie.isNullOrBlank()) setRequestProperty("Cookie", cookie)
                        }
                    }
                    var conn = requestWith("HEAD")
                    try {
                        var code = conn.responseCode
                        if (code == 405 || code == 403 || code == 501) {
                            conn.disconnect()
                            conn = requestWith("GET")
                            code = conn.responseCode
                        }
                        val length = conn.contentLengthLong
                        com.example.model.UrlCheckResult(
                            url = url,
                            isChecking = false,
                            statusCode = code,
                            contentType = conn.contentType.orEmpty(),
                            contentLength = length,
                            contentDisposition = conn.getHeaderField("Content-Disposition").orEmpty(),
                            finalUrl = conn.url?.toString().orEmpty(),
                        )
                    } finally {
                        conn.disconnect()
                    }
                }.getOrElse { err ->
                    com.example.model.UrlCheckResult(
                        url = url,
                        isChecking = false,
                        error = err.message ?: "Request failed",
                    )
                }
            }
            _urlCheckResults.update { it + (url to result) }
        }
    }

    fun downloadUrlDirect(context: Context, url: String) {
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            emitToast("Invalid download URL")
            return
        }
        val tab = activeTab()
        val ua = runCatching { webViews[tab.id]?.settings?.userAgentString }.getOrNull()
        val guess = android.webkit.URLUtil.guessFileName(url, null, null)
        enqueueDownload(
            context = context,
            url = url,
            userAgent = ua,
            contentDisposition = null,
            mimeType = null,
            fileName = guess,
        )
    }

    // ---- Live Browser Database & Storage Editor ----

    private fun runDbMutation(js: String, successMsg: String, delayRescanMs: Long = 180L) {
        val wv = webViews[_activeTabId.value] ?: return
        wv.evaluateJavascript(js) { raw ->
            val result = PageExtractors.decodeJsString(raw)
            if (result.startsWith("ERR:")) {
                emitToast(result.removePrefix("ERR:"))
            } else {
                emitToast(successMsg)
                mainHandler.postDelayed({ analyzeActiveSite() }, delayRescanMs)
            }
        }
    }

    fun setStorageEntry(kind: String, key: String, value: String) {
        val k = key.trim()
        if (k.isEmpty()) {
            emitToast("Key cannot be empty")
            return
        }
        when (kind) {
            "localStorage" -> runDbMutation(PageDbEditorJs.setLocalStorageJs(k, value), "Saved localStorage '$k'")
            "sessionStorage" -> runDbMutation(PageDbEditorJs.setSessionStorageJs(k, value), "Saved sessionStorage '$k'")
            "cookie" -> runDbMutation(PageDbEditorJs.setCookieJs(k, value), "Saved cookie '$k'")
        }
    }

    fun deleteStorageEntry(kind: String, key: String) {
        when (kind) {
            "localStorage" -> runDbMutation(PageDbEditorJs.deleteLocalStorageJs(key), "Deleted '$key' from localStorage")
            "sessionStorage" -> runDbMutation(PageDbEditorJs.deleteSessionStorageJs(key), "Deleted '$key' from sessionStorage")
            "cookie" -> runDbMutation(PageDbEditorJs.deleteCookieJs(key), "Deleted cookie '$key'")
        }
    }

    fun clearStorageBucket(kind: String) {
        when (kind) {
            "localStorage" -> runDbMutation(PageDbEditorJs.clearLocalStorageJs(), "Cleared localStorage")
            "sessionStorage" -> runDbMutation(PageDbEditorJs.clearSessionStorageJs(), "Cleared sessionStorage")
            "cookie" -> runDbMutation(PageDbEditorJs.clearAllCookiesJs(), "Cleared JS-readable cookies")
        }
    }

    fun createIndexedDbStore(dbName: String, storeName: String, keyPath: String, autoIncrement: Boolean) {
        runDbMutation(
            PageDbEditorJs.createIndexedDbJs(dbName, storeName, keyPath, autoIncrement),
            "Created store '$storeName' in $dbName",
            delayRescanMs = 450L,
        )
    }

    fun exploreIndexedDbStore(dbName: String, storeName: String) {
        val wv = webViews[_activeTabId.value] ?: return
        _idbStoreState.value = com.example.model.IndexedDbStoreState(
            dbName = dbName,
            storeName = storeName,
            isLoading = true,
        )
        wv.evaluateJavascript(PageDbEditorJs.readIndexedDbRowsJs(dbName, storeName), null)
        mainHandler.postDelayed({
            val cur = _idbStoreState.value
            if (cur != null && cur.isLoading && cur.dbName == dbName && cur.storeName == storeName) {
                wv.evaluateJavascript("window.__bloodIdbRowsJson || ''") { raw ->
                    val decoded = PageExtractors.decodeJsString(raw)
                    val parsed = PageDbEditorJs.parseIndexedDbRows(decoded)
                    if (parsed != null) {
                        _idbStoreState.value = parsed
                    } else {
                        _idbStoreState.value = cur.copy(isLoading = false, error = "Timed out reading IndexedDB store")
                    }
                }
            }
        }, 2800L)
    }

    fun dismissIdbStoreExplorer() {
        _idbStoreState.value = null
    }

    fun putIndexedDbRecord(
        dbName: String,
        storeName: String,
        jsonPayload: String,
        explicitKeyJson: String? = null,
    ) {
        val wv = webViews[_activeTabId.value] ?: return
        wv.evaluateJavascript(PageDbEditorJs.putIndexedDbRecordJs(dbName, storeName, jsonPayload, explicitKeyJson)) { raw ->
            val result = PageExtractors.decodeJsString(raw)
            if (result.startsWith("ERR:")) {
                emitToast(result.removePrefix("ERR:"))
            } else {
                emitToast("Saved record to $storeName")
                mainHandler.postDelayed({
                    analyzeActiveSite()
                    if (_idbStoreState.value?.dbName == dbName && _idbStoreState.value?.storeName == storeName) {
                        exploreIndexedDbStore(dbName, storeName)
                    }
                }, 350L)
            }
        }
    }

    fun deleteIndexedDbRecord(dbName: String, storeName: String, keyJson: String) {
        val wv = webViews[_activeTabId.value] ?: return
        wv.evaluateJavascript(PageDbEditorJs.deleteIndexedDbRecordJs(dbName, storeName, keyJson)) { raw ->
            val result = PageExtractors.decodeJsString(raw)
            if (result.startsWith("ERR:")) {
                emitToast(result.removePrefix("ERR:"))
            } else {
                emitToast("Deleted row")
                mainHandler.postDelayed({
                    analyzeActiveSite()
                    if (_idbStoreState.value?.dbName == dbName && _idbStoreState.value?.storeName == storeName) {
                        exploreIndexedDbStore(dbName, storeName)
                    }
                }, 300L)
            }
        }
    }

    fun clearIndexedDbStore(dbName: String, storeName: String) {
        val wv = webViews[_activeTabId.value] ?: return
        wv.evaluateJavascript(PageDbEditorJs.clearIndexedDbStoreJs(dbName, storeName)) { raw ->
            val result = PageExtractors.decodeJsString(raw)
            if (result.startsWith("ERR:")) {
                emitToast(result.removePrefix("ERR:"))
            } else {
                emitToast("Cleared store $storeName")
                mainHandler.postDelayed({
                    analyzeActiveSite()
                    if (_idbStoreState.value?.dbName == dbName && _idbStoreState.value?.storeName == storeName) {
                        exploreIndexedDbStore(dbName, storeName)
                    }
                }, 350L)
            }
        }
    }

    fun deleteIndexedDb(dbName: String) {
        runDbMutation(
            PageDbEditorJs.deleteIndexedDbJs(dbName),
            "Deleted IndexedDB $dbName",
            delayRescanMs = 450L,
        )
    }

    fun deleteCacheBucket(cacheName: String) {
        runDbMutation(
            PageDbEditorJs.deleteCacheBucketJs(cacheName),
            "Cleared cache '$cacheName'",
            delayRescanMs = 350L,
        )
    }

    fun deleteCacheEntry(cacheName: String, url: String) {
        runDbMutation(
            PageDbEditorJs.deleteCacheEntryJs(cacheName, url),
            "Removed cached entry",
            delayRescanMs = 300L,
        )
    }

    fun exportStorageSnapshot(context: Context) {
        val tab = activeTab()
        val wv = webViews[tab.id] ?: return
        wv.evaluateJavascript(PageDbEditorJs.EXPORT_STORAGE_SNAPSHOT_JS) { raw ->
            val json = PageExtractors.decodeJsString(raw).ifBlank { "{}" }
            ExportUtils.copyToClipboard(context, "Storage Snapshot", json)
            val ok = ExportUtils.shareExportFile(
                context = context,
                title = "${tab.displayHost}_storage",
                extension = "json",
                mimeType = "application/json",
                content = json,
            )
            emitToast(if (ok) "Exported & copied storage snapshot" else "Copied storage snapshot JSON")
        }
    }

    fun importStorageSnapshot(jsonSnapshot: String) {
        val wv = webViews[_activeTabId.value] ?: return
        wv.evaluateJavascript(PageDbEditorJs.importStorageSnapshotJs(jsonSnapshot)) { raw ->
            val result = PageExtractors.decodeJsString(raw)
            if (result.startsWith("ERR:")) {
                emitToast(result.removePrefix("ERR:"))
            } else {
                emitToast(result.removePrefix("OK:").ifBlank { "Snapshot imported" })
                mainHandler.postDelayed({ analyzeActiveSite() }, 250L)
            }
        }
    }

    fun runDbQuery(rawCode: String) {
        val wv = webViews[_activeTabId.value] ?: return
        _dbQueryState.value = com.example.model.DbQueryState(isRunning = true)
        wv.evaluateJavascript(PageDbEditorJs.buildDbQueryJs(rawCode), null)
        mainHandler.postDelayed({
            if (_dbQueryState.value.isRunning) {
                wv.evaluateJavascript("window.__bloodDbQueryResult || ''") { raw ->
                    if (_dbQueryState.value.isRunning) {
                        val decoded = PageExtractors.decodeJsString(raw)
                        _dbQueryState.value = PageDbEditorJs.parseDbQueryResult(decoded)
                    }
                }
            }
        }, 3500L)
    }

    fun inspectApiEndpoint(url: String) {
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            _apiPreviewState.value = com.example.model.ApiPreviewState(
                url = url,
                isLoading = false,
                error = "Only http/https endpoints can be previewed.",
            )
            return
        }
        val tab = activeTab()
        val referer = tab.url
        val userAgent = runCatching { webViews[tab.id]?.settings?.userAgentString }.getOrNull()
        _apiPreviewState.value = com.example.model.ApiPreviewState(url = url, isLoading = true)
        viewModelScope.launch {
            val result = kotlinx.coroutines.withContext(Dispatchers.IO) {
                runCatching {
                    val conn = (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 10_000
                        readTimeout = 10_000
                        instanceFollowRedirects = true
                        setRequestProperty("Accept", "application/json, text/plain, */*")
                        if (!userAgent.isNullOrBlank()) setRequestProperty("User-Agent", userAgent)
                        if (referer.isNotBlank()) setRequestProperty("Referer", referer)
                        val cookie = runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull()
                        if (!cookie.isNullOrBlank()) setRequestProperty("Cookie", cookie)
                    }
                    try {
                        val code = conn.responseCode
                        val contentType = conn.contentType.orEmpty()
                        val stream = if (code >= 400) conn.errorStream else conn.inputStream
                        val maxBytes = 200_000
                        val buffer = ByteArray(8192)
                        val out = java.io.ByteArrayOutputStream()
                        var truncated = false
                        if (stream != null) {
                            stream.use { s ->
                                while (true) {
                                    val read = s.read(buffer)
                                    if (read == -1) break
                                    val remaining = maxBytes - out.size()
                                    if (read > remaining) {
                                        out.write(buffer, 0, remaining)
                                        truncated = true
                                        break
                                    }
                                    out.write(buffer, 0, read)
                                }
                            }
                        }
                        val rawBody = out.toString(Charsets.UTF_8.name())
                        val formatted = PageDbEditorJs.prettyPrintJsonIfValid(rawBody)
                        com.example.model.ApiPreviewState(
                            url = url,
                            isLoading = false,
                            statusCode = code,
                            contentType = contentType,
                            body = formatted,
                            truncated = truncated,
                        )
                    } finally {
                        conn.disconnect()
                    }
                }
            }
            if (_apiPreviewState.value?.url == url) {
                _apiPreviewState.value = result.getOrElse { err ->
                    com.example.model.ApiPreviewState(
                        url = url,
                        isLoading = false,
                        error = err.message ?: "Failed to fetch endpoint",
                    )
                }
            }
        }
    }

    fun dismissApiPreview() {
        _apiPreviewState.value = null
    }

    fun analyzeActiveSite() {
        val tab = activeTab()
        val wv = webViews[tab.id]
        if (tab.isHome || wv == null) {
            _siteBlueprint.value = null
            _isAnalyzingSite.value = false
            return
        }
        _isAnalyzingSite.value = true
        // Async IndexedDB, CacheStorage & ServiceWorker results arrive via BloodEditorBridge.onSiteBlueprint
        wv.evaluateJavascript(SiteReverseEngineer.ANALYZE_SITE_JS, null)
        mainHandler.postDelayed({
            if (_isAnalyzingSite.value) {
                wv.evaluateJavascript("window.__bloodBlueprintJson || ''") { raw ->
                    if (_isAnalyzingSite.value) {
                        val bp = SiteReverseEngineer.parseBlueprint(raw)
                        _siteBlueprint.value = bp
                        _isAnalyzingSite.value = false
                        if (bp == null) emitToast("Timed out analyzing page")
                    }
                }
            }
        }, 4000L)
    }

    fun inspectJsFile(file: com.example.model.JsFileInfo) {
        if (file.isInline) {
            val content = file.inlineContent
            _jsPreviewState.value = com.example.model.JsInspectionState(
                file = file,
                isLoading = false,
                source = content,
                truncated = content.length >= 40_000,
                insights = SiteReverseEngineer.extractJsInsights(content),
            )
            return
        }
        val url = file.url
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            _jsPreviewState.value = com.example.model.JsInspectionState(
                file = file,
                isLoading = false,
                error = "Only http/https script URLs can be fetched.",
            )
            return
        }
        _jsPreviewState.value = com.example.model.JsInspectionState(file = file, isLoading = true)
        val tab = activeTab()
        val referer = tab.url
        val userAgent = runCatching { webViews[tab.id]?.settings?.userAgentString }.getOrNull()
        viewModelScope.launch {
            val result = kotlinx.coroutines.withContext(Dispatchers.IO) {
                runCatching {
                    val conn = (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply {
                        connectTimeout = 10_000
                        readTimeout = 10_000
                        instanceFollowRedirects = true
                        if (!userAgent.isNullOrBlank()) setRequestProperty("User-Agent", userAgent)
                        if (referer.isNotBlank()) setRequestProperty("Referer", referer)
                        val cookie = runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull()
                        if (!cookie.isNullOrBlank()) setRequestProperty("Cookie", cookie)
                    }
                    try {
                        val code = conn.responseCode
                        if (code >= 400) {
                            throw IllegalStateException("HTTP $code while fetching script")
                        }
                        val maxBytes = 320_000
                        val buffer = ByteArray(8192)
                        val out = java.io.ByteArrayOutputStream()
                        var truncated = false
                        conn.inputStream.use { stream ->
                            while (true) {
                                val read = stream.read(buffer)
                                if (read == -1) break
                                val remaining = maxBytes - out.size()
                                if (read > remaining) {
                                    out.write(buffer, 0, remaining)
                                    truncated = true
                                    break
                                }
                                out.write(buffer, 0, read)
                            }
                        }
                        val text = out.toString(Charsets.UTF_8.name())
                        Triple(text, truncated, SiteReverseEngineer.extractJsInsights(text))
                    } finally {
                        conn.disconnect()
                    }
                }
            }
            if (_jsPreviewState.value?.file?.url == url) {
                result.fold(
                    onSuccess = { (text, truncated, insights) ->
                        _jsPreviewState.value = com.example.model.JsInspectionState(
                            file = file,
                            isLoading = false,
                            source = text,
                            truncated = truncated,
                            insights = insights,
                        )
                    },
                    onFailure = { err ->
                        _jsPreviewState.value = com.example.model.JsInspectionState(
                            file = file,
                            isLoading = false,
                            error = err.message ?: "Failed to load JavaScript file",
                        )
                    },
                )
            }
        }
    }

    fun dismissJsPreview() {
        _jsPreviewState.value = null
    }

    fun saveBlueprintExtract() {
        val bp = _siteBlueprint.value ?: return
        val report = SiteReverseEngineer.toMarkdownReport(bp)
        viewModelScope.launch {
            repository.saveExtract(
                url = bp.url,
                title = "Blueprint: ${bp.title.ifBlank { bp.origin }}",
                mode = OutputMode.JSON,
                content = bp.rawJson.ifBlank { report },
            )
            emitToast("Saved site blueprint to Extracts")
        }
    }

    fun openPageTools() {
        _pageToolsVisible.value = true
    }

    fun dismissPageTools() {
        _pageToolsVisible.value = false
    }

    fun toggleSplitView() {
        val currentSplit = _splitTabId.value
        val activeId = _activeTabId.value
        if (currentSplit != null) {
            _splitTabId.value = null
            emitToast("Split view closed")
            return
        }
        val otherTab = _tabs.value.firstOrNull { it.id != activeId }
        val targetId = if (otherTab != null) {
            otherTab.id
        } else {
            val fresh = BrowserTab(desktopMode = settings.value.defaultDesktopMode)
            _tabs.update { it + fresh }
            fresh.id
        }
        _splitTabId.value = targetId
        _activeScreen.value = AppScreen.BROWSER
        emitToast("Split view enabled")
    }

    fun swapSplitTabs() {
        val splitId = _splitTabId.value ?: return
        val activeId = _activeTabId.value
        if (splitId == activeId || _tabs.value.none { it.id == splitId }) return
        exitEditMode()
        _activeTabId.value = splitId
        _splitTabId.value = activeId
    }

    fun closeSplitView() {
        _splitTabId.value = null
    }

    fun setPageFilter(mode: PageFilterMode) {
        _pageFilter.value = mode
        val js = BrowserPowerTools.buildPageFilterJs(mode)
        webViews.values.forEach { wv -> wv.evaluateJavascript(js, null) }
        emitToast(if (mode == PageFilterMode.NORMAL) "Visual filter reset" else "Filter: ${mode.label}")
    }

    fun setAutoScrollSpeed(speedPxPerTick: Int) {
        _autoScrollSpeed.value = speedPxPerTick.coerceAtLeast(0)
        val wv = webViews[_activeTabId.value]
        if (wv == null) {
            emitToast("Open a webpage to use auto-scroll")
            return
        }
        wv.evaluateJavascript(BrowserPowerTools.buildAutoScrollJs(_autoScrollSpeed.value), null)
        emitToast(if (_autoScrollSpeed.value <= 0) "Auto-scroll stopped" else "Auto-scroll started")
    }

    fun toggleMuteMedia() {
        val next = !_isPageMuted.value
        _isPageMuted.value = next
        val js = BrowserPowerTools.buildMuteMediaJs(next)
        webViews.values.forEach { wv -> wv.evaluateJavascript(js, null) }
        emitToast(if (next) "Page audio & video muted" else "Page audio & video unmuted")
    }

    fun copyCleanActiveUrl(context: Context) {
        val rawUrl = activeTab().url
        if (rawUrl.isBlank() || activeTab().isHome) {
            emitToast("No active page URL to clean")
            return
        }
        val clean = BrowserPowerTools.stripTrackingParams(rawUrl)
        val removed = BrowserPowerTools.removedTrackingCount(rawUrl)
        ExportUtils.copyToClipboard(context, "Clean URL", clean)
        emitToast(
            if (removed > 0) "Copied clean URL (removed $removed tracker${if (removed == 1) "" else "s"})"
            else "Copied URL (already clean)",
        )
    }

    fun saveActivePageOfflineHtml(context: Context) {
        val tab = activeTab()
        val wv = webViews[tab.id]
        if (tab.isHome || wv == null) {
            emitToast("Open a webpage first")
            return
        }
        wv.evaluateJavascript(BrowserPowerTools.buildCaptureOfflineHtmlJs()) { raw ->
            val html = PageExtractors.decodeJsString(raw)
            if (html.isBlank() || html.startsWith("ERR:")) {
                emitToast("Could not capture page HTML")
                return@evaluateJavascript
            }
            val safeTitle = tab.displayHost.ifBlank { "page" }
            val ok = ExportUtils.shareExportFile(
                context = context,
                title = "$safeTitle-offline",
                extension = "html",
                mimeType = "text/html",
                content = html,
            )
            if (ok) {
                emitToast("Saved offline HTML snapshot")
            } else {
                ExportUtils.copyToClipboard(context, "Offline HTML", html)
                emitToast("Copied offline HTML to clipboard")
            }
        }
    }

    fun setUserAgentPreset(preset: UserAgentPreset) {
        _userAgentPreset.value = preset
        val active = activeTab()
        val wv = webViews[active.id]
        if (wv != null) {
            applySettingsToWebView(wv, settings.value, active.desktopMode, active.isIncognito)
            if (!active.isHome) {
                loadStartTimes[active.id] = System.currentTimeMillis()
                wv.reload()
            }
        }
        emitToast("Identity: ${preset.label}")
    }

    fun toggleDevGrid() {
        val next = !_devGridEnabled.value
        _devGridEnabled.value = next
        val js = DevToolsEngine.buildLayoutGridJs(next)
        webViews.values.forEach { it.evaluateJavascript(js, null) }
        emitToast(if (next) "Layout grid overlay ON" else "Layout grid overlay OFF")
    }

    fun toggleDevA11y() {
        val next = !_devA11yEnabled.value
        _devA11yEnabled.value = next
        val js = DevToolsEngine.buildA11yHighlightJs(next)
        val activeWv = webViews[_activeTabId.value]
        if (activeWv != null && next) {
            activeWv.evaluateJavascript(js) { raw ->
                val result = PageExtractors.decodeJsString(raw)
                val count = result.substringAfter("ON:", "0").toIntOrNull() ?: 0
                emitToast(if (count > 0) "A11y overlay ON ($count flagged)" else "A11y overlay ON (0 issues flagged)")
            }
            webViews.forEach { (id, wv) ->
                if (id != _activeTabId.value) wv.evaluateJavascript(js, null)
            }
        } else {
            webViews.values.forEach { it.evaluateJavascript(js, null) }
            emitToast(if (next) "A11y overlay ON" else "A11y overlay OFF")
        }
    }

    fun setDevViewportPreset(preset: DevViewportPreset) {
        _devViewportPreset.value = preset
        emitToast(if (preset == DevViewportPreset.FULL) "Viewport: Full width" else "Viewport: ${preset.label}")
    }

    fun cycleDevViewportPreset() {
        val values = DevViewportPreset.entries
        val nextIdx = (values.indexOf(_devViewportPreset.value) + 1) % values.size
        setDevViewportPreset(values[nextIdx])
    }

    fun openDevVitals() {
        val tab = activeTab()
        val wv = webViews[tab.id]
        if (tab.isHome || wv == null) {
            emitToast("Open a webpage to profile performance")
            return
        }
        _devVitalsReport.value = DevVitalsReport(url = tab.url, isLoading = true)
        refreshDevVitals()
    }

    fun refreshDevVitals() {
        val tab = activeTab()
        val wv = webViews[tab.id]
        if (tab.isHome || wv == null) {
            _devVitalsReport.value = DevVitalsReport(errorMessage = "Open a webpage first.")
            return
        }
        _devVitalsReport.value = (_devVitalsReport.value ?: DevVitalsReport(url = tab.url)).copy(
            url = tab.url,
            isLoading = true,
            errorMessage = null,
        )
        wv.evaluateJavascript(DevToolsEngine.buildCollectVitalsJs()) { raw ->
            val decoded = PageExtractors.decodeJsString(raw)
            _devVitalsReport.value = DevToolsEngine.parseVitalsReport(decoded)
        }
    }

    fun dismissDevVitals() {
        _devVitalsReport.value = null
    }

    fun copyActivePageCurl(context: Context) {
        val tab = activeTab()
        if (tab.isHome || tab.url.isBlank()) {
            emitToast("Open a webpage to copy cURL")
            return
        }
        val ua = _userAgentPreset.value.uaString ?: if (tab.desktopMode) DESKTOP_USER_AGENT else null
        val cmd = DevToolsEngine.buildCurlCommand(tab.url, "GET", ua)
        ExportUtils.copyToClipboard(context, "cURL", cmd)
        emitToast("Copied cURL command")
    }

    fun clearActiveNetworkLogs() {
        val tabId = _activeTabId.value
        clearPendingNetworkBuffers(tabId)
        updateTab(tabId) {
            it.copy(
                networkLogs = emptyList(),
                telemetry = it.telemetry.copy(totalRequests = 0, blockedCount = 0),
            )
        }
    }

    fun emitToast(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    private fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        _tabs.update { list ->
            list.map { if (it.id == tabId) transform(it) else it }
        }
    }

    private fun findActivity(context: Context): Activity? {
        var ctx = context
        while (ctx is ContextWrapper) {
            if (ctx is Activity) return ctx
            ctx = ctx.baseContext
        }
        return null
    }

    override fun onCleared() {
        super.onCleared()
        tts?.stop()
        tts?.shutdown()
        tts = null
        webViews.values.forEach { it.destroy() }
        webViews.clear()
    }

    class Factory(private val repository: BrowserRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BrowserViewModel(repository) as T
        }
    }
}
