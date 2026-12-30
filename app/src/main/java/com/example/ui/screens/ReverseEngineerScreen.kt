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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.browser.PageExtractors
import com.example.model.BrowserTab
import com.example.model.FormInfo
import com.example.model.JsFileInfo
import com.example.model.KeyValueInfo
import com.example.model.SiteBlueprint
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReverseEngineerScreen(
    tab: BrowserTab,
    blueprint: SiteBlueprint?,
    dbQueryState: com.example.model.DbQueryState,
    isAnalyzing: Boolean,
    initialTab: Int = 0,
    onRescan: () -> Unit,
    onInspectJsFile: (JsFileInfo) -> Unit,
    onInspectEndpoint: (String) -> Unit,
    onSaveStorage: (kind: String, key: String, value: String) -> Unit,
    onDeleteStorage: (kind: String, key: String) -> Unit,
    onClearStorage: (kind: String) -> Unit,
    onCreateIndexedDbStore: (dbName: String, storeName: String, keyPath: String, autoIncrement: Boolean) -> Unit,
    onExploreIndexedDbStore: (dbName: String, storeName: String) -> Unit,
    onPutIndexedDbRecord: (dbName: String, storeName: String, jsonPayload: String) -> Unit,
    onClearIndexedDbStore: (dbName: String, storeName: String) -> Unit,
    onDeleteIndexedDb: (dbName: String) -> Unit,
    onDeleteCacheBucket: (cacheName: String) -> Unit,
    onDeleteCacheEntry: (cacheName: String, url: String) -> Unit,
    onExportStorageSnapshot: () -> Unit,
    onImportStorageSnapshot: (String) -> Unit,
    onRunDbQuery: (String) -> Unit,
    onCopy: (label: String, text: String) -> Unit,
    onExportJson: (SiteBlueprint) -> Unit,
    onExportMarkdown: (SiteBlueprint) -> Unit,
    onSaveExtract: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 5)) }
    val tabTitles = listOf("Overview", "Workflow", "Database", "JS Files", "Assets", "JSON")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("reverse_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to browser",
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Reverse Engineer",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                        Text(
                            text = if (tab.isHome) "No active webpage" else tab.displayHost,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                            ),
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
                            enabled = !isAnalyzing,
                            modifier = Modifier.testTag("reverse_rescan_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Re-scan website",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(
                            onClick = onSaveExtract,
                            enabled = blueprint != null && !isAnalyzing,
                            modifier = Modifier.testTag("reverse_save_extract_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BookmarkAdd,
                                contentDescription = "Save blueprint extract",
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
            when {
                tab.isHome -> {
                    EmptyStateCard(
                        icon = Icons.Outlined.Radar,
                        title = "Open a website to X-Ray",
                        subtitle = "Navigate to any live webpage first, then open Reverse Engineer from Edit Mode, the menu, or type 'xray'.",
                        actionLabel = "Back to Browser",
                        onAction = onBack,
                    )
                }

                isAnalyzing -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp),
                            )
                            Text(
                                text = "Dissecting DOM, stack & endpoints…",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                blueprint == null -> {
                    EmptyStateCard(
                        icon = Icons.Outlined.Radar,
                        title = "Ready to reverse engineer",
                        subtitle = "Inspect tech stack, computed colors, fonts, DOM tree depth, API endpoints, scripts, storage keys, and forms.",
                        actionLabel = "Run X-Ray Scan",
                        onAction = onRescan,
                    )
                }

                else -> {
                    PrimaryScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = MaterialTheme.colorScheme.surface,
                        edgePadding = 8.dp,
                    ) {
                        tabTitles.forEachIndexed { index, title ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                modifier = Modifier.testTag("reverse_tab_${title.lowercase().replace(' ', '_')}"),
                                text = {
                                    Text(
                                        text = title,
                                        maxLines = 1,
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                },
                            )
                        }
                    }

                    when (selectedTab) {
                        0 -> OverviewTab(blueprint = blueprint, onCopy = onCopy)
                        1 -> WorkflowTab(blueprint = blueprint, onCopy = onCopy)
                        2 -> DatabaseTab(
                            blueprint = blueprint,
                            dbQueryState = dbQueryState,
                            onCopy = onCopy,
                            onSaveStorage = onSaveStorage,
                            onDeleteStorage = onDeleteStorage,
                            onClearStorage = onClearStorage,
                            onCreateIndexedDbStore = onCreateIndexedDbStore,
                            onExploreIndexedDbStore = onExploreIndexedDbStore,
                            onPutIndexedDbRecord = onPutIndexedDbRecord,
                            onClearIndexedDbStore = onClearIndexedDbStore,
                            onDeleteIndexedDb = onDeleteIndexedDb,
                            onDeleteCacheBucket = onDeleteCacheBucket,
                            onDeleteCacheEntry = onDeleteCacheEntry,
                            onExportStorageSnapshot = onExportStorageSnapshot,
                            onImportStorageSnapshot = onImportStorageSnapshot,
                            onRunDbQuery = onRunDbQuery,
                            onInspectEndpoint = onInspectEndpoint,
                        )
                        3 -> JsFilesTab(blueprint = blueprint, onInspectJsFile = onInspectJsFile)
                        4 -> AssetsTab(
                            blueprint = blueprint,
                            onCopy = onCopy,
                            onInspectEndpoint = onInspectEndpoint,
                        )
                        5 -> JsonTab(
                            blueprint = blueprint,
                            onCopy = onCopy,
                            onExportJson = { onExportJson(blueprint) },
                            onExportMarkdown = { onExportMarkdown(blueprint) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OverviewTab(
    blueprint: SiteBlueprint,
    onCopy: (String, String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Site Identity Header Card
        item {
            SectionCard(title = "Site Identity") {
                Text(
                    text = blueprint.title.ifBlank { blueprint.url },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = blueprint.url,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { onCopy("Site URL", blueprint.url) },
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    InfoPill("Origin: ${blueprint.origin.ifBlank { "n/a" }}")
                    InfoPill("Doctype: ${blueprint.doctype.ifBlank { "none" }}")
                    InfoPill("Lang: ${blueprint.lang.ifBlank { "n/a" }}")
                    InfoPill("Charset: ${blueprint.charset.ifBlank { "UTF-8" }}")
                }
            }
        }

        // Tech Stack Fingerprints
        item {
            SectionCard(title = "Detected Tech Stack (${blueprint.techStack.size})") {
                if (blueprint.techStack.isEmpty()) {
                    Text(
                        text = "No known frameworks or third-party platforms fingerprinted (likely vanilla HTML/JS/CSS).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        blueprint.techStack.forEach { tech ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clickable { onCopy("Tech Stack", tech) },
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = tech,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // DOM & Architecture Metrics
        item {
            SectionCard(title = "DOM & Architecture") {
                val metrics = listOf(
                    "DOM Nodes" to "${blueprint.domNodes}",
                    "Max Depth" to "${blueprint.maxDepth}",
                    "HTML Size" to PageExtractors.formatBytes(blueprint.htmlBytes),
                    "Scripts (Ext / Inline)" to "${blueprint.externalScripts} / ${blueprint.inlineScripts}",
                    "Stylesheets" to "${blueprint.stylesheetsCount}",
                    "Images / SVGs" to "${blueprint.imageCount} / ${blueprint.svgCount}",
                    "Iframes / Canvas" to "${blueprint.iframeCount} / ${blueprint.canvasCount}",
                    "Shadow / Custom" to "${blueprint.shadowRootCount} / ${blueprint.customElementsCount}",
                    "Links (Total / Ext)" to "${blueprint.linkCount} / ${blueprint.externalLinkCount}",
                    "API Endpoints" to "${blueprint.apiEndpoints.size}",
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    metrics.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            pair.forEach { (label, value) ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = value,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = SpaceGroteskFamily,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Color Palette Swatches
        if (blueprint.colors.isNotEmpty()) {
            item {
                SectionCard(title = "Color Palette (tap to copy)") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        blueprint.colors.forEach { hex ->
                            val swatchColor = parseHexColor(hex)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clickable { onCopy("Color $hex", hex) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = swatchColor,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier.size(18.dp),
                                    ) {}
                                    Text(
                                        text = hex,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Fonts
        if (blueprint.fonts.isNotEmpty()) {
            item {
                SectionCard(title = "Computed Fonts") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        blueprint.fonts.forEach { font ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clickable { onCopy("Font", font) },
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                ) {
                                    Text(
                                        text = font,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Landmarks
        if (blueprint.landmarks.isNotEmpty()) {
            item {
                SectionCard(title = "Semantic Landmarks") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        blueprint.landmarks.forEach { item ->
                            InfoPill("${item.key}: ${item.value}")
                        }
                    }
                }
            }
        }

        // Heading Outline
        if (blueprint.headings.isNotEmpty()) {
            item {
                SectionCard(title = "Heading Outline (${blueprint.headings.size})") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        blueprint.headings.forEach { heading ->
                            val tag = heading.substringBefore(":", "")
                            val text = heading.substringAfter(": ", heading)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (tag == "H1") {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                ) {
                                    Text(
                                        text = tag.ifBlank { "H" },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = if (tag == "H1") {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                                Text(
                                    text = text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AssetsTab(
    blueprint: SiteBlueprint,
    onCopy: (String, String) -> Unit,
    onInspectEndpoint: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        assetSection("API & XHR Endpoints (tap to preview GET)", blueprint.apiEndpoints) { _, url -> onInspectEndpoint(url) }
        assetSection("External Scripts", blueprint.scripts, onCopy)
        assetSection("Stylesheets", blueprint.stylesheets, onCopy)
        assetSection("Font Files", blueprint.fontFiles, onCopy)
        assetSection("Media URLs", blueprint.mediaUrls, onCopy)

        if (blueprint.apiEndpoints.isEmpty() &&
            blueprint.scripts.isEmpty() &&
            blueprint.stylesheets.isEmpty() &&
            blueprint.fontFiles.isEmpty() &&
            blueprint.mediaUrls.isEmpty()
        ) {
            item {
                SectionCard(title = "Assets") {
                    Text(
                        text = "No external scripts, stylesheets, API endpoints, font files, or media URLs were recorded for this page.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.assetSection(
    title: String,
    urls: List<String>,
    onCopy: (String, String) -> Unit,
) {
    if (urls.isEmpty()) return
    item {
        Text(
            text = "$title (${urls.size})",
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
    items(urls) { url ->
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { onCopy("URL", url) },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = url,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = "Copy URL",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun StorageTab(
    blueprint: SiteBlueprint,
    onCopy: (String, String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            KeyValueSectionCard(
                title = "localStorage (${blueprint.localStorageKeys.size})",
                items = blueprint.localStorageKeys,
                emptyText = "No localStorage entries accessible.",
                onCopy = onCopy,
            )
        }
        item {
            KeyValueSectionCard(
                title = "sessionStorage (${blueprint.sessionStorageKeys.size})",
                items = blueprint.sessionStorageKeys,
                emptyText = "No sessionStorage entries accessible.",
                onCopy = onCopy,
            )
        }
        item {
            KeyValueSectionCard(
                title = "Meta Tags (${blueprint.metaTags.size})",
                items = blueprint.metaTags,
                emptyText = "No named meta tags found.",
                onCopy = onCopy,
            )
        }
        item {
            FormsSectionCard(forms = blueprint.forms, onCopy = onCopy)
        }
    }
}

@Composable
internal fun KeyValueSectionCard(
    title: String,
    items: List<KeyValueInfo>,
    emptyText: String,
    onCopy: (String, String) -> Unit,
) {
    SectionCard(title = title) {
        if (items.isEmpty()) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEachIndexed { idx, entry ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { onCopy(entry.key, entry.value) }
                            .padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = entry.key,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = entry.value.ifBlank { "(empty)" },
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (idx < items.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}

@Composable
internal fun FormsSectionCard(
    forms: List<FormInfo>,
    onCopy: (String, String) -> Unit,
) {
    SectionCard(title = "Forms (${forms.size})") {
        if (forms.isEmpty()) {
            Text(
                text = "No <form> elements found on this page.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                forms.forEach { form ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onCopy("Form Action", form.action) },
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = form.method,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = form.action,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${form.inputCount} input field(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (form.hasPassword) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Lock,
                                            contentDescription = "Contains password input",
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Text(
                                            text = "AUTH",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JsonTab(
    blueprint: SiteBlueprint,
    onCopy: (String, String) -> Unit,
    onExportJson: () -> Unit,
    onExportMarkdown: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(
                onClick = { onCopy("Site Blueprint JSON", blueprint.rawJson) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("reverse_copy_json_button"),
            ) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy", maxLines = 1)
            }
            OutlinedButton(
                onClick = onExportJson,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("reverse_export_json_button"),
            ) {
                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(".json", maxLines = 1)
            }
            OutlinedButton(
                onClick = onExportMarkdown,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("reverse_export_md_button"),
            ) {
                Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(".md", maxLines = 1)
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            SelectionContainer {
                Text(
                    text = blueprint.rawJson.ifBlank { "{}" },
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                )
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}

@Composable
private fun InfoPill(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun EmptyStateCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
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
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = SpaceGroteskFamily),
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onAction,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("reverse_empty_action_button"),
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

private fun parseHexColor(hex: String): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(Color.Transparent)
}
