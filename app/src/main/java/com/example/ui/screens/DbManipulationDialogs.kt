package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DbQueryState
import com.example.model.IndexedDbRowEntry
import com.example.model.IndexedDbStoreState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily

@Composable
internal fun CreateIndexedDbDialog(
    initialDbName: String = "",
    onCreate: (dbName: String, storeName: String, keyPath: String, autoIncrement: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var dbName by remember(initialDbName) { mutableStateOf(initialDbName) }
    var storeName by remember { mutableStateOf("items") }
    var keyPath by remember { mutableStateOf("id") }
    var autoIncrement by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialDbName.isBlank()) "Create IndexedDB Store" else "Add Store to $initialDbName",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = dbName,
                    onValueChange = { dbName = it },
                    label = { Text("Database name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("db_create_name_input"),
                )
                OutlinedTextField(
                    value = storeName,
                    onValueChange = { storeName = it },
                    label = { Text("Object store (table) name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("db_create_store_input"),
                )
                OutlinedTextField(
                    value = keyPath,
                    onValueChange = { keyPath = it },
                    label = { Text("Primary keyPath (optional)") },
                    placeholder = { Text("id") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "autoIncrement key",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Switch(
                        checked = autoIncrement,
                        onCheckedChange = { autoIncrement = it },
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(dbName.trim(), storeName.trim(), keyPath.trim(), autoIncrement)
                    onDismiss()
                },
                enabled = dbName.isNotBlank() && storeName.isNotBlank(),
                modifier = Modifier.testTag("db_create_confirm_button"),
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IndexedDbStoreExplorerSheet(
    state: IndexedDbStoreState,
    onRefresh: () -> Unit,
    onPutRecord: (jsonPayload: String, explicitKeyJson: String?) -> Unit,
    onDeleteRecord: (keyJson: String) -> Unit,
    onClearStore: () -> Unit,
    onCopy: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var search by remember { mutableStateOf("") }
    var editingRow by remember { mutableStateOf<IndexedDbRowEntry?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filteredRows by remember(state.rows, search) {
        derivedStateOf {
            val q = search.trim().lowercase()
            if (q.isEmpty()) state.rows
            else state.rows.filter {
                it.displayKey.lowercase().contains(q) || it.valueJson.lowercase().contains(q)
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
                        text = "${state.storeName} (${state.totalCount} row(s))",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            append("DB: ${state.dbName}")
                            if (state.keyPath.isNotBlank()) append(" • keyPath: ${state.keyPath}")
                            if (state.autoIncrement) append(" • autoInc")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh rows")
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close store explorer")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { showAddDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("idb_explorer_add_row"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Row")
                }
                OutlinedButton(
                    onClick = onClearStore,
                    enabled = state.rows.isNotEmpty(),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("idb_explorer_clear_store"),
                ) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Clear")
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                placeholder = { Text("Search keys or JSON values…") },
                modifier = Modifier.fillMaxWidth(),
            )

            when {
                state.isLoading -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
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
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }

                filteredRows.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (state.rows.isEmpty()) "This store is empty. Tap Add Row to insert JSON." else "No rows match your search.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(filteredRows, key = { it.keyJson }) { row ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editingRow = row },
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
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.weight(1f, fill = false),
                                        ) {
                                            Text(
                                                text = "KEY: ${row.displayKey}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = { onCopy("Row ${row.displayKey}", row.valueJson) }) {
                                                Icon(
                                                    Icons.Outlined.ContentCopy,
                                                    contentDescription = "Copy row",
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            IconButton(onClick = { editingRow = row }) {
                                                Icon(
                                                    Icons.Outlined.Edit,
                                                    contentDescription = "Edit row ${row.displayKey}",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            IconButton(onClick = { onDeleteRecord(row.keyJson) }) {
                                                Icon(
                                                    Icons.Outlined.DeleteOutline,
                                                    contentDescription = "Delete row ${row.displayKey}",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = row.valueJson,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 6,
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

    val needsOutOfLineKey = state.keyPath.isBlank() && !state.autoIncrement
    val editTarget = editingRow
    if (editTarget != null) {
        EditIdbRowDialog(
            title = "Edit Row (${editTarget.displayKey})",
            initialJson = editTarget.valueJson,
            initialKeyJson = editTarget.keyJson,
            showExplicitKey = needsOutOfLineKey,
            onSave = { payload, explicitKey ->
                onPutRecord(payload, if (needsOutOfLineKey) explicitKey else null)
                editingRow = null
            },
            onDismiss = { editingRow = null },
        )
    }

    if (showAddDialog) {
        val defaultJson = if (state.keyPath.isNotBlank()) {
            "{\n  \"${state.keyPath}\": \"\",\n  \"value\": \"\"\n}"
        } else {
            "{\n  \"value\": \"\"\n}"
        }
        EditIdbRowDialog(
            title = "Insert Row → ${state.storeName}",
            initialJson = defaultJson,
            initialKeyJson = "\"key_1\"",
            showExplicitKey = needsOutOfLineKey,
            onSave = { payload, explicitKey ->
                onPutRecord(payload, if (needsOutOfLineKey) explicitKey else null)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false },
        )
    }
}

@Composable
private fun EditIdbRowDialog(
    title: String,
    initialJson: String,
    initialKeyJson: String,
    showExplicitKey: Boolean,
    onSave: (payloadJson: String, explicitKeyJson: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var payload by remember(title, initialJson) { mutableStateOf(initialJson) }
    var keyJson by remember(title, initialKeyJson) { mutableStateOf(initialKeyJson) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showExplicitKey) {
                    OutlinedTextField(
                        value = keyJson,
                        onValueChange = { keyJson = it },
                        label = { Text("Out-of-line Key (JSON)") },
                        placeholder = { Text("\"my_key\" or 42") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = payload,
                    onValueChange = { payload = it },
                    label = { Text("Record JSON") },
                    minLines = 6,
                    maxLines = 12,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(payload, keyJson.takeIf { showExplicitKey }) },
                enabled = payload.isNotBlank(),
            ) {
                Text("Save Row")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
internal fun StorageSnapshotDialog(
    onImport: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var jsonText by remember {
        mutableStateOf(
            """
            {
              "localStorage": {},
              "sessionStorage": {},
              "cookies": {}
            }
            """.trimIndent(),
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Import Storage Snapshot",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = SpaceGroteskFamily),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Paste a JSON snapshot with localStorage, sessionStorage, and/or cookies objects to inject or restore values on this page.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = jsonText,
                    onValueChange = { jsonText = it },
                    label = { Text("Snapshot JSON") },
                    minLines = 6,
                    maxLines = 12,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("db_import_snapshot_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onImport(jsonText)
                    onDismiss()
                },
                enabled = jsonText.isNotBlank(),
                modifier = Modifier.testTag("db_import_snapshot_confirm"),
            ) {
                Text("Import")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
internal fun DbQueryRunnerCard(
    queryState: DbQueryState,
    onRunQuery: (String) -> Unit,
    onCopy: (String, String) -> Unit,
) {
    var code by remember {
        mutableStateOf("return Object.fromEntries(Object.entries(localStorage));")
    }
    val presets = listOf(
        "localStorage" to "return Object.fromEntries(Object.entries(localStorage));",
        "session" to "return Object.fromEntries(Object.entries(sessionStorage));",
        "IDB list" to "return indexedDB.databases ? await indexedDB.databases() : [];",
        "cookies" to "return document.cookie.split(';').map(s=>s.trim()).filter(Boolean);",
        "__NEXT_DATA__" to "return window.__NEXT_DATA__ || window.__INITIAL_STATE__ || window.__NUXT__ || 'No SSR state found';",
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Terminal,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Live DB & State Query Console (async JS)",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                presets.forEach { (label, snippet) ->
                    FilterChip(
                        selected = code == snippet,
                        onClick = { code = snippet },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            )
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                label = { Text("Async JS query (use return …)") },
                minLines = 3,
                maxLines = 8,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("db_query_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { onRunQuery(code) },
                    enabled = !queryState.isRunning && code.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("db_query_run_button"),
                ) {
                    if (queryState.isRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Run Query")
                }
                if (queryState.output.isNotBlank()) {
                    FilledTonalButton(
                        onClick = { onCopy("DB Query Output", queryState.output) },
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy")
                    }
                }
            }

            if (queryState.error != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = queryState.error,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            } else if (queryState.output.isNotBlank()) {
                Text(
                    text = "Result (${queryState.durationMs}ms):",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp),
                ) {
                    SelectionContainer {
                        Text(
                            text = queryState.output,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(10.dp),
                        )
                    }
                }
            }
        }
    }
}
