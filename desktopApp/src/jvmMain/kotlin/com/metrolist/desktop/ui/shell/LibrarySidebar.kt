/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.desktop.ui.shell

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.TooltipArea
import androidx.compose.foundation.TooltipPlacement
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import com.metrolist.desktop.state.app.UiState
import com.metrolist.desktop.state.content.LibraryContentState
import com.metrolist.desktop.state.content.LibraryState
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.albums
import com.metrolist.shared.generated.resources.artists
import com.metrolist.shared.generated.resources.collapse
import com.metrolist.shared.generated.resources.create_playlist
import com.metrolist.shared.generated.resources.desktop_sidebar_your_library
import com.metrolist.shared.generated.resources.edit_sidebar
import com.metrolist.shared.generated.resources.expand
import com.metrolist.shared.generated.resources.playlists
import com.metrolist.shared.settings.NavigationId
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.DropdownMenu
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.menu.cursorContextMenu
import com.metrolist.shared.ui.menu.rememberCursorContextMenuState
import com.metrolist.shared.ui.navigation.AdaptiveNavigationItem
import com.metrolist.shared.ui.navigation.LocalNavigator
import com.metrolist.shared.ui.navigation.Screen
import org.jetbrains.compose.resources.stringResource

private val RowShape = RoundedCornerShape(10.dp)
private val ArtShape = RoundedCornerShape(6.dp)
private val SidebarPadding = 8.dp

/** Icons and covers sit in a column this wide, so they stay put when the sidebar opens and stay centred in the rail. */
private val IconColumnWidth = SidebarRailWidth - SidebarPadding * 2

private var sidebarFilter by mutableStateOf(SidebarFilter.PLAYLISTS)

/** The pages beside a library sidebar. Windows too narrow to dock it open it over the page instead. */
@Composable
internal fun SidebarScaffold(
    navItems: List<AdaptiveNavigationItem<String>>,
    selectedKey: String?,
    onSelect: (String) -> Unit,
    content: @Composable () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val windowWidth =
        with(LocalDensity.current) {
            LocalWindowInfo.current.containerSize.width
                .toDp()
        }
    val route = LocalNavigator.current.state.currentRoute
    val canDock = windowWidth >= SidebarDockMinWidth
    var floatingRequested by remember { mutableStateOf(false) }
    LaunchedEffect(canDock, route) { floatingRequested = false }
    val layout = sidebarLayout(windowWidth, Settings.shared.desktopSidebarFolded, floatingRequested)
    val listState = rememberLazyListState()

    if (!PlayerState.isExpanded) {
        LifecycleStartEffect(Unit) {
            LibraryContentState.setActive(true)
            onStopOrDispose { LibraryContentState.setActive(false) }
        }
    }
    val sidebar: @Composable (Boolean) -> Unit = { open ->
        Sidebar(
            open = open,
            navItems = navItems,
            selectedKey = selectedKey,
            onSelect = {
                floatingRequested = false
                onSelect(it)
            },
            route = route,
            listState = listState,
            onToggle = {
                if (canDock) {
                    Settings.shared.desktopSidebarFolded = !Settings.shared.desktopSidebarFolded
                } else {
                    floatingRequested = !floatingRequested
                }
            },
            onEntryClick = { floatingRequested = false },
        )
    }

    Box(Modifier.fillMaxSize().background(colorScheme.surfaceContainer)) {
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.width(layout.dockedWidth).fillMaxHeight()) {
                if (!layout.floating) sidebar(layout.dockedOpen)
            }
            Box(Modifier.weight(1f).fillMaxHeight()) {
                CompositionLocalProvider(LocalContentColor provides colorScheme.onSurface, content = content)
            }
        }
        if (layout.floating) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(colorScheme.scrim.copy(alpha = 0.5f))
                    .pointerInput(Unit) { detectTapGestures { floatingRequested = false } },
            )
            Surface(
                modifier = Modifier.width(SidebarOpenWidth).fillMaxHeight(),
                color = colorScheme.surfaceContainer,
                shadowElevation = 8.dp,
            ) {
                sidebar(true)
            }
        }
    }
}

@Composable
private fun Sidebar(
    open: Boolean,
    navItems: List<AdaptiveNavigationItem<String>>,
    selectedKey: String?,
    onSelect: (String) -> Unit,
    route: Screen,
    listState: LazyListState,
    onToggle: () -> Unit,
    onEntryClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    // Read here so a track change redraws the sidebar and leaves the page beside it alone.
    val entries = sidebarEntries(sidebarFilter, route)
    Column(
        Modifier.fillMaxSize().padding(SidebarPadding),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(Modifier.width(IconColumnWidth), contentAlignment = Alignment.Center) {
            IconButton(onClick = onToggle) {
                Icon(
                    MetrolistIcons.Default.Menu,
                    stringResource(if (open) Res.string.collapse else Res.string.expand),
                    Modifier.size(22.dp),
                )
            }
        }
        NavRows(open, navItems, selectedKey, onSelect)
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            color = colorScheme.outlineVariant,
        )
        if (open) {
            LibraryHeader(
                onCreate = {
                    UiState.createPlaylistRequested = true
                    onSelect(NavigationId.LIBRARY)
                },
            )
            FilterTabs()
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(entries, key = { it.key }) { entry ->
                EntryRow(
                    open = open,
                    entry = entry,
                    onClick = {
                        onEntryClick()
                        entry.onClick()
                    },
                )
            }
        }
    }
}

@Composable
private fun NavRows(
    open: Boolean,
    navItems: List<AdaptiveNavigationItem<String>>,
    selectedKey: String?,
    onSelect: (String) -> Unit,
) {
    val menu = rememberCursorContextMenuState()
    val editLabel = stringResource(Res.string.edit_sidebar)
    Box(Modifier.cursorContextMenu(menu)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            navItems.forEach { item ->
                val selected = item.key == selectedKey
                NavRow(
                    open = open,
                    icon = if (selected) item.selectedIcon else item.icon,
                    label = item.label,
                    selected = selected,
                    onClick = { onSelect(item.key) },
                )
            }
        }
        DropdownMenu(expanded = menu.expanded, onDismissRequest = menu::dismiss, offset = menu.offset) {
            DropdownMenuItem(
                text = { Text(editLabel) },
                onClick = {
                    menu.dismiss()
                    LibraryState.isEditingSidebar = true
                },
            )
        }
    }
}

@Composable
private fun NavRow(
    open: Boolean,
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val tint = if (selected) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant
    WithTooltip(label, enabled = !open) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RowShape)
                .background(if (selected) colorScheme.secondaryContainer else Color.Transparent)
                .selectable(selected = selected, role = Role.Tab, onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(IconColumnWidth), contentAlignment = Alignment.Center) {
                Icon(icon, if (open) null else label, Modifier.size(22.dp), tint = tint)
            }
            if (open) {
                Text(
                    label,
                    style = MaterialTheme.typography.titleSmall,
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun LibraryHeader(onCreate: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(Res.string.desktop_sidebar_your_library),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onCreate) {
            Icon(MetrolistIcons.Default.Add, stringResource(Res.string.create_playlist), Modifier.size(20.dp))
        }
    }
}

@Composable
private fun FilterTabs() {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SidebarFilter.entries.forEach { filter ->
            val selected = filter == sidebarFilter
            val label =
                stringResource(
                    when (filter) {
                        SidebarFilter.PLAYLISTS -> Res.string.playlists
                        SidebarFilter.ALBUMS -> Res.string.albums
                        SidebarFilter.ARTISTS -> Res.string.artists
                    },
                )
            Box(
                Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selected) colorScheme.surfaceContainerHighest else Color.Transparent)
                    .selectable(selected = selected, role = Role.Tab) { sidebarFilter = filter },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun EntryRow(
    open: Boolean,
    entry: SidebarEntry,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val titleColor = if (entry.isPlaying) colorScheme.primary else colorScheme.onSurface
    WithTooltip(entry.title, enabled = !open) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RowShape)
                .background(if (entry.isSelected) colorScheme.surfaceContainerHighest else Color.Transparent)
                .selectable(selected = entry.isSelected, onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(IconColumnWidth), contentAlignment = Alignment.Center) {
                entry.artwork(Modifier.size(44.dp).clip(if (entry.isRound) CircleShape else ArtShape))
            }
            if (open) {
                Column(Modifier.weight(1f).padding(start = 4.dp)) {
                    Text(
                        entry.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (entry.subtitle.isNotBlank()) {
                        Text(
                            entry.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (entry.isPlaying) {
                    Icon(
                        MetrolistIcons.AutoMirrored.Filled.VolumeUp,
                        null,
                        Modifier.padding(horizontal = 8.dp).size(16.dp),
                        tint = colorScheme.primary,
                    )
                }
                Spacer(Modifier.width(4.dp))
            }
        }
    }
}

/** The rail has no labels, so hovering names what an icon or cover is. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WithTooltip(
    text: String,
    enabled: Boolean,
    content: @Composable () -> Unit,
) {
    if (!enabled) {
        content()
        return
    }
    TooltipArea(
        tooltip = {
            Surface(shape = ArtShape, color = MaterialTheme.colorScheme.inverseSurface) {
                Text(
                    text,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.inverseOnSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        },
        tooltipPlacement = TooltipPlacement.CursorPoint(offset = DpOffset(16.dp, 0.dp)),
        content = content,
    )
}
