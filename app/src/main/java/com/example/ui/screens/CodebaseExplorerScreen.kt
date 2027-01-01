package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Css
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Html
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Javascript
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShapeLine
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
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
import com.example.browser.MultiLangCodeInjector
import com.example.browser.PageExtractors
import com.example.model.BrowserTab
import com.example.model.CodebaseFileEntry
import com.example.model.CodebaseFileKind
import com.example.model.CodebaseState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodebaseExplorerScreen(
    tab: BrowserTab,
    state: CodebaseState,
    onRescan: () -> Unit,
    onSelectFile: (CodebaseFileEntry) -> Unit,
    onCreateFile: (fileName: String, kind: CodebaseFileKind, initialContent: String) -> Unit,
    onUpdateDraft: (fileId: String, content: String) -> Unit,
    onApplyLive: (CodebaseFileEntry, String) -> Unit,
    onSaveAsOverride: (CodebaseFileEntry, String) -> Unit,
    onRevertFile: (CodebaseFileEntry) -> Unit,
    onCopy: (String, String) -> Unit,
    onExportFile: (CodebaseFileEntry, String) -> Unit,
    onOpenAssetUrl: (String) -> Unit,
    onDownloadAssetUrl: (String) -> Unit,
    onBack: () -> Unit,
) {
    var viewingFileOnCompact by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    val selectedFile = remember(state.files, state.selectedFileId) {
        state.files.find { it.id == state.selectedFileId }
    }

    BackHandler {
        if (viewingFileOnCompact) viewingFileOnCompact = false else onBack()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (viewingFileOnCompact) viewingFileOnCompact = false else onBack()
                        },
                        modifier = Modifier.testTag("codebase_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (viewingFileOnCompact && selectedFile != null) selectedFile.name else "Site Codebase",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (tab.isHome) "No webpage loaded" else "${tab.displayHost} • ${state.files.size} file(s)",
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
                            onClick = { showCreateDialog = true },
                            modifier = Modifier.testTag("codebase_new_file_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Create new code file",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(
                            onClick = onRescan,
                            enabled = !state.isDiscovering,
                            modifier = Modifier.testTag("codebase_rescan_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Rescan site codebase",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        when {
            tab.isHome -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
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
                                Icons.Outlined.Code,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp),
                            )
                            Text(
                                text = "Open a website first",
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = SpaceGroteskFamily),
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "Navigate to any site, then open Site Codebase from Edit Mode, the menu, or type 'code' to inspect and live-edit every HTML, CSS, JS, and JSON file.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(onClick = onBack, modifier = Modifier.height(48.dp)) {
                                Text("Back to Browser")
                            }
                        }
                    }
                }
            }

            state.isDiscovering -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Scanning HTML, CSS, JS, JSON & assets…",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            else -> {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    val isExpanded = maxWidth >= 700.dp
                    if (isExpanded) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            CodebaseFileListPane(
                                files = state.files,
                                selectedFileId = state.selectedFileId,
                                onSelectFile = { f ->
                                    onSelectFile(f)
                                },
                                modifier = Modifier
                                    .width(300.dp)
                                    .fillMaxHeight(),
                            )
                            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            if (selectedFile != null) {
                                CodebaseFileEditorPane(
                                    file = selectedFile,
                                    onUpdateDraft = { onUpdateDraft(selectedFile.id, it) },
                                    onApplyLive = { onApplyLive(selectedFile, it) },
                                    onSaveAsOverride = { onSaveAsOverride(selectedFile, it) },
                                    onRevert = { onRevertFile(selectedFile) },
                                    onCopy = onCopy,
                                    onExport = onExportFile,
                                    onOpenAssetUrl = onOpenAssetUrl,
                                    onDownloadAssetUrl = onDownloadAssetUrl,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                            } else {
                                Box(
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("Select a file to inspect and edit.")
                                }
                            }
                        }
                    } else if (viewingFileOnCompact && selectedFile != null) {
                        CodebaseFileEditorPane(
                            file = selectedFile,
                            onUpdateDraft = { onUpdateDraft(selectedFile.id, it) },
                            onApplyLive = { onApplyLive(selectedFile, it) },
                            onSaveAsOverride = { onSaveAsOverride(selectedFile, it) },
                            onRevert = { onRevertFile(selectedFile) },
                            onCopy = onCopy,
                            onExport = onExportFile,
                            onOpenAssetUrl = onOpenAssetUrl,
                            onDownloadAssetUrl = onDownloadAssetUrl,
                        )
                    } else {
                        CodebaseFileListPane(
                            files = state.files,
                            selectedFileId = state.selectedFileId,
                            onSelectFile = { f ->
                                onSelectFile(f)
                                viewingFileOnCompact = true
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateCodebaseFileDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { fileName, kind, code ->
                onCreateFile(fileName, kind, code)
                showCreateDialog = false
                viewingFileOnCompact = true
            },
        )
    }
}

@Composable
private fun CodebaseFileListPane(
    files: List<CodebaseFileEntry>,
    selectedFileId: String?,
    onSelectFile: (CodebaseFileEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    var filterIdx by remember { mutableIntStateOf(0) } // 0=All, 1=HTML, 2=JS, 3=CSS, 4=SVG, 5=JSON, 6=XML, 7=MD, 8=GLSL, 9=Code, 10=Assets, 11=Modified

    val filtered by remember(files, query, filterIdx) {
        derivedStateOf {
            val q = query.trim().lowercase()
            files.filter { f ->
                val matchKind = when (filterIdx) {
                    1 -> f.kind == CodebaseFileKind.HTML
                    2 -> f.kind == CodebaseFileKind.JS
                    3 -> f.kind == CodebaseFileKind.CSS
                    4 -> f.kind == CodebaseFileKind.SVG
                    5 -> f.kind == CodebaseFileKind.JSON
                    6 -> f.kind == CodebaseFileKind.XML
                    7 -> f.kind == CodebaseFileKind.MARKDOWN
                    8 -> f.kind == CodebaseFileKind.GLSL
                    9 -> f.kind == CodebaseFileKind.CUSTOM
                    10 -> f.kind == CodebaseFileKind.ASSET
                    11 -> f.isModified
                    else -> true
                }
                val matchText = q.isEmpty() ||
                    f.name.lowercase().contains(q) ||
                    f.path.lowercase().contains(q) ||
                    f.url.lowercase().contains(q)
                matchKind && matchText
            }
        }
    }

    val modifiedCount = remember(files) { files.count { it.isModified } }

    Column(
        modifier = modifier.navigationBarsPadding(),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Client-side files delivered to the browser. Tap any HTML, CSS, JS, or JSON file to edit & apply live. Private server source code is not sent to browsers.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
            placeholder = { Text("Search codebase files…") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .testTag("codebase_search_input"),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val labels = listOf(
                "All (${files.size})",
                "HTML",
                "JS",
                "CSS",
                "SVG",
                "JSON",
                "XML",
                "MD",
                "GLSL",
                "Code",
                "Assets",
                "Modified ($modifiedCount)",
            )
            labels.forEachIndexed { idx, label ->
                FilterChip(
                    selected = filterIdx == idx,
                    onClick = { filterIdx = idx },
                    label = { Text(label) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No files match your filter.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(filtered, key = { it.id }) { file ->
                    val selected = file.id == selectedFileId
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { onSelectFile(file) }
                            .testTag("codebase_file_row"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = when (file.kind) {
                                    CodebaseFileKind.HTML -> Icons.Outlined.Html
                                    CodebaseFileKind.JS -> Icons.Outlined.Javascript
                                    CodebaseFileKind.CSS -> Icons.Outlined.Css
                                    CodebaseFileKind.SVG -> Icons.Outlined.ShapeLine
                                    CodebaseFileKind.JSON -> Icons.Outlined.DataObject
                                    CodebaseFileKind.XML -> Icons.Outlined.Code
                                    CodebaseFileKind.MARKDOWN -> Icons.Outlined.Description
                                    CodebaseFileKind.GLSL -> Icons.Outlined.Terminal
                                    CodebaseFileKind.CUSTOM -> Icons.Outlined.Code
                                    CodebaseFileKind.ASSET -> Icons.Outlined.Image
                                },
                                contentDescription = file.kind.label,
                                tint = if (file.isModified) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = file.name,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (file.isModified) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = MaterialTheme.colorScheme.error,
                                        ) {
                                            Text(
                                                text = "M",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onError,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                            )
                                        }
                                    }
                                }
                                val meta = buildList {
                                    add(file.kind.label)
                                    when {
                                        file.isCreatedLocally -> add("NEW")
                                        file.isInline -> add("INLINE")
                                        else -> add("EXT")
                                    }
                                    if (file.sizeBytes > 0) add(PageExtractors.formatBytes(file.sizeBytes.toInt()))
                                }.joinToString(" • ")
                                Text(
                                    text = "$meta  •  ${file.path}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                Icons.Outlined.ChevronRight,
                                contentDescription = "Open ${file.name}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateCodebaseFileDialog(
    onDismiss: () -> Unit,
    onCreate: (fileName: String, kind: CodebaseFileKind, initialContent: String) -> Unit,
) {
    var fileName by remember { mutableStateOf("custom.js") }
    val detected = remember(fileName) { MultiLangCodeInjector.detectLanguageFromFileName(fileName) }
    val kind = detected.first
    val runtimeInfo = remember(fileName, kind) { MultiLangCodeInjector.runtimeLabel(fileName, kind) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "New Website Code File",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pick any language preset or enter any filename & extension:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MultiLangCodeInjector.newFilePresets.forEach { (presetName, chipLabel, _) ->
                        AssistChip(
                            onClick = { fileName = presetName },
                            label = { Text(chipLabel) },
                            modifier = Modifier.testTag("new_file_preset_${chipLabel.lowercase()}"),
                        )
                    }
                }
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    label = { Text("File name") },
                    placeholder = { Text("e.g. app.js, theme.css, widget.html, api.py") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_file_name_input"),
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "${kind.label} • $runtimeInfo",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = if (MultiLangCodeInjector.isBrowserExecutable(fileName, kind)) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("new_file_cancel_button"),
            ) {
                Text("Cancel")
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeName = fileName.trim().ifBlank { "custom.js" }
                    val finalKind = MultiLangCodeInjector.detectLanguageFromFileName(safeName).first
                    val starter = MultiLangCodeInjector.starterCodeFor(finalKind, safeName)
                    onCreate(safeName, finalKind, starter)
                },
                enabled = fileName.isNotBlank(),
                modifier = Modifier.testTag("new_file_create_button"),
            ) {
                Text("Create & Open")
            }
        },
    )
}
