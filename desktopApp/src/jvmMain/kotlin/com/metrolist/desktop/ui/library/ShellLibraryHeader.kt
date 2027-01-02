/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.desktop.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.metrolist.desktop.ui.shell.ShellChip
import com.metrolist.desktop.ui.shell.ShellChips
import com.metrolist.shared.constants.AlbumFilter
import com.metrolist.shared.constants.ArtistFilter
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.clear
import com.metrolist.shared.generated.resources.display_density
import com.metrolist.shared.generated.resources.filter_all
import com.metrolist.shared.generated.resources.filter_library
import com.metrolist.shared.generated.resources.liked
import com.metrolist.shared.generated.resources.subscribed
import com.metrolist.shared.model.SortDirection
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.menu.CursorDropdownMenu
import com.metrolist.shared.ui.screens.LibraryFilter
import com.metrolist.shared.ui.screens.LibraryHeaderState
import org.jetbrains.compose.resources.stringResource

private val ControlShape = RoundedCornerShape(6.dp)
private val ControlHeight = 36.dp
private val GridColumnChoices = 2..5

/** The title with search, sort and view beside it, then the filter chips. */
@Composable
internal fun ShellLibraryHeader(
    header: LibraryHeaderState,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(Res.string.filter_library),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            header.onSearchQueryChange?.let { onChange ->
                SearchField(header.searchQuery, header.text.searchPlaceholder, onChange, Modifier.weight(1.2f, fill = false))
            }
            SortControl(header)
            if (header.isGridView) DensityControl()
            IconControl(
                icon = if (header.isGridView) MetrolistIcons.AutoMirrored.Outlined.List else MetrolistIcons.Default.GridView,
                label = if (header.isGridView) header.text.list else header.text.grid,
            ) { header.onGridViewChange(!header.isGridView) }
        }
        ShellChips(
            options = header.filters,
            selected = header.selectedFilter,
            allLabel = stringResource(Res.string.filter_all),
            label = { header.text.filterLabels.getValue(it) },
            onSelect = header.onFilterChange,
        ) {
            if (header.selectedFilter == LibraryFilter.ALBUMS) {
                AlbumFilter.entries.forEach { filter ->
                    val label = if (filter == AlbumFilter.LIKED) Res.string.liked else Res.string.filter_library
                    ShellChip(stringResource(label), Settings.shared.albumFilter == filter) { Settings.shared.albumFilter = filter }
                }
            }
            if (header.selectedFilter == LibraryFilter.ARTISTS) {
                ArtistFilter.entries.forEach { filter ->
                    val label = if (filter == ArtistFilter.LIKED) Res.string.subscribed else Res.string.filter_library
                    ShellChip(stringResource(label), Settings.shared.artistFilter == filter) { Settings.shared.artistFilter = filter }
                }
            }
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier
            .widthIn(max = 280.dp)
            .height(ControlHeight)
            .clip(ControlShape)
            .background(colorScheme.onSurface.copy(alpha = 0.08f))
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(MetrolistIcons.Default.Search, null, Modifier.size(18.dp), tint = colorScheme.onSurfaceVariant)
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colorScheme.onSurface),
                cursorBrush = SolidColor(colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                MetrolistIcons.Default.Close,
                stringResource(Res.string.clear),
                Modifier.size(18.dp).clickable { onQueryChange("") },
                tint = colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SortControl(header: LibraryHeaderState) {
    var open by remember { mutableStateOf(false) }
    val ascending = header.sortDirection == SortDirection.ASCENDING
    val arrow = if (ascending) MetrolistIcons.Outlined.KeyboardArrowUp else MetrolistIcons.Rounded.KeyboardArrowDown
    Box {
        Row(
            Modifier
                .height(ControlHeight)
                .clip(ControlShape)
                .clickable { open = true }
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                header.text.sortLabels.getValue(header.sortType),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Icon(arrow, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        CursorDropdownMenu(open, DpOffset.Zero, { open = false }) {
            header.sortOptions.forEach { option ->
                val selected = option == header.sortType
                DropdownMenuItem(
                    text = { Text(header.text.sortLabels.getValue(option)) },
                    trailingIcon = { if (selected) Icon(arrow, null, Modifier.size(18.dp)) },
                    // Picking the sort in use flips its direction.
                    onClick = {
                        if (selected) {
                            header.onSortDirectionChange(if (ascending) SortDirection.DESCENDING else SortDirection.ASCENDING)
                        } else {
                            header.onSortChange(option)
                        }
                        open = false
                    },
                )
            }
        }
    }
}

@Composable
private fun DensityControl() {
    var open by remember { mutableStateOf(false) }
    Box {
        IconControl(MetrolistIcons.Outlined.Tune, stringResource(Res.string.display_density)) { open = true }
        CursorDropdownMenu(open, DpOffset.Zero, { open = false }) {
            GridColumnChoices.forEach { columns ->
                DropdownMenuItem(
                    text = { Text(columns.toString()) },
                    trailingIcon = {
                        if (Settings.shared.libraryGridColumns == columns) Icon(MetrolistIcons.Default.Check, null, Modifier.size(18.dp))
                    },
                    onClick = {
                        Settings.shared.libraryGridColumns = columns
                        open = false
                    },
                )
            }
        }
    }
}

@Composable
private fun IconControl(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Box(
        Modifier.size(ControlHeight).clip(ControlShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
