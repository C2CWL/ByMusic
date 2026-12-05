package com.sosauce.chocola.core.data.audio

/** The optional renderer is bundled at build time; never fetch or load code at runtime. */
internal object OptionalFfmpegDecoder {
    val available: Boolean by lazy {
        checkAvailability { name -> Class.forName(name, false, javaClass.classLoader) }
    }

    internal fun checkAvailability(loadClass: (String) -> Class<*>): Boolean = try {
        loadClass("androidx.media3.decoder.ffmpeg.FfmpegAudioRenderer")
        val library = loadClass("androidx.media3.decoder.ffmpeg.FfmpegLibrary")
        library.getMethod("isAvailable").invoke(null) == true
    } catch (_: ReflectiveOperationException) {
        // Classes may not be packaged at all, or the availability probe may fail.
        false
    } catch (_: LinkageError) {
        // The Java classes alone are not enough on an ABI without the native library.
        false
    }
}
