/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.desktop.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.metrolist.desktop.state.app.DesktopNavigation
import com.metrolist.desktop.state.app.UiState
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.home
import com.metrolist.shared.generated.resources.settings
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.navigation.LocalNavigator
import com.metrolist.shared.ui.navigation.Screen
import org.jetbrains.compose.resources.stringResource

private val ButtonShape = RoundedCornerShape(10.dp)

/** Home, Settings and the search field between them share one height. */
internal val ShellFieldHeight = 40.dp

/** Home and Settings at equal size on either side keep the search field in the middle of the window. */
@Composable
internal fun ShellSearchRow(search: @Composable (Modifier, Shape?) -> Unit) {
    val atHome = LocalNavigator.current.state.currentRoute == Screen.Home
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SquareButton(
            icon = if (atHome) MetrolistIcons.Default.Home else MetrolistIcons.Outlined.Home,
            label = stringResource(Res.string.home),
            selected = atHome,
            onClick = {
                UiState.showSettings = false
                DesktopNavigation.navigate(Screen.Home)
            },
        )
        search(Modifier.weight(1f, fill = false), ButtonShape)
        SquareButton(
            icon = MetrolistIcons.Outlined.Settings,
            label = stringResource(Res.string.settings),
            selected = UiState.showSettings,
            onClick = {
                UiState.showThemeSettings = false
                UiState.showSettings = true
            },
        )
    }
}

@Composable
private fun SquareButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        Modifier
            .size(ShellFieldHeight)
            .clip(ButtonShape)
            .background(if (selected) colorScheme.secondaryContainer else colorScheme.surfaceContainerHigh)
            .selectable(selected = selected, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            label,
            Modifier.size(22.dp),
            tint = if (selected) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
        )
    }
}
