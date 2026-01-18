package com.samant.airsend.presentation.base

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/**
 * Base ViewModel for MVI pattern
 * @param State The UI state type
 * @param Intent The user action type
 * @param Effect The one-time event type
 */
abstract class BaseViewModel<State : MviState, Intent : MviIntent, Effect : MviEffect> : ViewModel() {

    private val initialState: State by lazy { createInitialState() }

    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<State> = _state.asStateFlow()

    private val _effect = Channel<Effect>(Channel.UNLIMITED)
    val effect = _effect.receiveAsFlow()

    /**
     * Get current state (for use within ViewModel)
     */
    protected val currentState: State
        get() = _state.value

    /**
     * Create initial state for the screen
     */
    protected abstract fun createInitialState(): State

    /**
     * Handle user intents/actions
     */
    abstract fun handleIntent(intent: Intent)

    /**
     * Update state (creates new state instance)
     */
    protected fun setState(reduce: State.() -> State) {
        _state.value = _state.value.reduce()
    }

    /**
     * Emit a one-time effect (for navigation, toasts, etc.)
     */
    protected fun setEffect(effect: Effect) {
        viewModelScope.launch {
            _effect.send(effect)
        }
    }
}
