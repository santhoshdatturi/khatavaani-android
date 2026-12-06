package khatavaani.core.mvi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

interface UiState
interface UiIntent
interface UiEffect

/**
 * Base MVI ViewModel enforcing unidirectional data flow:
 * Intent -> State reduction + Side-Effect emission.
 */
abstract class MVIViewModel<S : UiState, I : UiIntent, E : UiEffect>(
  initialState: S,
) : ViewModel() {

  private val _state = MutableStateFlow(initialState)
  val state: StateFlow<S> = _state.asStateFlow()

  private val _effects = Channel<E>(Channel.BUFFERED)
  val effects: Flow<E> = _effects.receiveAsFlow()

  abstract fun onIntent(intent: I)

  protected fun setState(reducer: S.() -> S) {
    _state.update(reducer)
  }

  protected fun sendEffect(effect: E) {
    viewModelScope.launch {
      _effects.send(effect)
    }
  }
}
