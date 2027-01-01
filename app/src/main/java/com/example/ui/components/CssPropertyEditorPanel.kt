package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.SelectedDomElement
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CssPropertyEditorPanel(
    element: SelectedDomElement,
    onApplyCss: (property: String, value: String, recordUndo: Boolean) -> Unit,
    onCopyRuleCss: (() -> Unit)? = null,
    onClearSavedCss: (() -> Unit)? = null,
) {
    var linkMargins by remember(element.selector) { mutableStateOf(true) }
    var linkPadding by remember(element.selector) { mutableStateOf(true) }
    var customColorHex by remember(element.selector, element.colorHex) { mutableStateOf(element.colorHex) }
    var customBgHex by remember(element.selector, element.backgroundHex) { mutableStateOf(element.backgroundHex) }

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

    val borderColorChoices = listOf(
        "#F43F5E" to Color(0xFFF43F5E),
        "#FFFFFF" to Color(0xFFFFFFFF),
        "#3B82F6" to Color(0xFF3B82F6),
        "#10B981" to Color(0xFF10B981),
        "#64748B" to Color(0xFF64748B),
        "transparent" to Color.Transparent,
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // One-Tap Visual Transform Presets
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Quick Style Presets",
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
                    val presets = listOf(
                        "Neon Glow" to listOf("box-shadow" to "0 0 18px #F43F5E", "border-radius" to "12px", "border" to "1px solid #F43F5E"),
                        "Glass Card" to listOf("background-color" to "rgba(255,255,255,0.12)", "backdrop-filter" to "blur(12px)", "border" to "1px solid rgba(255,255,255,0.22)", "border-radius" to "16px"),
                        "Big Bold" to listOf("font-size" to "28px", "font-weight" to "800", "letter-spacing" to "-0.5px"),
                        "Center Flex" to listOf("display" to "flex", "justify-content" to "center", "align-items" to "center", "text-align" to "center"),
                        "Pill Shape" to listOf("border-radius" to "999px", "padding" to "10px 20px"),
                        "Full Width" to listOf("width" to "100%", "box-sizing" to "border-box"),
                        "Deep Shadow" to listOf("box-shadow" to "0 12px 28px rgba(0,0,0,0.45)"),
                        "Highlight" to listOf("background-color" to "#F43F5E", "color" to "#FFFFFF", "padding" to "4px 8px", "border-radius" to "6px"),
                    )
                    presets.forEach { (label, props) ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable {
                                    props.forEach { (p, v) -> onApplyCss(p, v, true) }
                                }
                                .testTag("css_preset_${label.lowercase().replace(" ", "_")}"),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                // Alignment & Position Controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("left", "center", "right", "justify").forEach { align ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { onApplyCss("text-align", align, true) },
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Align ${align.replaceFirstChar { it.uppercase() }}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                )
                            }
                        }
                    }
                    listOf("relative", "sticky", "fixed", "static").forEach { pos ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { onApplyCss("position", pos, true) },
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "pos:$pos",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                )
                            }
                        }
                    }
                }

                if (onCopyRuleCss != null || onClearSavedCss != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (onCopyRuleCss != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable(onClick = onCopyRuleCss)
                                    .testTag("css_copy_saved_rule_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "Copy Rule CSS",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                }
                            }
                        }
                        if (onClearSavedCss != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable(onClick = onClearSavedCss)
                                    .testTag("css_clear_saved_rule_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "Clear Saved Rule",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Live visual CSS Box Model diagram
        BoxModelDiagram(element = element)

        // Margin controls
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Margin (px)",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    IconButton(
                        onClick = { linkMargins = !linkMargins },
                        modifier = Modifier.testTag("css_link_margins_toggle"),
                    ) {
                        Icon(
                            imageVector = if (linkMargins) Icons.Outlined.Link else Icons.Outlined.LinkOff,
                            contentDescription = if (linkMargins) "Unlink margin sides" else "Link all margin sides",
                            tint = if (linkMargins) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                if (linkMargins) {
                    PxSliderRow(
                        label = "All",
                        valuePx = element.marginTopPx,
                        range = -32f..64f,
                        onSlide = { onApplyCss("margin", "${it}px", false) },
                        onStep = { onApplyCss("margin", "${it}px", true) },
                    )
                } else {
                    SideStepperGrid(
                        top = element.marginTopPx,
                        right = element.marginRightPx,
                        bottom = element.marginBottomPx,
                        left = element.marginLeftPx,
                        minVal = -48,
                        maxVal = 120,
                        onChange = { side, value -> onApplyCss("margin-$side", "${value}px", true) },
                    )
                }
            }
        }

        // Padding controls
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Padding (px)",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    IconButton(
                        onClick = { linkPadding = !linkPadding },
                        modifier = Modifier.testTag("css_link_padding_toggle"),
                    ) {
                        Icon(
                            imageVector = if (linkPadding) Icons.Outlined.Link else Icons.Outlined.LinkOff,
                            contentDescription = if (linkPadding) "Unlink padding sides" else "Link all padding sides",
                            tint = if (linkPadding) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                if (linkPadding) {
                    PxSliderRow(
                        label = "All",
                        valuePx = element.paddingTopPx,
                        range = 0f..64f,
                        onSlide = { onApplyCss("padding", "${it}px", false) },
                        onStep = { onApplyCss("padding", "${it}px", true) },
                    )
                } else {
                    SideStepperGrid(
                        top = element.paddingTopPx,
                        right = element.paddingRightPx,
                        bottom = element.paddingBottomPx,
                        left = element.paddingLeftPx,
                        minVal = 0,
                        maxVal = 120,
                        onChange = { side, value -> onApplyCss("padding-$side", "${value}px", true) },
                    )
                }
            }
        }

        // Typography & Display
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Typography & Layout",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
                PxSliderRow(
                    label = "Size",
                    valuePx = element.fontSizePx,
                    range = 8f..72f,
                    stepAmount = 2,
                    onSlide = { onApplyCss("font-size", "${it}px", false) },
                    onStep = { onApplyCss("font-size", "${it.coerceIn(8, 96)}px", true) },
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Weight", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("400", "500", "600", "700", "800").forEach { weight ->
                            SelectableCssChip(
                                label = weight,
                                selected = element.fontWeight == weight,
                                onClick = { onApplyCss("font-weight", weight, true) },
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Display", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("block", "flex", "inline-block", "grid", "none").forEach { disp ->
                            SelectableCssChip(
                                label = disp,
                                selected = element.display == disp,
                                onClick = { onApplyCss("display", disp, true) },
                            )
                        }
                    }
                }
            }
        }

        // Border & Opacity
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Border & Opacity",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
                PxSliderRow(
                    label = "Radius",
                    valuePx = element.borderRadiusPx,
                    range = 0f..48f,
                    onSlide = { onApplyCss("border-radius", "${it}px", false) },
                    onStep = { onApplyCss("border-radius", "${it.coerceIn(0, 120)}px", true) },
                )
                PxSliderRow(
                    label = "Border",
                    valuePx = element.borderWidthPx,
                    range = 0f..12f,
                    stepAmount = 1,
                    onSlide = {
                        onApplyCss("border-style", if (it > 0) "solid" else "none", false)
                        onApplyCss("border-width", "${it}px", false)
                    },
                    onStep = {
                        val clamped = it.coerceIn(0, 24)
                        onApplyCss("border-style", if (clamped > 0) "solid" else "none", false)
                        onApplyCss("border-width", "${clamped}px", true)
                    },
                )
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Opacity", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "${(element.opacity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        )
                    }
                    Slider(
                        value = element.opacity.coerceIn(0f, 1f),
                        onValueChange = { v ->
                            val rounded = ((v * 20).roundToInt() / 20f).coerceIn(0f, 1f)
                            onApplyCss("opacity", rounded.toString(), false)
                        },
                        valueRange = 0f..1f,
                        modifier = Modifier.testTag("css_opacity_slider"),
                    )
                }
                Text("Border color", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    borderColorChoices.forEach { (hex, color) ->
                        CssColorDot(color = color, label = hex) {
                            onApplyCss("border-style", "solid", false)
                            if (element.borderWidthPx == 0) onApplyCss("border-width", "1px", false)
                            onApplyCss("border-color", hex, true)
                        }
                    }
                }
            }
        }

        // Text & Background colors with custom hex input
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Colors",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text("Text color", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    textColorChoices.forEach { (hex, color) ->
                        CssColorDot(color = color, label = hex) {
                            customColorHex = hex
                            onApplyCss("color", hex, true)
                        }
                    }
                }
                HexColorApplyRow(
                    label = "Custom text hex",
                    value = customColorHex,
                    onValueChange = { customColorHex = it },
                    onApply = { onApplyCss("color", customColorHex, true) },
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text("Background color", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    bgColorChoices.forEach { (hex, color) ->
                        CssColorDot(color = color, label = hex) {
                            customBgHex = hex
                            onApplyCss("background-color", hex, true)
                        }
                    }
                }
                HexColorApplyRow(
                    label = "Custom background hex",
                    value = customBgHex,
                    onValueChange = { customBgHex = it },
                    onApply = { onApplyCss("background-color", customBgHex, true) },
                )
            }
        }
    }
}

@Composable
internal fun CustomCssRuleInjector(
    onApplyCss: (property: String, value: String, recordUndo: Boolean) -> Unit,
) {
    var property by remember { mutableStateOf("") }
    var value by remember { mutableStateOf("") }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Inject Live CSS Rule",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.primary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = property,
                    onValueChange = { property = it },
                    label = { Text("Property") },
                    placeholder = { Text("letter-spacing") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("css_custom_property_input"),
                )
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text("Value") },
                    placeholder = { Text("2px") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("css_custom_value_input"),
                )
            }
            Button(
                onClick = { onApplyCss(property, value, true) },
                enabled = property.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("css_apply_custom_rule_button"),
            ) {
                Text("Apply CSS Property")
            }
        }
    }
}

@Composable
private fun BoxModelDiagram(element: SelectedDomElement) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.25f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "MARGIN  ${element.marginTopPx}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.tertiary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "${element.marginLeftPx}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.width(26.dp),
                    textAlign = TextAlign.Center,
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier.padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = "PADDING  ${element.paddingTopPx}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "${element.paddingLeftPx}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.width(22.dp),
                                textAlign = TextAlign.Center,
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = element.rectSummary.ifBlank { element.tagName },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                )
                            }
                            Text(
                                text = "${element.paddingRightPx}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.width(22.dp),
                                textAlign = TextAlign.Center,
                            )
                        }
                        Text(
                            text = "${element.paddingBottomPx}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
                Text(
                    text = "${element.marginRightPx}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.width(26.dp),
                    textAlign = TextAlign.Center,
                )
            }
            Text(
                text = "${element.marginBottomPx}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
    }
}

@Composable
private fun PxSliderRow(
    label: String,
    valuePx: Int,
    range: ClosedFloatingPointRange<Float>,
    stepAmount: Int = 4,
    onSlide: (Int) -> Unit,
    onStep: (Int) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "$label: ${valuePx}px",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onStep(valuePx - stepAmount) }) {
                    Icon(Icons.Outlined.Remove, contentDescription = "Decrease $label")
                }
                IconButton(onClick = { onStep(valuePx + stepAmount) }) {
                    Icon(Icons.Outlined.Add, contentDescription = "Increase $label")
                }
            }
        }
        Slider(
            value = valuePx.toFloat().coerceIn(range.start, range.endInclusive),
            onValueChange = { onSlide(it.roundToInt()) },
            valueRange = range,
        )
    }
}

@Composable
private fun SideStepperGrid(
    top: Int,
    right: Int,
    bottom: Int,
    left: Int,
    minVal: Int,
    maxVal: Int,
    onChange: (side: String, value: Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CompactSideStepper("Top", top, minVal, maxVal, Modifier.weight(1f)) { onChange("top", it) }
            CompactSideStepper("Bottom", bottom, minVal, maxVal, Modifier.weight(1f)) { onChange("bottom", it) }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CompactSideStepper("Left", left, minVal, maxVal, Modifier.weight(1f)) { onChange("left", it) }
            CompactSideStepper("Right", right, minVal, maxVal, Modifier.weight(1f)) { onChange("right", it) }
        }
    }
}

@Composable
private fun CompactSideStepper(
    label: String,
    value: Int,
    minVal: Int,
    maxVal: Int,
    modifier: Modifier = Modifier,
    onValueChange: (Int) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(top = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "$label ${value}px",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { onValueChange((value - 4).coerceIn(minVal, maxVal)) }) {
                    Icon(Icons.Outlined.Remove, contentDescription = "Decrease $label")
                }
                IconButton(onClick = { onValueChange((value + 4).coerceIn(minVal, maxVal)) }) {
                    Icon(Icons.Outlined.Add, contentDescription = "Increase $label")
                }
            }
        }
    }
}

@Composable
private fun HexColorApplyRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    onApply: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = { Text("#F43F5E") },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
            modifier = Modifier.weight(1f),
        )
        Button(
            onClick = onApply,
            modifier = Modifier.height(48.dp),
        ) {
            Text("Set")
        }
    }
}

@Composable
private fun SelectableCssChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CssColorDot(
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
            modifier = Modifier.size(30.dp),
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
