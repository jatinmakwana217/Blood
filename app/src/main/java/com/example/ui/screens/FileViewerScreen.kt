package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.browser.ExportUtils
import com.example.files.FileInspector
import com.example.model.FileKind
import com.example.model.OpenedFile
import com.example.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileViewerScreen(
    file: OpenedFile?,
    onBack: () -> Unit,
    onRenderHtmlInBrowser: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var showIntegrityDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("file_viewer_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = file?.displayName ?: "File Viewer",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (file != null) {
                            Text(
                                text = "${file.kind.badge} • ${FileInspector.formatFileSize(file.sizeBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                },
                actions = {
                    if (file != null) {
                        if (file.integrity.sha256.isNotBlank()) {
                            IconButton(
                                onClick = { showIntegrityDialog = true },
                                modifier = Modifier.testTag("file_integrity_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.VerifiedUser,
                                    contentDescription = "File integrity and hashes",
                                    tint = if (file.integrity.signatureWarning.isNotBlank()) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.secondary
                                    },
                                )
                            }
                        }
                        if (!file.textContent.isNullOrEmpty()) {
                            IconButton(
                                onClick = {
                                    ExportUtils.copyToClipboard(context, file.displayName, file.textContent)
                                    onToast("Copied file contents")
                                },
                                modifier = Modifier.testTag("file_copy_button"),
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy text")
                            }
                        }
                        IconButton(
                            onClick = {
                                if (!FileInspector.shareFile(context, file)) {
                                    onToast("Could not share file")
                                }
                            },
                            modifier = Modifier.testTag("file_share_button"),
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share file")
                        }
                        IconButton(
                            onClick = {
                                if (!FileInspector.openExternally(context, file)) {
                                    onToast("No external app found for this file type")
                                }
                            },
                            modifier = Modifier.testTag("file_open_external_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Open with app")
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
                file == null || file.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
                file.kind == FileKind.VIDEO -> {
                    InAppVideoPlayer(
                        uriString = file.uriString,
                        onOpenExternal = { FileInspector.openExternally(context, file) },
                    )
                }
                file.kind == FileKind.IMAGE -> {
                    InAppPhotoViewer(
                        uriString = file.uriString,
                        displayName = file.displayName,
                    )
                }
                file.kind == FileKind.AUDIO -> {
                    InAppAudioPlayer(
                        uriString = file.uriString,
                        displayName = file.displayName,
                        onOpenExternal = { FileInspector.openExternally(context, file) },
                    )
                }
                file.kind == FileKind.APK || file.kind == FileKind.ARCHIVE -> {
                    ApkAndArchiveInspector(
                        file = file,
                        onCopy = { label, value ->
                            ExportUtils.copyToClipboard(context, label, value)
                            onToast("Copied $label")
                        },
                        onOpenExternal = {
                            if (!FileInspector.openExternally(context, file)) {
                                onToast("No app installed to open ${file.mimeType}")
                            }
                        },
                        onShare = { FileInspector.shareFile(context, file) },
                    )
                }
                file.kind == FileKind.PDF -> {
                    if (file.isRemote) {
                        BinaryFileInspector(
                            file = file,
                            onCopy = { label, value ->
                                ExportUtils.copyToClipboard(context, label, value)
                                onToast("Copied $label")
                            },
                            onOpenExternal = { FileInspector.openExternally(context, file) },
                            onShare = { FileInspector.shareFile(context, file) },
                            onRenderHtml = null,
                        )
                    } else {
                        InAppPdfViewer(
                            uriString = file.uriString,
                            onOpenExternal = { FileInspector.openExternally(context, file) },
                        )
                    }
                }
                file.kind == FileKind.HTML || file.kind == FileKind.JSON ||
                    file.kind == FileKind.MARKDOWN || file.kind == FileKind.TEXT -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                    ) {
                        if (file.kind == FileKind.HTML && !file.textContent.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = file.mimeType,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Button(
                                        onClick = { onRenderHtmlInBrowser(file.textContent) },
                                        modifier = Modifier.testTag("render_html_button"),
                                    ) {
                                        Icon(Icons.Outlined.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Render in browser")
                                    }
                                }
                            }
                        }
                        SelectionContainer {
                            Text(
                                text = file.textContent ?: file.errorMessage ?: "Empty file",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 19.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .horizontalScroll(rememberScrollState())
                                    .padding(16.dp)
                                    .testTag("file_text_content"),
                            )
                        }
                    }
                }
                else -> {
                    BinaryFileInspector(
                        file = file,
                        onCopy = { label, value ->
                            ExportUtils.copyToClipboard(context, label, value)
                            onToast("Copied $label")
                        },
                        onOpenExternal = {
                            if (!FileInspector.openExternally(context, file)) {
                                onToast("No app installed to open ${file.mimeType}")
                            }
                        },
                        onShare = { FileInspector.shareFile(context, file) },
                        onRenderHtml = null,
                    )
                }
            }
        }
    }

    if (showIntegrityDialog && file != null) {
        AlertDialog(
            onDismissRequest = { showIntegrityDialog = false },
            title = { Text(file.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                FileIntegrityCard(
                    integrity = file.integrity,
                    onCopy = { label, value ->
                        ExportUtils.copyToClipboard(context, label, value)
                        onToast("Copied $label")
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = { showIntegrityDialog = false }) { Text("Close") }
            },
        )
    }
}

@Composable
private fun BinaryFileInspector(
    file: OpenedFile,
    onCopy: (String, String) -> Unit,
    onOpenExternal: () -> Unit,
    onShare: () -> Unit,
    onRenderHtml: (() -> Unit)?,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(52.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.InsertDriveFile,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = file.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = file.mimeType,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetaPill("Size", FileInspector.formatFileSize(file.sizeBytes), Modifier.weight(1f))
                    MetaPill("Type", file.kind.badge, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onOpenExternal,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open with")
                    }
                    OutlinedButton(
                        onClick = onShare,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share")
                    }
                }
                if (onRenderHtml != null) {
                    Button(onClick = onRenderHtml, modifier = Modifier.fillMaxWidth()) {
                        Text("Render in browser")
                    }
                }
            }
        }

        FileIntegrityCard(integrity = file.integrity, onCopy = onCopy)

        if (!file.hexPreview.isNullOrBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Binary Header Preview (Hex)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SelectionContainer {
                        Text(
                            text = file.hexPreview,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                lineHeight = 17.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(14.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
