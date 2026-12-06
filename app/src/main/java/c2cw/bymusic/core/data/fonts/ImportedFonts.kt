package c2cw.bymusic.core.data.fonts

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.ui.text.font.FontFamily
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal enum class FontSlot(val filename: String) {
    App("app.font"),
    Lyrics("lyrics.font"),
}

internal enum class FontImportResult { Applied, Invalid, TooLarge, Unreadable }

internal data class FontSelection(val app: FontFamily? = null, val lyrics: FontFamily? = null) {
    operator fun get(slot: FontSlot): FontFamily? = when (slot) {
        FontSlot.App -> app
        FontSlot.Lyrics -> lyrics
    }

    fun set(slot: FontSlot, family: FontFamily?): FontSelection = when (slot) {
        FontSlot.App -> copy(app = family)
        FontSlot.Lyrics -> copy(lyrics = family)
    }
}

/** Only app-private copies are used. The source URI is not saved or needed after import. */
internal object ImportedFonts {
    private val lock = Mutex()
    private val mutableSelection = MutableStateFlow(FontSelection())
    val selection = mutableSelection.asStateFlow()
    private var loaded = false

    suspend fun load(context: Context) = withContext(Dispatchers.IO) {
        lock.withLock { loadLocked(context) }
    }

    suspend fun importFont(context: Context, slot: FontSlot, uri: Uri): FontImportResult =
        withContext(Dispatchers.IO) {
            lock.withLock {
                loadLocked(context)
                var temporary: File? = null
                try {
                    val directory = directory(context)
                    if (!directory.isDirectory && !directory.mkdirs()) return@withLock FontImportResult.Unreadable
                    val staging = File.createTempFile("font-import-", ".tmp", directory)
                    temporary = staging
                    val input = context.contentResolver.openInputStream(uri) ?: return@withLock FontImportResult.Unreadable
                    input.use { source ->
                        staging.outputStream().use { FontImportFormat.copyValidated(source, it) }
                    }
                    val family = familyFromFile(staging) ?: return@withLock FontImportResult.Invalid
                    // Only replace the selected font after the copy and parser both succeed.
                    Files.move(staging.toPath(), File(directory, slot.filename).toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
                    mutableSelection.value = mutableSelection.value.set(slot, family)
                    FontImportResult.Applied
                } catch (_: InvalidFontFormat) {
                    FontImportResult.Invalid
                } catch (_: FontFileTooLarge) {
                    FontImportResult.TooLarge
                } catch (_: IOException) {
                    FontImportResult.Unreadable
                } catch (_: SecurityException) {
                    FontImportResult.Unreadable
                } finally {
                    temporary?.delete()
                }
            }
        }

    suspend fun reset(context: Context, slot: FontSlot): Boolean = withContext(Dispatchers.IO) {
        lock.withLock {
            loadLocked(context)
            val file = File(directory(context), slot.filename)
            if (file.exists() && !file.delete()) return@withLock false
            mutableSelection.value = mutableSelection.value.set(slot, null)
            true
        }
    }

    private fun loadLocked(context: Context) {
        if (loaded) return
        val directory = directory(context)
        directory.listFiles { file -> file.name.startsWith("font-import-") && file.name.endsWith(".tmp") }
            ?.forEach { it.delete() }
        mutableSelection.value = FontSelection(
            app = familyFromFile(File(directory, FontSlot.App.filename)),
            lyrics = familyFromFile(File(directory, FontSlot.Lyrics.filename)),
        )
        loaded = true
    }

    private fun directory(context: Context) = File(context.noBackupFilesDir, "imported-fonts")

    private fun familyFromFile(file: File): FontFamily? {
        if (!file.isFile || file.length() !in 4L..FontImportFormat.MAX_BYTES.toLong()) return null
        return try {
            Typeface.Builder(file).build()?.let { FontFamily(it) }
        } catch (_: RuntimeException) {
            null
        }
    }
}
