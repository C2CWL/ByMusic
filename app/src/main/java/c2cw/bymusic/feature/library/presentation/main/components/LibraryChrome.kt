@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package c2cw.bymusic.feature.library.presentation.main.components

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton as MaterialIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import c2cw.bymusic.R
import c2cw.bymusic.core.designsystem.theme.isEffectiveDark
import com.sosauce.chocola.core.presentation.navigation.Screen
import c2cw.bymusic.core.presentation.preferences.rememberAppTheme
import c2cw.bymusic.core.presentation.preferences.rememberOledBlack
import c2cw.bymusic.feature.library.presentation.main.LibrarySection
import com.sosauce.chocola.feature.settings.presentation.components.SettingsScreen
import io.github.suqi8.coui.kmp.basic.Icon
import kotlinx.coroutines.flow.first

@Composable
fun LibraryTopBar(
    handleBack: Boolean,
    textFieldState: TextFieldState,
    onOpenDrawer: () -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(textFieldState.text.isNotEmpty()) }
    val progress = remember { Animatable(if (expanded) 1f else 0f) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val windowInfo = LocalWindowInfo.current
    val colors = MaterialTheme.colorScheme
    val searchLabel = stringResource(R.string.search_here)
    val searchStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface)

    fun closeSearch() {
        keyboard?.hide()
        focusManager.clearFocus()
        expanded = false
        textFieldState.edit { replace(0, length, "") }
    }

    BackHandler(enabled = handleBack && expanded) { closeSearch() }
    LaunchedEffect(expanded) {
        progress.animateTo(
            targetValue = if (expanded) 1f else 0f,
            animationSpec = tween(
                durationMillis = if (expanded) 165 else 135,
                easing = FastOutSlowInEasing,
            ),
        )
        if (expanded) {
            // The search field is newly mounted. Wait for a focused window and
            // a frame to attach it, then let its text input session start before showing IME.
            snapshotFlow { windowInfo.isWindowFocused }.first { it }
            withFrameNanos { }
            focusRequester.requestFocus()
            withFrameNanos { }
            keyboard?.show()
        }
    }

    // Alpha only changes drawing, not hit testing: the invisible search field
    // must leave the composition or it can sit over both toolbar buttons.
    // Keep the host height and run just the entering surface's animation.
    Box(
        modifier = Modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .heightIn(min = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (!expanded) {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .graphicsLayer {
                        val p = progress.value
                        alpha = 1f - p * .5f
                        translationX = -8.dp.toPx() * p
                    }
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MaterialIconButton(
                    modifier = Modifier.size(48.dp),
                    onClick = onOpenDrawer,
                ) {
                    Icon(
                        painterResource(R.drawable.menu), stringResource(R.string.navigation),
                        modifier = Modifier.size(22.dp), tint = colors.onSurface,
                    )
                }
                Text(
                    text = stringResource(R.string.tracks),
                    modifier = Modifier.weight(1f),
                    color = colors.onSurface,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1,
                )
                MaterialIconButton(
                    modifier = Modifier.size(48.dp),
                    onClick = { expanded = true },
                ) {
                    Icon(
                        painterResource(R.drawable.search), searchLabel,
                        modifier = Modifier.size(22.dp), tint = colors.onSurface,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .graphicsLayer {
                        val p = progress.value
                        alpha = .5f + .5f * p
                        translationX = 10.dp.toPx() * (1f - p)
                    }
                    .padding(start = 12.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicTextField(
                    state = textFieldState,
                    modifier = Modifier.weight(1f)
                        .focusRequester(focusRequester)
                        .semantics { contentDescription = searchLabel },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle = searchStyle,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    cursorBrush = SolidColor(colors.primary),
                    decorator = { innerTextField ->
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .heightIn(min = 40.dp)
                                .background(colors.onSurface.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.search),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = colors.onSurfaceVariant,
                            )
                            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (textFieldState.text.isEmpty()) {
                                    Text(
                                        text = searchLabel,
                                        color = colors.onSurfaceVariant,
                                        style = searchStyle,
                                        maxLines = 1,
                                    )
                                }
                                innerTextField()
                            }
                        }
                    },
                )
                Box(
                    modifier = Modifier.heightIn(min = 48.dp)
                        .clickable(role = Role.Button, onClick = { closeSearch() })
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = colors.primary,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                }
            }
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
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(13.dp)
    val background = if (selected == true) selectionColor else Color.Transparent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(background)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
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
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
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
    online: Boolean,
    modeBusy: Boolean,
    modeStorageError: Boolean,
    onSetOnline: (Boolean) -> Unit,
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
    val selectionColor = colors.primary.copy(alpha = if (dark) .20f else .12f)
    fun closeThen(action: () -> Unit) {
        onClose()
        action()
    }

    fun open(screen: Screen) = closeThen { onNavigate(screen) }
    fun select(section: LibrarySection) = closeThen { onSelectSection(section) }

    Box(
        modifier = Modifier.width(212.dp).fillMaxHeight()
            .clip(RoundedCornerShape(topEnd = 22.dp, bottomEnd = 22.dp))
            .background(drawerColor)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(
                WindowInsetsSides.Vertical + WindowInsetsSides.Start
            )),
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
            DrawerGroup(R.string.bymusic_mode) {
                DrawerRow(R.string.bymusic_offline_mode, R.drawable.library, colors.secondary,
                    selectionColor = selectionColor, selected = !online, enabled = !modeBusy) {
                    onSetOnline(false)
                }
                DrawerRow(R.string.bymusic_online_mode, R.drawable.cloud, colors.primary,
                    selectionColor = selectionColor, selected = online, enabled = !modeBusy) {
                    closeThen { onSetOnline(true) }
                }
                if (modeBusy || modeStorageError) Text(
                    text = stringResource(if (modeStorageError) R.string.app_network_storage_error else R.string.app_network_updating),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            if (!online) DrawerGroup(R.string.library) {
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
                if (online) {
                    DrawerRow(R.string.kugou_title, R.drawable.cloud, colors.primary) {
                        open(Screen.Settings(SettingsScreen.Kugou))
                    }
                    DrawerRow(R.string.recognition_title, R.drawable.mic, colors.tertiary) {
                        open(Screen.Recognition(autoStart = false))
                    }
                } else {
                    DrawerRow(R.string.drawer_scan_music, R.drawable.library, colors.secondary) {
                        closeThen(onScan)
                    }
                    DrawerRow(R.string.library_setup, R.drawable.folder_rounded, colors.tertiary) {
                        open(Screen.Settings(SettingsScreen.Library))
                    }
                }
                DrawerRow(R.string.drawer_statistics, R.drawable.calendar_filled, colors.error) {
                    open(Screen.Settings(SettingsScreen.Bakery))
                }
                DrawerRow(R.string.settings, R.drawable.settings_filled, colors.secondary) {
                    open(Screen.Settings())
                }
                DrawerRow(R.string.about, R.drawable.info_filled, colors.primary) {
                    open(Screen.About)
                }
            }
        }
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
