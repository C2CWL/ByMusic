package c2cw.bymusic.core.data.fonts

import java.io.ByteArrayOutputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class FontImportFormatTest {
    @Test
    fun singleFaceHeadersPreserveBytes() {
        listOf(byteArrayOf(0, 1, 0, 0), "OTTO".encodeToByteArray(), "true".encodeToByteArray()).forEach { magic ->
            val data = magic + ByteArray(30) { it.toByte() }
            val output = ByteArrayOutputStream()
            FontImportFormat.copyValidated(data.inputStream(), output, maxBytes = data.size)
            assertArrayEquals(data, output.toByteArray())
        }
    }

    @Test
    fun containerFormatsAndTruncatedSignaturesAreRejected() {
        listOf("wOF2", "ttcf", "OT", "PKaa", "").forEach {
            assertThrows(InvalidFontFormat::class.java) {
                FontImportFormat.copyValidated(it.encodeToByteArray().inputStream(), ByteArrayOutputStream())
            }
        }
    }

    @Test
    fun limitsBytesEvenIfProviderOmitsTheLength() {
        val data = "OTTO".encodeToByteArray() + ByteArray(80)
        assertThrows(FontFileTooLarge::class.java) {
            FontImportFormat.copyValidated(data.inputStream(), ByteArrayOutputStream(), maxBytes = data.size - 1)
        }
    }
}
