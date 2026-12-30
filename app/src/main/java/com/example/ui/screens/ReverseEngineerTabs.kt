package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Javascript
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.browser.PageExtractors
import com.example.browser.SiteReverseEngineer
import com.example.model.DbQueryState
import com.example.model.JsFileInfo
import com.example.model.JsInspectionState
import com.example.model.SiteBlueprint
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WorkflowTab(
    blueprint: SiteBlueprint,
    onCopy: (String, String) -> Unit,
) {
    val nav = blueprint.navigationTiming
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ReSectionCard(title = "Execution Pipeline") {
                val steps = listOf(
                    Triple(
                        "1. Network & Load",
                        "Protocol ${nav.protocol.ifBlank { "http" }} • TTFB ${nav.ttfbMs}ms • Redirects ${nav.redirectCount}",
                        "Transfer ${PageExtractors.formatBytes(nav.transferBytes.toInt().coerceAtLeast(0))} • Decoded ${PageExtractors.formatBytes(nav.decodedBytes.toInt().coerceAtLeast(0))}",
                    ),
                    Triple(
                        "2. DOM & Scripts",
                        "${blueprint.domNodes} DOM nodes (depth ${blueprint.maxDepth}) • DOMContentLoaded ${nav.domContentLoadedMs}ms",
                        "${blueprint.externalScripts} external JS + ${blueprint.inlineScripts} inline scripts • ${blueprint.stylesheetsCount} CSS",
                    ),
                    Triple(
                        "3. Runtime & Workers",
                        if (blueprint.techStack.isEmpty()) "Vanilla HTML/JS runtime" else blueprint.techStack.take(5).joinToString(" • "),
                        "${blueprint.serviceWorkers.size} service worker(s) • ${blueprint.routePaths.size} internal route(s)",
                    ),
                    Triple(
                        "4. API & Backend Calls",
                        "${blueprint.apiEndpoints.size} API/XHR endpoint(s) • ${blueprint.webSocketHints.size} WebSocket(s)",
                        if (blueprint.backendHints.isEmpty()) "No SDK hints detected yet (inspect JS files for deeper scan)" else blueprint.backendHints.joinToString(" • "),
                    ),
                    Triple(
                        "5. Client Databases",
                        "${blueprint.indexedDbs.size} IndexedDB • ${blueprint.cacheStorages.size} CacheStorage",
                        "${blueprint.localStorageKeys.size} localStorage • ${blueprint.sessionStorageKeys.size} sessionStorage • ${blueprint.cookies.size} cookie(s)",
                    ),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    steps.forEachIndexed { idx, (title, line1, line2) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (idx == 3 || idx == 4) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = SpaceGroteskFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = line1,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = line2,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (nav.domInteractiveMs > 0 || nav.loadCompleteMs > 0) {
            item {
                ReSectionCard(title = "Navigation Lifecycle Timings") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ReInfoPill("TTFB: ${nav.ttfbMs}ms")
                        ReInfoPill("Interactive: ${nav.domInteractiveMs}ms")
                        ReInfoPill("DOM Ready: ${nav.domContentLoadedMs}ms")
                        ReInfoPill("Loaded: ${nav.loadCompleteMs}ms")
                    }
                }
            }
        }

        if (blueprint.eventSummary.isNotEmpty()) {
            item {
                ReSectionCard(title = "Interactive Controls & Triggers") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        blueprint.eventSummary.forEach { kv ->
                            ReInfoPill("${kv.key}: ${kv.value}")
                        }
                    }
                }
            }
        }

        if (blueprint.serviceWorkers.isNotEmpty()) {
            item {
                ReSectionCard(title = "Service Workers (${blueprint.serviceWorkers.size})") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        blueprint.serviceWorkers.forEach { sw ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { onCopy("Service Worker", sw.scriptUrl) },
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "${sw.state.uppercase()} • ${sw.scope}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                    Text(
                                        text = sw.scriptUrl,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (blueprint.webSocketHints.isNotEmpty()) {
            item {
                ReSectionCard(title = "WebSocket / Realtime URLs (${blueprint.webSocketHints.size})") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        blueprint.webSocketHints.forEach { ws ->
                            Text(
                                text = ws,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { onCopy("WebSocket URL", ws) }
                                    .padding(vertical = 10.dp),
                            )
                        }
                    }
                }
            }
        }

        if (blueprint.routePaths.isNotEmpty()) {
            item {
                ReSectionCard(title = "Discovered Internal Routes (${blueprint.routePaths.size})") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        blueprint.routePaths.forEach { path ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clickable { onCopy("Route", path) },
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = path,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DatabaseTab(
    blueprint: SiteBlueprint,
    dbQueryState: DbQueryState,
    onCopy: (String, String) -> Unit,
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
    onInspectEndpoint: (String) -> Unit,
) {
    var putDialogTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var createDbTarget by remember { mutableStateOf<String?>(null) }
    var showImportSnapshot by remember { mutableStateOf(false) }
    var storageFilter by remember { mutableStateOf("") }

    val q = storageFilter.trim().lowercase()
    val filteredCookies = remember(blueprint.cookies, q) {
        if (q.isEmpty()) blueprint.cookies
        else blueprint.cookies.filter { it.key.lowercase().contains(q) || it.value.lowercase().contains(q) }
    }
    val filteredLocal = remember(blueprint.localStorageKeys, q) {
        if (q.isEmpty()) blueprint.localStorageKeys
        else blueprint.localStorageKeys.filter { it.key.lowercase().contains(q) || it.value.lowercase().contains(q) }
    }
    val filteredSession = remember(blueprint.sessionStorageKeys, q) {
        if (q.isEmpty()) blueprint.sessionStorageKeys
        else blueprint.sessionStorageKeys.filter { it.key.lowercase().contains(q) || it.value.lowercase().contains(q) }
    }
    val filteredDbs = remember(blueprint.indexedDbs, q) {
        if (q.isEmpty()) blueprint.indexedDbs
        else blueprint.indexedDbs.filter { db ->
            db.name.lowercase().contains(q) || db.stores.any { s ->
                s.name.lowercase().contains(q) || s.sampleRecords.any { it.lowercase().contains(q) }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Live browser database & storage editor: add, edit, or delete IndexedDB records, CacheStorage, Cookies, localStorage, and sessionStorage directly on this page. A site's private server-side database stays protected on the host unless exposed via an authorized API endpoint.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Snapshot Export / Import & Global Search
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = storageFilter,
                    onValueChange = { storageFilter = it },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (storageFilter.isNotEmpty()) {
                            IconButton(onClick = { storageFilter = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear filter")
                            }
                        }
                    },
                    placeholder = { Text("Search DBs, tables, cookies, keys, values…") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("db_search_input"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = { createDbTarget = "" },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("db_new_indexeddb_button"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New DB", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onExportStorageSnapshot,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("db_export_snapshot_button"),
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Export", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { showImportSnapshot = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("db_import_snapshot_button"),
                    ) {
                        Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Import", maxLines = 1)
                    }
                }
            }
        }

        // Live Async DB / State Query Console
        item {
            DbQueryRunnerCard(
                queryState = dbQueryState,
                onRunQuery = onRunDbQuery,
                onCopy = onCopy,
            )
        }

        // IndexedDB
        item {
            ReSectionCard(title = "IndexedDB Databases (${filteredDbs.size})") {
                if (filteredDbs.isEmpty()) {
                    Text(
                        text = if (blueprint.indexedDbs.isEmpty()) {
                            "No IndexedDB databases created yet. Tap 'New DB' above to create a database and object store."
                        } else {
                            "No databases match '$storageFilter'."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        filteredDbs.forEach { db ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Storage,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = "${db.name} (v${db.version})",
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = { createDbTarget = db.name }) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Add,
                                                    contentDescription = "Add object store to ${db.name}",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            IconButton(onClick = { onDeleteIndexedDb(db.name) }) {
                                                Icon(
                                                    imageVector = Icons.Outlined.DeleteOutline,
                                                    contentDescription = "Delete database ${db.name}",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                    if (db.error.isNotBlank()) {
                                        Text(
                                            text = db.error,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                    if (db.stores.isEmpty()) {
                                        Text(
                                            text = "No object stores inside this database.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    } else {
                                        db.stores.forEach { store ->
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.TableChart,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.secondary,
                                                            modifier = Modifier.size(14.dp),
                                                        )
                                                        Text(
                                                            text = "${store.name} • ${store.recordCount} row(s)",
                                                            style = MaterialTheme.typography.labelMedium.copy(
                                                                fontFamily = JetBrainsMonoFamily,
                                                                fontWeight = FontWeight.SemiBold,
                                                            ),
                                                        )
                                                    }
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        IconButton(onClick = { putDialogTarget = db.name to store.name }) {
                                                            Icon(
                                                                imageVector = Icons.Outlined.Add,
                                                                contentDescription = "Add JSON record to ${store.name}",
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(18.dp),
                                                            )
                                                        }
                                                        TextButton(onClick = { onClearIndexedDbStore(db.name, store.name) }) {
                                                            Text("Clear", style = MaterialTheme.typography.labelSmall)
                                                        }
                                                    }
                                                }
                                                val meta = buildList {
                                                    if (store.keyPath.isNotBlank()) add("keyPath: ${store.keyPath}")
                                                    if (store.autoIncrement) add("autoIncrement")
                                                    if (store.indexes.isNotEmpty()) add("indexes: ${store.indexes.joinToString()}")
                                                }.joinToString(" | ")
                                                if (meta.isNotBlank()) {
                                                    Text(
                                                        text = meta,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    FilledTonalButton(
                                                        onClick = { onExploreIndexedDbStore(db.name, store.name) },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(48.dp)
                                                            .testTag("db_browse_store_button"),
                                                    ) {
                                                        Text("Browse & Edit Rows", maxLines = 1)
                                                    }
                                                }
                                                store.sampleRecords.forEach { row ->
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = 48.dp)
                                                            .clickable { onExploreIndexedDbStore(db.name, store.name) },
                                                    ) {
                                                        Text(
                                                            text = row,
                                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                                            maxLines = 3,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.padding(8.dp),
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
            }
        }

        // Exposed API Data Endpoints (read-only GET preview)
        if (blueprint.apiEndpoints.isNotEmpty()) {
            item {
                ReSectionCard(title = "Live API Endpoints (${blueprint.apiEndpoints.size}) — tap to view data") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        blueprint.apiEndpoints.take(15).forEach { ep ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { onInspectEndpoint(ep) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "GET",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                    Text(
                                        text = ep,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.ChevronRight,
                                        contentDescription = "Preview API response",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Cache Storage
        item {
            ReSectionCard(title = "Cache Storage (${blueprint.cacheStorages.size})") {
                if (blueprint.cacheStorages.isEmpty()) {
                    Text(
                        text = "No Service Worker CacheStorage buckets found.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        blueprint.cacheStorages.forEach { cache ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "${cache.name} (${cache.entryCount} cached)",
                                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(onClick = { onDeleteCacheBucket(cache.name) }) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Clear cache ${cache.name}",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    cache.sampleUrls.forEach { url ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clickable { onCopy("Cached URL", url) },
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = url,
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            IconButton(onClick = { onDeleteCacheEntry(cache.name, url) }) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Close,
                                                    contentDescription = "Delete cached URL",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(16.dp),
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

        item {
            EditableStorageSectionCard(
                title = "Cookies (${filteredCookies.size})",
                kindLabel = "cookie",
                items = filteredCookies,
                emptyText = "No JavaScript-readable cookies found (HttpOnly cookies are hidden by the browser).",
                onCopy = onCopy,
                onSave = { k, v -> onSaveStorage("cookie", k, v) },
                onDelete = { k -> onDeleteStorage("cookie", k) },
                onClearAll = { onClearStorage("cookie") },
            )
        }
        item {
            EditableStorageSectionCard(
                title = "localStorage (${filteredLocal.size})",
                kindLabel = "localStorage",
                items = filteredLocal,
                emptyText = "No localStorage entries accessible.",
                onCopy = onCopy,
                onSave = { k, v -> onSaveStorage("localStorage", k, v) },
                onDelete = { k -> onDeleteStorage("localStorage", k) },
                onClearAll = { onClearStorage("localStorage") },
            )
        }
        item {
            EditableStorageSectionCard(
                title = "sessionStorage (${filteredSession.size})",
                kindLabel = "sessionStorage",
                items = filteredSession,
                emptyText = "No sessionStorage entries accessible.",
                onCopy = onCopy,
                onSave = { k, v -> onSaveStorage("sessionStorage", k, v) },
                onDelete = { k -> onDeleteStorage("sessionStorage", k) },
                onClearAll = { onClearStorage("sessionStorage") },
            )
        }
        item {
            FormsSectionCard(forms = blueprint.forms, onCopy = onCopy)
        }
        item {
            KeyValueSectionCard(
                title = "Meta Tags (${blueprint.metaTags.size})",
                items = blueprint.metaTags,
                emptyText = "No named meta tags found.",
                onCopy = onCopy,
            )
        }
    }

    val target = putDialogTarget
    if (target != null) {
        IndexedDbRecordDialog(
            dbName = target.first,
            storeName = target.second,
            onSave = { json -> onPutIndexedDbRecord(target.first, target.second, json) },
            onDismiss = { putDialogTarget = null },
        )
    }

    val createTarget = createDbTarget
    if (createTarget != null) {
        CreateIndexedDbDialog(
            initialDbName = createTarget,
            onCreate = onCreateIndexedDbStore,
            onDismiss = { createDbTarget = null },
        )
    }

    if (showImportSnapshot) {
        StorageSnapshotDialog(
            onImport = onImportStorageSnapshot,
            onDismiss = { showImportSnapshot = false },
        )
    }
}

@Composable
internal fun JsFilesTab(
    blueprint: SiteBlueprint,
    onInspectJsFile: (JsFileInfo) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var filterMode by remember { mutableIntStateOf(0) } // 0=All, 1=External, 2=Inline
    val filteredFiles by remember(blueprint.jsFiles, query, filterMode) {
        derivedStateOf {
            blueprint.jsFiles.filter { f ->
                val matchesKind = when (filterMode) {
                    1 -> !f.isInline
                    2 -> f.isInline
                    else -> true
                }
                val q = query.trim().lowercase()
                val matchesText = q.isEmpty() ||
                    f.name.lowercase().contains(q) ||
                    f.url.lowercase().contains(q) ||
                    f.preview.lowercase().contains(q)
                matchesKind && matchesText
            }
        }
    }
    val extCount = remember(blueprint.jsFiles) { blueprint.jsFiles.count { !it.isInline } }
    val inlineCount = remember(blueprint.jsFiles) { blueprint.jsFiles.count { it.isInline } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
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
                placeholder = { Text("Filter JS files or inline scripts…") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reverse_js_search_input"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterPill("All (${blueprint.jsFiles.size})", filterMode == 0) { filterMode = 0 }
                FilterPill("External ($extCount)", filterMode == 1) { filterMode = 1 }
                FilterPill("Inline ($inlineCount)", filterMode == 2) { filterMode = 2 }
            }
        }

        if (filteredFiles.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No matching JavaScript files found on this page.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filteredFiles) { file ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { onInspectJsFile(file) }
                            .testTag("reverse_js_file_row"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (file.isInline) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (file.isInline) Icons.Outlined.Code else Icons.Outlined.Javascript,
                                        contentDescription = null,
                                        tint = if (file.isInline) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = file.name,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val badges = buildList {
                                    add(if (file.isInline) "INLINE" else "EXT")
                                    if (file.scriptType != "classic") add(file.scriptType.uppercase())
                                    if (file.isAsync) add("ASYNC")
                                    if (file.isDefer) add("DEFER")
                                    if (file.sizeBytes > 0) add(PageExtractors.formatBytes(file.sizeBytes.toInt()))
                                }.joinToString(" • ")
                                Text(
                                    text = badges,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                )
                                if (file.preview.isNotBlank()) {
                                    Text(
                                        text = file.preview,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Outlined.ChevronRight,
                                contentDescription = "Open JavaScript source",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun JsSourceViewerSheet(
    state: JsInspectionState,
    onCopy: (String, String) -> Unit,
    onExportJs: (fileName: String, content: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var innerTab by remember { mutableIntStateOf(0) } // 0=Source, 1=Insights
    var prettify by remember(state.file.name, state.file.url) { mutableStateOf(false) }
    var searchQuery by remember(state.file.name, state.file.url) { mutableStateOf("") }

    val displaySource by remember(state.source, prettify, searchQuery) {
        derivedStateOf {
            val base = if (prettify) SiteReverseEngineer.prettifyJs(state.source) else state.source
            val q = searchQuery.trim()
            if (q.isEmpty()) {
                base
            } else {
                base.lines()
                    .mapIndexedNotNull { idx, line ->
                        if (line.contains(q, ignoreCase = true)) "${idx + 1}: $line" else null
                    }
                    .joinToString("\n")
                    .ifBlank { "// No lines matching \"$q\"" }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.file.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            append(if (state.file.isInline) "Inline <script>" else state.file.url)
                            if (state.truncated) append(" • (preview truncated)")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close JS viewer")
                }
            }

            when {
                state.isLoading -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Fetching JavaScript source…",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                            )
                        }
                    }
                }

                state.error != null -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = state.error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }

                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = { prettify = !prettify },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("js_viewer_prettify_button"),
                        ) {
                            Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (prettify) "Raw" else "Format", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onCopy(state.file.name, displaySource) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("js_viewer_copy_button"),
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onExportJs(state.file.name, state.source) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("js_viewer_export_button"),
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(".js", maxLines = 1)
                        }
                    }

                    PrimaryTabRow(selectedTabIndex = innerTab) {
                        Tab(
                            selected = innerTab == 0,
                            onClick = { innerTab = 0 },
                            text = { Text("Source") },
                        )
                        Tab(
                            selected = innerTab == 1,
                            onClick = { innerTab = 1 },
                            text = {
                                Text("Insights (${state.insights.endpoints.size + state.insights.symbols.size})")
                            },
                        )
                    }

                    if (innerTab == 0) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            placeholder = { Text("Search inside file…") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) {
                            SelectionContainer {
                                Text(
                                    text = displaySource.ifBlank { "// Empty script" },
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .verticalScroll(rememberScrollState())
                                        .padding(12.dp),
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (state.insights.backendHints.isNotEmpty()) {
                                item {
                                    ReSectionCard(title = "Backend / SDK Signals") {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            state.insights.backendHints.forEach { ReInfoPill(it) }
                                        }
                                    }
                                }
                            }
                            if (state.insights.storageRefs.isNotEmpty()) {
                                item {
                                    ReSectionCard(title = "Database & Network APIs Used") {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            state.insights.storageRefs.forEach { ReInfoPill(it) }
                                        }
                                    }
                                }
                            }
                            if (state.insights.webSockets.isNotEmpty()) {
                                item {
                                    ReSectionCard(title = "WebSockets (${state.insights.webSockets.size})") {
                                        state.insights.webSockets.forEach { ws ->
                                            Text(
                                                text = ws,
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onCopy("WebSocket", ws) }
                                                    .padding(vertical = 6.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            if (state.insights.endpoints.isNotEmpty()) {
                                item {
                                    ReSectionCard(title = "Extracted Endpoints & URLs (${state.insights.endpoints.size})") {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            state.insights.endpoints.forEach { url ->
                                                Text(
                                                    text = url,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { onCopy("Endpoint", url) }
                                                        .padding(vertical = 4.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (state.insights.symbols.isNotEmpty()) {
                                item {
                                    ReSectionCard(title = "Functions & Classes (${state.insights.symbols.size})") {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            state.insights.symbols.forEach { sym ->
                                                ReInfoPill(sym)
                                            }
                                        }
                                    }
                                }
                            }
                            if (state.insights.endpoints.isEmpty() &&
                                state.insights.symbols.isEmpty() &&
                                state.insights.storageRefs.isEmpty() &&
                                state.insights.backendHints.isEmpty()
                            ) {
                                item {
                                    ReSectionCard(title = "Insights") {
                                        Text(
                                            text = "No endpoints, symbols, or storage API references detected in this file.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ReSectionCard(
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
private fun ReInfoPill(text: String) {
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
