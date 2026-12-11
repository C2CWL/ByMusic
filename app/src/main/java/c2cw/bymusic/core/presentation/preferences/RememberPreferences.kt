@file:OptIn(ExperimentalCoroutinesApi::class)

package c2cw.bymusic.core.presentation.preferences

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import c2cw.bymusic.feature.playing.presentation.expand.PlaybackSwipeMode
import c2cw.bymusic.core.data.datastore.PreferencesKeys.ALBUM_SORT
import c2cw.bymusic.core.data.datastore.PreferencesKeys.ARTIST_SORT
import c2cw.bymusic.core.data.datastore.PreferencesKeys.ARTWORK_SHAPE
import c2cw.bymusic.core.data.datastore.PreferencesKeys.PLAYBACK_COVER_ROTATION
import c2cw.bymusic.core.data.datastore.PreferencesKeys.ART_AS_BACKGROUND
import c2cw.bymusic.core.data.datastore.PreferencesKeys.ART_LYRICS
import c2cw.bymusic.core.data.datastore.PreferencesKeys.AUTO_ADD_SUBFOLDERS
import c2cw.bymusic.core.data.datastore.PreferencesKeys.CAROUSEL
import c2cw.bymusic.core.data.datastore.PreferencesKeys.CENTER_TITLE
import c2cw.bymusic.core.data.datastore.PreferencesKeys.DYNAMIC_DURATION
import c2cw.bymusic.core.data.datastore.PreferencesKeys.EQUALIZER_ENABLED
import c2cw.bymusic.core.data.datastore.PreferencesKeys.GROUP_BY_FOLDERS
import c2cw.bymusic.core.data.datastore.PreferencesKeys.HAS_BEEN_THROUGH_SETUP
import c2cw.bymusic.core.data.datastore.PreferencesKeys.HAS_SEEN_TIP
import c2cw.bymusic.core.data.datastore.PreferencesKeys.HIDDEN_TRACKS
import c2cw.bymusic.core.data.datastore.PreferencesKeys.HIDE_SINGLE_ALBUM
import c2cw.bymusic.core.data.datastore.PreferencesKeys.INITIAL_SCREEN
import c2cw.bymusic.core.data.datastore.PreferencesKeys.FFMPEG_DECODER_FALLBACK
import c2cw.bymusic.core.data.datastore.PreferencesKeys.KEEP_ALIVE
import c2cw.bymusic.core.data.datastore.PreferencesKeys.KEEP_PLAYBACK_SCREEN_ON
import c2cw.bymusic.core.data.datastore.PreferencesKeys.LYRICS_ALIGNMENT
import c2cw.bymusic.core.data.datastore.PreferencesKeys.LYRICS_FONT_SIZE
import c2cw.bymusic.core.data.datastore.PreferencesKeys.LYRICS_SHOW_PHONETIC
import c2cw.bymusic.core.data.datastore.PreferencesKeys.LYRICS_SHOW_TRANSLATION
import c2cw.bymusic.core.data.datastore.PreferencesKeys.MATCH_CASE_FILTER
import c2cw.bymusic.core.data.datastore.PreferencesKeys.MIN_TRACK_DURATION
import c2cw.bymusic.core.data.datastore.PreferencesKeys.NEW_FOLDER_POLICY
import c2cw.bymusic.core.data.datastore.PreferencesKeys.ONLINE_FAVORITES
import c2cw.bymusic.core.data.datastore.PreferencesKeys.ONLINE_QUALITY
import c2cw.bymusic.core.data.datastore.PreferencesKeys.NOW_PLAYING_HIDDEN_BUTTONS
import c2cw.bymusic.core.data.datastore.PreferencesKeys.NOW_PLAYING_SHAPE_MORPH
import c2cw.bymusic.core.data.datastore.PreferencesKeys.NUMBER_OF_ALBUM_GRIDS
import c2cw.bymusic.core.data.datastore.PreferencesKeys.PALETTE_STYLE
import c2cw.bymusic.core.data.datastore.PreferencesKeys.PLAYBACK_SWIPE_MODE
import c2cw.bymusic.core.data.datastore.PreferencesKeys.PAUSE_ON_MUTE
import c2cw.bymusic.core.data.datastore.PreferencesKeys.PLAYLIST_SORT
import c2cw.bymusic.core.data.datastore.PreferencesKeys.REGEX_FILTER
import c2cw.bymusic.core.data.datastore.PreferencesKeys.REPLAY_GAIN_MODE
import c2cw.bymusic.core.data.datastore.PreferencesKeys.SAF_TRACKS
import c2cw.bymusic.core.data.datastore.PreferencesKeys.SEEK_BUTTONS_DURATION
import c2cw.bymusic.core.data.datastore.PreferencesKeys.SHOW_ALBUM_NAME
import c2cw.bymusic.core.data.datastore.PreferencesKeys.SHOW_SHUFFLE_BUTTON
import c2cw.bymusic.core.data.datastore.PreferencesKeys.SNAP_SPEED_N_PITCH
import c2cw.bymusic.core.data.datastore.PreferencesKeys.SORT_ALBUMS_ASCENDING
import c2cw.bymusic.core.data.datastore.PreferencesKeys.SORT_ARTISTS_ASCENDING
import c2cw.bymusic.core.data.datastore.PreferencesKeys.SORT_PLAYLISTS_ASCENDING
import c2cw.bymusic.core.data.datastore.PreferencesKeys.SORT_TRACKS_ASCENDING
import c2cw.bymusic.core.data.datastore.PreferencesKeys.SPLASH_STYLE
import c2cw.bymusic.core.data.datastore.PreferencesKeys.SPLASH_PACE
import c2cw.bymusic.core.data.datastore.PreferencesKeys.SPLASH_CUSTOM_MS
import c2cw.bymusic.core.data.datastore.PreferencesKeys.THEME
import c2cw.bymusic.core.data.datastore.PreferencesKeys.OLED_BLACK
import c2cw.bymusic.core.data.datastore.PreferencesKeys.THUMB_STYLE
import c2cw.bymusic.core.data.datastore.PreferencesKeys.TRACK_SORT
import c2cw.bymusic.core.data.datastore.PreferencesKeys.TRACK_STYLE
import c2cw.bymusic.core.data.datastore.PreferencesKeys.USE_ART_THEME
import c2cw.bymusic.core.data.datastore.PreferencesKeys.USE_TURNTABLE
import c2cw.bymusic.core.data.datastore.PreferencesKeys.USE_SYSTEM_FONT
import c2cw.bymusic.core.data.datastore.PreferencesKeys.WHITELISTED_FOLDERS
import c2cw.bymusic.core.data.datastore.dataStore
import c2cw.bymusic.core.data.diagnostics.DiagBootstrap
import c2cw.bymusic.core.data.diagnostics.DiagLogPreferences
import c2cw.bymusic.core.designsystem.ArtworkShape
import c2cw.bymusic.core.designsystem.CutePaletteStyle
import c2cw.bymusic.core.designsystem.CuteTheme
import c2cw.bymusic.core.designsystem.LyricsAlignment
import c2cw.bymusic.core.designsystem.NewFolderPolicy
import c2cw.bymusic.core.designsystem.NowPlayingButton
import c2cw.bymusic.core.designsystem.ThumbStyle
import c2cw.bymusic.core.designsystem.TrackStyle
import c2cw.bymusic.core.domain.online.OnlineQualityPreference
import c2cw.bymusic.core.designsystem.toHiddenNowPlayingButtons
import c2cw.bymusic.core.domain.player.ReplayGainMode
import c2cw.bymusic.feature.splash.BrandSplashStyle
import c2cw.bymusic.feature.splash.BrandSplashPace
import com.sosauce.chocola.core.presentation.navigation.Screen
import kotlinx.coroutines.ExperimentalCoroutinesApi

@Composable
internal fun rememberReplayGainMode() =
    rememberPreference(key = REPLAY_GAIN_MODE, defaultValue = ReplayGainMode.OFF.name)

@Composable
internal fun rememberBrandSplashStyle() =
    rememberPreference(key = SPLASH_STYLE, defaultValue = BrandSplashStyle.Classic.key)

@Composable
internal fun rememberBrandSplashPace() =
    rememberPreference(key = SPLASH_PACE, defaultValue = BrandSplashPace.Standard.key)

@Composable
internal fun rememberBrandSplashCustomMs() =
    rememberPreference(key = SPLASH_CUSTOM_MS, defaultValue = BrandSplashPace.DEFAULT_MS)

@Composable
fun rememberAppTheme() =
    rememberPreference(key = THEME, defaultValue = CuteTheme.SYSTEM)

@Composable
fun rememberOledBlack() =
    rememberPreference(key = OLED_BLACK, defaultValue = false)

@Composable
fun rememberUseSystemFont() =
    rememberPreference(key = USE_SYSTEM_FONT, defaultValue = false)

@Composable
fun rememberSnapSpeedAndPitch() =
    rememberPreference(key = SNAP_SPEED_N_PITCH, defaultValue = false)

@Composable
fun rememberUseArtTheme() =
    rememberPreference(key = USE_ART_THEME, defaultValue = false)

@Composable
fun rememberShowShuffleButton() =
    rememberPreference(key = SHOW_SHUFFLE_BUTTON, defaultValue = true)

@Composable
fun rememberAllSafTracks() =
    rememberPreference(key = SAF_TRACKS, defaultValue = emptySet())

@Composable
fun rememberGroupByFolders() =
    rememberPreference(key = GROUP_BY_FOLDERS, defaultValue = false)

@Composable
internal fun rememberPlaybackSwipeMode(): Pair<PlaybackSwipeMode, (PlaybackSwipeMode) -> Unit> {
    val legacy by rememberPreference(key = CAROUSEL, defaultValue = false)
    val (stored, setStored) = rememberPreference(key = PLAYBACK_SWIPE_MODE, defaultValue = "")
    return PlaybackSwipeMode.fromStored(stored, legacy) to { setStored(it.storedValue) }
}

@Composable
fun rememberAlbumGrids() =
    rememberPreference(key = NUMBER_OF_ALBUM_GRIDS, defaultValue = 2)

@Composable
fun rememberArtworkShape() =
    rememberPreference(key = ARTWORK_SHAPE, defaultValue = ArtworkShape.ROUNDED)


@Composable
fun rememberPlaybackCoverRotation() =
    rememberPreference(key = PLAYBACK_COVER_ROTATION, defaultValue = true)

@Composable
fun rememberUseArtAsBackground() =
    rememberPreference(key = ART_AS_BACKGROUND, defaultValue = false)

@Composable
fun rememberUseTurntable() =
    rememberPreference(key = USE_TURNTABLE, defaultValue = true)

@Composable
fun rememberAlbumSort() =
    rememberPreference(key = ALBUM_SORT, defaultValue = 0)

@Composable
fun rememberTrackSort() =
    rememberPreference(key = TRACK_SORT, defaultValue = 0)

@Composable
fun rememberPlaylistSort() =
    rememberPreference(key = PLAYLIST_SORT, defaultValue = 0)

@Composable
fun rememberArtistSort() =
    rememberPreference(key = ARTIST_SORT, defaultValue = 0)

@Composable
fun rememberPauseOnMute() =
    rememberPreference(key = PAUSE_ON_MUTE, defaultValue = false)

@Composable
fun rememberMinTrackDuration() =
    rememberPreference(key = MIN_TRACK_DURATION, defaultValue = 0)

@Composable
fun rememberWhitelistedFolders() =
    rememberPreference(key = WHITELISTED_FOLDERS, defaultValue = emptySet())

@Composable
fun rememberHasBeenThroughSetup() =
    rememberPreference(key = HAS_BEEN_THROUGH_SETUP, defaultValue = false)

@Composable
fun rememberHasSeenTip() =
    rememberPreference(key = HAS_SEEN_TIP, defaultValue = false)

@Composable
fun rememberSortTracksAscending() =
    rememberPreference(key = SORT_TRACKS_ASCENDING, defaultValue = true)

@Composable
fun rememberRegexFilter() =
    rememberPreference(key = REGEX_FILTER, defaultValue = false)

@Composable
fun rememberMatchCaseFilter() =
    rememberPreference(key = MATCH_CASE_FILTER, defaultValue = false)

@Composable
fun rememberHiddenTracks() =
    rememberPreference(key = HIDDEN_TRACKS, defaultValue = emptySet())

@Composable
fun rememberShowAlbumName() =
    rememberPreference(key = SHOW_ALBUM_NAME, defaultValue = false)

@Composable
fun rememberLyricsAlignment() =
    rememberPreference(key = LYRICS_ALIGNMENT, defaultValue = LyricsAlignment.START)

@Composable
fun rememberLyricsFontSize() =
    rememberPreference(key = LYRICS_FONT_SIZE, defaultValue = 22)

@Composable
fun rememberLyricsShowTranslation() =
    rememberPreference(key = LYRICS_SHOW_TRANSLATION, defaultValue = true)

@Composable
fun rememberLyricsShowPhonetic() =
    rememberPreference(key = LYRICS_SHOW_PHONETIC, defaultValue = true)

@Composable
fun rememberSortArtistsAscending() =
    rememberPreference(key = SORT_ARTISTS_ASCENDING, defaultValue = true)

@Composable
fun rememberSortAlbumsAscending() =
    rememberPreference(key = SORT_ALBUMS_ASCENDING, defaultValue = true)

@Composable
fun rememberSortPlaylistsAscending() =
    rememberPreference(key = SORT_PLAYLISTS_ASCENDING, defaultValue = true)

@Composable
fun rememberPaletteStyle() =
    rememberPreference(key = PALETTE_STYLE, defaultValue = CutePaletteStyle.FIDELITY)

@Composable
fun rememberSeekButtonsDuration() =
    rememberPreference(key = SEEK_BUTTONS_DURATION, defaultValue = 5)

@Composable
fun rememberCenterTitle() =
    rememberPreference(key = CENTER_TITLE, defaultValue = false)

@Composable
fun rememberThumbStyle() =
    rememberPreference(key = THUMB_STYLE, defaultValue = ThumbStyle.STRAIGHT)


@Composable
fun rememberTrackStyle() =
    rememberPreference(key = TRACK_STYLE, defaultValue = TrackStyle.WAVY)

@Composable
fun rememberEnableEqualizer() =
    rememberPreference(key = EQUALIZER_ENABLED, defaultValue = false)

@Composable
fun rememberArtLyrics() =
    rememberPreference(key = ART_LYRICS, defaultValue = false)

@Composable
fun rememberDynamicDuration() =
    rememberPreference(key = DYNAMIC_DURATION, defaultValue = false)

@Composable
fun rememberNowPlayingShapeMorph() =
    rememberPreference(key = NOW_PLAYING_SHAPE_MORPH, defaultValue = true)

@Composable
internal fun rememberFfmpegDecoderFallback() =
    rememberPreference(key = FFMPEG_DECODER_FALLBACK, defaultValue = false)

@Composable
fun rememberKeepAlive() =
    rememberPreference(key = KEEP_ALIVE, defaultValue = false)

@Composable
fun rememberLocalCrossfade() =
    rememberPreference(key = c2cw.bymusic.core.data.datastore.PreferencesKeys.LOCAL_CROSSFADE, defaultValue = false)

@Composable
internal fun rememberLocalGaplessPreload() =
    rememberPreference(key = c2cw.bymusic.core.data.datastore.PreferencesKeys.LOCAL_GAPLESS_PRELOAD, defaultValue = false)


@Composable
fun rememberDiagLoggingEnabled(): MutableState<Boolean> {
    val context = LocalContext.current
    val prefs = remember(context) { DiagLogPreferences(context) }
    val state = remember { mutableStateOf(prefs.isEnabled()) }
    return remember(prefs) {
        object : MutableState<Boolean> {
            override var value: Boolean
                get() = state.value
                set(value) {
                    DiagBootstrap.setRecordingEnabledFromUser(context, value)
                    state.value = value
                }

            override fun component1() = value
            override fun component2(): (Boolean) -> Unit = { value = it }
        }
    }
}


@Composable
fun rememberInitialScreen() =
    rememberPreference(key = INITIAL_SCREEN, defaultValue = Screen.Main.toString())

@Composable
fun rememberKeepPlaybackScreenOn() =
    rememberPreference(key = KEEP_PLAYBACK_SCREEN_ON, defaultValue = false)

@Composable
fun rememberAutoAddSubfolders() =
    rememberPreference(key = AUTO_ADD_SUBFOLDERS, defaultValue = false)

@Composable
fun rememberNewFolderPolicy() =
    rememberPreference(key = NEW_FOLDER_POLICY, defaultValue = NewFolderPolicy.BLACKLIST)

/** Read-only: hidden now playing buttons, unknown stored names are ignored. */
@Composable
fun rememberHiddenNowPlayingButtons(): Set<NowPlayingButton> {
    val stored by rememberPreference(key = NOW_PLAYING_HIDDEN_BUTTONS, defaultValue = emptySet())
    return remember(stored) { stored.toHiddenNowPlayingButtons() }
}

@Composable
fun rememberHideSingleAlbums() =
    rememberPreference(key = HIDE_SINGLE_ALBUM, defaultValue = false)

//
//suspend fun getPauseOnMute(context: Context) =
//    getPreference(key = PAUSE_ON_MUTE, defaultValue = false, context = context)


//suspend fun saveMediaIndexToMediaIdMap(pair: LastPlayed, context: Context) =
//    saveCustomPreference(value = pair, key = MEDIA_INDEX_TO_MEDIA_ID, context = context)

//suspend fun getMediaIndexToMediaIdMap(context: Context) =
//    getCustomPreference(
//        key = MEDIA_INDEX_TO_MEDIA_ID,
//        defaultValue = LastPlayed("", 0L),
//        context = context
//    )

@Composable
fun rememberLibraryBackground() = rememberPreference(
    key = c2cw.bymusic.core.data.datastore.PreferencesKeys.LIBRARY_BACKGROUND,
    defaultValue = ""
)

@Composable
fun rememberLibraryBackgroundEnabled() = rememberPreference(
    key = c2cw.bymusic.core.data.datastore.PreferencesKeys.LIBRARY_BACKGROUND_ENABLED,
    defaultValue = false,
)

@Composable
fun rememberLibraryWallpaperOpacity() = rememberPreference(
    key = c2cw.bymusic.core.data.datastore.PreferencesKeys.LIBRARY_WALLPAPER_OPACITY,
    defaultValue = 22, // Matches the previous 78% solid overlay.
)

@Composable
fun rememberLightweightGlass() = rememberPreference(
    key = c2cw.bymusic.core.data.datastore.PreferencesKeys.LIGHTWEIGHT_GLASS,
    defaultValue = true
)


@Composable
internal fun rememberAudioOutputMode() = rememberPreference(
    key = c2cw.bymusic.core.data.datastore.PreferencesKeys.AUDIO_OUTPUT_MODE,
    defaultValue = com.sosauce.chocola.core.data.audio.AudioOutputMode.SYSTEM.storedValue,
)

@Composable
fun rememberOnlineQuality(): MutableState<String> =
    rememberPreference(ONLINE_QUALITY, OnlineQualityPreference.AUTO.key)

@Composable
fun rememberOnlineFavorites(): MutableState<Set<String>> =
    rememberPreference(ONLINE_FAVORITES, emptySet())
