package com.example.ui

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.browser.BrowserViewModel
import com.example.browser.DevViewportPreset
import com.example.browser.ExportUtils
import com.example.browser.SiteReverseEngineer
import com.example.model.AppScreen
import com.example.model.OutputMode
import com.example.ui.components.BrowserBottomBar
import com.example.ui.components.BrowserMenuSheet
import com.example.ui.components.BrowserTopBar
import com.example.ui.components.DevPerformanceSheet
import com.example.ui.components.EditModeFloatingBar
import com.example.ui.components.ElementEditorSheet
import com.example.ui.components.FindInPageBar
import com.example.ui.components.PageToolsSheet
import com.example.ui.screens.AdBlockerScreen
import com.example.ui.screens.ApiDataPreviewSheet
import com.example.ui.screens.ApiWorkbenchScreen
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.CodebaseExplorerScreen
import com.example.ui.screens.ConsoleScreen
import com.example.ui.screens.DeepScannerScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.ExtractorViewer
import com.example.ui.screens.ExtractsScreen
import com.example.ui.screens.FileViewerScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IndexedDbStoreExplorerSheet
import com.example.ui.screens.JsSourceViewerSheet
import com.example.ui.screens.NetworkInspectorScreen
import com.example.ui.screens.ReverseEngineerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SiteOverridesScreen
import com.example.ui.screens.TabsScreen

@Composable
fun BloodBrowserRoot(viewModel: BrowserViewModel) {
    val context = LocalContext.current
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val activeTabId by viewModel.activeTabId.collectAsStateWithLifecycle()
    val activeScreen by viewModel.activeScreen.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val recentHistory by viewModel.recentHistory.collectAsStateWithLifecycle()
    val savedExtracts by viewModel.savedExtracts.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val consoleLogs by viewModel.consoleLogs.collectAsStateWithLifecycle()
    val closedTabs by viewModel.closedTabs.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val isEditMode by viewModel.isEditMode.collectAsStateWithLifecycle()
    val isDesignMode by viewModel.isDesignMode.collectAsStateWithLifecycle()
    val selectedElement by viewModel.selectedElement.collectAsStateWithLifecycle()
    val siteBlueprint by viewModel.siteBlueprint.collectAsStateWithLifecycle()
    val isAnalyzingSite by viewModel.isAnalyzingSite.collectAsStateWithLifecycle()
    val jsPreviewState by viewModel.jsPreviewState.collectAsStateWithLifecycle()
    val apiPreviewState by viewModel.apiPreviewState.collectAsStateWithLifecycle()
    val reverseEngineerInitialTab by viewModel.reverseEngineerInitialTab.collectAsStateWithLifecycle()
    val siteScanReport by viewModel.siteScanReport.collectAsStateWithLifecycle()
    val isScanningSite by viewModel.isScanningSite.collectAsStateWithLifecycle()
    val urlCheckResults by viewModel.urlCheckResults.collectAsStateWithLifecycle()
    val idbStoreState by viewModel.idbStoreState.collectAsStateWithLifecycle()
    val dbQueryState by viewModel.dbQueryState.collectAsStateWithLifecycle()
    val codebaseState by viewModel.codebaseState.collectAsStateWithLifecycle()
    val siteOverrides by viewModel.siteOverrides.collectAsStateWithLifecycle()
    val cssAutoSaveMode by viewModel.cssAutoSaveMode.collectAsStateWithLifecycle()
    val apiRequestState by viewModel.apiRequestState.collectAsStateWithLifecycle()
    val apiResponseState by viewModel.apiResponseState.collectAsStateWithLifecycle()
    val splitTabId by viewModel.splitTabId.collectAsStateWithLifecycle()
    val pageToolsVisible by viewModel.pageToolsVisible.collectAsStateWithLifecycle()
    val pageFilter by viewModel.pageFilter.collectAsStateWithLifecycle()
    val autoScrollSpeed by viewModel.autoScrollSpeed.collectAsStateWithLifecycle()
    val isPageMuted by viewModel.isPageMuted.collectAsStateWithLifecycle()
    val userAgentPreset by viewModel.userAgentPreset.collectAsStateWithLifecycle()
    val devGridEnabled by viewModel.devGridEnabled.collectAsStateWithLifecycle()
    val devA11yEnabled by viewModel.devA11yEnabled.collectAsStateWithLifecycle()
    val devViewportPreset by viewModel.devViewportPreset.collectAsStateWithLifecycle()
    val devVitalsReport by viewModel.devVitalsReport.collectAsStateWithLifecycle()
    val totalBlockedAds by viewModel.totalBlockedAds.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val findVisible by viewModel.findInPageVisible.collectAsStateWithLifecycle()
    val findQuery by viewModel.findQuery.collectAsStateWithLifecycle()
    val openedFile by viewModel.openedFile.collectAsStateWithLifecycle()
    val fullscreenVideoView by viewModel.fullscreenVideoView.collectAsStateWithLifecycle()

    val activeTab = tabs.find { it.id == activeTabId } ?: tabs.first()
    val splitTab = splitTabId?.takeIf { it != activeTab.id }?.let { id -> tabs.find { it.id == id } }
    val isBookmarked = bookmarks.any { it.url == activeTab.url }
    var menuOpen by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Zero-permission system pickers for any file, video, photo, and web <input type="file">
    val openAnyFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            viewModel.openLocalFile(context, uri)
        }
    }

    val pickVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) viewModel.openLocalFile(context, uri)
    }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) viewModel.openLocalFile(context, uri)
    }

    val webUploadLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        viewModel.deliverWebUploadUris(uris)
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.pickerRequests.collect { request ->
            when (request) {
                BrowserViewModel.PickerRequest.ANY_FILE -> openAnyFileLauncher.launch(arrayOf("*/*"))
                BrowserViewModel.PickerRequest.VIDEO -> pickVideoLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
                )
                BrowserViewModel.PickerRequest.PHOTO -> pickPhotoLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
                BrowserViewModel.PickerRequest.WEB_UPLOAD -> webUploadLauncher.launch(arrayOf("*/*"))
            }
        }
    }

    // Intercept system back cleanly across fullscreen video, WebView history, output modes, and sub-screens
    BackHandler(
        enabled = fullscreenVideoView != null ||
            idbStoreState != null ||
            apiPreviewState != null ||
            jsPreviewState != null ||
            selectedElement != null ||
            isEditMode ||
            activeScreen != AppScreen.BROWSER ||
            activeTab.outputMode != OutputMode.WEB ||
            !activeTab.isHome ||
            activeTab.canGoBack,
    ) {
        when {
            fullscreenVideoView != null -> viewModel.dismissFullscreenVideo()
            idbStoreState != null -> viewModel.dismissIdbStoreExplorer()
            apiPreviewState != null -> viewModel.dismissApiPreview()
            jsPreviewState != null -> viewModel.dismissJsPreview()
            selectedElement != null -> viewModel.dismissSelectedElement()
            isEditMode -> viewModel.exitEditMode()
            else -> viewModel.goBack()
        }
    }

    when (activeScreen) {
        AppScreen.TABS -> {
            TabsScreen(
                tabs = tabs,
                activeTabId = activeTab.id,
                closedTabCount = closedTabs.size,
                onSelectTab = viewModel::selectTab,
                onCloseTab = viewModel::closeTab,
                onDuplicateTab = viewModel::duplicateTab,
                onReopenClosed = viewModel::reopenLastClosedTab,
                onBookmarkAll = viewModel::bookmarkAllOpenTabs,
                onNewTab = { viewModel.createTab(isIncognito = false) },
                onNewIncognitoTab = { viewModel.createTab(isIncognito = true) },
                onCloseAll = viewModel::closeAllTabs,
                onBack = { viewModel.openScreen(AppScreen.BROWSER) },
            )
        }

        AppScreen.BOOKMARKS -> {
            BookmarksScreen(
                bookmarks = bookmarks,
                onOpenUrl = { viewModel.navigate(it) },
                onDelete = viewModel::deleteBookmark,
                onBack = { viewModel.openScreen(AppScreen.BROWSER) },
            )
        }

        AppScreen.HISTORY -> {
            HistoryScreen(
                history = history,
                onOpenUrl = { viewModel.navigate(it) },
                onDelete = viewModel::deleteHistoryItem,
                onClearAll = viewModel::clearHistory,
                onBack = { viewModel.openScreen(AppScreen.BROWSER) },
            )
        }

        AppScreen.EXTRACTS -> {
            ExtractsScreen(
                extracts = savedExtracts,
                onCopy = {
                    ExportUtils.copyToClipboard(context, "Blood Extract", it)
                    viewModel.emitToast("Copied to clipboard")
                },
                onShare = { entity ->
                    val mode = OutputMode.entries.find { it.name == entity.modeName } ?: OutputMode.TEXT
                    ExportUtils.shareExportFile(
                        context = context,
                        title = entity.title,
                        extension = mode.extension,
                        mimeType = mode.mimeType,
                        content = entity.content,
                    )
                },
                onDelete = viewModel::deleteExtract,
                onClearAll = viewModel::clearExtracts,
                onOpenUrl = { viewModel.navigate(it) },
                onBack = { viewModel.openScreen(AppScreen.BROWSER) },
            )
        }

        AppScreen.NETWORK -> {
            NetworkInspectorScreen(
                tab = activeTab,
                shieldEnabled = settings.trackerShieldEnabled,
                onBack = { viewModel.openScreen(AppScreen.BROWSER) },
                onOpenInApiTester = { url -> viewModel.openApiTester(url) },
                onClearLogs = viewModel::clearActiveNetworkLogs,
                onNotify = viewModel::emitToast,
            )
        }

        AppScreen.AD_BLOCKER -> {
            AdBlockerScreen(
                activeTab = activeTab,
                settings = settings,
                totalSessionBlocked = totalBlockedAds,
                onToggleEnabled = viewModel::setTrackerShield,
                onToggleCosmetic = viewModel::setCosmeticAdBlock,
                onToggleAllowCurrentSite = viewModel::toggleAllowlistForActiveTab,
                onRemoveAllowlistHost = viewModel::toggleAllowlistHost,
                onAddCustomDomain = viewModel::addCustomBlockedDomain,
                onRemoveCustomDomain = viewModel::removeCustomBlockedDomain,
                onBack = { viewModel.openScreen(AppScreen.BROWSER) },
            )
        }

        AppScreen.REVERSE_ENGINEER -> {
            ReverseEngineerScreen(
                tab = activeTab,
                blueprint = siteBlueprint,
                dbQueryState = dbQueryState,
                isAnalyzing = isAnalyzingSite,
                initialTab = reverseEngineerInitialTab,
                onRescan = viewModel::analyzeActiveSite,
                onInspectJsFile = viewModel::inspectJsFile,
                onInspectEndpoint = viewModel::inspectApiEndpoint,
                onSaveStorage = viewModel::setStorageEntry,
                onDeleteStorage = viewModel::deleteStorageEntry,
                onClearStorage = viewModel::clearStorageBucket,
                onCreateIndexedDbStore = viewModel::createIndexedDbStore,
                onExploreIndexedDbStore = viewModel::exploreIndexedDbStore,
                onPutIndexedDbRecord = { db, st, json -> viewModel.putIndexedDbRecord(db, st, json) },
                onClearIndexedDbStore = viewModel::clearIndexedDbStore,
                onDeleteIndexedDb = viewModel::deleteIndexedDb,
                onDeleteCacheBucket = viewModel::deleteCacheBucket,
                onDeleteCacheEntry = viewModel::deleteCacheEntry,
                onExportStorageSnapshot = { viewModel.exportStorageSnapshot(context) },
                onImportStorageSnapshot = viewModel::importStorageSnapshot,
                onRunDbQuery = viewModel::runDbQuery,
                onCopy = { label, text ->
                    ExportUtils.copyToClipboard(context, label, text)
                    viewModel.emitToast("Copied $label")
                },
                onExportJson = { bp ->
                    val ok = ExportUtils.shareExportFile(
                        context = context,
                        title = "${bp.title.ifBlank { activeTab.displayHost }} Blueprint",
                        extension = "json",
                        mimeType = "application/json",
                        content = bp.rawJson,
                    )
                    if (!ok) ExportUtils.shareText(context, bp.title, bp.rawJson)
                },
                onExportMarkdown = { bp ->
                    val report = SiteReverseEngineer.toMarkdownReport(bp)
                    val ok = ExportUtils.shareExportFile(
                        context = context,
                        title = "${bp.title.ifBlank { activeTab.displayHost }} Blueprint",
                        extension = "md",
                        mimeType = "text/markdown",
                        content = report,
                    )
                    if (!ok) ExportUtils.shareText(context, bp.title, report)
                },
                onSaveExtract = viewModel::saveBlueprintExtract,
                onBack = { viewModel.openScreen(AppScreen.BROWSER) },
            )
        }

        AppScreen.SITE_SCANNER -> {
            DeepScannerScreen(
                tab = activeTab,
                report = siteScanReport,
                isScanning = isScanningSite,
                urlChecks = urlCheckResults,
                onRescan = viewModel::scanActiveSite,
                onCheckUrl = viewModel::checkUrlStatus,
                onDownloadUrl = { url -> viewModel.downloadUrlDirect(context, url) },
                onOpenUrl = { url -> viewModel.navigate(url) },
                onCopy = { label, text ->
                    ExportUtils.copyToClipboard(context, label, text)
                    viewModel.emitToast("Copied $label")
                },
                onExportHtml = { report ->
                    val ok = ExportUtils.shareExportFile(
                        context = context,
                        title = "${report.title.ifBlank { activeTab.displayHost }} Source",
                        extension = "html",
                        mimeType = "text/html",
                        content = report.htmlSource,
                    )
                    if (!ok) ExportUtils.shareText(context, report.title, report.htmlSource)
                },
                onPickAnyFile = { viewModel.requestPicker(BrowserViewModel.PickerRequest.ANY_FILE) },
                onPickPhoto = { viewModel.requestPicker(BrowserViewModel.PickerRequest.PHOTO) },
                onPickVideo = { viewModel.requestPicker(BrowserViewModel.PickerRequest.VIDEO) },
                onBack = { viewModel.openScreen(AppScreen.BROWSER) },
            )
        }

        AppScreen.CODEBASE -> {
            CodebaseExplorerScreen(
                tab = activeTab,
                state = codebaseState,
                onRescan = viewModel::scanCodebase,
                onSelectFile = viewModel::selectCodebaseFile,
                onCreateFile = viewModel::createCodebaseFile,
                onUpdateDraft = viewModel::updateCodebaseDraft,
                onApplyLive = viewModel::applyCodebaseFileLive,
                onSaveAsOverride = viewModel::saveCodebaseFileAsOverride,
                onRevertFile = viewModel::revertCodebaseFile,
                onCopy = { label, text ->
                    ExportUtils.copyToClipboard(context, label, text)
                    viewModel.emitToast("Copied $label")
                },
                onExportFile = { file, content ->
                    val ext = file.customExt.ifBlank { file.name.substringAfterLast('.', file.kind.extension) }
                    val ok = ExportUtils.shareExportFile(
                        context = context,
                        title = file.name.substringBeforeLast('.').ifBlank { "file" },
                        extension = ext,
                        mimeType = "text/plain",
                        content = content,
                    )
                    if (!ok) ExportUtils.shareText(context, file.name, content)
                },
                onOpenAssetUrl = { url -> viewModel.navigate(url) },
                onDownloadAssetUrl = { url -> viewModel.downloadUrlDirect(context, url) },
                onBack = { viewModel.openScreen(AppScreen.BROWSER) },
            )
        }

        AppScreen.OVERRIDES -> {
            SiteOverridesScreen(
                overrides = siteOverrides,
                currentHost = activeTab.displayHost,
                onSaveOverride = viewModel::saveSiteOverride,
                onToggleOverride = viewModel::toggleSiteOverride,
                onDeleteOverride = viewModel::deleteSiteOverride,
                onApplyNow = { viewModel.applyOverridesToActiveTab(showToast = true) },
                onBack = { viewModel.openScreen(AppScreen.BROWSER) },
            )
        }

        AppScreen.API_TESTER -> {
            ApiWorkbenchScreen(
                request = apiRequestState,
                response = apiResponseState,
                currentPageUrl = activeTab.url,
                onUpdateRequest = viewModel::updateApiRequest,
                onSendRequest = viewModel::sendApiRequest,
                onCopy = { label, text ->
                    ExportUtils.copyToClipboard(context, label, text)
                    viewModel.emitToast("Copied $label")
                },
                onExportResponse = { fileName, body ->
                    val ok = ExportUtils.shareExportFile(
                        context = context,
                        title = fileName.substringBeforeLast('.'),
                        extension = "txt",
                        mimeType = "text/plain",
                        content = body,
                    )
                    if (!ok) ExportUtils.shareText(context, fileName, body)
                },
                onBack = { viewModel.openScreen(AppScreen.BROWSER) },
            )
        }

        AppScreen.CONSOLE -> {
            val initialCookies = remember(activeTab.id, activeTab.url) {
                viewModel.getCookiesForActiveTab()
            }
            ConsoleScreen(
                tab = activeTab,
                logs = consoleLogs[activeTab.id].orEmpty(),
                cookieHeader = initialCookies,
                onRunJs = viewModel::runJsInActiveTab,
                onRunCode = viewModel::runCodeSnippetInActiveTab,
                onOpenCodebase = viewModel::openCodebase,
                onClearLogs = viewModel::clearConsoleForActiveTab,
                onCopyLogs = { text ->
                    ExportUtils.copyToClipboard(context, "Blood Console Logs", text)
                    viewModel.emitToast("Copied console logs")
                },
                onRefreshCookies = viewModel::getCookiesForActiveTab,
                onClearCookies = viewModel::clearCookiesForActiveTab,
                onCopyCookies = { text ->
                    ExportUtils.copyToClipboard(context, "Site Cookies", text)
                    viewModel.emitToast("Copied cookies")
                },
                onBack = { viewModel.openScreen(AppScreen.BROWSER) },
            )
        }

        AppScreen.DOWNLOADS -> {
            DownloadsScreen(
                downloads = downloads,
                onRefresh = { viewModel.refreshDownloadStatuses(context) },
                onOpen = { viewModel.openDownloadedFile(context, it) },
                onDelete = viewModel::deleteDownload,
                onClearAll = viewModel::clearDownloads,
                onBack = { viewModel.openScreen(AppScreen.BROWSER) },
            )
        }

        AppScreen.FILE_VIEWER -> {
            FileViewerScreen(
                file = openedFile,
                onBack = { viewModel.openScreen(AppScreen.BROWSER) },
                onRenderHtmlInBrowser = { html ->
                    viewModel.renderHtmlContent(html, openedFile?.displayName ?: "local.html")
                },
                onToast = viewModel::emitToast,
            )
        }

        AppScreen.SETTINGS -> {
            SettingsScreen(
                settings = settings,
                onSearchEngineChange = viewModel::setSearchEngine,
                onThemeModeChange = viewModel::setThemeMode,
                onShieldChange = viewModel::setTrackerShield,
                onJsChange = viewModel::setJavaScript,
                onForceDarkChange = viewModel::setForceDarkWebPages,
                onDesktopDefaultChange = viewModel::setDefaultDesktopMode,
                onBlock3pCookiesChange = viewModel::setBlockThirdPartyCookies,
                onClearCache = viewModel::clearCacheAndCookies,
                onClearHistory = {
                    viewModel.clearHistory()
                    viewModel.emitToast("Browsing history cleared")
                },
                onOpenRepo = { viewModel.navigate("https://github.com/context-dot-dev/blood-browser") },
                onBack = { viewModel.openScreen(AppScreen.BROWSER) },
            )
        }

        AppScreen.BROWSER -> {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    Column {
                        BrowserTopBar(
                            tab = activeTab,
                            shieldEnabled = settings.trackerShieldEnabled,
                            onSubmit = { viewModel.submitOmnibox(it, context) },
                            onReloadOrStop = viewModel::reloadOrStop,
                            onSelectMode = viewModel::switchOutputMode,
                            onOpenNetwork = { viewModel.openScreen(AppScreen.AD_BLOCKER) },
                            onOpenMenu = { menuOpen = true },
                        )
                        AnimatedVisibility(visible = findVisible && !activeTab.isHome) {
                            FindInPageBar(
                                query = findQuery,
                                onQueryChange = viewModel::updateFindQuery,
                                onPrev = { viewModel.findNext(false) },
                                onNext = { viewModel.findNext(true) },
                                onClose = viewModel::toggleFindInPage,
                            )
                        }
                    }
                },
                bottomBar = {
                    BrowserBottomBar(
                        canGoBack = activeTab.canGoBack || !activeTab.isHome || activeTab.outputMode != OutputMode.WEB,
                        canGoForward = activeTab.canGoForward,
                        tabCount = tabs.size,
                        isIncognito = activeTab.isIncognito,
                        onBack = { viewModel.goBack() },
                        onForward = viewModel::goForward,
                        onHome = viewModel::goHome,
                        onOpenTabs = { viewModel.openScreen(AppScreen.TABS) },
                        onOpenNetwork = { viewModel.openScreen(AppScreen.NETWORK) },
                    )
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (activeTab.isHome && splitTab == null) {
                        HomeScreen(
                            isIncognito = activeTab.isIncognito,
                            settings = settings,
                            recentHistory = recentHistory,
                            bookmarkCount = bookmarks.size,
                            extractCount = savedExtracts.size,
                            downloadCount = downloads.size,
                            onOpenUrl = { viewModel.navigate(it) },
                            onRunCommand = { viewModel.submitOmnibox(it, context) },
                            onOpenScreen = viewModel::openScreen,
                            onPickAnyFile = { viewModel.requestPicker(BrowserViewModel.PickerRequest.ANY_FILE) },
                            onPickVideo = { viewModel.requestPicker(BrowserViewModel.PickerRequest.VIDEO) },
                            onPickPhoto = { viewModel.requestPicker(BrowserViewModel.PickerRequest.PHOTO) },
                        )
                    } else {
                        // Keep live WebView mounted underneath extractor overlays so switching modes is instant!
                        if (splitTab != null) {
                            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                val sideBySide = maxWidth >= 600.dp
                                val primaryPane: @Composable (Modifier) -> Unit = { paneMod ->
                                    Box(modifier = paneMod) {
                                        if (activeTab.isHome) {
                                            HomeScreen(
                                                isIncognito = activeTab.isIncognito,
                                                settings = settings,
                                                recentHistory = recentHistory,
                                                bookmarkCount = bookmarks.size,
                                                extractCount = savedExtracts.size,
                                                downloadCount = downloads.size,
                                                onOpenUrl = { viewModel.navigate(it) },
                                                onRunCommand = { viewModel.submitOmnibox(it, context) },
                                                onOpenScreen = viewModel::openScreen,
                                                onPickAnyFile = { viewModel.requestPicker(BrowserViewModel.PickerRequest.ANY_FILE) },
                                                onPickVideo = { viewModel.requestPicker(BrowserViewModel.PickerRequest.VIDEO) },
                                                onPickPhoto = { viewModel.requestPicker(BrowserViewModel.PickerRequest.PHOTO) },
                                            )
                                        } else {
                                            key(activeTab.id) {
                                                AndroidView(
                                                    factory = { ctx ->
                                                        FrameLayout(ctx).apply {
                                                            layoutParams = ViewGroup.LayoutParams(
                                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                                            )
                                                            val wv = viewModel.getOrCreateWebView(ctx, activeTab)
                                                            (wv.parent as? ViewGroup)?.removeView(wv)
                                                            addView(wv)
                                                        }
                                                    },
                                                    update = { container ->
                                                        val wv = viewModel.getOrCreateWebView(container.context, activeTab)
                                                        if (wv.parent !== container) {
                                                            (wv.parent as? ViewGroup)?.removeView(wv)
                                                            container.removeAllViews()
                                                            container.addView(wv)
                                                        }
                                                    },
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            }
                                        }
                                    }
                                }
                                val secondaryPane: @Composable (Modifier) -> Unit = { paneMod ->
                                    Column(modifier = paneMod) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            tonalElevation = 1.dp,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 12.dp, end = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = if (splitTab.isHome) "SPLIT • Home" else "SPLIT • ${splitTab.displayHost}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                IconButton(
                                                    onClick = viewModel::swapSplitTabs,
                                                    modifier = Modifier.testTag("split_swap_button"),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.SwapHoriz,
                                                        contentDescription = "Swap split tabs",
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        viewModel.selectTab(splitTab.id)
                                                        viewModel.closeSplitView()
                                                    },
                                                    modifier = Modifier.testTag("split_focus_button"),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.OpenInFull,
                                                        contentDescription = "Focus secondary tab",
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                                IconButton(
                                                    onClick = viewModel::closeSplitView,
                                                    modifier = Modifier.testTag("split_close_button"),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Close,
                                                        contentDescription = "Close split view",
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                            if (splitTab.isHome) {
                                                HomeScreen(
                                                    isIncognito = splitTab.isIncognito,
                                                    settings = settings,
                                                    recentHistory = recentHistory,
                                                    bookmarkCount = bookmarks.size,
                                                    extractCount = savedExtracts.size,
                                                    downloadCount = downloads.size,
                                                    onOpenUrl = { url ->
                                                        viewModel.selectTab(splitTab.id)
                                                        viewModel.navigate(url)
                                                    },
                                                    onRunCommand = { cmd -> viewModel.submitOmnibox(cmd, context) },
                                                    onOpenScreen = viewModel::openScreen,
                                                    onPickAnyFile = { viewModel.requestPicker(BrowserViewModel.PickerRequest.ANY_FILE) },
                                                    onPickVideo = { viewModel.requestPicker(BrowserViewModel.PickerRequest.VIDEO) },
                                                    onPickPhoto = { viewModel.requestPicker(BrowserViewModel.PickerRequest.PHOTO) },
                                                )
                                            } else {
                                                key(splitTab.id) {
                                                    AndroidView(
                                                        factory = { ctx ->
                                                            FrameLayout(ctx).apply {
                                                                layoutParams = ViewGroup.LayoutParams(
                                                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                                                )
                                                                val wv = viewModel.getOrCreateWebView(ctx, splitTab)
                                                                (wv.parent as? ViewGroup)?.removeView(wv)
                                                                addView(wv)
                                                            }
                                                        },
                                                        update = { container ->
                                                            val wv = viewModel.getOrCreateWebView(container.context, splitTab)
                                                            if (wv.parent !== container) {
                                                                (wv.parent as? ViewGroup)?.removeView(wv)
                                                                container.removeAllViews()
                                                                container.addView(wv)
                                                            }
                                                        },
                                                        modifier = Modifier.fillMaxSize(),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (sideBySide) {
                                    Row(modifier = Modifier.fillMaxSize()) {
                                        primaryPane(Modifier.weight(1f).fillMaxHeight())
                                        VerticalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                        secondaryPane(Modifier.weight(1f).fillMaxHeight())
                                    }
                                } else {
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        primaryPane(Modifier.weight(1f).fillMaxWidth())
                                        HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                        secondaryPane(Modifier.weight(1f).fillMaxWidth())
                                    }
                                }
                            }
                        } else {
                            val vpWidthDp = devViewportPreset.widthDp
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (vpWidthDp != null || devGridEnabled || devA11yEnabled) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        tonalElevation = 2.dp,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState())
                                                .padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                text = if (vpWidthDp != null) "DEV • ${vpWidthDp}px" else "DEV OVERLAY",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            IconButton(
                                                onClick = viewModel::cycleDevViewportPreset,
                                                modifier = Modifier.testTag("dev_hud_cycle_vp"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.SwapHoriz,
                                                    contentDescription = "Cycle viewport width",
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = viewModel::toggleDevGrid,
                                                modifier = Modifier.testTag("dev_hud_toggle_grid"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.GridOn,
                                                    contentDescription = "Toggle layout grid",
                                                    tint = if (devGridEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = viewModel::toggleDevA11y,
                                                modifier = Modifier.testTag("dev_hud_toggle_a11y"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.AccessibilityNew,
                                                    contentDescription = "Toggle accessibility overlay",
                                                    tint = if (devA11yEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = viewModel::openDevVitals,
                                                modifier = Modifier.testTag("dev_hud_open_vitals"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Speed,
                                                    contentDescription = "Open Web Vitals",
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    if (vpWidthDp != null) viewModel.setDevViewportPreset(DevViewportPreset.FULL)
                                                    if (devGridEnabled) viewModel.toggleDevGrid()
                                                    if (devA11yEnabled) viewModel.toggleDevA11y()
                                                },
                                                modifier = Modifier.testTag("dev_hud_close"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Close,
                                                    contentDescription = "Close dev overlays",
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                                val outerVpMod = if (vpWidthDp != null) {
                                    Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                        .horizontalScroll(rememberScrollState())
                                } else {
                                    Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                }
                                Box(
                                    modifier = outerVpMod,
                                    contentAlignment = Alignment.TopCenter,
                                ) {
                                    val wvHostMod = if (vpWidthDp != null) {
                                        Modifier
                                            .fillMaxHeight()
                                            .width(vpWidthDp.dp)
                                    } else {
                                        Modifier.fillMaxSize()
                                    }
                                    Box(modifier = wvHostMod) {
                                        key(activeTab.id) {
                                            AndroidView(
                                                factory = { ctx ->
                                                    FrameLayout(ctx).apply {
                                                        layoutParams = ViewGroup.LayoutParams(
                                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                                        )
                                                        val wv = viewModel.getOrCreateWebView(ctx, activeTab)
                                                        (wv.parent as? ViewGroup)?.removeView(wv)
                                                        addView(wv)
                                                    }
                                                },
                                                update = { container ->
                                                    val wv = viewModel.getOrCreateWebView(container.context, activeTab)
                                                    if (wv.parent !== container) {
                                                        (wv.parent as? ViewGroup)?.removeView(wv)
                                                        container.removeAllViews()
                                                        container.addView(wv)
                                                    }
                                                },
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (activeTab.errorMessage != null && activeTab.outputMode == OutputMode.WEB) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.background)
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CloudOff,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(36.dp),
                                        )
                                        Text(
                                            text = "Page could not load",
                                            style = MaterialTheme.typography.titleLarge,
                                        )
                                        Text(
                                            text = activeTab.errorMessage,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Button(onClick = viewModel::reloadOrStop) {
                                            Text("Retry")
                                        }
                                    }
                                }
                            }
                        }

                        if (activeTab.outputMode != OutputMode.WEB) {
                            ExtractorViewer(
                                mode = activeTab.outputMode,
                                content = activeTab.extractedContent[activeTab.outputMode],
                                isExtracting = activeTab.isExtracting,
                                telemetry = activeTab.telemetry,
                                isSpeaking = isSpeaking,
                                onToggleSpeak = { viewModel.toggleSpeakPage(context) },
                                onRefresh = viewModel::refreshExtraction,
                                onCopy = { text ->
                                    ExportUtils.copyToClipboard(
                                        context,
                                        "Blood ${activeTab.outputMode.label}",
                                        text,
                                    )
                                    viewModel.emitToast("Copied ${activeTab.outputMode.label} to clipboard")
                                },
                                onSave = viewModel::saveCurrentExtract,
                                onShare = { text ->
                                    val ok = ExportUtils.shareExportFile(
                                        context = context,
                                        title = activeTab.title,
                                        extension = activeTab.outputMode.extension,
                                        mimeType = activeTab.outputMode.mimeType,
                                        content = text,
                                    )
                                    if (!ok) {
                                        ExportUtils.shareText(context, activeTab.title, text)
                                    }
                                },
                            )
                        }

                        if (isEditMode && activeTab.outputMode == OutputMode.WEB) {
                            EditModeFloatingBar(
                                isDesignMode = isDesignMode,
                                cssAutoSaveMode = cssAutoSaveMode,
                                onCycleCssAutoSaveMode = {
                                    val modes = com.example.model.CssAutoSaveMode.entries
                                    val next = modes[(modes.indexOf(cssAutoSaveMode) + 1) % modes.size]
                                    viewModel.setCssAutoSaveMode(next)
                                },
                                onOpenOverrides = viewModel::openSiteOverridesScreen,
                                onToggleDesignMode = viewModel::toggleDesignMode,
                                onOpenCodebase = viewModel::openCodebase,
                                onOpenReverseEngineer = viewModel::openReverseEngineer,
                                onOpenDbEditor = viewModel::openDbEditor,
                                onUndo = viewModel::undoPageEdit,
                                onReset = viewModel::resetPageEdits,
                                onDone = viewModel::exitEditMode,
                                modifier = Modifier.align(Alignment.BottomCenter),
                            )
                        }
                    }
                }
            }
        }
    }

    if (menuOpen) {
        BrowserMenuSheet(
            tab = activeTab,
            isBookmarked = isBookmarked,
            isSpeaking = isSpeaking,
            isEditMode = isEditMode,
            settings = settings,
            onDismiss = { menuOpen = false },
            onToggleBookmark = viewModel::toggleBookmarkForActiveTab,
            onShare = {
                if (!activeTab.isHome) {
                    ExportUtils.shareText(context, activeTab.title, activeTab.url)
                }
            },
            onFindInPage = viewModel::toggleFindInPage,
            onScreenshot = { viewModel.captureActiveTabScreenshot(context) },
            onFullPageScreenshot = { viewModel.captureFullPageScreenshot(context) },
            onExportPdf = { viewModel.exportActiveTabPdf(context) },
            onToggleSpeak = { viewModel.toggleSpeakPage(context) },
            onToggleEditMode = viewModel::toggleEditMode,
            onOpenCodebase = viewModel::openCodebase,
            onOpenReverseEngineer = viewModel::openReverseEngineer,
            onOpenSiteScanner = viewModel::openSiteScanner,
            onTranslate = viewModel::translateActiveTab,
            onOpenWayback = viewModel::openWaybackForActiveTab,
            onScrollTop = { viewModel.scrollActiveTab(toTop = true) },
            onScrollBottom = { viewModel.scrollActiveTab(toTop = false) },
            onZoomChange = viewModel::setTextZoomPercent,
            onToggleDesktop = viewModel::toggleDesktopMode,
            onToggleShield = viewModel::setTrackerShield,
            onToggleJs = viewModel::setJavaScript,
            onToggleForceDark = viewModel::setForceDarkWebPages,
            onNewIncognitoTab = { viewModel.createTab(isIncognito = true) },
            onOpenFile = { viewModel.requestPicker(BrowserViewModel.PickerRequest.ANY_FILE) },
            onOpenScreen = viewModel::openScreen,
            isSplitView = splitTab != null,
            onToggleSplitView = viewModel::toggleSplitView,
            onOpenPageTools = viewModel::openPageTools,
        )
    }

    if (pageToolsVisible) {
        PageToolsSheet(
            tab = activeTab,
            isSplitView = splitTab != null,
            isMuted = isPageMuted,
            pageFilter = pageFilter,
            autoScrollSpeed = autoScrollSpeed,
            userAgentPreset = userAgentPreset,
            onToggleSplitView = viewModel::toggleSplitView,
            onToggleMute = viewModel::toggleMuteMedia,
            onCopyCleanUrl = { viewModel.copyCleanActiveUrl(context) },
            onSaveOfflineHtml = { viewModel.saveActivePageOfflineHtml(context) },
            onSelectFilter = viewModel::setPageFilter,
            onSelectAutoScroll = viewModel::setAutoScrollSpeed,
            onSelectUserAgent = viewModel::setUserAgentPreset,
            onDismiss = viewModel::dismissPageTools,
            devGridEnabled = devGridEnabled,
            devA11yEnabled = devA11yEnabled,
            devViewportPreset = devViewportPreset,
            onToggleDevGrid = viewModel::toggleDevGrid,
            onToggleDevA11y = viewModel::toggleDevA11y,
            onOpenDevVitals = viewModel::openDevVitals,
            onCopyCurl = { viewModel.copyActivePageCurl(context) },
            onSelectViewport = viewModel::setDevViewportPreset,
        )
    }

    val vitals = devVitalsReport
    if (vitals != null) {
        DevPerformanceSheet(
            report = vitals,
            devGridEnabled = devGridEnabled,
            devA11yEnabled = devA11yEnabled,
            onToggleGrid = viewModel::toggleDevGrid,
            onToggleA11y = viewModel::toggleDevA11y,
            onRefresh = viewModel::refreshDevVitals,
            onCopyReport = { reportText ->
                ExportUtils.copyToClipboard(context, "Web Vitals Audit", reportText)
                viewModel.emitToast("Copied performance & A11y audit")
            },
            onDismiss = viewModel::dismissDevVitals,
        )
    }

    val editingElement = selectedElement
    if (editingElement != null) {
        ElementEditorSheet(
            element = editingElement,
            cssAutoSaveMode = cssAutoSaveMode,
            onSelectCssAutoSaveMode = viewModel::setCssAutoSaveMode,
            onOpenOverrides = viewModel::openSiteOverridesScreen,
            onCopySavedRuleCss = {
                val cssBlock = viewModel.getSavedCssBlockForElement(editingElement.selector)
                if (cssBlock.isNotBlank()) {
                    ExportUtils.copyToClipboard(context, "Saved CSS Rule", cssBlock)
                    viewModel.emitToast("Copied saved CSS rule")
                } else {
                    viewModel.emitToast("No saved CSS edits for this element yet")
                }
            },
            onClearSavedRuleCss = viewModel::clearSavedCssForSelectedElement,
            onApplyText = viewModel::applyElementText,
            onApplyInputValue = viewModel::applyElementInputValue,
            onApplyHtml = viewModel::applyElementHtml,
            onApplyAttr = viewModel::applyElementAttr,
            onRemoveAttr = viewModel::removeElementAttr,
            onUnlockElement = viewModel::unlockSelectedElement,
            onInsertHtml = viewModel::insertAdjacentHtml,
            onMoveElement = viewModel::moveSelectedElement,
            onApplyStyle = viewModel::applyElementStyle,
            onApplyCssProperty = viewModel::applyCssProperty,
            onHideElement = viewModel::hideSelectedElement,
            onDeleteElement = viewModel::deleteSelectedElement,
            onSelectParent = viewModel::selectParentElement,
            onDuplicateElement = viewModel::duplicateSelectedElement,
            onCopyText = { label, text ->
                ExportUtils.copyToClipboard(context, label, text)
                viewModel.emitToast("Copied $label")
            },
            onOpenCodebase = viewModel::openCodebase,
            onOpenReverseEngineer = viewModel::openReverseEngineer,
            onOpenDbEditor = viewModel::openDbEditor,
            onUndo = viewModel::undoPageEdit,
            onDismiss = viewModel::dismissSelectedElement,
        )
    }

    val exploringStore = idbStoreState
    if (exploringStore != null) {
        IndexedDbStoreExplorerSheet(
            state = exploringStore,
            onRefresh = { viewModel.exploreIndexedDbStore(exploringStore.dbName, exploringStore.storeName) },
            onPutRecord = { payload, explicitKey ->
                viewModel.putIndexedDbRecord(exploringStore.dbName, exploringStore.storeName, payload, explicitKey)
            },
            onDeleteRecord = { keyJson ->
                viewModel.deleteIndexedDbRecord(exploringStore.dbName, exploringStore.storeName, keyJson)
            },
            onClearStore = {
                viewModel.clearIndexedDbStore(exploringStore.dbName, exploringStore.storeName)
            },
            onCopy = { label, text ->
                ExportUtils.copyToClipboard(context, label, text)
                viewModel.emitToast("Copied $label")
            },
            onDismiss = viewModel::dismissIdbStoreExplorer,
        )
    }

    val previewingJs = jsPreviewState
    if (previewingJs != null) {
        JsSourceViewerSheet(
            state = previewingJs,
            onCopy = { label, text ->
                ExportUtils.copyToClipboard(context, label, text)
                viewModel.emitToast("Copied $label")
            },
            onExportJs = { fileName, content ->
                val cleanTitle = fileName.removeSuffix(".js").ifBlank { "script" }
                val ok = ExportUtils.shareExportFile(
                    context = context,
                    title = cleanTitle,
                    extension = "js",
                    mimeType = "application/javascript",
                    content = content,
                )
                if (!ok) ExportUtils.shareText(context, fileName, content)
            },
            onDismiss = viewModel::dismissJsPreview,
        )
    }

    val previewingApi = apiPreviewState
    if (previewingApi != null) {
        ApiDataPreviewSheet(
            state = previewingApi,
            onCopy = { label, text ->
                ExportUtils.copyToClipboard(context, label, text)
                viewModel.emitToast("Copied $label")
            },
            onDismiss = viewModel::dismissApiPreview,
            onOpenInApiTester = { url -> viewModel.openApiTester(url) },
        )
    }

    // Native fullscreen HTML5 video overlay with immersive system bar handling
    val fsView = fullscreenVideoView
    if (fsView != null) {
        val view = androidx.compose.ui.platform.LocalView.current
        androidx.compose.runtime.DisposableEffect(Unit) {
            val window = (view.context as? android.app.Activity)?.window
            val controller = window?.let { androidx.core.view.WindowCompat.getInsetsController(it, view) }
            controller?.systemBarsBehavior =
                androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            onDispose {
                controller?.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(androidx.compose.ui.graphics.Color.Black),
        ) {
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        (fsView.parent as? ViewGroup)?.removeView(fsView)
                        addView(fsView)
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
