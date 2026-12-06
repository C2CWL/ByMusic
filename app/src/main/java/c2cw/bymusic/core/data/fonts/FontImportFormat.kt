package c2cw.bymusic.core.data.fonts

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

internal object FontImportFormat {
    const val MAX_BYTES = 32 * 1024 * 1024
    private val trueType = byteArrayOf(0, 1, 0, 0)
    private val openType = "OTTO".encodeToByteArray()
    private val appleTrueType = "true".encodeToByteArray()

    /** Only single-face sfnt font files are accepted; filename and MIME type are not trusted. */
    fun copyValidated(
        input: InputStream,
        output: OutputStream,
        maxBytes: Int = MAX_BYTES,
    ) {
        val header = ByteArray(4)
        for (index in header.indices) {
            val byte = input.read()
            if (byte < 0) throw InvalidFontFormat()
            header[index] = byte.toByte()
        }
        if (!header.contentEquals(trueType) && !header.contentEquals(openType) &&
            !header.contentEquals(appleTrueType)
        ) throw InvalidFontFormat()
        if (header.size > maxBytes) throw FontFileTooLarge()
        output.write(header)
        var total = header.size
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            if (read > maxBytes - total) throw FontFileTooLarge()
            output.write(buffer, 0, read)
            total += read
        }
    }
}

internal class InvalidFontFormat : IOException()
internal class FontFileTooLarge : IOException()
