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
    private val live = linkedMapOf<Any, OutputObservation>()

    @Synchronized
    fun open(observation: OutputObservation): Handle {
        val token = Any()
        live[token] = observation
        _current.value = observation
        return Handle(token)
    }

    internal inner class Handle(private val token: Any) {
        fun update(observation: OutputObservation) = synchronized(this@OutputObservations) {
            if (live.replace(token, observation) != null && live.keys.lastOrNull() === token) {
                _current.value = observation
            }
        }

        fun close() = synchronized(this@OutputObservations) {
            if (live.remove(token) != null) _current.value = live.values.lastOrNull()
        }
    }
}

internal val playbackOutputObservations = OutputObservations()
