package com.example.browser

import android.annotation.SuppressLint
import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Environment
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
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
import com.example.data.local.HistoryEntity
import com.example.data.local.SavedExtractEntity
import com.example.files.FileInspector
import com.example.model.AppScreen
import com.example.model.BrowserSettings
import com.example.model.BrowserTab
import com.example.model.FileKind
import com.example.model.NetworkLogEntry
import com.example.model.OpenedFile
import com.example.model.OutputMode
import com.example.model.PageTelemetry
import com.example.model.SearchEngine
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.ByteArrayInputStream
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
                        prev.blockThirdPartyCookies != currentSettings.blockThirdPartyCookies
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
                    val isBlocked = this@BrowserViewModel.settings.value.trackerShieldEnabled && TrackerShield.isBlocked(host)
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
                    clearPendingNetworkBuffers(tabId)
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

                    if (this@BrowserViewModel.settings.value.forceDarkWebPages) {
                        wv.evaluateJavascript(PageExtractors.buildDarkCssScript(true), null)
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
            cacheMode = if (isIncognito) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            mediaPlaybackRequiresUserGesture = false
            allowContentAccess = true
            allowFileAccess = true
            if (desktopMode) {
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
            is OmniboxAction.OpenScreen -> _activeScreen.value = action.screen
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
            dm.enqueue(req)
            emitToast("Downloading $fileName")
        }.onFailure {
            emitToast("Could not start download")
        }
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
            _activeTabId.value = tabId
            _activeScreen.value = AppScreen.BROWSER
        }
    }

    fun closeTab(tabId: String) {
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
        lastRecordedUrlByTab.remove(tabId)

        val remaining = _tabs.value.filterNot { it.id == tabId }
        if (remaining.isEmpty()) {
            val fresh = BrowserTab(desktopMode = settings.value.defaultDesktopMode)
            _tabs.value = listOf(fresh)
            _activeTabId.value = fresh.id
        } else {
            _tabs.value = remaining
            if (_activeTabId.value == tabId) {
                _activeTabId.value = remaining.last().id
            }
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
        val fresh = BrowserTab(desktopMode = settings.value.defaultDesktopMode)
        _tabs.value = listOf(fresh)
        _activeTabId.value = fresh.id
        _activeScreen.value = AppScreen.BROWSER
    }

    fun goHome() {
        val tabId = _activeTabId.value
        webViews[tabId]?.stopLoading()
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
