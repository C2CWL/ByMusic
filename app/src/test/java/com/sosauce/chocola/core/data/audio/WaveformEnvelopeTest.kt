package com.sosauce.chocola.core.data.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveformEnvelopeTest {
    @Test fun allowsOnlyLocalMediaStoreAudioAndLocalFiles() {
        listOf(
            "content://media/external/audio/media/18",
            "content://media/9A2F-144C/audio/media/4",
            "content://com.android.externalstorage.documents/document/primary%3AMusic%2Fa.mp3",
            "file:///storage/emulated/0/Music/song.mp3",
            "content://com.android.providers.media.documents/document/audio%3A42",
            "content://com.android.providers.downloads.documents/document/raw%3A%2Fstorage%2Femulated%2F0%2FDownload%2Fsong.flac",
        ).forEach { assertTrue(it, isLocalWaveformUri(it)) }
        listOf(
            "https://example.com/audio",
            "bymusic-online://plugin/song",
            "file://example.com/music/song.mp3",
            "content://com.google.android.apps.docs/storage/song",
            "content://media/picker/0/com.example.cloud/media/12",
            "content://media/external/video/media/18",
            "content://com.android.providers.media.documents/document/video%3A42",
            "content://com.android.providers.downloads.documents/document/msf%3A42",
            "content://media/external/audio/media/18?source=https%3A%2F%2Fexample.com",
        ).forEach { assertFalse(it, isLocalWaveformUri(it)) }
    }

    @Test fun usesPeakAmplitudeAndPresentationTime() {
        val timePerBar = 1_000L
        val envelope = WaveformEnvelope(WAVEFORM_BAR_COUNT * timePerBar)
        repeat(WAVEFORM_BAR_COUNT) { envelope.add(it * timePerBar + 100L, 0f) }
        envelope.add(0, -0.25f)
        envelope.add(WAVEFORM_BAR_COUNT * timePerBar, -1f)
        envelope.add(0, 0.1f)
        envelope.add(0, Float.NaN)
        envelope.add(-1, 1f)
        val waveform = requireNotNull(envelope.finish())
        assertEquals(WAVEFORM_BAR_COUNT, waveform.size)
        assertEquals(0.5f, waveform.first(), 0f)
        assertEquals(1f, waveform.last(), 0f)
        assertEquals(0f, waveform[1], 0f)
    }

    @Test fun rejectsIncompleteDecodeButKeepsRealSilentAudio() {
        val envelope = WaveformEnvelope(WAVEFORM_BAR_COUNT * 1_000L)
        envelope.add(0, 0f)
        assertNull(envelope.finish())
        repeat(WAVEFORM_BAR_COUNT) { envelope.add(it * 1_000L, 0f) }
        assertTrue(requireNotNull(envelope.finish()).all { it == 0f })
    }
}
