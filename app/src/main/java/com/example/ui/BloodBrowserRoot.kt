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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.browser.BrowserViewModel
import com.example.browser.ExportUtils
import com.example.model.AppScreen
import com.example.model.OutputMode
import com.example.ui.components.BrowserBottomBar
import com.example.ui.components.BrowserMenuSheet
import com.example.ui.components.BrowserTopBar
import com.example.ui.components.FindInPageBar
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.ExtractorViewer
import com.example.ui.screens.ExtractsScreen
import com.example.ui.screens.FileViewerScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NetworkInspectorScreen
import com.example.ui.screens.SettingsScreen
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
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val findVisible by viewModel.findInPageVisible.collectAsStateWithLifecycle()
    val findQuery by viewModel.findQuery.collectAsStateWithLifecycle()
    val openedFile by viewModel.openedFile.collectAsStateWithLifecycle()
    val fullscreenVideoView by viewModel.fullscreenVideoView.collectAsStateWithLifecycle()

    val activeTab = tabs.find { it.id == activeTabId } ?: tabs.first()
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
            activeScreen != AppScreen.BROWSER ||
            activeTab.outputMode != OutputMode.WEB ||
            !activeTab.isHome ||
            activeTab.canGoBack,
    ) {
        if (fullscreenVideoView != null) {
            viewModel.dismissFullscreenVideo()
        } else {
            viewModel.goBack()
        }
    }

    when (activeScreen) {
        AppScreen.TABS -> {
            TabsScreen(
                tabs = tabs,
                activeTabId = activeTab.id,
                onSelectTab = viewModel::selectTab,
                onCloseTab = viewModel::closeTab,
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
                            onOpenNetwork = { viewModel.openScreen(AppScreen.NETWORK) },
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
                    if (activeTab.isHome) {
                        HomeScreen(
                            isIncognito = activeTab.isIncognito,
                            settings = settings,
                            recentHistory = recentHistory,
                            bookmarkCount = bookmarks.size,
                            extractCount = savedExtracts.size,
                            onOpenUrl = { viewModel.navigate(it) },
                            onRunCommand = { viewModel.submitOmnibox(it, context) },
                            onOpenScreen = viewModel::openScreen,
                            onPickAnyFile = { viewModel.requestPicker(BrowserViewModel.PickerRequest.ANY_FILE) },
                            onPickVideo = { viewModel.requestPicker(BrowserViewModel.PickerRequest.VIDEO) },
                            onPickPhoto = { viewModel.requestPicker(BrowserViewModel.PickerRequest.PHOTO) },
                        )
                    } else {
                        // Keep live WebView mounted underneath extractor overlays so switching modes is instant!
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
                    }
                }
            }
        }
    }

    if (menuOpen) {
        BrowserMenuSheet(
            tab = activeTab,
            isBookmarked = isBookmarked,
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
            onExportPdf = { viewModel.exportActiveTabPdf(context) },
            onToggleDesktop = viewModel::toggleDesktopMode,
            onToggleShield = viewModel::setTrackerShield,
            onToggleJs = viewModel::setJavaScript,
            onToggleForceDark = viewModel::setForceDarkWebPages,
            onNewIncognitoTab = { viewModel.createTab(isIncognito = true) },
            onOpenFile = { viewModel.requestPicker(BrowserViewModel.PickerRequest.ANY_FILE) },
            onOpenScreen = viewModel::openScreen,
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
