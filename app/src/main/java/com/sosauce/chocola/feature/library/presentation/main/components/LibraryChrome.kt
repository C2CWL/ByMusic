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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerState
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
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
import com.sosauce.chocola.core.presentation.preferences.rememberOledBlack
import com.sosauce.chocola.feature.settings.presentation.SettingsAboutCard
import com.sosauce.chocola.feature.settings.presentation.components.SettingsScreen
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.TextField

@Composable
fun LibraryTopBar(
    handleBack: Boolean,
    textFieldState: TextFieldState,
    onOpenDrawer: () -> Unit,
) {
    var searching by rememberSaveable { mutableStateOf(textFieldState.text.isNotEmpty()) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    fun closeSearch() {
        textFieldState.edit { replace(0, length, "") }
        searching = false
        focusManager.clearFocus()
        keyboard?.hide()
    }
    BackHandler(enabled = handleBack && (searching || textFieldState.text.isNotEmpty())) { closeSearch() }
    LaunchedEffect(searching) { if (searching) focusRequester.requestFocus() }
    SmallTopAppBar(
        title = stringResource(R.string.tracks),
        navigationIcon = {
            IconButton(onClick = onOpenDrawer) {
                Icon(painterResource(R.drawable.menu), stringResource(R.string.navigation))
            }
        },
        bottomContent = {
            if (searching) {
                TextField(
                    state = textFieldState,
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    label = stringResource(R.string.search_here),
                    useLabelAsPlaceholder = true,
                    lineLimits = TextFieldLineLimits.SingleLine,
                )
            }
        },
        actions = {
            IconButton(onClick = { if (searching) closeSearch() else searching = true }) {
                Icon(
                    painterResource(if (searching) R.drawable.close else R.drawable.search),
                    stringResource(if (searching) R.string.close else R.string.search_here),
                )
            }
        },
    )
}

@Composable
private fun DrawerRow(
    label: Int,
    icon: Int,
    accent: Color,
    selected: Boolean? = null,
    featured: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val highlighted = selected == true || featured
    val shape = RoundedCornerShape(12.dp)
    val background = when {
        featured -> colors.primaryContainer
        selected == true -> colors.secondaryContainer
        else -> Color.Transparent
    }
    val textColor = when {
        featured -> colors.onPrimaryContainer
        selected == true -> colors.onSecondaryContainer
        else -> colors.onSurface
    }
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
                    color = if (featured) colors.primary else accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(9.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = if (featured) colors.onPrimary else accent,
            )
        }
        Text(
            text = stringResource(label),
            color = textColor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (highlighted) FontWeight.SemiBold else null,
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
    drawerState: DrawerState,
    groupByFolders: Boolean,
    onGroupByFoldersChange: (Boolean) -> Unit,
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
    val scope = rememberCoroutineScope()

    fun closeThen(action: () -> Unit) {
        scope.launch {
            drawerState.close()
            action()
        }
    }

    fun open(screen: Screen) = closeThen { onNavigate(screen) }

    ModalDrawerSheet(
        drawerState = drawerState,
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
                    selected = !groupByFolders,
                ) {
                    closeThen { if (groupByFolders) onGroupByFoldersChange(false) }
                }
                DrawerRow(R.string.albums, R.drawable.album_filled, colors.error) {
                    open(Screen.Albums)
                }
                DrawerRow(R.string.artists, R.drawable.artists_filled, colors.tertiary) {
                    open(Screen.Artists)
                }
                DrawerRow(
                    label = R.string.drawer_folders,
                    icon = R.drawable.folder_rounded,
                    accent = colors.secondary,
                    selected = groupByFolders,
                ) {
                    closeThen { if (!groupByFolders) onGroupByFoldersChange(true) }
                }
                DrawerRow(R.string.playlists, R.drawable.queue_music_rounded, colors.primary) {
                    open(Screen.Playlists)
                }
                DrawerRow(R.string.favorite, R.drawable.favorite, colors.error) {
                    open(Screen.Favorites)
                }
            }
            DrawerCard(cardColor) {
                DrawerRow(R.string.online_music, R.drawable.cloud, colors.primary, featured = true) {
                    open(Screen.Online)
                }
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
