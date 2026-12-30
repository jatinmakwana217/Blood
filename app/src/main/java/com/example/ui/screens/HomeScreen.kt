package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.HistoryEntity
import com.example.model.AppScreen
import com.example.model.BrowserSettings
import com.example.model.DefaultSpeedDialSites
import com.example.model.SpeedDialSite
import com.example.ui.theme.IncognitoSurface
import com.example.ui.theme.IncognitoViolet

@Composable
fun HomeScreen(
    isIncognito: Boolean,
    settings: BrowserSettings,
    recentHistory: List<HistoryEntity>,
    bookmarkCount: Int,
    extractCount: Int,
    downloadCount: Int,
    onOpenUrl: (String) -> Unit,
    onRunCommand: (String) -> Unit,
    onOpenScreen: (AppScreen) -> Unit,
    onPickAnyFile: () -> Unit,
    onPickVideo: () -> Unit,
    onPickPhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cliPresets = listOf(
        "md example.com",
        "json news.ycombinator.com",
        "html github.com",
        "text en.m.wikipedia.org",
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("home_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Hero Banner
            item {
                HeroBannerCard(isIncognito = isIncognito)
            }

            // Live Status & Quick Jumps
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatusMetricCard(
                        icon = Icons.Outlined.Security,
                        label = if (settings.trackerShieldEnabled) "AdBlock On" else "AdBlock Off",
                        sublabel = "${com.example.browser.TrackerShield.builtInRuleCount() + settings.customBlockedDomains.size} rules",
                        accent = if (settings.trackerShieldEnabled) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.tertiary
                        },
                        onClick = { onOpenScreen(AppScreen.AD_BLOCKER) },
                        modifier = Modifier.weight(1f).testTag("home_shield_card"),
                    )
                    StatusMetricCard(
                        icon = Icons.Outlined.BookmarkBorder,
                        label = "$bookmarkCount",
                        sublabel = "Bookmarks",
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = { onOpenScreen(AppScreen.BOOKMARKS) },
                        modifier = Modifier.weight(1f).testTag("home_bookmarks_card"),
                    )
                    StatusMetricCard(
                        icon = Icons.Rounded.Code,
                        label = "$extractCount",
                        sublabel = "Extracts",
                        accent = IncognitoViolet,
                        onClick = { onOpenScreen(AppScreen.EXTRACTS) },
                        modifier = Modifier.weight(1f).testTag("home_extracts_card"),
                    )
                }
            }

            // Power Tools Quick Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatusMetricCard(
                        icon = Icons.Outlined.Terminal,
                        label = "JS Console",
                        sublabel = "REPL & cookies",
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = { onOpenScreen(AppScreen.CONSOLE) },
                        modifier = Modifier.weight(1f).testTag("home_console_card"),
                    )
                    StatusMetricCard(
                        icon = Icons.Outlined.Download,
                        label = "$downloadCount Downloads",
                        sublabel = "Open & manage",
                        accent = MaterialTheme.colorScheme.secondary,
                        onClick = { onOpenScreen(AppScreen.DOWNLOADS) },
                        modifier = Modifier.weight(1f).testTag("home_downloads_card"),
                    )
                }
            }

            // Local Files & Media Openers (Zero-permission SAF & Photo Picker)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Open Media & Files",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MediaActionTile(
                            icon = Icons.Outlined.PlayCircle,
                            title = "Video",
                            subtitle = "Play local",
                            accent = MaterialTheme.colorScheme.primary,
                            onClick = onPickVideo,
                            modifier = Modifier.weight(1f).testTag("home_open_video_button"),
                        )
                        MediaActionTile(
                            icon = Icons.Outlined.PhotoLibrary,
                            title = "Photo",
                            subtitle = "Zoom view",
                            accent = MaterialTheme.colorScheme.secondary,
                            onClick = onPickPhoto,
                            modifier = Modifier.weight(1f).testTag("home_open_photo_button"),
                        )
                        MediaActionTile(
                            icon = Icons.Outlined.FolderOpen,
                            title = "Any File",
                            subtitle = "PDF, code…",
                            accent = MaterialTheme.colorScheme.tertiary,
                            onClick = onPickAnyFile,
                            modifier = Modifier.weight(1f).testTag("home_open_file_button"),
                        )
                    }
                }
            }

            // Blood CLI Quick Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Terminal,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Quick Extract Commands",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        cliPresets.forEach { cmd ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .clickable { onRunCommand(cmd) }
                                    .testTag("cli_preset_${cmd.replace(' ', '_').replace('.', '_')}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "$",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = cmd,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Speed Dial Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.speed_dial_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    val rows = DefaultSpeedDialSites.chunked(4)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                rowItems.forEach { site ->
                                    SpeedDialTile(
                                        site = site,
                                        onClick = { onOpenUrl(site.url) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                repeat(4 - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // Recent Activity (hidden in private tab for true privacy feel)
            if (!isIncognito) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.recent_history_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        if (recentHistory.isNotEmpty()) {
                            Surface(
                                color = Color.Transparent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onOpenScreen(AppScreen.HISTORY) }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = "View all",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                if (recentHistory.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(
                                    text = "Type a URL, search term, or Blood command (like md example.com) in the bar above.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(recentHistory.take(5), key = { it.id }) { entry ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenUrl(entry.url) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = entry.title.firstOrNull()?.uppercase() ?: "W",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = entry.url,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Open",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroBannerCard(isIncognito: Boolean) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_blood_hero_1798625586284)
    } else {
        null
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isIncognito) IncognitoSurface else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = 1.dp,
            color = if (isIncognito) IncognitoViolet.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth(),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (!isIncognito) {
                AsyncImage(
                    model = R.drawable.img_blood_hero_1798625586284,
                    contentDescription = "Blood Browser banner",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = if (isIncognito) {
                                listOf(IncognitoSurface, IncognitoViolet.copy(alpha = 0.18f))
                            } else {
                                listOf(
                                    Color(0xE80B0B0F),
                                    Color(0xBF0B0B0F),
                                    Color(0x330B0B0F),
                                )
                            },
                        ),
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isIncognito) {
                        IncognitoViolet.copy(alpha = 0.18f)
                    } else {
                        Color(0x40E11D48)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isIncognito) IncognitoViolet.copy(alpha = 0.5f) else Color(0x80F43F5E),
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (isIncognito) {
                            Icon(
                                imageVector = Icons.Rounded.VisibilityOff,
                                contentDescription = null,
                                tint = IncognitoViolet,
                                modifier = Modifier.size(12.dp),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFB7185)),
                            )
                        }
                        Text(
                            text = if (isIncognito) "PRIVATE SESSION" else stringResource(R.string.brand_tagline),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isIncognito) IncognitoViolet else Color(0xFFFFE4E6),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isIncognito) "Off the Record" else "Blood Browser",
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                    )
                    Text(
                        text = if (isIncognito) {
                            "History, DOM storage, and third-party cookies are paused in this tab."
                        } else {
                            stringResource(R.string.home_subtitle)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD4D4D8),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusMetricCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    sublabel: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = sublabel,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = sublabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MediaActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SpeedDialTile(
    site: SpeedDialSite,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag("speed_dial_${site.shortCode.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = site.accentColor.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, site.accentColor.copy(alpha = 0.36f)),
            modifier = Modifier.size(54.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = site.shortCode,
                    style = MaterialTheme.typography.titleMedium,
                    color = site.accentColor,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Text(
            text = site.title,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
