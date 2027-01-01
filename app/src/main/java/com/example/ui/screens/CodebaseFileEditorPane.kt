package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WrapText
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.browser.MultiLangCodeInjector
import com.example.browser.PageExtractors
import com.example.browser.SiteCodebaseEngine
import com.example.model.CodebaseFileEntry
import com.example.model.CodebaseFileKind
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily

@Composable
internal fun CodebaseFileEditorPane(
    file: CodebaseFileEntry,
    onUpdateDraft: (String) -> Unit,
    onApplyLive: (String) -> Unit,
    onSaveAsOverride: (String) -> Unit,
    onRevert: () -> Unit,
    onCopy: (String, String) -> Unit,
    onExport: (CodebaseFileEntry, String) -> Unit,
    onOpenAssetUrl: (String) -> Unit,
    onDownloadAssetUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var draft by remember(file.id, file.isLoaded, file.originalContent) {
        mutableStateOf(file.content)
    }
    var showFind by remember(file.id) { mutableStateOf(false) }
    var findQuery by remember(file.id) { mutableStateOf("") }
    var replaceQuery by remember(file.id) { mutableStateOf("") }
    var wrapLines by remember { mutableStateOf(true) }

    val lineCount = remember(draft) { draft.count { it == '\n' } + 1 }
    val matchCount = remember(draft, findQuery) {
        val q = findQuery.trim()
        if (q.isEmpty()) 0 else draft.split('\n').count { it.contains(q, ignoreCase = true) }
    }
    val canRunLive = remember(file.name, file.kind) {
        MultiLangCodeInjector.isBrowserExecutable(file.name, file.kind)
    }
    val runtimeHint = remember(file.name, file.kind) {
        MultiLangCodeInjector.runtimeLabel(file.name, file.kind)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
    ) {
        // File header
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = file.kind.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        text = file.name,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (file.isModified) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                        ) {
                            Text(
                                text = "MODIFIED",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
                Text(
                    text = buildString {
                        append(file.path)
                        if (file.kind != CodebaseFileKind.ASSET && file.isLoaded) {
                            append(" • $lineCount line(s) • ${PageExtractors.formatBytes(draft.length)}")
                        } else if (file.sizeBytes > 0) {
                            append(" • ${PageExtractors.formatBytes(file.sizeBytes.toInt())}")
                        }
                        append(" • $runtimeHint")
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        when {
            file.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text("Loading ${file.name}…", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            file.error != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Could not load file",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = SpaceGroteskFamily),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Text(
                                text = file.error,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
            }

            file.kind == CodebaseFileKind.ASSET -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Asset URL",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = SpaceGroteskFamily),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = file.url,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { onOpenAssetUrl(file.url) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open")
                        }
                        FilledTonalButton(
                            onClick = { onDownloadAssetUrl(file.url) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Download")
                        }
                    }
                    FilledTonalButton(
                        onClick = { onCopy("Asset URL", file.url) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Asset URL")
                    }
                }
            }

            else -> {
                // Action Toolbar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (canRunLive) {
                        Button(
                            onClick = { onApplyLive(draft) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("codebase_apply_live_button"),
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (file.isCreatedLocally) "Inject Live" else "Apply Live")
                        }
                    }
                    if (file.kind == CodebaseFileKind.CSS || file.kind == CodebaseFileKind.JS) {
                        FilledTonalButton(
                            onClick = { onSaveAsOverride(draft) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("codebase_save_rule_button"),
                        ) {
                            Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save Rule")
                        }
                    }
                    FilledTonalButton(
                        onClick = {
                            val formatted = SiteCodebaseEngine.prettifyCode(file.kind, draft)
                            draft = formatted
                            onUpdateDraft(formatted)
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("codebase_format_button"),
                    ) {
                        Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Format")
                    }
                    IconButton(onClick = { showFind = !showFind }) {
                        Icon(
                            Icons.Outlined.Search,
                            contentDescription = "Find in file",
                            tint = if (showFind) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    IconButton(onClick = { wrapLines = !wrapLines }) {
                        Icon(
                            Icons.Outlined.WrapText,
                            contentDescription = "Toggle line wrap",
                            tint = if (wrapLines) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (file.isModified || draft != file.originalContent) {
                        IconButton(
                            onClick = {
                                draft = file.originalContent
                                onRevert()
                            },
                            modifier = Modifier.testTag("codebase_revert_button"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Revert file changes",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    IconButton(onClick = { onCopy(file.name, draft) }) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy file code")
                    }
                    IconButton(onClick = { onExport(file, draft) }) {
                        Icon(Icons.Outlined.Share, contentDescription = "Export file")
                    }
                }

                AnimatedVisibility(visible = showFind) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = findQuery,
                                onValueChange = { findQuery = it },
                                singleLine = true,
                                placeholder = { Text("Find inside ${file.name}…") },
                                trailingIcon = {
                                    if (findQuery.isNotEmpty()) {
                                        IconButton(onClick = { findQuery = "" }) {
                                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("codebase_find_input"),
                            )
                            if (findQuery.isNotBlank()) {
                                Text(
                                    text = "$matchCount line(s)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = replaceQuery,
                                onValueChange = { replaceQuery = it },
                                singleLine = true,
                                placeholder = { Text("Replace with…") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("codebase_replace_input"),
                            )
                            FilledTonalButton(
                                onClick = {
                                    if (findQuery.isNotEmpty()) {
                                        val updated = draft.replace(findQuery, replaceQuery, ignoreCase = false)
                                        draft = updated
                                        onUpdateDraft(updated)
                                    }
                                },
                                enabled = findQuery.isNotEmpty(),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("codebase_replace_all_button"),
                            ) {
                                Text("Replace All")
                            }
                        }
                    }
                }

                if (findQuery.isNotBlank()) {
                    val matchingLines = remember(draft, findQuery) {
                        val q = findQuery.trim()
                        draft.lines()
                            .mapIndexedNotNull { idx, line ->
                                if (line.contains(q, ignoreCase = true)) "${idx + 1}: $line" else null
                            }
                            .take(60)
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 8.dp),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = if (matchingLines.isEmpty()) "No matching lines." else "Matches (first ${matchingLines.size}):",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                            matchingLines.take(8).forEach { ln ->
                                Text(
                                    text = ln,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Editable Code Surface with synchronized line numbers gutter
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                ) {
                    val vScroll = rememberScrollState()
                    val hScroll = rememberScrollState()
                    val lineNumbersText = remember(lineCount) {
                        if (lineCount <= 2500) {
                            (1..lineCount).joinToString("\n")
                        } else {
                            (1..2500).joinToString("\n") + "\n…"
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(vScroll),
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Text(
                                text = lineNumbersText,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.padding(start = 8.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                            )
                        }
                        VerticalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        )
                        val editorModifier = if (wrapLines) {
                            Modifier
                                .weight(1f)
                                .padding(12.dp)
                        } else {
                            Modifier
                                .weight(1f)
                                .horizontalScroll(hScroll)
                                .padding(12.dp)
                        }
                        BasicTextField(
                            value = draft,
                            onValueChange = {
                                draft = it
                                onUpdateDraft(it)
                            },
                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = editorModifier.testTag("codebase_editor_textfield"),
                        )
                    }
                }
            }
        }
    }
}
