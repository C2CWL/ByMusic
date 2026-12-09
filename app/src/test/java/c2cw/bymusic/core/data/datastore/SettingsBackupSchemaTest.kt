package c2cw.bymusic.core.data.datastore

import androidx.datastore.preferences.core.mutablePreferencesOf
import c2cw.bymusic.core.data.backup.BackupSettingsFile
import c2cw.bymusic.core.data.backup.SettingType
import c2cw.bymusic.core.data.backup.SettingsWithType
import c2cw.bymusic.core.data.mapper.toJsonMap
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class SettingsBackupSchemaTest {
    @Test
    fun `portable settings round trip and private state does not export`() {
        val prefs = mutablePreferencesOf(
            PreferencesKeys.THEME to "dark",
            PreferencesKeys.NUMBER_OF_ALBUM_GRIDS to 3,
            PreferencesKeys.ONLINE_DISCLAIMER_ACCEPTED to true,
            PreferencesKeys.PLAYBACK_CHECKPOINT to "checkpoint"
        )
        val exported = prefs.toJsonMap()
        val restored = mutablePreferencesOf()
        SettingsBackupSchema.decode(BackupSettingsFile(app = "Chocola", createdAtMillis = 0, settings = exported))
            .forEach { it(restored) }
        assertEquals("dark", restored[PreferencesKeys.THEME])
        assertEquals(3, restored[PreferencesKeys.NUMBER_OF_ALBUM_GRIDS])
        assertFalse(restored.contains(PreferencesKeys.ONLINE_DISCLAIMER_ACCEPTED))
        assertFalse(restored.contains(PreferencesKeys.PLAYBACK_CHECKPOINT))
    }

    @Test
    fun `known keys reject wrong type quoted numbers and out of range values`() {
        val invalid = listOf(
            SettingsWithType(SettingType.STRING, JsonPrimitive("2")),
            SettingsWithType(SettingType.INT, JsonPrimitive("2")),
            SettingsWithType(SettingType.INT, JsonPrimitive(-1))
        )
        invalid.forEach { setting ->
            val file = BackupSettingsFile(
                createdAtMillis = 0,
                settings = mapOf(PreferencesKeys.NUMBER_OF_ALBUM_GRIDS.name to setting)
            )
            assertThrows(IllegalArgumentException::class.java) { SettingsBackupSchema.decode(file) }
        }
    }

    @Test
    fun `reject unknown version and ignore unrecognized keys in supported backup`() {
        val file = BackupSettingsFile(
            createdAtMillis = 0,
            settings = mapOf("unknown_key" to SettingsWithType(SettingType.INT, JsonPrimitive(1)))
        )
        assertEquals(emptyList<Any>(), SettingsBackupSchema.decode(file))
        assertThrows(IllegalArgumentException::class.java) { SettingsBackupSchema.decode(file.copy(version = 99)) }
    }
}
