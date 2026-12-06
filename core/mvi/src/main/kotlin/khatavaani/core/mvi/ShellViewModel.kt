package khatavaani.core.mvi

import androidx.lifecycle.viewModelScope
import khatavaani.core.domain.AppModeRepository
import khatavaani.core.domain.CapabilitiesProvider
import khatavaani.core.model.AppCapabilities
import khatavaani.core.model.AppMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

data class ShellState(
  val activeMode: AppMode = AppMode.CLOUD,
  val capabilities: AppCapabilities? = null,
) : UiState

sealed interface ShellIntent : UiIntent {
  data class SwitchMode(val mode: AppMode) : ShellIntent
}

sealed interface ShellEffect : UiEffect

@HiltViewModel
class ShellViewModel @Inject constructor(
  private val appModeRepository: AppModeRepository,
  private val capabilitiesProvider: CapabilitiesProvider,
) : MVIViewModel<ShellState, ShellIntent, ShellEffect>(ShellState()) {

  init {
    appModeRepository.activeMode
      .onEach { mode ->
        setState {
          copy(
            activeMode = mode,
            capabilities = capabilitiesProvider.getCapabilities(),
          )
        }
      }
      .launchIn(viewModelScope)
  }

  override fun onIntent(intent: ShellIntent) {
    when (intent) {
      is ShellIntent.SwitchMode -> {
        viewModelScope.launch {
          appModeRepository.setMode(intent.mode)
        }
      }
    }
  }
}
