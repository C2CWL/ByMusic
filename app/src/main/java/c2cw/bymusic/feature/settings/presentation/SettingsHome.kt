package c2cw.bymusic.feature.settings.presentation

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import c2cw.bymusic.R
import com.sosauce.chocola.app.App
import c2cw.bymusic.app.navigation.navigate
import c2cw.bymusic.feature.online.OnlineDisclaimerDialog
import com.sosauce.chocola.feature.settings.presentation.components.SettingsClickable
import com.sosauce.chocola.feature.settings.presentation.components.SettingsScreen
import com.sosauce.chocola.feature.settings.presentation.components.SettingsSection
import com.sosauce.chocola.feature.settings.presentation.components.SettingsSwitch

private enum class TileAccent(@ColorRes val background: Int) {
    BLUE(R.color.settings_badge_blue),
    TEAL(R.color.settings_badge_teal),
    GREEN(R.color.settings_badge_green),
    VIOLET(R.color.settings_badge_violet),
    PINK(R.color.settings_badge_pink),
    AMBER(R.color.settings_badge_amber),
}

private data class SettingsTile(
    @DrawableRes val icon: Int,
    @StringRes val title: Int,
    @StringRes val description: Int,
    val accent: TileAccent,
    val destination: SettingsScreen? = null,
)

private val statisticsTile = SettingsTile(
    R.drawable.cookie, R.string.bakery, R.string.bakery_desc,
    TileAccent.AMBER, SettingsScreen.Bakery,
)

private val appearanceTiles = listOf(
    SettingsTile(R.drawable.palette, R.string.look_and_feel, R.string.look_and_feel_desc,
        TileAccent.PINK, SettingsScreen.LookAndFeel),
    SettingsTile(R.drawable.navigation, R.string.navigation, R.string.navigation_desc,
        TileAccent.BLUE, SettingsScreen.Navigation),
)

private val playbackTiles = listOf(
    SettingsTile(R.drawable.headphones, R.string.playback_controls, R.string.playback_controls_desc,
        TileAccent.TEAL, SettingsScreen.Playback),
    SettingsTile(R.drawable.lyrics_rounded, R.string.lyrics, R.string.lyrics_settings_desc,
        TileAccent.VIOLET, SettingsScreen.Lyrics),
)

private val libraryTiles = listOf(
    SettingsTile(R.drawable.library, R.string.library, R.string.library_desc,
        TileAccent.GREEN, SettingsScreen.Library),
    SettingsTile(R.drawable.extension, R.string.plugins, R.string.plugins_desc,
        TileAccent.VIOLET, SettingsScreen.Plugins),
    SettingsTile(R.drawable.shield, R.string.online_disclaimer_settings, R.string.online_disclaimer_settings_desc,
        TileAccent.BLUE),
)

private val dataTiles = listOf(
    SettingsTile(R.drawable.backup, R.string.backup_and_restore, R.string.backup_and_restore_desc,
        TileAccent.TEAL, SettingsScreen.Backup),
    SettingsTile(R.drawable.info_rounded, R.string.diag_logs, R.string.diag_logs_desc,
        TileAccent.AMBER, SettingsScreen.Diagnostics),
)

@Composable
internal fun SettingsHome(
    backstack: NavBackStack<NavKey>,
    contentPadding: PaddingValues,
) {
    var showOnlineDisclaimer by rememberSaveable { mutableStateOf(false) }
    val open: (SettingsTile) -> Unit = { tile ->
        if (tile.destination != null) backstack.navigate(tile.destination)
        else showOnlineDisclaimer = true
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(COUITheme.colorScheme.backgroundWithCard).statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "title") {
            Text(
                text = stringResource(R.string.settings),
                style = COUITheme.textStyles.headlineM,
                color = COUITheme.colorScheme.labelPrimary,
                modifier = Modifier.padding(horizontal = 4.dp).semantics { heading() },
            )
        }
        item(key = "about") { SettingsAboutCard() }
        item(key = "statistics") { TileGroup(listOf(statisticsTile), open) }
        item(key = "appearance") {
            TileGroup(appearanceTiles, open)
        }
        item(key = "playback") {
            TileGroup(playbackTiles, open)
        }
        item(key = "library") {
            TileGroup(libraryTiles, open)
        }
        item(key = "network_access") { NetworkAccessSection() }
        item(key = "data") {
            TileGroup(dataTiles, open)
        }
    }

    if (showOnlineDisclaimer) {
        OnlineDisclaimerDialog(
            onAccept = { showOnlineDisclaimer = false },
            onDecline = null,
        )
    }
}

@Composable
private fun TileGroup(
    tiles: List<SettingsTile>,
    onOpen: (SettingsTile) -> Unit,
) {
    SettingsSection {
        tiles.forEach { tile ->
            SettingsHomeRow(tile, onClick = { onOpen(tile) })
        }
    }
}

@Composable
private fun SettingsHomeRow(tile: SettingsTile, onClick: () -> Unit) {
    val colors = COUITheme.colorScheme
    val clickLabel = stringResource(tile.description)
    val arrowScaleX = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    Row(
        modifier = Modifier.fillMaxWidth()
            .clickable(onClickLabel = clickLabel, role = Role.Button, onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(28.dp)
                .background(colorResource(tile.accent.background), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(tile.icon),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = Color.White,
            )
        }
        Text(
            text = stringResource(tile.title),
            modifier = Modifier.weight(1f),
            style = COUITheme.textStyles.bodyM,
            color = colors.labelPrimary,
        )
        Icon(
            painter = painterResource(R.drawable.arrow_right),
            contentDescription = null,
            modifier = Modifier.size(18.dp).scale(scaleX = arrowScaleX, scaleY = 1f),
            tint = colors.labelSecondary,
        )
    }
}

@Composable
private fun NetworkAccessSection() {
    val access = (LocalContext.current.applicationContext as App).networkAccess
    val state by access.status.collectAsStateWithLifecycle()
    SettingsSection(stringResource(R.string.app_network_section)) {
        SettingsSwitch(
            title = stringResource(R.string.app_network_switch),
            description = stringResource(
                when {
                    state.storageError -> R.string.app_network_storage_error
                    state.busy -> R.string.app_network_updating
                    else -> R.string.app_network_description
                }
            ),
            icon = R.drawable.shield,
            checked = state.blocked,
            enabled = !state.busy,
            onCheckedChange = access::setBlocked,
        )
        if (state.storageError) {
            SettingsClickable(
                title = stringResource(R.string.app_network_retry),
                onClick = { access.setBlocked(true) },
            )
        }
    }
}
