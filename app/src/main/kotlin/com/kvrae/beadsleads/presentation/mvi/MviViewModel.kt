package com.kvrae.beadsleads.presentation.mvi

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update

/**
 * One loop for every screen: the UI draws [state] and calls [send] with what the player did; only the ViewModel
 * changes the state. [effects] are things that happen once, such as a sound or leaving the screen.
 */
abstract class MviViewModel<State, Intent, Effect>(initial: State) : ViewModel() {
    private val _state = MutableStateFlow(initial)
    val state = _state.asStateFlow()

    private val _effects = Channel<Effect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    protected val now get() = _state.value

    abstract fun send(intent: Intent)

    protected fun reduce(change: State.() -> State) = _state.update(change)

    protected fun emit(effect: Effect) {
        _effects.trySend(effect)
    }
}
