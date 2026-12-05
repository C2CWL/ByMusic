package com.sosauce.chocola.core.data.audio

import org.junit.Assert.assertEquals
import org.junit.Test

class AudioQualityTest {
    @Test
    fun mp3AndAacStayLossyEvenAtHighBitrateOrSampleRate() {
        val mp3 = AudioInfo(sampleMimeType = "audio/mpeg", bitRate = 320_000)
        assertEquals(AudioQuality.LOSSY, detectAudioQuality(mp3))
        assertEquals("MP3", audioCodecLabel(mp3))
        val aac = AudioInfo(sampleMimeType = "audio/mp4a-latm", sampleRate = 96_000)
        assertEquals(AudioQuality.LOSSY, detectAudioQuality(aac))
        assertEquals("AAC", audioCodecLabel(aac))
    }

    @Test
    fun mpeg4AudioCodecMustNameAnAacProfile() {
        for (codec in listOf("mp4a", "mp4a.40", "mp4a.40.255", "mp4a.6b")) {
            val ambiguous = AudioInfo(format = "m4a", sampleMimeType = "audio/mp4", codecs = codec)
            assertEquals(AudioQuality.UNKNOWN, detectAudioQuality(ambiguous))
            assertEquals("M4A", audioCodecLabel(ambiguous))
        }
        for (codec in listOf("mp4a.40.2", "MP4A.40.5", "mp4a.40.29", "mp4a.67")) {
            val profile = AudioInfo(codecs = codec)
            assertEquals(AudioQuality.LOSSY, detectAudioQuality(profile))
            assertEquals("AAC", audioCodecLabel(profile))
        }
    }

    @Test
    fun containerAndBitrateCannotProveLosslessness() {
        assertEquals(AudioQuality.UNKNOWN, detectAudioQuality(
            AudioInfo(format = "flac", bitRate = 2400_000, sampleRate = 96_000, bitDepth = 24)
        ))
        assertEquals(AudioQuality.UNKNOWN, detectAudioQuality(
            AudioInfo(sampleMimeType = "audio/ogg", bitRate = 400_000)
        ))
        assertEquals(AudioQuality.UNKNOWN, detectAudioQuality(AudioInfo(bitRate = 256_000)))
    }

    @Test
    fun hiresNeedsBothLosslessCodecAndMeasuredMetadata() {
        val cd = AudioInfo(sampleMimeType = "audio/flac", sampleRate = 44_100, bitDepth = 16, channels = 6)
        assertEquals(AudioQuality.LOSSLESS, detectAudioQuality(cd))
        assertEquals(AudioQuality.LOSSLESS, detectAudioQuality(cd.copy(sampleRate = 48_000)))
        assertEquals(AudioQuality.HI_RES, detectAudioQuality(cd.copy(bitDepth = 24)))
        assertEquals(AudioQuality.HI_RES, detectAudioQuality(cd.copy(sampleRate = 96_000)))
        assertEquals(AudioQuality.LOSSLESS, detectAudioQuality(AudioInfo(format = "m4a", codecs = "alac")))
        assertEquals("ALAC", audioCodecLabel(AudioInfo(format = "m4a", codecs = "alac")))
    }
}
