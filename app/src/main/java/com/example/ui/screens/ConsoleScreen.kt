package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Cookie
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.UnfoldLess
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.heightIn
import com.example.browser.MultiLangCodeInjector
import com.example.model.BrowserTab
import com.example.model.ConsoleLanguage
import com.example.model.ConsoleLevel
import com.example.model.ConsoleLogEntry
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SyntaxKey
import com.example.ui.theme.SyntaxNumber
import com.example.ui.theme.SyntaxString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsoleScreen(
    tab: BrowserTab,
    logs: List<ConsoleLogEntry>,
    cookieHeader: String,
    onRunJs: (String) -> Unit,
    onRunCode: (ConsoleLanguage, String) -> Unit = { _, code -> onRunJs(code) },
    onOpenCodebase: (() -> Unit)? = null,
    onClearLogs: () -> Unit,
    onCopyLogs: (String) -> Unit,
    onRefreshCookies: () -> String,
    onClearCookies: () -> Unit,
    onCopyCookies: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var filterMode by remember { mutableStateOf("ALL") }
    var selectedLang by remember { mutableStateOf(ConsoleLanguage.JS) }
    var expandEditor by remember { mutableStateOf(false) }
    var jsInput by remember { mutableStateOf("") }
    var currentCookies by remember(tab.id, cookieHeader) { mutableStateOf(cookieHeader) }

    val filteredLogs = remember(logs, filterMode) {
        when (filterMode) {
            "ERR" -> logs.filter { it.level == ConsoleLevel.ERROR }
            "WARN" -> logs.filter { it.level == ConsoleLevel.WARN }
            "LOG" -> logs.filter {
                it.level == ConsoleLevel.LOG ||
                    it.level == ConsoleLevel.INFO ||
                    it.level == ConsoleLevel.EVAL ||
                    it.level == ConsoleLevel.RESULT
            }
            else -> logs
        }
    }

    val errorCount = remember(logs) { logs.count { it.level == ConsoleLevel.ERROR } }
    val warnCount = remember(logs) { logs.count { it.level == ConsoleLevel.WARN } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("console_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Column {
                        Text("DevTools Console", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = tab.displayHost,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                actions = {
                    if (onOpenCodebase != null && !tab.isHome) {
                        IconButton(
                            onClick = onOpenCodebase,
                            modifier = Modifier.testTag("console_open_codebase_button"),
                        ) {
                            Icon(
                                Icons.Outlined.Code,
                                contentDescription = "Open full site codebase files",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    if (selectedTabIndex == 0) {
                        IconButton(
                            onClick = {
                                val text = logs.joinToString("\n") { "[${it.level.name}] ${it.message}" }
                                if (text.isNotBlank()) onCopyLogs(text)
                            },
                            enabled = logs.isNotEmpty(),
                            modifier = Modifier.testTag("console_copy_button"),
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy logs")
                        }
                        IconButton(
                            onClick = onClearLogs,
                            enabled = logs.isNotEmpty(),
                            modifier = Modifier.testTag("console_clear_button"),
                        ) {
                            Icon(Icons.Outlined.DeleteSweep, contentDescription = "Clear console")
                        }
                    } else {
                        IconButton(
                            onClick = { currentCookies = onRefreshCookies() },
                            modifier = Modifier.testTag("cookies_refresh_button"),
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Refresh cookies")
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (selectedTabIndex == 0) {
                val quickSnippets = remember(selectedLang) {
                    MultiLangCodeInjector.quickSnippetsFor(selectedLang)
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding(),
                ) {
                    Column {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        // Multi-language mode selector strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ConsoleLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = selectedLang == lang,
                                    onClick = { selectedLang = lang },
                                    label = {
                                        Text(
                                            text = lang.label,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    },
                                    modifier = Modifier.testTag("console_lang_${lang.name.lowercase()}"),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            quickSnippets.forEach { snippet ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.clickable { jsInput = snippet },
                                ) {
                                    Text(
                                        text = snippet.replace("\n", " ").take(42),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 8.dp, end = 6.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            IconButton(
                                onClick = { expandEditor = !expandEditor },
                                modifier = Modifier.testTag("console_toggle_multiline"),
                            ) {
                                Icon(
                                    imageVector = if (expandEditor) Icons.Outlined.UnfoldLess else Icons.Outlined.UnfoldMore,
                                    contentDescription = if (expandEditor) "Compact editor" else "Expand multi-line editor",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp, max = if (expandEditor) 180.dp else 64.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = if (expandEditor) Alignment.Top else Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = selectedLang.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                        if (jsInput.isEmpty()) {
                                            Text(
                                                text = selectedLang.placeholder,
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        BasicTextField(
                                            value = jsInput,
                                            onValueChange = { jsInput = it },
                                            singleLine = !expandEditor,
                                            maxLines = if (expandEditor) 8 else 1,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            ),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            keyboardOptions = KeyboardOptions(
                                                imeAction = if (expandEditor) ImeAction.Default else ImeAction.Send,
                                            ),
                                            keyboardActions = KeyboardActions(
                                                onSend = {
                                                    if (jsInput.isNotBlank()) {
                                                        onRunCode(selectedLang, jsInput)
                                                        jsInput = ""
                                                    }
                                                },
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("console_js_input"),
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(
                                onClick = {
                                    if (jsInput.isNotBlank()) {
                                        onRunCode(selectedLang, jsInput)
                                        jsInput = ""
                                    }
                                },
                                modifier = Modifier.testTag("console_js_run_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Run ${selectedLang.label} code",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            PrimaryTabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.surface,
            ) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = { Text("Console (${logs.size})") },
                    modifier = Modifier.testTag("console_tab_logs"),
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = {
                        selectedTabIndex = 1
                        currentCookies = onRefreshCookies()
                    },
                    text = { Text("Cookies") },
                    modifier = Modifier.testTag("console_tab_cookies"),
                )
            }

            if (selectedTabIndex == 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = filterMode == "ALL",
                        onClick = { filterMode = "ALL" },
                        label = { Text("All (${logs.size})") },
                    )
                    FilterChip(
                        selected = filterMode == "ERR",
                        onClick = { filterMode = "ERR" },
                        label = { Text("Errors ($errorCount)") },
                    )
                    FilterChip(
                        selected = filterMode == "WARN",
                        onClick = { filterMode = "WARN" },
                        label = { Text("Warn ($warnCount)") },
                    )
                    FilterChip(
                        selected = filterMode == "LOG",
                        onClick = { filterMode = "LOG" },
                        label = { Text("Log & REPL") },
                    )
                }

                if (filteredLogs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Terminal,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(38.dp),
                            )
                            Text("No console output yet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Live console.log messages and JavaScript REPL evaluations appear here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    SelectionContainer {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("console_logs_list"),
                        ) {
                            items(filteredLogs, key = { it.id }) { entry ->
                                ConsoleEntryRow(entry = entry)
                            }
                        }
                    }
                }
            } else {
                CookiesInspectorPane(
                    host = tab.displayHost,
                    cookieHeader = currentCookies,
                    isHome = tab.isHome,
                    onCopy = onCopyCookies,
                    onClear = {
                        onClearCookies()
                        currentCookies = onRefreshCookies()
                    },
                )
            }
        }
    }
}

@Composable
private fun ConsoleEntryRow(entry: ConsoleLogEntry) {
    val (badge, accent) = when (entry.level) {
        ConsoleLevel.ERROR -> "ERR" to MaterialTheme.colorScheme.error
        ConsoleLevel.WARN -> "WRN" to SyntaxNumber
        ConsoleLevel.INFO -> "INF" to SyntaxKey
        ConsoleLevel.LOG -> "LOG" to MaterialTheme.colorScheme.onSurfaceVariant
        ConsoleLevel.EVAL -> "JS>" to MaterialTheme.colorScheme.primary
        ConsoleLevel.RESULT -> "OUT" to SyntaxString
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (entry.level == ConsoleLevel.ERROR) {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (entry.level == ConsoleLevel.ERROR) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = accent.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                if (entry.source.isNotBlank()) {
                    Text(
                        text = if (entry.lineNumber > 0) "${entry.source}:${entry.lineNumber}" else entry.source,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                text = entry.message,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                ),
                color = if (entry.level == ConsoleLevel.RESULT) accent else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun CookiesInspectorPane(
    host: String,
    cookieHeader: String,
    isHome: Boolean,
    onCopy: (String) -> Unit,
    onClear: () -> Unit,
) {
    val parsed = remember(cookieHeader) {
        if (cookieHeader.isBlank()) {
            emptyList()
        } else {
            cookieHeader.split(';').mapNotNull { segment ->
                val trimmed = segment.trim()
                if (trimmed.isEmpty()) null
                else trimmed.substringBefore('=') to trimmed.substringAfter('=', "")
            }
        }
    }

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
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isHome) "No site open" else host,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${parsed.size} accessible cookies",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row {
                    TextButton(
                        onClick = { onCopy(cookieHeader) },
                        enabled = cookieHeader.isNotBlank(),
                        modifier = Modifier.testTag("cookies_copy_button"),
                    ) {
                        Text("Copy")
                    }
                    TextButton(
                        onClick = onClear,
                        enabled = !isHome && parsed.isNotEmpty(),
                        modifier = Modifier.testTag("cookies_clear_button"),
                    ) {
                        Text("Clear", color = if (!isHome && parsed.isNotEmpty()) MaterialTheme.colorScheme.error else Color.Unspecified)
                    }
                }
            }
        }

        if (parsed.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Cookie,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(38.dp),
                    )
                    Text("No accessible cookies", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (isHome) {
                            "Open a website to inspect or clear its cookies."
                        } else {
                            "This page has no non-HttpOnly cookies stored."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            SelectionContainer {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(parsed.size) { index ->
                        val (name, value) = parsed[index]
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    color = SyntaxKey,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = value.ifEmpty { "(empty)" },
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 4,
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
