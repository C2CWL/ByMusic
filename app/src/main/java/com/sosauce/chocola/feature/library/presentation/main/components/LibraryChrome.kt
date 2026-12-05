@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.sosauce.chocola.feature.library.presentation.main.components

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton as MaterialIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sosauce.chocola.R
import com.sosauce.chocola.core.designsystem.theme.isEffectiveDark
import com.sosauce.chocola.core.presentation.navigation.Screen
import com.sosauce.chocola.core.presentation.preferences.rememberAppTheme
import com.sosauce.chocola.core.presentation.preferences.rememberLibraryBackground
import com.sosauce.chocola.feature.library.presentation.main.LibrarySection
import com.sosauce.chocola.feature.settings.presentation.SettingsAboutCard
import com.sosauce.chocola.feature.settings.presentation.components.SettingsScreen
import io.github.suqi8.coui.kmp.basic.CancelButton
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.InputField
import io.github.suqi8.coui.kmp.basic.SearchBar
import io.github.suqi8.coui.kmp.basic.SmallTopAppBar
import io.github.suqi8.coui.kmp.basic.ToolbarFloatingSearchBar
import io.github.suqi8.coui.kmp.basic.ToolbarSearchAnchor
import io.github.suqi8.coui.kmp.basic.rememberToolbarSearchState
import io.github.suqi8.coui.kmp.basic.toolbarSearchEntry
import io.github.suqi8.coui.kmp.basic.toolbarSearchItem
import io.github.suqi8.coui.kmp.theme.COUITheme

@Composable
fun LibraryTopBar(
    handleBack: Boolean,
    textFieldState: TextFieldState,
    onOpenDrawer: () -> Unit,
    transparentSurface: Boolean = false,
) {
    val searchState = rememberToolbarSearchState(initiallyExpanded = textFieldState.text.isNotEmpty())
    fun closeSearch() {
        textFieldState.edit { replace(0, length, "") }
        searchState.collapse()
    }
    BackHandler(enabled = handleBack && searchState.expanded) { closeSearch() }
    // Let the parent glass surface (or a custom list background) show behind the title.
    val libraryBackground by rememberLibraryBackground()
    val showThrough = transparentSurface || libraryBackground.startsWith("content://")
    val searchTitleColor = COUITheme.colorScheme.labelPrimary
    Box(Modifier.fillMaxWidth()) {
        ToolbarSearchAnchor(state = searchState) {
            SmallTopAppBar(
                title = stringResource(R.string.tracks),
                titleColor = searchTitleColor.copy(
                    alpha = searchTitleColor.alpha * searchState.toolbarTitleAlpha,
                ),
                color = if (showThrough) Color.Transparent else MaterialTheme.colorScheme.background,
                showDivider = !showThrough && !searchState.expanded,
                navigationIcon = {
                    IconButton(
                        modifier = Modifier.toolbarSearchItem(searchState),
                        onClick = { if (searchState.expanded) closeSearch() else onOpenDrawer() },
                    ) {
                        Icon(painterResource(R.drawable.menu), stringResource(R.string.navigation))
                    }
                },
                actions = {
                    IconButton(
                        modifier = Modifier.toolbarSearchEntry(searchState),
                        onClick = { searchState.expand() },
                    ) {
                        Icon(painterResource(R.drawable.search), stringResource(R.string.search_here))
                    }
                },
            )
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
    selected: Boolean? = null,
    expanded: Boolean? = null,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    val background = if (selected == true) accent.copy(alpha = 0.14f) else Color.Transparent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(shape)
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { selected?.let { this.selected = it } }
            .padding(horizontal = 9.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(21.dp),
            tint = accent,
        )
        Text(
            text = stringResource(label),
            color = colors.onSurface,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        if (expanded != null) {
            Icon(
                painter = painterResource(R.drawable.arrow_down),
                contentDescription = null,
                modifier = Modifier.size(16.dp).rotate(if (expanded) 180f else 0f),
                tint = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DrawerCard(
    color: Color,
    inset: Int = 4,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = color,
    ) {
        Column(Modifier.padding(inset.dp)) { content() }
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
    val drawerColor = if (dark) colorResource(R.color.drawer_background_dark) else colors.surfaceContainer
    val cardColor = if (dark) colorResource(R.color.drawer_card_dark) else colors.surfaceBright
    val red = colorResource(if (dark) R.color.drawer_red_dark else R.color.drawer_red_light)
    val amber = colorResource(if (dark) R.color.drawer_amber_dark else R.color.drawer_amber_light)
    val blue = colorResource(if (dark) R.color.drawer_blue_dark else R.color.drawer_blue_light)
    val green = colorResource(if (dark) R.color.drawer_green_dark else R.color.drawer_green_light)
    val purple = colorResource(if (dark) R.color.drawer_purple_dark else R.color.drawer_purple_light)
    var showAbout by rememberSaveable { mutableStateOf(false) }
    val extraSectionSelected =
        selectedSection == LibrarySection.Favorites || selectedSection == LibrarySection.Online
    var showMore by rememberSaveable { mutableStateOf(extraSectionSelected) }
    LaunchedEffect(selectedSection) {
        if (extraSectionSelected) showMore = true
    }

    fun closeThen(action: () -> Unit) {
        onClose()
        action()
    }

    fun open(screen: Screen) = closeThen { onNavigate(screen) }
    fun select(section: LibrarySection) = closeThen { onSelectSection(section) }

    ModalDrawerSheet(
        modifier = Modifier.width(212.dp).fillMaxHeight(),
        drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
        drawerContainerColor = drawerColor,
        windowInsets = WindowInsets.safeDrawing,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 15.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp),
        ) {
            DrawerCard(cardColor, inset = 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DrawerShortcut(R.string.drawer_exit_app, R.drawable.drawer_exit, red, Modifier.weight(1f)) {
                        closeThen { activity?.finishAndRemoveTask() }
                    }
                    DrawerShortcut(R.string.appearance, R.drawable.light_mode, amber, Modifier.weight(1f)) {
                        open(Screen.Settings(SettingsScreen.LookAndFeel))
                    }
                    DrawerShortcut(R.string.equalizer, R.drawable.eq, blue, Modifier.weight(1f)) {
                        open(Screen.Settings(SettingsScreen.Playback))
                    }
                }
            }
            DrawerCard(cardColor) {
                DrawerRow(
                    label = R.string.tracks,
                    icon = R.drawable.music_note,
                    accent = green,
                    selected = selectedSection == LibrarySection.Tracks && !groupByFolders,
                ) {
                    select(LibrarySection.Tracks)
                    if (groupByFolders) onGroupByFoldersChange(false)
                }
                DrawerRow(
                    label = R.string.albums,
                    icon = R.drawable.album_filled,
                    accent = red,
                    selected = selectedSection == LibrarySection.Albums,
                ) { select(LibrarySection.Albums) }
                DrawerRow(
                    label = R.string.artists,
                    icon = R.drawable.artists_filled,
                    accent = amber,
                    selected = selectedSection == LibrarySection.Artists,
                ) { select(LibrarySection.Artists) }
                DrawerRow(
                    label = R.string.drawer_folders,
                    icon = R.drawable.folder_rounded,
                    accent = purple,
                    selected = selectedSection == LibrarySection.Tracks && groupByFolders,
                ) {
                    select(LibrarySection.Tracks)
                    if (!groupByFolders) onGroupByFoldersChange(true)
                }
                DrawerRow(
                    label = R.string.playlists,
                    icon = R.drawable.queue_music_rounded,
                    accent = blue,
                    selected = selectedSection == LibrarySection.Playlists,
                ) { select(LibrarySection.Playlists) }
            }
            DrawerCard(cardColor) {
                DrawerRow(R.string.drawer_scan_music, R.drawable.library, purple) {
                    closeThen(onScan)
                }
                DrawerRow(R.string.library_setup, R.drawable.folder_rounded, amber) {
                    open(Screen.Settings(SettingsScreen.Library))
                }
                DrawerRow(R.string.drawer_statistics, R.drawable.calendar_filled, red) {
                    open(Screen.Settings(SettingsScreen.Bakery))
                }
                DrawerRow(R.string.settings, R.drawable.settings_filled, green) {
                    open(Screen.Settings())
                }
                DrawerRow(R.string.about, R.drawable.info_filled, blue) {
                    closeThen { showAbout = true }
                }
            }
            Column {
                DrawerRow(
                    label = if (showMore) R.string.drawer_collapse_extra else R.string.drawer_expand_extra,
                    icon = R.drawable.more_vert,
                    accent = colors.onSurfaceVariant,
                    expanded = showMore,
                ) { showMore = !showMore }
                if (showMore) DrawerCard(cardColor) {
                    DrawerRow(
                        label = R.string.favorite,
                        icon = R.drawable.favorite,
                        accent = red,
                        selected = selectedSection == LibrarySection.Favorites,
                    ) { select(LibrarySection.Favorites) }
                    DrawerRow(
                        label = R.string.online_music,
                        icon = R.drawable.cloud,
                        accent = blue,
                        selected = selectedSection == LibrarySection.Online,
                    ) { select(LibrarySection.Online) }
                    DrawerRow(R.string.queue, R.drawable.queue, purple) { open(Screen.Queue) }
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
private fun DrawerShortcut(
    label: Int,
    icon: Int,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    MaterialIconButton(onClick = onClick, modifier = modifier.heightIn(min = 54.dp)) {
        Icon(
            painter = painterResource(icon),
            contentDescription = stringResource(label),
            modifier = Modifier.size(24.dp),
            tint = tint,
        )
    }
}
