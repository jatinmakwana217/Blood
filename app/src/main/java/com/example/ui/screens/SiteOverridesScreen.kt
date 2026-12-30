package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Css
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Javascript
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.browser.SiteOverridesInjector
import com.example.data.local.SiteOverrideEntity
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteOverridesScreen(
    overrides: List<SiteOverrideEntity>,
    currentHost: String,
    onSaveOverride: (id: Long, name: String, hostPattern: String, kind: String, content: String, enabled: Boolean) -> Unit,
    onToggleOverride: (id: Long, enabled: Boolean) -> Unit,
    onDeleteOverride: (id: Long) -> Unit,
    onApplyNow: () -> Unit,
    onBack: () -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var kindFilter by remember { mutableStateOf("ALL") }
    var editingRule by remember { mutableStateOf<SiteOverrideEntity?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }

    val filteredOverrides by remember(overrides, searchQuery, kindFilter) {
        derivedStateOf {
            overrides.filter { rule ->
                val matchesKind = kindFilter == "ALL" || rule.kind.equals(kindFilter, ignoreCase = true)
                val q = searchQuery.trim()
                val matchesQuery = q.isEmpty() ||
                    rule.name.contains(q, ignoreCase = true) ||
                    rule.hostPattern.contains(q, ignoreCase = true) ||
                    rule.content.contains(q, ignoreCase = true)
                matchesKind && matchesQuery
            }
        }
    }

    val activeForCurrentHost = remember(overrides, currentHost) {
        if (currentHost.isBlank() || currentHost == "blood://home") {
            0
        } else {
            overrides.count { it.enabled && SiteOverridesInjector.matchesHost(it.hostPattern, currentHost) }
        }
    }

    BackHandler(onBack = onBack)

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
                        modifier = Modifier.testTag("overrides_back_button"),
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
                            text = "Site Overrides",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                        )
                        Text(
                            text = "${overrides.count { it.enabled }} active • $activeForCurrentHost match current site",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                actions = {
                    if (currentHost.isNotBlank() && currentHost != "blood://home") {
                        IconButton(
                            onClick = onApplyNow,
                            modifier = Modifier.testTag("overrides_apply_now_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PlayArrow,
                                contentDescription = "Apply matching rules to current page",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingRule = SiteOverrideEntity(
                        id = 0L,
                        name = "",
                        hostPattern = if (currentHost.isNotBlank() && currentHost != "blood://home") currentHost else "*",
                        kind = "CSS",
                        content = "",
                        enabled = true,
                    )
                    showEditorDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("overrides_add_fab"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Add site override rule",
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        placeholder = { Text("Search rules, domains, or code…") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.testTag("overrides_clear_search"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Clear search",
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("overrides_search_input"),
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("ALL" to "All (${overrides.size})", "CSS" to "CSS", "JS" to "JS").forEach { (key, label) ->
                            FilterChip(
                                selected = kindFilter == key,
                                onClick = { kindFilter = key },
                                label = { Text(label) },
                                modifier = Modifier.testTag("overrides_filter_${key.lowercase()}"),
                            )
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoFixHigh,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Starter Templates",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SiteOverridesInjector.starterTemplates.forEach { tpl ->
                                AssistChip(
                                    onClick = {
                                        editingRule = SiteOverrideEntity(
                                            id = 0L,
                                            name = tpl.name,
                                            hostPattern = if (currentHost.isNotBlank() && currentHost != "blood://home") currentHost else tpl.hostPattern,
                                            kind = tpl.kind,
                                            content = tpl.content,
                                            enabled = true,
                                        )
                                        showEditorDialog = true
                                    },
                                    label = { Text("${tpl.kind} • ${tpl.name}") },
                                    modifier = Modifier.testTag(
                                        "override_template_${tpl.name.lowercase().replace(" ", "_")}",
                                    ),
                                )
                            }
                        }
                    }
                }

                if (filteredOverrides.isEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = if (overrides.isEmpty()) "No Persistent Rules Yet" else "No Matching Rules",
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                )
                                Text(
                                    text = "Custom CSS and JS rules auto-inject every time you visit a matching domain. Tap + or pick a starter template above.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(filteredOverrides, key = { it.id }) { rule ->
                        val matchesCurrent = currentHost.isNotBlank() &&
                            currentHost != "blood://home" &&
                            SiteOverridesInjector.matchesHost(rule.hostPattern, currentHost)
                        SiteOverrideCard(
                            rule = rule,
                            matchesCurrentHost = matchesCurrent,
                            onToggle = { enabled -> onToggleOverride(rule.id, enabled) },
                            onEdit = {
                                editingRule = rule
                                showEditorDialog = true
                            },
                            onDuplicate = {
                                editingRule = rule.copy(id = 0L, name = "${rule.name} (copy)")
                                showEditorDialog = true
                            },
                            onDelete = { onDeleteOverride(rule.id) },
                        )
                    }
                }
            }
        }
    }

    if (showEditorDialog) {
        val initial = editingRule ?: SiteOverrideEntity(
            id = 0L,
            name = "",
            hostPattern = "*",
            kind = "CSS",
            content = "",
            enabled = true,
        )
        OverrideEditorDialog(
            initial = initial,
            currentHost = currentHost,
            onDismiss = { showEditorDialog = false },
            onSave = { name, hostPattern, kind, content, enabled ->
                onSaveOverride(initial.id, name, hostPattern, kind, content, enabled)
                showEditorDialog = false
            },
        )
    }
}

@Composable
private fun SiteOverrideCard(
    rule: SiteOverrideEntity,
    matchesCurrentHost: Boolean,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    val isCss = rule.kind.equals("CSS", ignoreCase = true)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (matchesCurrentHost && rule.enabled) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("override_card_${rule.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = if (isCss) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer
                        },
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = if (isCss) Icons.Outlined.Css else Icons.Outlined.Javascript,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (isCss) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                },
                            )
                            Text(
                                text = if (isCss) "CSS" else "JS",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isCss) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                },
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = rule.name.ifBlank { "Untitled Rule" },
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = rule.hostPattern,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (matchesCurrentHost) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(6.dp),
                                ) {
                                    Text(
                                        text = "ACTIVE HERE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                Switch(
                    checked = rule.enabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier.testTag("override_toggle_${rule.id}"),
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = rule.content.lines().take(3).joinToString("\n").trim(),
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(10.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("override_edit_${rule.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Edit")
                }
                IconButton(
                    onClick = onDuplicate,
                    modifier = Modifier.testTag("override_dup_${rule.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Duplicate rule",
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("override_delete_${rule.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete rule",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun OverrideEditorDialog(
    initial: SiteOverrideEntity,
    currentHost: String,
    onDismiss: () -> Unit,
    onSave: (name: String, hostPattern: String, kind: String, content: String, enabled: Boolean) -> Unit,
) {
    var name by remember(initial) { mutableStateOf(initial.name) }
    var hostPattern by remember(initial) { mutableStateOf(initial.hostPattern.ifBlank { "*" }) }
    var kind by remember(initial) { mutableStateOf(initial.kind.uppercase().takeIf { it == "CSS" || it == "JS" } ?: "CSS") }
    var content by remember(initial) { mutableStateOf(initial.content) }
    var enabled by remember(initial) { mutableStateOf(initial.enabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .widthIn(max = 680.dp),
        title = {
            Text(
                text = if (initial.id == 0L) "New Site Override" else "Edit Site Override",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Rule Name") },
                    singleLine = true,
                    placeholder = { Text("e.g. Compact Header") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("override_dialog_name"),
                )

                OutlinedTextField(
                    value = hostPattern,
                    onValueChange = { hostPattern = it },
                    label = { Text("Host Pattern (* for all sites)") },
                    singleLine = true,
                    placeholder = { Text("example.com or *") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("override_dialog_host"),
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AssistChip(
                        onClick = { hostPattern = "*" },
                        label = { Text("All sites (*)") },
                        modifier = Modifier.testTag("override_dialog_host_all"),
                    )
                    if (currentHost.isNotBlank() && currentHost != "blood://home") {
                        AssistChip(
                            onClick = { hostPattern = currentHost },
                            label = { Text(currentHost) },
                            modifier = Modifier.testTag("override_dialog_host_current"),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = kind == "CSS",
                            onClick = { kind = "CSS" },
                            label = { Text("CSS Styles") },
                            modifier = Modifier.testTag("override_dialog_kind_css"),
                        )
                        FilterChip(
                            selected = kind == "JS",
                            onClick = { kind = "JS" },
                            label = { Text("JS Userscript") },
                            modifier = Modifier.testTag("override_dialog_kind_js"),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("On", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.width(6.dp))
                        Switch(
                            checked = enabled,
                            onCheckedChange = { enabled = it },
                            modifier = Modifier.testTag("override_dialog_enabled"),
                        )
                    }
                }

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text(if (kind == "CSS") "CSS Code" else "JavaScript Code") },
                    placeholder = {
                        Text(
                            if (kind == "CSS") "body { font-size: 16px !important; }"
                            else "console.log('Loaded on ' + location.host);",
                        )
                    },
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 300.dp)
                        .testTag("override_dialog_code"),
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("override_dialog_cancel"),
            ) {
                Text("Cancel")
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeName = name.trim().ifBlank { "$kind Rule ($hostPattern)" }
                    val safeHost = SiteOverridesInjector.normalizePattern(hostPattern)
                    onSave(safeName, safeHost, kind, content, enabled)
                },
                enabled = content.isNotBlank(),
                modifier = Modifier.testTag("override_dialog_save"),
            ) {
                Text("Save Rule")
            }
        },
    )
}
