package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CssAutoSaveMode
import com.example.model.SelectedDomElement
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun EditModeFloatingBar(
    isDesignMode: Boolean,
    cssAutoSaveMode: CssAutoSaveMode = CssAutoSaveMode.GLOBAL,
    onCycleCssAutoSaveMode: () -> Unit = {},
    onOpenOverrides: () -> Unit = {},
    onToggleDesignMode: () -> Unit,
    onOpenCodebase: () -> Unit,
    onOpenReverseEngineer: () -> Unit,
    onOpenDbEditor: () -> Unit,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("edit_mode_floating_bar"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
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
                        imageVector = if (isDesignMode) Icons.Outlined.Keyboard else Icons.Outlined.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (isDesignMode) "Free-type ON — tap text to type" else "Edit Mode — tap any element",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TextButton(
                    onClick = onDone,
                    modifier = Modifier.testTag("edit_mode_done_button"),
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(
                    onClick = onOpenCodebase,
                    modifier = Modifier.testTag("edit_mode_codebase_button"),
                ) {
                    Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Codebase")
                }
                OutlinedBarChip(
                    icon = Icons.Outlined.AutoFixHigh,
                    label = "Auto: ${cssAutoSaveMode.shortLabel}",
                    onClick = onCycleCssAutoSaveMode,
                    testTag = "edit_mode_autosave_toggle",
                )
                OutlinedBarChip(
                    icon = Icons.Outlined.Code,
                    label = "CSS Rules",
                    onClick = onOpenOverrides,
                    testTag = "edit_mode_overrides_button",
                )
                OutlinedBarChip(
                    icon = Icons.Outlined.Storage,
                    label = "DB Editor",
                    onClick = onOpenDbEditor,
                    testTag = "edit_mode_db_editor_button",
                )
                OutlinedBarChip(
                    icon = Icons.Outlined.Radar,
                    label = "Reverse Eng.",
                    onClick = onOpenReverseEngineer,
                    testTag = "edit_mode_reverse_button",
                )
                OutlinedBarChip(
                    icon = Icons.Outlined.Keyboard,
                    label = if (isDesignMode) "Picker Mode" else "Free Type",
                    onClick = onToggleDesignMode,
                    testTag = "edit_mode_design_toggle",
                )
                OutlinedBarChip(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    label = "Undo",
                    onClick = onUndo,
                    testTag = "edit_mode_undo_button",
                )
                OutlinedBarChip(
                    icon = Icons.Outlined.Refresh,
                    label = "Reset",
                    onClick = onReset,
                    testTag = "edit_mode_reset_button",
                )
            }
        }
    }
}

@Composable
private fun OutlinedBarChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ElementEditorSheet(
    element: SelectedDomElement,
    cssAutoSaveMode: CssAutoSaveMode = CssAutoSaveMode.GLOBAL,
    onSelectCssAutoSaveMode: (CssAutoSaveMode) -> Unit = {},
    onOpenOverrides: () -> Unit = {},
    onCopySavedRuleCss: () -> Unit = {},
    onClearSavedRuleCss: () -> Unit = {},
    onApplyText: (String) -> Unit,
    onApplyInputValue: (String) -> Unit,
    onApplyHtml: (String) -> Unit,
    onApplyAttr: (String, String) -> Unit,
    onRemoveAttr: (String) -> Unit,
    onUnlockElement: () -> Unit,
    onInsertHtml: (position: String, html: String) -> Unit,
    onMoveElement: (up: Boolean) -> Unit,
    onApplyStyle: (colorHex: String?, backgroundHex: String?, fontSizePx: Int?) -> Unit,
    onApplyCssProperty: (property: String, value: String, recordUndo: Boolean) -> Unit,
    onHideElement: () -> Unit,
    onDeleteElement: () -> Unit,
    onSelectParent: () -> Unit,
    onDuplicateElement: () -> Unit,
    onCopyText: (String, String) -> Unit,
    onOpenCodebase: () -> Unit,
    onOpenReverseEngineer: () -> Unit,
    onOpenDbEditor: () -> Unit,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tabIndex by remember { mutableIntStateOf(0) }
    var textValue by remember(element.selector, element.textContent) { mutableStateOf(element.textContent) }
    var inputValue by remember(element.selector, element.inputValue) { mutableStateOf(element.inputValue) }
    var htmlValue by remember(element.selector, element.outerHtml) { mutableStateOf(element.outerHtml) }
    var srcValue by remember(element.selector, element.src) { mutableStateOf(element.src) }
    var hrefValue by remember(element.selector, element.href) { mutableStateOf(element.href) }
    var fontSizePx by remember(element.selector, element.fontSizePx) { mutableIntStateOf(element.fontSizePx) }

    val textColorChoices = listOf(
        "#FFFFFF" to Color(0xFFFFFFFF),
        "#F43F5E" to Color(0xFFF43F5E),
        "#10B981" to Color(0xFF10B981),
        "#3B82F6" to Color(0xFF3B82F6),
        "#F59E0B" to Color(0xFFF59E0B),
        "#0B0B0F" to Color(0xFF0B0B0F),
    )

    val bgColorChoices = listOf(
        "transparent" to Color.Transparent,
        "#0B0B0F" to Color(0xFF0B0B0F),
        "#E11D48" to Color(0xFFE11D48),
        "#1E293B" to Color(0xFF1E293B),
        "#FEF08A" to Color(0xFFFEF08A),
        "#FFFFFF" to Color(0xFFFFFFFF),
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Selected element header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = "<${element.tagName}>",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = element.selector.ifBlank { element.tagName },
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (element.rectSummary.isNotBlank()) {
                            Text(
                                text = element.rectSummary,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }

            // Auto-Save to Global/Site CSS Strip
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (cssAutoSaveMode != CssAutoSaveMode.OFF) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                border = BorderStroke(
                    1.dp,
                    if (cssAutoSaveMode != CssAutoSaveMode.OFF) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoFixHigh,
                        contentDescription = null,
                        tint = if (cssAutoSaveMode != CssAutoSaveMode.OFF) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Auto-Save:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    CssAutoSaveMode.entries.forEach { mode ->
                        val selected = cssAutoSaveMode == mode
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .clickable { onSelectCssAutoSaveMode(mode) }
                                .testTag("editor_autosave_${mode.name.lowercase()}"),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = mode.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                        }
                    }
                    TextButton(
                        onClick = onOpenOverrides,
                        modifier = Modifier.testTag("editor_open_overrides_button"),
                    ) {
                        Text("View Rules")
                    }
                }
            }

            // Quick Actions (scrollable so every button gets full width & 48dp target)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedBarChip(
                    icon = Icons.Outlined.ArrowUpward,
                    label = "Parent",
                    onClick = onSelectParent,
                    testTag = "editor_parent_element",
                )
                OutlinedBarChip(
                    icon = Icons.Outlined.VisibilityOff,
                    label = "Hide",
                    onClick = onHideElement,
                    testTag = "editor_hide_element",
                )
                OutlinedBarChip(
                    icon = Icons.Outlined.DeleteOutline,
                    label = "Delete",
                    onClick = onDeleteElement,
                    testTag = "editor_delete_element",
                )
                OutlinedBarChip(
                    icon = Icons.Outlined.ContentCopy,
                    label = "Duplicate",
                    onClick = onDuplicateElement,
                    testTag = "editor_duplicate_element",
                )
                OutlinedBarChip(
                    icon = Icons.Outlined.ArrowUpward,
                    label = "Move Up",
                    onClick = { onMoveElement(true) },
                    testTag = "editor_move_up_element",
                )
                OutlinedBarChip(
                    icon = Icons.Outlined.ArrowDownward,
                    label = "Move Down",
                    onClick = { onMoveElement(false) },
                    testTag = "editor_move_down_element",
                )
                OutlinedBarChip(
                    icon = Icons.Outlined.Code,
                    label = "Codebase",
                    onClick = onOpenCodebase,
                    testTag = "editor_open_codebase_button",
                )
                OutlinedBarChip(
                    icon = Icons.Outlined.Storage,
                    label = "DB Editor",
                    onClick = onOpenDbEditor,
                    testTag = "editor_open_db_button",
                )
                OutlinedBarChip(
                    icon = Icons.Outlined.Radar,
                    label = "Reverse Eng.",
                    onClick = onOpenReverseEngineer,
                    testTag = "editor_reverse_site",
                )
                OutlinedBarChip(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    label = "Undo",
                    onClick = onUndo,
                    testTag = "editor_undo_element",
                )
            }

            PrimaryScrollableTabRow(
                selectedTabIndex = tabIndex,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                edgePadding = 4.dp,
            ) {
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Content") })
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Style") })
                Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("CSS") })
                Tab(selected = tabIndex == 3, onClick = { tabIndex = 3 }, text = { Text("Attrs (${element.attributes.size})") })
                Tab(selected = tabIndex == 4, onClick = { tabIndex = 4 }, text = { Text("HTML") })
            }

            when (tabIndex) {
                0 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (element.tagName in listOf("input", "textarea", "select")) {
                            OutlinedTextField(
                                value = inputValue,
                                onValueChange = { inputValue = it },
                                label = { Text("Input value (fires input/change)") },
                                singleLine = element.tagName != "textarea",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("editor_input_value_field"),
                            )
                            Button(
                                onClick = { onApplyInputValue(inputValue) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("editor_apply_input_value_button"),
                            ) {
                                Text("Set Input Value")
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }

                        OutlinedTextField(
                            value = textValue,
                            onValueChange = { textValue = it },
                            label = { Text("Text content") },
                            minLines = 2,
                            maxLines = 5,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_text_input"),
                        )
                        Button(
                            onClick = { onApplyText(textValue) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("editor_apply_text_button"),
                        ) {
                            Text("Apply Text")
                        }

                        if (element.tagName == "img" || element.src.isNotBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            OutlinedTextField(
                                value = srcValue,
                                onValueChange = { srcValue = it },
                                label = { Text("Image / Media URL (src)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            FilledTonalButton(
                                onClick = { onApplyAttr("src", srcValue) },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Text("Update Source URL")
                            }
                        }

                        if (element.tagName == "a" || element.href.isNotBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            OutlinedTextField(
                                value = hrefValue,
                                onValueChange = { hrefValue = it },
                                label = { Text("Link URL (href)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            FilledTonalButton(
                                onClick = { onApplyAttr("href", hrefValue) },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Text("Update Link URL")
                            }
                        }
                    }
                }

                1 -> {
                    CssPropertyEditorPanel(
                        element = element,
                        onApplyCss = onApplyCssProperty,
                        onCopyRuleCss = onCopySavedRuleCss,
                        onClearSavedCss = onClearSavedRuleCss,
                    )
                }

                2 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CustomCssRuleInjector(onApplyCss = onApplyCssProperty)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedBarChip(
                                icon = Icons.Outlined.ContentCopy,
                                label = "Copy Selector",
                                onClick = { onCopyText("CSS Selector", element.selector) },
                                testTag = "editor_copy_selector",
                            )
                            OutlinedBarChip(
                                icon = Icons.Outlined.ContentCopy,
                                label = "Copy CSS",
                                onClick = { onCopyText("Computed CSS", element.computedCss) },
                                testTag = "editor_copy_css",
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = element.computedCss.ifBlank { "No computed styles available." },
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }

                3 -> {
                    ElementAttributesTab(
                        element = element,
                        onApplyAttr = onApplyAttr,
                        onRemoveAttr = onRemoveAttr,
                        onUnlockElement = onUnlockElement,
                    )
                }

                4 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = htmlValue,
                            onValueChange = { htmlValue = it },
                            label = { Text("outerHTML") },
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                            minLines = 5,
                            maxLines = 10,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_html_input"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilledTonalButton(
                                onClick = { onCopyText("Element HTML", htmlValue) },
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Text("Copy HTML")
                            }
                            Button(
                                onClick = { onApplyHtml(htmlValue) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("editor_apply_html_button"),
                            ) {
                                Text("Apply HTML")
                            }
                        }
                        InsertHtmlCard(onInsertHtml = onInsertHtml)
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorSwatch(
    color: Color,
    label: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = color,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.size(32.dp),
        ) {
            if (color == Color.Transparent) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "∅",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
