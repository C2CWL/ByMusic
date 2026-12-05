package com.sosauce.chocola.core.data.audio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal enum class OutputBackend { AudioTrack, AAudio, OpenSLES, Oboe }

internal data class OutputObservation(
    val backend: OutputBackend,
    // Stream-reported rate, not the mixer or physical DAC clock.
    val streamSampleRate: Int?,
    // Empty when that exact output did not report a route.
    val routedDevices: List<String> = emptyList(),
    val exclusiveStream: Boolean? = null,
    val hardwareSampleRate: Int? = null,
)

internal class OutputObservations {
    private val _current = MutableStateFlow<OutputObservation?>(null)
    val current = _current.asStateFlow()
    private var owner: Any? = null

    @Synchronized
    fun open(observation: OutputObservation): Handle {
        val token = Any()
        owner = token
        _current.value = observation
        return Handle(token)
    }

    internal inner class Handle(private val token: Any) {
        fun update(observation: OutputObservation) = synchronized(this@OutputObservations) {
            if (owner === token) _current.value = observation
        }

        fun close() = synchronized(this@OutputObservations) {
            if (owner === token) {
                owner = null
                _current.value = null
            }
        }
    }
}

internal val playbackOutputObservations = OutputObservations()
