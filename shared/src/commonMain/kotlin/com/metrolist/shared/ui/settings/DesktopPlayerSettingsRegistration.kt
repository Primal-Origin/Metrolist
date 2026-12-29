package com.metrolist.shared.ui.settings

import androidx.compose.runtime.Composable
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.desktop_player_bar_setting
import com.metrolist.shared.generated.resources.desktop_player_bottom_bar
import com.metrolist.shared.generated.resources.desktop_player_layout
import com.metrolist.shared.generated.resources.desktop_player_lyrics_below_cover
import com.metrolist.shared.generated.resources.desktop_player_panel_left
import com.metrolist.shared.generated.resources.desktop_player_settings
import com.metrolist.shared.generated.resources.desktop_player_settings_description
import com.metrolist.shared.generated.resources.layout
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.icons.MetrolistIcons
import org.jetbrains.compose.resources.stringResource

/** Everything the desktop player adds, on one page. Its main switch hides the rest while the layout is off. */
@Composable
internal fun SettingsUiRegistryBuilder.registerDesktopPlayerSettings(host: SharedSettingsHost) {
    if (host.platform != SettingsPlatform.DESKTOP) return
    val settings = Settings.shared
    page(
        id = SettingsPageId.DESKTOP_PLAYER,
        title = stringResource(Res.string.desktop_player_settings),
        subtitle = stringResource(Res.string.desktop_player_settings_description),
        icon = MetrolistIcons.Outlined.Devices,
        tone = SettingsTone.PURPLE,
    ) {
        group("desktopPlayer", "") {
            mainSwitch(
                id = "desktopPlayerLayout",
                title = stringResource(Res.string.desktop_player_layout),
                checked = settings.desktopPlayerLayout,
            ) { settings.desktopPlayerLayout = it }
        }
        group("layout", stringResource(Res.string.layout)) {
            switch(
                id = "desktopPlayerBottomBar",
                title = stringResource(Res.string.desktop_player_bottom_bar),
                checked = settings.desktopPlayerBottomBar,
                enabled = settings.desktopPlayerLayout,
            ) { settings.desktopPlayerBottomBar = it }
            switch(
                id = "desktopPlayerPanelLeft",
                title = stringResource(Res.string.desktop_player_panel_left),
                checked = settings.desktopPlayerPanelLeft,
                enabled = settings.desktopPlayerLayout,
            ) { settings.desktopPlayerPanelLeft = it }
            // The bar under the app is separate from the expanded player, so the main switch leaves it alone.
            switch(
                id = "desktopShellPlayerBar",
                title = stringResource(Res.string.desktop_player_bar_setting),
                checked = settings.desktopShellPlayerBar,
            ) { settings.desktopShellPlayerBar = it }
        }
        group("lyrics", stringResource(Res.string.lyrics)) {
            switch(
                id = "desktopPlayerLyricsBelowCover",
                title = stringResource(Res.string.desktop_player_lyrics_below_cover),
                checked = settings.desktopPlayerLyricsBelowCover,
                enabled = settings.desktopPlayerLayout,
            ) { settings.desktopPlayerLyricsBelowCover = it }
        }
    }
}
