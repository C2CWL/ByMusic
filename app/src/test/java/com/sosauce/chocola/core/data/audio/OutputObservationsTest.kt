package com.sosauce.chocola.core.data.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OutputObservationsTest {
    @Test fun oldOutputCannotClearOrOverwriteFallbackOutput() {
        val reports = OutputObservations()
        val aaudio = reports.open(OutputObservation(OutputBackend.AAudio, 48000, listOf("USB")))
        val fallback = OutputObservation(OutputBackend.AudioTrack, 48000)
        val audioTrack = reports.open(fallback)

        aaudio.update(OutputObservation(OutputBackend.AAudio, 44100))
        aaudio.close()

        assertEquals(fallback, reports.current.value)
        audioTrack.close()
        assertNull(reports.current.value)
    }

    @Test fun closingOverlapRestoresAnOutputThatIsStillPlaying() {
        val reports = OutputObservations()
        val original = OutputObservation(OutputBackend.AudioTrack, 48000, listOf("Speaker"))
        val outgoing = reports.open(original)
        val incoming = reports.open(OutputObservation(OutputBackend.AudioTrack, 44100))
        val rerouted = original.copy(routedDevices = listOf("Headphones"))
        outgoing.update(rerouted)
        assertEquals(44100, reports.current.value?.streamSampleRate)
        incoming.close()

        assertEquals(rerouted, reports.current.value)
        outgoing.close()
        assertNull(reports.current.value)
    }

    @Test fun activeOutputCanReportRouteWithoutInventingHardwareRate() {
        val reports = OutputObservations()
        val initial = OutputObservation(OutputBackend.AudioTrack, 44100)
        val output = reports.open(initial)
        val routed = initial.copy(routedDevices = listOf("USB"))
        output.update(routed)

        assertEquals(listOf("USB"), reports.current.value?.routedDevices)
        assertEquals(44100, reports.current.value?.streamSampleRate)
        assertNull(reports.current.value?.hardwareSampleRate)
        assertNull(reports.current.value?.exclusiveStream)
    }
}
