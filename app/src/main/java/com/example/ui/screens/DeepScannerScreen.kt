package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.files.FileInspector
import com.example.model.BrowserTab
import com.example.model.DownloadLinkItem
import com.example.model.LinkCheckItem
import com.example.model.MediaCheckItem
import com.example.model.SiteScanReport
import com.example.model.SourceIssueItem
import com.example.model.UrlCheckResult
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeepScannerScreen(
    tab: BrowserTab,
    report: SiteScanReport?,
    isScanning: Boolean,
    urlChecks: Map<String, UrlCheckResult>,
    onRescan: () -> Unit,
    onCheckUrl: (String) -> Unit,
    onDownloadUrl: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onCopy: (label: String, text: String) -> Unit,
    onExportHtml: (SiteScanReport) -> Unit,
    onPickAnyFile: () -> Unit,
    onPickPhoto: () -> Unit,
    onPickVideo: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var selectedTab by remember(tab.isHome) { mutableIntStateOf(if (tab.isHome) 4 else 0) }
    val tabTitles = listOf("Downloads", "Media", "Links", "Source", "File / APK")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("scanner_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "All-in-One Checker",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                        Text(
                            text = if (tab.isHome) "Local File & APK Inspector" else tab.displayHost,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                actions = {
                    if (!tab.isHome) {
                        IconButton(
                            onClick = onRescan,
                            enabled = !isScanning,
                            modifier = Modifier.testTag("scanner_rescan_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Re-scan page",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                edgePadding = 8.dp,
            ) {
                tabTitles.forEachIndexed { index, title ->
                    val badge = if (report != null) {
                        when (index) {
                            0 -> " (${report.downloadItems.size})"
                            1 -> " (${report.mediaItems.size})"
                            2 -> " (${report.linkItems.size})"
                            3 -> if (report.sourceIssues.isNotEmpty()) " (${report.sourceIssues.size})" else ""
                            else -> ""
                        }
                    } else ""
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        modifier = Modifier.testTag("scanner_tab_$index"),
                        text = { Text(text = "$title$badge", maxLines = 1) },
                    )
                }
            }

            if (selectedTab == 4) {
                LocalFileCheckerTab(
                    onPickAnyFile = onPickAnyFile,
                    onPickPhoto = onPickPhoto,
                    onPickVideo = onPickVideo,
                )
            } else if (tab.isHome) {
                ScannerEmptyBox(
                    title = "Open a webpage to scan",
                    subtitle = "Navigate to any site to check its download buttons, APKs, photos, videos, links, and HTML source code — or switch to File / APK to inspect a file on your device.",
                    actionLabel = "Inspect Local File / APK",
                    onAction = { selectedTab = 4 },
                )
            } else if (isScanning) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Scanning downloads, media, links & source…",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else if (report == null) {
                ScannerEmptyBox(
                    title = "Ready to scan this page",
                    subtitle = "Check every download button, APK link, photo, video, hyperlink, and source code risk on this website.",
                    actionLabel = "Run Deep Scan",
                    onAction = onRescan,
                )
            } else {
                when (selectedTab) {
                    0 -> DownloadsCheckerTab(
                        items = report.downloadItems,
                        urlChecks = urlChecks,
                        onCheckUrl = onCheckUrl,
                        onDownloadUrl = onDownloadUrl,
                        onCopy = onCopy,
                    )
                    1 -> MediaCheckerTab(
                        items = report.mediaItems,
                        urlChecks = urlChecks,
                        onCheckUrl = onCheckUrl,
                        onOpenUrl = onOpenUrl,
                        onDownloadUrl = onDownloadUrl,
                        onCopy = onCopy,
                    )
                    2 -> LinksCheckerTab(
                        items = report.linkItems,
                        urlChecks = urlChecks,
                        onCheckUrl = onCheckUrl,
                        onOpenUrl = onOpenUrl,
                        onCopy = onCopy,
                    )
                    3 -> SourceCheckerTab(
                        report = report,
                        onCopy = onCopy,
                        onExportHtml = { onExportHtml(report) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadsCheckerTab(
    items: List<DownloadLinkItem>,
    urlChecks: Map<String, UrlCheckResult>,
    onCheckUrl: (String) -> Unit,
    onDownloadUrl: (String) -> Unit,
    onCopy: (String, String) -> Unit,
) {
    if (items.isEmpty()) {
        ScannerEmptyBox(
            title = "No download buttons detected",
            subtitle = "No download links, APKs, archives, PDFs, or buttons matching download keywords were found on this page.",
            actionLabel = null,
            onAction = {},
        )
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(items) { item ->
            val check = urlChecks[item.url]
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    when {
                        item.isInsecure -> MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                        item.kind == "APK" -> MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        else -> MaterialTheme.colorScheme.outlineVariant
                    },
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (item.kind == "APK") Icons.Outlined.Android else Icons.Outlined.Download,
                            contentDescription = null,
                            tint = if (item.isInsecure) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = buildString {
                                    append(item.kind)
                                    if (item.extension.isNotBlank()) append(" • .${item.extension}")
                                    if (item.isButton) append(" • BUTTON")
                                    if (item.isInsecure) append(" • HTTP UNENCRYPTED")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.isInsecure) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    if (item.url.isNotBlank()) {
                        Text(
                            text = item.url,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        UrlCheckStatusBadge(check)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = { onCheckUrl(item.url) },
                                enabled = check?.isChecking != true,
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Text(if (check?.isChecking == true) "Checking…" else "Check")
                            }
                            Button(
                                onClick = { onDownloadUrl(item.url) },
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Text("Download")
                            }
                            IconButton(onClick = { onCopy("Download URL", item.url) }) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy URL")
                            }
                        }
                    } else {
                        Text(
                            text = "Triggered by JavaScript click handler (no direct href exposed).",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaCheckerTab(
    items: List<MediaCheckItem>,
    urlChecks: Map<String, UrlCheckResult>,
    onCheckUrl: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onDownloadUrl: (String) -> Unit,
    onCopy: (String, String) -> Unit,
) {
    if (items.isEmpty()) {
        ScannerEmptyBox(
            title = "No media detected",
            subtitle = "No photos, videos, or audio elements were found on this page.",
            actionLabel = null,
            onAction = {},
        )
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(items) { item ->
            val check = urlChecks[item.url]
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    if (item.isBroken) MaterialTheme.colorScheme.error.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = when (item.mediaType) {
                                "VIDEO" -> Icons.Outlined.Movie
                                "AUDIO" -> Icons.Outlined.Audiotrack
                                else -> Icons.Outlined.Image
                            },
                            contentDescription = null,
                            tint = if (item.isBroken) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.alt.ifBlank { item.url.substringAfterLast('/').substringBefore('?').ifBlank { item.mediaType } },
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = buildString {
                                    append(item.mediaType)
                                    if (item.dimensions.isNotBlank()) append(" • ${item.dimensions}")
                                    if (item.isBroken) append(" • BROKEN")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.isBroken) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Text(
                        text = item.url,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    UrlCheckStatusBadge(check)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalButton(
                            onClick = { onCheckUrl(item.url) },
                            enabled = check?.isChecking != true && item.url.startsWith("http"),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) { Text("Check") }
                        OutlinedButton(
                            onClick = { onOpenUrl(item.url) },
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) { Text("Open") }
                        IconButton(onClick = { onDownloadUrl(item.url) }) {
                            Icon(Icons.Outlined.Download, contentDescription = "Download media")
                        }
                        IconButton(onClick = { onCopy("Media URL", item.url) }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy URL")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LinksCheckerTab(
    items: List<LinkCheckItem>,
    urlChecks: Map<String, UrlCheckResult>,
    onCheckUrl: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onCopy: (String, String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableIntStateOf(0) } // 0=All,1=External,2=Internal,3=HTTP
    val filtered by remember(items, query, filter) {
        derivedStateOf {
            val q = query.trim().lowercase()
            items.filter { l ->
                val okFilter = when (filter) {
                    1 -> l.isExternal
                    2 -> !l.isExternal
                    3 -> l.isInsecure
                    else -> true
                }
                val okQuery = q.isEmpty() || l.text.lowercase().contains(q) || l.url.lowercase().contains(q)
                okFilter && okQuery
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear filter")
                        }
                    }
                },
                placeholder = { Text("Search links…") },
                modifier = Modifier.fillMaxWidth(),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ScannerFilterChip("All", filter == 0) { filter = 0 }
                ScannerFilterChip("External", filter == 1) { filter = 1 }
                ScannerFilterChip("Internal", filter == 2) { filter = 2 }
                ScannerFilterChip("HTTP", filter == 3) { filter = 3 }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filtered) { item ->
                val check = urlChecks[item.url]
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (item.isInsecure) MaterialTheme.colorScheme.error.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Link,
                                contentDescription = null,
                                tint = if (item.isExternal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = item.text.ifBlank { item.url },
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Text(
                            text = item.url,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        UrlCheckStatusBadge(check)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = { onCheckUrl(item.url) },
                                enabled = check?.isChecking != true && item.url.startsWith("http"),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) { Text("Check") }
                            OutlinedButton(
                                onClick = { onOpenUrl(item.url) },
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) { Text("Open") }
                            IconButton(onClick = { onCopy("Link", item.url) }) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy link")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SourceCheckerTab(
    report: SiteScanReport,
    onCopy: (String, String) -> Unit,
    onExportHtml: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val displaySource by remember(report.htmlSource, query) {
        derivedStateOf {
            val q = query.trim()
            if (q.isEmpty()) {
                report.htmlSource
            } else {
                report.htmlSource.lines()
                    .mapIndexedNotNull { idx, line ->
                        if (line.contains(q, ignoreCase = true)) "${idx + 1}: $line" else null
                    }
                    .joinToString("\n")
                    .ifBlank { "<!-- No lines matching \"$q\" -->" }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (report.sourceIssues.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                report.sourceIssues.take(4).forEach { issue ->
                    SourceIssueRow(issue)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(
                onClick = { onCopy("Page HTML Source", report.htmlSource) },
                modifier = Modifier.weight(1f).height(48.dp),
            ) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy HTML")
            }
            OutlinedButton(
                onClick = onExportHtml,
                modifier = Modifier.weight(1f).height(48.dp),
            ) {
                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Export .html")
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                    }
                }
            },
            placeholder = { Text("Search inside HTML source (${FileInspector.formatFileSize(report.rawHtmlLength.toLong())})…") },
            modifier = Modifier.fillMaxWidth(),
        )
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            SelectionContainer {
                Text(
                    text = displaySource.ifBlank { "<!-- empty source -->" },
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                )
            }
        }
    }
}

@Composable
private fun SourceIssueRow(issue: SourceIssueItem) {
    val isHigh = issue.severity == "HIGH"
    val isWarn = issue.severity == "WARN"
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = when {
            isHigh -> MaterialTheme.colorScheme.errorContainer
            isWarn -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = if (isHigh || isWarn) Icons.Outlined.WarningAmber else Icons.Outlined.Security,
                contentDescription = null,
                tint = when {
                    isHigh -> MaterialTheme.colorScheme.onErrorContainer
                    isWarn -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.primary
                },
                modifier = Modifier.size(16.dp),
            )
            Column {
                Text(
                    text = issue.title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = issue.detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun LocalFileCheckerTab(
    onPickAnyFile: () -> Unit,
    onPickPhoto: () -> Unit,
    onPickVideo: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp),
                    )
                    Column {
                        Text(
                            text = "Universal File & APK Checker",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Text(
                            text = "Checks magic bytes, mismatch warnings, MD5 / SHA-1 / SHA-256, APK permissions & archive contents.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Button(
                    onClick = onPickAnyFile,
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("scanner_pick_any_file"),
                ) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pick APK, ZIP, PDF, Code or Any File")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = onPickPhoto,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Check Photo")
                    }
                    FilledTonalButton(
                        onClick = onPickVideo,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Outlined.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Check Video")
                    }
                }
            }
        }
    }
}

@Composable
private fun UrlCheckStatusBadge(check: UrlCheckResult?) {
    if (check == null || check.isChecking) return
    val isOk = check.statusCode in 200..299
    val text = if (check.error != null) {
        "Check failed: ${check.error}"
    } else {
        buildString {
            append("HTTP ${check.statusCode}")
            if (check.contentType.isNotBlank()) append(" • ${check.contentType.substringBefore(';')}")
            if (check.contentLength > 0) append(" • ${FileInspector.formatFileSize(check.contentLength)}")
        }
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (isOk) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = if (isOk) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun ScannerFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.heightIn(min = 48.dp).clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ScannerEmptyBox(
    title: String,
    subtitle: String,
    actionLabel: String?,
    onAction: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                if (actionLabel != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(onClick = onAction, modifier = Modifier.height(48.dp)) {
                        Text(actionLabel)
                    }
                }
            }
        }
    }
}
