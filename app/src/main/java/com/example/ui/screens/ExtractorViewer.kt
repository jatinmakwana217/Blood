package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.outlined.TextDecrease
import androidx.compose.material.icons.outlined.TextIncrease
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.browser.PageExtractors
import com.example.model.OutputMode
import com.example.model.PageTelemetry
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SyntaxAttr
import com.example.ui.theme.SyntaxComment
import com.example.ui.theme.SyntaxKey
import com.example.ui.theme.SyntaxNumber
import com.example.ui.theme.SyntaxString
import com.example.ui.theme.SyntaxTag

@Composable
fun ExtractorViewer(
    mode: OutputMode,
    content: String?,
    isExtracting: Boolean,
    telemetry: PageTelemetry,
    isSpeaking: Boolean,
    onToggleSpeak: () -> Unit,
    onRefresh: () -> Unit,
    onCopy: (String) -> Unit,
    onSave: () -> Unit,
    onShare: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isCodeMode = mode == OutputMode.HTML || mode == OutputMode.JSON
    var fontSizeSp by remember(mode) {
        mutableFloatStateOf(if (isCodeMode || mode == OutputMode.MARKDOWN) 12f else 16f)
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
    ) {
        // Telemetry & Export Action Bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TelemetryChip("${mode.cliVerb}")
                        if (telemetry.loadTimeMs > 0) {
                            TelemetryChip("${telemetry.loadTimeMs}ms")
                        }
                        val sizeBytes = content?.toByteArray(Charsets.UTF_8)?.size ?: telemetry.htmlBytes
                        if (sizeBytes > 0) {
                            TelemetryChip(PageExtractors.formatBytes(sizeBytes))
                        }
                        if (telemetry.domNodes > 0) {
                            TelemetryChip("${telemetry.domNodes} nodes")
                        }
                        if (telemetry.wordCount > 0 && (mode == OutputMode.MARKDOWN || mode == OutputMode.TEXT)) {
                            TelemetryChip("${telemetry.wordCount} words")
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("extract_refresh_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Re-extract",
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { content?.let(onCopy) },
                            enabled = !content.isNullOrBlank(),
                            modifier = Modifier.testTag("extract_copy_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = "Copy output",
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        IconButton(
                            onClick = onSave,
                            enabled = !content.isNullOrBlank(),
                            modifier = Modifier.testTag("extract_save_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BookmarkAdd,
                                contentDescription = "Save extract",
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(
                            onClick = { content?.let(onShare) },
                            enabled = !content.isNullOrBlank(),
                            modifier = Modifier.testTag("extract_share_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "Share extract file",
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                // Reader controls: font size stepper + TTS Read Aloud
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { fontSizeSp = (fontSizeSp - 1.5f).coerceAtLeast(11f) },
                            modifier = Modifier.testTag("extract_font_decrease"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.TextDecrease,
                                contentDescription = "Decrease font size",
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Text(
                            text = "${fontSizeSp.toInt()}sp",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        IconButton(
                            onClick = { fontSizeSp = (fontSizeSp + 1.5f).coerceAtMost(24f) },
                            modifier = Modifier.testTag("extract_font_increase"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.TextIncrease,
                                contentDescription = "Increase font size",
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }

                    if (mode == OutputMode.TEXT || mode == OutputMode.MARKDOWN) {
                        TextButton(
                            onClick = onToggleSpeak,
                            enabled = !content.isNullOrBlank(),
                            modifier = Modifier.testTag("extract_tts_button"),
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Outlined.StopCircle else Icons.Outlined.VolumeUp,
                                contentDescription = null,
                                tint = if (isSpeaking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isSpeaking) "Stop audio" else "Read aloud",
                                color = if (isSpeaking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        if (isExtracting || content == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(30.dp),
                    )
                    Text(
                        text = "Extracting ${mode.label} from live DOM…",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            val displayText = remember(content, mode) {
                val capped = if (content.length > 60_000) {
                    content.take(60_000) + "\n\n/* … truncated preview (Copy / Save / Share exports full ${PageExtractors.formatBytes(content.length)}) */"
                } else {
                    content
                }
                when (mode) {
                    OutputMode.HTML -> highlightHtml(capped)
                    OutputMode.JSON -> highlightJson(capped)
                    OutputMode.MARKDOWN -> highlightMarkdown(capped)
                    OutputMode.TEXT -> AnnotatedString(capped)
                    OutputMode.WEB -> AnnotatedString(capped)
                }
            }

            SelectionContainer {
                Text(
                    text = displayText,
                    style = if (isCodeMode || mode == OutputMode.MARKDOWN) {
                        MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.55f).sp,
                        )
                    } else {
                        MaterialTheme.typography.bodyLarge.copy(
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.55f).sp,
                        )
                    },
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .let { mod ->
                            if (isCodeMode) mod.horizontalScroll(rememberScrollState()) else mod
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("extract_content_text"),
                )
            }
        }
    }
}

@Composable
private fun TelemetryChip(text: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

private fun highlightHtml(source: String): AnnotatedString {
    val commentRegex = Regex("<!--[\\s\\S]*?-->")
    val tagRegex = Regex("</?[a-zA-Z0-9-]+|\\s[a-zA-Z0-9:-]+(?==)|=\"[^\"]*\"|/?>")
    return buildAnnotatedString {
        append(source)
        commentRegex.findAll(source).forEach { match ->
            addStyle(SpanStyle(color = SyntaxComment), match.range.first, match.range.last + 1)
        }
        tagRegex.findAll(source).forEach { match ->
            val token = match.value
            val color = when {
                token.startsWith("<") || token == ">" || token == "/>" -> SyntaxTag
                token.startsWith("=\"") -> SyntaxString
                else -> SyntaxAttr
            }
            addStyle(SpanStyle(color = color), match.range.first, match.range.last + 1)
        }
    }
}

private fun highlightJson(source: String): AnnotatedString {
    val keyRegex = Regex("\"([^\"\\\\]|\\\\.)*\"(?=\\s*:)")
    val stringRegex = Regex(":\\s*\"([^\"\\\\]|\\\\.)*\"")
    val numberBoolRegex = Regex(":\\s*(-?\\d+(\\.\\d+)?|true|false|null)\\b")
    return buildAnnotatedString {
        append(source)
        keyRegex.findAll(source).forEach { match ->
            addStyle(SpanStyle(color = SyntaxKey), match.range.first, match.range.last + 1)
        }
        stringRegex.findAll(source).forEach { match ->
            val quoteStart = match.value.indexOf('"')
            if (quoteStart >= 0) {
                addStyle(
                    SpanStyle(color = SyntaxString),
                    match.range.first + quoteStart,
                    match.range.last + 1,
                )
            }
        }
        numberBoolRegex.findAll(source).forEach { match ->
            val colonIdx = match.value.indexOf(':')
            if (colonIdx >= 0) {
                addStyle(
                    SpanStyle(color = SyntaxNumber),
                    match.range.first + colonIdx + 1,
                    match.range.last + 1,
                )
            }
        }
    }
}

private fun highlightMarkdown(source: String): AnnotatedString {
    return buildAnnotatedString {
        append(source)
        var cursor = 0
        source.lines().forEach { line ->
            val start = cursor
            val end = cursor + line.length
            when {
                line.startsWith("#") -> {
                    addStyle(
                        SpanStyle(color = SyntaxTag, fontWeight = FontWeight.Bold),
                        start,
                        end,
                    )
                }
                line.startsWith(">") -> {
                    addStyle(SpanStyle(color = SyntaxComment), start, end)
                }
                line.startsWith("```") -> {
                    addStyle(SpanStyle(color = SyntaxKey), start, end)
                }
                line.startsWith("- ") -> {
                    addStyle(SpanStyle(color = SyntaxNumber, fontWeight = FontWeight.Bold), start, start + 2)
                }
            }
            cursor = end + 1
        }
    }
}
