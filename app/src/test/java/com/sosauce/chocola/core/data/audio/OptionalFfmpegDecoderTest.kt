package com.sosauce.chocola.core.data.audio

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OptionalFfmpegDecoderTest {
    @Test fun hiddenWithoutRenderer() {
        assertFalse(OptionalFfmpegDecoder.checkAvailability { throw ClassNotFoundException(it) })
    }

    @Test fun hiddenWithoutCompatibleNativeLibrary() {
        assertFalse(OptionalFfmpegDecoder.checkAvailability { NotLoaded::class.java })
        assertFalse(OptionalFfmpegDecoder.checkAvailability { Broken::class.java })
    }

    @Test fun hiddenOnLinkageFailure() {
        assertFalse(OptionalFfmpegDecoder.checkAvailability { throw NoClassDefFoundError(it) })
    }

    @Test fun loadedExtensionIsAvailable() {
        assertTrue(OptionalFfmpegDecoder.checkAvailability { Loaded::class.java })
    }

    object Loaded { @JvmStatic fun isAvailable() = true }
    object NotLoaded { @JvmStatic fun isAvailable() = false }
    object Broken { @JvmStatic fun isAvailable(): Boolean = throw UnsatisfiedLinkError() }
}
