package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.model.SelectedDomElement
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily

@Composable
internal fun ElementAttributesTab(
    element: SelectedDomElement,
    onApplyAttr: (String, String) -> Unit,
    onRemoveAttr: (String) -> Unit,
    onUnlockElement: () -> Unit,
) {
    var editingPair by remember(element.selector) { mutableStateOf<Pair<String, String>?>(null) }
    var isNewAttr by remember(element.selector) { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = {
                    isNewAttr = true
                    editingPair = "" to ""
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("editor_add_attr_button"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Attr")
            }
            FilledTonalButton(
                onClick = onUnlockElement,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("editor_unlock_element_button"),
            ) {
                Icon(Icons.Outlined.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (element.isDisabled) "Unlock" else "Force Enable")
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (element.attributes.isEmpty()) {
                Text(
                    text = "No attributes on this element. Tap Add Attr to set id, class, value, data-*, etc.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp),
                )
            } else {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    element.attributes.forEachIndexed { idx, attr ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = attr.key,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = attr.value.ifBlank { "(boolean / empty)" },
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = {
                                    isNewAttr = false
                                    editingPair = attr.key to attr.value
                                },
                            ) {
                                Icon(
                                    Icons.Outlined.Edit,
                                    contentDescription = "Edit attribute ${attr.key}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = { onRemoveAttr(attr.key) },
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "Remove attribute ${attr.key}",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        if (idx < element.attributes.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
    }

    val target = editingPair
    if (target != null) {
        var name by remember(target) { mutableStateOf(target.first) }
        var value by remember(target) { mutableStateOf(target.second) }
        AlertDialog(
            onDismissRequest = { editingPair = null },
            title = {
                Text(
                    text = if (isNewAttr) "Add HTML Attribute" else "Edit '${target.first}'",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = SpaceGroteskFamily),
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Attribute name") },
                        placeholder = { Text("data-role, id, class, value…") },
                        singleLine = true,
                        enabled = isNewAttr,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = value,
                        onValueChange = { value = it },
                        label = { Text("Value") },
                        minLines = 2,
                        maxLines = 6,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onApplyAttr(name.trim(), value)
                        editingPair = null
                    },
                    enabled = name.isNotBlank(),
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPair = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
internal fun InsertHtmlCard(
    onInsertHtml: (position: String, html: String) -> Unit,
) {
    var position by remember { mutableStateOf("afterend") }
    var snippet by remember { mutableStateOf("<div style=\"padding:12px;background:#1E293B;color:#fff;border-radius:8px;\">New Block</div>") }

    val positions = listOf(
        "beforebegin" to "Before",
        "afterbegin" to "Start",
        "beforeend" to "End",
        "afterend" to "After",
    )
    val templates = listOf(
        "Div" to "<div style=\"padding:12px;background:#1E293B;color:#fff;border-radius:8px;\">New Block</div>",
        "Button" to "<button style=\"padding:10px 16px;background:#F43F5E;color:#fff;border:none;border-radius:8px;\">Action</button>",
        "Input" to "<input type=\"text\" placeholder=\"Enter value\" style=\"padding:8px;border-radius:6px;\" />",
        "Link" to "<a href=\"https://example.com\" style=\"color:#38BDF8;\">New Link</a>",
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Insert New HTML Element",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.primary,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                positions.forEach { (posKey, label) ->
                    FilterChip(
                        selected = position == posKey,
                        onClick = { position = posKey },
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                templates.forEach { (label, html) ->
                    TextButton(onClick = { snippet = html }) {
                        Text("+ $label", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            OutlinedTextField(
                value = snippet,
                onValueChange = { snippet = it },
                label = { Text("HTML to insert") },
                minLines = 2,
                maxLines = 5,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                modifier = Modifier.fillMaxWidth(),
            )
            FilledTonalButton(
                onClick = { onInsertHtml(position, snippet) },
                enabled = snippet.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("editor_insert_html_button"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Insert Element")
            }
        }
    }
}
