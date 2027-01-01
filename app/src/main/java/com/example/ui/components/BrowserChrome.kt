package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Api
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Javascript
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Screenshot
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Source
import androidx.compose.material.icons.outlined.Splitscreen
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.VerticalAlignBottom
import androidx.compose.material.icons.outlined.VerticalAlignTop
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppScreen
import com.example.model.BrowserSettings
import com.example.model.BrowserTab
import com.example.model.OutputMode
import com.example.ui.theme.IncognitoViolet
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun BrowserTopBar(
    tab: BrowserTab,
    shieldEnabled: Boolean,
    onSubmit: (String) -> Unit,
    onReloadOrStop: () -> Unit,
    onSelectMode: (OutputMode) -> Unit,
    onOpenNetwork: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    var isEditing by remember { mutableStateOf(false) }
    var textValue by remember(tab.id) { mutableStateOf(tab.url) }

    LaunchedEffect(tab.id, tab.url, isEditing) {
        if (!isEditing) {
            textValue = tab.url
        }
    }

    BackHandler(enabled = isEditing) {
        isEditing = false
        textValue = tab.url
        focusManager.clearFocus()
    }

    val quickCmds = listOf(
        "vitals", "grid", "a11y", "viewport", "curl", "split", "tools", "clean", "mute", "code", "overrides", "api", "scan", "xray", "db", "adblock", "edit", "allow", "md ", "html ", "json ", "text ", "console", "dl", "speak",
        "translate", "archive", "zoom 125", "top", "bottom",
        "fullshot", "dup", "reopen", "video", "photo", "file", "pdf", "shot", "incognito", "net",
    )

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Omnibox Pill
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (tab.isIncognito) {
                        IncognitoViolet.copy(alpha = 0.12f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isEditing) {
                            MaterialTheme.colorScheme.primary
                        } else if (tab.isIncognito) {
                            IncognitoViolet.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("omnibox_container"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val (leadingIcon, leadingTint, leadingDesc) = when {
                            tab.isIncognito -> Triple(Icons.Outlined.VisibilityOff, IncognitoViolet, "Private tab")
                            tab.isHome -> Triple(Icons.Rounded.WaterDrop, MaterialTheme.colorScheme.primary, "Blood Browser")
                            tab.telemetry.isSecure -> Triple(Icons.Outlined.Lock, MaterialTheme.colorScheme.secondary, "Secure HTTPS")
                            else -> Triple(Icons.Outlined.LockOpen, MaterialTheme.colorScheme.tertiary, "Not secure HTTP")
                        }
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = leadingDesc,
                            tint = leadingTint,
                            modifier = Modifier.size(18.dp),
                        )

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (textValue.isEmpty() && !isEditing) {
                                Text(
                                    text = stringResource(R.string.omnibox_hint),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = if (isEditing) textValue else if (tab.isHome) "" else tab.displayHost,
                                onValueChange = { textValue = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Uri,
                                    imeAction = ImeAction.Go,
                                ),
                                keyboardActions = KeyboardActions(
                                    onGo = {
                                        onSubmit(textValue)
                                        isEditing = false
                                        focusManager.clearFocus()
                                    },
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                                    .onFocusChanged { state ->
                                        isEditing = state.isFocused
                                        if (state.isFocused) textValue = tab.url
                                    }
                                    .testTag("omnibox_input"),
                            )
                        }

                        if (isEditing && textValue.isNotEmpty()) {
                            IconButton(
                                onClick = { textValue = "" },
                                modifier = Modifier.testTag("omnibox_clear_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear URL",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        } else if (!tab.isHome) {
                            IconButton(
                                onClick = onReloadOrStop,
                                modifier = Modifier.testTag("reload_stop_button"),
                            ) {
                                Icon(
                                    imageVector = if (tab.isLoading) Icons.Outlined.Close else Icons.Outlined.Refresh,
                                    contentDescription = if (tab.isLoading) "Stop loading" else "Reload",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }
                }

                // Live Shield / Blocked count button
                if (!tab.isHome) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (shieldEnabled) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        border = BorderStroke(
                            1.dp,
                            if (shieldEnabled) {
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable(onClick = onOpenNetwork)
                            .testTag("shield_badge_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Security,
                                contentDescription = "Requests and tracker shield",
                                tint = if (shieldEnabled) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "${tab.telemetry.blockedCount}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (shieldEnabled) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onOpenMenu,
                    modifier = Modifier.testTag("browser_menu_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "Browser menu",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            // Blood CLI suggestion strip while typing
            AnimatedVisibility(visible = isEditing) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    quickCmds.forEach { cmd ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .clickable {
                                    if (cmd.endsWith(" ")) {
                                        textValue = cmd
                                    } else {
                                        onSubmit(cmd)
                                        isEditing = false
                                        focusManager.clearFocus()
                                    }
                                },
                        ) {
                            Text(
                                text = cmd.trim(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }

            // Signature Blood Browser Output Mode Switcher (Web | MD | HTML | JSON | Text)
            AnimatedVisibility(visible = !tab.isHome && !isEditing) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutputMode.entries.forEach { mode ->
                        val selected = tab.outputMode == mode
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable { onSelectMode(mode) }
                                .testTag("mode_tab_${mode.name.lowercase()}"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Slim Crimson Load Progress Bar
            if (tab.isLoading) {
                LinearProgressIndicator(
                    progress = { (tab.progress / 100f).coerceIn(0.05f, 1f) },
                    color = if (tab.isIncognito) IncognitoViolet else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp),
                )
            } else {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.8.dp)
            }
        }
    }
}

@Composable
fun FindInPageBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.FindInPage,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onPrev) {
                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Previous match")
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Next match")
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close find bar")
            }
        }
    }
}

@Composable
fun BrowserBottomBar(
    canGoBack: Boolean,
    canGoForward: Boolean,
    tabCount: Int,
    isIncognito: Boolean,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHome: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenNetwork: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.8.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    enabled = canGoBack,
                    modifier = Modifier.testTag("nav_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = if (canGoBack) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        },
                    )
                }
                IconButton(
                    onClick = onForward,
                    enabled = canGoForward,
                    modifier = Modifier.testTag("nav_forward_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Forward",
                        tint = if (canGoForward) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        },
                    )
                }
                IconButton(
                    onClick = onHome,
                    modifier = Modifier.testTag("nav_home_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Home,
                        contentDescription = "Home",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                IconButton(
                    onClick = onOpenNetwork,
                    modifier = Modifier.testTag("nav_inspect_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Code,
                        contentDescription = "Inspector and telemetry",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(
                    onClick = onOpenTabs,
                    modifier = Modifier.testTag("nav_tabs_button"),
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Transparent,
                        border = BorderStroke(
                            1.8.dp,
                            if (isIncognito) IncognitoViolet else MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier.size(24.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (tabCount > 99) "99" else "$tabCount",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isIncognito) IncognitoViolet else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserMenuSheet(
    tab: BrowserTab,
    isBookmarked: Boolean,
    isSpeaking: Boolean,
    isEditMode: Boolean,
    settings: BrowserSettings,
    onDismiss: () -> Unit,
    onToggleBookmark: () -> Unit,
    onShare: () -> Unit,
    onFindInPage: () -> Unit,
    onScreenshot: () -> Unit,
    onFullPageScreenshot: () -> Unit,
    onExportPdf: () -> Unit,
    onToggleSpeak: () -> Unit,
    onToggleEditMode: () -> Unit,
    onOpenCodebase: () -> Unit,
    onOpenReverseEngineer: () -> Unit,
    onOpenSiteScanner: () -> Unit,
    onTranslate: () -> Unit,
    onOpenWayback: () -> Unit,
    onScrollTop: () -> Unit,
    onScrollBottom: () -> Unit,
    onZoomChange: (Int) -> Unit,
    onToggleDesktop: () -> Unit,
    onToggleShield: (Boolean) -> Unit,
    onToggleJs: (Boolean) -> Unit,
    onToggleForceDark: (Boolean) -> Unit,
    onNewIncognitoTab: () -> Unit,
    onOpenFile: () -> Unit,
    onOpenScreen: (AppScreen) -> Unit,
    isSplitView: Boolean = false,
    onToggleSplitView: () -> Unit = {},
    onOpenPageTools: () -> Unit = {},
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Quick Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MenuQuickTile(
                    icon = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                    label = if (isBookmarked) "Saved" else "Bookmark",
                    enabled = !tab.isHome,
                    tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    onClick = { onToggleBookmark(); onDismiss() },
                    modifier = Modifier.weight(1f),
                )
                MenuQuickTile(
                    icon = Icons.Outlined.Screenshot,
                    label = "Shot",
                    enabled = !tab.isHome,
                    onClick = { onDismiss(); onScreenshot() },
                    modifier = Modifier.weight(1f),
                )
                MenuQuickTile(
                    icon = Icons.Outlined.PictureAsPdf,
                    label = "PDF",
                    enabled = !tab.isHome,
                    onClick = { onDismiss(); onExportPdf() },
                    modifier = Modifier.weight(1f),
                )
                MenuQuickTile(
                    icon = Icons.Outlined.Share,
                    label = "Share",
                    enabled = !tab.isHome,
                    onClick = { onDismiss(); onShare() },
                    modifier = Modifier.weight(1f),
                )
            }

            // Featured: Ad Blocker & Live Page Editor
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (settings.trackerShieldEnabled) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    border = BorderStroke(
                        1.dp,
                        if (settings.trackerShieldEnabled) {
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clickable {
                            onDismiss()
                            onOpenScreen(AppScreen.AD_BLOCKER)
                        }
                        .testTag("menu_adblock_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            Icons.Outlined.Security,
                            contentDescription = null,
                            tint = if (settings.trackerShieldEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (settings.trackerShieldEnabled) "AdBlock On" else "AdBlock Off",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isEditMode) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isEditMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clickable(enabled = !tab.isHome) {
                            onDismiss()
                            onToggleEditMode()
                        }
                        .testTag("menu_edit_page_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            Icons.Outlined.Edit,
                            contentDescription = null,
                            tint = if (!tab.isHome) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isEditMode) "Stop Edit" else "Edit Page",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (!tab.isHome) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                            maxLines = 1,
                        )
                    }
                }
            }

            // Full Website Codebase Explorer & Live Editor
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clickable(enabled = !tab.isHome) {
                        onDismiss()
                        onOpenCodebase()
                    }
                    .testTag("menu_codebase_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Code,
                        contentDescription = null,
                        tint = if (!tab.isHome) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Site Codebase & Live File Editor",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (!tab.isHome) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Full Website Reverse Engineer X-Ray button
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clickable(enabled = !tab.isHome) {
                        onDismiss()
                        onOpenReverseEngineer()
                    }
                    .testTag("menu_reverse_engineer_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Radar,
                        contentDescription = null,
                        tint = if (!tab.isHome) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Reverse Engineer Website (X-Ray)",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (!tab.isHome) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // All-in-One File, APK, Download, Media, Link & Source Checker
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clickable {
                        onDismiss()
                        onOpenSiteScanner()
                    }
                    .testTag("menu_site_scanner_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "All-in-One Checker (APK / Links / Media / Code)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Persistent Site Overrides & Live API Workbench
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clickable {
                            onDismiss()
                            onOpenScreen(AppScreen.OVERRIDES)
                        }
                        .testTag("menu_overrides_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoFixHigh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Site Rules",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clickable {
                            onDismiss()
                            onOpenScreen(AppScreen.API_TESTER)
                        }
                        .testTag("menu_api_tester_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Api,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "API Tester",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Split View & Page Power Tools Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSplitView) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isSplitView) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clickable {
                            onDismiss()
                            onToggleSplitView()
                        }
                        .testTag("menu_split_view_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Splitscreen,
                            contentDescription = null,
                            tint = if (isSplitView) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isSplitView) "Exit Split" else "Split View",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clickable {
                            onDismiss()
                            onOpenPageTools()
                        }
                        .testTag("menu_page_tools_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Page Tools",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Power Tools Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MenuQuickTile(
                    icon = Icons.Outlined.Terminal,
                    label = "Console",
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = { onDismiss(); onOpenScreen(AppScreen.CONSOLE) },
                    modifier = Modifier.weight(1f).testTag("menu_console_button"),
                )
                MenuQuickTile(
                    icon = Icons.Outlined.Download,
                    label = "Downloads",
                    onClick = { onDismiss(); onOpenScreen(AppScreen.DOWNLOADS) },
                    modifier = Modifier.weight(1f).testTag("menu_downloads_button"),
                )
                MenuQuickTile(
                    icon = if (isSpeaking) Icons.Outlined.StopCircle else Icons.Outlined.VolumeUp,
                    label = if (isSpeaking) "Stop TTS" else "Listen",
                    enabled = !tab.isHome || isSpeaking,
                    tint = if (isSpeaking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    onClick = { onDismiss(); onToggleSpeak() },
                    modifier = Modifier.weight(1f).testTag("menu_tts_button"),
                )
                MenuQuickTile(
                    icon = Icons.Outlined.Translate,
                    label = "Translate",
                    enabled = !tab.isHome,
                    onClick = { onDismiss(); onTranslate() },
                    modifier = Modifier.weight(1f).testTag("menu_translate_button"),
                )
            }

            // Page Utilities Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MenuQuickTile(
                    icon = Icons.Outlined.Screenshot,
                    label = "Full Shot",
                    enabled = !tab.isHome,
                    onClick = { onDismiss(); onFullPageScreenshot() },
                    modifier = Modifier.weight(1f).testTag("menu_fullshot_button"),
                )
                MenuQuickTile(
                    icon = Icons.Outlined.Archive,
                    label = "Archive",
                    enabled = !tab.isHome,
                    onClick = { onDismiss(); onOpenWayback() },
                    modifier = Modifier.weight(1f).testTag("menu_wayback_button"),
                )
                MenuQuickTile(
                    icon = Icons.Outlined.VerticalAlignTop,
                    label = "Top",
                    enabled = !tab.isHome,
                    onClick = { onDismiss(); onScrollTop() },
                    modifier = Modifier.weight(1f),
                )
                MenuQuickTile(
                    icon = Icons.Outlined.VerticalAlignBottom,
                    label = "Bottom",
                    enabled = !tab.isHome,
                    onClick = { onDismiss(); onScrollBottom() },
                    modifier = Modifier.weight(1f),
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Navigation Destinations
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MenuQuickTile(
                    icon = Icons.Outlined.BookmarkBorder,
                    label = "Bookmarks",
                    onClick = { onDismiss(); onOpenScreen(AppScreen.BOOKMARKS) },
                    modifier = Modifier.weight(1f),
                )
                MenuQuickTile(
                    icon = Icons.Outlined.History,
                    label = "History",
                    onClick = { onDismiss(); onOpenScreen(AppScreen.HISTORY) },
                    modifier = Modifier.weight(1f),
                )
                MenuQuickTile(
                    icon = Icons.Outlined.Source,
                    label = "Extracts",
                    onClick = { onDismiss(); onOpenScreen(AppScreen.EXTRACTS) },
                    modifier = Modifier.weight(1f),
                )
                MenuQuickTile(
                    icon = Icons.Outlined.Settings,
                    label = "Settings",
                    onClick = { onDismiss(); onOpenScreen(AppScreen.SETTINGS) },
                    modifier = Modifier.weight(1f),
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Text Zoom Control
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Page text zoom",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onZoomChange((settings.textZoomPercent - 10).coerceAtLeast(75)) },
                            enabled = settings.textZoomPercent > 75,
                            modifier = Modifier.testTag("menu_zoom_out"),
                        ) {
                            Icon(Icons.Outlined.ZoomOut, contentDescription = "Zoom out")
                        }
                        Text(
                            text = "${settings.textZoomPercent}%",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                            modifier = Modifier
                                .clickable { onZoomChange(100) }
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                        )
                        IconButton(
                            onClick = { onZoomChange((settings.textZoomPercent + 10).coerceAtMost(200)) },
                            enabled = settings.textZoomPercent < 200,
                            modifier = Modifier.testTag("menu_zoom_in"),
                        ) {
                            Icon(Icons.Outlined.ZoomIn, contentDescription = "Zoom in")
                        }
                    }
                }
            }

            // Live Toggles
            MenuToggleRow(
                icon = Icons.Outlined.Security,
                label = stringResource(R.string.shield_label),
                checked = settings.trackerShieldEnabled,
                onCheckedChange = onToggleShield,
            )
            MenuToggleRow(
                icon = Icons.Outlined.Javascript,
                label = stringResource(R.string.js_label),
                checked = settings.javaScriptEnabled,
                onCheckedChange = onToggleJs,
            )
            MenuToggleRow(
                icon = Icons.Outlined.DesktopWindows,
                label = stringResource(R.string.desktop_mode),
                checked = tab.desktopMode,
                onCheckedChange = { onToggleDesktop() },
            )
            MenuToggleRow(
                icon = Icons.Outlined.DarkMode,
                label = stringResource(R.string.force_dark_web),
                checked = settings.forceDarkWebPages,
                onCheckedChange = onToggleForceDark,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clickable {
                            onDismiss()
                            onFindInPage()
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Outlined.FindInPage, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Find", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clickable {
                            onDismiss()
                            onOpenFile()
                        }
                        .testTag("menu_open_file_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            Icons.Outlined.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Files", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = IncognitoViolet.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, IncognitoViolet.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clickable {
                            onDismiss()
                            onNewIncognitoTab()
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            Icons.Outlined.VisibilityOff,
                            contentDescription = null,
                            tint = IncognitoViolet,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            "Private",
                            style = MaterialTheme.typography.labelLarge,
                            color = IncognitoViolet,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuQuickTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .height(64.dp)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) tint else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MenuToggleRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Text(text = label, style = MaterialTheme.typography.bodyLarge)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
