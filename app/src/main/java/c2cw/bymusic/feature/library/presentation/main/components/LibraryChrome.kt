@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package c2cw.bymusic.feature.library.presentation.main.components

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton as MaterialIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import c2cw.bymusic.R
import c2cw.bymusic.core.designsystem.theme.isEffectiveDark
import com.sosauce.chocola.core.presentation.navigation.Screen
import c2cw.bymusic.core.presentation.preferences.rememberAppTheme
import c2cw.bymusic.core.presentation.preferences.rememberOledBlack
import c2cw.bymusic.feature.library.presentation.main.LibrarySection
import c2cw.bymusic.feature.settings.presentation.SettingsAboutCard
import com.sosauce.chocola.feature.settings.presentation.components.SettingsScreen
import io.github.suqi8.coui.kmp.basic.CancelButton
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.InputField
import io.github.suqi8.coui.kmp.basic.SearchBar
import io.github.suqi8.coui.kmp.basic.ToolbarFloatingSearchBar
import io.github.suqi8.coui.kmp.basic.ToolbarSearchAnchor
import io.github.suqi8.coui.kmp.basic.rememberToolbarSearchState
import io.github.suqi8.coui.kmp.basic.toolbarSearchEntry
import io.github.suqi8.coui.kmp.basic.toolbarSearchItem

@Composable
fun LibraryTopBar(
    handleBack: Boolean,
    textFieldState: TextFieldState,
    onOpenDrawer: () -> Unit,
) {
    val searchState = rememberToolbarSearchState(initiallyExpanded = textFieldState.text.isNotEmpty())
    fun closeSearch() {
        textFieldState.edit { replace(0, length, "") }
        searchState.collapse()
    }
    BackHandler(enabled = handleBack && searchState.expanded) { closeSearch() }
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth()) {
        ToolbarSearchAnchor(state = searchState) {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MaterialIconButton(
                    modifier = Modifier.size(48.dp).toolbarSearchItem(searchState),
                    onClick = { if (searchState.expanded) closeSearch() else onOpenDrawer() },
                ) {
                    Icon(
                        painterResource(R.drawable.menu), stringResource(R.string.navigation),
                        modifier = Modifier.size(22.dp), tint = colors.onSurface,
                    )
                }
                Text(
                    text = stringResource(R.string.tracks),
                    modifier = Modifier.weight(1f),
                    color = colors.onSurface.copy(alpha = searchState.toolbarTitleAlpha),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                )
                MaterialIconButton(
                    modifier = Modifier.size(48.dp).toolbarSearchEntry(searchState),
                    onClick = { searchState.expand() },
                ) {
                    Icon(
                        painterResource(R.drawable.search), stringResource(R.string.search_here),
                        modifier = Modifier.size(22.dp), tint = colors.onSurface,
                    )
                }
            }
        }
        ToolbarFloatingSearchBar(
            state = searchState,
            modifier = Modifier.statusBarsPadding(),
        ) {
            SearchBar(
                inputField = {
                    InputField(
                        query = textFieldState.text.toString(),
                        onQueryChange = { query -> textFieldState.edit { replace(0, length, query) } },
                        onSearch = {},
                        expanded = searchState.expanded,
                        onExpandedChange = { expanded ->
                            if (expanded) searchState.expand() else closeSearch()
                        },
                        label = stringResource(R.string.search_here),
                    )
                },
                expanded = searchState.expanded,
                onExpandedChange = { expanded ->
                    if (expanded) searchState.expand() else closeSearch()
                },
                outsideEndAction = {
                    CancelButton(text = stringResource(R.string.cancel), onClick = { closeSearch() })
                },
            ) {}
        }
    }
}

@Composable
private fun DrawerRow(
    label: Int,
    icon: Int,
    accent: Color,
    selectionColor: Color = Color.Transparent,
    selected: Boolean? = null,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    val background = if (selected == true) selectionColor else Color.Transparent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { selected?.let { this.selected = it } }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = accent,
        )
        Text(
            text = stringResource(label),
            color = colors.onSurface,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected == true) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
private fun DrawerGroup(label: Int, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(label),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(start = 10.dp, top = 4.dp, bottom = 4.dp).semantics { heading() },
        )
        content()
    }
}

@Composable
fun LibraryDrawerSheet(
    onClose: () -> Unit,
    selectedSection: LibrarySection,
    groupByFolders: Boolean,
    onGroupByFoldersChange: (Boolean) -> Unit,
    onSelectSection: (LibrarySection) -> Unit,
    onScan: () -> Unit,
    onNavigate: (Screen) -> Unit,
) {
    val theme by rememberAppTheme()
    val activity = LocalActivity.current
    val dark = isEffectiveDark(theme, isSystemInDarkTheme())
    val colors = MaterialTheme.colorScheme
    val oledBlack by rememberOledBlack()
    val drawerColor = when {
        dark && oledBlack -> Color.Black
        dark -> colorResource(R.color.drawer_neutral_dark)
        else -> colorResource(R.color.drawer_neutral_light)
    }
    val selectionColor = colorResource(if (dark) R.color.drawer_selection_dark else R.color.drawer_selection_light)
    var showAbout by rememberSaveable { mutableStateOf(false) }
    fun closeThen(action: () -> Unit) {
        onClose()
        action()
    }

    fun open(screen: Screen) = closeThen { onNavigate(screen) }
    fun select(section: LibrarySection) = closeThen { onSelectSection(section) }

    ModalDrawerSheet(
        modifier = Modifier.width(212.dp),
        drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
        drawerContainerColor = drawerColor,
        windowInsets = WindowInsets.safeDrawing,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DrawerShortcut(R.string.drawer_exit_app, R.drawable.drawer_exit, colors.error) {
                    closeThen { activity?.finishAndRemoveTask() }
                }
                DrawerShortcut(R.string.queue, R.drawable.queue, colors.tertiary) {
                    open(Screen.Queue)
                }
                DrawerShortcut(R.string.equalizer, R.drawable.eq, colors.primary) {
                    open(Screen.Settings(SettingsScreen.Playback))
                }
            }
            DrawerGroup(R.string.library) {
                DrawerRow(
                    label = R.string.tracks,
                    icon = R.drawable.music_note,
                    accent = colors.primary,
                    selectionColor = selectionColor,
                    selected = selectedSection == LibrarySection.Tracks && !groupByFolders,
                ) {
                    select(LibrarySection.Tracks)
                    if (groupByFolders) onGroupByFoldersChange(false)
                }
                DrawerRow(
                    label = R.string.albums,
                    icon = R.drawable.album_filled,
                    accent = colors.error,
                    selectionColor = selectionColor,
                    selected = selectedSection == LibrarySection.Albums,
                ) { select(LibrarySection.Albums) }
                DrawerRow(
                    label = R.string.artists,
                    icon = R.drawable.artists_filled,
                    accent = colors.tertiary,
                    selectionColor = selectionColor,
                    selected = selectedSection == LibrarySection.Artists,
                ) { select(LibrarySection.Artists) }
                DrawerRow(
                    label = R.string.drawer_folders,
                    icon = R.drawable.folder_rounded,
                    accent = colors.secondary,
                    selectionColor = selectionColor,
                    selected = selectedSection == LibrarySection.Tracks && groupByFolders,
                ) {
                    select(LibrarySection.Tracks)
                    if (!groupByFolders) onGroupByFoldersChange(true)
                }
                DrawerRow(
                    label = R.string.playlists,
                    icon = R.drawable.queue_music_rounded,
                    accent = colors.primary,
                    selectionColor = selectionColor,
                    selected = selectedSection == LibrarySection.Playlists,
                ) { select(LibrarySection.Playlists) }
                DrawerRow(
                    label = R.string.favorite,
                    icon = R.drawable.favorite,
                    accent = colors.error,
                    selectionColor = selectionColor,
                    selected = selectedSection == LibrarySection.Favorites,
                ) { select(LibrarySection.Favorites) }
            }
            DrawerGroup(R.string.drawer_tools_heading) {
                DrawerRow(
                    label = R.string.online_music,
                    icon = R.drawable.cloud,
                    accent = colors.primary,
                    selectionColor = selectionColor,
                    selected = selectedSection == LibrarySection.Online,
                ) { select(LibrarySection.Online) }
                DrawerRow(R.string.drawer_scan_music, R.drawable.library, colors.secondary) {
                    closeThen(onScan)
                }
                DrawerRow(R.string.library_setup, R.drawable.folder_rounded, colors.tertiary) {
                    open(Screen.Settings(SettingsScreen.Library))
                }
                DrawerRow(R.string.drawer_statistics, R.drawable.calendar_filled, colors.error) {
                    open(Screen.Settings(SettingsScreen.Bakery))
                }
                DrawerRow(R.string.settings, R.drawable.settings_filled, colors.secondary) {
                    open(Screen.Settings())
                }
                DrawerRow(R.string.about, R.drawable.info_filled, colors.primary) {
                    closeThen { showAbout = true }
                }
            }
        }
    }
    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text(stringResource(R.string.about)) },
            text = { SettingsAboutCard() },
            confirmButton = {
                TextButton(onClick = { showAbout = false }) {
                    Text(stringResource(R.string.close))
                }
            },
        )
    }
}

@Composable
private fun DrawerShortcut(label: Int, icon: Int, tint: Color, onClick: () -> Unit) {
    MaterialIconButton(onClick = onClick) {
        Icon(
            painter = painterResource(icon),
            contentDescription = stringResource(label),
            modifier = Modifier.size(20.dp),
            tint = tint,
        )
    }
}
