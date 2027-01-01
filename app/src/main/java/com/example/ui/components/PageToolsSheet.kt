package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Splitscreen
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.browser.BrowserPowerTools
import com.example.browser.DevViewportPreset
import com.example.browser.PageFilterMode
import com.example.browser.UserAgentPreset
import com.example.model.BrowserTab
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageToolsSheet(
    tab: BrowserTab,
    isSplitView: Boolean,
    isMuted: Boolean,
    pageFilter: PageFilterMode,
    autoScrollSpeed: Int,
    userAgentPreset: UserAgentPreset,
    onToggleSplitView: () -> Unit,
    onToggleMute: () -> Unit,
    onCopyCleanUrl: () -> Unit,
    onSaveOfflineHtml: () -> Unit,
    onSelectFilter: (PageFilterMode) -> Unit,
    onSelectAutoScroll: (Int) -> Unit,
    onSelectUserAgent: (UserAgentPreset) -> Unit,
    onDismiss: () -> Unit,
    devGridEnabled: Boolean = false,
    devA11yEnabled: Boolean = false,
    devViewportPreset: DevViewportPreset = DevViewportPreset.FULL,
    onToggleDevGrid: () -> Unit = {},
    onToggleDevA11y: () -> Unit = {},
    onOpenDevVitals: () -> Unit = {},
    onCopyCurl: () -> Unit = {},
    onSelectViewport: (DevViewportPreset) -> Unit = {},
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val removedTracking = remember(tab.url) { BrowserPowerTools.removedTrackingCount(tab.url) }
    val readingMins = remember(tab.telemetry.wordCount) {
        BrowserPowerTools.estimateReadingTimeMinutes(tab.telemetry.wordCount)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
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
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = "Page Power Tools",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                        )
                        Text(
                            text = tab.displayHost,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("page_tools_close")) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close page tools")
                }
            }

            // Quick Action Tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PowerTile(
                    icon = Icons.Outlined.Splitscreen,
                    label = if (isSplitView) "Close Split" else "Split View",
                    active = isSplitView,
                    onClick = { onToggleSplitView(); onDismiss() },
                    testTag = "tools_split_view",
                    modifier = Modifier.weight(1f),
                )
                PowerTile(
                    icon = if (isMuted) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp,
                    label = if (isMuted) "Unmute" else "Mute Page",
                    active = isMuted,
                    enabled = !tab.isHome,
                    onClick = onToggleMute,
                    testTag = "tools_mute_page",
                    modifier = Modifier.weight(1f),
                )
                PowerTile(
                    icon = Icons.Outlined.CleaningServices,
                    label = if (removedTracking > 0) "Clean ($removedTracking)" else "Clean URL",
                    active = removedTracking > 0,
                    enabled = !tab.isHome,
                    onClick = { onCopyCleanUrl(); onDismiss() },
                    testTag = "tools_clean_url",
                    modifier = Modifier.weight(1f),
                )
                PowerTile(
                    icon = Icons.Outlined.Download,
                    label = "Save HTML",
                    enabled = !tab.isHome,
                    onClick = { onSaveOfflineHtml(); onDismiss() },
                    testTag = "tools_save_html",
                    modifier = Modifier.weight(1f),
                )
            }

            // Visual Display Filters
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Display Filter",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = SpaceGroteskFamily),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PageFilterMode.entries.forEach { mode ->
                        FilterChip(
                            selected = pageFilter == mode,
                            onClick = { onSelectFilter(mode) },
                            label = { Text(mode.label) },
                            enabled = !tab.isHome,
                            modifier = Modifier.testTag("tools_filter_${mode.name.lowercase()}"),
                        )
                    }
                }
            }

            // Auto-Scroll Reader
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Auto-Scroll Reader",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = SpaceGroteskFamily),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(0 to "Off", 2 to "Slow", 5 to "Medium", 10 to "Fast").forEach { (speed, label) ->
                        FilterChip(
                            selected = autoScrollSpeed == speed,
                            onClick = { onSelectAutoScroll(speed) },
                            label = { Text(label) },
                            enabled = !tab.isHome,
                            modifier = Modifier.testTag("tools_scroll_${label.lowercase()}"),
                        )
                    }
                }
            }

            // User-Agent Switcher
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Browser Identity (User-Agent)",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = SpaceGroteskFamily),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    UserAgentPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = userAgentPreset == preset,
                            onClick = { onSelectUserAgent(preset) },
                            label = { Text(preset.label) },
                            modifier = Modifier.testTag("tools_ua_${preset.name.lowercase()}"),
                        )
                    }
                }
            }

            // Developer Suite
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Developer Suite",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = SpaceGroteskFamily),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PowerTile(
                        icon = Icons.Outlined.GridOn,
                        label = if (devGridEnabled) "Grid ON" else "Layout Grid",
                        active = devGridEnabled,
                        enabled = !tab.isHome,
                        onClick = onToggleDevGrid,
                        testTag = "tools_dev_grid",
                        modifier = Modifier.weight(1f),
                    )
                    PowerTile(
                        icon = Icons.Outlined.AccessibilityNew,
                        label = if (devA11yEnabled) "A11y ON" else "A11y Audit",
                        active = devA11yEnabled,
                        enabled = !tab.isHome,
                        onClick = onToggleDevA11y,
                        testTag = "tools_dev_a11y",
                        modifier = Modifier.weight(1f),
                    )
                    PowerTile(
                        icon = Icons.Outlined.Speed,
                        label = "Web Vitals",
                        enabled = !tab.isHome,
                        onClick = { onDismiss(); onOpenDevVitals() },
                        testTag = "tools_dev_vitals",
                        modifier = Modifier.weight(1f),
                    )
                    PowerTile(
                        icon = Icons.Outlined.Terminal,
                        label = "Copy cURL",
                        enabled = !tab.isHome,
                        onClick = { onCopyCurl(); onDismiss() },
                        testTag = "tools_dev_curl",
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    text = "Responsive Viewport Width",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DevViewportPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = devViewportPreset == preset,
                            onClick = { onSelectViewport(preset) },
                            label = { Text(preset.label) },
                            modifier = Modifier.testTag("tools_vp_${preset.name.lowercase()}"),
                        )
                    }
                }
            }

            // Live Telemetry Snapshot
            if (!tab.isHome) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Speed,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Page Audit Snapshot",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = SpaceGroteskFamily),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            AuditStat("Security", if (tab.telemetry.isSecure) "HTTPS" else "HTTP")
                            AuditStat("Load", "${tab.telemetry.loadTimeMs}ms")
                            AuditStat("DOM", "${tab.telemetry.domNodes}")
                            AuditStat("Read", if (readingMins > 0) "${readingMins}m" else "—")
                            AuditStat("Blocked", "${tab.telemetry.blockedCount}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PowerTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (active) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            1.dp,
            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier
            .heightIn(min = 68.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = when {
                    !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    active -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AuditStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
