package c2cw.bymusic.core.data.datastore

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import c2cw.bymusic.core.data.datastore.LegacyPreferencesKeys.EQUALIZER_BANDS
import c2cw.bymusic.core.data.datastore.LegacyPreferencesKeys.EQUALIZER_PRESETS
import c2cw.bymusic.core.domain.model.LyricTimingOffset

private const val PREFERENCES_NAME = "settings"

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = PREFERENCES_NAME,
    produceMigrations = { listOf(CleanupEqualizerSettingsMigration) }
)

// keys that are no longer in use
data object LegacyPreferencesKeys {
    val EQUALIZER_PRESETS = stringPreferencesKey("EQUALIZER_PRESETS")
    val EQUALIZER_BANDS = stringPreferencesKey("EQUALIZER_BANDS")
}

data object PreferencesKeys {
    val THEME = stringPreferencesKey("theme")
    val KUGOU_AUTO_CLAIM = booleanPreferencesKey("kugou_auto_claim")
    val BLOCK_APP_NETWORK = booleanPreferencesKey("block_app_network")
    val LIBRARY_BACKGROUND = stringPreferencesKey("library_background")
    val LIBRARY_BACKGROUND_ENABLED = booleanPreferencesKey("library_background_enabled")
    val LIBRARY_WALLPAPER_OPACITY = intPreferencesKey("library_wallpaper_opacity")
    val LIGHTWEIGHT_GLASS = booleanPreferencesKey("lightweight_glass")
    val SPLASH_STYLE = stringPreferencesKey("splash_style")
    val SPLASH_PACE = stringPreferencesKey("splash_pace")
    val SPLASH_CUSTOM_MS = intPreferencesKey("splash_custom_ms")
    val OLED_BLACK = booleanPreferencesKey("oled_black")
    val USE_SYSTEM_FONT = booleanPreferencesKey("use_sys_font")
    val WHITELISTED_FOLDERS = stringSetPreferencesKey("WHITELISTED_FOLDERS")
    val BLACKLISTED_FOLDERS = stringSetPreferencesKey("BLACKLISTED_FOLDERS")
    val HAS_SEEN_TIP = booleanPreferencesKey("has_seen_tip")
    val SNAP_SPEED_N_PITCH = booleanPreferencesKey("snap_peed_n_pitch")
    val USE_ART_THEME = booleanPreferencesKey("use_art_theme")
    val USE_RANDOM_ACCENT = booleanPreferencesKey("use_random_accent")
    val LAST_RANDOM_ACCENT = intPreferencesKey("last_random_accent")
    val SHOW_X_BUTTON = booleanPreferencesKey("show_x_button")
    val SHOW_SHUFFLE_BUTTON = booleanPreferencesKey("show_shuffle_button")
    val SAF_TRACKS = stringSetPreferencesKey("saf_tracks")
    val GROUP_BY_FOLDERS = booleanPreferencesKey("GROUP_BY_FOLDERS")
    val CAROUSEL = booleanPreferencesKey("CAROUSEL") // Legacy playback swipe setting.
    val PLAYBACK_SWIPE_MODE = stringPreferencesKey("PLAYBACK_SWIPE_MODE")
    val MEDIA_INDEX_TO_MEDIA_ID = stringPreferencesKey("MEDIA_INDEX_TO_MEDIA_ID")
    val NUMBER_OF_ALBUM_GRIDS = intPreferencesKey("NUMBER_OF_ALBUM_GRIDS")
    val HIDDEN_FOLDERS = stringSetPreferencesKey("HIDDEN_FOLDERS")
    val ART_AS_BACKGROUND = booleanPreferencesKey("ART_AS_BACKGROUND")
    val USE_TURNTABLE = booleanPreferencesKey("USE_TURNTABLE")
    val PLAYBACK_PAGE_STYLE = stringPreferencesKey("playback_page_style")
    val ALBUM_SORT = intPreferencesKey("ALBUM_SORT")
    val TRACK_SORT = intPreferencesKey("TRACK_SORT")
    val ARTIST_SORT = intPreferencesKey("ARTIST_SORT")

    val REGEX_FILTER = booleanPreferencesKey("REGEX_FILTER")
    val MATCH_CASE_FILTER = booleanPreferencesKey("MATCH_CASE_FILTER")

    val PAUSE_ON_MUTE = booleanPreferencesKey("PAUSE_ON_MUTE")
    val MIN_TRACK_DURATION = intPreferencesKey("MIN_TRACK_DURATION")
    val PLAYLIST_SORT = intPreferencesKey("PLAYLIST_SORT")
    val ARTWORK_SHAPE = stringPreferencesKey("ARTWORK_SHAPE")
    val PLAYBACK_COVER_ROTATION = booleanPreferencesKey("PLAYBACK_COVER_ROTATION")
    val HAS_BEEN_THROUGH_SETUP = booleanPreferencesKey("HAS_BEEN_THROUGH_SETUP")
    val SORT_TRACKS_ASCENDING = booleanPreferencesKey("SORT_TRACKS_ASCENDING")
    val LAST_MUSIC_STATE = stringPreferencesKey("LAST_MUSIC_STATE")
    val PLAYBACK_CHECKPOINT = stringPreferencesKey("PLAYBACK_CHECKPOINT")
    val HIDDEN_TRACKS = stringSetPreferencesKey("HIDDEN_TRACKS")
    val SHOW_ALBUM_NAME = booleanPreferencesKey("SHOW_ALBUM_NAME")
    val LYRICS_ALIGNMENT = stringPreferencesKey("LYRICS_ALIGNMENT")
    val LYRICS_FONT_SIZE = intPreferencesKey("LYRICS_FONT_SIZE")
    val LYRICS_SHOW_TRANSLATION = booleanPreferencesKey("LYRICS_SHOW_TRANSLATION")
    val LYRICS_SHOW_PHONETIC = booleanPreferencesKey("LYRICS_SHOW_PHONETIC")
    private const val LYRIC_TIMING_OFFSET_PREFIX = "lyric_timing_offset_"
    private val lyricTimingOffsetKeyPattern = Regex("${LYRIC_TIMING_OFFSET_PREFIX}[0-9a-f]{64}")

    internal fun lyricTimingOffset(trackKey: String) =
        intPreferencesKey(LYRIC_TIMING_OFFSET_PREFIX + LyricTimingOffset.preferenceSuffix(trackKey))

    internal fun isLyricTimingOffsetKey(name: String) = lyricTimingOffsetKeyPattern.matches(name)

    val SORT_ARTISTS_ASCENDING = booleanPreferencesKey("SORT_ARTISTS_ASCENDING")
    val SORT_ALBUMS_ASCENDING = booleanPreferencesKey("SORT_ALBUMS_ASCENDING")
    val SORT_PLAYLISTS_ASCENDING = booleanPreferencesKey("SORT_PLAYLISTS_ASCENDING")
    val PALETTE_STYLE = stringPreferencesKey("PALETTE_STYLE")
    val SEEK_BUTTONS_DURATION = intPreferencesKey("SEEK_BUTTONS_DURATION")
    val CENTER_TITLE = booleanPreferencesKey("CENTER_TITLE")
    val EQUALIZER_ENABLED = booleanPreferencesKey("EQUALIZER_ENABLED")
    val THUMB_STYLE = stringPreferencesKey("THUMB_STYLE")
    val TRACK_STYLE = stringPreferencesKey("TRACK_STYLE")

    val ART_LYRICS = booleanPreferencesKey("ART_LYRICS")
    val INITIAL_SCREEN = stringPreferencesKey("INITIAL_SCREEN")
    val EQUALIZER_GAINS = stringPreferencesKey("EQUALIZER_GAINS")

    val DYNAMIC_DURATION = booleanPreferencesKey("DYNAMIC_DURATION")

    val NOW_PLAYING_SHAPE_MORPH = booleanPreferencesKey("NOW_PLAYING_SHAPE_MORPH")
    val KEEP_ALIVE = booleanPreferencesKey("KEEP_ALIVE")
    val AUDIO_OUTPUT_MODE = stringPreferencesKey("AUDIO_OUTPUT_MODE")
    val FFMPEG_DECODER_FALLBACK = booleanPreferencesKey("FFMPEG_DECODER_FALLBACK")
    val REPLAY_GAIN_MODE = stringPreferencesKey("replay_gain_mode")
    val LOCAL_CROSSFADE = booleanPreferencesKey("LOCAL_CROSSFADE")
    val LOCAL_GAPLESS_PRELOAD = booleanPreferencesKey("LOCAL_GAPLESS_PRELOAD")
    val KEEP_PLAYBACK_SCREEN_ON = booleanPreferencesKey("KEEP_PLAYBACK_SCREEN_ON")
    val AUTO_ADD_SUBFOLDERS = booleanPreferencesKey("AUTO_ADD_SUBFOLDERS")
    val NEW_FOLDER_POLICY = stringPreferencesKey("NEW_FOLDER_POLICY")

    // names of NowPlayingButton entries the user chose to hide
    val NOW_PLAYING_HIDDEN_BUTTONS = stringSetPreferencesKey("NOW_PLAYING_HIDDEN_BUTTONS")
    val HIDE_SINGLE_ALBUM = booleanPreferencesKey("HIDE_SINGLE_ALBUM")

    // Online music (user-imported plugins only): mockup 06 accepted
    val ONLINE_DISCLAIMER_ACCEPTED = booleanPreferencesKey("ONLINE_DISCLAIMER_ACCEPTED")
    val ONLINE_QUALITY = stringPreferencesKey("online_quality")
    val ONLINE_FAVORITES = stringSetPreferencesKey("online_favorites")

}


private object CleanupEqualizerSettingsMigration : DataMigration<Preferences> {
    override suspend fun cleanUp() = Unit

    override suspend fun migrate(currentData: Preferences): Preferences {
        return currentData.toMutablePreferences().apply {
            remove(EQUALIZER_PRESETS)
            remove(EQUALIZER_BANDS)
            println("Keys were removed!")
        }
    }

    override suspend fun shouldMigrate(currentData: Preferences): Boolean =
        currentData.contains(EQUALIZER_PRESETS) && currentData.contains(EQUALIZER_BANDS)
}
