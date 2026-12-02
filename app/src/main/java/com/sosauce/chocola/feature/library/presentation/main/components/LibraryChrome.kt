@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.sosauce.chocola.feature.library.presentation.main.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sosauce.chocola.R
import com.sosauce.chocola.core.designsystem.CuteTheme
import com.sosauce.chocola.core.designsystem.theme.isEffectiveDark
import com.sosauce.chocola.core.designsystem.theme.selectThemeMode
import com.sosauce.chocola.core.presentation.navigation.Screen
import com.sosauce.chocola.core.presentation.preferences.rememberAppTheme
import com.sosauce.chocola.core.presentation.preferences.rememberLibraryBackground
import com.sosauce.chocola.core.presentation.preferences.rememberOledBlack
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
) {
    val searchState = rememberToolbarSearchState(initiallyExpanded = textFieldState.text.isNotEmpty())
    fun closeSearch() {
        textFieldState.edit { replace(0, length, "") }
        searchState.collapse()
    }
    BackHandler(enabled = handleBack && searchState.expanded) { closeSearch() }
    // Custom list background is drawn on the scaffold content, under this bar. A solid bar
    // leaves a black strip above the list, so the bar is transparent only while a background is set.
    val libraryBackground by rememberLibraryBackground()
    val showThrough = libraryBackground.startsWith("content://")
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
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    val background = if (selected == true) colors.secondaryContainer else Color.Transparent
    val textColor = if (selected == true) colors.onSecondaryContainer else colors.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clip(shape)
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { selected?.let { this.selected = it } }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(9.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = accent,
            )
        }
        Text(
            text = stringResource(label),
            color = textColor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = null,
        )
    }
}

@Composable
private fun DrawerCard(
    color: Color,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = color,
    ) {
        Column(Modifier.padding(5.dp)) { content() }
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
    var theme by rememberAppTheme()
    var oledBlack by rememberOledBlack()
    val dark = isEffectiveDark(theme, isSystemInDarkTheme())
    val colors = MaterialTheme.colorScheme
    val drawerColor = if (dark) colors.surface else colors.surfaceContainer
    val cardColor = when {
        !dark -> colors.surfaceBright
        colors.surfaceContainerHigh != drawerColor -> colors.surfaceContainerHigh
        else -> colors.onSurface.copy(alpha = 0.08f).compositeOver(drawerColor)
    }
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
            DrawerCard(cardColor) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DrawerShortcut(
                        if (dark) R.string.light_mode else R.string.dark_mode,
                        if (dark) R.drawable.palette else R.drawable.dark_mode,
                        colors.tertiary,
                    ) {
                        val mode = if (dark) CuteTheme.LIGHT else CuteTheme.DARK
                        val updated = selectThemeMode(theme, oledBlack, mode)
                        if (oledBlack != updated.oledBlack) oledBlack = updated.oledBlack
                        theme = updated.themeMode
                    }
                    DrawerShortcut(R.string.recognition_title, R.drawable.mic, colors.error) {
                        open(Screen.Recognition())
                    }
                    DrawerShortcut(R.string.equalizer, R.drawable.eq, colors.primary) {
                        open(Screen.Settings(SettingsScreen.Playback))
                    }
                }
            }
            DrawerCard(cardColor) {
                DrawerRow(
                    label = R.string.tracks,
                    icon = R.drawable.music_note,
                    accent = colors.primary,
                    selected = selectedSection == LibrarySection.Tracks && !groupByFolders,
                ) {
                    select(LibrarySection.Tracks)
                    if (groupByFolders) onGroupByFoldersChange(false)
                }
                DrawerRow(
                    label = R.string.albums,
                    icon = R.drawable.album_filled,
                    accent = colors.error,
                    selected = selectedSection == LibrarySection.Albums,
                ) { select(LibrarySection.Albums) }
                DrawerRow(
                    label = R.string.artists,
                    icon = R.drawable.artists_filled,
                    accent = colors.tertiary,
                    selected = selectedSection == LibrarySection.Artists,
                ) { select(LibrarySection.Artists) }
                DrawerRow(
                    label = R.string.drawer_folders,
                    icon = R.drawable.folder_rounded,
                    accent = colors.secondary,
                    selected = selectedSection == LibrarySection.Tracks && groupByFolders,
                ) {
                    select(LibrarySection.Tracks)
                    if (!groupByFolders) onGroupByFoldersChange(true)
                }
                DrawerRow(
                    label = R.string.playlists,
                    icon = R.drawable.queue_music_rounded,
                    accent = colors.primary,
                    selected = selectedSection == LibrarySection.Playlists,
                ) { select(LibrarySection.Playlists) }
                DrawerRow(
                    label = R.string.favorite,
                    icon = R.drawable.favorite,
                    accent = colors.error,
                    selected = selectedSection == LibrarySection.Favorites,
                ) { select(LibrarySection.Favorites) }
            }
            DrawerCard(cardColor) {
                DrawerRow(
                    label = R.string.online_music,
                    icon = R.drawable.cloud,
                    accent = colors.primary,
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
            modifier = Modifier.size(24.dp),
            tint = tint,
        )
    }
}
