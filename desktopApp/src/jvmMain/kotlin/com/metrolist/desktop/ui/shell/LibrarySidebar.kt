/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.desktop.ui.shell

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.TooltipArea
import androidx.compose.foundation.TooltipPlacement
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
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
import com.metrolist.shared.generated.resources.desktop_sidebar_browse
import com.metrolist.shared.generated.resources.desktop_sidebar_your_library
import com.metrolist.shared.generated.resources.edit_sidebar
import com.metrolist.shared.generated.resources.expand
import com.metrolist.shared.generated.resources.playlists
import com.metrolist.shared.generated.resources.search
import com.metrolist.shared.generated.resources.sort_by_create_date
import com.metrolist.shared.generated.resources.sort_by_name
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

private val PanelShape = RoundedCornerShape(8.dp)
private val RowShape = RoundedCornerShape(6.dp)
private val ArtShape = RoundedCornerShape(4.dp)
private val SidebarPadding = 8.dp

/** Icons and covers sit in a column this wide, so they stay put when the sidebar opens and stay centred in the rail. */
private val IconColumnWidth = SidebarRailWidth - SidebarPadding * 2

private var sidebarFilter by mutableStateOf(SidebarFilter.PLAYLISTS)
private var sortByName by mutableStateOf(false)
private var searching by mutableStateOf(false)
private var query by mutableStateOf("")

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
    val panels = colorScheme.shellPanels()
    val sidebar: @Composable (Boolean) -> Unit = { open ->
        SidebarTheme(panels) {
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
                contentColor = colorScheme.onSurface,
                shadowElevation = 8.dp,
            ) {
                sidebar(true)
            }
        }
    }
}

/** The panels sit outside any Surface, so they need their content color set or icons draw black. */
@Composable
private fun SidebarTheme(
    colorScheme: ColorScheme,
    content: @Composable () -> Unit,
) {
    MaterialTheme(colorScheme = colorScheme) {
        CompositionLocalProvider(LocalContentColor provides colorScheme.onSurface, content = content)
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
    Column(
        Modifier.fillMaxSize().padding(start = SidebarPadding, end = SidebarPadding, bottom = SidebarPadding),
        verticalArrangement = Arrangement.spacedBy(SidebarPadding),
    ) {
        NavPanel(open, navItems, selectedKey, onSelect)
        LibraryPanel(
            open = open,
            route = route,
            listState = listState,
            onToggle = onToggle,
            onEntryClick = onEntryClick,
            onCreate = {
                UiState.createPlaylistRequested = true
                onSelect(NavigationId.LIBRARY)
            },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun Panel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier.fillMaxWidth().clip(PanelShape).background(MaterialTheme.colorScheme.surface),
        content = content,
    )
}

/** The pages that have no place in the library list, which can be tucked away to give it the height. */
@Composable
private fun NavPanel(
    open: Boolean,
    navItems: List<AdaptiveNavigationItem<String>>,
    selectedKey: String?,
    onSelect: (String) -> Unit,
) {
    val folded = Settings.shared.desktopSidebarNavFolded
    val toggle = { Settings.shared.desktopSidebarNavFolded = !folded }
    val chevron = if (folded) MetrolistIcons.Outlined.KeyboardArrowDown else MetrolistIcons.Outlined.KeyboardArrowUp
    val label = stringResource(Res.string.desktop_sidebar_browse)
    Panel {
        Row(
            Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clickable(onClickLabel = stringResource(if (folded) Res.string.expand else Res.string.collapse), onClick = toggle),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (open) {
                Text(
                    label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).padding(start = 20.dp),
                )
                Icon(chevron, null, Modifier.padding(end = 12.dp).size(20.dp))
            } else {
                Box(Modifier.width(IconColumnWidth), contentAlignment = Alignment.Center) {
                    Icon(chevron, label, Modifier.size(20.dp))
                }
            }
        }
        if (!folded) NavRows(open, navItems, selectedKey, onSelect)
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
    Box(Modifier.cursorContextMenu(menu).padding(bottom = 4.dp)) {
        Column {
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
private fun LibraryPanel(
    open: Boolean,
    route: Screen,
    listState: LazyListState,
    onToggle: () -> Unit,
    onEntryClick: () -> Unit,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Read here so a track change redraws the sidebar and leaves the page beside it alone.
    val all = sidebarEntries(sidebarFilter, route)
    val entries =
        if (!open) {
            all
        } else {
            val matching = if (query.isBlank()) all else all.filter { it.title.contains(query.trim(), ignoreCase = true) }
            // The automatic playlists stay pinned above the sorted ones.
            if (sortByName) {
                val (pinned, rest) = matching.partition { it.key.startsWith("auto:") }
                pinned + rest.sortedBy { it.title.lowercase() }
            } else {
                matching
            }
        }
    Panel(modifier) {
        LibraryHeader(open, onToggle, onCreate)
        if (open) {
            FilterChips()
            SearchAndSort()
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            state = listState,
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

/** The title folds the whole sidebar to its covers and opens it again. */
@Composable
private fun LibraryHeader(
    open: Boolean,
    onToggle: () -> Unit,
    onCreate: () -> Unit,
) {
    val title = stringResource(Res.string.desktop_sidebar_your_library)
    val toggleLabel = stringResource(if (open) Res.string.collapse else Res.string.expand)
    val create = stringResource(Res.string.create_playlist)
    if (open) {
        Row(
            Modifier.fillMaxWidth().height(48.dp).padding(end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f).fillMaxHeight().clickable(onClickLabel = toggleLabel, onClick = onToggle),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.width(IconColumnWidth), contentAlignment = Alignment.Center) {
                    Icon(MetrolistIcons.Default.Menu, null, Modifier.size(22.dp))
                }
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onCreate) {
                Icon(MetrolistIcons.Default.Add, create, Modifier.size(20.dp))
            }
        }
    } else {
        Column(Modifier.width(IconColumnWidth), horizontalAlignment = Alignment.CenterHorizontally) {
            IconButton(onClick = onToggle) {
                Icon(MetrolistIcons.Default.Menu, toggleLabel, Modifier.size(22.dp))
            }
            IconButton(onClick = onCreate) {
                Icon(MetrolistIcons.Default.Add, create, Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun FilterChips() {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                    .height(30.dp)
                    .clip(RowShape)
                    .background(if (selected) colorScheme.onSurface else colorScheme.surfaceContainerHighest)
                    .selectable(selected = selected, role = Role.Tab) { sidebarFilter = filter }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) colorScheme.surface else colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SearchAndSort() {
    val colorScheme = MaterialTheme.colorScheme
    val search = stringResource(Res.string.search)
    val focus = remember { FocusRequester() }
    val close = {
        searching = false
        query = ""
    }
    Row(
        Modifier.fillMaxWidth().height(40.dp).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = {
                if (searching) {
                    close()
                } else {
                    searching = true
                }
            },
        ) {
            Icon(
                if (searching) MetrolistIcons.Default.Close else MetrolistIcons.Default.Search,
                search,
                Modifier.size(18.dp),
                tint = colorScheme.onSurfaceVariant,
            )
        }
        if (searching) {
            LaunchedEffect(Unit) { focus.requestFocus() }
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colorScheme.onSurface),
                cursorBrush = SolidColor(colorScheme.primary),
                modifier =
                    Modifier
                        .weight(1f)
                        .focusRequester(focus)
                        .onPreviewKeyEvent { event ->
                            (event.key == Key.Escape && event.type == KeyEventType.KeyDown).also { if (it) close() }
                        },
            )
        } else {
            Spacer(Modifier.weight(1f))
        }
        Text(
            stringResource(if (sortByName) Res.string.sort_by_name else Res.string.sort_by_create_date),
            style = MaterialTheme.typography.labelMedium,
            color = colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier =
                Modifier
                    .clip(RowShape)
                    .clickable { sortByName = !sortByName }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
        )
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
