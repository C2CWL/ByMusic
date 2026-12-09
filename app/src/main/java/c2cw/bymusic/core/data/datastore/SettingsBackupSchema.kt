package c2cw.bymusic.core.data.datastore

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import c2cw.bymusic.core.data.backup.BackupSettingsFile
import c2cw.bymusic.core.data.backup.SETTINGS_BACKUP_VERSION
import c2cw.bymusic.core.data.backup.SettingType
import c2cw.bymusic.core.data.backup.SettingsWithType
import c2cw.bymusic.core.data.backup.isSupportedSettingsBackupApp
import c2cw.bymusic.core.domain.model.AlbumSort
import c2cw.bymusic.core.domain.model.ArtistSort
import c2cw.bymusic.core.domain.model.LyricTimingOffset
import c2cw.bymusic.core.domain.model.PlaylistSort
import c2cw.bymusic.core.domain.model.TrackSort
import c2cw.bymusic.feature.splash.BrandSplashPace
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull

/** Portable settings only. Files, URI grants, onboarding and playback state belong to this device. */
internal object SettingsBackupSchema {
    private class Field<T : Any>(
        private val key: Preferences.Key<T>,
        private val type: SettingType,
        private val read: (JsonElement) -> T?
    ) {
        fun decode(setting: SettingsWithType): MutablePreferences.() -> Unit {
            require(setting.type == type) { "Wrong backup setting type" }
            val value = requireNotNull(read(setting.value)) { "Invalid backup setting value" }
            return { this[key] = value }
        }
    }

    private val fields = with(PreferencesKeys) {
        buildMap<String, Field<*>> {
            fun bool(vararg keys: Preferences.Key<Boolean>) = keys.forEach { key ->
                put(key.name, Field(key, SettingType.BOOLEAN) { value ->
                    (value as? JsonPrimitive)?.takeUnless { it.isString }?.booleanOrNull
                })
            }
            fun string(vararg keys: Preferences.Key<String>) = keys.forEach { key ->
                put(key.name, Field(key, SettingType.STRING, ::readString))
            }
            fun strings(vararg keys: Preferences.Key<Set<String>>) = keys.forEach { key ->
                put(key.name, Field(key, SettingType.SET_STRING, ::readStrings))
            }
            fun integer(key: Preferences.Key<Int>, range: IntRange = Int.MIN_VALUE..Int.MAX_VALUE) {
                put(key.name, integerField(key, range))
            }

            bool(
                BLOCK_APP_NETWORK, LIBRARY_BACKGROUND_ENABLED, LIGHTWEIGHT_GLASS, OLED_BLACK,
                USE_SYSTEM_FONT, SNAP_SPEED_N_PITCH, USE_ART_THEME, USE_RANDOM_ACCENT, SHOW_X_BUTTON,
                SHOW_SHUFFLE_BUTTON, GROUP_BY_FOLDERS, CAROUSEL, ART_AS_BACKGROUND, USE_TURNTABLE,
                REGEX_FILTER, MATCH_CASE_FILTER, PAUSE_ON_MUTE, PLAYBACK_COVER_ROTATION,
                SORT_TRACKS_ASCENDING, SHOW_ALBUM_NAME, LYRICS_SHOW_TRANSLATION, LYRICS_SHOW_PHONETIC,
                SORT_ARTISTS_ASCENDING, SORT_ALBUMS_ASCENDING, SORT_PLAYLISTS_ASCENDING, CENTER_TITLE,
                EQUALIZER_ENABLED, ART_LYRICS, DYNAMIC_DURATION, NOW_PLAYING_SHAPE_MORPH, KEEP_ALIVE,
                FFMPEG_DECODER_FALLBACK, LOCAL_CROSSFADE, LOCAL_GAPLESS_PRELOAD, KEEP_PLAYBACK_SCREEN_ON,
                AUTO_ADD_SUBFOLDERS, HIDE_SINGLE_ALBUM
            )
            string(
                THEME, SPLASH_STYLE, SPLASH_PACE, PLAYBACK_SWIPE_MODE, ARTWORK_SHAPE, LYRICS_ALIGNMENT,
                PALETTE_STYLE, THUMB_STYLE, TRACK_STYLE, INITIAL_SCREEN, EQUALIZER_GAINS,
                AUDIO_OUTPUT_MODE, REPLAY_GAIN_MODE, NEW_FOLDER_POLICY, PLAYBACK_PAGE_STYLE
            )
            strings(NOW_PLAYING_HIDDEN_BUTTONS)
            integer(LAST_RANDOM_ACCENT)
            integer(LIBRARY_WALLPAPER_OPACITY, 0..100)
            integer(SPLASH_CUSTOM_MS, BrandSplashPace.MIN_MS..BrandSplashPace.MAX_MS)
            integer(NUMBER_OF_ALBUM_GRIDS, 2..4)
            integer(ALBUM_SORT, AlbumSort.entries.indices)
            integer(TRACK_SORT, TrackSort.entries.indices)
            integer(ARTIST_SORT, ArtistSort.entries.indices)
            integer(PLAYLIST_SORT, PlaylistSort.entries.indices)
            integer(MIN_TRACK_DURATION, 0..60)
            integer(LYRICS_FONT_SIZE, 20..30)
            integer(SEEK_BUTTONS_DURATION, 0..60)
        }
    }

    fun includes(name: String): Boolean = name in fields || PreferencesKeys.isLyricTimingOffsetKey(name)

    fun decode(file: BackupSettingsFile): List<MutablePreferences.() -> Unit> {
        require(isSupportedSettingsBackupApp(file.app)) { "Not a ByMusic backup" }
        require(file.version == SETTINGS_BACKUP_VERSION) { "Unsupported settings backup version" }
        // Ignore settings from older builds that are no longer portable, and unknown keys.
        return file.settings.mapNotNull { (name, value) ->
            val field = fields[name] ?: if (PreferencesKeys.isLyricTimingOffsetKey(name)) {
                integerField(intPreferencesKey(name), -LyricTimingOffset.LimitMs..LyricTimingOffset.LimitMs)
            } else null
            field?.decode(value)
        }
    }

    private fun integerField(key: Preferences.Key<Int>, range: IntRange) =
        Field(key, SettingType.INT) { value ->
            (value as? JsonPrimitive)?.takeUnless { it.isString }?.intOrNull?.takeIf { it in range }
        }

    private fun readString(value: JsonElement): String? =
        (value as? JsonPrimitive)?.takeIf { it.isString }?.content

    private fun readStrings(value: JsonElement): Set<String>? {
        val array = value as? JsonArray ?: return null
        return array.map { readString(it) ?: return null }.toSet()
    }
}
