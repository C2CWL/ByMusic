package c2cw.bymusic.core.data.network

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException

internal class NetworkAccessController(
    private val gate: NetworkGate,
    private val scope: CoroutineScope,
    private val readBlocked: suspend () -> Boolean,
    private val cancelOnlineWork: () -> Unit = {},
    private val writeBlocked: suspend (Boolean) -> Unit,
) {
    data class State(val blocked: Boolean, val busy: Boolean = false, val storageError: Boolean = false)

    private val state = MutableStateFlow(State(blocked = true, busy = true))
    val status = state.asStateFlow()

    init {
        scope.launch {
            val initial = try {
                State(blocked = readBlocked())
            } catch (_: IOException) {
                State(blocked = true, storageError = true)
            }
            gate.setAllowed(!initial.blocked)
            if (initial.blocked) cancelOnlineWork()
            state.value = initial
        }
    }

    fun setBlocked(blocked: Boolean) {
        // Only one update at a time, and do not authorize anything before startup reads disk.
        val previous = state.value
        if (previous.busy || (previous.blocked == blocked && !previous.storageError)) return
        val updating = previous.copy(blocked = previous.blocked || blocked, busy = true, storageError = false)
        if (!state.compareAndSet(previous, updating)) return
        if (blocked) gate.setAllowed(false)
        scope.launch {
            try {
                if (blocked) cancelOnlineWork()
                writeBlocked(blocked)
                if (!blocked) gate.setAllowed(true)
                state.value = State(blocked)
            } catch (_: IOException) {
                // Fail closed, even if the in-app choice could not be saved.
                gate.setAllowed(false)
                state.value = State(blocked = true, storageError = true)
            }
        }
    }
}
