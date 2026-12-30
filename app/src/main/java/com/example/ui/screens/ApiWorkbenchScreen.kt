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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.browser.ApiWorkbenchEngine
import com.example.browser.PageDbEditorJs
import com.example.browser.PageExtractors
import com.example.model.ApiRequestState
import com.example.model.ApiResponseState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApiWorkbenchScreen(
    request: ApiRequestState,
    response: ApiResponseState?,
    currentPageUrl: String,
    onUpdateRequest: (ApiRequestState) -> Unit,
    onSendRequest: () -> Unit,
    onCopy: (String, String) -> Unit,
    onExportResponse: (String, String) -> Unit,
    onBack: () -> Unit,
) {
    var showHeadersSection by remember { mutableStateOf(false) }
    var responseTab by remember { mutableIntStateOf(0) }
    val showBodyEditor = request.method in setOf("POST", "PUT", "PATCH", "DELETE")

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
                        modifier = Modifier.testTag("api_tester_back_button"),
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
                            text = "API Workbench",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                        )
                        Text(
                            text = "Live HTTP / REST request tester",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 780.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                ApiWorkbenchEngine.supportedMethods.forEach { method ->
                                    FilterChip(
                                        selected = request.method == method,
                                        onClick = { onUpdateRequest(request.copy(method = method)) },
                                        label = {
                                            Text(
                                                text = method,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                            )
                                        },
                                        modifier = Modifier.testTag("api_method_${method.lowercase()}"),
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = request.url,
                                onValueChange = { onUpdateRequest(request.copy(url = it)) },
                                label = { Text("Request URL") },
                                placeholder = { Text("https://api.example.com/v1/items") },
                                singleLine = true,
                                textStyle = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 12.sp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("api_url_input"),
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (currentPageUrl.startsWith("http")) {
                                    AssistChip(
                                        onClick = { onUpdateRequest(request.copy(url = currentPageUrl)) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Language,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                        label = { Text("Use Page URL") },
                                        modifier = Modifier.testTag("api_use_page_url"),
                                    )
                                }
                                AssistChip(
                                    onClick = {
                                        onUpdateRequest(
                                            request.copy(
                                                method = "GET",
                                                url = "https://jsonplaceholder.typicode.com/todos/1",
                                                body = "",
                                            ),
                                        )
                                    },
                                    label = { Text("Sample GET") },
                                    modifier = Modifier.testTag("api_sample_get"),
                                )
                                AssistChip(
                                    onClick = {
                                        onUpdateRequest(
                                            request.copy(
                                                method = "POST",
                                                url = "https://jsonplaceholder.typicode.com/posts",
                                                body = "{\n  \"title\": \"blood-test\",\n  \"body\": \"hello\",\n  \"userId\": 1\n}",
                                            ),
                                        )
                                    },
                                    label = { Text("Sample POST") },
                                    modifier = Modifier.testTag("api_sample_post"),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                TextButton(
                                    onClick = { showHeadersSection = !showHeadersSection },
                                    modifier = Modifier.testTag("api_toggle_headers"),
                                ) {
                                    val count = ApiWorkbenchEngine.parseHeaders(request.headersText).size
                                    Text("Headers ($count)")
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = if (showHeadersSection) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Page cookies",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Switch(
                                        checked = request.includeBrowserCookies,
                                        onCheckedChange = {
                                            onUpdateRequest(request.copy(includeBrowserCookies = it))
                                        },
                                        modifier = Modifier.testTag("api_cookies_switch"),
                                    )
                                }
                            }

                            if (showHeadersSection) {
                                OutlinedTextField(
                                    value = request.headersText,
                                    onValueChange = { onUpdateRequest(request.copy(headersText = it)) },
                                    label = { Text("Headers (Key: Value per line)") },
                                    textStyle = TextStyle(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 84.dp, max = 180.dp)
                                        .testTag("api_headers_input"),
                                )
                            }

                            if (showBodyEditor) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "Request Body",
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                        TextButton(
                                            onClick = {
                                                onUpdateRequest(
                                                    request.copy(body = PageDbEditorJs.prettyPrintJsonIfValid(request.body)),
                                                )
                                            },
                                            modifier = Modifier.testTag("api_format_body"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.AutoFixHigh,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("Format JSON")
                                        }
                                    }
                                    OutlinedTextField(
                                        value = request.body,
                                        onValueChange = { onUpdateRequest(request.copy(body = it)) },
                                        placeholder = { Text("{\"key\": \"value\"}") },
                                        textStyle = TextStyle(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 12.sp,
                                            lineHeight = 18.sp,
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 100.dp, max = 220.dp)
                                            .testTag("api_body_input"),
                                    )
                                }
                            }

                            Button(
                                onClick = onSendRequest,
                                enabled = request.url.isNotBlank() && !request.isSending,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("api_send_button"),
                            ) {
                                if (request.isSending) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Sending…")
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Send ${request.method}")
                                }
                            }
                        }
                    }
                }

                if (response != null) {
                    item {
                        ApiResponseCard(
                            response = response,
                            selectedTab = responseTab,
                            onSelectTab = { responseTab = it },
                            onCopy = onCopy,
                            onExport = {
                                val fileName = "api_${request.method.lowercase()}_${System.currentTimeMillis()}.txt"
                                onExportResponse(fileName, response.body)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ApiResponseCard(
    response: ApiResponseState,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onCopy: (String, String) -> Unit,
    onExport: () -> Unit,
) {
    val statusColor = when {
        response.error != null || response.statusCode >= 400 -> MaterialTheme.colorScheme.error
        response.statusCode in 200..299 -> Color(0xFF10B981)
        response.statusCode in 300..399 -> Color(0xFFF59E0B)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("api_response_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        color = statusColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = if (response.error != null) "ERR" else "${response.statusCode} ${response.statusMessage}".trim(),
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "${response.durationMs} ms",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (response.byteSize > 0) {
                        Text(
                            text = PageExtractors.formatBytes(response.byteSize),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row {
                    IconButton(
                        onClick = { onCopy("API Response", response.body.ifBlank { response.error.orEmpty() }) },
                        modifier = Modifier.testTag("api_copy_response"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Copy response",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    if (response.body.isNotBlank()) {
                        IconButton(
                            onClick = onExport,
                            modifier = Modifier.testTag("api_export_response"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = "Export response",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            if (response.error != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = response.error,
                        style = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            } else {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { onSelectTab(0) },
                        text = { Text("Body") },
                        modifier = Modifier.testTag("api_response_tab_body"),
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { onSelectTab(1) },
                        text = { Text("Headers (${response.headers.size})") },
                        modifier = Modifier.testTag("api_response_tab_headers"),
                    )
                }

                if (selectedTab == 0) {
                    if (response.truncated) {
                        Text(
                            text = "Truncated to 250 KB for mobile memory safety.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(12.dp),
                        ) {
                            Text(
                                text = response.body.ifBlank { "(empty body)" },
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.5.sp,
                                    lineHeight = 17.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        response.headers.forEachIndexed { idx, hdr ->
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = hdr.key,
                                    style = TextStyle(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = hdr.value,
                                    style = TextStyle(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (idx < response.headers.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(top = 6.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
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
